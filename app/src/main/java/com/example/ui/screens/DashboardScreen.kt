package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.localized
import com.example.data.SeedCatalog
import com.example.model.FitnessLog
import com.example.model.RecruitmentNotice
import com.example.model.TargetExam
import com.example.model.TestAttempt
import com.example.model.UserProfile
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SaffronPrimary

@Composable
fun DashboardScreen(
    language: AppLanguage,
    profile: UserProfile?,
    attempts: List<TestAttempt>,
    fitnessLogs: List<FitnessLog>,
    recruitments: List<RecruitmentNotice>,
    isGuestMode: Boolean = false,
    onSignInClick: () -> Unit = {},
    onStartContinueLearning: () -> Unit,
    onOpenTests: () -> Unit,
    onOpenAiSolver: () -> Unit,
    onOpenFitness: () -> Unit,
    onOpenSyllabus: () -> Unit,
    onOpenRecruitments: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenSubscription: () -> Unit
) {
    val targetExam = TargetExam.fromCode(profile?.targetExam)
    val goalMin = (profile?.dailyGoalMinutes ?: 60L).coerceAtLeast(10L)
    val todayMin = profile?.todayStudyMinutes ?: 20L
    val studyProgress = (todayMin.toFloat() / goalMin.toFloat()).coerceIn(0f, 1f)
    val totalTests = profile?.totalTests ?: attempts.size.toLong()
    val avgScore = profile?.avgScore ?: 0.0
    val highestScore = profile?.highestScore ?: 0.0
    val accuracy = profile?.accuracyPercent ?: 0.0
    val isFreeTier = (profile?.subscriptionTier ?: "free") == "free"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isGuestMode) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth().testTag("guest_mode_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = localized(language, "Guest Mode (Limited Access)", "ગેસ્ટ મોડ (મર્યાદિત ઍક્સેસ)"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = localized(
                                    language,
                                    "Explore all tabs & take the 20-Q Demo Test. Sign in to save cloud scores.",
                                    "બધા મોડ્યુલ જુઓ અને ૨૦ પ્રશ્નોનો ડેમો ટેસ્ટ આપો."
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = onSignInClick) {
                            Text(localized(language, "Sign In", "સાઇન ઇન"))
                        }
                    }
                }
            }
        }

        // 1. Hero Welcome & Parade Banner Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = NavyDeep),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box {
                    Image(
                        painter = painterResource(id = R.drawable.img_parade_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.28f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(NavyDeep.copy(alpha = 0.55f), NavyDeep.copy(alpha = 0.92f))
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = localized(
                                        language,
                                        "Jai Hind, ${profile?.username ?: "Cadet"}!",
                                        "જય હિન્દ, ${profile?.username ?: "કેડેટ"}!"
                                    ),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${if (language == AppLanguage.GU) targetExam.displayNameGu else targetExam.displayName} • ${profile?.district ?: "Gandhinagar"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KhakiGold
                                )
                            }
                            Surface(
                                color = if (isFreeTier) SaffronPrimary.copy(alpha = 0.22f) else EmeraldSuccess.copy(alpha = 0.24f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .border(
                                        1.dp,
                                        if (isFreeTier) SaffronPrimary else EmeraldSuccess,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable { onOpenSubscription() }
                            ) {
                                Text(
                                    text = if (isFreeTier) "FREE PLAN" else profile?.subscriptionTier?.uppercase() ?: "PRO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Daily Study Progress + Continue Learning
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp)) {
                                    CircularProgressIndicator(
                                        progress = { studyProgress },
                                        color = SaffronPrimary,
                                        trackColor = Color.White.copy(alpha = 0.2f),
                                        strokeWidth = 5.dp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Text(
                                        text = "${(studyProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = Color.White
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = localized(language, "Daily Study Goal", "દૈનિક અભ્યાસ લક્ષ્ય"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                    Text(
                                        text = "$todayMin / $goalMin min",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = MonoFontFamily,
                                        color = Color.White
                                    )
                                }
                            }

                            Button(
                                onClick = onStartContinueLearning,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SaffronPrimary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("continue_learning_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(localized(language, "Continue", "ચાલુ રાખો"))
                            }
                        }
                    }
                }
            }
        }

        // 2. KPI Metrics Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = localized(language, "Tests", "ટેસ્ટ"),
                    value = "$totalTests",
                    accent = NavyPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = localized(language, "Avg Score", "સરેરાશ"),
                    value = String.format("%.1f", avgScore),
                    accent = SaffronPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = localized(language, "Best", "શ્રેષ્ઠ"),
                    value = String.format("%.1f", highestScore),
                    accent = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = localized(language, "Accuracy", "ચોકસાઈ"),
                    value = "${accuracy.toInt()}%",
                    accent = KhakiGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Quick Module Launchers
        item {
            Text(
                text = localized(language, "Academy Modules", "એકેડેમી મોડ્યુલ્સ"),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    QuickModuleChip(Icons.Default.Quiz, localized(language, "Mock Tests", "મોક ટેસ્ટ"), SaffronPrimary, onOpenTests)
                }
                item {
                    QuickModuleChip(Icons.Default.AutoAwesome, localized(language, "AI Solver", "AI સોલ્વર"), NavyPrimary, onOpenAiSolver)
                }
                item {
                    QuickModuleChip(Icons.Default.MenuBook, localized(language, "Syllabus", "અભ્યાસક્રમ"), Color(0xFF0F766E), onOpenSyllabus)
                }
                item {
                    QuickModuleChip(Icons.Default.DirectionsRun, localized(language, "Physical", "ફિટનેસ"), EmeraldSuccess, onOpenFitness)
                }
                item {
                    QuickModuleChip(Icons.Default.Forum, localized(language, "Community", "સમુદાય"), Color(0xFF4338CA), onOpenCommunity)
                }
                item {
                    QuickModuleChip(Icons.Default.EmojiEvents, localized(language, "Rankings", "રેન્કિંગ"), KhakiGold, onOpenLeaderboard)
                }
            }
        }

        // 4. Weekly Performance Graph + Subject Mastery
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.TrendingUp, contentDescription = null, tint = SaffronPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = localized(language, "Recent Score Trend", "તાજેતરના સ્કોર ગ્રાફ"),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = if (attempts.isEmpty()) "Practice Demo Ready" else "${attempts.size} attempts",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    WeeklyPerformanceChart(attempts = attempts)

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = localized(language, "Subject-wise Readiness", "વિષય મુજબ તૈયારી"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SubjectProgressRow("Indian Constitution", 0.78f, NavyPrimary)
                    SubjectProgressRow("Gujarat GK & History", 0.65f, SaffronPrimary)
                    SubjectProgressRow("Maths & Reasoning", 0.58f, EmeraldSuccess)
                    SubjectProgressRow("Gujarati Grammar", 0.72f, KhakiGold)
                }
            }
        }

        // 5. Pending Tests & Daily Recommendation
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = localized(language, "Recommended Daily Practice", "આજની ભલામણ"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(onClick = onOpenTests) {
                            Text(localized(language, "All Tests", "બધા ટેસ્ટ"))
                        }
                    }
                    SeedCatalog.demoTests.take(2).forEach { bundle ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onOpenTests() }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (language == AppLanguage.GU) bundle.meta.titleGu else bundle.meta.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${bundle.meta.examType} • ${bundle.meta.durationMinutes} min • ${bundle.meta.totalMarks.toInt()} marks",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }

        // 6. Latest Recruitment Alerts & Physical Snapshot
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Campaign, contentDescription = null, tint = SaffronPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = localized(language, "Recruitment Updates", "ભરતી અપડેટ્સ"),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        TextButton(onClick = onOpenRecruitments) {
                            Text(localized(language, "View All", "બધું જુઓ"))
                        }
                    }
                    val notices = if (recruitments.isNotEmpty()) recruitments else SeedCatalog.defaultRecruitments
                    notices.take(2).forEach { notice ->
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(notice.title, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "${notice.examType} • ${notice.vacancies} • ${if (notice.officialSource) "Official Link" else "Academy Summary"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val latestRun = fitnessLogs.firstOrNull { it.activityType == "running" }
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenFitness() }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = SaffronPrimary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = localized(language, "Physical Ground Progress", "શારીરિક કસોટી પ્રગતિ"),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = if (latestRun != null) {
                                        "Last Run: ${latestRun.distanceMeters}m in ${latestRun.durationSeconds / 60}m ${latestRun.durationSeconds % 60}s"
                                    } else {
                                        localized(language, "Log your first 5000m / 1600m run today", "આજે તમારી પ્રથમ દોડ નોંધો")
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Recent Test Results
        if (attempts.isNotEmpty()) {
            item {
                Text(
                    text = localized(language, "Recent Results", "તાજેતરના પરિણામો"),
                    style = MaterialTheme.typography.titleLarge
                )
            }
            items(attempts.take(3), key = { it.id }) { attempt ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(attempt.testTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Correct ${attempt.correctCount} • Wrong ${attempt.incorrectCount} • ${attempt.accuracyPercent.toInt()}% acc",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${attempt.obtainedMarks}/${attempt.totalMarks.toInt()}",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = MonoFontFamily,
                            color = EmeraldSuccess
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = MonoFontFamily,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickModuleChip(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .clickable(onClick = onClick)
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun WeeklyPerformanceChart(attempts: List<TestAttempt>) {
    val scores = if (attempts.isNotEmpty()) {
        attempts.take(7).reversed().map {
            if (it.totalMarks > 0) (it.obtainedMarks / it.totalMarks).toFloat().coerceIn(0.08f, 1f) else 0.1f
        }
    } else {
        listOf(0.42f, 0.55f, 0.60f, 0.52f, 0.68f, 0.74f, 0.80f)
    }

    val barColor = SaffronPrimary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        val count = scores.size.coerceAtLeast(1)
        val slotWidth = size.width / count
        val barWidth = (slotWidth * 0.48f).coerceAtMost(42f)
        scores.forEachIndexed { idx, ratio ->
            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(10f, 10f)
            )
            val barHeight = size.height * ratio
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(10f, 10f)
            )
        }
    }
}

@Composable
private fun SubjectProgressRow(subject: String, progress: Float, color: Color) {
    Column(modifier = Modifier.padding(vertical = 5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(subject, style = MaterialTheme.typography.bodyMedium)
            Text(
                "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = MonoFontFamily,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}
