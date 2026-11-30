package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.MarkChatRead
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.model.AdminDirectMessage
import com.example.model.UserProfile
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.SaffronPrimary
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminMessagingScreen(
    users: List<UserProfile>,
    isLoadingUsers: Boolean,
    selectedUser: UserProfile?,
    selectedUserMessages: List<AdminDirectMessage>,
    onSelectUser: (UserProfile?) -> Unit,
    onRefreshUsers: () -> Unit,
    onSendMessage: (userId: String, text: String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") }

    val filteredUsers = remember(users, searchQuery, filterMode) {
        val q = searchQuery.trim()
        users.filter { u ->
            val matchesFilter = when (filterMode) {
                "PAID" -> u.isPaidSubscriber()
                "FREE" -> !u.isPaidSubscriber()
                "BLOCKED" -> u.isCurrentlyBlocked()
                else -> true
            }
            val matchesQuery = q.isBlank() ||
                u.username.contains(q, ignoreCase = true) ||
                u.district.contains(q, ignoreCase = true) ||
                u.targetExam.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_messaging_screen")
    ) {
        val isWideLayout = maxWidth >= 700.dp

        if (isWideLayout) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(0.42f).fillMaxHeight()) {
                    MessagingInboxList(
                        users = filteredUsers,
                        totalUsersCount = users.size,
                        isLoading = isLoadingUsers,
                        selectedUserId = selectedUser?.let { it.userId.ifBlank { it.id } },
                        searchQuery = searchQuery,
                        filterMode = filterMode,
                        onSearchChange = { searchQuery = it },
                        onFilterChange = { filterMode = it },
                        onRefresh = onRefreshUsers,
                        onPickUser = onSelectUser
                    )
                }
                Box(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                    if (selectedUser != null) {
                        MessagingConversationPane(
                            user = selectedUser,
                            messages = selectedUserMessages,
                            showBackButton = false,
                            onBack = { onSelectUser(null) },
                            onSendMessage = { text ->
                                val uid = selectedUser.userId.ifBlank { selectedUser.id }
                                onSendMessage(uid, text)
                            }
                        )
                    } else {
                        EmptyConversationPlaceholder()
                    }
                }
            }
        } else {
            if (selectedUser != null) {
                BackHandler { onSelectUser(null) }
                MessagingConversationPane(
                    user = selectedUser,
                    messages = selectedUserMessages,
                    showBackButton = true,
                    onBack = { onSelectUser(null) },
                    onSendMessage = { text ->
                        val uid = selectedUser.userId.ifBlank { selectedUser.id }
                        onSendMessage(uid, text)
                    }
                )
            } else {
                MessagingInboxList(
                    users = filteredUsers,
                    totalUsersCount = users.size,
                    isLoading = isLoadingUsers,
                    selectedUserId = null,
                    searchQuery = searchQuery,
                    filterMode = filterMode,
                    onSearchChange = { searchQuery = it },
                    onFilterChange = { filterMode = it },
                    onRefresh = onRefreshUsers,
                    onPickUser = onSelectUser
                )
            }
        }
    }
}

@Composable
private fun MessagingInboxList(
    users: List<UserProfile>,
    totalUsersCount: Int,
    isLoading: Boolean,
    selectedUserId: String?,
    searchQuery: String,
    filterMode: String,
    onSearchChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onPickUser: (UserProfile) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_messaging_inbox"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search user to message...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_messaging_search_input")
                )
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh users")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterMode == "ALL",
                        onClick = { onFilterChange("ALL") },
                        label = { Text("All ($totalUsersCount)") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterMode == "PAID",
                        onClick = { onFilterChange("PAID") },
                        label = { Text("Paid Only") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterMode == "FREE",
                        onClick = { onFilterChange("FREE") },
                        label = { Text("Free Only") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterMode == "BLOCKED",
                        onClick = { onFilterChange("BLOCKED") },
                        label = { Text("Blocked") }
                    )
                }
            }
        }

        if (isLoading && users.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (users.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No users match this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(users, key = { it.userId.ifBlank { it.id } }) { user ->
                val uid = user.userId.ifBlank { user.id }
                val isSelected = selectedUserId == uid
                val isPaid = user.isPaidSubscriber()
                val isBlocked = user.isCurrentlyBlocked()

                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = if (isSelected) BorderStroke(1.5.dp, SaffronPrimary) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPickUser(user) }
                        .testTag("admin_msg_user_${uid}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isPaid) EmeraldSuccess.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = user.username.firstOrNull()?.uppercase() ?: "C",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isPaid) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "@${user.username.ifBlank { "Cadet" }}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${user.targetExam} • ${user.district}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SubscriptionStatusBadge(user = user)
                            if (isBlocked) {
                                Surface(
                                    color = CrimsonError.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (user.accountStatus == "temp_blocked") "TEMP BLOCK" else "BLOCKED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrimsonError,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessagingConversationPane(
    user: UserProfile,
    messages: List<AdminDirectMessage>,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    var messageDraft by remember(user.userId, user.id) { mutableStateOf("") }
    val listState = rememberLazyListState()
    val timeFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_messaging_thread")
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to messages inbox")
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "@${user.username.ifBlank { "Cadet" }}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${user.targetExam} • ${user.district}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SubscriptionStatusBadge(user = user)
            }
        }
        HorizontalDivider()

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No messages with @${user.username} yet. Send a message below to guide or notify them inside the app.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(messages, key = { it.id.ifBlank { "${it.senderId}_${it.text.hashCode()}" } }) { msg ->
                    val fromAdmin = msg.senderRole == "admin"
                    val timestamp = msg.createdAt?.toDate()?.let { timeFmt.format(it) } ?: "Sending..."
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (fromAdmin) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (fromAdmin) SaffronPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(0.86f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (fromAdmin) "Super Admin" else "@${msg.senderName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (fromAdmin) SaffronPrimary else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = timestamp,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(
                    listOf(
                        "Your Paid Pack is now active!",
                        "New test solutions & PDFs uploaded.",
                        "Please check your test progress."
                    )
                ) { quick ->
                    OutlinedButton(
                        onClick = { messageDraft = quick },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) {
                        Text(quick, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = messageDraft,
                    onValueChange = { if (it.length <= 1500) messageDraft = it },
                    placeholder = { Text("Reply to @${user.username}...") },
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_direct_message_input")
                )
                Button(
                    onClick = {
                        if (messageDraft.isNotBlank()) {
                            onSendMessage(messageDraft.trim())
                            messageDraft = ""
                        }
                    },
                    enabled = messageDraft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_send_direct_message_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send direct message", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun SubscriptionStatusBadge(user: UserProfile) {
    val isPaid = user.isPaidSubscriber()
    val tierLabel = user.subscriptionTier.takeIf { it.isNotBlank() && !it.equals("free", ignoreCase = true) }?.uppercase()
        ?: if (user.manualPaidAccess) "VIP" else "FREE"
    Surface(
        color = if (isPaid) EmeraldSuccess.copy(alpha = 0.15f) else KhakiGold.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = if (isPaid) "PAID · $tierLabel" else "FREE",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (isPaid) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EmptyConversationPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                Icons.Default.MarkChatRead,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = "Select a user on the left to view & reply to messages.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
