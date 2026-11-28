package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.localized
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import java.util.Locale
import kotlin.math.roundToInt

enum class TimerUrgency {
    NORMAL,
    WARNING,
    CRITICAL,
    EXPIRED
}

fun formatExamTimer(remainingSeconds: Long): String {
    val safeSec = remainingSeconds.coerceAtLeast(0L)
    val hours = safeSec / 3600L
    val mins = (safeSec % 3600L) / 60L
    val secs = safeSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

fun computeTimeProgress(remainingSeconds: Long, totalDurationSeconds: Long): Float {
    val total = totalDurationSeconds.coerceAtLeast(1L).toFloat()
    return (remainingSeconds.coerceAtLeast(0L).toFloat() / total).coerceIn(0f, 1f)
}

fun resolveTimerUrgency(remainingSeconds: Long, totalDurationSeconds: Long): TimerUrgency {
    val safeRemaining = remainingSeconds.coerceAtLeast(0L)
    if (safeRemaining <= 0L) return TimerUrgency.EXPIRED
    if (safeRemaining <= 60L) return TimerUrgency.CRITICAL
    val withinLastTwentyPercent = totalDurationSeconds > 0L && (safeRemaining * 5L) <= totalDurationSeconds
    if (safeRemaining <= 300L || withinLastTwentyPercent) return TimerUrgency.WARNING
    return TimerUrgency.NORMAL
}

@Composable
fun MockTestTimer(
    sessionKey: String,
    remainingSeconds: Long,
    totalDurationSeconds: Long,
    isSubmitting: Boolean,
    language: AppLanguage,
    onTimeExpired: () -> Unit,
    modifier: Modifier = Modifier
) {
    var hasTriggeredExpiry by remember(sessionKey) { mutableStateOf(false) }

    LaunchedEffect(sessionKey, remainingSeconds, isSubmitting) {
        if (remainingSeconds <= 0L && !isSubmitting && !hasTriggeredExpiry) {
            hasTriggeredExpiry = true
            onTimeExpired()
        }
    }

    val urgency = if (isSubmitting && remainingSeconds <= 0L) {
        TimerUrgency.EXPIRED
    } else {
        resolveTimerUrgency(remainingSeconds, totalDurationSeconds)
    }

    val rawProgress = computeTimeProgress(remainingSeconds, totalDurationSeconds)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "timer_progress"
    )

    val targetAccent = when (urgency) {
        TimerUrgency.NORMAL -> MaterialTheme.colorScheme.primary
        TimerUrgency.WARNING -> AmberWarning
        TimerUrgency.CRITICAL, TimerUrgency.EXPIRED -> CrimsonError
    }
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 300),
        label = "timer_accent"
    )

    val targetContainer = when (urgency) {
        TimerUrgency.NORMAL -> MaterialTheme.colorScheme.surface
        TimerUrgency.WARNING -> AmberWarning.copy(alpha = 0.08f)
        TimerUrgency.CRITICAL, TimerUrgency.EXPIRED -> CrimsonError.copy(alpha = 0.11f)
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = tween(durationMillis = 300),
        label = "timer_container"
    )

    val pulseTransition = rememberInfiniteTransition(label = "critical_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val indicatorAlpha = if (urgency == TimerUrgency.CRITICAL) pulseAlpha else 1f

    val formattedTime = formatExamTimer(remainingSeconds)
    val totalMinutes = (totalDurationSeconds.coerceAtLeast(60L) / 60L)
    val percentRemaining = (rawProgress * 100f).roundToInt()

    val headerLabel = when (urgency) {
        TimerUrgency.NORMAL -> localized(language, "TIME REMAINING", "બાકી સમય")
        TimerUrgency.WARNING -> localized(language, "WRAP UP SOON", "સમય ઓછો છે")
        TimerUrgency.CRITICAL -> localized(language, "FINAL MINUTE", "અંતિમ મિનિટ")
        TimerUrgency.EXPIRED -> localized(language, "TIME EXPIRED", "સમય સમાપ્ત")
    }

    val statusPillText = when {
        isSubmitting || urgency == TimerUrgency.EXPIRED -> localized(language, "AUTO-SUBMIT", "ઓટો-સબમિટ")
        urgency == TimerUrgency.CRITICAL -> localized(language, "URGENT", "તાત્કાલિક")
        urgency == TimerUrgency.WARNING -> "$percentRemaining% LEFT"
        else -> "$percentRemaining% LEFT"
    }

    val subLabel = when {
        isSubmitting || urgency == TimerUrgency.EXPIRED ->
            localized(language, "Time up • Auto-submitting your exam...", "સમય સમાપ્ત • પરીક્ષા ઓટો-સબમિટ થઈ રહી છે...")
        urgency == TimerUrgency.CRITICAL ->
            localized(language, "Auto-submits automatically at 00:00", "00:00 થતાં આપમેળે સબમિટ થશે")
        else ->
            localized(language, "Allotted: ${totalMinutes}m • Auto-submits at 00:00", "કુલ સમય: ${totalMinutes} મિનિટ • 00:00 પર ઓટો-સબમિટ")
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val borderColor = when (urgency) {
        TimerUrgency.NORMAL -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        TimerUrgency.WARNING -> AmberWarning.copy(alpha = 0.55f)
        TimerUrgency.CRITICAL, TimerUrgency.EXPIRED -> CrimsonError.copy(alpha = 0.70f)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(if (urgency == TimerUrgency.CRITICAL) 1.5.dp else 1.dp, borderColor),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "Remaining exam time $formattedTime, $headerLabel"
            }
            .testTag("mock_test_timer")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .alpha(indicatorAlpha)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 4.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    if (isSubmitting || urgency == TimerUrgency.EXPIRED) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.2.dp,
                            color = CrimsonError
                        )
                    } else {
                        Icon(
                            imageVector = when (urgency) {
                                TimerUrgency.CRITICAL -> Icons.Default.Warning
                                TimerUrgency.WARNING -> Icons.Default.Alarm
                                else -> Icons.Default.Timer
                            },
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (urgency == TimerUrgency.CRITICAL || urgency == TimerUrgency.NORMAL) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .alpha(indicatorAlpha)
                                    .clip(CircleShape)
                                    .background(
                                        if (urgency == TimerUrgency.CRITICAL) CrimsonError else EmeraldSuccess
                                    )
                            )
                        }
                        Text(
                            text = headerLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.headlineSmall.merge(
                            TextStyle(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            )
                        ),
                        color = if (urgency == TimerUrgency.CRITICAL || urgency == TimerUrgency.EXPIRED) {
                            CrimsonError
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.testTag("mock_test_timer_text")
                    )
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (urgency == TimerUrgency.CRITICAL || urgency == TimerUrgency.EXPIRED) {
                            CrimsonError
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.testTag("mock_test_timer_status")
                ) {
                    Text(
                        text = statusPillText,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = accentColor,
                trackColor = trackColor.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .testTag("mock_test_timer_progress")
            )
        }
    }
}
