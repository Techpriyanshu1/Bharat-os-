package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.apps.system.ExternalCompatibilityRuntimeProbe
import com.example.core.model.BharatAppId
import com.example.core.model.WindowSnapMode
import com.example.ui.boot.BootPhase
import com.example.ui.desktop.OsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name and all 21 built-in apps are registered`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("BHARAT OS", context.getString(R.string.app_name))
        assertEquals(21, BharatAppId.entries.size)
    }

    @Test
    fun `window manager opens focuses snaps minimizes and closes windows`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = OsViewModel(app)

        assertEquals(BootPhase.BOOTING, vm.uiState.value.bootPhase)
        vm.onBootComplete()
        assertEquals(BootPhase.WELCOME, vm.uiState.value.bootPhase)
        vm.enterDesktop()
        assertEquals(BootPhase.DESKTOP, vm.uiState.value.bootPhase)

        vm.openApp(BharatAppId.TERMINAL)
        vm.openApp(BharatAppId.CALCULATOR)
        val windows = vm.uiState.value.windows
        assertEquals(2, windows.size)

        val termWin = windows.first { it.appId == BharatAppId.TERMINAL }
        val calcWin = windows.first { it.appId == BharatAppId.CALCULATOR }
        assertEquals(calcWin.instanceId, vm.uiState.value.focusedWindowId)

        vm.focusWindow(termWin.instanceId)
        assertEquals(termWin.instanceId, vm.uiState.value.focusedWindowId)

        vm.snapWindow(termWin.instanceId, WindowSnapMode.LEFT_HALF)
        assertEquals(
            WindowSnapMode.LEFT_HALF,
            vm.uiState.value.windows.first { it.instanceId == termWin.instanceId }.snapMode
        )

        vm.minimizeWindow(termWin.instanceId)
        assertTrue(vm.uiState.value.windows.first { it.instanceId == termWin.instanceId }.isMinimized)
        assertEquals(calcWin.instanceId, vm.uiState.value.focusedWindowId)

        vm.closeWindow(calcWin.instanceId)
        assertEquals(1, vm.uiState.value.windows.size)
    }

    @Test
    fun `exe compatibility runtime probe accurately reports absent wine or box64`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val probe = ExternalCompatibilityRuntimeProbe(context)
        val status = probe.probeAvailability()
        assertFalse(status.isAvailable)
        assertNotNull(status.details)
    }
}
