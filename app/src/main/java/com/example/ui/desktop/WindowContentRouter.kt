package com.example.ui.desktop

import androidx.compose.runtime.Composable
import com.example.apps.developer.BharatTerminalApp
import com.example.apps.internet.BharatBrowserApp
import com.example.apps.media.DownloadManagerApp
import com.example.apps.media.ImageViewerApp
import com.example.apps.media.MediaPlayerApp
import com.example.apps.productivity.CalendarApp
import com.example.apps.productivity.NotesApp
import com.example.apps.productivity.PdfViewerApp
import com.example.apps.productivity.TextEditorApp
import com.example.apps.system.AppManagerApp
import com.example.apps.system.AppStoreApp
import com.example.apps.system.ExeCompatibilityApp
import com.example.apps.system.FileExplorerApp
import com.example.apps.system.SettingsApp
import com.example.apps.system.SystemMonitorApp
import com.example.apps.system.TaskInfoApp
import com.example.apps.utilities.CalculatorApp
import com.example.apps.utilities.ClockApp
import com.example.apps.utilities.StopwatchApp
import com.example.apps.utilities.TimerApp
import com.example.apps.utilities.WeatherApp
import com.example.core.model.BharatAppId
import com.example.core.model.DesktopWindow

@Composable
fun WindowContentRouter(
    window: DesktopWindow,
    osViewModel: OsViewModel
) {
    when (window.appId) {
        BharatAppId.BROWSER -> BharatBrowserApp(
            osViewModel = osViewModel,
            initialUrl = window.payload?.url,
            onToggleWindowFullscreen = { osViewModel.toggleFullscreenWindow(window.instanceId) }
        )
        BharatAppId.TERMINAL -> BharatTerminalApp(
            osViewModel = osViewModel,
            initialWorkingDir = window.payload?.filePath
        )
        BharatAppId.FILE_EXPLORER -> FileExplorerApp(osViewModel = osViewModel)
        BharatAppId.TEXT_EDITOR -> TextEditorApp(osViewModel = osViewModel, payload = window.payload)
        BharatAppId.NOTES -> NotesApp(osViewModel = osViewModel)
        BharatAppId.CALCULATOR -> CalculatorApp()
        BharatAppId.CALENDAR -> CalendarApp(osViewModel = osViewModel)
        BharatAppId.CLOCK -> ClockApp(osViewModel = osViewModel)
        BharatAppId.STOPWATCH -> StopwatchApp()
        BharatAppId.TIMER -> TimerApp(osViewModel = osViewModel)
        BharatAppId.IMAGE_VIEWER -> ImageViewerApp(osViewModel = osViewModel, payload = window.payload)
        BharatAppId.MEDIA_PLAYER -> MediaPlayerApp(osViewModel = osViewModel, payload = window.payload)
        BharatAppId.DOWNLOAD_MANAGER -> DownloadManagerApp(osViewModel = osViewModel)
        BharatAppId.SETTINGS -> SettingsApp(osViewModel = osViewModel)
        BharatAppId.SYSTEM_MONITOR -> SystemMonitorApp(osViewModel = osViewModel)
        BharatAppId.TASK_INFO -> TaskInfoApp(osViewModel = osViewModel)
        BharatAppId.APP_MANAGER -> AppManagerApp(osViewModel = osViewModel)
        BharatAppId.PDF_VIEWER -> PdfViewerApp(osViewModel = osViewModel, payload = window.payload)
        BharatAppId.WEATHER -> WeatherApp(osViewModel = osViewModel)
        BharatAppId.APP_STORE -> AppStoreApp(osViewModel = osViewModel)
        BharatAppId.EXE_COMPATIBILITY -> ExeCompatibilityApp(osViewModel = osViewModel, payload = window.payload)
    }
}
