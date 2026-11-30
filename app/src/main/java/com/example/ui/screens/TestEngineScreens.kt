package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.example.core.AppLanguage
import com.example.core.MediaAttachmentUtils
import com.example.core.localized
import com.example.data.SeedCatalog
import com.example.model.ExamQuestion
import com.example.model.ExamTestBundle
import com.example.model.ExamTestRecord
import com.example.model.TestCategory
import com.example.ui.components.MockTestTimer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SaffronPrimary
import com.example.viewmodel.ActiveExamSession
import com.example.viewmodel.ExamResultSummary

@Composable
fun TestCategoriesScreen(
    language: AppLanguage,
    isPremiumUser: Boolean,
    remoteTests: List<ExamTestRecord>,
    savedQuestionsCount: Int = 0,
    unlockedTestIds: Set<String> = emptySet(),
    canAccessPaidTests: (ExamTestRecord) -> Boolean = { isPremiumUser || it.id in unlockedTestIds },
    onStartTest: (ExamTestBundle) -> Unit,
    onUpgradeClick: () -> Unit,
    onOpenSavedResources: () -> Unit = {}
) {
    var selectedCategory by remember { mutableStateOf<String?>("ALL") }
    var instructionBundle by remember { mutableStateOf<ExamTestBundle?>(null) }

    val seedIds = remember { SeedCatalog.demoTests.map { it.meta.id }.toSet() }
    val mergedBundles = remember(remoteTests, seedIds) {
        val extraFromAdmin = remoteTests
            .filter { it.id !in seedIds }
            .map { rec ->
                ExamTestBundle(
                    meta = rec,
                    questions = SeedCatalog.demoTests.first().questions
                )
            }
        SeedCatalog.demoTests + extraFromAdmin
    }

    val filtered = remember(selectedCategory, mergedBundles) {
        if (selectedCategory == null || selectedCategory == "ALL") mergedBundles
        else mergedBundles.filter { it.meta.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = localized(language, "Online Examination Center", "ઓનલાઇન પરીક્ષા કેન્દ્ર"),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = localized(
                            language,
                            "Demo, Topic-wise, Subject-wise, Full Mock & Previous Year Papers",
                            "ડેમો, ટોપિક, વિષય મુજબ, ફુલ મોક અને અગાઉના વર્ષના પેપર"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onOpenSavedResources,
                    modifier = Modifier.testTag("open_saved_from_tests_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = SaffronPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Saved ($savedQuestionsCount)")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == "ALL",
                        onClick = { selectedCategory = "ALL" },
                        label = { Text(localized(language, "All", "બધા")) }
                    )
                }
                items(TestCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat.code,
                        onClick = { selectedCategory = cat.code },
                        label = {
                            Text(if (language == AppLanguage.GU) cat.titleGu else cat.title)
                        }
                    )
                }
            }
        }

        items(filtered, key = { it.meta.id }) { bundle ->
            val unlocked = canAccessPaidTests(bundle.meta)
            val locked = bundle.meta.premium && !unlocked
            val adminGrantedOnly = bundle.meta.premium && unlocked && !isPremiumUser
            val qCount = if (bundle.meta.id in seedIds) {
                bundle.questions.size
            } else {
                bundle.meta.questionCount.toInt().coerceAtLeast(1)
            }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("test_card_${bundle.meta.id}")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = bundle.meta.examType,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = bundle.meta.difficulty,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Surface(
                            color = when {
                                adminGrantedOnly -> EmeraldSuccess.copy(alpha = 0.16f)
                                bundle.meta.premium -> SaffronPrimary.copy(alpha = 0.16f)
                                else -> EmeraldSuccess.copy(alpha = 0.16f)
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = when {
                                    adminGrantedOnly -> "ADMIN UNLOCKED"
                                    bundle.meta.premium -> "PREMIUM"
                                    else -> "FREE DEMO"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bundle.meta.premium && !adminGrantedOnly) SaffronPrimary else EmeraldSuccess,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (language == AppLanguage.GU && bundle.meta.titleGu.isNotBlank()) bundle.meta.titleGu else bundle.meta.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val topicPart = if (bundle.meta.topic.isNotBlank()) " (${bundle.meta.topic})" else ""
                    Text(
                        text = "${bundle.meta.subject}$topicPart • $qCount Qs • ${bundle.meta.durationMinutes} min • -${bundle.meta.negativeMarking} neg",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (locked) onUpgradeClick() else instructionBundle = bundle
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (locked) MaterialTheme.colorScheme.tertiary else SaffronPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        if (locked) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(localized(language, "Unlock with Pro", "પ્રો પ્લાનથી અનલોક કરો"))
                        } else {
                            Text(localized(language, "View Instructions & Start", "સૂચનાઓ જુઓ અને શરૂ કરો"))
                        }
                    }
                }
            }
        }
    }

    instructionBundle?.let { bundle ->
        val dialogQCount = if (bundle.meta.id in seedIds) {
            bundle.questions.size
        } else {
            bundle.meta.questionCount.toInt().coerceAtLeast(1)
        }
        AlertDialog(
            onDismissRequest = { instructionBundle = null },
            title = {
                Text(
                    text = localized(language, "Test Instructions", "પરીક્ષાની સૂચનાઓ"),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(bundle.meta.title, fontWeight = FontWeight.Bold)
                    Text("• Duration: ${bundle.meta.durationMinutes} minutes (Auto-submits on timeout)")
                    Text("• Total Marks: ${bundle.meta.totalMarks.toInt()} | Questions: $dialogQCount")
                    Text("• Negative Marking: -${bundle.meta.negativeMarking} per incorrect answer")
                    Text("• You can switch between English and Gujarati anytime during the test.")
                    Text("• Tap 'Mark for Review' to revisit tricky questions before submitting.")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val b = bundle
                        instructionBundle = null
                        onStartTest(b)
                    },
                    modifier = Modifier.testTag("begin_exam_button")
                ) {
                    Text(localized(language, "Begin Exam", "પરીક્ષા શરૂ કરો"))
                }
            },
            dismissButton = {
                TextButton(onClick = { instructionBundle = null }) {
                    Text(localized(language, "Cancel", "રદ કરો"))
                }
            }
        )
    }
}

@Composable
fun LiveExamScreen(
    session: ActiveExamSession,
    initialLanguage: AppLanguage,
    savedQuestionIds: Set<String> = emptySet(),
    onSelectOption: (String, Int, Boolean) -> Unit,
    onToggleReview: (String) -> Unit,
    onToggleBookmarkQuestion: (ExamQuestion) -> Unit = {},
    onNavigateQuestion: (Int) -> Unit,
    onSubmitTest: () -> Unit,
    onAutoSubmit: () -> Unit = onSubmitTest,
    onExitTest: () -> Unit
) {
    var examLang by remember { mutableStateOf(initialLanguage) }
    var showPalette by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(session.isSubmitting) {
        if (session.isSubmitting) {
            showPalette = false
            showSubmitConfirm = false
            showExitConfirm = false
        }
    }

    BackHandler(enabled = !session.isSubmitting) { showExitConfirm = true }

    val questions = session.bundle.questions
    val question = questions[session.currentQuestionIndex]
    val chosen = session.selectedAnswers[question.id].orEmpty()
    val marked = question.id in session.markedForReview

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Top Exam Action Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showExitConfirm = true },
                    enabled = !session.isSubmitting
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit exam")
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = session.bundle.meta.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${session.selectedAnswers.size}/${questions.size} answered • ${session.markedForReview.size} review",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row {
                    IconButton(
                        enabled = !session.isSubmitting,
                        onClick = {
                            examLang = if (examLang == AppLanguage.GU) AppLanguage.EN else AppLanguage.GU
                        }
                    ) {
                        Icon(Icons.Default.Translate, contentDescription = "Toggle question language")
                    }
                    IconButton(
                        enabled = !session.isSubmitting,
                        onClick = { showPalette = true }
                    ) {
                        Icon(Icons.Default.GridView, contentDescription = "Question palette")
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Dedicated On-Screen Countdown Timer with Auto-Submit Trigger
            MockTestTimer(
                sessionKey = session.sessionId,
                remainingSeconds = session.remainingSeconds,
                totalDurationSeconds = session.totalDurationSeconds,
                isSubmitting = session.isSubmitting,
                language = examLang,
                onTimeExpired = onAutoSubmit
            )

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
            progress = { (session.currentQuestionIndex + 1f) / questions.size.coerceAtLeast(1) },
            color = SaffronPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        )

        Spacer(modifier = Modifier.height(10.dp))

        val quickNavState = rememberLazyListState()
        LaunchedEffect(session.currentQuestionIndex) {
            quickNavState.animateScrollToItem(session.currentQuestionIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0)))
        }

        LazyRow(
            state = quickNavState,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("question_quick_strip")
        ) {
            itemsIndexed(questions) { idx, qItem ->
                val isCurrent = idx == session.currentQuestionIndex
                val isAnswered = qItem.id in session.selectedAnswers
                val isMarkedItem = qItem.id in session.markedForReview
                val chipBg = when {
                    isMarkedItem -> SaffronPrimary
                    isAnswered -> EmeraldSuccess
                    isCurrent -> NavyPrimary
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val chipTextColor = if (isMarkedItem || isAnswered || isCurrent) {
                    Color.White
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 36.dp, height = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(chipBg)
                        .then(
                            if (isCurrent) {
                                Modifier.border(2.dp, SaffronPrimary, RoundedCornerShape(10.dp))
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onNavigateQuestion(idx) }
                        .testTag("quick_nav_q_${idx + 1}")
                ) {
                    Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        color = chipTextColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Question Body
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Q ${session.currentQuestionIndex + 1} / ${questions.size} • ${question.subject}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                val isBookmarked = question.id in savedQuestionIds
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onToggleBookmarkQuestion(question) },
                        modifier = Modifier.testTag("bookmark_question_button")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark question for revision",
                            tint = if (isBookmarked) SaffronPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilterChip(
                        selected = marked,
                        onClick = { onToggleReview(question.id) },
                        leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (marked) "Marked" else "Review") }
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (question.questionImageData.isNotBlank()) {
                        ExamAttachmentImage(
                            imageData = question.questionImageData,
                            contentDescription = "Question illustration",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .testTag("live_exam_question_image")
                        )
                    }
                    Text(
                        text = if (examLang == AppLanguage.GU && question.questionGu.isNotBlank()) question.questionGu else question.questionEn,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            val opts = if (examLang == AppLanguage.GU) question.optionsGu else question.optionsEn
            opts.forEachIndexed { idx, optText ->
                val isSelected = idx in chosen
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) SaffronPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) SaffronPrimary else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onSelectOption(question.id, idx, question.multiSelect) }
                        .testTag("option_${idx}")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) SaffronPrimary else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${'A' + idx}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(optText, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }

        // Bottom Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { onNavigateQuestion(session.currentQuestionIndex - 1) },
                enabled = session.currentQuestionIndex > 0,
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("Previous")
            }

            if (session.currentQuestionIndex < questions.lastIndex) {
                Button(
                    onClick = { onNavigateQuestion(session.currentQuestionIndex + 1) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Next")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            } else {
                Button(
                    onClick = { showSubmitConfirm = true },
                    enabled = !session.isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("submit_exam_button")
                ) {
                    Text("Submit Exam")
                }
            }
        }
        }

        if (session.isSubmitting) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(enabled = false) {}
                    .testTag("mock_test_auto_submit_overlay")
            ) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .padding(horizontal = 32.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        CircularProgressIndicator(
                            color = if (session.remainingSeconds <= 0L) CrimsonError else SaffronPrimary
                        )
                        Text(
                            text = if (session.remainingSeconds <= 0L) {
                                localized(examLang, "Time Expired — Auto-Submitting", "સમય સમાપ્ત — ઓટો-સબમિટ થઈ રહ્યું છે")
                            } else {
                                localized(examLang, "Submitting Examination...", "પરીક્ષા સબમિટ થઈ રહી છે...")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = localized(
                                examLang,
                                "Calculating your score card and saving attempt...",
                                "તમારું સ્કોર કાર્ડ તૈયાર થઈ રહ્યું છે..."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showPalette) {
        AlertDialog(
            onDismissRequest = { showPalette = false },
            title = { Text("Question Palette") },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(220.dp)
                ) {
                    itemsIndexed(questions) { idx, q ->
                        val answered = q.id in session.selectedAnswers
                        val isMarked = q.id in session.markedForReview
                        val bg = when {
                            isMarked -> SaffronPrimary
                            answered -> EmeraldSuccess
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .clickable {
                                    onNavigateQuestion(idx)
                                    showPalette = false
                                }
                        ) {
                            Text(
                                text = "${idx + 1}",
                                color = if (answered || isMarked) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showPalette = false
                    showSubmitConfirm = true
                }) {
                    Text("Submit Now")
                }
            }
        )
    }

    if (showSubmitConfirm) {
        val attempted = session.selectedAnswers.size
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("Submit Examination?") },
            text = {
                Text("Answered $attempted of ${questions.size} questions. Marked for review: ${session.markedForReview.size}. Once submitted, answers cannot be edited.")
            },
            confirmButton = {
                Button(onClick = {
                    showSubmitConfirm = false
                    onSubmitTest()
                }) {
                    Text("Confirm Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("Review") }
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Leave Exam?") },
            text = { Text("Your current timer and answers will be discarded if you exit without submitting.") },
            confirmButton = {
                Button(onClick = {
                    showExitConfirm = false
                    onExitTest()
                }) { Text("Exit") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Stay") }
            }
        )
    }
}

@Composable
fun TestResultScreen(
    summary: ExamResultSummary,
    language: AppLanguage,
    candidateName: String = "Cadet",
    isGuestMode: Boolean = false,
    canViewSolutionMedia: Boolean = true,
    savedQuestionIds: Set<String> = emptySet(),
    onToggleBookmarkQuestion: (ExamQuestion) -> Unit = {},
    onSignInClick: () -> Unit = {},
    onDone: () -> Unit
) {
    BackHandler { onDone() }
    val context = LocalContext.current

    val totalMarks = summary.attempt.totalMarks.coerceAtLeast(1.0)
    val scorePercent = ((summary.attempt.obtainedMarks / totalMarks) * 100.0).coerceIn(0.0, 100.0)
    val isQualified = scorePercent >= 40.0
    val grade = when {
        scorePercent >= 85.0 -> "A+"
        scorePercent >= 70.0 -> "A"
        scorePercent >= 55.0 -> "B"
        scorePercent >= 40.0 -> "C"
        else -> "D"
    }
    val mins = summary.attempt.timeConsumedSec / 60L
    val secs = summary.attempt.timeConsumedSec % 60L
    val timeLabel = if (mins > 0) "${mins}m ${secs}s" else "${secs}s"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("score_card_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Official Practice Score Card Hero
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = SaffronPrimary.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = localized(language, "PRACTICE SCORE CARD", "પ્રેક્ટિસ સ્કોર કાર્ડ"),
                                style = MaterialTheme.typography.labelMedium,
                                color = SaffronPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = if (isQualified) EmeraldSuccess.copy(alpha = 0.22f) else CrimsonError.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (isQualified) {
                                    localized(language, "QUALIFIED • GRADE $grade", "ઉત્તીર્ણ • ગ્રેડ $grade")
                                } else {
                                    localized(language, "NEEDS PRACTICE • GRADE $grade", "વધુ મહાવરો • ગ્રેડ $grade")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isQualified) EmeraldSuccess else Color(0xFFFCA5A5),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (summary.autoSubmitted) {
                        Surface(
                            color = SaffronPrimary.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = localized(
                                    language,
                                    "AUTO-SUBMITTED (TIMER EXPIRED)",
                                    "ઓટો-સબમિટ (સમય સમાપ્ત)"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = summary.attempt.testTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${localized(language, "Candidate", "ઉમેદવાર")}: $candidateName • ${summary.bundle.meta.examType} • ${summary.bundle.questions.size} Qs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(94.dp)) {
                            CircularProgressIndicator(
                                progress = { (scorePercent / 100.0).toFloat() },
                                color = if (isQualified) EmeraldSuccess else SaffronPrimary,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                strokeWidth = 8.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${scorePercent.toInt()}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = MonoFontFamily,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = grade,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaffronPrimary
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${summary.attempt.obtainedMarks} / ${summary.attempt.totalMarks.toInt()}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = MonoFontFamily,
                                color = SaffronPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${localized(language, "Accuracy", "ચોકસાઈ")}: ${summary.attempt.accuracyPercent}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Text(
                                text = "${localized(language, "Time Taken", "સમય")}: $timeLabel",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }

                    // 4-Stat Strip
                    Surface(
                        color = Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ScoreCardStat("Correct", "${summary.attempt.correctCount}", EmeraldSuccess)
                            ScoreCardStat("Wrong", "${summary.attempt.incorrectCount}", Color(0xFFFCA5A5))
                            ScoreCardStat("Skipped", "${summary.attempt.unattemptedCount}", Color.White.copy(alpha = 0.8f))
                            ScoreCardStat("Neg. Ded.", "-${String.format("%.2f", summary.negativeDeduction)}", SaffronPrimary)
                        }
                    }
                }
            }
        }

        // 2. Subject-wise Marks Breakdown
        if (summary.subjectBreakdown.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = localized(language, "Subject-wise Score Card", "વિષય મુજબ સ્કોર કાર્ડ"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        summary.subjectBreakdown.entries.forEach { (subject, pair) ->
                            val correctCount = pair.first
                            val totalCount = pair.second.coerceAtLeast(1)
                            val ratio = (correctCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(subject, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = "$correctCount / $totalCount (${(ratio * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = MonoFontFamily,
                                        color = if (ratio >= 0.5f) EmeraldSuccess else SaffronPrimary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = if (ratio >= 0.5f) EmeraldSuccess else SaffronPrimary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Guest Conversion Card
        if (isGuestMode) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = SaffronPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = localized(language, "Save This Score Card to Cloud", "આ સ્કોર કાર્ડ ક્લાઉડમાં સાચવો"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = localized(
                                language,
                                "You completed this test in Guest Mode. Sign in with Google to save your progress permanently and join official Academy ranks.",
                                "તમે આ ટેસ્ટ ગેસ્ટ મોડમાં પૂર્ણ કર્યો છે. તમારો સ્કોર સાચવવા અને રેન્કિંગમાં જોડાવા Google થી સાઇન ઇન કરો."
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = onSignInClick,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(localized(language, "Sign in with Google to Save Score", "સ્કોર સાચવવા Google સાઇન ઇન કરો"))
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = localized(language, "Detailed Solutions & Explanations", "વિગતવાર ઉકેલ અને સમજૂતી"),
                style = MaterialTheme.typography.titleLarge
            )
        }

        itemsIndexed(summary.bundle.questions) { index, q ->
            val userAns = summary.selectedAnswers[q.id].orEmpty()
            val isCorrect = userAns == q.correctIndexSet
            val isSkipped = userAns.isEmpty()
            val opts = if (language == AppLanguage.GU) q.optionsGu else q.optionsEn
            val correctLabels = q.correctIndexSet.joinToString { idx ->
                "${'A' + idx}. ${opts.getOrElse(idx) { "" }}"
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Q${index + 1} • ${q.subject}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        val isSaved = q.id in savedQuestionIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = when {
                                    isSkipped -> "Unattempted"
                                    isCorrect -> "Correct"
                                    else -> "Incorrect"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isSkipped -> MaterialTheme.colorScheme.onSurfaceVariant
                                    isCorrect -> EmeraldSuccess
                                    else -> CrimsonError
                                }
                            )
                            IconButton(
                                onClick = { onToggleBookmarkQuestion(q) },
                                modifier = Modifier.testTag("result_bookmark_${q.id}")
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Save question to Saved Resources",
                                    tint = if (isSaved) SaffronPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (q.questionImageData.isNotBlank()) {
                        ExamAttachmentImage(
                            imageData = q.questionImageData,
                            contentDescription = "Question image",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Text(
                        text = if (language == AppLanguage.GU && q.questionGu.isNotBlank()) q.questionGu else q.questionEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("Correct Answer: $correctLabels", color = EmeraldSuccess, style = MaterialTheme.typography.bodyMedium)
                    val explanationText = if (language == AppLanguage.GU && q.explanationGu.isNotBlank()) {
                        q.explanationGu
                    } else {
                        q.explanationEn
                    }
                    if (explanationText.isNotBlank()) {
                        Text(
                            text = explanationText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val hasSolutionMedia = q.solutionImageData.isNotBlank() ||
                        q.solutionPdfUrl.isNotBlank() ||
                        q.solutionLinkUrl.isNotBlank()
                    if (hasSolutionMedia) {
                        Spacer(modifier = Modifier.height(4.dp))
                        if (canViewSolutionMedia) {
                            if (q.solutionImageData.isNotBlank()) {
                                ExamAttachmentImage(
                                    imageData = q.solutionImageData,
                                    contentDescription = "Solution diagram",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 220.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .testTag("result_solution_image_${q.id}")
                                )
                            }
                            if (q.solutionPdfUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        MediaAttachmentUtils.openPdfAttachment(
                                            context = context,
                                            pdfDataOrUrl = q.solutionPdfUrl,
                                            fileName = q.solutionPdfName
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("result_solution_pdf_${q.id}")
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = SaffronPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Solution PDF (${q.solutionPdfName.ifBlank { "Notes.pdf" }})")
                                }
                            }
                            if (q.solutionLinkUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { MediaAttachmentUtils.openExternalHttpsLink(context, q.solutionLinkUrl) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("result_solution_link_${q.id}")
                                ) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Reference Link")
                                }
                            }
                        } else {
                            Surface(
                                color = SaffronPrimary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Description, contentDescription = null, tint = SaffronPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Upgrade to a pack with Solution PDFs & Media to view attached photo, PDF, or study link.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("score_card_done_button")
            ) {
                Text(localized(language, "Back to Tests & Leaderboard", "પાછા જાઓ"))
            }
        }
    }
}

@Composable
private fun ExamAttachmentImage(
    imageData: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val trimmed = imageData.trim()
    if (trimmed.startsWith("https://", ignoreCase = true)) {
        AsyncImage(
            model = trimmed,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        val bitmap = remember(trimmed) { MediaAttachmentUtils.decodeImageDataUri(trimmed) }
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun ScoreCardStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = MonoFontFamily,
            color = color,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f)
        )
    }
}
