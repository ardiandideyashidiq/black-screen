package com.rdndds.blackscreen.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuProvider
import rikka.sui.Sui

enum class ShizukuStatus {
    NOT_RUNNING,
    PERMISSION_REQUIRED,
    READY,
}

object ShizukuDisplayController {

    private const val REQUEST_CODE = 4201
    private const val ACTION_REQUEST_BINDER = "rikka.shizuku.intent.action.REQUEST_BINDER"

    private val _status = MutableStateFlow(ShizukuStatus.NOT_RUNNING)
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    @Volatile
    private var remoteService: IDisplayPowerService? = null

    @Volatile
    private var isInitialized = false

    private var appContext: Context? = null
    private var userServiceArgs: Shizuku.UserServiceArgs? = null

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        remoteService = null
        _status.value = ShizukuStatus.NOT_RUNNING
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_CODE) {
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    refreshStatus()
                    bindUserServiceIfReady()
                } else {
                    _status.value = ShizukuStatus.PERMISSION_REQUIRED
                }
            }
        }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service != null && service.pingBinder()) {
                remoteService = IDisplayPowerService.Stub.asInterface(service)
                _status.value = ShizukuStatus.READY
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            remoteService = null
        }
    }

    fun init(context: Context) {
        val app = context.applicationContext
        appContext = app

        if (userServiceArgs == null) {
            userServiceArgs = Shizuku.UserServiceArgs(
                ComponentName(app.packageName, DisplayPowerUserService::class.java.name)
            )
                .daemon(false)
                .processNameSuffix("display_power")
                .debuggable(false)
                .version(1)
        }
        if (!isInitialized) {
            isInitialized = true
            // Morphe-style explicit binder bootstrap for Sui, Shizuku, Shizuku+, and stealth builds
            val isSui = runCatching { Sui.init(app.packageName) }.getOrDefault(false)
            if (!isSui) {
                runCatching { ShizukuProvider.requestBinderForNonProviderProcess(app) }
            }
            runCatching {
                Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
                Shizuku.addBinderDeadListener(binderDeadListener)
                Shizuku.addRequestPermissionResultListener(permissionResultListener)
            }
        }
        refreshStatus()
    }

    fun refreshStatus() {
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!alive) {
            appContext?.let { app ->
                val isSui = runCatching { Sui.isSui() }.getOrDefault(false)
                if (!isSui) {
                    runCatching { ShizukuProvider.requestBinderForNonProviderProcess(app) }
                }
            }
            remoteService = null
            _status.value = ShizukuStatus.NOT_RUNNING
            return
        }
        val granted = runCatching {
            !Shizuku.isPreV11() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        if (granted) {
            _status.value = ShizukuStatus.READY
            bindUserServiceIfReady()
        } else {
            _status.value = ShizukuStatus.PERMISSION_REQUIRED
        }
    }

    fun requestPermission(context: Context) {
        runCatching {
            if (!Shizuku.pingBinder() || Shizuku.isPreV11()) {
                launchShizukuManager(context)
                return
            }
            if (Shizuku.shouldShowRequestPermissionRationale()) {
                // User chose "Deny and don't ask again" — open Shizuku manager directly
                launchShizukuManager(context)
            } else {
                Shizuku.requestPermission(REQUEST_CODE)
            }
        }
    }

    /**
     * Discovers and launches stock Shizuku, Shizuku+, or stealth-renamed Shizuku managers
     * without hardcoding package names (Morphe pattern).
     */
    @Suppress("DEPRECATION")
    fun launchShizukuManager(context: Context): Boolean {
        val pm = context.packageManager
        val fromReceivers = runCatching {
            pm.queryBroadcastReceivers(Intent(ACTION_REQUEST_BINDER), 0)
                .map { it.activityInfo.packageName }
        }.getOrDefault(emptyList())
        val fromPermission = runCatching {
            pm.getPermissionInfo(ShizukuProvider.PERMISSION, 0).packageName
        }.getOrNull()

        val candidates = (fromReceivers + listOfNotNull(fromPermission)).distinct()
        val intent = candidates
            .firstNotNullOfOrNull { pm.getLaunchIntentForPackage(it) }
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }

    fun bindUserServiceIfReady() {
        if (remoteService != null) return
        val args = userServiceArgs ?: return
        runCatching {
            if (Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            ) {
                Shizuku.bindUserService(args, serviceConnection)
            }
        }
    }

    fun setHardwareScreenOff(off: Boolean): Boolean {
        val service = remoteService ?: run {
            bindUserServiceIfReady()
            return false
        }
        return runCatching { service.setDisplayOff(off) }.getOrDefault(false)
    }
}
