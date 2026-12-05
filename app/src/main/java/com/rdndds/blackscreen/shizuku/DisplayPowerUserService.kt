package com.rdndds.blackscreen.shizuku

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.IBinder
import androidx.annotation.Keep
import kotlin.system.exitProcess

/**
 * Runs inside Shizuku's shell (UID 2000) / root process to toggle the physical display
 * power mode via SurfaceControl/DisplayControl, matching `scrcpy -S`.
 */
@Keep
class DisplayPowerUserService : IDisplayPowerService.Stub {

    @Keep
    constructor()

    @Keep
    constructor(@Suppress("UNUSED_PARAMETER") context: Context)

    override fun destroy() {
        exitProcess(0)
    }

    @SuppressLint("PrivateApi")
    override fun setDisplayOff(off: Boolean): Boolean {
        val powerMode = if (off) POWER_MODE_OFF else POWER_MODE_NORMAL
        return runCatching {
            val surfaceControl = Class.forName("android.view.SurfaceControl")
            val setPowerMode = surfaceControl.getMethod(
                "setDisplayPowerMode",
                IBinder::class.java,
                Int::class.javaPrimitiveType,
            )
            val token = resolvePhysicalDisplayToken(surfaceControl) ?: return false
            setPowerMode.invoke(null, token, powerMode)
            true
        }.getOrDefault(false)
    }

    @SuppressLint("PrivateApi")
    private fun resolvePhysicalDisplayToken(surfaceControl: Class<*>): IBinder? {
        // Android 14+ (API 34+): DisplayControl holds physical display IDs & tokens
        if (Build.VERSION.SDK_INT >= 34) {
            runCatching {
                val displayControl = Class.forName("com.android.server.display.DisplayControl")
                val ids = displayControl.getMethod("getPhysicalDisplayIds").invoke(null) as? LongArray
                if (ids != null && ids.isNotEmpty()) {
                    val getToken = displayControl.getMethod(
                        "getPhysicalDisplayToken",
                        Long::class.javaPrimitiveType,
                    )
                    return getToken.invoke(null, ids[0]) as? IBinder
                }
            }
        }

        // Android 10-13: SurfaceControl.getPhysicalDisplayIds / getInternalDisplayToken
        runCatching {
            val ids = surfaceControl.getMethod("getPhysicalDisplayIds").invoke(null) as? LongArray
            if (ids != null && ids.isNotEmpty()) {
                val getToken = surfaceControl.getMethod(
                    "getPhysicalDisplayToken",
                    Long::class.javaPrimitiveType,
                )
                return getToken.invoke(null, ids[0]) as? IBinder
            }
        }

        return runCatching {
            surfaceControl.getMethod("getInternalDisplayToken").invoke(null) as? IBinder
        }.getOrNull()
    }

    companion object {
        private const val POWER_MODE_OFF = 0
        private const val POWER_MODE_NORMAL = 2
    }
}
