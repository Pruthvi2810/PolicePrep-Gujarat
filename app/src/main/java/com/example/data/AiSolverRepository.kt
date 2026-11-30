package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.core.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeout

private const val TAG = "AiSolverRepo"
private const val PRIMARY_STREAM_TIMEOUT_MS = 35_000L
private const val FALLBACK_UNARY_TIMEOUT_MS = 25_000L

class AiSolverRepository {

    private val solverGenerationConfig by lazy {
        generationConfig {
            temperature = 0.4f
            maxOutputTokens = 2048
        }
    }

    private val primaryModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = solverGenerationConfig
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = solverGenerationConfig
        )
    }

    fun solveQuestionStream(
        question: String,
        subject: String,
        language: AppLanguage,
        imageBitmap: Bitmap? = null
    ): Flow<String> = flow {
        val langInstruction = when (language) {
            AppLanguage.GU -> "Respond primarily in clear, simple Gujarati (ગુજરાતી) with key legal/technical terms in English brackets."
            AppLanguage.HI -> "Respond primarily in clear, simple Hindi (हिन्दी) with key terms in English brackets."
            AppLanguage.EN -> "Respond in clear, structured English suitable for Gujarat Police PSI/LRD aspirants."
        }

        val systemPrompt = """
            You are an expert tutor at Gujarat Police Academy preparing students for PSI, LRD Constable, Jail Sepoy, GPSC, and GSSSB exams.
            Subject focus: $subject.
            $langInstruction

            Strict pedagogical rules:
            - Never guess blindly. If an image is blurry or information is missing, clearly state what is uncertain.
            - Always format every solution into these exact 5 sections:
              1. Question Identification
              2. Core Concept / Rule / Formula
              3. Step-by-Step Solving Process
              4. Final Answer & Verification
              5. Bonus Tip + 1 Similar Practice Question (with answer hidden at bottom)
        """.trimIndent()

        val promptContent = content {
            text(systemPrompt)
            if (imageBitmap != null) {
                image(imageBitmap)
                text("Read the question from this image carefully using OCR/vision and solve it.")
            }
            if (question.isNotBlank()) {
                text("Student's Question / Doubt:\n$question")
            }
        }

        val generated = streamWithUnaryFallback(promptContent)
        if (generated.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please rephrase your question.")
        }
    }.catch { error ->
        if (error is CancellationException && error !is TimeoutCancellationException) {
            throw error
        }
        Log.e(TAG, "AI doubt solving failed", error)
        throw error
    }.flowOn(Dispatchers.IO)

    fun generateFitnessPlanStream(
        targetExam: String,
        gender: String,
        recentRunsSummary: String,
        language: AppLanguage
    ): Flow<String> = flow {
        val langNote = when (language) {
            AppLanguage.GU -> "Write the guidance in simple Gujarati (ગુજરાતી)."
            AppLanguage.HI -> "Write the guidance in simple Hindi (हिन्दी)."
            AppLanguage.EN -> "Write the guidance in crisp English."
        }

        val prompt = """
            You are a certified physical training coach helping a Gujarat Police aspirant ($targetExam, $gender) prepare for physical endurance tests (5000m / 1600m run, long jump, high jump).
            $langNote

            Recent logged performance:
            $recentRunsSummary

            Provide:
            1. Current Readiness Level (Beginner / Intermediate / Advanced)
            2. 7-Day Balanced Running & Strength Schedule (intervals, tempo, recovery day)
            3. Warm-Up & Cool-Down Routine
            4. General Hydration & Nutrition Habits
            5. Safety Warning: Remind the candidate never to ignore sharp pain, shin splints, dizziness, or injury, and state clearly that this is general fitness education, not medical advice.
        """.trimIndent()

        val promptContent = content { text(prompt) }
        val generated = streamWithUnaryFallback(promptContent)
        if (generated.isBlank()) {
            throw IllegalStateException("Could not generate fitness plan.")
        }
    }.catch { error ->
        if (error is CancellationException && error !is TimeoutCancellationException) {
            throw error
        }
        Log.e(TAG, "AI fitness guidance failed", error)
        throw error
    }.flowOn(Dispatchers.IO)

    /**
     * Streams from the primary model (`gemini-3.8-flash`) first. If the streaming SSE transport
     * stalls without emitting any chunks before [PRIMARY_STREAM_TIMEOUT_MS], falls back to a fast
     * unary `generateContent` call on `gemini-3.5-flash-lite` so proxied or slow mobile networks
     * still receive a verified Gemini response within the 60s budget.
     */
    private suspend fun FlowCollector<String>.streamWithUnaryFallback(promptContent: Content): String {
        val accumulated = StringBuilder()
        var primaryTimedOut = false

        try {
            withTimeout(PRIMARY_STREAM_TIMEOUT_MS) {
                primaryModel.generateContentStream(promptContent).collect { chunk ->
                    val text = chunk.text.orEmpty()
                    if (text.isNotEmpty()) {
                        accumulated.append(text)
                        emit(accumulated.toString())
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            if (accumulated.isNotBlank()) {
                return accumulated.toString()
            }
            primaryTimedOut = true
            Log.w(TAG, "Primary AI stream timed out before first chunk; trying fast unary fallback.", e)
        } catch (e: CancellationException) {
            throw e
        }

        if (accumulated.isBlank() && primaryTimedOut) {
            val fallbackResponse = withTimeout(FALLBACK_UNARY_TIMEOUT_MS) {
                fallbackModel.generateContent(promptContent)
            }
            val fallbackText = fallbackResponse.text.orEmpty()
            if (fallbackText.isNotBlank()) {
                accumulated.append(fallbackText)
                emit(accumulated.toString())
            }
        }

        return accumulated.toString()
    }
}
