package com.aivision.terminal.v5

import android.content.Context

class OverlayPreferences(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("aivision_v5_prefs", Context.MODE_PRIVATE)

    var selectedPlatformId: String
        get() = prefs.getString(KEY_PLATFORM, TradingPlatforms.ALL.first().id)
            ?: TradingPlatforms.ALL.first().id
        set(value) = prefs.edit().putString(KEY_PLATFORM, value).apply()

    var ttsEnabled: Boolean
        get() = prefs.getBoolean(KEY_TTS, true)
        set(value) = prefs.edit().putBoolean(KEY_TTS, value).apply()

    var hudOpacity: Float
        get() = prefs.getFloat(KEY_OPACITY, 0.96f).coerceIn(0.45f, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_OPACITY, value.coerceIn(0.45f, 1.0f)).apply()

    var autoScanIntervalMs: Long
        get() = prefs.getLong(KEY_INTERVAL, 4000L).coerceIn(1500L, 10000L)
        set(value) = prefs.edit().putLong(KEY_INTERVAL, value.coerceIn(1500L, 10000L)).apply()

    fun savePosition(isLandscape: Boolean, x: Int, y: Int) {
        val suffix = if (isLandscape) "land" else "port"
        prefs.edit().putInt("hud_x_$suffix", x).putInt("hud_y_$suffix", y).apply()
    }

    fun getPosition(isLandscape: Boolean, defaultX: Int, defaultY: Int): Pair<Int, Int> {
        val suffix = if (isLandscape) "land" else "port"
        val x = prefs.getInt("hud_x_$suffix", defaultX)
        val y = prefs.getInt("hud_y_$suffix", defaultY)
        return x to y
    }

    fun saveCustomRoi(platformId: String, isLandscape: Boolean, roi: PlatformRoi) {
        val suffix = if (isLandscape) "land" else "port"
        val c = roi.clamped()
        prefs.edit()
            .putFloat("roi_${platformId}_${suffix}_l", c.left)
            .putFloat("roi_${platformId}_${suffix}_t", c.top)
            .putFloat("roi_${platformId}_${suffix}_r", c.right)
            .putFloat("roi_${platformId}_${suffix}_b", c.bottom)
            .apply()
    }

    fun getCustomRoi(platformId: String, isLandscape: Boolean): PlatformRoi? {
        val suffix = if (isLandscape) "land" else "port"
        val kL = "roi_${platformId}_${suffix}_l"
        if (!prefs.contains(kL)) return null
        val l = prefs.getFloat(kL, 0f)
        val t = prefs.getFloat("roi_${platformId}_${suffix}_t", 0f)
        val r = prefs.getFloat("roi_${platformId}_${suffix}_r", 1f)
        val b = prefs.getFloat("roi_${platformId}_${suffix}_b", 1f)
        return PlatformRoi(l, t, r, b).clamped()
    }

    fun clearCustomRoi(platformId: String, isLandscape: Boolean) {
        val suffix = if (isLandscape) "land" else "port"
        prefs.edit()
            .remove("roi_${platformId}_${suffix}_l")
            .remove("roi_${platformId}_${suffix}_t")
            .remove("roi_${platformId}_${suffix}_r")
            .remove("roi_${platformId}_${suffix}_b")
            .apply()
    }

    private companion object {
        const val KEY_PLATFORM = "selected_platform_id"
        const val KEY_TTS = "tts_enabled"
        const val KEY_OPACITY = "hud_opacity"
        const val KEY_INTERVAL = "auto_scan_interval_ms"
    }
}
EOFcat > app/src/main/java/com/aivision/terminal/v5/OverlayCropView.kt << 'EOF1'
package com.aivision.terminal.v5

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

class OverlayCropView(
    context: Context,
    private val initialNormalized: PlatformRoi,
    private val onConfirm: (PlatformRoi) -> Unit,
    private val onCancel: () -> Unit
) : View(context) {

    private val density = resources.displayMetrics.density
    private val rect = RectF()
    private var initialized = false

    private val dimPaint = Paint().apply { color = 0xB4000000.toInt(); style = Paint.Style.FILL }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
        color = Color.parseColor("#3B82F6")
    }
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#3B82F6")
    }
    private val btnBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val btnTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 16f * density
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 13f * density
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
    }

    private val handleRadius = 20f * density
    private val minSize = 90f * density
    private val saveBtn = RectF()
    private val cancelBtn = RectF()

    private enum class Mode { NONE, MOVE, TL, TR, BL, BR }
    private var mode = Mode.NONE
    private var offX = 0f
    private var offY = 0f
    private var pendingBtn = 0

    init { setBackgroundColor(Color.TRANSPARENT) }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        if (!initialized) {
            rect.set(
                initialNormalized.left * w,
                initialNormalized.top * h,
                initialNormalized.right * w,
                initialNormalized.bottom * h
            )
            if (rect.width() < minSize) rect.right = (rect.left + minSize).coerceAtMost(w.toFloat())
            if (rect.height() < minSize) rect.bottom = (rect.top + minSize).coerceAtMost(h.toFloat())
            initialized = true
        }
        val btnH = 52f * density
        val btnW = 150f * density
        val margin = 16f * density
        val bottomY = h - margin - btnH
        cancelBtn.set(margin, bottomY, margin + btnW, bottomY + btnH)
        saveBtn.set(w - margin - btnW, bottomY, w - margin, bottomY + btnH)
    }
EOF1cat >> app/src/main/java/com/aivision/terminal/v5/OverlayCropView.kt << 'EOF2'

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        canvas.drawRect(0f, 0f, w, rect.top, dimPaint)
        canvas.drawRect(0f, rect.bottom, w, h, dimPaint)
        canvas.drawRect(0f, rect.top, rect.left, rect.bottom, dimPaint)
        canvas.drawRect(rect.right, rect.top, w, rect.bottom, dimPaint)

        canvas.drawRect(rect, borderPaint)

        canvas.drawCircle(rect.left, rect.top, 7f * density, handlePaint)
        canvas.drawCircle(rect.right, rect.top, 7f * density, handlePaint)
        canvas.drawCircle(rect.left, rect.bottom, 7f * density, handlePaint)
        canvas.drawCircle(rect.right, rect.bottom, 7f * density, handlePaint)

        val hint = "اسحب المستطيل فوق الشموع فقط ثم اضغط حفظ"
        val hintY = if (rect.top > 70f * density) rect.top - 14f * density else rect.top + 26f * density
        canvas.drawText(hint, w / 2f, hintY, hintPaint)

        btnBgPaint.color = Color.parseColor("#EF4444")
        canvas.drawRoundRect(cancelBtn, 14f * density, 14f * density, btnBgPaint)
        canvas.drawText("إلغاء", cancelBtn.centerX(), cancelBtn.centerY() + 5f * density, btnTextPaint)

        btnBgPaint.color = Color.parseColor("#22C55E")
        canvas.drawRoundRect(saveBtn, 14f * density, 14f * density, btnBgPaint)
        canvas.drawText("حفظ", saveBtn.centerX(), saveBtn.centerY() + 5f * density, btnTextPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val w = width.toFloat()
        val h = height.toFloat()
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pendingBtn = 0
                if (saveBtn.contains(event.x, event.y)) { pendingBtn = 1; return true }
                if (cancelBtn.contains(event.x, event.y)) { pendingBtn = 2; return true }

                val nr = handleRadius * 1.5f
                mode = when {
                    isNearPoint(event.x, event.y, rect.left, rect.top, nr) -> Mode.TL
                    isNearPoint(event.x, event.y, rect.right, rect.top, nr) -> Mode.TR
                    isNearPoint(event.x, event.y, rect.left, rect.bottom, nr) -> Mode.BL
                    isNearPoint(event.x, event.y, rect.right, rect.bottom, nr) -> Mode.BR
                    rect.contains(event.x, event.y) -> Mode.MOVE
                    else -> Mode.NONE
                }
                if (mode == Mode.MOVE) {
                    offX = event.x - rect.left
                    offY = event.y - rect.top
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (pendingBtn != 0) {
                    val b = if (pendingBtn == 1) saveBtn else cancelBtn
                    if (!b.contains(event.x, event.y)) pendingBtn = 0
                    return true
                }
                when (mode) {
                    Mode.MOVE -> {
                        val nl = (event.x - offX).coerceIn(0f, (w - rect.width()).coerceAtLeast(0f))
                        val nt = (event.y - offY).coerceIn(0f, (h - rect.height()).coerceAtLeast(0f))
                        rect.offsetTo(nl, nt)
                    }
                    Mode.TL -> {
                        rect.left = clampValue(event.x, 0f, rect.right - minSize)
                        rect.top = clampValue(event.y, 0f, rect.bottom - minSize)
                    }
                    Mode.TR -> {
                        rect.right = clampValue(event.x, rect.left + minSize, w)
                        rect.top = clampValue(event.y, 0f, rect.bottom - minSize)
                    }
                    Mode.BL -> {
                        rect.left = clampValue(event.x, 0f, rect.right - minSize)
                        rect.bottom = clampValue(event.y, rect.top + minSize, h)
                    }
                    Mode.BR -> {
                        rect.right = clampValue(event.x, rect.left + minSize, w)
                        rect.bottom = clampValue(event.y, rect.top + minSize, h)
                    }
                    Mode.NONE -> {}
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (pendingBtn != 0) {
                    val b = if (pendingBtn == 1) saveBtn else cancelBtn
                    if (b.contains(event.x, event.y)) {
                        if (pendingBtn == 1) confirm() else onCancel()
                    }
                    pendingBtn = 0
                    return true
                }
                mode = Mode.NONE
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun isNearPoint(x: Float, y: Float, tx: Float, ty: Float, r: Float): Boolean =
        kotlin.math.abs(x - tx) <= r && kotlin.math.abs(y - ty) 
