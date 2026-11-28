package com.itznikk.memo.capture

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.SweepGradient
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Choreographer
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import com.itznikk.memo.data.preferences.AnimationStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hardware-accelerated, Choreographer-driven capture animation view rendered via
 * TYPE_ACCESSIBILITY_OVERLAY. Uses AGSL RuntimeShader on Android 13+ (API 33+) and
 * cached Canvas shaders on Android 8-12 with zero per-frame object allocations.
 */
@SuppressLint("ViewConstructor")
class CaptureAuroraOverlayView(
    context: Context,
    private val capturedPreview: Bitmap?,
    private val style: AnimationStyle,
    private val intensity: Float,
    durationMs: Int,
    private val onFinished: () -> Unit
) : View(context), Choreographer.FrameCallback {

    private val reducedMotion: Boolean = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }.getOrDefault(false)

    private val effectiveDurationMs: Long = if (reducedMotion) 420L else durationMs.toLong().coerceIn(600L, 2400L)
    private var startTimeNs: Long = 0L
    private var finished = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val safetyTimeout = Runnable { finishSafely() }

    // Pre-allocated drawing objects (zero per-frame allocations)
    private val auroraPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.STROKE
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(110, 8, 12, 24)
    }
    private val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(232, 16, 20, 34)
    }
    private val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#7CF7D4")
    }

    private val cardRect = RectF()
    private val srcRect = RectF()
    private val pillRect = RectF()
    private val clipPath = Path()
    private val shaderMatrix = Matrix()
    private val overshoot = OvershootInterpolator(1.08f)
    private val decelerate = DecelerateInterpolator(1.8f)

    private val scaledBitmap: Bitmap? = capturedPreview?.let { bmp ->
        val maxDim = 900
        if (bmp.width <= maxDim && bmp.height <= maxDim) {
            bmp.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            val scale = maxDim.toFloat() / maxOf(bmp.width, bmp.height).toFloat()
            Bitmap.createScaledBitmap(
                bmp,
                (bmp.width * scale).toInt().coerceAtLeast(1),
                (bmp.height * scale).toInt().coerceAtLeast(1),
                true
            )
        }
    }

    private var cachedAgslShader: Any? = null
    private var cachedFallbackSweep: SweepGradient? = null
    private var cachedFallbackRadial: RadialGradient? = null
    private var lastWidth = 0
    private var lastHeight = 0

    private val density = context.resources.displayMetrics.density

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        pillTextPaint.textSize = 13.5f * density
        pillTextPaint.isFakeBoldText = true
        cardBorderPaint.strokeWidth = 1.5f * density
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startTimeNs = System.nanoTime()
        Choreographer.getInstance().postFrameCallback(this)
        mainHandler.postDelayed(safetyTimeout, effectiveDurationMs + 450L)
    }

    override fun onDetachedFromWindow() {
        Choreographer.getInstance().removeFrameCallback(this)
        mainHandler.removeCallbacks(safetyTimeout)
        scaledBitmap?.recycle()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        if (w != lastWidth || h != lastHeight) {
            lastWidth = w
            lastHeight = h
            prepareShaders(w, h)
        }
    }

    private fun prepareShaders(w: Int, h: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && style == AnimationStyle.AURORA_FLOW) {
            val shader = RuntimeShader(AURORA_AGSL_SHADER)
            shader.setFloatUniform("uResolution", w.toFloat(), h.toFloat())
            cachedAgslShader = shader
        } else {
            cachedFallbackSweep = SweepGradient(
                w * 0.5f,
                h * 0.5f,
                intArrayOf(
                    Color.parseColor("#7CF7D4"),
                    Color.parseColor("#63B3FF"),
                    Color.parseColor("#B88BFF"),
                    Color.parseColor("#F5A6E6"),
                    Color.parseColor("#7CF7D4")
                ),
                floatArrayOf(0f, 0.25f, 0.52f, 0.78f, 1f)
            )
            cachedFallbackRadial = RadialGradient(
                w * 0.5f,
                h * 0.5f,
                maxOf(w, h) * 0.62f,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.WHITE),
                floatArrayOf(0f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (finished) return
        val elapsedMs = (frameTimeNanos - startTimeNs) / 1_000_000L
        if (elapsedMs >= effectiveDurationMs) {
            finishSafely()
            return
        }
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val elapsedMs = ((System.nanoTime() - startTimeNs) / 1_000_000f).coerceAtLeast(0f)
        val progress = (elapsedMs / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
        val timeSec = elapsedMs / 1000f

        drawEdgeAurora(canvas, w, h, progress, timeSec)
        if (!reducedMotion && style != AnimationStyle.MINIMAL_PULSE) {
            drawFloatingPreview(canvas, w, h, progress)
        }
        drawConfirmationPill(canvas, w, h, progress)
    }

    private fun drawEdgeAurora(canvas: Canvas, w: Float, h: Float, progress: Float, timeSec: Float) {
        val envelope = when {
            progress < 0.14f -> decelerate.getInterpolation(progress / 0.14f)
            progress > 0.72f -> (1f - ((progress - 0.72f) / 0.28f)).coerceIn(0f, 1f)
            else -> 1f
        }
        val effectiveAlpha = (envelope * intensity).coerceIn(0f, 1f)
        if (effectiveAlpha <= 0.01f) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && cachedAgslShader is RuntimeShader) {
            val shader = cachedAgslShader as RuntimeShader
            shader.setFloatUniform("uTime", timeSec)
            shader.setFloatUniform("uProgress", progress)
            shader.setFloatUniform("uIntensity", effectiveAlpha)
            auroraPaint.shader = shader
            auroraPaint.alpha = 255
            canvas.drawRect(0f, 0f, w, h, auroraPaint)
        } else {
            val sweep = cachedFallbackSweep ?: return
            shaderMatrix.reset()
            shaderMatrix.setRotate(timeSec * 52f, w * 0.5f, h * 0.5f)
            sweep.setLocalMatrix(shaderMatrix)
            auroraPaint.shader = sweep
            auroraPaint.alpha = (effectiveAlpha * 165f).toInt().coerceIn(0, 255)

            val stroke = 28f * density
            auroraPaint.style = Paint.Style.STROKE
            auroraPaint.strokeWidth = stroke
            cardRect.set(stroke * 0.35f, stroke * 0.35f, w - stroke * 0.35f, h - stroke * 0.35f)
            val corner = 34f * density
            canvas.drawRoundRect(cardRect, corner, corner, auroraPaint)
            auroraPaint.style = Paint.Style.FILL
        }
    }

    private fun drawFloatingPreview(canvas: Canvas, w: Float, h: Float, progress: Float) {
        val bmp = scaledBitmap ?: return
        // Phase 1 (0.0 -> 0.25): scale from full-screen into crisp floating card
        // Phase 2 (0.25 -> 0.62): hover smoothly near top-right/center
        // Phase 3 (0.62 -> 0.88): shrink cleanly into confirmation pill
        if (progress > 0.90f) return

        val scale: Float
        val alpha: Float
        val targetCenterX: Float
        val targetCenterY: Float

        when {
            progress < 0.28f -> {
                val t = overshoot.getInterpolation((progress / 0.28f).coerceIn(0f, 1f))
                scale = lerp(0.92f, 0.34f, t)
                alpha = 1f
                targetCenterX = lerp(w * 0.5f, w * 0.5f, t)
                targetCenterY = lerp(h * 0.5f, h * 0.26f, t)
            }
            progress < 0.62f -> {
                val floatOffset = sin(((progress - 0.28f) / 0.34f) * PI).toFloat() * 6f * density
                scale = 0.34f
                alpha = 1f
                targetCenterX = w * 0.5f
                targetCenterY = h * 0.26f - floatOffset
            }
            else -> {
                val t = decelerate.getInterpolation(((progress - 0.62f) / 0.28f).coerceIn(0f, 1f))
                scale = lerp(0.34f, 0.08f, t)
                alpha = (1f - t).coerceIn(0f, 1f)
                targetCenterX = w * 0.5f
                targetCenterY = lerp(h * 0.26f, 74f * density, t)
            }
        }

        val cardW = w * scale
        val cardH = h * scale
        cardRect.set(
            targetCenterX - cardW * 0.5f,
            targetCenterY - cardH * 0.5f,
            targetCenterX + cardW * 0.5f,
            targetCenterY + cardH * 0.5f
        )

        val corner = 22f * density * (scale / 0.34f).coerceIn(0.4f, 1.5f)
        shadowPaint.alpha = (alpha * 115f).toInt().coerceIn(0, 255)
        canvas.drawRoundRect(
            cardRect.left - 3f * density,
            cardRect.top + 8f * density,
            cardRect.right + 3f * density,
            cardRect.bottom + 14f * density,
            corner,
            corner,
            shadowPaint
        )

        val saveCount = canvas.save()
        clipPath.reset()
        clipPath.addRoundRect(cardRect, corner, corner, Path.Direction.CW)
        canvas.clipPath(clipPath)

        cardPaint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
        srcRect.set(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat())
        canvas.drawBitmap(bmp, null, cardRect, cardPaint)
        canvas.restoreToCount(saveCount)

        cardBorderPaint.color = Color.argb((alpha * 210f).toInt().coerceIn(0, 255), 180, 235, 255)
        canvas.drawRoundRect(cardRect, corner, corner, cardBorderPaint)
    }

    private fun drawConfirmationPill(canvas: Canvas, w: Float, h: Float, progress: Float) {
        val appearStart = if (reducedMotion || style == AnimationStyle.MINIMAL_PULSE) 0.1f else 0.56f
        if (progress < appearStart) return

        val localT = ((progress - appearStart) / (1f - appearStart)).coerceIn(0f, 1f)
        val alpha = when {
            localT < 0.24f -> decelerate.getInterpolation(localT / 0.24f)
            localT > 0.72f -> (1f - (localT - 0.72f) / 0.28f).coerceIn(0f, 1f)
            else -> 1f
        }
        val pillWidth = 198f * density
        val pillHeight = 40f * density
        val yOffset = lerp(52f * density, 66f * density, (localT * 2f).coerceAtMost(1f))
        val top = yOffset
        val left = (w - pillWidth) * 0.5f
        pillRect.set(left, top, left + pillWidth, top + pillHeight)

        pillBgPaint.alpha = (alpha * 235f).toInt().coerceIn(0, 255)
        canvas.drawRoundRect(pillRect, pillHeight * 0.5f, pillHeight * 0.5f, pillBgPaint)

        cardBorderPaint.color = Color.argb((alpha * 140f).toInt().coerceIn(0, 255), 124, 247, 212)
        canvas.drawRoundRect(pillRect, pillHeight * 0.5f, pillHeight * 0.5f, cardBorderPaint)

        dotPaint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
        canvas.drawCircle(pillRect.left + 20f * density, pillRect.centerY(), 4.5f * density, dotPaint)

        pillTextPaint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
        val textBaseline = pillRect.centerY() - ((pillTextPaint.descent() + pillTextPaint.ascent()) * 0.5f)
        canvas.drawText("Saved to Mind Space", pillRect.centerX() + 7f * density, textBaseline, pillTextPaint)
    }

    private fun finishSafely() {
        if (finished) return
        finished = true
        Choreographer.getInstance().removeFrameCallback(this)
        mainHandler.removeCallbacks(safetyTimeout)
        onFinished()
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    companion object {
        private val AURORA_AGSL_SHADER = """
            uniform float2 uResolution;
            uniform float uTime;
            uniform float uProgress;
            uniform float uIntensity;

            half4 main(float2 fragCoord) {
                float2 uv = fragCoord / uResolution;
                float2 centered = uv - float2(0.5, 0.5);

                // Normalized distance to nearest display edge
                float dx = min(uv.x, 1.0 - uv.x);
                float dy = min(uv.y, 1.0 - uv.y);
                float edgeDist = min(dx, dy);

                // Organic wave modulation around perimeter
                float angle = atan(centered.y, centered.x);
                float wave1 = sin(angle * 3.0 + uTime * 2.4 + uv.y * 4.2);
                float wave2 = cos(angle * 5.0 - uTime * 1.9 + uv.x * 3.7);
                float waveMix = 0.5 + 0.5 * (0.6 * wave1 + 0.4 * wave2);

                float glowWidth = 0.055 + 0.032 * waveMix;
                float edgeMask = smoothstep(glowWidth, 0.0, edgeDist);

                // Soft inner wash that breathes cleanly
                float radial = length(centered);
                float wash = smoothstep(0.28, 0.78, radial) * 0.22 * (1.0 - smoothstep(0.55, 1.0, uProgress));

                // Organic aurora palette (mint-cyan, cerulean, iris-violet, soft rose)
                float3 c1 = float3(0.486, 0.969, 0.831);
                float3 c2 = float3(0.388, 0.702, 1.000);
                float3 c3 = float3(0.722, 0.545, 1.000);
                float3 c4 = float3(0.961, 0.651, 0.902);

                float phase = fract((angle / 6.2831853) + uTime * 0.14 + wave1 * 0.08);
                float3 col = mix(c1, c2, smoothstep(0.0, 0.35, phase));
                col = mix(col, c3, smoothstep(0.35, 0.68, phase));
                col = mix(col, c4, smoothstep(0.68, 0.88, phase));
                col = mix(col, c1, smoothstep(0.88, 1.0, phase));

                float alpha = clamp((edgeMask * 0.88 + wash) * uIntensity, 0.0, 0.92);
                return half4(col * alpha, alpha);
            }
        """.trimIndent()
    }
}
