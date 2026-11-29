package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.localized
import com.example.data.SeedCatalog
import com.example.model.SavedQuestion
import com.example.model.SyllabusProgress
import com.example.model.SyllabusTopicItem
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SaffronPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SavedResourcesScreen(
    language: AppLanguage,
    syllabusProgress: List<SyllabusProgress>,
    savedQuestions: List<SavedQuestion>,
    isGuestMode: Boolean,
    onSignInClick: () -> Unit,
    onToggleTopic: (topicId: String, examId: String, subjectId: String, completed: Boolean, bookmarked: Boolean) -> Unit,
    onRemoveSavedQuestion: (bookmarkId: String) -> Unit,
    onUpdateRevisionNote: (bookmarkId: String, note: String) -> Unit,
    onOpenSyllabus: () -> Unit,
    onOpenTests: () -> Unit,
    cachedSyllabusTopics: List<SyllabusTopicItem> = SeedCatalog.syllabusTopics,
    isOffline: Boolean = false,
    lastSyncedAtMs: Long = 0L,
    onDownloadForOffline: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = All, 1 = Study Material, 2 = Questions
    var searchQuery by remember { mutableStateOf("") }
    var noteEditingTarget by remember { mutableStateOf<SavedQuestion?>(null) }
    var noteDraft by remember { mutableStateOf("") }

    val resolvedTopics = remember(cachedSyllabusTopics) {
        cachedSyllabusTopics.ifEmpty { SeedCatalog.syllabusTopics }
    }
    val progressMap = remember(syllabusProgress) { syllabusProgress.associateBy { it.topicId } }
    val bookmarkedTopics = remember(progressMap, searchQuery, resolvedTopics) {
        val q = searchQuery.trim().lowercase()
        resolvedTopics.filter { topic ->
            val isBookmarked = progressMap[topic.id]?.bookmarked == true
            val matchesSearch = q.isBlank() ||
                topic.topicEn.lowercase().contains(q) ||
                topic.topicGu.lowercase().contains(q) ||
                topic.subject.lowercase().contains(q) ||
                topic.studyTip.lowercase().contains(q)
            isBookmarked && matchesSearch
        }
    }
    val syncTimeLabel = remember(lastSyncedAtMs) {
        if (lastSyncedAtMs > 0L) {
            SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(lastSyncedAtMs))
        } else {
            null
        }
    }

    val filteredQuestions = remember(savedQuestions, searchQuery) {
        val q = searchQuery.trim().lowercase()
        savedQuestions.filter { sq ->
            q.isBlank() ||
                sq.questionEn.lowercase().contains(q) ||
                sq.questionGu.lowercase().contains(q) ||
                sq.subject.lowercase().contains(q) ||
                sq.testTitle.lowercase().contains(q) ||
                sq.revisionNote.lowercase().contains(q)
        }
    }

    val totalSaved = bookmarkedTopics.size + filteredQuestions.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("saved_resources_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = NavyDeep),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(NavyDeep, NavyPrimary)))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bookmarks, contentDescription = null, tint = KhakiGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = localized(language, "Saved Resources", "સાચવેલા સંસાધનો"),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            color = SaffronPrimary.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "$totalSaved saved",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = MonoFontFamily,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = localized(
                            language,
                            "Quick revision vault for bookmarked study material topics and tricky mock test questions.",
                            "મહત્વના અભ્યાસ ટોપિક્સ અને મોક ટેસ્ટ પ્રશ્નોના ઝડપી પુનરાવર્તન માટે."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${bookmarkedTopics.size}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = MonoFontFamily,
                                    color = KhakiGold,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = localized(language, "Study Topics", "અભ્યાસ ટોપિક્સ"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${filteredQuestions.size}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = MonoFontFamily,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = localized(language, "Mock Questions", "મોક પ્રશ્નો"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isGuestMode) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = localized(
                                language,
                                "Guest Mode: Bookmarks stay on this device. Sign in to sync to cloud.",
                                "ગેસ્ટ મોડ: બુકમાર્ક્સ ફક્ત આ ઉપકરણમાં રહેશે. સિંક કરવા સાઇન ઇન કરો."
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onSignInClick) {
                            Text(localized(language, "Sign In", "સાઇન ઇન"))
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isOffline) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saved_offline_cache_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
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
                            else -> NavyPrimary
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isOffline) {
                                localized(
                                    language,
                                    "Offline Vault • Showing $totalSaved cached resources",
                                    "ઓફલાઇન વોલ્ટ • $totalSaved કેશ્ડ સંસાધનો"
                                )
                            } else {
                                localized(
                                    language,
                                    "Offline Cache • $totalSaved resources ready offline",
                                    "ઓફલાઇન કેશ • $totalSaved સંસાધનો તૈયાર"
                                )
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (syncTimeLabel != null) {
                                localized(language, "Last synced: $syncTimeLabel", "છેલ્લું સિંક: $syncTimeLabel")
                            } else {
                                localized(language, "Tap Sync Offline to store locally.", "ડિવાઇસમાં સાચવવા સિંક દબાવો.")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onDownloadForOffline,
                        modifier = Modifier.testTag("saved_download_offline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(localized(language, "Sync Offline", "ઓફલાઇન સિંક"))
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text(localized(language, "Search saved topics, questions, notes...", "સાચવેલા ટોપિક, પ્રશ્નો અથવા નોંધ શોધો...")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saved_search_input")
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("All ($totalSaved)") },
                    modifier = Modifier.testTag("saved_tab_all")
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Study (${bookmarkedTopics.size})") },
                    modifier = Modifier.testTag("saved_tab_study")
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("Questions (${filteredQuestions.size})") },
                    modifier = Modifier.testTag("saved_tab_questions")
                )
            }
        }

        val showTopics = selectedTab == 0 || selectedTab == 1
        val showQuestions = selectedTab == 0 || selectedTab == 2

        if ((showTopics && bookmarkedTopics.isEmpty()) && (showQuestions && filteredQuestions.isEmpty())) {
            item {
                SavedResourcesEmptyState(
                    language = language,
                    onOpenSyllabus = onOpenSyllabus,
                    onOpenTests = onOpenTests
                )
            }
        } else {
            if (showTopics && bookmarkedTopics.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = SaffronPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = localized(language, "Saved Study Material", "સાચવેલ અભ્યાસ સામગ્રી"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                items(bookmarkedTopics, key = { "topic_${it.id}" }) { topic ->
                    val state = progressMap[topic.id]
                    val completed = state?.completed == true
                    SavedStudyTopicCard(
                        language = language,
                        topic = topic,
                        completed = completed,
                        onToggleCompleted = { checked ->
                            onToggleTopic(topic.id, topic.examType, topic.subject, checked, true)
                        },
                        onRemoveBookmark = {
                            onToggleTopic(topic.id, topic.examType, topic.subject, completed, false)
                        }
                    )
                }
            }

            if (showQuestions && filteredQuestions.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Quiz, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = localized(language, "Saved Mock Test Questions", "સાચવેલા મોક ટેસ્ટ પ્રશ્નો"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                items(filteredQuestions, key = { "q_${it.id}" }) { savedQ ->
                    SavedQuestionRevisionCard(
                        language = language,
                        item = savedQ,
                        onEditNote = {
                            noteEditingTarget = savedQ
                            noteDraft = savedQ.revisionNote
                        },
                        onRemoveBookmark = { onRemoveSavedQuestion(savedQ.id) }
                    )
                }
            }

            if (selectedTab == 1 && bookmarkedTopics.isEmpty()) {
                item {
                    SavedResourcesEmptyState(
                        language = language,
                        onOpenSyllabus = onOpenSyllabus,
                        onOpenTests = onOpenTests
                    )
                }
            } else if (selectedTab == 2 && filteredQuestions.isEmpty()) {
                item {
                    SavedResourcesEmptyState(
                        language = language,
                        onOpenSyllabus = onOpenSyllabus,
                        onOpenTests = onOpenTests
                    )
                }
            }
        }
    }

    noteEditingTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { noteEditingTarget = null },
            title = { Text(localized(language, "Revision Note", "પુનરાવર્તન નોંધ")) },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it.take(500) },
                    label = { Text("Personal memory cue or formula") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("revision_note_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateRevisionNote(target.id, noteDraft)
                        noteEditingTarget = null
                    },
                    modifier = Modifier.testTag("save_revision_note_button")
                ) {
                    Text(localized(language, "Save Note", "નોંધ સાચવો"))
                }
            },
            dismissButton = {
                TextButton(onClick = { noteEditingTarget = null }) {
                    Text(localized(language, "Cancel", "રદ કરો"))
                }
            }
        )
    }
}

@Composable
private fun SavedStudyTopicCard(
    language: AppLanguage,
    topic: SyllabusTopicItem,
    completed: Boolean,
    onToggleCompleted: (Boolean) -> Unit,
    onRemoveBookmark: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_topic_card_${topic.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Checkbox(checked = completed, onCheckedChange = onToggleCompleted)
                    Column {
                        Text(
                            text = "${topic.examType} • ${topic.subject} (~${topic.weightageMarks} marks)",
                            style = MaterialTheme.typography.labelMedium,
                            color = SaffronPrimary
                        )
                        Text(
                            text = if (language == AppLanguage.GU) topic.topicGu else topic.topicEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                IconButton(
                    onClick = onRemoveBookmark,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("remove_saved_topic_${topic.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = "Remove topic bookmark",
                        tint = SaffronPrimary
                    )
                }
            }
            Text(
                text = "Subtopics: ${topic.subtopics.joinToString(" • ")}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                color = EmeraldSuccess.copy(alpha = 0.10f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Revision Tip: ${topic.studyTip}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun SavedQuestionRevisionCard(
    language: AppLanguage,
    item: SavedQuestion,
    onEditNote: () -> Unit,
    onRemoveBookmark: () -> Unit
) {
    var showAnswer by remember(item.id) { mutableStateOf(false) }
    val questionText = if (language == AppLanguage.GU && item.questionGu.isNotBlank()) item.questionGu else item.questionEn
    val opts = if (language == AppLanguage.GU && item.optionsGu.any { it.isNotBlank() }) item.optionsGu else item.optionsEn
    val explanation = if (language == AppLanguage.GU && item.explanationGu.isNotBlank()) item.explanationGu else item.explanationEn

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_question_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.subject}${if (item.topic.isNotBlank()) " • ${item.topic}" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SaffronPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = item.testTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(
                        onClick = onEditNote,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "Add revision note",
                            tint = NavyPrimary
                        )
                    }
                    IconButton(
                        onClick = onRemoveBookmark,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("remove_saved_question_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = "Remove question bookmark",
                            tint = SaffronPrimary
                        )
                    }
                }
            }

            Text(
                text = questionText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            opts.forEachIndexed { idx, opt ->
                if (opt.isNotBlank()) {
                    val isCorrect = idx in item.correctIndexSet
                    Surface(
                        color = if (showAnswer && isCorrect) EmeraldSuccess.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${'A' + idx}. $opt",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (showAnswer && isCorrect) EmeraldSuccess else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (showAnswer && isCorrect) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (showAnswer && isCorrect) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Correct option",
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (item.revisionNote.isNotBlank()) {
                Surface(
                    color = KhakiGold.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Note: ${item.revisionNote}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = { showAnswer = !showAnswer },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("toggle_answer_${item.questionId}")
            ) {
                Icon(
                    imageVector = if (showAnswer) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (showAnswer) localized(language, "Hide Answer & Explanation", "જવાબ છુપાવો")
                    else localized(language, "Reveal Answer & Explanation", "જવાબ અને સમજૂતી જુઓ")
                )
            }

            AnimatedVisibility(visible = showAnswer && explanation.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Explanation: $explanation",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedResourcesEmptyState(
    language: AppLanguage,
    onOpenSyllabus: () -> Unit,
    onOpenTests: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_resources_empty")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Default.Bookmarks,
                contentDescription = null,
                tint = SaffronPrimary,
                modifier = Modifier.size(42.dp)
            )
            Text(
                text = localized(language, "No Saved Resources Yet", "હજુ સુધી કોઈ સંસાધન સાચવેલ નથી"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = localized(
                    language,
                    "Bookmark high-weightage syllabus topics or tricky mock test questions to build your personal revision sheet.",
                    "ઝડપી પુનરાવર્તન માટે અભ્યાસક્રમના ટોપિક્સ અથવા મોક ટેસ્ટના પ્રશ્નો બુકમાર્ક કરો."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenSyllabus,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(localized(language, "Study Material", "અભ્યાસક્રમ"))
                }
                Button(
                    onClick = onOpenTests,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(localized(language, "Mock Tests", "મોક ટેસ્ટ"))
                }
            }
        }
    }
}
