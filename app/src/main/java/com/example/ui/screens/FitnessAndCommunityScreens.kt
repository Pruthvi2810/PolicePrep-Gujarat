package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.model.PhysicalStandardRule
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SaffronPrimary
import com.example.viewmodel.AiStreamState
import java.util.Locale
import kotlin.math.roundToLong

internal data class RecruitmentReadinessSummary(
    val progress: Float,
    val isQualified: Boolean,
    val headline: String,
    val detail: String
)

internal fun formatDurationMmSs(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    return "${safe / 60}m ${String.format(Locale.US, "%02d", safe % 60)}s"
}

internal fun evaluateRunningReadiness(
    logs: List<FitnessLog>,
    standard: PhysicalStandardRule
): RecruitmentReadinessSummary {
    val targetRuns = logs.filter {
        it.activityType == "running" && it.distanceMeters >= standard.runDistanceMeters && it.durationSeconds > 0L
    }
    val best = targetRuns.minByOrNull { it.durationSeconds }
    val targetTimeFormatted = formatDurationMmSs(standard.maxRunTimeSeconds)
    if (best == null) {
        return RecruitmentReadinessSummary(
            progress = 0f,
            isQualified = false,
            headline = "Target: ${standard.runDistanceMeters}m in ≤ $targetTimeFormatted",
            detail = "Log a ${standard.runDistanceMeters}m run to track your qualifying readiness."
        )
    }
    val isQual = best.durationSeconds <= standard.maxRunTimeSeconds
    val ratio = (standard.maxRunTimeSeconds.toFloat() / best.durationSeconds.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val diff = best.durationSeconds - standard.maxRunTimeSeconds
    val detailText = if (isQual) {
        "Qualifying pace! ${formatDurationMmSs(-diff)} faster than $targetTimeFormatted cutoff."
    } else {
        "${formatDurationMmSs(diff)} above $targetTimeFormatted cutoff."
    }
    return RecruitmentReadinessSummary(
        progress = if (isQual) 1f else ratio,
        isQualified = isQual,
        headline = "Best ${best.distanceMeters}m: ${formatDurationMmSs(best.durationSeconds)} (Max $targetTimeFormatted)",
        detail = detailText
    )
}

internal fun evaluateLongJumpReadiness(
    logs: List<FitnessLog>,
    standard: PhysicalStandardRule
): RecruitmentReadinessSummary {
    val jumps = logs.filter { it.activityType == "long_jump" && it.effectiveDistanceCm > 0L }
    val best = jumps.maxByOrNull { it.effectiveDistanceCm }
    val targetM = standard.longJumpTargetMeters
    val targetFt = targetM * 3.28084
    if (best == null) {
        return RecruitmentReadinessSummary(
            progress = 0f,
            isQualified = false,
            headline = "Target: ${String.format(Locale.US, "%.2f", targetM)}m (${String.format(Locale.US, "%.1f", targetFt)} ft)",
            detail = "Log a long jump distance to measure progress toward recruitment target."
        )
    }
    val bestM = best.effectiveDistanceMetersDecimal
    val bestFt = bestM * 3.28084
    val isQual = bestM + 0.001 >= targetM
    val ratio = (bestM / targetM.coerceAtLeast(0.1)).toFloat().coerceIn(0f, 1f)
    val diff = bestM - targetM
    val detailText = if (isQual) {
        "Target achieved! +${String.format(Locale.US, "%.2f", diff)}m above ${String.format(Locale.US, "%.2f", targetM)}m benchmark."
    } else {
        "${String.format(Locale.US, "%.2f", -diff)}m more needed to reach ${String.format(Locale.US, "%.2f", targetM)}m."
    }
    return RecruitmentReadinessSummary(
        progress = if (isQual) 1f else ratio,
        isQualified = isQual,
        headline = "Best Jump: ${String.format(Locale.US, "%.2f", bestM)}m (${String.format(Locale.US, "%.1f", bestFt)} ft)",
        detail = detailText
    )
}

@Composable
fun FitnessTrackerScreen(
    language: AppLanguage,
    logs: List<FitnessLog>,
    aiFitnessState: AiStreamState,
    onAddLog: (activityType: String, distanceMeters: Long, durationSeconds: Long, notes: String, distanceCentimeters: Long) -> Unit,
    onDeleteLog: (String) -> Unit,
    onRequestAiPlan: (gender: String) -> Unit
) {
    var activityType by remember { mutableStateOf("running") }
    var distanceInput by remember { mutableStateOf("5000") }
    var minutesInput by remember { mutableStateOf("22") }
    var secondsInput by remember { mutableStateOf("30") }
    var jumpDistanceInput by remember { mutableStateOf("4.20") }
    var jumpUnitMeters by remember { mutableStateOf(true) }
    var notesInput by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    var selectedGender by remember { mutableStateOf("Male") }
    var selectedStandardExam by remember { mutableStateOf("PSI") }

    val matchingStandard = remember(selectedStandardExam, selectedGender) {
        SeedCatalog.defaultPhysicalStandards.firstOrNull {
            it.examType == selectedStandardExam && it.gender == selectedGender
        } ?: SeedCatalog.defaultPhysicalStandards.first()
    }

    val runReadiness = remember(logs, matchingStandard) {
        evaluateRunningReadiness(logs, matchingStandard)
    }
    val jumpReadiness = remember(logs, matchingStandard) {
        evaluateLongJumpReadiness(logs, matchingStandard)
    }
    val runningLogs = remember(logs) {
        logs.filter { it.activityType == "running" && it.durationSeconds > 0L }.take(10).reversed()
    }
    val longJumpLogs = remember(logs) {
        logs.filter { it.activityType == "long_jump" && it.effectiveDistanceCm > 0L }.take(10).reversed()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fitness_tracker_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = EmeraldSuccess)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = localized(language, "Physical Fitness Tracker", "શારીરિક ફિટનેસ ટ્રેકર"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = localized(
                    language,
                    "Log running timings & long jump distances to Firestore and visualize progress toward PSI/LRD physical standards.",
                    "દોડનો સમય અને લાંબી કૂદનું અંતર Firestore માં સાચવો અને PSI/LRD ધોરણો તરફ પ્રગતિ જુઓ."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. Recruitment Standards Readiness Hero Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = NavyDeep),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fitness_standards_progress_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(NavyDeep, NavyPrimary)))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = localized(language, "Recruitment Standards Progress", "ભરતી શારીરિક ધોરણ પ્રગતિ"),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("PSI", "LRD").forEach { exam ->
                            FilterChip(
                                selected = selectedStandardExam == exam,
                                onClick = {
                                    selectedStandardExam = exam
                                    val rule = SeedCatalog.defaultPhysicalStandards.firstOrNull {
                                        it.examType == exam && it.gender == selectedGender
                                    }
                                    if (rule != null && activityType == "running") {
                                        distanceInput = rule.runDistanceMeters.toString()
                                    }
                                },
                                label = { Text(exam) },
                                modifier = Modifier.testTag("standard_exam_$exam")
                            )
                        }
                        listOf("Male", "Female").forEach { g ->
                            FilterChip(
                                selected = selectedGender == g,
                                onClick = {
                                    selectedGender = g
                                    val rule = SeedCatalog.defaultPhysicalStandards.firstOrNull {
                                        it.examType == selectedStandardExam && it.gender == g
                                    }
                                    if (rule != null && activityType == "running") {
                                        distanceInput = rule.runDistanceMeters.toString()
                                    }
                                },
                                label = { Text(g) },
                                modifier = Modifier.testTag("standard_gender_$g")
                            )
                        }
                    }

                    StandardProgressGauge(
                        title = "Running (${matchingStandard.runDistanceMeters}m)",
                        summary = runReadiness,
                        accent = if (runReadiness.isQualified) EmeraldSuccess else SaffronPrimary
                    )

                    StandardProgressGauge(
                        title = "Long Jump Benchmark",
                        summary = jumpReadiness,
                        accent = if (jumpReadiness.isQualified) EmeraldSuccess else KhakiGold
                    )

                    Text(
                        text = matchingStandard.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        }

        // 2. Ground Session Logger (Running Timings & Long Jump Distances)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fitness_logger_card")
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = localized(language, "Log Ground Session (Firestore Sync)", "આજની ગ્રાઉન્ડ પ્રેક્ટિસ નોંધો"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("running", "long_jump", "high_jump", "strength")) { type ->
                            val label = when (type) {
                                "running" -> "Running"
                                "long_jump" -> "Long Jump"
                                "high_jump" -> "High Jump"
                                else -> "Strength"
                            }
                            FilterChip(
                                selected = activityType == type,
                                onClick = {
                                    activityType = type
                                    inputError = null
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("fitness_type_$type")
                            )
                        }
                    }

                    if (activityType == "running") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5000, 1600, 800).forEach { preset ->
                                FilterChip(
                                    selected = distanceInput == preset.toString(),
                                    onClick = { distanceInput = preset.toString() },
                                    label = { Text("${preset}m") },
                                    modifier = Modifier.testTag("run_preset_${preset}m")
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = distanceInput,
                                onValueChange = {
                                    distanceInput = it.filter { ch -> ch.isDigit() }.take(6)
                                    inputError = null
                                },
                                label = { Text("Distance (m)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1.2f).testTag("run_distance_input")
                            )
                            OutlinedTextField(
                                value = minutesInput,
                                onValueChange = {
                                    minutesInput = it.filter { ch -> ch.isDigit() }.take(3)
                                    inputError = null
                                },
                                label = { Text("Min") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("run_minutes_input")
                            )
                            OutlinedTextField(
                                value = secondsInput,
                                onValueChange = {
                                    secondsInput = it.filter { ch -> ch.isDigit() }.take(2)
                                    inputError = null
                                },
                                label = { Text("Sec") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("run_seconds_input")
                            )
                        }
                        val d = distanceInput.toLongOrNull() ?: 0L
                        val t = (minutesInput.toLongOrNull() ?: 0L) * 60L + (secondsInput.toLongOrNull() ?: 0L)
                        if (d > 0L && t > 0L) {
                            val pace = ((t * 1000.0) / d).toLong()
                            val qualifies = d >= matchingStandard.runDistanceMeters && t <= matchingStandard.maxRunTimeSeconds
                            Surface(
                                color = (if (qualifies) EmeraldSuccess else SaffronPrimary).copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Pace: ${pace / 60}m ${String.format(Locale.US, "%02d", pace % 60)}s / km" +
                                        if (d >= matchingStandard.runDistanceMeters) {
                                            if (qualifies) " • Meets ${selectedStandardExam} $selectedGender cutoff!"
                                            else " • Target: ≤ ${formatDurationMmSs(matchingStandard.maxRunTimeSeconds)}"
                                        } else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = MonoFontFamily,
                                    color = if (qualifies) EmeraldSuccess else SaffronPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    } else if (activityType == "long_jump" || activityType == "high_jump") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = jumpUnitMeters,
                                onClick = {
                                    if (!jumpUnitMeters) {
                                        val ft = jumpDistanceInput.toDoubleOrNull()
                                        if (ft != null && ft > 0) {
                                            jumpDistanceInput = String.format(Locale.US, "%.2f", ft * 0.3048)
                                        }
                                        jumpUnitMeters = true
                                    }
                                },
                                label = { Text("Meters (m)") },
                                modifier = Modifier.testTag("jump_unit_meters")
                            )
                            FilterChip(
                                selected = !jumpUnitMeters,
                                onClick = {
                                    if (jumpUnitMeters) {
                                        val m = jumpDistanceInput.toDoubleOrNull()
                                        if (m != null && m > 0) {
                                            jumpDistanceInput = String.format(Locale.US, "%.1f", m * 3.28084)
                                        }
                                        jumpUnitMeters = false
                                    }
                                },
                                label = { Text("Feet (ft)") },
                                modifier = Modifier.testTag("jump_unit_feet")
                            )
                        }
                        OutlinedTextField(
                            value = jumpDistanceInput,
                            onValueChange = { raw ->
                                val filtered = raw.filter { ch -> ch.isDigit() || ch == '.' }
                                if (filtered.count { it == '.' } <= 1) {
                                    jumpDistanceInput = filtered.take(6)
                                    inputError = null
                                }
                            },
                            label = {
                                Text(
                                    if (jumpUnitMeters) {
                                        "${if (activityType == "long_jump") "Long Jump" else "High Jump"} Distance (meters)"
                                    } else {
                                        "${if (activityType == "long_jump") "Long Jump" else "High Jump"} Distance (feet)"
                                    }
                                )
                            },
                            placeholder = { Text(if (jumpUnitMeters) "e.g. 4.35" else "e.g. 14.3") },
                            leadingIcon = { Icon(Icons.Default.LinearScale, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("jump_distance_input")
                        )
                        val parsedVal = jumpDistanceInput.toDoubleOrNull() ?: 0.0
                        val metersVal = if (jumpUnitMeters) parsedVal else parsedVal * 0.3048
                        val feetVal = metersVal * 3.28084
                        val benchmarkM = if (activityType == "long_jump") matchingStandard.longJumpTargetMeters else matchingStandard.highJumpTargetMeters
                        if (metersVal > 0.0) {
                            val meets = metersVal + 0.001 >= benchmarkM
                            Surface(
                                color = (if (meets) EmeraldSuccess else SaffronPrimary).copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", metersVal)} m (${String.format(Locale.US, "%.1f", feetVal)} ft) • " +
                                        if (meets) "Meets $selectedStandardExam $selectedGender target!"
                                        else "Target: ${String.format(Locale.US, "%.2f", benchmarkM)} m",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = MonoFontFamily,
                                    color = if (meets) EmeraldSuccess else SaffronPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = minutesInput,
                                onValueChange = {
                                    minutesInput = it.filter { ch -> ch.isDigit() }.take(3)
                                    inputError = null
                                },
                                label = { Text("Duration (Min)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = secondsInput,
                                onValueChange = {
                                    secondsInput = it.filter { ch -> ch.isDigit() }.take(2)
                                    inputError = null
                                },
                                label = { Text("Sec") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it },
                        label = { Text("Ground notes (optional)") },
                        placeholder = { Text("Track conditions, wind, footwear...") },
                        modifier = Modifier.fillMaxWidth().testTag("fitness_notes_input")
                    )

                    if (!inputError.isNullOrBlank()) {
                        Text(
                            text = inputError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Button(
                        onClick = {
                            when (activityType) {
                                "running" -> {
                                    val dist = distanceInput.toLongOrNull() ?: 0L
                                    val totalSec = (minutesInput.toLongOrNull() ?: 0L) * 60L + (secondsInput.toLongOrNull() ?: 0L)
                                    if (dist <= 0L || totalSec <= 0L) {
                                        inputError = "Please enter a valid run distance and timing."
                                        return@Button
                                    }
                                    onAddLog("running", dist, totalSec, notesInput, dist * 100L)
                                }
                                "long_jump", "high_jump" -> {
                                    val entered = jumpDistanceInput.toDoubleOrNull() ?: 0.0
                                    val meters = if (jumpUnitMeters) entered else entered * 0.3048
                                    val cm = (meters * 100.0).roundToLong()
                                    if (cm <= 0L || cm > 3000L) {
                                        inputError = "Please enter a valid jump distance (e.g. 4.35 m or 14.3 ft)."
                                        return@Button
                                    }
                                    onAddLog(activityType, (cm + 50L) / 100L, 0L, notesInput, cm)
                                }
                                else -> {
                                    val totalSec = (minutesInput.toLongOrNull() ?: 0L) * 60L + (secondsInput.toLongOrNull() ?: 0L)
                                    if (totalSec <= 0L) {
                                        inputError = "Please enter workout duration."
                                        return@Button
                                    }
                                    onAddLog("strength", 0L, totalSec, notesInput, 0L)
                                }
                            }
                            notesInput = ""
                            inputError = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("log_fitness_button")
                    ) {
                        Text(
                            text = localized(language, "Save Session to Firestore", "ફિટનેસ લોગ સાચવો"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 3. Visual Running Timing Progress Chart
        item {
            RunningTimingChartCard(
                runningLogs = runningLogs,
                standard = matchingStandard
            )
        }

        // 4. Visual Long Jump Distance Progress Chart
        item {
            LongJumpProgressChartCard(
                jumpLogs = longJumpLogs,
                standard = matchingStandard
            )
        }

        // 5. AI Fitness Coach Card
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

        // 6. Session History Header + Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = localized(language, "Logged Ground Sessions", "નોંધાયેલ ગ્રાઉન્ડ સત્રો"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${logs.size} logged",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (logs.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No ground sessions logged yet. Record your first run or long jump above!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(logs, key = { it.id }) { log ->
            FitnessHistoryItemCard(
                log = log,
                standard = matchingStandard,
                onDelete = { onDeleteLog(log.id) }
            )
        }
    }
}

@Composable
private fun StandardProgressGauge(
    title: String,
    summary: RecruitmentReadinessSummary,
    accent: Color
) {
    Surface(
        color = Color.White.copy(alpha = 0.10f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = accent.copy(alpha = 0.24f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (summary.isQualified) "QUALIFIED" else "IN PROGRESS",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (summary.isQualified) EmeraldSuccess else KhakiGold,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = summary.headline,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = MonoFontFamily,
                color = Color.White
            )
            LinearProgressIndicator(
                progress = { summary.progress },
                color = accent,
                trackColor = Color.White.copy(alpha = 0.22f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )
            Text(
                text = summary.detail,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun RunningTimingChartCard(
    runningLogs: List<FitnessLog>,
    standard: PhysicalStandardRule
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("running_progress_chart")
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = SaffronPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Running Timing Progress",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                }
                Surface(
                    color = EmeraldSuccess.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Cutoff ≤ ${formatDurationMmSs(standard.maxRunTimeSeconds)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = EmeraldSuccess,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (runningLogs.isEmpty()) {
                Text(
                    text = "Log your first run above to visualize running timing trends vs the ${standard.runDistanceMeters}m cutoff.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxChartSec = maxOf(
                    standard.maxRunTimeSeconds.toFloat() * 1.15f,
                    (runningLogs.maxOfOrNull { it.durationSeconds } ?: standard.maxRunTimeSeconds).toFloat() * 1.1f
                ).coerceAtLeast(60f)
                val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                val lineColor = SaffronPrimary

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier.height(136.dp).padding(end = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("${(maxChartSec / 60).toInt()}m", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily)
                        Text("${(standard.maxRunTimeSeconds / 60)}m", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, color = EmeraldSuccess)
                        Text("0m", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily)
                    }

                    Canvas(modifier = Modifier.weight(1f).height(136.dp)) {
                        val padX = 16f
                        val padY = 12f
                        val w = (size.width - padX * 2f).coerceAtLeast(1f)
                        val h = (size.height - padY * 2f).coerceAtLeast(1f)
                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                        for (step in 0..2) {
                            val y = padY + h * (step / 2f)
                            drawLine(gridColor, Offset(padX, y), Offset(size.width - padX, y), 1.5f, pathEffect = dash)
                        }

                        // Target cutoff dashed green line
                        val targetY = padY + h * (1f - (standard.maxRunTimeSeconds / maxChartSec).coerceIn(0f, 1f))
                        drawLine(
                            color = EmeraldSuccess,
                            start = Offset(padX, targetY),
                            end = Offset(size.width - padX, targetY),
                            strokeWidth = 3f,
                            pathEffect = dash
                        )

                        val coords = runningLogs.mapIndexed { idx, log ->
                            val x = if (runningLogs.size == 1) padX + w / 2f else padX + w * (idx.toFloat() / (runningLogs.size - 1))
                            val y = padY + h * (1f - (log.durationSeconds / maxChartSec).coerceIn(0f, 1f))
                            Offset(x, y)
                        }

                        if (coords.size >= 2) {
                            val path = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 0 until coords.lastIndex) {
                                    val p0 = coords[i]
                                    val p1 = coords[i + 1]
                                    val midX = (p0.x + p1.x) / 2f
                                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                }
                            }
                            val fill = Path().apply {
                                addPath(path)
                                lineTo(coords.last().x, padY + h)
                                lineTo(coords.first().x, padY + h)
                                close()
                            }
                            drawPath(
                                path = fill,
                                brush = Brush.verticalGradient(
                                    colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent),
                                    startY = padY,
                                    endY = padY + h
                                )
                            )
                            drawPath(path, lineColor, style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }

                        coords.forEachIndexed { idx, pt ->
                            val qualifies = runningLogs[idx].durationSeconds <= standard.maxRunTimeSeconds
                            drawCircle(Color.White, 10f, pt)
                            drawCircle(if (qualifies) EmeraldSuccess else lineColor, 6.5f, pt)
                        }
                    }
                }

                val latestRun = runningLogs.last()
                val fastestRun = runningLogs.minByOrNull { it.durationSeconds }!!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Latest: ${formatDurationMmSs(latestRun.durationSeconds)} (${latestRun.distanceMeters}m)",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily
                    )
                    Text(
                        text = "Best: ${formatDurationMmSs(fastestRun.durationSeconds)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily,
                        color = EmeraldSuccess,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LongJumpProgressChartCard(
    jumpLogs: List<FitnessLog>,
    standard: PhysicalStandardRule
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("long_jump_progress_chart")
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.TrendingUp, contentDescription = null, tint = EmeraldSuccess)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Long Jump Distance Progress",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                }
                Surface(
                    color = EmeraldSuccess.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Target ≥ ${String.format(Locale.US, "%.2f", standard.longJumpTargetMeters)}m",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = EmeraldSuccess,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (jumpLogs.isEmpty()) {
                Text(
                    text = "Log your long jump attempts (in meters or feet) to visualize progress toward the ${String.format(Locale.US, "%.2f", standard.longJumpTargetMeters)}m target.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxMeters = maxOf(
                    standard.longJumpTargetMeters * 1.2,
                    (jumpLogs.maxOfOrNull { it.effectiveDistanceMetersDecimal } ?: standard.longJumpTargetMeters) * 1.15
                ).coerceAtLeast(3.0).toFloat()
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier.height(136.dp).padding(end = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("${String.format(Locale.US, "%.1f", maxMeters)}m", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily)
                        Text("${String.format(Locale.US, "%.2f", standard.longJumpTargetMeters)}m", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, color = EmeraldSuccess)
                        Text("0m", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily)
                    }

                    Canvas(modifier = Modifier.weight(1f).height(136.dp)) {
                        val padY = 10f
                        val h = (size.height - padY * 2f).coerceAtLeast(1f)
                        val slot = size.width / jumpLogs.size.coerceAtLeast(1)
                        val barW = (slot * 0.46f).coerceAtMost(42f)

                        for (step in 0..2) {
                            val y = padY + h * (step / 2f)
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1.5f, pathEffect = dash)
                        }

                        jumpLogs.forEachIndexed { idx, log ->
                            val m = log.effectiveDistanceMetersDecimal.toFloat()
                            val ratio = (m / maxMeters).coerceIn(0.08f, 1f)
                            val barH = h * ratio
                            val left = idx * slot + (slot - barW) / 2f
                            val meets = log.effectiveDistanceMetersDecimal + 0.001 >= standard.longJumpTargetMeters
                            drawRoundRect(
                                color = if (meets) EmeraldSuccess else SaffronPrimary,
                                topLeft = Offset(left, padY + h - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }

                        val targetY = padY + h * (1f - (standard.longJumpTargetMeters.toFloat() / maxMeters).coerceIn(0f, 1f))
                        drawLine(
                            color = EmeraldSuccess,
                            start = Offset(0f, targetY),
                            end = Offset(size.width, targetY),
                            strokeWidth = 3f,
                            pathEffect = dash
                        )
                    }
                }

                val latest = jumpLogs.last()
                val best = jumpLogs.maxByOrNull { it.effectiveDistanceCm }!!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Latest: ${String.format(Locale.US, "%.2f", latest.effectiveDistanceMetersDecimal)}m",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily
                    )
                    Text(
                        text = "Best: ${String.format(Locale.US, "%.2f", best.effectiveDistanceMetersDecimal)}m (${String.format(Locale.US, "%.1f", best.effectiveDistanceMetersDecimal * 3.28084)} ft)",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily,
                        color = EmeraldSuccess,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun FitnessHistoryItemCard(
    log: FitnessLog,
    standard: PhysicalStandardRule,
    onDelete: () -> Unit
) {
    val isJump = log.activityType == "long_jump" || log.activityType == "high_jump"
    val isRun = log.activityType == "running"
    val qualifies = when {
        isRun -> log.distanceMeters >= standard.runDistanceMeters && log.durationSeconds in 1L..standard.maxRunTimeSeconds
        log.activityType == "long_jump" -> log.effectiveDistanceMetersDecimal + 0.001 >= standard.longJumpTargetMeters
        log.activityType == "high_jump" -> log.effectiveDistanceMetersDecimal + 0.001 >= standard.highJumpTargetMeters
        else -> false
    }

    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when {
                            isJump -> "${log.activityType.replace("_", " ").uppercase()} • ${String.format(Locale.US, "%.2f", log.effectiveDistanceMetersDecimal)}m (${String.format(Locale.US, "%.1f", log.effectiveDistanceMetersDecimal * 3.28084)} ft)"
                            isRun -> "RUN • ${log.distanceMeters}m"
                            else -> "STRENGTH"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (qualifies) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Target Met",
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = when {
                        isRun -> "Time: ${formatDurationMmSs(log.durationSeconds)} • Pace: ${log.paceSecPerKm / 60}m ${String.format(Locale.US, "%02d", log.paceSecPerKm % 60)}s/km"
                        isJump -> "Distance logged: ${log.effectiveDistanceCm} cm"
                        else -> "Duration: ${formatDurationMmSs(log.durationSeconds)}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = MonoFontFamily
                )
                if (log.notes.isNotBlank()) {
                    Text(log.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete log")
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
