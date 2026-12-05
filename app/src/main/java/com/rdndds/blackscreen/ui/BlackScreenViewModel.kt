package com.rdndds.blackscreen.ui

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rdndds.blackscreen.data.BlackScreenPrefs
import com.rdndds.blackscreen.data.BlackScreenSettings
import com.rdndds.blackscreen.data.ClockStyle
import com.rdndds.blackscreen.data.FloatingButtonSize
import com.rdndds.blackscreen.data.LongPressAction
import com.rdndds.blackscreen.data.PanelType
import com.rdndds.blackscreen.data.ScreenMode
import com.rdndds.blackscreen.data.UnlockMode
import com.rdndds.blackscreen.service.BlackScreenService
import com.rdndds.blackscreen.shizuku.ShizukuDisplayController
import com.rdndds.blackscreen.shizuku.ShizukuStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class BlackScreenUiState(
    val settings: BlackScreenSettings = BlackScreenSettings(),
    val hasOverlayPermission: Boolean = false,
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_RUNNING,
)

class BlackScreenViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = BlackScreenPrefs.getInstance(application)
    private val overlayPermission = MutableStateFlow(Settings.canDrawOverlays(application))

    val uiState: StateFlow<BlackScreenUiState> = combine(
        prefs.settings,
        overlayPermission,
        ShizukuDisplayController.status,
    ) { settings, hasPermission, shizuku ->
        BlackScreenUiState(
            settings = settings,
            hasOverlayPermission = hasPermission,
            shizukuStatus = shizuku,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BlackScreenUiState(
            settings = prefs.settings.value,
            hasOverlayPermission = overlayPermission.value,
            shizukuStatus = ShizukuDisplayController.status.value,
        ),
    )

    init {
        prefs.setServiceEnabled(BlackScreenService.isServiceRunning)
        ShizukuDisplayController.init(application)
    }

    fun refreshPermissions() {
        overlayPermission.value = Settings.canDrawOverlays(getApplication())
        prefs.setServiceEnabled(BlackScreenService.isServiceRunning)
        ShizukuDisplayController.refreshStatus()
    }

    fun requestShizukuPermission() {
        ShizukuDisplayController.requestPermission(getApplication())
    }

    fun openShizukuManager() {
        ShizukuDisplayController.launchShizukuManager(getApplication())
    }

    fun toggleService() {
        val ctx = getApplication<Application>()
        if (!Settings.canDrawOverlays(ctx)) {
            overlayPermission.value = false
            return
        }
        if (prefs.settings.value.serviceEnabled) {
            BlackScreenService.stop(ctx)
        } else {
            BlackScreenService.start(ctx)
        }
    }

    fun activateBlackScreenNow() {
        val ctx = getApplication<Application>()
        if (!Settings.canDrawOverlays(ctx)) {
            overlayPermission.value = false
            return
        }
        BlackScreenService.showBlackScreenNow(ctx)
    }

    fun setScreenMode(mode: ScreenMode) {
        prefs.setScreenMode(mode)
        refreshOverlayIfRunning()
    }

    fun setDimOpacity(opacity: Float) {
        prefs.setDimOpacity(opacity)
        refreshOverlayIfRunning()
    }

    fun setAodEnabled(enabled: Boolean) {
        prefs.setAodEnabled(enabled)
        refreshOverlayIfRunning()
    }

    fun setShowClock(show: Boolean) {
        prefs.setShowClock(show)
        refreshOverlayIfRunning()
    }

    fun setClockStyle(style: ClockStyle) {
        prefs.setClockStyle(style)
        refreshOverlayIfRunning()
    }

    fun setShowDate(show: Boolean) {
        prefs.setShowDate(show)
        refreshOverlayIfRunning()
    }

    fun setShowBattery(show: Boolean) {
        prefs.setShowBattery(show)
        refreshOverlayIfRunning()
    }

    fun setBurnInProtection(enabled: Boolean) {
        prefs.setBurnInProtection(enabled)
        refreshOverlayIfRunning()
    }

    fun setSnapToEdge(snap: Boolean) {
        prefs.setSnapToEdge(snap)
    }

    fun setFloatingButtonSize(size: FloatingButtonSize) {
        prefs.setFloatingButtonSize(size)
        refreshOverlayIfRunning()
    }

    fun setLongPressAction(action: LongPressAction) {
        prefs.setLongPressAction(action)
    }

    fun setUnlockMode(mode: UnlockMode) {
        prefs.setUnlockMode(mode)
    }

    fun setPanelType(panelType: PanelType) {
        prefs.setPanelType(panelType)
    }

    fun setAutoStartOnBoot(enabled: Boolean) {
        prefs.setAutoStartOnBoot(enabled)
    }

    fun resetStats() {
        prefs.resetStats()
    }

    private fun refreshOverlayIfRunning() {
        if (prefs.settings.value.serviceEnabled) {
            BlackScreenService.refresh(getApplication())
        }
    }
}
