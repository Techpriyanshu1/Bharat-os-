package com.example.ui.boot

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.BharatLogo
import com.example.ui.theme.BharatEmerald
import com.example.ui.theme.BharatNavyDeep
import com.example.ui.theme.BharatSaffron
import com.example.ui.theme.OutfitDisplay
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class BootPhase {
    BOOTING,
    WELCOME,
    DESKTOP
}

@Composable
fun BootExperience(
    phase: BootPhase,
    animationsEnabled: Boolean,
    autoEnterDesktop: Boolean,
    onBootComplete: () -> Unit,
    onEnterDesktop: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "boot_anim")
    val wheelRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wheel_rotation"
    )
    val ribbonPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ribbon_phase"
    )

    var progress by remember { mutableFloatStateOf(0.08f) }
    var statusLabel by remember { mutableStateOf("Initializing Bharat OS Kernel Bridge...") }
    var revealStarted by remember { mutableStateOf(false) }

    val logoScale by animateFloatAsState(
        targetValue = if (revealStarted) 1f else 0.72f,
        animationSpec = tween(durationMillis = if (animationsEnabled) 750 else 0, easing = FastOutSlowInEasing),
        label = "logo_scale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (revealStarted) 1f else 0f,
        animationSpec = tween(durationMillis = if (animationsEnabled) 650 else 0),
        label = "logo_alpha"
    )

    LaunchedEffect(phase, animationsEnabled) {
        if (phase == BootPhase.BOOTING) {
            revealStarted = true
            val steps = if (animationsEnabled) {
                listOf(
                    0.22f to "Loading Window Compositor & Glass Engine...",
                    0.48f to "Mounting BharatHome & Local Room Database...",
                    0.74f to "Attaching Shell & WebView Subsystems...",
                    0.94f to "Preparing Desktop Workspace...",
                    1.0f to "BHARAT OS 1.0 Ready"
                )
            } else {
                listOf(1.0f to "BHARAT OS 1.0 Ready")
            }
            for ((target, label) in steps) {
                statusLabel = label
                progress = target
                delay(if (animationsEnabled) 420L else 120L)
            }
            delay(220L)
            onBootComplete()
        }
    }

    LaunchedEffect(phase, autoEnterDesktop) {
        if (phase == BootPhase.WELCOME && autoEnterDesktop) {
            delay(1400L)
            onEnterDesktop()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF030611),
                        BharatNavyDeep,
                        Color(0xFF0A142B)
                    )
                )
            )
    ) {
        // Animated Indian Tricolour luminous backdrop waves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shift = (ribbonPhase - 0.5f) * h * 0.08f

            val saffronPath = Path().apply {
                moveTo(0f, h * 0.72f + shift)
                cubicTo(w * 0.3f, h * 0.58f - shift, w * 0.7f, h * 0.84f + shift, w, h * 0.66f - shift)
            }
            val whitePath = Path().apply {
                moveTo(0f, h * 0.75f + shift * 0.6f)
                cubicTo(w * 0.33f, h * 0.62f - shift * 0.6f, w * 0.68f, h * 0.87f + shift * 0.6f, w, h * 0.69f - shift * 0.6f)
            }
            val emeraldPath = Path().apply {
                moveTo(0f, h * 0.78f + shift * 0.3f)
                cubicTo(w * 0.35f, h * 0.66f - shift * 0.3f, w * 0.66f, h * 0.90f + shift * 0.3f, w, h * 0.72f - shift * 0.3f)
            }

            drawPath(
                path = saffronPath,
                brush = Brush.horizontalGradient(listOf(Color.Transparent, BharatSaffron.copy(alpha = 0.42f), Color.Transparent)),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = whitePath,
                brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.25f), Color.Transparent)),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = emeraldPath,
                brush = Brush.horizontalGradient(listOf(Color.Transparent, BharatEmerald.copy(alpha = 0.45f), Color.Transparent)),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        AnimatedContent(
            targetState = phase,
            transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(320)) },
            label = "boot_welcome_transition",
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) { currentPhase ->
            when (currentPhase) {
                BootPhase.BOOTING -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        BharatLogo(
                            modifier = Modifier
                                .size(136.dp)
                                .scale(logoScale)
                                .alpha(logoAlpha),
                            wheelRotationDeg = if (animationsEnabled) wheelRotation else 0f,
                            glowAlpha = 0.9f
                        )
                        Spacer(modifier = Modifier.height(28.dp))
                        Text(
                            text = "BHARAT OS",
                            fontFamily = OutfitDisplay,
                            fontWeight = FontWeight.Bold,
                            fontSize = 34.sp,
                            letterSpacing = 5.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "VERSION 1.0 • DESKTOP ENVIRONMENT",
                            style = MaterialTheme.typography.labelMedium,
                            letterSpacing = 2.sp,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(modifier = Modifier.height(36.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .fillMaxWidth(0.75f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = BharatSaffron,
                            trackColor = Color(0x33FFFFFF)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        TextButton(
                            onClick = onEnterDesktop,
                            modifier = Modifier.testTag("skip_boot_button")
                        ) {
                            Text("Skip Intro", color = Color(0xFF94A3B8))
                        }
                    }
                }

                BootPhase.WELCOME -> {
                    WelcomeOverlay(
                        wheelRotation = if (animationsEnabled) wheelRotation else 0f,
                        onEnterDesktop = onEnterDesktop
                    )
                }

                BootPhase.DESKTOP -> Unit
            }
        }
    }
}

@Composable
private fun WelcomeOverlay(
    wheelRotation: Float,
    onEnterDesktop: () -> Unit
) {
    val now = remember { Date() }
    val timeStr = remember(now) { SimpleDateFormat("hh:mm a", Locale.getDefault()).format(now) }
    val dateStr = remember(now) { SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(now) }
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..11 -> "Suprabhat • Good Morning"
            in 12..16 -> "Namaste • Good Afternoon"
            in 17..21 -> "Subh Sandhya • Good Evening"
            else -> "Namaste • Night Workspace"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xCC0D1528)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0A1122))
                        .border(1.dp, Color(0x33FF9933), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    BharatLogo(
                        modifier = Modifier.size(62.dp),
                        wheelRotationDeg = wheelRotation,
                        glowAlpha = 0.6f
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = timeStr,
                    fontFamily = OutfitDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 38.sp,
                    color = Color.White
                )
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8)
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.titleLarge,
                    color = BharatSaffron,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Welcome to BHARAT OS 1.0 Desktop Environment",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x1A10B981))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = BharatEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Local Android Sandbox • 21 Built-in Desktop Apps",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFA7F3D0)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onEnterDesktop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("enter_desktop_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BharatSaffron,
                        contentColor = Color(0xFF0A0E1A)
                    )
                ) {
                    Text(
                        text = "Enter Desktop",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Enter Desktop"
                    )
                }
            }
        }
    }
}
