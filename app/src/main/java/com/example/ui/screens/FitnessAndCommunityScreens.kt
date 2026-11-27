package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.localized
import com.example.data.SeedCatalog
import com.example.model.CommunityMessage
import com.example.model.FitnessLog
import com.example.model.LeaderboardEntry
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SaffronPrimary
import com.example.viewmodel.AiStreamState

@Composable
fun FitnessTrackerScreen(
    language: AppLanguage,
    logs: List<FitnessLog>,
    aiFitnessState: AiStreamState,
    onAddLog: (activityType: String, distanceMeters: Long, durationSeconds: Long, notes: String) -> Unit,
    onDeleteLog: (String) -> Unit,
    onRequestAiPlan: (gender: String) -> Unit
) {
    var activityType by remember { mutableStateOf("running") }
    var distanceInput by remember { mutableStateOf("5000") }
    var minutesInput by remember { mutableStateOf("22") }
    var secondsInput by remember { mutableStateOf("30") }
    var notesInput by remember { mutableStateOf("") }
    var selectedGender by remember { mutableStateOf("Male") }
    var selectedStandardExam by remember { mutableStateOf("PSI") }

    val matchingStandard = remember(selectedStandardExam, selectedGender) {
        SeedCatalog.defaultPhysicalStandards.firstOrNull {
            it.examType == selectedStandardExam && it.gender == selectedGender
        } ?: SeedCatalog.defaultPhysicalStandards.first()
    }

    val bestRun = remember(logs) {
        logs.filter { it.activityType == "running" && it.distanceMeters >= 1600 }
            .minByOrNull { it.paceSecPerKm }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = EmeraldSuccess)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = localized(language, "Physical Ground Tracker", "શારીરિક કસોટી ટ્રેકર"),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            Text(
                text = localized(
                    language,
                    "Log 5000m / 1600m runs, monitor pace, and review configurable PSI/LRD physical targets.",
                    "૫૦૦૦ મીટર / ૧૬૦૦ મીટર દોડ નોંધો, ઝડપ તપાસો અને PSI/LRD ધોરણો જુઓ."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Configurable Physical Standards Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(localized(language, "Exam Physical Standards (Configurable)", "પરીક્ષા શારીરિક ધોરણો"), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("PSI", "LRD").forEach { exam ->
                            FilterChip(selected = selectedStandardExam == exam, onClick = { selectedStandardExam = exam }, label = { Text(exam) })
                        }
                        listOf("Male", "Female").forEach { g ->
                            FilterChip(selected = selectedGender == g, onClick = { selectedGender = g }, label = { Text(g) })
                        }
                    }
                    Text("• Run Target: ${matchingStandard.runDistanceMeters}m — ${matchingStandard.maxTimeDisplay}")
                    Text("• Long Jump: ${matchingStandard.longJumpTarget} | High Jump: ${matchingStandard.highJumpTarget}")
                    Text(matchingStandard.note, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (bestRun != null) {
                        Surface(
                            color = EmeraldSuccess.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Personal Best Pace: ${bestRun.paceSecPerKm / 60}m ${bestRun.paceSecPerKm % 60}s / km (${bestRun.distanceMeters}m)",
                                color = EmeraldSuccess,
                                fontFamily = MonoFontFamily,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Log Workout Form
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(localized(language, "Log Today's Ground Session", "આજની ગ્રાઉન્ડ પ્રેક્ટિસ નોંધો"), style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("running", "long_jump", "high_jump", "strength")) { type ->
                            FilterChip(
                                selected = activityType == type,
                                onClick = { activityType = type },
                                label = { Text(type.replace("_", " ").replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = distanceInput,
                            onValueChange = { distanceInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Meters") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minutesInput,
                            onValueChange = { minutesInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = secondsInput,
                            onValueChange = { secondsInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Sec") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it },
                        label = { Text("Ground notes (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val dist = distanceInput.toLongOrNull() ?: 0L
                            val totalSec = (minutesInput.toLongOrNull() ?: 0L) * 60L + (secondsInput.toLongOrNull() ?: 0L)
                            onAddLog(activityType, dist, totalSec, notesInput)
                            notesInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("log_fitness_button")
                    ) {
                        Text(localized(language, "Save Workout Log", "લોગ સાચવો"))
                    }
                }
            }
        }

        // AI Fitness Coach Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SaffronPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(localized(language, "AI Physical Training Plan", "AI શારીરિક તાલીમ પ્લાન"), style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "General fitness education only — not medical diagnosis. Do not ignore pain or injury.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { onRequestAiPlan(selectedGender) },
                        enabled = aiFitnessState !is AiStreamState.Loading && aiFitnessState !is AiStreamState.Streaming,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(localized(language, "Generate Personalized Plan", "AI તાલીમ પ્લાન બનાવો"))
                    }
                    when (aiFitnessState) {
                        AiStreamState.Idle -> Unit
                        AiStreamState.Loading -> CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        is AiStreamState.Streaming -> Text(aiFitnessState.text, style = MaterialTheme.typography.bodyMedium)
                        is AiStreamState.Success -> Text(aiFitnessState.text, style = MaterialTheme.typography.bodyMedium)
                        is AiStreamState.Error -> Text(aiFitnessState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // Distance Progress Mini Chart
        if (logs.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Recent Session Distances", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        val maxDist = (logs.maxOfOrNull { it.distanceMeters } ?: 5000L).coerceAtLeast(1000L).toFloat()
                        val recent = logs.take(7).reversed()
                        Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                            val slot = size.width / recent.size.coerceAtLeast(1)
                            val w = (slot * 0.45f).coerceAtMost(36f)
                            recent.forEachIndexed { idx, log ->
                                val ratio = (log.distanceMeters / maxDist).coerceIn(0.1f, 1f)
                                val left = idx * slot + (slot - w) / 2f
                                drawRoundRect(
                                    color = EmeraldSuccess,
                                    topLeft = Offset(left, size.height * (1f - ratio)),
                                    size = Size(w, size.height * ratio),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                            }
                        }
                    }
                }
            }
        }

        items(logs, key = { it.id }) { log ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${log.activityType.replace("_", " ").uppercase()} • ${log.distanceMeters}m",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Time: ${log.durationSeconds / 60}m ${log.durationSeconds % 60}s • Pace: ${log.paceSecPerKm / 60}m${log.paceSecPerKm % 60}s/km",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = MonoFontFamily
                        )
                        if (log.notes.isNotBlank()) {
                            Text(log.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { onDeleteLog(log.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete log")
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityAndLeaderboardScreen(
    language: AppLanguage,
    currentUserId: String?,
    selectedRoomId: String,
    messages: List<CommunityMessage>,
    selectedLeaderboardExam: String,
    leaderboardEntries: List<LeaderboardEntry>,
    isGuestMode: Boolean = false,
    onSignInClick: () -> Unit = {},
    onSelectRoom: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onReportMessage: (String, String) -> Unit,
    onSelectLeaderboardExam: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var messageDraft by remember { mutableStateOf("") }
    var reportTarget by remember { mutableStateOf<CommunityMessage?>(null) }
    var reportReason by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(localized(language, "Community Rooms", "ચર્ચા રૂમ")) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(localized(language, "Leaderboard", "લીડરબોર્ડ")) }
            )
        }

        if (selectedTab == 0) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SeedCatalog.communityRooms, key = { it.id }) { room ->
                    FilterChip(
                        selected = selectedRoomId == room.id,
                        onClick = { onSelectRoom(room.id) },
                        label = { Text(if (language == AppLanguage.GU) room.titleGu else room.titleEn) }
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isGuestMode) {
                            localized(
                                language,
                                "Guest Preview: Read-only access. Sign in with Google to post or report.",
                                "ગેસ્ટ પ્રીવ્યૂ: માત્ર વાંચન માટે. પોસ્ટ કરવા Google સાઇન ઇન કરો."
                            )
                        } else {
                            "Privacy & Safety: Usernames only. External links and personal contact info are blocked."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (isGuestMode) {
                        TextButton(onClick = onSignInClick) {
                            Text(localized(language, "Sign In", "સાઇન ઇન"))
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Text(
                            text = localized(language, "No messages in this room yet. Start a respectful study discussion!", "આ રૂમમાં હજુ કોઈ સંદેશ નથી. અભ્યાસની ચર્ચા શરૂ કરો!"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    val isMine = currentUserId != null && msg.authorId == currentUserId
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "@${msg.authorUsername}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SaffronPrimary
                                )
                                Row {
                                    if (isMine) {
                                        IconButton(onClick = { onDeleteMessage(msg.id) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete message", modifier = Modifier.size(18.dp))
                                        }
                                    } else {
                                        IconButton(onClick = { reportTarget = msg }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Flag, contentDescription = "Report message", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(msg.text, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = messageDraft,
                    onValueChange = { messageDraft = it },
                    placeholder = { Text("Ask a doubt (no links)...") },
                    modifier = Modifier.weight(1f),
                    maxLines = 3
                )
                Button(
                    onClick = {
                        if (messageDraft.isNotBlank()) {
                            onSendMessage(messageDraft)
                            messageDraft = ""
                        }
                    },
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = KhakiGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = localized(language, "Academy Practice Rankings", "એકેડેમી પ્રેક્ટિસ રેન્કિંગ"),
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                    Text(
                        text = "Practice test standings only — distinct from official Gujarat Government merit lists.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("PSI", "LRD", "JAIL_SEPOY", "GPSC", "GSSSB")) { exam ->
                            FilterChip(
                                selected = selectedLeaderboardExam == exam,
                                onClick = { onSelectLeaderboardExam(exam) },
                                label = { Text(exam) }
                            )
                        }
                    }
                }

                if (leaderboardEntries.isEmpty()) {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Complete a $selectedLeaderboardExam test in the Tests tab to appear on the practice leaderboard!",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                }

                itemsIndexed(leaderboardEntries, key = { _, e -> e.id }) { index, entry ->
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Surface(
                                    color = if (index < 3) SaffronPrimary else NavyPrimary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Text(
                                            text = "#${index + 1}",
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = if (index < 3) Color.White else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("@${entry.username}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${entry.district} • ${entry.testTitle}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${entry.score} pts",
                                    fontFamily = MonoFontFamily,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${entry.accuracyPercent.toInt()}% • ${entry.timeConsumedSec}s",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    reportTarget?.let { msg ->
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = SaffronPrimary) },
            title = { Text("Report Message") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reporting message by @${msg.authorUsername}")
                    OutlinedTextField(
                        value = reportReason,
                        onValueChange = { reportReason = it },
                        label = { Text("Reason (spam, abuse, misleading)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReportMessage(msg.id, reportReason.ifBlank { "Inappropriate content" })
                    reportReason = ""
                    reportTarget = null
                }) { Text("Submit Report") }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }) { Text("Cancel") }
            }
        )
    }
}
