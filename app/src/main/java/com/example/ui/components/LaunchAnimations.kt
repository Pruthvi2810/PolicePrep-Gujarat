package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SaffronPrimary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class LaunchPhase {
    MARCH_AND_CREST,
    PCR_112,
    ACADEMY_LOADER
}

@Composable
fun AnimatedLaunchExperience(
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }

    var phaseIndex by remember { mutableIntStateOf(0) }
    val phases = LaunchPhase.entries

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            delay(900L)
            onFinished()
            return@LaunchedEffect
        }
        // Phase 1: Police March + Academy Crest Reveal (~2.3s)
        delay(2300L)
        phaseIndex = 1
        // Phase 2: PCR Emergency 112 Showcase (~1.8s)
        delay(1800L)
        phaseIndex = 2
        // Phase 3: Academy Loader (~1.2s)
        delay(1200L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF061126), NavyDeep, Color(0xFF0E2754))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Subtle Parade Spotlight Beams
        SpotlightBackdrop(modifier = Modifier.fillMaxSize())

        // Skip Button (always responsive & accessible)
        TextButton(
            onClick = onFinished,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .testTag("skip_intro_button"),
            colors = ButtonDefaults.textButtonColors(contentColor = Color.White.copy(alpha = 0.85f))
        ) {
            Text("Skip Intro", style = MaterialTheme.typography.labelLarge)
        }

        AnimatedContent(
            targetState = phases[phaseIndex],
            transitionSpec = {
                fadeIn(tween(350)) togetherWith fadeOut(tween(300))
            },
            label = "launch_phase",
            modifier = Modifier.fillMaxSize()
        ) { phase ->
            when (phase) {
                LaunchPhase.MARCH_AND_CREST -> PoliceMarchPhase(reducedMotion)
                LaunchPhase.PCR_112 -> PcrEmergencyPhase(reducedMotion)
                LaunchPhase.ACADEMY_LOADER -> AcademyLoaderPhase()
            }
        }

        // Non-government educational disclaimer footer
        Text(
            text = "Independent educational preparation app • Not affiliated with Gujarat Police or 112",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.58f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        )
    }
}

@Composable
private fun SpotlightBackdrop(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "spotlight")
    val sweep by infinite.animateFloat(
        initialValue = -0.15f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(SaffronPrimary.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(w * (0.5f + sweep), h * 0.34f),
                radius = w * 0.7f
            ),
            center = Offset(w * (0.5f + sweep), h * 0.34f),
            radius = w * 0.7f
        )
    }
}

@Composable
private fun PoliceMarchPhase(reducedMotion: Boolean) {
    val infinite = rememberInfiniteTransition(label = "march")
    val marchCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "march_cycle"
    )

    val officerSlide by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "slide"
    )

    val bounce = if (reducedMotion) 0f else kotlin.math.abs(sin(marchCycle)) * 6f
    val strideSwing = if (reducedMotion) 0f else sin(marchCycle) * 18f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Stylized 3D Officer + Synchronized Parade March Silhouette Badge
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(210.dp)
                .offset { IntOffset(0, (-bounce).roundToInt()) }
                .scale(0.85f + 0.15f * officerSlide)
        ) {
            // Outer Gold/Saffron Ring
            Box(
                modifier = Modifier
                    .size(196.dp)
                    .clip(CircleShape)
                    .border(3.dp, KhakiGold.copy(alpha = 0.75f), CircleShape)
                    .background(NavyPrimary.copy(alpha = 0.45f))
            )
            Image(
                painter = painterResource(id = R.drawable.img_police_officer),
                contentDescription = "Stylized Police Academy Cadet",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(182.dp)
                    .clip(CircleShape)
            )
            // Stylized Marching Cadet Indicator on bottom rim
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(64.dp, 28.dp)
            ) {
                val cx = size.width / 2f
                // Left/Right synchronized leg strokes
                drawLine(
                    color = SaffronPrimary,
                    start = Offset(cx, 6f),
                    end = Offset(cx - strideSwing, size.height - 4f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = KhakiGold,
                    start = Offset(cx, 6f),
                    end = Offset(cx + strideSwing, size.height - 4f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Academy Crest Reveal
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(500)) + scaleIn(tween(500))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, KhakiGold.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_icon_crest),
                    contentDescription = "Academy Crest",
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "PSI • LRD • JAIL SEPOY PREP",
                    style = MaterialTheme.typography.labelSmall,
                    color = KhakiGold,
                    letterSpacing = 1.2.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "GUJARAT POLICE ACADEMY",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "\"Train Smart. Prepare Strong. Serve the Nation.\"",
            style = MaterialTheme.typography.titleMedium,
            color = SaffronPrimary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PcrEmergencyPhase(reducedMotion: Boolean) {
    val infinite = rememberInfiniteTransition(label = "pcr")
    val sirenPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(360, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "siren"
    )
    val vehicleOffset by animateFloatAsState(
        targetValue = 0f,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "pcr_drive"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .offset { IntOffset(vehicleOffset.roundToInt(), 0) }
                .clip(RoundedCornerShape(24.dp))
                .border(1.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(24.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_pcr_vehicle),
                contentDescription = "Stylized Police PCR Vehicle",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (!reducedMotion) {
                // Flashing Emergency Light Glow Overlay
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp)
                        .size(width = 140.dp, height = 36.dp)
                        .alpha(0.35f + 0.55f * sirenPulse)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF2563EB), Color.Transparent, Color(0xFFEF4444))
                            ),
                            shape = CircleShape
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Surface(
            color = SaffronPrimary.copy(alpha = 0.16f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.border(1.dp, SaffronPrimary.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
        ) {
            Text(
                text = "POLICE PCR – EMERGENCY 112",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Emergency 112 awareness & policing GK reference for competitive exam aspirants (this app does not provide emergency services).",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AcademyLoaderPhase() {
    val infinite = rememberInfiniteTransition(label = "loader_spin")
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(148.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                rotate(ringRotation) {
                    drawArc(
                        color = SaffronPrimary,
                        startAngle = 0f,
                        sweepAngle = 110f,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = KhakiGold,
                        startAngle = 180f,
                        sweepAngle = 110f,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                }
            }
            Image(
                painter = painterResource(id = R.drawable.img_app_icon_crest),
                contentDescription = "Gujarat Police Academy Crest",
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        CircularProgressIndicator(
            color = SaffronPrimary,
            trackColor = Color.White.copy(alpha = 0.18f),
            modifier = Modifier.size(30.dp),
            strokeWidth = 3.dp
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Preparing Your Academy...",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
    }
}
