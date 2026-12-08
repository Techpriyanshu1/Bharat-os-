package com.example.ui.desktop

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.core.model.WallpaperPreset
import com.example.ui.theme.BharatEmerald
import com.example.ui.theme.BharatSaffron

@Composable
fun DesktopWallpaper(
    preset: WallpaperPreset,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    when (preset) {
        WallpaperPreset.MIDNIGHT_SILK -> {
            Image(
                painter = painterResource(id = R.drawable.img_wallpaper_midnight_1796728455426),
                contentDescription = "Chakra Midnight wallpaper",
                contentScale = ContentScale.Crop,
                modifier = modifier.fillMaxSize()
            )
        }
        WallpaperPreset.HIMALAYAN_DAWN -> {
            Image(
                painter = painterResource(id = R.drawable.img_wallpaper_dawn_1796728453517),
                contentDescription = "Himalayan Dawn wallpaper",
                contentScale = ContentScale.Crop,
                modifier = modifier.fillMaxSize()
            )
        }
        WallpaperPreset.JAIPUR_TERRACOTTA -> {
            Image(
                painter = painterResource(id = R.drawable.img_wallpaper_terracotta_1796728454135),
                contentDescription = "Jaipur Terracotta wallpaper",
                contentScale = ContentScale.Crop,
                modifier = modifier.fillMaxSize()
            )
        }
        WallpaperPreset.TRICOLOUR_AURORA, WallpaperPreset.KERALA_LAGOON -> {
            LiveProceduralWallpaper(
                preset = preset,
                animationsEnabled = animationsEnabled,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun LiveProceduralWallpaper(
    preset: WallpaperPreset,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live_wallpaper")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wallpaper_phase"
    )
    val t = if (animationsEnabled) phase else 0.4f

    val baseColors = if (preset == WallpaperPreset.TRICOLOUR_AURORA) {
        listOf(Color(0xFF040814), Color(0xFF0B1633), Color(0xFF071121))
    } else {
        listOf(Color(0xFF02161E), Color(0xFF062C30), Color(0xFF041C24))
    }

    Box(modifier = modifier.fillMaxSize().background(Brush.verticalGradient(baseColors))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (preset == WallpaperPreset.TRICOLOUR_AURORA) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(BharatSaffron.copy(alpha = 0.32f), Color.Transparent),
                        center = Offset(w * (0.25f + 0.15f * t), h * 0.28f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * (0.25f + 0.15f * t), h * 0.28f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF3B82F6).copy(alpha = 0.26f), Color.Transparent),
                        center = Offset(w * 0.52f, h * (0.48f + 0.08f * t)),
                        radius = w * 0.48f
                    ),
                    radius = w * 0.48f,
                    center = Offset(w * 0.52f, h * (0.48f + 0.08f * t))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(BharatEmerald.copy(alpha = 0.30f), Color.Transparent),
                        center = Offset(w * (0.78f - 0.14f * t), h * 0.72f),
                        radius = w * 0.52f
                    ),
                    radius = w * 0.52f,
                    center = Offset(w * (0.78f - 0.14f * t), h * 0.72f)
                )
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF14B8A6).copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(w * (0.22f + 0.2f * t), h * 0.35f),
                        radius = w * 0.6f
                    ),
                    radius = w * 0.6f,
                    center = Offset(w * (0.22f + 0.2f * t), h * 0.35f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF38BDF8).copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(w * (0.75f - 0.18f * t), h * 0.68f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * (0.75f - 0.18f * t), h * 0.68f)
                )
            }
        }
    }
}
