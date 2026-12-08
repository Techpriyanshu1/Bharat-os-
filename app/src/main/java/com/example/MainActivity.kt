package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.boot.BootExperience
import com.example.ui.boot.BootPhase
import com.example.ui.desktop.DesktopShell
import com.example.ui.desktop.OsViewModel
import com.example.ui.theme.BharatOsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val osViewModel: OsViewModel = viewModel()
            val settings by osViewModel.settings.collectAsStateWithLifecycle()
            val uiState by osViewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(settings.landscapeDesktopMode) {
                requestedOrientation = if (settings.landscapeDesktopMode) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }

            LaunchedEffect(settings.immersiveFullscreen) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (settings.immersiveFullscreen) {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            BharatOsTheme(
                settings = settings,
                batteryLevelPercent = uiState.battery.levelPercent,
                isCharging = uiState.battery.isCharging
            ) {
                AnimatedContent(
                    targetState = uiState.bootPhase == BootPhase.DESKTOP,
                    transitionSpec = {
                        fadeIn(tween(if (settings.animationsEnabled) 450 else 0)) togetherWith
                            fadeOut(tween(if (settings.animationsEnabled) 320 else 0))
                    },
                    label = "os_root_transition"
                ) { isDesktop ->
                    if (isDesktop) {
                        DesktopShell(osViewModel = osViewModel)
                    } else {
                        BootExperience(
                            phase = uiState.bootPhase,
                            animationsEnabled = settings.animationsEnabled,
                            autoEnterDesktop = settings.autoEnterDesktopAfterBoot,
                            onBootComplete = { osViewModel.onBootComplete() },
                            onEnterDesktop = { osViewModel.enterDesktop() }
                        )
                    }
                }
            }
        }
    }
}
