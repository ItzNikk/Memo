package com.itznikk.memo.capture

import android.accessibilityservice.AccessibilityButtonController
import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.itznikk.memo.MemoApplication
import com.itznikk.memo.data.preferences.EdgeSide
import com.itznikk.memo.data.preferences.MemoSettings
import com.itznikk.memo.data.repository.CaptureSaveOutcome
import com.itznikk.memo.domain.model.MemoryType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

class MemoAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager

    private var edgeHandleView: EdgeCaptureHandleView? = null
    private var floatingPillView: FloatingCapturePillView? = null
    private var activeAuroraOverlay: View? = null
    private var currentSettings: MemoSettings = MemoSettings()

    private val isCapturing = AtomicBoolean(false)
    private var lastVolumeChordMs = 0L
    private var volumeUpDownMask = 0

    private var accessibilityButtonCallback: AccessibilityButtonController.AccessibilityButtonCallback? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        CaptureBridge.setServiceConnected(true)

        val app = application as? MemoApplication
        if (app != null) {
            serviceScope.launch {
                app.container.settingsRepository.settingsFlow.collectLatest { settings ->
                    currentSettings = settings
                    syncOverlayTriggers(settings)
                }
            }
        }

        serviceScope.launch {
            CaptureBridge.triggerRequests.collectLatest { source ->
                triggerUserCapture(source)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val cb = object : AccessibilityButtonController.AccessibilityButtonCallback() {
                override fun onClicked(controller: AccessibilityButtonController) {
                    triggerUserCapture("accessibility_button")
                }
            }
            accessibilityButtonCallback = cb
            accessibilityButtonController.registerAccessibilityButtonCallback(cb)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentional no-op: Memo NEVER continuously scrapes or records screen content.
        // Screen context is inspected strictly at the moment of an explicit user capture trigger.
    }

    override fun onInterrupt() {
        removeAllOverlaysSafely()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        syncOverlayTriggers(currentSettings)
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!currentSettings.volumeChordEnabled) return false
        val code = event.keyCode
        if (code != KeyEvent.KEYCODE_VOLUME_UP && code != KeyEvent.KEYCODE_VOLUME_DOWN) {
            return false
        }

        if (event.action == KeyEvent.ACTION_DOWN) {
            val bit = if (code == KeyEvent.KEYCODE_VOLUME_UP) 1 else 2
            volumeUpDownMask = volumeUpDownMask or bit
            if (volumeUpDownMask == 3) {
                val now = System.currentTimeMillis()
                if (now - lastVolumeChordMs > 900L) {
                    lastVolumeChordMs = now
                    triggerUserCapture("volume_chord")
                    return true
                }
            }
        } else if (event.action == KeyEvent.ACTION_UP) {
            val bit = if (code == KeyEvent.KEYCODE_VOLUME_UP) 1 else 2
            volumeUpDownMask = volumeUpDownMask and bit.inv()
        }
        return false
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        cleanupService()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        cleanupService()
        super.onDestroy()
    }

    private fun cleanupService() {
        CaptureBridge.setServiceConnected(false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            accessibilityButtonCallback?.let {
                runCatching { accessibilityButtonController.unregisterAccessibilityButtonCallback(it) }
            }
        }
        removeAllOverlaysSafely()
        serviceScope.cancel()
    }

    private fun syncOverlayTriggers(settings: MemoSettings) {
        removeTriggerViews()
        if (settings.edgeTriggerEnabled) {
            attachEdgeHandle(settings)
        }
        if (settings.floatingPillEnabled) {
            attachFloatingPill()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachEdgeHandle(settings: MemoSettings) {
        val dm = resources.displayMetrics
        val density = dm.density
        val stripWidth = (20 * density).toInt()
        val stripHeight = (settings.edgeHeightDp * density).toInt()
        val yPos = ((dm.heightPixels - stripHeight) * settings.edgeOffsetFraction).toInt()

        val handle = EdgeCaptureHandleView(
            context = this,
            isRightEdge = settings.edgeSide == EdgeSide.RIGHT,
            sensitivity = settings.edgeSensitivity,
            onSwipeTriggered = { triggerUserCapture("edge_swipe") }
        )

        val params = WindowManager.LayoutParams(
            stripWidth,
            stripHeight,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = (if (settings.edgeSide == EdgeSide.RIGHT) Gravity.END else Gravity.START) or Gravity.TOP
            y = yPos
        }

        runCatching {
            windowManager.addView(handle, params)
            edgeHandleView = handle
        }
    }

    private fun attachFloatingPill() {
        val dm = resources.displayMetrics
        val density = dm.density
        val sizePx = (48 * density).toInt()
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dm.widthPixels - sizePx - (14 * density).toInt()
            y = (dm.heightPixels * 0.58f).toInt()
        }

        val pill = FloatingCapturePillView(
            context = this,
            onDragDelta = { dx, dy ->
                params.x += dx.toInt()
                params.y += dy.toInt()
                floatingPillView?.let { view ->
                    runCatching { windowManager.updateViewLayout(view, params) }
                }
            },
            onClicked = { triggerUserCapture("floating_pill") }
        )

        runCatching {
            windowManager.addView(pill, params)
            floatingPillView = pill
        }
    }

    fun triggerUserCapture(triggerSource: String) {
        if (!isCapturing.compareAndSet(false, true)) return

        val activePackage = rootInActiveWindow?.packageName?.toString().orEmpty()
        if (activePackage in currentSettings.excludedPackages) {
            isCapturing.set(false)
            CaptureBridge.emitEvent(
                CaptureEvent.BlockedProtected("Captures are paused for $activePackage (excluded in Settings).")
            )
            return
        }

        val screenContext = collectActiveWindowContext()
        if (screenContext.containsPasswordField) {
            isCapturing.set(false)
            CaptureBridge.emitEvent(
                CaptureEvent.BlockedProtected("Protected password screen detected — capture skipped for privacy.")
            )
            return
        }

        if (currentSettings.hapticsEnabled) {
            performCaptureHaptic()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Temporarily hide trigger handles so they don't appear in screenshot
            edgeHandleView?.visibility = View.INVISIBLE
            floatingPillView?.visibility = View.INVISIBLE

            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(screenshot: ScreenshotResult) {
                        edgeHandleView?.visibility = View.VISIBLE
                        floatingPillView?.visibility = View.VISIBLE

                        val bitmap = try {
                            val hwBitmap = Bitmap.wrapHardwareBuffer(
                                screenshot.hardwareBuffer,
                                screenshot.colorSpace
                            )
                            hwBitmap?.copy(Bitmap.Config.ARGB_8888, false)?.also {
                                hwBitmap.recycle()
                            }
                        } catch (_: Throwable) {
                            null
                        } finally {
                            runCatching { screenshot.hardwareBuffer.close() }
                        }

                        if (bitmap == null) {
                            isCapturing.set(false)
                            CaptureBridge.emitEvent(CaptureEvent.Error("Unable to decode captured display buffer."))
                            return
                        }

                        showAuroraAnimation(bitmap) {
                            isCapturing.set(false)
                        }

                        persistCapturedBitmapAsync(bitmap, screenContext, triggerSource)
                    }

                    override fun onFailure(errorCode: Int) {
                        edgeHandleView?.visibility = View.VISIBLE
                        floatingPillView?.visibility = View.VISIBLE
                        isCapturing.set(false)
                        val isSecureWindow = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                            errorCode == ERROR_TAKE_SCREENSHOT_SECURE_WINDOW
                        val msg = if (isSecureWindow) {
                            "Protected window (FLAG_SECURE / DRM) cannot be captured."
                        } else {
                            "Screenshot capture failed (code $errorCode)."
                        }
                        CaptureBridge.emitEvent(CaptureEvent.BlockedProtected(msg))
                    }
                }
            )
        } else {
            // Android 8-10 fallback: capture visible accessibility text cleanly without takeScreenshot()
            if (screenContext.visibleText.isBlank() && screenContext.url == null) {
                isCapturing.set(false)
                CaptureBridge.emitEvent(
                    CaptureEvent.Error("Screen bitmap capture requires Android 11+. Use Share Sheet or Image Import on Android 8–10.")
                )
                return
            }
            showAuroraAnimation(null) { isCapturing.set(false) }
            persistTextOnlyCaptureAsync(screenContext)
        }
    }

    private fun showAuroraAnimation(previewBitmap: Bitmap?, onComplete: () -> Unit) {
        removeAuroraOverlay()
        val overlay = CaptureAuroraOverlayView(
            context = this,
            capturedPreview = previewBitmap,
            style = currentSettings.animationStyle,
            intensity = currentSettings.animationIntensity,
            durationMs = currentSettings.animationDurationMs,
            onFinished = {
                removeAuroraOverlay()
                onComplete()
            }
        )
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val added = runCatching {
            windowManager.addView(overlay, params)
            activeAuroraOverlay = overlay
            true
        }.getOrDefault(false)

        if (!added) {
            onComplete()
        }
    }

    private fun persistCapturedBitmapAsync(
        bitmap: Bitmap,
        ctx: ActiveScreenContext,
        triggerSource: String
    ) {
        val app = application as? MemoApplication ?: run {
            bitmap.recycle()
            return
        }
        serviceScope.launch(Dispatchers.IO) {
            try {
                val type = if (!ctx.url.isNullOrBlank()) MemoryType.WEBSITE else MemoryType.SCREENSHOT
                val outcome = app.container.memoryRepository.saveBitmapCaptureInitial(
                    bitmap = bitmap,
                    accessibilityText = ctx.visibleText,
                    sourceAppName = ctx.appName,
                    sourcePackage = ctx.packageName,
                    sourceUrl = ctx.url,
                    explicitType = type
                )
                when (outcome) {
                    is CaptureSaveOutcome.Saved -> {
                        CaptureProcessingWorker.enqueue(applicationContext, outcome.memoryId)
                        CaptureBridge.emitEvent(CaptureEvent.Saved(outcome.memoryId, "${ctx.appName} ($triggerSource)"))
                    }
                    is CaptureSaveOutcome.DuplicateDetected -> {
                        CaptureBridge.emitEvent(CaptureEvent.Duplicate(outcome.existingMemoryId, outcome.title))
                    }
                }
            } finally {
                bitmap.recycle()
            }
        }
    }

    private fun persistTextOnlyCaptureAsync(ctx: ActiveScreenContext) {
        val app = application as? MemoApplication ?: return
        serviceScope.launch(Dispatchers.IO) {
            val ids = app.container.memoryRepository.saveSharedContent(
                text = listOfNotNull(ctx.url, ctx.visibleText).joinToString("\n"),
                imageUris = emptyList(),
                sourceAppName = ctx.appName
            )
            ids.firstOrNull()?.let { id ->
                CaptureBridge.emitEvent(CaptureEvent.Saved(id, ctx.appName))
            }
        }
    }

    private fun collectActiveWindowContext(): ActiveScreenContext {
        val root = rootInActiveWindow ?: return ActiveScreenContext("", "", null, "", false)
        val pkg = root.packageName?.toString().orEmpty()
        val appName = resolveAppName(pkg)
        val textLines = LinkedHashSet<String>()
        var detectedUrl: String? = null
        var hasPassword = false

        fun traverse(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 26) return
            if (node.isPassword) {
                hasPassword = true
                return
            }
            val viewId = node.viewIdResourceName.orEmpty().lowercase()
            val rawText = node.text?.toString()?.trim().orEmpty()
            val contentDesc = node.contentDescription?.toString()?.trim().orEmpty()

            if (detectedUrl == null && isUrlBarId(viewId) && rawText.isNotBlank()) {
                detectedUrl = normalizeUrlCandidate(rawText)
            }
            if (rawText.length >= 2 && textLines.size < 120) {
                textLines.add(rawText)
            } else if (contentDesc.length >= 2 && textLines.size < 120) {
                textLines.add(contentDesc)
            }

            for (i in 0 until node.childCount) {
                val child = node.getChild(i)
                if (child != null) {
                    traverse(child, depth + 1)
                }
            }
        }

        traverse(root, 0)
        return ActiveScreenContext(
            packageName = pkg,
            appName = appName,
            url = detectedUrl,
            visibleText = textLines.joinToString("\n"),
            containsPasswordField = hasPassword
        )
    }

    private fun isUrlBarId(viewId: String): Boolean {
        return viewId.contains("url_bar") ||
            viewId.contains("address_bar") ||
            viewId.contains("mozac_browser_toolbar_url_view") ||
            viewId.contains("location_bar") ||
            viewId.contains("omnibox")
    }

    private fun normalizeUrlCandidate(candidate: String): String? {
        val trimmed = candidate.trim()
        if (trimmed.contains(" ") || !trimmed.contains(".")) return null
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    private fun resolveAppName(packageName: String): String {
        if (packageName.isBlank()) return "Screen"
        return runCatching {
            val info = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrElse { packageName.substringAfterLast('.') }
    }

    private fun performCaptureHaptic() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
        } else {
            vibrator.vibrate(VibrationEffect.createOneShot(22L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun removeAuroraOverlay() {
        activeAuroraOverlay?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        activeAuroraOverlay = null
    }

    private fun removeTriggerViews() {
        edgeHandleView?.let { runCatching { windowManager.removeViewImmediate(it) } }
        edgeHandleView = null
        floatingPillView?.let { runCatching { windowManager.removeViewImmediate(it) } }
        floatingPillView = null
    }

    private fun removeAllOverlaysSafely() {
        removeAuroraOverlay()
        removeTriggerViews()
    }

    private data class ActiveScreenContext(
        val packageName: String,
        val appName: String,
        val url: String?,
        val visibleText: String,
        val containsPasswordField: Boolean
    )

    @SuppressLint("ViewConstructor")
    private class EdgeCaptureHandleView(
        context: Context,
        private val isRightEdge: Boolean,
        private val sensitivity: Float,
        private val onSwipeTriggered: () -> Unit
    ) : View(context) {
        private val density = context.resources.displayMetrics.density
        private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(145, 124, 247, 212)
        }
        private val rect = RectF()
        private var startX = 0f
        private var startY = 0f
        private var fired = false

        override fun onDraw(canvas: Canvas) {
            val barW = 3.5f * density
            val barH = height * 0.42f
            val top = (height - barH) * 0.5f
            val left = if (isRightEdge) width - barW - 2f * density else 2f * density
            rect.set(left, top, left + barW, top + barH)
            canvas.drawRoundRect(rect, barW * 0.5f, barW * 0.5f, pillPaint)
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            val thresholdPx = (48f - sensitivity * 24f) * density
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    fired = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (fired) return true
                    val dx = event.rawX - startX
                    val dy = abs(event.rawY - startY)
                    val inwardSwipe = if (isRightEdge) -dx else dx
                    if (inwardSwipe >= thresholdPx && dy < thresholdPx * 1.8f) {
                        fired = true
                        onSwipeTriggered()
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> return true
            }
            return super.onTouchEvent(event)
        }
    }

    @SuppressLint("ViewConstructor")
    private class FloatingCapturePillView(
        context: Context,
        private val onDragDelta: (Float, Float) -> Unit,
        private val onClicked: () -> Unit
    ) : View(context) {
        private val density = context.resources.displayMetrics.density
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(178, 18, 26, 46)
        }
        private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(64, 255, 255, 255)
        }
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * density
            color = Color.argb(215, 168, 245, 232)
        }
        private val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        private var downX = 0f
        private var downY = 0f
        private var lastX = 0f
        private var lastY = 0f
        private var moved = false

        override fun onDraw(canvas: Canvas) {
            val cx = width * 0.5f
            val cy = height * 0.5f
            val r = (minOf(width, height) * 0.5f) - 2f * density
            canvas.drawCircle(cx, cy, r, bgPaint)
            canvas.drawCircle(cx - r * 0.16f, cy - r * 0.28f, r * 0.42f, sheenPaint)
            canvas.drawCircle(cx, cy, r - 1.5f * density, ringPaint)
            canvas.drawCircle(cx, cy, 4.8f * density, centerPaint)
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    lastX = event.rawX
                    lastY = event.rawY
                    moved = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - lastX
                    val dy = event.rawY - lastY
                    if (abs(event.rawX - downX) > 10f * density || abs(event.rawY - downY) > 10f * density) {
                        moved = true
                    }
                    if (moved) onDragDelta(dx, dy)
                    lastX = event.rawX
                    lastY = event.rawY
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) onClicked()
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
    }
}
