package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import com.example.core.AppLanguage
import com.example.core.localized
import com.example.model.AcademyNotification
import com.example.model.AdminDirectMessage
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SaffronPrimary
import com.example.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun NotificationsScreen(
    language: AppLanguage,
    notificationsState: UiState<List<AcademyNotification>>,
    lastSeenNotificationMs: Long,
    isGuestMode: Boolean,
    directMessages: List<AdminDirectMessage> = emptyList(),
    onSendDirectReply: (String) -> Unit = {},
    onMarkDirectMessagesRead: () -> Unit = {},
    onSignInClick: () -> Unit,
    onMarkAllSeen: (Long) -> Unit,
    onNavigateRoute: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("ALL") }
    var showDirectChat by remember { mutableStateOf(false) }
    var directReplyInput by remember { mutableStateOf("") }
    val allNotifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadDirectCount = remember(directMessages) {
        directMessages.count { it.senderRole == "admin" && !it.readByUser }
    }

    LaunchedEffect(showDirectChat, directMessages.size) {
        if (showDirectChat && !isGuestMode && unreadDirectCount > 0) {
            onMarkDirectMessagesRead()
        }
    }

    val latestMs = remember(allNotifications) {
        allNotifications.maxOfOrNull { it.createdAt?.toDate()?.time ?: 0L } ?: System.currentTimeMillis()
    }

    DisposableEffect(latestMs, allNotifications.size) {
        onDispose {
            if (allNotifications.isNotEmpty()) {
                onMarkAllSeen(maxOf(latestMs, System.currentTimeMillis()))
            }
        }
    }

    val unreadCount = remember(allNotifications, lastSeenNotificationMs) {
        allNotifications.count { (it.createdAt?.toDate()?.time ?: 0L) > lastSeenNotificationMs }
    }

    val filtered = remember(allNotifications, selectedCategory) {
        if (selectedCategory == "ALL") allNotifications
        else allNotifications.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("notifications_screen"),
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
                        .background(
                            Brush.horizontalGradient(
                                listOf(NavyDeep, NavyPrimary.copy(alpha = 0.88f))
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(SaffronPrimary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = SaffronPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = localized(language, "Academy Broadcasts", "એકેડેમી સૂચનાઓ"),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = localized(
                                        language,
                                        "Official alerts & updates from Academy Admins",
                                        "એકેડેમી એડમિન તરફથી સત્તાવાર અપડેટ્સ"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }

                        if (unreadCount > 0) {
                            Surface(
                                color = SaffronPrimary,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "$unreadCount NEW",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    if (unreadCount > 0) {
                        OutlinedButton(
                            onClick = { onMarkAllSeen(maxOf(latestMs, System.currentTimeMillis())) },
                            modifier = Modifier.testTag("mark_all_notifications_read_button")
                        ) {
                            Icon(
                                Icons.Default.DoneAll,
                                contentDescription = null,
                                tint = KhakiGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = localized(language, "Mark All as Read", "બધી વાંચેલ તરીકે માર્ક કરો"),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        if (isGuestMode) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = localized(
                                language,
                                "Sign in with Google to receive live Admin announcements & push alerts.",
                                "લાઇવ એડમિન સૂચનાઓ મેળવવા Google થી સાઇન ઇન કરો."
                            ),
                            style = MaterialTheme.typography.bodySmall,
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showDirectChat,
                    onClick = { showDirectChat = false },
                    label = { Text(localized(language, "Broadcasts (${allNotifications.size})", "જાહેરાતો (${allNotifications.size})")) },
                    modifier = Modifier.testTag("notif_tab_broadcasts")
                )
                FilterChip(
                    selected = showDirectChat,
                    onClick = { showDirectChat = true },
                    leadingIcon = { Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        val badge = if (unreadDirectCount > 0) " ($unreadDirectCount new)" else ""
                        Text(localized(language, "Admin Direct Chat$badge", "એડમિન ચેટ$badge"))
                    },
                    modifier = Modifier.testTag("notif_tab_direct_chat")
                )
            }
        }

        if (showDirectChat) {
            if (isGuestMode) {
                item {
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Sign in with Google to chat directly with Academy Admins.", style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = onSignInClick, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Sign In with Google")
                            }
                        }
                    }
                }
            } else {
                if (directMessages.isEmpty()) {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No direct messages with Academy Admin yet. Send a message below for support or test access requests.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(directMessages, key = { it.id }) { msg ->
                        val isAdminSender = msg.senderRole == "admin"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isAdminSender) Arrangement.Start else Arrangement.End
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isAdminSender) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    SaffronPrimary.copy(alpha = 0.16f)
                                },
                                modifier = Modifier.fillMaxWidth(0.86f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (isAdminSender) "${msg.senderName} (Admin)" else "You",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isAdminSender) NavyPrimary else SaffronPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                item {
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = directReplyInput,
                                onValueChange = { if (it.length <= 1000) directReplyInput = it },
                                label = { Text("Message Academy Admin...") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_direct_reply_input")
                            )
                            Button(
                                onClick = {
                                    if (directReplyInput.isNotBlank()) {
                                        onSendDirectReply(directReplyInput)
                                        directReplyInput = ""
                                    }
                                },
                                enabled = directReplyInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("student_send_direct_reply_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Send Message to Admin")
                            }
                        }
                    }
                }
            }
        } else {
            item {
                val categories = listOf(
                    "ALL" to localized(language, "All", "બધા"),
                    "announcement" to localized(language, "Announcements", "જાહેરાતો"),
                    "mock_test" to localized(language, "Mock Tests", "મોક ટેસ્ટ"),
                    "recruitment" to localized(language, "Recruitments", "ભરતી"),
                    "exam_result" to localized(language, "Results", "પરિણામ"),
                    "subscription" to localized(language, "Plans", "પ્લાન")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { (code, label) ->
                        FilterChip(
                            selected = selectedCategory == code,
                            onClick = { selectedCategory = code },
                            label = { Text(label) },
                            modifier = Modifier.testTag("notif_filter_$code")
                        )
                    }
                }
            }

        when (notificationsState) {
            UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = notificationsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notifications_empty_state")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsNone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = localized(
                                        language,
                                        "No notifications yet",
                                        "હજુ સુધી કોઈ સૂચના નથી"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = localized(
                                        language,
                                        "Important Academy updates, test schedules, and announcements from Admins will appear here.",
                                        "એડમિન તરફથી મહત્વપૂર્ણ અપડેટ્સ અને જાહેરાતો અહીં દેખાશે."
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { item ->
                        val createdMs = item.createdAt?.toDate()?.time ?: 0L
                        val isUnread = createdMs > lastSeenNotificationMs
                        AcademyNotificationCard(
                            item = item,
                            isUnread = isUnread,
                            onActionClick = { onNavigateRoute(item.targetRoute) }
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun AcademyNotificationCard(
    item: AcademyNotification,
    isUnread: Boolean,
    onActionClick: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
    val timeLabel = item.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Just now"
    val isHigh = item.priority == "high"
    val accent = when (item.category) {
        "mock_test" -> SaffronPrimary
        "recruitment" -> EmeraldSuccess
        "subscription" -> KhakiGold
        "exam_result" -> NavyPrimary
        else -> if (isHigh) CrimsonError else NavyPrimary
    }
    val categoryIcon: ImageVector = when (item.category) {
        "mock_test" -> Icons.Default.Quiz
        "subscription" -> Icons.Default.Star
        else -> Icons.Default.Campaign
    }
    val categoryLabel = when (item.category) {
        "mock_test" -> "MOCK TEST"
        "recruitment" -> "RECRUITMENT"
        "exam_result" -> "EXAM RESULT"
        "subscription" -> "SUBSCRIPTION"
        else -> "ANNOUNCEMENT"
    }
    val routeLabel = when (item.targetRoute) {
        "tests" -> "Open Tests"
        "recruitments" -> "View Recruitments"
        "forum" -> "Open Forum"
        "saved" -> "Open Saved Resources"
        "subscription" -> "View Pro Plans"
        "profile" -> "Open Profile"
        else -> "Go to Dashboard"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isUnread) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isUnread) {
                    Modifier.border(1.2.dp, SaffronPrimary.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                } else {
                    Modifier
                }
            )
            .testTag("notification_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = categoryIcon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = categoryLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isHigh) {
                        Surface(
                            color = CrimsonError.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PriorityHigh,
                                    contentDescription = "High priority",
                                    tint = CrimsonError,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "IMPORTANT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonError,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (isUnread) {
                    Surface(
                        color = SaffronPrimary,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "NEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = item.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${item.createdByUsername} • $timeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onActionClick,
                    modifier = Modifier.testTag("notification_action_${item.id}")
                ) {
                    Text(routeLabel)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
