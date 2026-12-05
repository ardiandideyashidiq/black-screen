package com.rdndds.blackscreen.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ScreenMode {
    PURE_BLACK,
    DIM_MODE,
    HARDWARE_OFF,
}

enum class ClockStyle(val label: String) {
    BOLD_STACK("Stacked"),
    LUNARIS_HYPER("Lunaris Hyper"),
    LUNARIS_ANALOG("Lunaris Analog"),
    SOLAR_ECLIPSE("Solar Eclipse"),
    COSMIC_ORRERY("Cosmic Orrery"),
    NEKO_WATCH("Neko Watch"),
    NEKO_RUN("Neko Run"),
}

enum class FloatingButtonSize(val dp: Int) {
    COMPACT(48),
    STANDARD(58),
    LARGE(68),
}

enum class LongPressAction {
    OPEN_APP,
    STOP_SERVICE,
    NONE,
}

enum class UnlockMode {
    TAP_TO_REVEAL,
    DOUBLE_TAP,
}

enum class PanelType(val mahPerMin: Float) {
    AMOLED(0.75f),
    LCD(0.15f),
}

@Immutable
data class BlackScreenSettings(
    val serviceEnabled: Boolean = false,
    val isBlackScreenActive: Boolean = false,
    val screenMode: ScreenMode = ScreenMode.PURE_BLACK,
    val dimOpacity: Float = 0.78f,
    val aodEnabled: Boolean = true,
    val showClock: Boolean = true,
    val clockStyle: ClockStyle = ClockStyle.BOLD_STACK,
    val showDate: Boolean = true,
    val showBattery: Boolean = true,
    val burnInProtection: Boolean = true,
    val snapToEdge: Boolean = true,
    val floatingButtonSize: FloatingButtonSize = FloatingButtonSize.STANDARD,
    val longPressAction: LongPressAction = LongPressAction.OPEN_APP,
    val unlockMode: UnlockMode = UnlockMode.TAP_TO_REVEAL,
    val panelType: PanelType = PanelType.AMOLED,
    val autoStartOnBoot: Boolean = false,
    val totalSavedMah: Float = 0f,
    val totalSavedMinutes: Float = 0f,
    val floatingButtonX: Int = 24,
    val floatingButtonY: Int = 360,
)

class BlackScreenPrefs private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<BlackScreenSettings> = _settings.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _settings.value = readSettings()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun readSettings(): BlackScreenSettings = BlackScreenSettings(
        serviceEnabled = prefs.getBoolean(KEY_SERVICE_ENABLED, false),
        isBlackScreenActive = prefs.getBoolean(KEY_BLACK_SCREEN_ACTIVE, false),
        screenMode = ScreenMode.entries.getOrElse(prefs.getInt(KEY_SCREEN_MODE, 0)) { ScreenMode.PURE_BLACK },
        dimOpacity = prefs.getFloat(KEY_DIM_OPACITY, 0.78f).coerceIn(0.35f, 0.95f),
        aodEnabled = prefs.getBoolean(KEY_AOD_ENABLED, true),
        showClock = prefs.getBoolean(KEY_SHOW_CLOCK, true),
        clockStyle = ClockStyle.entries.getOrElse(prefs.getInt(KEY_CLOCK_STYLE, 0)) { ClockStyle.BOLD_STACK },
        showDate = prefs.getBoolean(KEY_SHOW_DATE, true),
        showBattery = prefs.getBoolean(KEY_SHOW_BATTERY, true),
        burnInProtection = prefs.getBoolean(KEY_BURN_IN_PROTECTION, true),
        snapToEdge = prefs.getBoolean(KEY_SNAP_TO_EDGE, true),
        floatingButtonSize = FloatingButtonSize.entries.getOrElse(
            prefs.getInt(KEY_BUTTON_SIZE, FloatingButtonSize.STANDARD.ordinal)
        ) { FloatingButtonSize.STANDARD },
        longPressAction = LongPressAction.entries.getOrElse(
            prefs.getInt(KEY_LONG_PRESS_ACTION, LongPressAction.OPEN_APP.ordinal)
        ) { LongPressAction.OPEN_APP },
        unlockMode = UnlockMode.entries.getOrElse(
            prefs.getInt(KEY_UNLOCK_MODE, UnlockMode.TAP_TO_REVEAL.ordinal)
        ) { UnlockMode.TAP_TO_REVEAL },
        panelType = PanelType.entries.getOrElse(
            prefs.getInt(KEY_PANEL_TYPE, PanelType.AMOLED.ordinal)
        ) { PanelType.AMOLED },
        autoStartOnBoot = prefs.getBoolean(KEY_AUTO_START_BOOT, false),
        totalSavedMah = prefs.getFloat(KEY_TOTAL_SAVED_MAH, 0f),
        totalSavedMinutes = prefs.getFloat(KEY_TOTAL_SAVED_MINUTES, 0f),
        floatingButtonX = prefs.getInt(KEY_FLOATING_X, 24),
        floatingButtonY = prefs.getInt(KEY_FLOATING_Y, 360),
    )

    fun setServiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SERVICE_ENABLED, enabled).apply()
    }

    fun setBlackScreenActive(active: Boolean) {
        prefs.edit().putBoolean(KEY_BLACK_SCREEN_ACTIVE, active).apply()
    }

    fun setScreenMode(mode: ScreenMode) {
        prefs.edit().putInt(KEY_SCREEN_MODE, mode.ordinal).apply()
    }

    fun setDimOpacity(opacity: Float) {
        prefs.edit().putFloat(KEY_DIM_OPACITY, opacity.coerceIn(0.35f, 0.95f)).apply()
    }

    fun setAodEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AOD_ENABLED, enabled).apply()
    }

    fun setShowClock(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_CLOCK, show).apply()
    }

    fun setClockStyle(style: ClockStyle) {
        prefs.edit().putInt(KEY_CLOCK_STYLE, style.ordinal).apply()
    }

    fun setShowDate(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_DATE, show).apply()
    }

    fun setShowBattery(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_BATTERY, show).apply()
    }

    fun setBurnInProtection(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BURN_IN_PROTECTION, enabled).apply()
    }

    fun setSnapToEdge(snap: Boolean) {
        prefs.edit().putBoolean(KEY_SNAP_TO_EDGE, snap).apply()
    }

    fun setFloatingButtonSize(size: FloatingButtonSize) {
        prefs.edit().putInt(KEY_BUTTON_SIZE, size.ordinal).apply()
    }

    fun setLongPressAction(action: LongPressAction) {
        prefs.edit().putInt(KEY_LONG_PRESS_ACTION, action.ordinal).apply()
    }

    fun setUnlockMode(mode: UnlockMode) {
        prefs.edit().putInt(KEY_UNLOCK_MODE, mode.ordinal).apply()
    }

    fun setPanelType(panelType: PanelType) {
        prefs.edit().putInt(KEY_PANEL_TYPE, panelType.ordinal).apply()
    }

    fun setAutoStartOnBoot(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_START_BOOT, enabled).apply()
    }

    fun saveFloatingPosition(x: Int, y: Int) {
        prefs.edit()
            .putInt(KEY_FLOATING_X, x)
            .putInt(KEY_FLOATING_Y, y)
            .apply()
    }

    fun addSavings(mah: Float, minutes: Float) {
        val currentMah = prefs.getFloat(KEY_TOTAL_SAVED_MAH, 0f)
        val currentMinutes = prefs.getFloat(KEY_TOTAL_SAVED_MINUTES, 0f)
        prefs.edit()
            .putFloat(KEY_TOTAL_SAVED_MAH, currentMah + mah)
            .putFloat(KEY_TOTAL_SAVED_MINUTES, currentMinutes + minutes)
            .apply()
    }

    fun resetStats() {
        prefs.edit()
            .putFloat(KEY_TOTAL_SAVED_MAH, 0f)
            .putFloat(KEY_TOTAL_SAVED_MINUTES, 0f)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "black_screen_prefs"
        private const val KEY_SERVICE_ENABLED = "service_enabled"
        private const val KEY_BLACK_SCREEN_ACTIVE = "black_screen_active"
        private const val KEY_SCREEN_MODE = "screen_mode"
        private const val KEY_DIM_OPACITY = "dim_opacity"
        private const val KEY_AOD_ENABLED = "aod_enabled"
        private const val KEY_SHOW_CLOCK = "show_clock"
        private const val KEY_CLOCK_STYLE = "clock_style"
        private const val KEY_SHOW_DATE = "show_date"
        private const val KEY_SHOW_BATTERY = "show_battery"
        private const val KEY_BURN_IN_PROTECTION = "burn_in_protection"
        private const val KEY_SNAP_TO_EDGE = "snap_to_edge"
        private const val KEY_BUTTON_SIZE = "button_size"
        private const val KEY_LONG_PRESS_ACTION = "long_press_action"
        private const val KEY_UNLOCK_MODE = "unlock_mode"
        private const val KEY_PANEL_TYPE = "panel_type"
        private const val KEY_AUTO_START_BOOT = "auto_start_boot"
        private const val KEY_TOTAL_SAVED_MAH = "total_saved_mah"
        private const val KEY_TOTAL_SAVED_MINUTES = "total_saved_minutes"
        private const val KEY_FLOATING_X = "floating_x"
        private const val KEY_FLOATING_Y = "floating_y"

        @Volatile
        private var instance: BlackScreenPrefs? = null

        fun getInstance(context: Context): BlackScreenPrefs {
            return instance ?: synchronized(this) {
                instance ?: BlackScreenPrefs(context).also { instance = it }
            }
        }
    }
}
