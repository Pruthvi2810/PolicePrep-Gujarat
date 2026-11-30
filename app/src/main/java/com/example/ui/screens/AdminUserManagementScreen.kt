package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MarkChatRead
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import com.example.model.AdminUserDetail
import com.example.model.ExamTestRecord
import com.example.model.SubscriptionPlan
import com.example.model.UserProfile
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaffronPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminUserManagementScreen(
    users: List<UserProfile>,
    isLoadingUsers: Boolean,
    selectedUserDetail: AdminUserDetail?,
    availablePlans: List<SubscriptionPlan>,
    allTests: List<ExamTestRecord>,
    onRefreshUsers: () -> Unit,
    onSelectUser: (UserProfile?) -> Unit,
    onCreateUser: (
        username: String,
        fullName: String,
        email: String,
        mobile: String,
        targetExam: String,
        district: String,
        makePaid: Boolean,
        tierId: String
    ) -> Unit,
    onUpdateUserAccess: (
        targetUser: UserProfile,
        subscriptionTier: String,
        manualPaidAccess: Boolean,
        grantedTestIds: List<String>,
        accountStatus: String,
        blockedUntilMs: Long,
        blockReason: String
    ) -> Unit,
    onDeleteUser: (UserProfile) -> Unit,
    onOpenMessagesForUser: (UserProfile) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") }
    var showAddUserDialog by remember { mutableStateOf(false) }

    if (selectedUserDetail != null) {
        BackHandler { onSelectUser(null) }
        AdminUserDetailView(
            detail = selectedUserDetail,
            availablePlans = availablePlans,
            paidTests = allTests.filter { it.premium },
            onBack = { onSelectUser(null) },
            onUpdateUserAccess = onUpdateUserAccess,
            onDeleteUser = onDeleteUser,
            onOpenMessages = { onOpenMessagesForUser(selectedUserDetail.user) }
        )
        return
    }

    val paidCount = remember(users) { users.count { it.isPaidSubscriber() } }
    val freeCount = remember(users) { users.count { !it.isPaidSubscriber() } }
    val blockedCount = remember(users) { users.count { it.isCurrentlyBlocked() } }

    val filteredUsers = remember(users, searchQuery, filterMode) {
        val q = searchQuery.trim()
        users.filter { u ->
            val matchesFilter = when (filterMode) {
                "PAID" -> u.isPaidSubscriber()
                "FREE" -> !u.isPaidSubscriber()
                "BLOCKED" -> u.isCurrentlyBlocked()
                else -> true
            }
            val matchesSearch = q.isBlank() ||
                u.username.contains(q, ignoreCase = true) ||
                u.district.contains(q, ignoreCase = true) ||
                u.targetExam.contains(q, ignoreCase = true) ||
                u.userId.contains(q, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_user_management_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "User Directory (${users.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$paidCount Paid • $freeCount Free • $blockedCount Blocked",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onRefreshUsers,
                        modifier = Modifier.testTag("admin_refresh_users_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh users")
                    }
                    Button(
                        onClick = { showAddUserDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_add_user_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add User")
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search username, district, exam, or UID") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_users_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val filters = listOf(
                    "ALL" to "All (${users.size})",
                    "PAID" to "Paid ($paidCount)",
                    "FREE" to "Free ($freeCount)",
                    "BLOCKED" to "Blocked ($blockedCount)"
                )
                items(filters) { (code, label) ->
                    FilterChip(
                        selected = filterMode == code,
                        onClick = { filterMode = code },
                        label = { Text(label) },
                        modifier = Modifier.testTag("admin_user_filter_$code")
                    )
                }
            }
        }

        if (isLoadingUsers && users.isEmpty()) {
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
        } else if (filteredUsers.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No matching users found. Tap 'Add User' or clear filters.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(filteredUsers, key = { it.userId.ifBlank { it.id } }) { user ->
                UserDirectoryCard(
                    user = user,
                    onClick = { onSelectUser(user) }
                )
            }
        }
    }

    if (showAddUserDialog) {
        AddManagedUserDialog(
            availablePlans = availablePlans,
            onDismiss = { showAddUserDialog = false },
            onCreate = { username, fullName, email, mobile, exam, district, makePaid, tierId ->
                showAddUserDialog = false
                onCreateUser(username, fullName, email, mobile, exam, district, makePaid, tierId)
            }
        )
    }
}

@Composable
private fun UserDirectoryCard(
    user: UserProfile,
    onClick: () -> Unit
) {
    val isPaid = user.isPaidSubscriber()
    val isBlocked = user.isCurrentlyBlocked()
    val statusLabel = when {
        user.accountStatus == "blocked" -> "BLOCKED"
        user.accountStatus == "temp_blocked" && isBlocked -> "TEMP BLOCKED"
        else -> "ACTIVE"
    }
    val statusColor = when (statusLabel) {
        "BLOCKED" -> CrimsonError
        "TEMP BLOCKED" -> KhakiGold
        else -> EmeraldSuccess
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("admin_user_card_${user.userId.ifBlank { user.id }}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (isPaid) SaffronPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = user.username.take(2).uppercase().ifBlank { "U" },
                            fontWeight = FontWeight.Bold,
                            color = if (isPaid) SaffronPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "@${user.username}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${user.targetExam} • ${user.district}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = if (isPaid) SaffronPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isPaid) "PAID (${user.subscriptionTier.uppercase()})" else "FREE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isPaid) SaffronPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = statusColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Tests: ${user.totalTests} • Avg: ${String.format(Locale.US, "%.1f", user.avgScore)} • Acc: ${user.accuracyPercent.toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Manage →",
                    style = MaterialTheme.typography.labelMedium,
                    color = SaffronPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun AdminUserDetailView(
    detail: AdminUserDetail,
    availablePlans: List<SubscriptionPlan>,
    paidTests: List<ExamTestRecord>,
    onBack: () -> Unit,
    onUpdateUserAccess: (
        targetUser: UserProfile,
        subscriptionTier: String,
        manualPaidAccess: Boolean,
        grantedTestIds: List<String>,
        accountStatus: String,
        blockedUntilMs: Long,
        blockReason: String
    ) -> Unit,
    onDeleteUser: (UserProfile) -> Unit,
    onOpenMessages: () -> Unit
) {
    val user = detail.user
    var manualPaid by remember(user.userId, user.manualPaidAccess) { mutableStateOf(user.manualPaidAccess) }
    var selectedTier by remember(user.userId, user.subscriptionTier) { mutableStateOf(user.subscriptionTier.ifBlank { "free" }) }
    var grantedIds by remember(user.userId, user.grantedTestIds) { mutableStateOf(user.grantedTestIds.toSet()) }
    var accountStatus by remember(user.userId, user.accountStatus) { mutableStateOf(user.accountStatus.ifBlank { "active" }) }
    var blockedUntilMs by remember(user.userId, user.blockedUntilMs) { mutableStateOf(user.blockedUntilMs) }
    var blockReason by remember(user.userId, user.blockReason) { mutableStateOf(user.blockReason) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_user_detail_view"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to users list", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("All Users")
                }
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                    border = BorderStroke(1.dp, CrimsonError),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_delete_user_button")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete user", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete")
                }
            }
        }

        // User Profile Summary & Growth Stats
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "@${user.username}" + (detail.privateInfo?.fullName?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Exam: ${user.targetExam} • District: ${user.district} • Plan: ${if (user.isPaidSubscriber()) "PAID (${user.subscriptionTier})" else "FREE"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    detail.privateInfo?.let { priv ->
                        if (priv.email.isNotBlank() || priv.mobileNumber.isNotBlank()) {
                            Text(
                                text = listOfNotNull(
                                    priv.email.takeIf { it.isNotBlank() },
                                    priv.mobileNumber.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniStatTile("Tests", "${detail.growth.totalTests}", Modifier.weight(1f))
                        MiniStatTile("Avg Score", String.format(Locale.US, "%.1f", detail.growth.avgScore), Modifier.weight(1f))
                        MiniStatTile("Best", String.format(Locale.US, "%.1f", detail.growth.bestScore), Modifier.weight(1f))
                        MiniStatTile("Accuracy", "${detail.growth.avgAccuracy.toInt()}%", Modifier.weight(1f))
                    }

                    Surface(
                        color = EmeraldSuccess.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.TrendingUp, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Growth: ${detail.growth.growthTrendLabel} • Fitness Sessions: ${detail.growth.fitnessSessionsCount}",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Paid Status, Manual Test Access & Block / Unblock Controls
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Access, Paid Status & Account Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Manual Paid Access (VIP)", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Grants full Pro features even without Play Store/Razorpay billing",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = manualPaid,
                            onCheckedChange = { checked ->
                                manualPaid = checked
                                if (checked && selectedTier == "free") {
                                    selectedTier = availablePlans.firstOrNull { it.priceInr > 0 }?.id ?: "monthly"
                                } else if (!checked) {
                                    selectedTier = "free"
                                }
                            },
                            modifier = Modifier.testTag("admin_user_manual_paid_switch")
                        )
                    }

                    Text("Assigned Subscription Pack", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availablePlans, key = { it.id }) { plan ->
                            FilterChip(
                                selected = selectedTier.equals(plan.id, ignoreCase = true),
                                onClick = {
                                    selectedTier = plan.id
                                    manualPaid = plan.priceInr > 0
                                },
                                label = { Text("${plan.nameEn} (₹${plan.priceInr})") }
                            )
                        }
                    }

                    if (paidTests.isNotEmpty()) {
                        Text("Manually Unlock Paid Test Series", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        paidTests.forEach { test ->
                            val isGranted = test.id in grantedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        grantedIds = if (isGranted) grantedIds - test.id else grantedIds + test.id
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isGranted,
                                    onCheckedChange = { checked ->
                                        grantedIds = if (checked) grantedIds + test.id else grantedIds - test.id
                                    }
                                )
                                Text(
                                    text = "${test.title} (${test.examType})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Text("Account Status & Temporary Block", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = accountStatus == "active",
                                onClick = {
                                    accountStatus = "active"
                                    blockedUntilMs = 0L
                                },
                                leadingIcon = { Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Active") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = accountStatus == "temp_blocked",
                                onClick = {
                                    accountStatus = "temp_blocked"
                                    blockedUntilMs = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
                                },
                                leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Temp Block 24h") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = accountStatus == "temp_blocked" && blockedUntilMs > System.currentTimeMillis() + 48L * 3600_000L,
                                onClick = {
                                    accountStatus = "temp_blocked"
                                    blockedUntilMs = System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L
                                },
                                leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Temp Block 7d") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = accountStatus == "blocked",
                                onClick = {
                                    accountStatus = "blocked"
                                    blockedUntilMs = 0L
                                },
                                leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Block") }
                            )
                        }
                    }

                    if (accountStatus != "active") {
                        OutlinedTextField(
                            value = blockReason,
                            onValueChange = { if (it.length <= 300) blockReason = it },
                            label = { Text("Block Reason (shown to user)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (accountStatus == "temp_blocked" && blockedUntilMs > 0L) {
                            Text(
                                text = "Blocked until: ${dateFmt.format(Date(blockedUntilMs))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = KhakiGold
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onUpdateUserAccess(
                                user,
                                selectedTier,
                                manualPaid,
                                grantedIds.toList(),
                                accountStatus,
                                blockedUntilMs,
                                blockReason
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("admin_save_user_access_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save User Access & Status")
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    OutlinedButton(
                        onClick = onOpenMessages,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("admin_open_user_messages_button")
                    ) {
                        Icon(Icons.Default.MarkChatRead, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Message @${user.username} in Inbox")
                    }
                }
            }
        }

        // Individual Activity Logs & Score Cards
        item {
            Text(
                text = "Activity Logs & Score Cards",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (detail.isLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            }
        } else if (detail.attempts.isEmpty() && detail.fitnessLogs.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = detail.errorMessage ?: "No test attempts or ground fitness sessions logged yet for this user.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(detail.attempts.take(15), key = { "att_${it.id}" }) { att ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(att.testTitle.ifBlank { att.testId }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${att.category} • Correct ${att.correctCount} / Wrong ${att.incorrectCount} • ${att.accuracyPercent.toInt()}% acc",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${att.obtainedMarks}/${att.totalMarks.toInt()}",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = MonoFontFamily,
                            color = SaffronPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            items(detail.fitnessLogs.take(10), key = { "fit_${it.id}" }) { fit ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fit.activityType.replace("_", " ").uppercase(), style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                            if (fit.notes.isNotBlank()) {
                                Text(fit.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            text = "${String.format(Locale.US, "%.1f", fit.effectiveDistanceMetersDecimal)}m • ${fit.durationSeconds}s",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = MonoFontFamily
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete User Profile?") },
            text = { Text("Remove @${user.username} from Firestore users directory? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteUser(user)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MiniStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AddManagedUserDialog(
    availablePlans: List<SubscriptionPlan>,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String, String, Boolean, String) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var targetExam by remember { mutableStateOf("PSI") }
    var district by remember { mutableStateOf("Gandhinagar") }
    var makePaid by remember { mutableStateOf(false) }
    var selectedTier by remember { mutableStateOf(availablePlans.firstOrNull { it.priceInr > 0 }?.id ?: "monthly") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New User") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { if (it.length <= 30) username = it },
                    label = { Text("Username (min 2 chars)*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { if (it.length <= 80) fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { if (it.length <= 120) email = it },
                    label = { Text("Email (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { if (it.length <= 20) mobile = it },
                    label = { Text("Mobile Number (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = district,
                    onValueChange = { if (it.length <= 60) district = it },
                    label = { Text("District") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("PSI", "LRD", "JAIL_SEPOY", "GPSC")) { ex ->
                        FilterChip(selected = targetExam == ex, onClick = { targetExam = ex }, label = { Text(ex) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Assign Paid Subscription", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = makePaid, onCheckedChange = { makePaid = it })
                }
                if (makePaid) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(availablePlans.filter { it.priceInr > 0 }, key = { it.id }) { plan ->
                            FilterChip(
                                selected = selectedTier == plan.id,
                                onClick = { selectedTier = plan.id },
                                label = { Text(plan.nameEn) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (username.trim().length >= 2) {
                        onCreate(username, fullName, email, mobile, targetExam, district, makePaid, selectedTier)
                    }
                },
                enabled = username.trim().length >= 2
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
