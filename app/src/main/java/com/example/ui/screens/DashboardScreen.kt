package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.model.AcademyNotification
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun DashboardScreen(
    language: AppLanguage,
    profile: UserProfile?,
    attempts: List<TestAttempt>,
    fitnessLogs: List<FitnessLog>,
    recruitments: List<RecruitmentNotice>,
    notifications: List<AcademyNotification> = emptyList(),
    unreadNotificationsCount: Int = 0,
    isGuestMode: Boolean = false,
    onSignInClick: () -> Unit = {},
    onStartContinueLearning: () -> Unit,
    onOpenTests: () -> Unit,
    onOpenAiSolver: () -> Unit,
    onOpenFitness: () -> Unit,
    onOpenSyllabus: () -> Unit,
    onOpenRecruitments: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenForum: () -> Unit = {},
    onOpenSavedResources: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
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

        notifications.firstOrNull()?.let { latestNotice ->
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (unreadNotificationsCount > 0) {
                            SaffronPrimary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenNotifications() }
                        .testTag("dashboard_latest_announcement_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SaffronPrimary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Academy Announcement",
                                tint = SaffronPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (unreadNotificationsCount > 0) {
                                        localized(language, "NEW ANNOUNCEMENT ($unreadNotificationsCount)", "નવી સૂચના ($unreadNotificationsCount)")
                                    } else {
                                        localized(language, "ACADEMY ANNOUNCEMENT", "એકેડેમી સૂચના")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaffronPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = latestNotice.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = latestNotice.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open notifications",
                            tint = SaffronPrimary,
                            modifier = Modifier.size(18.dp)
                        )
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
                    QuickModuleChip(
                        Icons.Default.QuestionAnswer,
                        localized(language, "Forum", "ફોરમ"),
                        Color(0xFF0284C7),
                        onOpenForum,
                        modifier = Modifier.testTag("quick_chip_forum")
                    )
                }
                item {
                    QuickModuleChip(
                        Icons.Default.Bookmarks,
                        localized(language, "Saved", "સાચવેલ"),
                        Color(0xFFB45309),
                        onOpenSavedResources,
                        modifier = Modifier.testTag("quick_chip_saved")
                    )
                }
                item {
                    QuickModuleChip(Icons.Default.Forum, localized(language, "Community", "સમુદાય"), Color(0xFF4338CA), onOpenCommunity)
                }
                item {
                    QuickModuleChip(
                        Icons.Default.EmojiEvents,
                        localized(language, "Toppers", "ટોપર્સ"),
                        KhakiGold,
                        onOpenLeaderboard,
                        modifier = Modifier.testTag("quick_chip_toppers")
                    )
                }
            }
        }

        // 4. Performance Trends Card (2, 7, 15, 30, 60 Days) + Subject Readiness
        item {
            PerformanceTrendsCard(
                language = language,
                attempts = attempts,
                onStartMockTest = onOpenTests
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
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
private fun QuickModuleChip(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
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

internal data class PerformanceTrendPoint(
    val attempt: TestAttempt,
    val timestampMs: Long,
    val percentScore: Double,
    val obtainedMarks: Double,
    val dateLabel: String
)

internal val PERFORMANCE_TREND_WINDOWS = listOf(2, 7, 15, 30, 60)

internal fun filterAttemptsForWindow(
    attempts: List<TestAttempt>,
    days: Int,
    nowMillis: Long = System.currentTimeMillis()
): List<PerformanceTrendPoint> {
    val windowStartMs = nowMillis - days.toLong() * 86_400_000L
    val dateFmt = SimpleDateFormat(if (days <= 2) "dd MMM HH:mm" else "dd MMM", Locale.US)
    return attempts.mapNotNull { attempt ->
        val ts = (attempt.createdAt ?: attempt.updatedAt)?.toDate()?.time ?: return@mapNotNull null
        if (ts < windowStartMs || ts > nowMillis + 60_000L) return@mapNotNull null
        val pct = if (attempt.totalMarks > 0.0) {
            ((attempt.obtainedMarks / attempt.totalMarks) * 100.0).coerceIn(0.0, 100.0)
        } else {
            attempt.accuracyPercent.coerceIn(0.0, 100.0)
        }
        PerformanceTrendPoint(
            attempt = attempt,
            timestampMs = ts,
            percentScore = pct,
            obtainedMarks = attempt.obtainedMarks,
            dateLabel = dateFmt.format(Date(ts))
        )
    }.sortedBy { it.timestampMs }
}

@Composable
private fun PerformanceTrendsCard(
    language: AppLanguage,
    attempts: List<TestAttempt>,
    onStartMockTest: () -> Unit
) {
    var selectedDays by remember { mutableIntStateOf(30) }
    var usePercentageMetric by remember { mutableStateOf(true) }
    val points = remember(attempts, selectedDays) {
        filterAttemptsForWindow(attempts = attempts, days = selectedDays)
    }
    var selectedIndex by remember(points) { mutableIntStateOf((points.size - 1).coerceAtLeast(0)) }

    LaunchedEffect(points.size) {
        selectedIndex = (points.size - 1).coerceAtLeast(0)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("performance_trends_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.TrendingUp, contentDescription = null, tint = SaffronPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = localized(language, "Performance Trends", "પરફોર્મન્સ ટ્રેન્ડ્સ"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = SaffronPrimary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Last ${selectedDays}D",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily,
                        color = SaffronPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Day Range Selector: 2, 7, 15, 30, 60 days
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PERFORMANCE_TREND_WINDOWS) { days ->
                    FilterChip(
                        selected = selectedDays == days,
                        onClick = { selectedDays = days },
                        label = { Text("${days}D") },
                        modifier = Modifier.testTag("trend_range_${days}d")
                    )
                }
            }

            // Metric Selector (% Score vs Marks)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = usePercentageMetric,
                    onClick = { usePercentageMetric = true },
                    label = { Text("Score %") },
                    modifier = Modifier.testTag("trend_metric_percent")
                )
                FilterChip(
                    selected = !usePercentageMetric,
                    onClick = { usePercentageMetric = false },
                    label = { Text("Marks") },
                    modifier = Modifier.testTag("trend_metric_marks")
                )
            }

            if (points.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("performance_trends_empty")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = localized(
                                language,
                                "No mock tests attempted in the last $selectedDays days.",
                                "છેલ્લા $selectedDays દિવસમાં કોઈ મોક ટેસ્ટ નોંધાયો નથી."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onStartMockTest,
                            modifier = Modifier.testTag("trend_empty_start_test_button")
                        ) {
                            Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(localized(language, "Start Mock Test", "મોક ટેસ્ટ શરૂ કરો"))
                        }
                    }
                }
            } else {
                val values = points.map { if (usePercentageMetric) it.percentScore else it.obtainedMarks }
                val avgVal = values.average()
                val bestVal = values.maxOrNull() ?: 0.0
                val deltaVal = if (values.size >= 2) values.last() - values.first() else 0.0
                val unit = if (usePercentageMetric) "%" else " pts"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrendKpiBox(
                        label = "Avg (${points.size})",
                        value = "${String.format(Locale.US, "%.1f", avgVal)}$unit",
                        accent = NavyPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TrendKpiBox(
                        label = "Best",
                        value = "${String.format(Locale.US, "%.1f", bestVal)}$unit",
                        accent = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    TrendKpiBox(
                        label = "Trend Δ",
                        value = "${if (deltaVal >= 0) "+" else ""}${String.format(Locale.US, "%.1f", deltaVal)}$unit",
                        accent = if (deltaVal >= 0) EmeraldSuccess else MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                }

                val maxY = if (usePercentageMetric) {
                    100.0
                } else {
                    (points.maxOfOrNull { maxOf(it.attempt.totalMarks, it.obtainedMarks) } ?: 20.0).coerceAtLeast(10.0)
                }

                PerformanceAreaLineChart(
                    points = points,
                    values = values,
                    maxY = maxY,
                    unit = unit,
                    selectedIndex = selectedIndex.coerceIn(0, points.lastIndex),
                    onSelectPoint = { idx -> selectedIndex = idx }
                )

                val inspected = points[selectedIndex.coerceIn(0, points.lastIndex)]
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("performance_trend_tooltip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = inspected.attempt.testTitle.ifBlank { "Mock Test" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${inspected.dateLabel} • Accuracy ${inspected.attempt.accuracyPercent.toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${String.format(Locale.US, "%.1f", inspected.obtainedMarks)}/${inspected.attempt.totalMarks.toInt()} (${inspected.percentScore.toInt()}%)",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = SaffronPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendKpiBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PerformanceAreaLineChart(
    points: List<PerformanceTrendPoint>,
    values: List<Double>,
    maxY: Double,
    unit: String,
    selectedIndex: Int,
    onSelectPoint: (Int) -> Unit
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val lineColor = SaffronPrimary
    val dotCenter = EmeraldSuccess

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(168.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text("${maxY.toInt()}${if (unit == "%") "%" else ""}", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${(maxY * 0.5).toInt()}${if (unit == "%") "%" else ""}", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("0", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(168.dp)
                    .pointerInput(points) {
                        detectTapGestures { tap ->
                            if (points.isEmpty()) return@detectTapGestures
                            val padX = 18f
                            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                            val coords = if (points.size == 1) {
                                listOf(padX + usableW / 2f)
                            } else {
                                points.indices.map { idx ->
                                    padX + usableW * (idx.toFloat() / (points.size - 1).toFloat())
                                }
                            }
                            val nearest = coords.indices.minByOrNull { idx -> abs(coords[idx] - tap.x) } ?: 0
                            onSelectPoint(nearest)
                        }
                    }
            ) {
                val padX = 18f
                val padTop = 14f
                val padBottom = 14f
                val chartWidth = (size.width - padX * 2f).coerceAtLeast(1f)
                val chartHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                // Horizontal dashed gridlines at 0%, 25%, 50%, 75%, 100%
                for (step in 0..4) {
                    val y = padTop + chartHeight * (step / 4f)
                    drawLine(
                        color = gridColor,
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.5f,
                        pathEffect = dashEffect
                    )
                }

                val coords = values.mapIndexed { idx, v ->
                    val x = if (values.size == 1) {
                        padX + chartWidth / 2f
                    } else {
                        padX + chartWidth * (idx.toFloat() / (values.size - 1).toFloat())
                    }
                    val normalized = (v / maxY).toFloat().coerceIn(0f, 1f)
                    val y = padTop + chartHeight * (1f - normalized)
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    val strokePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.lastIndex) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(strokePath)
                        lineTo(coords.last().x, padTop + chartHeight)
                        lineTo(coords.first().x, padTop + chartHeight)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent),
                            startY = padTop,
                            endY = padTop + chartHeight
                        )
                    )
                    drawPath(
                        path = strokePath,
                        color = lineColor,
                        style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Selected point vertical guide line
                val selectedOffset = coords.getOrNull(selectedIndex)
                if (selectedOffset != null) {
                    drawLine(
                        color = lineColor.copy(alpha = 0.45f),
                        start = Offset(selectedOffset.x, padTop),
                        end = Offset(selectedOffset.x, padTop + chartHeight),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )
                }

                // Point dots
                coords.forEachIndexed { idx, pt ->
                    val isSelected = idx == selectedIndex
                    drawCircle(
                        color = Color.White,
                        radius = if (isSelected) 13f else 9f,
                        center = pt
                    )
                    drawCircle(
                        color = if (isSelected) dotCenter else lineColor,
                        radius = if (isSelected) 8.5f else 5.5f,
                        center = pt
                    )
                }
            }
        }

        // X-axis date ticks
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 34.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (points.size >= 3) {
                Text(
                    text = points[points.size / 2].dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (points.size >= 2) {
                Text(
                    text = points.last().dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
