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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.localized
import com.example.data.SeedCatalog
import com.example.model.ForumReply
import com.example.model.ForumThread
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
fun CommunityForumScreen(
    language: AppLanguage,
    currentUserId: String?,
    threadsState: UiState<List<ForumThread>>,
    selectedThreadId: String?,
    repliesState: UiState<List<ForumReply>>,
    isGuestMode: Boolean,
    onSignInClick: () -> Unit,
    onSelectThread: (String?) -> Unit,
    onCreateThread: (threadType: String, examType: String, subject: String, title: String, body: String) -> Unit,
    onDeleteThread: (String) -> Unit,
    onPostReply: (threadId: String, body: String) -> Unit,
    onDeleteReply: (threadId: String, replyId: String) -> Unit
) {
    val threads = (threadsState as? UiState.Success)?.data.orEmpty()
    val activeThread = remember(threads, selectedThreadId) {
        threads.firstOrNull { it.id == selectedThreadId }
    }

    if (selectedThreadId != null && activeThread != null) {
        BackHandler { onSelectThread(null) }
        ForumThreadDetailView(
            language = language,
            currentUserId = currentUserId,
            thread = activeThread,
            repliesState = repliesState,
            isGuestMode = isGuestMode,
            onSignInClick = onSignInClick,
            onBack = { onSelectThread(null) },
            onDeleteThread = { onDeleteThread(activeThread.id) },
            onPostReply = { body -> onPostReply(activeThread.id, body) },
            onDeleteReply = { replyId -> onDeleteReply(activeThread.id, replyId) }
        )
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf("all") }
    var selectedSubjectFilter by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filteredThreads = remember(threads, searchQuery, selectedTypeFilter, selectedSubjectFilter) {
        val q = searchQuery.trim().lowercase()
        threads.filter { t ->
            val matchesType = selectedTypeFilter == "all" || t.threadType == selectedTypeFilter
            val matchesSubject = selectedSubjectFilter == "ALL" || t.subject.equals(selectedSubjectFilter, ignoreCase = true)
            val matchesSearch = q.isBlank() ||
                t.title.lowercase().contains(q) ||
                t.body.lowercase().contains(q) ||
                t.subject.lowercase().contains(q) ||
                t.authorUsername.lowercase().contains(q)
            matchesType && matchesSubject && matchesSearch
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (isGuestMode || currentUserId == null) {
                        onSignInClick()
                    } else {
                        showCreateDialog = true
                    }
                },
                containerColor = SaffronPrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("new_forum_thread_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Post Question or Study Tip")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("community_forum_screen"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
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
                                Icon(Icons.Default.Forum, contentDescription = null, tint = KhakiGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = localized(language, "Cadet Community Forum", "કેડેટ કોમ્યુનિટી ફોરમ"),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "${threads.size} threads",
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
                                "Ask exam doubts, share PSI/LRD study tips, and learn together. Usernames only — external links are blocked.",
                                "પરીક્ષાના પ્રશ્નો પૂછો, PSI/LRD સ્ટડી ટિપ્સ શેર કરો અને સાથે તૈયારી કરો."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Button(
                            onClick = {
                                if (isGuestMode || currentUserId == null) {
                                    onSignInClick()
                                } else {
                                    showCreateDialog = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("new_forum_thread_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isGuestMode || currentUserId == null) {
                                    localized(language, "Sign In to Post Question or Tip", "પોસ્ટ કરવા સાઇન ઇન કરો")
                                } else {
                                    localized(language, "Post Question or Study Tip", "પ્રશ્ન અથવા સ્ટડી ટિપ પોસ્ટ કરો")
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text(localized(language, "Search questions, study tips, subjects...", "પ્રશ્નો, સ્ટડી ટિપ્સ અથવા વિષય શોધો...")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forum_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTypeFilter == "all",
                            onClick = { selectedTypeFilter = "all" },
                            label = { Text(localized(language, "All Posts", "બધી પોસ્ટ્સ")) },
                            modifier = Modifier.testTag("forum_filter_all")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTypeFilter == "question",
                            onClick = { selectedTypeFilter = "question" },
                            leadingIcon = { Icon(Icons.Default.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(localized(language, "Questions", "પ્રશ્નો")) },
                            modifier = Modifier.testTag("forum_filter_question")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTypeFilter == "study_tip",
                            onClick = { selectedTypeFilter = "study_tip" },
                            leadingIcon = { Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(localized(language, "Study Tips", "સ્ટડી ટિપ્સ")) },
                            modifier = Modifier.testTag("forum_filter_study_tip")
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedSubjectFilter == "ALL",
                            onClick = { selectedSubjectFilter = "ALL" },
                            label = { Text("All Subjects") }
                        )
                    }
                    items(SeedCatalog.forumSubjects) { subj ->
                        FilterChip(
                            selected = selectedSubjectFilter == subj,
                            onClick = { selectedSubjectFilter = subj },
                            label = { Text(subj) }
                        )
                    }
                }
            }

            when (threadsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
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
                                text = threadsState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (filteredThreads.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("forum_empty_state")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Forum,
                                        contentDescription = null,
                                        tint = SaffronPrimary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = localized(
                                            language,
                                            "No threads match your filters yet.",
                                            "તમારા ફિલ્ટર મુજબ હજુ કોઈ થ્રેડ નથી."
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = localized(
                                            language,
                                            "Ask the first exam doubt or share a high-yield study tip with fellow Gujarat Police aspirants!",
                                            "પહેલો પ્રશ્ન પૂછો અથવા અન્ય વિદ્યાર્થીઓ સાથે સ્ટડી ટિપ શેર કરો!"
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredThreads, key = { it.id }) { thread ->
                            ForumThreadCard(
                                thread = thread,
                                isMine = currentUserId != null && thread.authorId == currentUserId,
                                onClick = { onSelectThread(thread.id) },
                                onDelete = { onDeleteThread(thread.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateForumThreadDialog(
            language = language,
            onDismiss = { showCreateDialog = false },
            onPublish = { type, exam, subj, title, body ->
                onCreateThread(type, exam, subj, title, body)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun ForumThreadCard(
    thread: ForumThread,
    isMine: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isTip = thread.threadType == "study_tip"
    val badgeColor = if (isTip) EmeraldSuccess else NavyPrimary
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }
    val timeText = thread.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Just now"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("forum_thread_card_${thread.id}")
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
                        color = badgeColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isTip) Icons.Default.Lightbulb else Icons.Default.HelpOutline,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isTip) "STUDY TIP" else "QUESTION",
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        color = SaffronPrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = thread.examType,
                            style = MaterialTheme.typography.labelSmall,
                            color = SaffronPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = thread.subject,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (isMine) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete thread",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Text(
                text = thread.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = thread.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "@${thread.authorUsername} • $timeText",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.ChatBubbleOutline,
                        contentDescription = null,
                        tint = SaffronPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${thread.replyCount} replies",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily,
                        color = SaffronPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ForumThreadDetailView(
    language: AppLanguage,
    currentUserId: String?,
    thread: ForumThread,
    repliesState: UiState<List<ForumReply>>,
    isGuestMode: Boolean,
    onSignInClick: () -> Unit,
    onBack: () -> Unit,
    onDeleteThread: () -> Unit,
    onPostReply: (String) -> Unit,
    onDeleteReply: (String) -> Unit
) {
    var replyDraft by remember { mutableStateOf("") }
    var replyError by remember { mutableStateOf<String?>(null) }
    val isTip = thread.threadType == "study_tip"
    val replies = (repliesState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("forum_thread_detail_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(localized(language, "All Threads", "બધા થ્રેડ્સ"))
            }
            if (currentUserId != null && thread.authorId == currentUserId) {
                IconButton(onClick = onDeleteThread, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete thread", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = (if (isTip) EmeraldSuccess else NavyPrimary).copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (isTip) "STUDY TIP" else "QUESTION",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isTip) EmeraldSuccess else NavyPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                color = SaffronPrimary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${thread.examType} • ${thread.subject}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaffronPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = thread.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = thread.body,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Posted by @${thread.authorUsername}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Text(
                    text = localized(language, "Replies (${replies.size})", "જવાબો (${replies.size})"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            when (repliesState) {
                is UiState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Text(repliesState.message, color = MaterialTheme.colorScheme.error)
                    }
                }

                is UiState.Success -> {
                    if (replies.isEmpty()) {
                        item {
                            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = localized(
                                        language,
                                        "No replies yet. Be the first cadet to help out!",
                                        "હજુ કોઈ જવાબ નથી. પ્રથમ જવાબ આપો!"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(replies, key = { it.id }) { reply ->
                            val isMyReply = currentUserId != null && reply.authorId == currentUserId
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isMyReply) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "@${reply.authorUsername}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SaffronPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (isMyReply) {
                                            IconButton(
                                                onClick = { onDeleteReply(reply.id) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete reply",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(reply.body, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isGuestMode || currentUserId == null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = localized(language, "Sign in with Google to post a reply.", "જવાબ આપવા Google થી સાઇન ઇન કરો."),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = onSignInClick) {
                        Text(localized(language, "Sign In", "સાઇન ઇન"))
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                if (!replyError.isNullOrBlank()) {
                    Text(
                        text = replyError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = replyDraft,
                        onValueChange = {
                            replyDraft = it.take(1500)
                            replyError = null
                        },
                        placeholder = { Text(localized(language, "Write a helpful reply (no links)...", "મદદરૂપ જવાબ લખો...")) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("forum_reply_input"),
                        maxLines = 3
                    )
                    Button(
                        onClick = {
                            val trimmed = replyDraft.trim()
                            if (trimmed.length < 2) {
                                replyError = "Reply must be at least 2 characters."
                                return@Button
                            }
                            if (trimmed.contains(Regex("https?://|www\\.", RegexOption.IGNORE_CASE))) {
                                replyError = "External links are not allowed."
                                return@Button
                            }
                            onPostReply(trimmed)
                            replyDraft = ""
                            replyError = null
                        },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("forum_send_reply_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Reply")
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateForumThreadDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onPublish: (threadType: String, examType: String, subject: String, title: String, body: String) -> Unit
) {
    var threadType by remember { mutableStateOf("question") }
    var examType by remember { mutableStateOf("PSI") }
    var subject by remember { mutableStateOf(SeedCatalog.forumSubjects.first()) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = localized(language, "New Forum Thread", "નવો ફોરમ થ્રેડ"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = threadType == "question",
                        onClick = { threadType = "question" },
                        leadingIcon = { Icon(Icons.Default.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Question") },
                        modifier = Modifier.testTag("dialog_type_question")
                    )
                    FilterChip(
                        selected = threadType == "study_tip",
                        onClick = { threadType = "study_tip" },
                        leadingIcon = { Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Study Tip") },
                        modifier = Modifier.testTag("dialog_type_study_tip")
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("PSI", "LRD", "JAIL_SEPOY", "GPSC", "GSSSB", "ALL")) { exam ->
                        FilterChip(
                            selected = examType == exam,
                            onClick = { examType = exam },
                            label = { Text(exam) }
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SeedCatalog.forumSubjects) { subj ->
                        FilterChip(
                            selected = subject == subj,
                            onClick = { subject = subj },
                            label = { Text(subj) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(140)
                        errorMsg = null
                    },
                    label = { Text("Title (5-140 chars)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forum_title_input")
                )

                OutlinedTextField(
                    value = body,
                    onValueChange = {
                        body = it.take(3000)
                        errorMsg = null
                    },
                    label = { Text(if (threadType == "study_tip") "Study Tip Details" else "Question Details") },
                    placeholder = { Text("Explain clearly (external links blocked)") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forum_body_input")
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanBody = body.trim()
                    if (cleanTitle.length < 5) {
                        errorMsg = "Title must be at least 5 characters."
                        return@Button
                    }
                    if (cleanBody.length < 10) {
                        errorMsg = "Details must be at least 10 characters."
                        return@Button
                    }
                    if (cleanTitle.contains(Regex("https?://|www\\.", RegexOption.IGNORE_CASE)) ||
                        cleanBody.contains(Regex("https?://|www\\.", RegexOption.IGNORE_CASE))
                    ) {
                        errorMsg = "External links are not permitted."
                        return@Button
                    }
                    onPublish(threadType, examType, subject, cleanTitle, cleanBody)
                },
                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                modifier = Modifier.testTag("publish_forum_thread_button")
            ) {
                Text(localized(language, "Publish", "પ્રકાશિત કરો"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(localized(language, "Cancel", "રદ કરો"))
            }
        }
    )
}
