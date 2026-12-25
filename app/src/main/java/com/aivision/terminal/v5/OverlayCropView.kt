package com.aivision.terminal.v5

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class OverlayCropView(
    c: Context,
    private val init: PlatformRoi,
    private val onOk: (PlatformRoi) -> Unit,
    private val onNo: () -> Unit
) : View(c) {
    private val d = resources.displayMetrics.density
    private val r = RectF()
    private var inited = false
    private val dim = Paint().apply { color = 0xB4000000.toInt() }
    private val bdr = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2.5f * d; color = Color.parseColor("#3B82F6")
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3B82F6") }
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 16f * d; color = Color.WHITE; textAlign = Paint.Align.CENTER; isFakeBoldText = true
    }
    private val btnOk = RectF()
    private val btnNo = RectF()
    private val hr = 20f * d
    private val minS = 80f * d
    private var mode = 0
    private var ox = 0f
    private var oy = 0f
    private var pBtn = 0

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        if (w <= 0 || h <= 0) return
        if (!inited) {
            r.set(init.left * w, init.top * h, init.right * w, init.bottom * h)
            if (r.width() < minS) r.right = (r.left + minS).coerceAtMost(w.toFloat())
            if (r.height() < minS) r.bottom = (r.top + minS).coerceAtMost(h.toFloat())
            inited = true
        }
        val m = 16f * d; val bh = 52f * d; val bw = 140f * d; val by = h - m - bh
        btnNo.set(m, by, m + bw, by + bh)
        btnOk.set(w - m - bw, by, w - m, by + bh)
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        c.drawRect(0f, 0f, w, r.top, dim)
        c.drawRect(0f, r.bottom, w, h, dim)
        c.drawRect(0f, r.top, r.left, r.bottom, dim)
        c.drawRect(r.right, r.top, w, r.bottom, dim)
        c.drawRect(r, bdr)
        c.drawCircle(r.left, r.top, 7f * d, dot)
        c.drawCircle(r.right, r.top, 7f * d, dot)
        c.drawCircle(r.left, r.bottom, 7f * d, dot)
        c.drawCircle(r.right, r.bottom, 7f * d, dot)
        bg.color = Color.parseColor("#EF4444")
        c.drawRoundRect(btnNo, 14f * d, 14f * d, bg)
        c.drawText("إلغاء", btnNo.centerX(), btnNo.centerY() + 5f * d, txt)
        bg.color = Color.parseColor("#22C55E")
        c.drawRoundRect(btnOk, 14f * d, 14f * d, bg)
        c.drawText("حفظ", btnOk.centerX(), btnOk.centerY() + 5f * d, txt)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val w = width.toFloat(); val h = height.toFloat()
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pBtn = if (btnOk.contains(e.x, e.y)) 1 else if (btnNo.contains(e.x, e.y)) 2 else 0
                if (pBtn != 0) return true
                val nr = hr * 1.5f
                mode = when {
                    near(e.x, e.y, r.left, r.top, nr) -> 2
                    near(e.x, e.y, r.right, r.top, nr) -> 3
                    near(e.x, e.y, r.left, r.bottom, nr) -> 4
                    near(e.x, e.y, r.right, r.bottom, nr) -> 5
                    r.contains(e.x, e.y) -> 1
                    else -> 0
                }
                if (mode == 1) { ox = e.x - r.left; oy = e.y - r.top }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (pBtn != 0) return true
                when (mode) {
                    1 -> r.offsetTo((e.x - ox).coerceIn(0f, max(0f, w - r.width())), (e.y - oy).coerceIn(0f, max(0f, h - r.height())))
                    2 -> { r.left = cl(e.x, 0f, r.right - minS); r.top = cl(e.y, 0f, r.bottom - minS) }
                    3 -> { r.right = cl(e.x, r.left + minS, w); r.top = cl(e.y, 0f, r.bottom - minS) }
                    4 -> { r.left = cl(e.x, 0f, r.right - minS); r.bottom = cl(e.y, r.top + minS, h) }
                    5 -> { r.right = cl(e.x, r.left + minS, w); r.bottom = cl(e.y, r.top + minS, h) }
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (pBtn != 0) {
                    val b = if (pBtn == 1) btnOk else btnNo
                    if (b.contains(e.x, e.y)) { if (pBtn == 1) ok() else onNo() }
                    pBtn = 0
                    return true
                }
                mode = 0
                return true
            }
        }
        return super.onTouchEvent(e)
    }
    private fun near(x: Float, y: Float, tx: Float, ty: Float, rad: Float) = abs(x - tx) <= rad && abs(y - ty) <= rad
    private fun cl(v: Float, a: Float, b: Float) = v.coerceIn(min(a, b), max(a, b))
    private fun ok() {
        val w = max(1f, width.toFloat()); val h = max(1f, height.toFloat())
        onOk(PlatformRoi(r.left / w, r.top / h, r.right / w, r.bottom / h).clamped())
    }
}
