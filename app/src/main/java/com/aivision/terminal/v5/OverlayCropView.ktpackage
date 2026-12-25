package com.aivision.terminal.v5

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class OverlayCropView(
    context: Context,
    private val initialRoi: PlatformRoi,
    private val onConfirm: (PlatformRoi) -> Unit,
    private val onCancel: () -> Unit
) : View(context) {

    private val density = resources.displayMetrics.density
    private val rect = RectF()
    private var initialized = false

    private val dimPaint = Paint().apply {
        color = 0xB4000000.toInt()
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
        color = Color.parseColor("#3B82F6")
    }
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#3B82F6")
    }
    private val btnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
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
    private var touchOffsetX = 0f
    private var touchOffsetY = 0f
    private var pendingButton = 0

    init {
        setBackgroundColor(Color.TRANSPARENT)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        if (!initialized) {
            rect.set(
                initialRoi.left * w,
                initialRoi.top * h,
                initialRoi.right * w,
                initialRoi.bottom * h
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

        val hintY = if (rect.top > 70f * density) rect.top - 14f * density else rect.top + 26f * density
        canvas.drawText("اسحب المستطيل فوق الشموع فقط ثم اضغط حفظ", w / 2f, hintY, hintPaint)

        btnPaint.color = Color.parseColor("#EF4444")
        canvas.drawRoundRect(cancelBtn, 14f * density, 14f * density, btnPaint)
        canvas.drawText("إلغاء", cancelBtn.centerX(), cancelBtn.centerY() + 5f * density, btnTextPaint)

        btnPaint.color = Color.parseColor("#22C55E")
        canvas.drawRoundRect(saveBtn, 14f * density, 14f * density, btnPaint)
        canvas.drawText("حفظ", saveBtn.centerX(), saveBtn.centerY() + 5f * density, btnTextPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val w = width.toFloat()
        val h = height.toFloat()
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pendingButton = 0
                if (saveBtn.contains(event.x, event.y)) { pendingButton = 1; return true }
                if (cancelBtn.contains(event.x, event.y)) { pendingButton = 2; return true }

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
                    touchOffsetX = event.x - rect.left
                    touchOffsetY = event.y - rect.top
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (pendingButton != 0) {
                    val b = if (pendingButton == 1) saveBtn else cancelBtn
                    if (!b.contains(event.x, event.y)) pendingButton = 0
                    return true
                }
                when (mode) {
                    Mode.MOVE -> {
                        val nl = (event.x - touchOffsetX).coerceIn(0f, (w - rect.width()).coerceAtLeast(0f))
                        val nt = (event.y - touchOffsetY).coerceIn(0f, (h - rect.height()).coerceAtLeast(0f))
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
                if (pendingButton != 0) {
                    val b = if (pendingButton == 1) saveBtn else cancelBtn
                    if (b.contains(event.x, event.y)) {
                        if (pendingButton == 1) confirm() else onCancel()
                    }
                    pendingButton = 0
                    return true
                }
                mode = Mode.NONE
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun isNearPoint(x: Float, y: Float, tx: Float, ty: Float, r: Float): Boolean =
        abs(x - tx) <= r && abs(y - ty) <= r

    private fun clampValue(v: Float, lo: Float, hi: Float): Float {
        val a = min(lo, hi)
        val b = max(lo, hi)
        return v.coerceIn(a, b)
    }

    private fun confirm() {
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        val out = PlatformRoi(
            left = rect.left / w,
            top = rect.top / h,
            right = rect.right / w,
            bottom = rect.bottom / h
        ).clamped()
        onConfirm(out)
    }
}
