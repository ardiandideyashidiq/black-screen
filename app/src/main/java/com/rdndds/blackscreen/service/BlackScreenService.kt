package com.rdndds.blackscreen.service

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.rdndds.blackscreen.shizuku.ShizukuDisplayController
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.service.quicksettings.TileService
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.rdndds.blackscreen.MainActivity
import com.rdndds.blackscreen.R
import com.rdndds.blackscreen.data.BlackScreenPrefs
import com.rdndds.blackscreen.data.ClockStyle
import com.rdndds.blackscreen.data.LongPressAction
import com.rdndds.blackscreen.data.ScreenMode
import com.rdndds.blackscreen.data.UnlockMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class BlackScreenService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: BlackScreenPrefs

    private var floatingView: FrameLayout? = null
    private var floatingParams: WindowManager.LayoutParams? = null

    private var overlayView: FrameLayout? = null
    private var overlayParams: WindowManager.LayoutParams? = null

    private var isBlackScreenShown = false
    private var isHardwareOffActive = false
    private var sessionStartMs = 0L

    private val screenOnReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_ON && isHardwareOffActive) {
                hideBlackScreenOverlay()
            }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var clockRunnable: Runnable? = null
    private var burnInShiftRunnable: Runnable? = null
    private var hideUnlockHintRunnable: Runnable? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        prefs = BlackScreenPrefs.getInstance(this)
        ShizukuDisplayController.init(this)
        ensureNotificationChannel()
        registerReceiver(screenOnReceiver, IntentFilter(Intent.ACTION_SCREEN_ON))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        when (action) {
            ACTION_START -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopSelfSafely()
                    return START_NOT_STICKY
                }
                isServiceRunning = true
                prefs.setServiceEnabled(true)
                startForeground(NOTIFICATION_ID, buildNotification())
                showFloatingButton()
                requestTileRefresh()
            }

            ACTION_SHOW_BLACK_SCREEN -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopSelfSafely()
                    return START_NOT_STICKY
                }
                isServiceRunning = true
                prefs.setServiceEnabled(true)
                startForeground(NOTIFICATION_ID, buildNotification())
                showFloatingButton()
                showBlackScreenOverlay()
                requestTileRefresh()
            }

            ACTION_TOGGLE_BLACK_SCREEN -> {
                if (isBlackScreenShown) {
                    hideBlackScreenOverlay()
                } else {
                    showBlackScreenOverlay()
                }
                updateNotification()
            }

            ACTION_REFRESH_OVERLAY -> {
                if (prefs.settings.value.serviceEnabled) {
                    removeFloatingButton()
                    showFloatingButton()
                    if (isBlackScreenShown) {
                        hideBlackScreenOverlay(recordStats = false)
                        showBlackScreenOverlay()
                    }
                    updateNotification()
                }
            }

            ACTION_STOP -> {
                stopSelfSafely()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOnReceiver) }
        isServiceRunning = false
        hideBlackScreenOverlay(updateNotif = false)
        removeFloatingButton()
        prefs.setServiceEnabled(false)
        prefs.setBlackScreenActive(false)
        requestTileRefresh()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopSelfSafely() {
        isServiceRunning = false
        hideBlackScreenOverlay(updateNotif = false)
        removeFloatingButton()
        prefs.setServiceEnabled(false)
        prefs.setBlackScreenActive(false)
        requestTileRefresh()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showFloatingButton() {
        if (floatingView != null || !Settings.canDrawOverlays(this)) return

        val settings = prefs.settings.value
        val sizePx = dpToPx(settings.floatingButtonSize.dp)

        val container = FrameLayout(this).apply {
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E61C1B1F"))
                setStroke(dpToPx(2), Color.parseColor("#80D0BCFF"))
            }
            background = bg
            elevation = dpToPx(8).toFloat()
            alpha = 0.65f
        }

        val icon = ImageView(this).apply {
            setImageResource(R.drawable.ic_tile_black_screen)
            setColorFilter(Color.parseColor("#FFEADDFF"))
            val pad = (sizePx * 0.26f).roundToInt()
            setPadding(pad, pad, pad, pad)
        }
        container.addView(
            icon,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = settings.floatingButtonX
            y = settings.floatingButtonY
        }

        val touchSlop = dpToPx(8).toFloat()
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false

        val gestureDetector = GestureDetector(
            this,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapUp(e: MotionEvent): Boolean {
                    showBlackScreenOverlay()
                    return true
                }

                override fun onLongPress(e: MotionEvent) {
                    if (!isDragging) {
                        when (prefs.settings.value.longPressAction) {
                            LongPressAction.OPEN_APP -> {
                                val launchIntent = Intent(this@BlackScreenService, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                }
                                startActivity(launchIntent)
                            }
                            LongPressAction.STOP_SERVICE -> stopSelfSafely()
                            LongPressAction.NONE -> Unit
                        }
                    }
                }
            }
        )

        container.setOnTouchListener { view, event ->
            if (gestureDetector.onTouchEvent(event)) {
                return@setOnTouchListener true
            }
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    isDragging = false
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    view.animate().alpha(1f).scaleX(1.08f).scaleY(1.08f).setDuration(160).start()
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - initialTouchX
                    val dy = event.rawY - initialTouchY
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        isDragging = true
                    }
                    params.x = initialX + dx.roundToInt()
                    params.y = initialY + dy.roundToInt()
                    runCatching { windowManager.updateViewLayout(view, params) }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    view.animate().alpha(0.65f).scaleX(1f).scaleY(1f).setDuration(220).start()
                    if (prefs.settings.value.snapToEdge) {
                        snapFloatingButtonToEdge(view, params)
                    } else {
                        prefs.saveFloatingPosition(params.x, params.y)
                    }
                    true
                }

                else -> false
            }
        }

        runCatching {
            windowManager.addView(container, params)
            floatingView = container
            floatingParams = params
        }
    }

    private fun snapFloatingButtonToEdge(view: View, params: WindowManager.LayoutParams) {
        val metrics = resources.displayMetrics
        val screenW = metrics.widthPixels
        val screenH = metrics.heightPixels
        val viewW = if (view.width > 0) view.width else params.width
        val viewH = if (view.height > 0) view.height else params.height
        val margin = dpToPx(12)

        val startX = params.x
        val startY = params.y
        val targetX = if (startX + viewW / 2 < screenW / 2) margin else screenW - viewW - margin
        val targetY = startY.coerceIn(dpToPx(48), screenH - viewH - dpToPx(48))

        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 320L
            interpolator = OvershootInterpolator(0.85f)
            addUpdateListener { anim ->
                val frac = anim.animatedValue as Float
                params.x = (startX + (targetX - startX) * frac).roundToInt()
                params.y = (startY + (targetY - startY) * frac).roundToInt()
                runCatching { windowManager.updateViewLayout(view, params) }
            }
            start()
        }
        prefs.saveFloatingPosition(targetX, targetY)
    }

    private fun removeFloatingButton() {
        floatingView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        floatingView = null
        floatingParams = null
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showBlackScreenOverlay() {
        if (isBlackScreenShown || !Settings.canDrawOverlays(this)) return

        val settings = prefs.settings.value
        val bgColor = when (settings.screenMode) {
            ScreenMode.PURE_BLACK,
            ScreenMode.HARDWARE_OFF -> Color.BLACK
            ScreenMode.DIM_MODE -> Color.argb((settings.dimOpacity * 255).roundToInt(), 0, 0, 0)
        }

        val root = FrameLayout(this).apply {
            setBackgroundColor(bgColor)
            alpha = 0f
            keepScreenOn = true
        }

        val aodColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val isAnimatedClock = settings.clockStyle != ClockStyle.BOLD_STACK

        val clockText = TextView(this).apply {
            setTextColor(Color.parseColor("#F2FFFFFF"))
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 82f)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            letterSpacing = -0.04f
            fontFeatureSettings = "tnum"
            setLineSpacing(0f, 0.78f)
            visibility = if (settings.showClock && !isAnimatedClock) View.VISIBLE else View.GONE
        }

        val dateText = TextView(this).apply {
            setTextColor(Color.parseColor("#88FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            setPadding(0, dpToPx(8), 0, 0)
            visibility = if (settings.showDate) View.VISIBLE else View.GONE
        }

        val batteryText = TextView(this).apply {
            setTextColor(Color.parseColor("#99D0BCFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            setPadding(0, dpToPx(12), 0, 0)
            visibility = if (settings.showBattery) View.VISIBLE else View.GONE
        }

        val showAod = settings.aodEnabled && settings.screenMode != ScreenMode.HARDWARE_OFF
        if (showAod) {
            if (settings.showClock && isAnimatedClock) {
                aodColumn.addView(AnimatedOverlayClockView(this, settings.clockStyle))
            }
            aodColumn.addView(clockText)
            aodColumn.addView(dateText)
            aodColumn.addView(batteryText)

            root.addView(
                aodColumn,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            )
        }

        val unlockPill = TextView(this).apply {
            text = "Tap to Unlock"
            setTextColor(Color.parseColor("#FF1D1B20"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dpToPx(28), dpToPx(14), dpToPx(28), dpToPx(14))
            background = GradientDrawable().apply {
                cornerRadius = dpToPx(28).toFloat()
                setColor(Color.parseColor("#FFD0BCFF"))
            }
            alpha = 0f
            visibility = View.GONE
            setOnClickListener {
                hideBlackScreenOverlay()
            }
        }

        root.addView(
            unlockPill,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            ).apply {
                bottomMargin = dpToPx(72)
            }
        )

        val detector = GestureDetector(
            this,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                    if (prefs.settings.value.unlockMode == UnlockMode.TAP_TO_REVEAL) {
                        revealUnlockPill(unlockPill)
                    }
                    return true
                }

                override fun onDoubleTap(e: MotionEvent): Boolean {
                    if (prefs.settings.value.unlockMode == UnlockMode.DOUBLE_TAP) {
                        hideBlackScreenOverlay()
                    } else {
                        revealUnlockPill(unlockPill)
                    }
                    return true
                }
            }
        )

        root.setOnTouchListener { _, event ->
            detector.onTouchEvent(event)
            true
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            fitInsetsTypes = 0
            isFitInsetsIgnoringVisibility = true
        }

        root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                v.windowInsetsController?.apply {
                    hide(WindowInsets.Type.systemBars())
                    systemBarsBehavior =
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        })

        runCatching {
            windowManager.addView(root, params)
            overlayView = root
            overlayParams = params
            isBlackScreenShown = true
            sessionStartMs = System.currentTimeMillis()
            prefs.setBlackScreenActive(true)
            floatingView?.visibility = View.GONE

            root.animate().alpha(1f).setDuration(240L).start()
            if (settings.screenMode == ScreenMode.HARDWARE_OFF) {
                isHardwareOffActive = ShizukuDisplayController.setHardwareScreenOff(true)
            }
            if (showAod && !isHardwareOffActive) {
                startClockUpdates(clockText, dateText, batteryText)
                if (settings.burnInProtection) {
                    startBurnInShift(aodColumn)
                }
            }
            updateNotification()
        }
    }

    private fun revealUnlockPill(unlockPill: View) {
        hideUnlockHintRunnable?.let { mainHandler.removeCallbacks(it) }
        if (unlockPill.visibility != View.VISIBLE) {
            unlockPill.visibility = View.VISIBLE
            unlockPill.scaleX = 0.85f
            unlockPill.scaleY = 0.85f
            unlockPill.alpha = 0f
            unlockPill.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(220L)
                .setInterpolator(OvershootInterpolator(1.2f))
                .start()
        }
        val runnable = Runnable {
            unlockPill.animate()
                .alpha(0f)
                .setDuration(220L)
                .withEndAction { unlockPill.visibility = View.GONE }
                .start()
        }
        hideUnlockHintRunnable = runnable
        mainHandler.postDelayed(runnable, 3200L)
    }

    private fun startClockUpdates(clockText: TextView, dateText: TextView, batteryText: TextView) {
        clockRunnable?.let { mainHandler.removeCallbacks(it) }
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val hourFmt = SimpleDateFormat("HH", Locale.getDefault())
        val minFmt = SimpleDateFormat("mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

        val runnable = object : Runnable {
            override fun run() {
                val now = Date()
                val h = hourFmt.format(now)
                val m = minFmt.format(now)
                val full = "$h\n$m"
                val span = SpannableString(full)
                span.setSpan(
                    ForegroundColorSpan(Color.parseColor("#88FFFFFF")),
                    h.length + 1,
                    full.length,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
                clockText.text = span
                dateText.text = dateFmt.format(now)
                batteryText.text = "${readBatteryPercent()}% battery"
                mainHandler.postDelayed(this, 15_000L)
            }
        }
        clockRunnable = runnable
        runnable.run()
    }

    private fun startBurnInShift(aodView: View) {
        burnInShiftRunnable?.let { mainHandler.removeCallbacks(it) }
        val maxShiftX = dpToPx(32).toFloat()
        val maxShiftY = dpToPx(56).toFloat()
        val offsets = listOf(
            0f to 0f,
            maxShiftX to -maxShiftY * 0.6f,
            -maxShiftX * 0.7f to maxShiftY * 0.8f,
            maxShiftX * 0.5f to maxShiftY,
            -maxShiftX to -maxShiftY * 0.4f,
            0f to -maxShiftY,
            -maxShiftX * 0.5f to maxShiftY * 0.4f,
            maxShiftX * 0.8f to -maxShiftY * 0.2f,
        )
        var step = 0
        val runnable = object : Runnable {
            override fun run() {
                step = (step + 1) % offsets.size
                val (tx, ty) = offsets[step]
                aodView.animate()
                    .translationX(tx)
                    .translationY(ty)
                    .setDuration(800L)
                    .start()
                mainHandler.postDelayed(this, 60_000L)
            }
        }
        burnInShiftRunnable = runnable
        mainHandler.postDelayed(runnable, 60_000L)
    }

    private fun readBatteryPercent(): Int {
        val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt() else 100
    }

    private fun hideBlackScreenOverlay(
        recordStats: Boolean = true,
        updateNotif: Boolean = true,
    ) {
        clockRunnable?.let { mainHandler.removeCallbacks(it) }
        burnInShiftRunnable?.let { mainHandler.removeCallbacks(it) }
        hideUnlockHintRunnable?.let { mainHandler.removeCallbacks(it) }
        clockRunnable = null
        burnInShiftRunnable = null
        hideUnlockHintRunnable = null

        if (isBlackScreenShown && recordStats && sessionStartMs > 0L) {
            val elapsedMinutes = (System.currentTimeMillis() - sessionStartMs) / 60_000f
            val settings = prefs.settings.value
            val opacityFactor = if (settings.screenMode == ScreenMode.PURE_BLACK) 1f else settings.dimOpacity
            val savedMah = elapsedMinutes * settings.panelType.mahPerMin * opacityFactor
            if (elapsedMinutes > 0.01f) {
                prefs.addSavings(savedMah, elapsedMinutes)
            }
        }

        if (isHardwareOffActive) {
            ShizukuDisplayController.setHardwareScreenOff(false)
            isHardwareOffActive = false
        }

        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
        overlayParams = null
        isBlackScreenShown = false
        sessionStartMs = 0L
        prefs.setBlackScreenActive(false)
        floatingView?.visibility = View.VISIBLE
        if (updateNotif && isServiceRunning) {
            updateNotification()
        }
    }

    private fun ensureNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Black Screen Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps the Black Screen floating control active"
            setShowBadge(false)
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, BlackScreenService::class.java).setAction(ACTION_TOGGLE_BLACK_SCREEN),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, BlackScreenService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val savedMah = prefs.settings.value.totalSavedMah
        val contentText = if (savedMah >= 0.1f) {
            String.format(Locale.getDefault(), "Estimated %.1f mAh saved", savedMah)
        } else {
            "Tap the floating button to black out your screen"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_black_screen)
            .setContentTitle(if (isBlackScreenShown) "Black Screen Active" else "Black Screen Ready")
            .setContentText(contentText)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(
                0,
                if (isBlackScreenShown) "Unlock" else "Black Out",
                toggleIntent
            )
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun updateNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun requestTileRefresh() {
        runCatching {
            TileService.requestListeningState(
                this,
                ComponentName(this, BlackScreenTileService::class.java)
            )
        }
    }

    private fun dpToPx(dp: Int): Int =
        (dp * resources.displayMetrics.density).roundToInt()

    companion object {
        @Volatile
        var isServiceRunning: Boolean = false
            private set

        const val ACTION_START = "com.rdndds.blackscreen.ACTION_START"
        const val ACTION_STOP = "com.rdndds.blackscreen.ACTION_STOP"
        const val ACTION_SHOW_BLACK_SCREEN = "com.rdndds.blackscreen.ACTION_SHOW_BLACK_SCREEN"
        const val ACTION_TOGGLE_BLACK_SCREEN = "com.rdndds.blackscreen.ACTION_TOGGLE_BLACK_SCREEN"
        const val ACTION_REFRESH_OVERLAY = "com.rdndds.blackscreen.ACTION_REFRESH_OVERLAY"

        private const val CHANNEL_ID = "black_screen_channel"
        private const val NOTIFICATION_ID = 101

        fun start(context: Context) {
            val intent = Intent(context, BlackScreenService::class.java).setAction(ACTION_START)
            context.startForegroundService(intent)
        }

        fun showBlackScreenNow(context: Context) {
            val intent = Intent(context, BlackScreenService::class.java).setAction(ACTION_SHOW_BLACK_SCREEN)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, BlackScreenService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }

        fun refresh(context: Context) {
            val intent = Intent(context, BlackScreenService::class.java).setAction(ACTION_REFRESH_OVERLAY)
            context.startService(intent)
        }
    }
}
