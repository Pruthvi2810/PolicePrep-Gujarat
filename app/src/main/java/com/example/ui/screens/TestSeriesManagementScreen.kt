package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.MediaAttachmentUtils
import com.example.model.ExamQuestion
import com.example.model.ExamTestRecord
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaffronPrimary

private data class QuestionDraft(
    val id: String,
    val subject: String = "General Knowledge",
    val topic: String = "",
    val questionEn: String = "",
    val questionGu: String = "",
    val questionImageData: String = "",
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctIndex: Int = 0,
    val explanationEn: String = "",
    val explanationGu: String = "",
    val solutionImageData: String = "",
    val solutionPdfUrl: String = "",
    val solutionPdfName: String = "",
    val solutionLinkUrl: String = ""
) {
    fun toExamQuestion(orderIndex: Int, fallbackSubject: String, fallbackTopic: String): ExamQuestion = ExamQuestion(
        id = id.ifBlank { "q_${orderIndex + 1}" },
        orderIndex = orderIndex,
        subject = subject.ifBlank { fallbackSubject },
        topic = topic.ifBlank { fallbackTopic },
        questionEn = questionEn.trim().ifBlank { "Question ${orderIndex + 1}" },
        questionGu = questionGu.trim(),
        questionImageData = questionImageData,
        optionsEn = listOf(
            optionA.trim().ifBlank { "Option A" },
            optionB.trim().ifBlank { "Option B" },
            optionC.trim().ifBlank { "Option C" },
            optionD.trim().ifBlank { "Option D" }
        ),
        optionsGu = listOf(
            optionA.trim().ifBlank { "વિકલ્પ A" },
            optionB.trim().ifBlank { "વિકલ્પ B" },
            optionC.trim().ifBlank { "વિકલ્પ C" },
            optionD.trim().ifBlank { "વિકલ્પ D" }
        ),
        correctIndices = listOf(correctIndex.coerceIn(0, 3)),
        multiSelect = false,
        explanationEn = explanationEn.trim(),
        explanationGu = explanationGu.trim(),
        solutionImageData = solutionImageData,
        solutionPdfUrl = solutionPdfUrl.trim(),
        solutionPdfName = solutionPdfName.trim(),
        solutionLinkUrl = MediaAttachmentUtils.sanitizeHttpsUrl(solutionLinkUrl)
    )

    companion object {
        fun fromExamQuestion(q: ExamQuestion): QuestionDraft = QuestionDraft(
            id = q.id,
            subject = q.subject,
            topic = q.topic,
            questionEn = q.questionEn,
            questionGu = q.questionGu,
            questionImageData = q.questionImageData,
            optionA = q.optionsEn.getOrElse(0) { "" },
            optionB = q.optionsEn.getOrElse(1) { "" },
            optionC = q.optionsEn.getOrElse(2) { "" },
            optionD = q.optionsEn.getOrElse(3) { "" },
            correctIndex = q.correctIndices.firstOrNull()?.coerceIn(0, 3) ?: 0,
            explanationEn = q.explanationEn,
            explanationGu = q.explanationGu,
            solutionImageData = q.solutionImageData,
            solutionPdfUrl = q.solutionPdfUrl,
            solutionPdfName = q.solutionPdfName,
            solutionLinkUrl = q.solutionLinkUrl
        )
    }
}

@Composable
fun TestSeriesManagementScreen(
    allTests: List<ExamTestRecord>,
    selectedTestQuestions: List<ExamQuestion>,
    isLoadingQuestions: Boolean,
    onSeedDemoTest: () -> Unit,
    onPublishCustomTest: (ExamTestRecord, List<ExamQuestion>) -> Unit,
    onLoadTestQuestions: (String) -> Unit,
    onSaveQuestionAndSolution: (String, ExamQuestion) -> Unit
) {
    var mode by remember { mutableStateOf("CREATE") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("test_series_management_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == "CREATE",
                    onClick = { mode = "CREATE" },
                    label = { Text("+ New Test Series") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_mode_new_test")
                )
                FilterChip(
                    selected = mode == "EDIT_SOLUTIONS",
                    onClick = { mode = "EDIT_SOLUTIONS" },
                    label = { Text("Edit Qs & Solutions (${allTests.size})") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_mode_edit_solutions")
                )
            }
        }

        if (mode == "CREATE") {
            item {
                NewTestSeriesCard(
                    onPublishCustomTest = onPublishCustomTest,
                    onSeedDemoTest = onSeedDemoTest
                )
            }
        } else {
            item {
                EditTestSolutionsCard(
                    allTests = allTests,
                    selectedTestQuestions = selectedTestQuestions,
                    isLoadingQuestions = isLoadingQuestions,
                    onLoadTestQuestions = onLoadTestQuestions,
                    onSaveQuestionAndSolution = onSaveQuestionAndSolution
                )
            }
        }
    }
}

@Composable
private fun NewTestSeriesCard(
    onPublishCustomTest: (ExamTestRecord, List<ExamQuestion>) -> Unit,
    onSeedDemoTest: () -> Unit
) {
    var testTitle by remember { mutableStateOf("") }
    var testExam by remember { mutableStateOf("PSI") }
    var testCategory by remember { mutableStateOf("TOPIC") }
    var testSubject by remember { mutableStateOf("Indian Constitution") }
    var testTopic by remember { mutableStateOf("") }
    var testDifficulty by remember { mutableStateOf("Medium") }
    var durationMin by remember { mutableIntStateOf(15) }
    var negativeMarking by remember { mutableDoubleStateOf(0.25) }
    var isPaid by remember { mutableStateOf(true) }
    var questionCount by remember { mutableIntStateOf(5) }
    var questionCountText by remember { mutableStateOf("5") }
    var currentIdx by remember { mutableIntStateOf(0) }

    var drafts by remember {
        mutableStateOf(List(5) { idx -> QuestionDraft(id = "q_${idx + 1}") })
    }

    fun resizeDrafts(newCount: Int) {
        val clamped = newCount.coerceIn(1, 100)
        questionCount = clamped
        questionCountText = clamped.toString()
        drafts = List(clamped) { idx ->
            drafts.getOrNull(idx) ?: QuestionDraft(id = "q_${idx + 1}")
        }
        if (currentIdx >= clamped) currentIdx = clamped - 1
    }

    val activeDraft = drafts[currentIdx.coerceIn(0, drafts.lastIndex)]
    fun updateActiveDraft(transform: (QuestionDraft) -> QuestionDraft) {
        val idx = currentIdx.coerceIn(0, drafts.lastIndex)
        drafts = drafts.toMutableList().also { it[idx] = transform(it[idx]) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "1. Syllabus & Topic-Wise Test Setup",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text("Syllabus / Exam", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("PSI", "LRD", "JAIL_SEPOY", "GPSC", "GSSSB")) { ex ->
                        FilterChip(selected = testExam == ex, onClick = { testExam = ex }, label = { Text(ex) })
                    }
                }

                Text("Test Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val cats = listOf(
                        "TOPIC" to "Topic-wise",
                        "SUBJECT" to "Subject-wise",
                        "FULL_MOCK" to "Full Mock",
                        "PYQ" to "PYQ",
                        "DEMO" to "Free Demo"
                    )
                    items(cats) { (code, label) ->
                        FilterChip(
                            selected = testCategory == code,
                            onClick = {
                                testCategory = code
                                if (code == "DEMO") isPaid = false
                            },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = testTitle,
                    onValueChange = { if (it.length <= 140) testTitle = it },
                    label = { Text("Test Series Title*") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_test_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = testSubject,
                        onValueChange = { if (it.length <= 80) testSubject = it },
                        label = { Text("Subject*") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = testTopic,
                        onValueChange = { if (it.length <= 100) testTopic = it },
                        label = { Text("Syllabus Topic") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Number of Questions (1 - 100)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { resizeDrafts(questionCount - 1) },
                        modifier = Modifier.testTag("admin_q_count_minus")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease question count")
                    }
                    OutlinedTextField(
                        value = questionCountText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            questionCountText = digits
                            digits.toIntOrNull()?.let { parsed ->
                                if (parsed in 1..100) {
                                    questionCount = parsed
                                    drafts = List(parsed) { idx ->
                                        drafts.getOrNull(idx) ?: QuestionDraft(id = "q_${idx + 1}")
                                    }
                                    if (currentIdx >= parsed) currentIdx = parsed - 1
                                }
                            }
                        },
                        label = { Text("Qs") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .width(84.dp)
                            .testTag("admin_q_count_input")
                    )
                    IconButton(
                        onClick = { resizeDrafts(questionCount + 1) },
                        modifier = Modifier.testTag("admin_q_count_plus")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase question count")
                    }
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(listOf(5, 10, 15, 20, 30, 50)) { preset ->
                            FilterChip(
                                selected = questionCount == preset,
                                onClick = { resizeDrafts(preset) },
                                label = { Text("$preset") }
                            )
                        }
                    }
                }

                Text("Duration (Minutes) & Negative Marking", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(10, 15, 20, 30, 60, 90)) { mins ->
                        FilterChip(
                            selected = durationMin == mins,
                            onClick = { durationMin = mins },
                            label = { Text("${mins}m") }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(0.0 to "No Negative", 0.25 to "-0.25", 0.33 to "-0.33")) { (neg, label) ->
                        FilterChip(
                            selected = kotlin.math.abs(negativeMarking - neg) < 0.01,
                            onClick = { negativeMarking = neg },
                            label = { Text(label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf("Easy", "Medium", "Hard").forEach { diff ->
                            FilterChip(selected = testDifficulty == diff, onClick = { testDifficulty = diff }, label = { Text(diff) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Paid", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.width(4.dp))
                        Switch(checked = isPaid, onCheckedChange = { isPaid = it })
                    }
                }
            }
        }

        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "2. Question & Media Editor (Q${currentIdx + 1} / $questionCount)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(drafts) { idx, q ->
                        val hasContent = q.questionEn.isNotBlank() || q.questionImageData.isNotBlank()
                        FilterChip(
                            selected = idx == currentIdx,
                            onClick = { currentIdx = idx },
                            label = { Text(if (hasContent) "Q${idx + 1} ✓" else "Q${idx + 1}") }
                        )
                    }
                }

                QuestionAndSolutionEditorFields(
                    draft = activeDraft,
                    onChange = { updated -> updateActiveDraft { updated } }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (currentIdx > 0) currentIdx-- },
                        enabled = currentIdx > 0,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) { Text("Prev Q") }
                    OutlinedButton(
                        onClick = { if (currentIdx < drafts.lastIndex) currentIdx++ },
                        enabled = currentIdx < drafts.lastIndex,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) { Text("Next Q") }
                }

                val canPublish = testTitle.trim().length >= 3 && testSubject.trim().length >= 2
                Button(
                    onClick = {
                        val builtQuestions = drafts.mapIndexed { idx, d ->
                            d.toExamQuestion(idx, testSubject.trim(), testTopic.trim())
                        }
                        val meta = ExamTestRecord(
                            title = testTitle.trim(),
                            titleGu = testTitle.trim(),
                            category = testCategory,
                            examType = testExam,
                            subject = testSubject.trim(),
                            topic = testTopic.trim(),
                            difficulty = testDifficulty,
                            durationMinutes = durationMin.toLong().coerceIn(5L, 180L),
                            totalMarks = builtQuestions.size.toDouble(),
                            negativeMarking = negativeMarking,
                            premium = isPaid,
                            published = true,
                            questionCount = builtQuestions.size.toLong()
                        )
                        onPublishCustomTest(meta, builtQuestions)
                        testTitle = ""
                        resizeDrafts(5)
                        drafts = List(5) { idx -> QuestionDraft(id = "q_${idx + 1}") }
                        currentIdx = 0
                    },
                    enabled = canPublish,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("admin_publish_custom_test_button")
                ) {
                    Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Publish Test Series ($questionCount Qs • ${durationMin}m)")
                }

                OutlinedButton(
                    onClick = onSeedDemoTest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_seed_demo_test_button")
                ) { Text("Quick Action: Seed 20-Q Demo Mock Test") }
            }
        }
    }
}

@Composable
private fun EditTestSolutionsCard(
    allTests: List<ExamTestRecord>,
    selectedTestQuestions: List<ExamQuestion>,
    isLoadingQuestions: Boolean,
    onLoadTestQuestions: (String) -> Unit,
    onSaveQuestionAndSolution: (String, ExamQuestion) -> Unit
) {
    var selectedTestId by remember(allTests) {
        mutableStateOf(
            if (allTests.any { it.id == "" }) "" else allTests.firstOrNull()?.id.orEmpty()
        )
    }
    LaunchedEffect(allTests) {
        if (selectedTestId.isBlank() && allTests.isNotEmpty()) {
            selectedTestId = allTests.first().id
        } else if (selectedTestId.isNotBlank() && allTests.none { it.id == selectedTestId }) {
            selectedTestId = allTests.firstOrNull()?.id.orEmpty()
        }
    }

    var selectedQuestionIdx by remember(selectedTestId) { mutableIntStateOf(0) }
    var addingNewQuestion by remember(selectedTestId) { mutableStateOf(false) }

    LaunchedEffect(selectedTestId) {
        if (selectedTestId.isNotBlank()) {
            onLoadTestQuestions(selectedTestId)
        }
    }

    val currentQuestion = if (addingNewQuestion) null else selectedTestQuestions.getOrNull(selectedQuestionIdx)
    val selectedTest = allTests.firstOrNull { it.id == selectedTestId }
    var draft by remember(currentQuestion, selectedTestId, addingNewQuestion, selectedTestQuestions.size) {
        mutableStateOf(
            when {
                addingNewQuestion -> QuestionDraft(
                    id = "q_${selectedTestQuestions.size + 1}",
                    subject = selectedTest?.subject ?: "General Knowledge",
                    topic = selectedTest?.topic.orEmpty()
                )
                currentQuestion != null -> QuestionDraft.fromExamQuestion(currentQuestion)
                else -> null
            }
        )
    }

    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Upload / Edit Question Media, PDF & Study Links",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (allTests.isEmpty()) {
                Text(
                    text = "No published tests in Firestore yet. Publish a new test or seed the Demo Test first.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text("Select Test Series", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(allTests, key = { it.id }) { test ->
                        FilterChip(
                            selected = selectedTestId == test.id,
                            onClick = {
                                selectedTestId = test.id
                                selectedQuestionIdx = 0
                                addingNewQuestion = false
                            },
                            label = {
                                val badge = if (test.premium) "PAID" else "FREE"
                                Text("${test.title} ($badge • ${test.questionCount} Qs)")
                            }
                        )
                    }
                }

                if (isLoadingQuestions) {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedTestQuestions.isEmpty()) "No questions yet" else "Pick Question (${selectedTestQuestions.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedButton(
                            onClick = { addingNewQuestion = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_add_question_to_existing_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Q${selectedTestQuestions.size + 1}")
                        }
                    }

                    if (selectedTestQuestions.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            itemsIndexed(selectedTestQuestions) { idx, q ->
                                val hasMedia = q.solutionImageData.isNotBlank() ||
                                    q.solutionPdfUrl.isNotBlank() ||
                                    q.solutionLinkUrl.isNotBlank() ||
                                    q.questionImageData.isNotBlank()
                                FilterChip(
                                    selected = !addingNewQuestion && selectedQuestionIdx == idx,
                                    onClick = {
                                        addingNewQuestion = false
                                        selectedQuestionIdx = idx
                                    },
                                    label = { Text(if (hasMedia) "Q${idx + 1} ★" else "Q${idx + 1}") }
                                )
                            }
                        }
                    }

                    draft?.let { d ->
                        QuestionAndSolutionEditorFields(
                            draft = d,
                            onChange = { draft = it }
                        )
                        Button(
                            onClick = {
                                val targetOrder = if (addingNewQuestion) {
                                    (selectedTestQuestions.maxOfOrNull { it.orderIndex } ?: -1) + 1
                                } else {
                                    currentQuestion?.orderIndex ?: selectedQuestionIdx
                                }
                                val updated = d.toExamQuestion(
                                    orderIndex = targetOrder,
                                    fallbackSubject = selectedTest?.subject ?: "General Knowledge",
                                    fallbackTopic = selectedTest?.topic.orEmpty()
                                )
                                onSaveQuestionAndSolution(selectedTestId, updated)
                                if (addingNewQuestion) {
                                    addingNewQuestion = false
                                    selectedQuestionIdx = selectedTestQuestions.size
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_save_solution_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (addingNewQuestion) "Add Question & Solution to Test" else "Save Question & Solution Media")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionAndSolutionEditorFields(
    draft: QuestionDraft,
    onChange: (QuestionDraft) -> Unit
) {
    val context = LocalContext.current
    var attachmentFeedback by remember { mutableStateOf<String?>(null) }

    val questionImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = MediaAttachmentUtils.encodeImageUriToDataUri(context, uri)
            if (encoded != null) {
                attachmentFeedback = null
                onChange(draft.copy(questionImageData = encoded))
            } else {
                attachmentFeedback = "Could not process question image. Try a smaller photo."
            }
        }
    }

    val solutionImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = MediaAttachmentUtils.encodeImageUriToDataUri(context, uri)
            if (encoded != null) {
                attachmentFeedback = null
                onChange(draft.copy(solutionImageData = encoded))
            } else {
                attachmentFeedback = "Could not process solution photo. Try a smaller photo."
            }
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val res = MediaAttachmentUtils.readPdfFromUri(context, uri)
            if (res.errorMessage != null) {
                attachmentFeedback = res.errorMessage
            } else {
                attachmentFeedback = null
                onChange(draft.copy(solutionPdfUrl = res.dataOrUrl, solutionPdfName = res.fileName))
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = draft.questionEn,
            onValueChange = { if (it.length <= 2000) onChange(draft.copy(questionEn = it)) },
            label = { Text("Question Text*") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_question_text_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = {
                    questionImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("admin_upload_question_image_button")
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (draft.questionImageData.isBlank()) "Upload Question Image" else "Change Q Image")
            }
            if (draft.questionImageData.isNotBlank()) {
                IconButton(onClick = { onChange(draft.copy(questionImageData = "")) }) {
                    Icon(Icons.Default.Close, contentDescription = "Remove question image")
                }
            }
        }
        MediaAttachmentUtils.decodeImageDataUri(draft.questionImageData)?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Question image preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft.optionA,
                onValueChange = { onChange(draft.copy(optionA = it)) },
                label = { Text("Option A") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = draft.optionB,
                onValueChange = { onChange(draft.copy(optionB = it)) },
                label = { Text("Option B") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft.optionC,
                onValueChange = { onChange(draft.copy(optionC = it)) },
                label = { Text("Option C") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = draft.optionD,
                onValueChange = { onChange(draft.copy(optionD = it)) },
                label = { Text("Option D") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Correct:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            listOf("A", "B", "C", "D").forEachIndexed { idx, letter ->
                FilterChip(
                    selected = draft.correctIndex == idx,
                    onClick = { onChange(draft.copy(correctIndex = idx)) },
                    label = { Text(letter) }
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Question Solution & Attachments", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = draft.explanationEn,
                    onValueChange = { if (it.length <= 2000) onChange(draft.copy(explanationEn = it)) },
                    label = { Text("Solution Explanation") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            solutionImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_upload_solution_image_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (draft.solutionImageData.isBlank()) "Solution Photo" else "Change Photo")
                    }
                    OutlinedButton(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_upload_solution_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (draft.solutionPdfUrl.isBlank()) "Upload PDF" else "Replace PDF")
                    }
                }

                MediaAttachmentUtils.decodeImageDataUri(draft.solutionImageData)?.let { bmp ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Solution photo preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .height(100.dp)
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        IconButton(onClick = { onChange(draft.copy(solutionImageData = "")) }) {
                            Icon(Icons.Default.Close, contentDescription = "Remove solution photo")
                        }
                    }
                }

                if (draft.solutionPdfUrl.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "PDF attached: ${draft.solutionPdfName.ifBlank { "HTTPS PDF Link" }}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = MonoFontFamily,
                            color = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (!MediaAttachmentUtils.openPdfAttachment(context, draft.solutionPdfUrl, draft.solutionPdfName)) {
                                attachmentFeedback = "Unable to open PDF preview on this device."
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Preview attached PDF", tint = EmeraldSuccess)
                        }
                        IconButton(onClick = { onChange(draft.copy(solutionPdfUrl = "", solutionPdfName = "")) }) {
                            Icon(Icons.Default.Close, contentDescription = "Remove PDF")
                        }
                    }
                }

                val isInlinePdf = draft.solutionPdfUrl.startsWith("data:application/pdf", ignoreCase = true)
                val pdfLinkFieldVal = if (isInlinePdf) "" else draft.solutionPdfUrl
                val pdfLinkInvalid = pdfLinkFieldVal.isNotBlank() && MediaAttachmentUtils.sanitizeHttpsUrl(pdfLinkFieldVal).isEmpty()
                OutlinedTextField(
                    value = pdfLinkFieldVal,
                    onValueChange = { url ->
                        onChange(
                            draft.copy(
                                solutionPdfUrl = url,
                                solutionPdfName = if (url.isBlank()) "" else "External PDF"
                            )
                        )
                    },
                    label = { Text("Or Paste Solution PDF Link (https://...)") },
                    isError = pdfLinkInvalid,
                    supportingText = if (pdfLinkInvalid) {
                        { Text("Use a valid https:// URL without spaces") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val studyLinkInvalid = draft.solutionLinkUrl.isNotBlank() &&
                    MediaAttachmentUtils.sanitizeHttpsUrl(draft.solutionLinkUrl).isEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft.solutionLinkUrl,
                        onValueChange = { if (it.length <= 400) onChange(draft.copy(solutionLinkUrl = it)) },
                        label = { Text("Reference / Study Link (https://...)") },
                        isError = studyLinkInvalid,
                        supportingText = if (studyLinkInvalid) {
                            { Text("Link must start with https://") }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_solution_link_input")
                    )
                    if (MediaAttachmentUtils.sanitizeHttpsUrl(draft.solutionLinkUrl).isNotEmpty()) {
                        IconButton(onClick = {
                            if (!MediaAttachmentUtils.openExternalHttpsLink(context, draft.solutionLinkUrl)) {
                                attachmentFeedback = "Unable to open reference link."
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Test open reference link", tint = SaffronPrimary)
                        }
                    }
                }

                attachmentFeedback?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                }
            }
        }
    }
}
