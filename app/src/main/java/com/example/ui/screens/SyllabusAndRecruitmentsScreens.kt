package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.localized
import com.example.data.SeedCatalog
import com.example.model.RecruitmentNotice
import com.example.model.SyllabusProgress
import com.example.model.SyllabusTopicItem
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaffronPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SyllabusScreen(
    language: AppLanguage,
    progressList: List<SyllabusProgress>,
    onToggleTopic: (topicId: String, examId: String, subjectId: String, completed: Boolean, bookmarked: Boolean) -> Unit,
    onOpenSavedResources: () -> Unit = {},
    syllabusTopics: List<SyllabusTopicItem> = SeedCatalog.syllabusTopics,
    isOffline: Boolean = false,
    offlineDownloadedAtMs: Long = 0L,
    onDownloadForOffline: () -> Unit = {}
) {
    var selectedExam by remember { mutableStateOf("ALL") }
    val progressMap = remember(progressList) { progressList.associateBy { it.topicId } }
    val bookmarkedCount = remember(progressList) { progressList.count { it.bookmarked } }
    val availableTopics = remember(syllabusTopics) { syllabusTopics.ifEmpty { SeedCatalog.syllabusTopics } }

    val topics = remember(selectedExam, availableTopics) {
        if (selectedExam == "ALL") availableTopics
        else availableTopics.filter { it.examType == selectedExam }
    }
    val completedCount = topics.count { progressMap[it.id]?.completed == true }
    val pct = if (topics.isNotEmpty()) completedCount.toFloat() / topics.size else 0f
    val syncTimeLabel = remember(offlineDownloadedAtMs) {
        if (offlineDownloadedAtMs > 0L) {
            SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(offlineDownloadedAtMs))
        } else {
            null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.MenuBook, contentDescription = null, tint = SaffronPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = localized(language, "Syllabus & Study Plan", "અભ્યાસક્રમ અને સ્ટડી પ્લાન"),
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                OutlinedButton(
                    onClick = onOpenSavedResources,
                    modifier = Modifier.testTag("open_saved_from_syllabus_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = SaffronPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Saved ($bookmarkedCount)")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(localized(language, "Completion Progress", "પૂર્ણ થયેલ અભ્યાસક્રમ"))
                        Text(
                            "${(pct * 100).toInt()}% ($completedCount/${topics.size})",
                            fontFamily = MonoFontFamily,
                            color = EmeraldSuccess
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { pct },
                        color = EmeraldSuccess,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isOffline) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("syllabus_offline_cache_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isOffline -> Icons.Default.CloudOff
                            syncTimeLabel != null -> Icons.Default.CloudDone
                            else -> Icons.Default.CloudDownload
                        },
                        contentDescription = null,
                        tint = when {
                            isOffline -> SaffronPrimary
                            syncTimeLabel != null -> EmeraldSuccess
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isOffline -> localized(
                                    language,
                                    "Offline Mode • Viewing cached syllabus documents",
                                    "ઓફલાઇન મોડ • કેશ્ડ અભ્યાસક્રમ દસ્તાવેજો"
                                )
                                syncTimeLabel != null -> localized(
                                    language,
                                    "Offline Ready (${availableTopics.size} guides)",
                                    "ઓફલાઇન તૈયાર (${availableTopics.size} માર્ગદર્શિકા)"
                                )
                                else -> localized(
                                    language,
                                    "Download Syllabus for Offline Study",
                                    "ઓફલાઇન અભ્યાસ માટે અભ્યાસક્રમ સાચવો"
                                )
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (syncTimeLabel != null) {
                                localized(language, "Last cached: $syncTimeLabel", "છેલ્લું કેશ: $syncTimeLabel")
                            } else {
                                localized(
                                    language,
                                    "Cache all ${availableTopics.size} study guides locally in DataStore.",
                                    "તમામ ${availableTopics.size} સ્ટડી ગાઇડ ડિવાઇસમાં સાચવો."
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onDownloadForOffline,
                        modifier = Modifier.testTag("syllabus_download_offline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (syncTimeLabel != null) localized(language, "Refresh", "રિફ્રેશ")
                            else localized(language, "Save Offline", "ઓફલાઇન સાચવો")
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL", "PSI", "LRD").forEach { exam ->
                    FilterChip(
                        selected = selectedExam == exam,
                        onClick = { selectedExam = exam },
                        label = { Text(exam) }
                    )
                }
            }
        }

        items(topics, key = { it.id }) { topic ->
            val state = progressMap[topic.id]
            val isCompleted = state?.completed == true
            val isBookmarked = state?.bookmarked == true

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Checkbox(
                                checked = isCompleted,
                                onCheckedChange = { checked ->
                                    onToggleTopic(topic.id, topic.examType, topic.subject, checked, isBookmarked)
                                }
                            )
                            Column {
                                Text(
                                    text = "${topic.examType} • ${topic.subject} (~${topic.weightageMarks} marks)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SaffronPrimary
                                )
                                Text(
                                    text = if (language == AppLanguage.GU) topic.topicGu else topic.topicEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                onToggleTopic(topic.id, topic.examType, topic.subject, isCompleted, !isBookmarked)
                            },
                            modifier = Modifier.testTag("bookmark_topic_${topic.id}")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Bookmark topic",
                                tint = if (isBookmarked) SaffronPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Subtopics: ${topic.subtopics.joinToString(" • ")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Tip: ${topic.studyTip}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecruitmentsScreen(
    language: AppLanguage,
    remoteRecruitments: List<RecruitmentNotice>
) {
    val context = LocalContext.current
    val merged = remember(remoteRecruitments) {
        val ids = remoteRecruitments.map { it.id }.toSet()
        remoteRecruitments + SeedCatalog.defaultRecruitments.filter { it.id !in ids }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = SaffronPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = localized(language, "Gujarat Recruitment Alerts", "ગુજરાત ભરતી જાહેરાતો"),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            Text(
                text = localized(
                    language,
                    "Official Government links are clearly separated from Academy educational summaries.",
                    "સત્તાવાર સરકારી લિંક્સ અને એકેડેમી શૈક્ષણિક સારાંશ સ્પષ્ટ રીતે અલગ દર્શાવેલ છે."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(merged, key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = item.examType,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = if (item.officialSource) EmeraldSuccess.copy(alpha = 0.14f) else SaffronPrimary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (item.officialSource) "OFFICIAL PORTAL REF" else "ACADEMY SUMMARY",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.officialSource) EmeraldSuccess else SaffronPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${item.department} • Advt: ${item.advtNo}", style = MaterialTheme.typography.bodyMedium)
                    Text("Vacancies: ${item.vacancies} • Last Date: ${item.lastDate}", style = MaterialTheme.typography.bodyMedium)
                    Text("Eligibility: ${item.eligibility}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    if (item.officialUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val parsed = Uri.parse(item.officialUrl.trim())
                                    if (parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, parsed))
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Verify on Official Website")
                        }
                    }
                }
            }
        }
    }
}
