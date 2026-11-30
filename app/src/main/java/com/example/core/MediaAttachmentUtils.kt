package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File

data class PdfAttachmentResult(
    val fileName: String = "",
    val dataOrUrl: String = "",
    val errorMessage: String? = null
)

object MediaAttachmentUtils {

    private const val IMAGE_DATA_PREFIX = "data:image/jpeg;base64,"
    private const val PDF_DATA_PREFIX = "data:application/pdf;base64,"
    private const val MAX_IMAGE_DATA_CHARS = 240_000
    private const val MAX_PDF_BYTES = 280_000

    fun sanitizeHttpsUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.any { it.isWhitespace() }) return ""
        return if (trimmed.startsWith("https://", ignoreCase = true) && trimmed.length <= 400) {
            "https://" + trimmed.substring(8)
        } else {
            ""
        }
    }

    fun isSafeImageData(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.isEmpty() ||
            trimmed.startsWith("data:image/", ignoreCase = false) ||
            trimmed.startsWith("https://", ignoreCase = true)
    }

    fun isSafePdfDataOrUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.isEmpty() ||
            trimmed.startsWith(PDF_DATA_PREFIX, ignoreCase = false) ||
            trimmed.startsWith("https://", ignoreCase = true)
    }

    fun encodeImageUriToDataUri(context: Context, uri: Uri): String? {
        return try {
            val bitmap = decodeScaledBitmap(context, uri, maxSidePx = 640) ?: return null
            var quality = 74
            var encoded = compressBitmapToBase64(bitmap, quality)
            while (encoded.length + IMAGE_DATA_PREFIX.length > MAX_IMAGE_DATA_CHARS && quality > 35) {
                quality -= 12
                encoded = compressBitmapToBase64(bitmap, quality)
            }
            if (encoded.length + IMAGE_DATA_PREFIX.length > MAX_IMAGE_DATA_CHARS) {
                val smaller = Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * 0.65f).toInt().coerceAtLeast(120),
                    (bitmap.height * 0.65f).toInt().coerceAtLeast(120),
                    true
                )
                encoded = compressBitmapToBase64(smaller, 55)
            }
            val result = IMAGE_DATA_PREFIX + encoded
            if (result.length <= 320_000) result else null
        } catch (_: Exception) {
            null
        }
    }

    fun decodeImageDataUri(data: String): Bitmap? {
        val trimmed = data.trim()
        if (!trimmed.startsWith("data:image/")) return null
        val commaIndex = trimmed.indexOf(',')
        if (commaIndex <= 0 || commaIndex >= trimmed.lastIndex) return null
        return try {
            val b64 = trimmed.substring(commaIndex + 1)
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun readPdfFromUri(context: Context, uri: Uri): PdfAttachmentResult {
        return try {
            val fileName = queryDisplayName(context, uri).ifBlank { "solution_notes.pdf" }.take(100)
            val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = stream.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_PDF_BYTES) {
                        return PdfAttachmentResult(
                            fileName = fileName,
                            errorMessage = "PDF is larger than 280 KB for direct storage. Paste an HTTPS PDF link instead (e.g. Google Drive/CDN link)."
                        )
                    }
                    buffer.write(chunk, 0, read)
                }
                buffer.toByteArray()
            } ?: return PdfAttachmentResult(errorMessage = "Unable to read selected PDF.")

            val encoded = PDF_DATA_PREFIX + Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (encoded.length > 440_000) {
                return PdfAttachmentResult(
                    fileName = fileName,
                    errorMessage = "PDF exceeds inline storage limit. Paste an HTTPS PDF link instead."
                )
            }
            PdfAttachmentResult(fileName = fileName, dataOrUrl = encoded)
        } catch (e: Exception) {
            PdfAttachmentResult(errorMessage = e.localizedMessage ?: "Failed to read PDF file.")
        }
    }

    fun openExternalHttpsLink(context: Context, url: String): Boolean {
        val clean = sanitizeHttpsUrl(url)
        if (clean.isEmpty()) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openPdfAttachment(context: Context, pdfDataOrUrl: String, fileName: String): Boolean {
        val trimmed = pdfDataOrUrl.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.startsWith("https://", ignoreCase = true)) {
            return openExternalHttpsLink(context, trimmed)
        }
        if (!trimmed.startsWith(PDF_DATA_PREFIX)) return false
        return try {
            val b64 = trimmed.removePrefix(PDF_DATA_PREFIX)
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .ifBlank { "solution.pdf" }
                .let { if (it.endsWith(".pdf", ignoreCase = true)) it else "$it.pdf" }
            val file = File(dir, safeName)
            file.writeBytes(bytes)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxSidePx: Int): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val src = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > maxSidePx) {
                    val scale = maxSidePx.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            @Suppress("DEPRECATION")
            val bmp = MediaStore.Images.Media.getBitmap(context.contentResolver, uri) ?: return null
            val maxSide = maxOf(bmp.width, bmp.height)
            if (maxSide > maxSidePx) {
                val scale = maxSidePx.toFloat() / maxSide.toFloat()
                Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).toInt().coerceAtLeast(1),
                    (bmp.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bmp
            }
        }
    }

    private fun compressBitmapToBase64(bitmap: Bitmap, quality: Int): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(25, 95), out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx).orEmpty() else ""
                } else ""
            }.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }
}
