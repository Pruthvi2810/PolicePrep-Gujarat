package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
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
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AcademyNotification
import com.example.model.AdminDirectMessage
import com.example.model.AdminUserDetail
import com.example.model.AuditLog
import com.example.model.ExamQuestion
import com.example.model.ExamTestRecord
import com.example.model.FirestoreSubscriptionPack
import com.example.model.ModerationReport
import com.example.model.SubscriptionPlan
import com.example.model.UserProfile
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaffronPrimary
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun SuperAdminConsoleScreen(
    users: List<UserProfile>,
    isLoadingUsers: Boolean,
    selectedUserDetail: AdminUserDetail?,
    selectedUserMessages: List<AdminDirectMessage>,
    subscriptionPacks: List<FirestoreSubscriptionPack>,
    availablePlans: List<SubscriptionPlan>,
    allTests: List<ExamTestRecord>,
    selectedTestQuestions: List<ExamQuestion>,
    isLoadingTestQuestions: Boolean,
    reports: List<ModerationReport>,
    auditLogs: List<AuditLog>,
    sentNotifications: List<AcademyNotification>,
    isSendingNotification: Boolean,
    onLoadData: () -> Unit,
    onRefreshUsers: () -> Unit,
    onSelectUser: (UserProfile?) -> Unit,
    onCreateUser: (String, String, String, String, String, String, Boolean, String) -> Unit,
    onUpdateUserAccess: (UserProfile, String, Boolean, List<String>, String, Long, String) -> Unit,
    onDeleteUser: (UserProfile) -> Unit,
    onSendMessageToUser: (String, String) -> Unit,
    onSeedDemoTest: () -> Unit,
    onPublishCustomTest: (ExamTestRecord, List<ExamQuestion>) -> Unit,
    onLoadTestQuestions: (String) -> Unit,
    onSaveQuestionAndSolution: (String, ExamQuestion) -> Unit,
    onSaveSubscriptionPack: (FirestoreSubscriptionPack) -> Unit,
    onDeleteSubscriptionPack: (String) -> Unit,
    onImportDefaultPacks: () -> Unit,
    onPublishRecruitment: (String, String, String, String, String, String, Boolean) -> Unit,
    onResolveReport: (ModerationReport, Boolean) -> Unit,
    onSendCustomNotification: (String, String, String, String, String, String) -> Unit,
    onDeleteNotification: (String) -> Unit
) {
    LaunchedEffect(Unit) { onLoadData() }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Users", "Messages", "Tests & Qs", "Packs", "Alerts")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("super_admin_console_screen")
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = KhakiGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Super Admin Console", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${users.size} Users • ${allTests.size} Tests • ${subscriptionPacks.size} Packs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 8.dp) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("admin_tab_${idx}")
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> AdminUserManagementScreen(
                users = users,
                isLoadingUsers = isLoadingUsers,
                selectedUserDetail = selectedUserDetail,
                availablePlans = availablePlans,
                allTests = allTests,
                onRefreshUsers = onRefreshUsers,
                onSelectUser = onSelectUser,
                onCreateUser = onCreateUser,
                onUpdateUserAccess = onUpdateUserAccess,
                onDeleteUser = onDeleteUser,
                onOpenMessagesForUser = { user ->
                    onSelectUser(user)
                    selectedTab = 1
                }
            )

            1 -> AdminMessagingScreen(
                users = users,
                isLoadingUsers = isLoadingUsers,
                selectedUser = selectedUserDetail?.user,
                selectedUserMessages = selectedUserMessages,
                onSelectUser = onSelectUser,
                onRefreshUsers = onRefreshUsers,
                onSendMessage = onSendMessageToUser
            )

            2 -> TestSeriesManagementScreen(
                allTests = allTests,
                selectedTestQuestions = selectedTestQuestions,
                isLoadingQuestions = isLoadingTestQuestions,
                onSeedDemoTest = onSeedDemoTest,
                onPublishCustomTest = onPublishCustomTest,
                onLoadTestQuestions = onLoadTestQuestions,
                onSaveQuestionAndSolution = onSaveQuestionAndSolution
            )

            3 -> AdminSubscriptionManagerScreen(
                packs = subscriptionPacks,
                users = users,
                availablePlans = availablePlans,
                onSavePack = onSaveSubscriptionPack,
                onDeletePack = onDeleteSubscriptionPack,
                onImportDefaultPacks = onImportDefaultPacks,
                onUpdateUserAccess = onUpdateUserAccess
            )

            4 -> AdminAlertsAndLogsTab(
                reports = reports,
                auditLogs = auditLogs,
                sentNotifications = sentNotifications,
                isSendingNotification = isSendingNotification,
                onPublishRecruitment = onPublishRecruitment,
                onResolveReport = onResolveReport,
                onSendCustomNotification = onSendCustomNotification,
                onDeleteNotification = onDeleteNotification
            )
        }
    }
}



@Composable
private fun AdminAlertsAndLogsTab(
    reports: List<ModerationReport>,
    auditLogs: List<AuditLog>,
    sentNotifications: List<AcademyNotification>,
    isSendingNotification: Boolean,
    onPublishRecruitment: (String, String, String, String, String, String, Boolean) -> Unit,
    onResolveReport: (ModerationReport, Boolean) -> Unit,
    onSendCustomNotification: (String, String, String, String, String, String) -> Unit,
    onDeleteNotification: (String) -> Unit
) {
    var notifTitle by remember { mutableStateOf("") }
    var notifBody by remember { mutableStateOf("") }
    var notifCategory by remember { mutableStateOf("announcement") }
    var notifRoute by remember { mutableStateOf("dashboard") }
    var notifHighPriority by remember { mutableStateOf(false) }

    var recTitle by remember { mutableStateOf("") }
    var recDept by remember { mutableStateOf("Gujarat Police Recruitment Board") }
    var recAdvt by remember { mutableStateOf("GPRB/2026/02") }

    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_alerts_logs_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = SaffronPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Broadcast Notification to All Users", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = notifTitle,
                        onValueChange = { if (it.length <= 120) notifTitle = it },
                        label = { Text("Notification Title (min 3 chars)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notifBody,
                        onValueChange = { if (it.length <= 600) notifBody = it },
                        label = { Text("Message (min 5 chars)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("announcement" to "Announcement", "mock_test" to "Mock Test", "recruitment" to "Recruitment", "subscription" to "Plans")) { (code, label) ->
                            FilterChip(selected = notifCategory == code, onClick = { notifCategory = code }, label = { Text(label) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("dashboard" to "Dashboard", "tests" to "Tests", "recruitments" to "Recruitments", "subscription" to "Pro Plans")) { (code, label) ->
                            FilterChip(selected = notifRoute == code, onClick = { notifRoute = code }, label = { Text(label) })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("High Priority", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = notifHighPriority, onCheckedChange = { notifHighPriority = it })
                    }
                    val canSend = notifTitle.trim().length >= 3 && notifBody.trim().length >= 5 && !isSendingNotification
                    Button(
                        onClick = {
                            onSendCustomNotification(notifTitle.trim(), notifBody.trim(), notifCategory, notifRoute, "all", if (notifHighPriority) "high" else "normal")
                            notifTitle = ""
                            notifBody = ""
                            notifHighPriority = false
                        },
                        enabled = canSend,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        if (isSendingNotification) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSendingNotification) "Sending..." else "Send Notification")
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Publish Recruitment Notice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = recTitle, onValueChange = { recTitle = it }, label = { Text("Notice Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = recDept, onValueChange = { recDept = it }, label = { Text("Department") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = recAdvt, onValueChange = { recAdvt = it }, label = { Text("Advt No.") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (recTitle.trim().length >= 3) {
                                onPublishRecruitment(recTitle.trim(), recDept.trim(), recAdvt.trim(), "PSI", "TBA", "Check OJAS", false)
                                recTitle = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Publish Notice") }
                }
            }
        }

        if (sentNotifications.isNotEmpty()) {
            item { Text("Sent Broadcasts (${sentNotifications.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(sentNotifications.take(10), key = { it.id }) { notif ->
                val timeStr = notif.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Just now"
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${notif.category.uppercase()} • $timeStr", style = MaterialTheme.typography.labelSmall, color = SaffronPrimary)
                            Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteNotification(notif.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete notification", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        item { Text("Moderation Reports (${reports.count { it.status == "pending" }})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(reports.filter { it.status == "pending" }, key = { it.id }) { rep ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Room: ${rep.roomId} • Reason: ${rep.reason}", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onResolveReport(rep, true) }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                            Text("Remove Msg")
                        }
                        OutlinedButton(onClick = { onResolveReport(rep, false) }) { Text("Dismiss") }
                    }
                }
            }
        }

        item { Text("Admin Audit Logs (${auditLogs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(auditLogs.take(25), key = { it.id }) { log ->
            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${log.action} • ${log.targetId}", style = MaterialTheme.typography.labelLarge, fontFamily = MonoFontFamily)
                    Text("${log.actorEmail}: ${log.details}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
