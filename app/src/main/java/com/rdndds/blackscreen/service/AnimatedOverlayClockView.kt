package com.rdndds.blackscreen.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.view.View
import android.view.animation.LinearInterpolator
import com.rdndds.blackscreen.data.ClockStyle
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Flagship OLED animated AOD clock view (6 curated animated styles).
 * Shared 1:1 between the Compose preview and the WindowManager overlay.
 */
class AnimatedOverlayClockView(
    context: Context,
    private val style: ClockStyle,
) : View(context) {

    private val density = resources.displayMetrics.density
    private val calendar = Calendar.getInstance()
    private val shaderMatrix = Matrix()
    private val saturnOval = RectF()
    private val catPath = Path()
    private val tailPath = Path()

    private var hyperGradient: LinearGradient? = null
    private var eclipseSweep: SweepGradient? = null
    private var eclipseGlow: RadialGradient? = null
    private var orreryScrim: RadialGradient? = null

    private val starCoords = floatArrayOf(
        0.10f, 0.14f, 0.88f, 0.12f, 0.20f, 0.84f, 0.88f, 0.80f,
        0.07f, 0.50f, 0.93f, 0.46f, 0.34f, 0.09f, 0.72f, 0.90f,
        0.18f, 0.30f, 0.82f, 0.28f, 0.26f, 0.72f, 0.76f, 0.68f,
    )

    private var phase = 0.15f
    private var isAnimating = true
    private var animator: ValueAnimator? = null

    private val primaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        fontFeatureSettings = "tnum"
    }

    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFD0BCFF")
        textAlign = Paint.Align.CENTER
        fontFeatureSettings = "tnum"
    }

    private val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        this.style = Paint.Style.STROKE
    }

    fun setAnimating(enabled: Boolean) {
        if (isAnimating == enabled) return
        isAnimating = enabled
        if (enabled) {
            if (isAttachedToWindow) startAnimator()
        } else {
            animator?.cancel()
            animator = null
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = (280 * density).toInt()
        val h = when (style) {
            ClockStyle.LUNARIS_HYPER -> (190 * density).toInt()
            else -> (220 * density).toInt()
        }
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        val cx = w / 2f
        val cy = h / 2f
        val radius = min(cx, cy) - 16f * density

        // OLED-friendly ~78% luminance aurora gradient for Lunaris Hyper
        hyperGradient = LinearGradient(
            0f,
            0f,
            w.toFloat(),
            h.toFloat(),
            intArrayOf(
                Color.parseColor("#CCBFA8FF"),
                Color.parseColor("#CCDF9EB0"),
                Color.parseColor("#CCD6CCFF"),
                Color.parseColor("#CCBFA8FF"),
            ),
            null,
            Shader.TileMode.MIRROR,
        )

        eclipseSweep = SweepGradient(
            cx,
            cy,
            intArrayOf(
                Color.parseColor("#FFFFE599"),
                Color.parseColor("#FFFFB347"),
                Color.parseColor("#BB7C3AED"),
                Color.parseColor("#337C3AED"),
                Color.parseColor("#FFFFE599"),
            ),
            null,
        )

        eclipseGlow = RadialGradient(
            cx,
            cy,
            radius * 1.1f,
            intArrayOf(
                Color.parseColor("#66FFB347"),
                Color.parseColor("#2A7C3AED"),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0.55f, 0.78f, 1.0f),
            Shader.TileMode.CLAMP,
        )

        orreryScrim = RadialGradient(
            cx,
            cy,
            66f * density,
            intArrayOf(
                Color.parseColor("#E6000000"),
                Color.parseColor("#99000000"),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0.45f, 0.78f, 1.0f),
            Shader.TileMode.CLAMP,
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (isAnimating) startAnimator()
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    private fun startAnimator() {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = when (style) {
                ClockStyle.LUNARIS_ANALOG -> 60_000L
                ClockStyle.SOLAR_ECLIPSE -> 24_000L
                ClockStyle.COSMIC_ORRERY -> 16_000L
                ClockStyle.LUNARIS_HYPER -> 10_000L
                ClockStyle.NEKO_RUN -> 5_500L
                ClockStyle.NEKO_WATCH -> 5_000L
                ClockStyle.BOLD_STACK -> 4_000L
            }
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        calendar.timeInMillis = System.currentTimeMillis()
        when (style) {
            ClockStyle.LUNARIS_HYPER -> drawLunarisHyper(canvas)
            ClockStyle.LUNARIS_ANALOG -> drawLunarisAnalog(canvas)
            ClockStyle.SOLAR_ECLIPSE -> drawSolarEclipse(canvas)
            ClockStyle.COSMIC_ORRERY -> drawCosmicOrrery(canvas)
            ClockStyle.NEKO_WATCH -> drawNekoWatch(canvas)
            ClockStyle.NEKO_RUN -> drawNekoRun(canvas)
            ClockStyle.BOLD_STACK -> Unit
        }
    }

    private fun Paint.centeredBaseline(cy: Float): Float = cy - (ascent() + descent()) / 2f

    private fun drawStarfield(canvas: Canvas) {
        for (i in starCoords.indices step 2) {
            val sx = starCoords[i] * width
            val sy = starCoords[i + 1] * height
            val twinkle = 0.25f + 0.75f * (0.5f + 0.5f * sin((phase * 2.0 * PI) + i * 1.3)).toFloat()
            accentPaint.color = Color.argb((twinkle * 200).toInt(), 230, 238, 255)
            canvas.drawCircle(sx, sy, (1.1f + (i % 3) * 0.45f) * density, accentPaint)
        }
    }

    // 1. LUNARIS HYPER: Slow sinusoidal aurora gradient + kinetic slant on minutes + exact FontMetrics
    private fun drawLunarisHyper(canvas: Canvas) {
        val hStr = String.format("%02d", calendar.get(Calendar.HOUR_OF_DAY))
        val mStr = String.format("%02d", calendar.get(Calendar.MINUTE))

        val cx = width / 2f
        val cy = height / 2f
        val diagX = 22f * density
        val diagY = 34f * density

        val gradient = hyperGradient
        if (gradient != null) {
            val smoothShift = sin(phase * 2.0 * PI).toFloat() * width * 0.85f
            shaderMatrix.setTranslate(smoothShift, 0f)
            gradient.setLocalMatrix(shaderMatrix)
            primaryPaint.shader = gradient
        }

        primaryPaint.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        primaryPaint.letterSpacing = -0.05f

        // Hours: bold, upright
        primaryPaint.textSize = 78f * density
        primaryPaint.textSkewX = 0f
        canvas.drawText(hStr, cx - diagX, primaryPaint.centeredBaseline(cy - diagY), primaryPaint)

        // Minutes: slightly smaller with kinetic slant
        primaryPaint.textSize = 72f * density
        primaryPaint.textSkewX = -0.09f
        canvas.drawText(mStr, cx + diagX, primaryPaint.centeredBaseline(cy + diagY), primaryPaint)

        primaryPaint.textSkewX = 0f
        primaryPaint.letterSpacing = 0f
        primaryPaint.shader = null
    }

    // 2. LUNARIS ANALOG: Nothing/Braun capsule quarter ticks, counterweight second hand, hollow hub
    private fun drawLunarisAnalog(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val radius = min(cx, cy) - 14f * density

        for (i in 0 until 12) {
            val angle = (i * 30.0 - 90.0) * PI / 180.0
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            if (i % 3 == 0) {
                handPaint.color = Color.parseColor("#EEFFFFFF")
                handPaint.strokeWidth = 2.6f * density
                val inner = radius - 8f * density
                canvas.drawLine(
                    cx + inner * cosA,
                    cy + inner * sinA,
                    cx + radius * cosA,
                    cy + radius * sinA,
                    handPaint,
                )
            } else {
                primaryPaint.color = Color.parseColor("#55FFFFFF")
                canvas.drawCircle(
                    cx + (radius - 2f * density) * cosA,
                    cy + (radius - 2f * density) * sinA,
                    1.6f * density,
                    primaryPaint,
                )
            }
        }

        val hours = calendar.get(Calendar.HOUR)
        val minutes = calendar.get(Calendar.MINUTE)
        val seconds = calendar.get(Calendar.SECOND) + calendar.get(Calendar.MILLISECOND) / 1000f

        val hourAngle = ((hours + minutes / 60f) * 30f - 90f) * PI / 180.0
        val minAngle = ((minutes + seconds / 60f) * 6f - 90f) * PI / 180.0
        val secAngle = (seconds * 6f - 90f) * PI / 180.0

        // Hour hand
        handPaint.color = Color.WHITE
        handPaint.strokeWidth = 5.5f * density
        canvas.drawLine(
            cx,
            cy,
            cx + (radius * 0.48f * cos(hourAngle)).toFloat(),
            cy + (radius * 0.48f * sin(hourAngle)).toFloat(),
            handPaint,
        )

        // Minute hand
        handPaint.color = Color.parseColor("#CCFFFFFF")
        handPaint.strokeWidth = 3.2f * density
        canvas.drawLine(
            cx,
            cy,
            cx + (radius * 0.74f * cos(minAngle)).toFloat(),
            cy + (radius * 0.74f * sin(minAngle)).toFloat(),
            handPaint,
        )

        // Second hand with 18% counterweight tail
        val sCos = cos(secAngle).toFloat()
        val sSin = sin(secAngle).toFloat()
        handPaint.color = Color.parseColor("#FFEFB8C8")
        handPaint.strokeWidth = 1.8f * density
        canvas.drawLine(
            cx - radius * 0.18f * sCos,
            cy - radius * 0.18f * sSin,
            cx + radius * 0.84f * sCos,
            cy + radius * 0.84f * sSin,
            handPaint,
        )

        // Hollow mechanical center hub
        accentPaint.color = Color.parseColor("#FFEFB8C8")
        canvas.drawCircle(cx, cy, 4.8f * density, accentPaint)
        primaryPaint.color = Color.BLACK
        canvas.drawCircle(cx, cy, 2.0f * density, primaryPaint)
    }

    // 3. SOLAR ECLIPSE: Off-center umbra moon, 4-point star diamond flare, symmetric FontMetrics serif
    private fun drawSolarEclipse(canvas: Canvas) {
        drawStarfield(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val moonR = min(cx, cy) * 0.56f

        val glow = eclipseGlow
        if (glow != null) {
            accentPaint.shader = glow
            canvas.drawCircle(cx, cy, moonR * 1.55f, accentPaint)
            accentPaint.shader = null
        }

        val flareAngleDeg = phase * 360f - 45f
        val flareRad = flareAngleDeg * PI / 180.0
        val sweep = eclipseSweep
        if (sweep != null) {
            shaderMatrix.setRotate(flareAngleDeg, cx, cy)
            sweep.setLocalMatrix(shaderMatrix)
            handPaint.shader = sweep
            handPaint.strokeWidth = 6f * density
            canvas.drawCircle(cx, cy, moonR + 2.5f * density, handPaint)
            handPaint.shader = null
        }

        // Slightly off-center eclipsing moon away from flare -> thicker corona at flare side
        val offX = -cos(flareRad).toFloat() * 1.8f * density
        val offY = -sin(flareRad).toFloat() * 1.8f * density
        primaryPaint.color = Color.BLACK
        canvas.drawCircle(cx + offX, cy + offY, moonR, primaryPaint)

        // 4-point star Diamond-Ring flare
        val fx = cx + ((moonR + 2.5f * density) * cos(flareRad)).toFloat()
        val fy = cy + ((moonR + 2.5f * density) * sin(flareRad)).toFloat()
        accentPaint.color = Color.parseColor("#55FFE599")
        canvas.drawCircle(fx, fy, 10f * density, accentPaint)
        accentPaint.color = Color.WHITE
        canvas.drawOval(fx - 13f * density, fy - 1.5f * density, fx + 13f * density, fy + 1.5f * density, accentPaint)
        canvas.drawOval(fx - 1.5f * density, fy - 13f * density, fx + 1.5f * density, fy + 13f * density, accentPaint)

        // Symmetric luxury serif stacked time
        val hStr = String.format("%02d", calendar.get(Calendar.HOUR_OF_DAY))
        val mStr = String.format("%02d", calendar.get(Calendar.MINUTE))
        primaryPaint.typeface = Typeface.SERIF
        primaryPaint.letterSpacing = 0.14f
        primaryPaint.textSize = 28f * density
        val gap = 16f * density

        primaryPaint.color = Color.parseColor("#FFFFE599")
        canvas.drawText(hStr, cx, primaryPaint.centeredBaseline(cy - gap), primaryPaint)

        handPaint.color = Color.parseColor("#66FFE599")
        handPaint.strokeWidth = 1.2f * density
        canvas.drawLine(cx - 18f * density, cy, cx + 18f * density, cy, handPaint)

        primaryPaint.color = Color.parseColor("#FFFDF4E7")
        canvas.drawText(mStr, cx, primaryPaint.centeredBaseline(cy + gap), primaryPaint)
        primaryPaint.letterSpacing = 0f
    }

    // 4. COSMIC ORRERY: Tilted 3D orbits (-12°, +8°, -20°), black readability scrim, bold HH · light mm
    private fun drawCosmicOrrery(canvas: Canvas) {
        drawStarfield(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val maxR = min(cx, cy) - 14f * density

        val r1 = maxR * 0.62f
        val r2 = maxR * 0.80f
        val r3 = maxR * 0.98f

        // Orbit 1 (-12° tilt): Golden inner planet
        canvas.save()
        canvas.rotate(-12f, cx, cy)
        handPaint.strokeWidth = 1.3f * density
        handPaint.color = Color.parseColor("#33FFE082")
        canvas.drawOval(cx - r1, cy - r1 * 0.56f, cx + r1, cy + r1 * 0.56f, handPaint)
        val a1 = phase * 3.0 * 2.0 * PI
        accentPaint.color = Color.parseColor("#FFFBBF24")
        canvas.drawCircle(cx + (r1 * cos(a1)).toFloat(), cy + (r1 * 0.56f * sin(a1)).toFloat(), 4f * density, accentPaint)
        canvas.restore()

        // Orbit 2 (+8° tilt): Cyan Earth + orbiting Moon
        canvas.save()
        canvas.rotate(8f, cx, cy)
        handPaint.color = Color.parseColor("#337DD3FC")
        canvas.drawOval(cx - r2, cy - r2 * 0.64f, cx + r2, cy + r2 * 0.64f, handPaint)
        val a2 = phase * 2.0 * 2.0 * PI + 1.2
        val p2x = cx + (r2 * cos(a2)).toFloat()
        val p2y = cy + (r2 * 0.64f * sin(a2)).toFloat()
        accentPaint.color = Color.parseColor("#FF38BDF8")
        canvas.drawCircle(p2x, p2y, 5.5f * density, accentPaint)
        val moonA = phase * 8.0 * 2.0 * PI
        accentPaint.color = Color.parseColor("#FFE2E8F0")
        canvas.drawCircle(p2x + (10f * density * cos(moonA)).toFloat(), p2y + (10f * density * sin(moonA)).toFloat(), 2f * density, accentPaint)
        canvas.restore()

        // Orbit 3 (-20° tilt): Ringed Saturn
        canvas.save()
        canvas.rotate(-20f, cx, cy)
        handPaint.color = Color.parseColor("#33D8B4FE")
        canvas.drawOval(cx - r3, cy - r3 * 0.70f, cx + r3, cy + r3 * 0.70f, handPaint)
        val a3 = phase * 2.0 * PI + 3.6
        val p3x = cx + (r3 * cos(a3)).toFloat()
        val p3y = cy + (r3 * 0.70f * sin(a3)).toFloat()
        accentPaint.color = Color.parseColor("#FFE9D5FF")
        canvas.drawCircle(p3x, p3y, 6.5f * density, accentPaint)
        saturnOval.set(p3x - 12f * density, p3y - 3.5f * density, p3x + 12f * density, p3y + 3.5f * density)
        handPaint.color = Color.parseColor("#BBFDE68A")
        handPaint.strokeWidth = 1.6f * density
        canvas.drawOval(saturnOval, handPaint)
        canvas.restore()

        // Radial black scrim so center time is always crisp and legible
        val scrim = orreryScrim
        if (scrim != null) {
            accentPaint.shader = scrim
            canvas.drawCircle(cx, cy, 66f * density, accentPaint)
            accentPaint.shader = null
        }

        // Bold cyan HH · light lavender mm
        val hStr = String.format("%02d", calendar.get(Calendar.HOUR_OF_DAY))
        val mStr = String.format("%02d", calendar.get(Calendar.MINUTE))
        primaryPaint.textSize = 32f * density
        val baseY = primaryPaint.centeredBaseline(cy)

        primaryPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        primaryPaint.color = Color.parseColor("#FF7DD3FC")
        canvas.drawText(hStr, cx - 25f * density, baseY, primaryPaint)

        val dotPulse = (0.4f + 0.6f * (0.5f + 0.5f * sin(phase * 4.0 * PI))).toFloat()
        accentPaint.color = Color.argb((dotPulse * 255).toInt(), 251, 191, 36)
        canvas.drawCircle(cx, cy, 2.8f * density, accentPaint)

        primaryPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        primaryPaint.color = Color.parseColor("#CCE9D5FF")
        canvas.drawText(mStr, cx + 25f * density, baseY, primaryPaint)
    }

    // 5. NEKO WATCH: Rim-lit peeking cat with glancing vertical pupils, ω mouth, tiny paws & tail
    private fun drawNekoWatch(canvas: Canvas) {
        val cx = width / 2f
        val headCy = height * 0.36f
        val headR = 30f * density
        val earTwitch = if (phase in 0.72f..0.82f) {
            sin((phase - 0.72f) / 0.10f * PI).toFloat() * 4.5f * density
        } else {
            0f
        }

        val fillCol = Color.parseColor("#FF1F1C26")
        val rimCol = Color.parseColor("#77D0BCFF")

        // Left & right ears (fill + OLED rim-light stroke)
        primaryPaint.color = fillCol
        handPaint.color = rimCol
        handPaint.strokeWidth = 1.6f * density

        catPath.reset()
        catPath.moveTo(cx - headR * 0.85f, headCy - headR * 0.30f)
        catPath.lineTo(cx - headR * 0.72f, headCy - headR * 1.42f)
        catPath.lineTo(cx - headR * 0.14f, headCy - headR * 0.86f)
        catPath.close()
        canvas.drawPath(catPath, primaryPaint)
        canvas.drawPath(catPath, handPaint)

        catPath.reset()
        catPath.moveTo(cx + headR * 0.85f, headCy - headR * 0.30f)
        catPath.lineTo(cx + headR * 0.72f + earTwitch, headCy - headR * 1.42f + earTwitch * 0.4f)
        catPath.lineTo(cx + headR * 0.14f, headCy - headR * 0.86f)
        catPath.close()
        canvas.drawPath(catPath, primaryPaint)
        canvas.drawPath(catPath, handPaint)

        // Inner pink ears
        accentPaint.color = Color.parseColor("#CCEFB8C8")
        catPath.reset()
        catPath.moveTo(cx - headR * 0.70f, headCy - headR * 0.48f)
        catPath.lineTo(cx - headR * 0.64f, headCy - headR * 1.14f)
        catPath.lineTo(cx - headR * 0.28f, headCy - headR * 0.80f)
        catPath.close()
        canvas.drawPath(catPath, accentPaint)

        catPath.reset()
        catPath.moveTo(cx + headR * 0.70f, headCy - headR * 0.48f)
        catPath.lineTo(cx + headR * 0.64f + earTwitch * 0.7f, headCy - headR * 1.14f + earTwitch * 0.3f)
        catPath.lineTo(cx + headR * 0.28f, headCy - headR * 0.80f)
        catPath.close()
        canvas.drawPath(catPath, accentPaint)

        // Head fill + rim light
        canvas.drawCircle(cx, headCy, headR, primaryPaint)
        canvas.drawCircle(cx, headCy, headR, handPaint)

        // Blinking amber eyes with glancing vertical slit pupils
        val blink = if (phase in 0.44f..0.52f) {
            1f - sin((phase - 0.44f) / 0.08f * PI).toFloat()
        } else {
            1f
        }
        val glanceX = sin(phase * 2.0 * PI).toFloat() * 1.6f * density
        val eyeRx = 5.4f * density
        val eyeRy = (6.4f * density * blink).coerceAtLeast(1.2f * density)
        val eyeOffsetX = 11.5f * density
        val eyeY = headCy - 2f * density

        accentPaint.color = Color.parseColor("#FFFBBF24")
        canvas.drawOval(cx - eyeOffsetX - eyeRx, eyeY - eyeRy, cx - eyeOffsetX + eyeRx, eyeY + eyeRy, accentPaint)
        canvas.drawOval(cx + eyeOffsetX - eyeRx, eyeY - eyeRy, cx + eyeOffsetX + eyeRx, eyeY + eyeRy, accentPaint)

        if (blink > 0.35f) {
            primaryPaint.color = Color.parseColor("#FF141218")
            val pRx = 1.6f * density
            val pRy = 4.6f * density * blink
            canvas.drawOval(cx - eyeOffsetX + glanceX - pRx, eyeY - pRy, cx - eyeOffsetX + glanceX + pRx, eyeY + pRy, primaryPaint)
            canvas.drawOval(cx + eyeOffsetX + glanceX - pRx, eyeY - pRy, cx + eyeOffsetX + glanceX + pRx, eyeY + pRy, primaryPaint)
        }

        // Cute pink nose & ω mouth
        accentPaint.color = Color.parseColor("#FFEFB8C8")
        canvas.drawCircle(cx, headCy + 6.5f * density, 2.5f * density, accentPaint)
        handPaint.color = Color.parseColor("#AAEFB8C8")
        handPaint.strokeWidth = 1.4f * density
        canvas.drawArc(cx - 6f * density, headCy + 7f * density, cx, headCy + 13f * density, 0f, 180f, false, handPaint)
        canvas.drawArc(cx, headCy + 7f * density, cx + 6f * density, headCy + 13f * density, 0f, 180f, false, handPaint)

        // Whiskers
        handPaint.color = Color.parseColor("#88FFFFFF")
        canvas.drawLine(cx - 20f * density, headCy + 5f * density, cx - 40f * density, headCy + 1f * density, handPaint)
        canvas.drawLine(cx - 20f * density, headCy + 10f * density, cx - 40f * density, headCy + 13f * density, handPaint)
        canvas.drawLine(cx + 20f * density, headCy + 5f * density, cx + 40f * density, headCy + 1f * density, handPaint)
        canvas.drawLine(cx + 20f * density, headCy + 10f * density, cx + 40f * density, headCy + 13f * density, handPaint)

        // Two tiny peeking paws resting above the clock digits
        primaryPaint.color = fillCol
        handPaint.color = rimCol
        val pawY = headCy + headR + 1f * density
        canvas.drawOval(cx - 32f * density, pawY - 5f * density, cx - 14f * density, pawY + 6f * density, primaryPaint)
        canvas.drawOval(cx - 32f * density, pawY - 5f * density, cx - 14f * density, pawY + 6f * density, handPaint)
        canvas.drawOval(cx + 14f * density, pawY - 5f * density, cx + 32f * density, pawY + 6f * density, primaryPaint)
        canvas.drawOval(cx + 14f * density, pawY - 5f * density, cx + 32f * density, pawY + 6f * density, handPaint)

        // Duo-tone chunky clock directly under the peeking cat
        val hStr = String.format("%02d", calendar.get(Calendar.HOUR_OF_DAY))
        val mStr = String.format("%02d", calendar.get(Calendar.MINUTE))
        val clockCy = height * 0.72f
        primaryPaint.textSize = 46f * density
        primaryPaint.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        val baseY = primaryPaint.centeredBaseline(clockCy)

        primaryPaint.color = Color.parseColor("#FFFFF1F2")
        canvas.drawText(hStr, cx - 38f * density, baseY, primaryPaint)

        accentPaint.textSize = 40f * density
        accentPaint.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        accentPaint.color = Color.parseColor("#FFEFB8C8")
        canvas.drawText(":", cx, accentPaint.centeredBaseline(clockCy - 2f * density), accentPaint)

        primaryPaint.color = Color.parseColor("#FFD0BCFF")
        canvas.drawText(mStr, cx + 38f * density, baseY, primaryPaint)

        // Curled tail curving from the right side of the clock
        val tailSway = sin(phase * 2.0 * PI).toFloat() * 14f * density
        tailPath.reset()
        tailPath.moveTo(cx + 72f * density, clockCy + 10f * density)
        tailPath.quadTo(
            cx + 96f * density,
            clockCy + 6f * density + tailSway,
            cx + 86f * density,
            clockCy - 18f * density + tailSway * 0.6f,
        )
        handPaint.color = Color.parseColor("#CCD0BCFF")
        handPaint.strokeWidth = 3.6f * density
        canvas.drawPath(tailPath, handPaint)
    }

    // 6. NEKO RUN: Wrap-around run with smooth edge alpha fade, body pitch/tilt, calm 2-tone clock
    private fun drawNekoRun(canvas: Canvas) {
        val cx = width / 2f

        // Harmonious 2-tone clock with gentle breathing colon
        val hStr = String.format("%02d", calendar.get(Calendar.HOUR_OF_DAY))
        val mStr = String.format("%02d", calendar.get(Calendar.MINUTE))
        val clockCy = height * 0.34f
        val colonAlpha = (0.4f + 0.6f * (0.5f + 0.5f * sin(phase * 4.0 * PI))).toFloat()

        primaryPaint.textSize = 52f * density
        primaryPaint.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        val baseY = primaryPaint.centeredBaseline(clockCy)

        primaryPaint.color = Color.parseColor("#F2FFFFFF")
        canvas.drawText(hStr, cx - 42f * density, baseY, primaryPaint)

        accentPaint.textSize = 46f * density
        accentPaint.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        accentPaint.color = Color.argb((colonAlpha * 255).toInt(), 208, 188, 255)
        canvas.drawText(":", cx, accentPaint.centeredBaseline(clockCy - 2f * density), accentPaint)

        primaryPaint.color = Color.parseColor("#FFD0BCFF")
        canvas.drawText(mStr, cx + 42f * density, baseY, primaryPaint)

        // Subtle ground track
        val groundY = height * 0.78f
        handPaint.color = Color.parseColor("#2AD0BCFF")
        handPaint.strokeWidth = 1.8f * density
        canvas.drawLine(20f * density, groundY, width - 20f * density, groundY, handPaint)

        // Smooth wrap-around run left -> right with edge alpha fade (no jarring instant flip!)
        val margin = 20f * density
        val catX = margin + (width - margin * 2f) * phase
        val edgeFade = when {
            phase < 0.12f -> phase / 0.12f
            phase > 0.88f -> (1f - phase) / 0.12f
            else -> 1f
        }.coerceIn(0f, 1f)
        val alphaInt = (edgeFade * 255).toInt()

        val stride = phase * 10.0 * 2.0 * PI
        val hop = abs(sin(stride)).toFloat() * 7f * density
        val legSwing = sin(stride).toFloat() * 10f * density
        val pitchDeg = cos(stride).toFloat() * 6f
        val bodyY = groundY - 15f * density - hop

        // Trailing paw dust puffs
        for (i in 1..3) {
            val px = catX - (18f + i * 11f) * density
            val pAlpha = ((1f - i / 4f) * 110 * edgeFade).toInt()
            accentPaint.color = Color.argb(pAlpha, 239, 184, 200)
            canvas.drawCircle(px, groundY - 3f * density, (2.4f - i * 0.4f) * density, accentPaint)
        }

        // Kitten with elastic body pitch
        canvas.save()
        canvas.translate(catX, bodyY)
        canvas.rotate(pitchDeg)

        val tailWag = cos(stride).toFloat() * 6f * density
        tailPath.reset()
        tailPath.moveTo(-14f * density, -2f * density)
        tailPath.quadTo(-26f * density, -15f * density + tailWag, -20f * density, -21f * density + tailWag)
        handPaint.color = Color.argb(alphaInt, 208, 188, 255)
        handPaint.strokeWidth = 3.2f * density
        canvas.drawPath(tailPath, handPaint)

        // 4 galloping legs
        handPaint.color = Color.argb(alphaInt, 234, 221, 255)
        handPaint.strokeWidth = 3f * density
        canvas.drawLine(-10f * density, 4f * density, -12f * density - legSwing, 14f * density, handPaint)
        canvas.drawLine(-6f * density, 4f * density, -6f * density + legSwing * 0.6f, 14f * density, handPaint)
        canvas.drawLine(8f * density, 4f * density, 10f * density + legSwing, 14f * density, handPaint)
        canvas.drawLine(12f * density, 4f * density, 12f * density - legSwing * 0.6f, 14f * density, handPaint)

        // Body & head
        primaryPaint.color = Color.argb(alphaInt, 234, 221, 255)
        canvas.drawOval(-15f * density, -7f * density, 13f * density, 8f * density, primaryPaint)
        canvas.drawCircle(14f * density, -7f * density, 9.5f * density, primaryPaint)

        // Pointed ears
        catPath.reset()
        catPath.moveTo(8f * density, -13f * density)
        catPath.lineTo(10f * density, -22f * density)
        catPath.lineTo(15f * density, -15f * density)
        catPath.close()
        canvas.drawPath(catPath, primaryPaint)

        catPath.reset()
        catPath.moveTo(14f * density, -14f * density)
        catPath.lineTo(18f * density, -22f * density)
        catPath.lineTo(21f * density, -13f * density)
        catPath.close()
        canvas.drawPath(catPath, primaryPaint)

        // Eye & pink nose
        accentPaint.color = Color.argb(alphaInt, 29, 27, 32)
        canvas.drawCircle(18f * density, -8f * density, 1.9f * density, accentPaint)
        accentPaint.color = Color.argb(alphaInt, 239, 184, 200)
        canvas.drawCircle(23f * density, -5f * density, 1.7f * density, accentPaint)

        canvas.restore()
    }
}
