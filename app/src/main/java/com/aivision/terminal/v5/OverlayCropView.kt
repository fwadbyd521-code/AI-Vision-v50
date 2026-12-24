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
        kotlin.math.abs(x - tx) <= r && kotlin.math.abs(y - ty) cat > app/src/main/res/layout/activity_main.xml << 'EOF'
<?xml version="1.0" encoding="utf-8"?>
<ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="#0B0F17"
    android:padding="16dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical">

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="AI Vision Terminal v5.2"
            android:textColor="#FFFFFF"
            android:textSize="20sp"
            android:textStyle="bold"
            android:gravity="center"
            android:layout_marginBottom="12dp" />

        <TextView
            android:id="@+id/tvPlatform"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="المنصة: —"
            android:textColor="#93C5FD"
            android:textSize="16sp"
            android:textStyle="bold"
            android:layout_marginBottom="8dp" />

        <Button
            android:id="@+id/btnSwitchPlatform"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="تبديل المنصة" />

        <Button
            android:id="@+id/btnCalibrate"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="8dp"
            android:text="معايرة المنطقة فوق التطبيقات" />

        <TextView
            android:id="@+id/tvRoiInfo"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="10dp"
            android:text="ROI: —"
            android:textColor="#CBD5E1"
            android:textSize="13sp"
            android:lineSpacingExtra="4dp" />

        <View
            android:layout_width="match_parent"
            android:layout_height="1dp"
            android:background="#1E293B"
            android:layout_marginTop="14dp"
            android:layout_marginBottom="14dp" />

        <Button
            android:id="@+id/btnPickImage"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="اختيار صورة شارت للتحليل" />

        <TextView
            android:id="@+id/tvResult"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="14dp"
            android:text="لم يتم اختيار صورة بعد"
            android:textColor="#E2E8F0"
            android:textSize="15sp"
            android:lineSpacingExtra="6dp" />
    </LinearLayout>
</ScrollView>
EOFcat > app/src/main/java/com/aivision/terminal/v5/MainActivity.kt << 'EOF1'
package com.aivision.terminal.v5

import android.content.Intent
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: OverlayPreferences
    private lateinit var tvPlatform: TextView
    private lateinit var tvRoiInfo: TextView
    private lateinit var tvResult: TextView
    private var cropView: OverlayCropView? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) analyzeUri(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = OverlayPreferences(this)
        tvPlatform = findViewById(R.id.tvPlatform)
        tvRoiInfo = findViewById(R.id.tvRoiInfo)
        tvResult = findViewById(R.id.tvResult)

        findViewById<Button>(R.id.btnSwitchPlatform).setOnClickListener {
            val next = TradingPlatforms.nextAfter(prefs.selectedPlatformId)
            prefs.selectedPlatformId = next.id
            refreshPlatformUi()
        }
        findViewById<Button>(R.id.btnCalibrate).setOnClickListener { startCalibration() }
        findViewById<Button>(R.id.btnPickImage).setOnClickListener { pickImage.launch("image/*") }

        refreshPlatformUi()
    }

    override fun onResume() {
        super.onResume()
        refreshPlatformUi()
    }

    private fun refreshPlatformUi() {
        if (!::prefs.isInitialized) return
        val p = TradingPlatforms.byId(prefs.selectedPlatformId)
        tvPlatform.text = "المنصة: ${p.displayName} (${p.id})"
        val port = p.resolveRoi(false, prefs)
        val land = p.resolveRoi(true, prefs)
        val perm = if (canDrawOverlays()) "مفعّلة ✅" else "غير مفعّلة ❌"
        tvRoiInfo.text = "صلاحية النافذة العائمة: $perm\n" +
            "ROI عمودي: [${fmt(port.left)}, ${fmt(port.top)}, ${fmt(port.right)}, ${fmt(port.bottom)}]\n" +
            "ROI أفقي: [${fmt(land.left)}, ${fmt(land.top)}, ${fmt(land.right)}, ${fmt(land.bottom)}]"
    }

    private fun fmt(v: Float): String = String.format(Locale.US, "%.2f", v)

    private fun canDrawOverlays(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.canDrawOverlays(this) else true
    }
EOF1cat >> app/src/main/java/com/aivision/terminal/v5/MainActivity.kt << 'EOF2'

    private fun startCalibration() {
        if (!canDrawOverlays()) {
            Toast.makeText(this, "امنح صلاحية «العرض فوق التطبيقات» أولاً", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        if (cropView != null) return

        val platform = TradingPlatforms.byId(prefs.selectedPlatformId)
        val isLand = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val current = platform.resolveRoi(isLand, prefs)

        val view = OverlayCropView(
            context = this,
            initialNormalized = current,
            onConfirm = { roi ->
                prefs.saveCustomRoi(platform.id, isLand, roi)
                removeCropOverlay()
                Toast.makeText(this, "تم حفظ منطقة ${platform.displayName}", Toast.LENGTH_SHORT).show()
                refreshPlatformUi()
            },
            onCancel = { removeCropOverlay() }
        )

        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }

        try {
            wm.addView(view, lp)
            cropView = view
            Toast.makeText(this, "انتقل إلى تطبيق التداول وحدد منطقة الشموع", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "تعذر بدء المعايرة: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun removeCropOverlay() {
        val v = cropView ?: return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        runCatching { wm.removeView(v) }
        cropView = null
    }

    override fun onDestroy() {
        removeCropOverlay()
        super.onDestroy()
    }

    private fun analyzeUri(uri: Uri) {
        try {
            val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            if (bmp == null) { tvResult.text = "تعذر قراءة الصورة"; return }
            val analysis = ChartAnalyzer.analyze(bmp)
            val signal = SignalEngine.evaluate(analysis)
            val sb = StringBuilder()
            sb.append("الإشارة: ").append(signal.textArabic()).append("\n")
            sb.append("الثقة: ").append(signal.score).append("%\n")
            if (!signal.reason.isNullOrBlank()) sb.append("السبب: ").append(signal.reason).append("\n")
            sb.append("\nعدد الشموع: ").append(analysis.candleCount).append("\n")
            sb.append("صاعدة/هابطة: ").append(analysis.bullishCandles).append(" / ").append(analysis.bearishCandles).append("\n")
            sb.append("شراء/بيع: ").append(analysis.buyPct).append("% / ").append(100 - analysis.buyPct).append("%\n")
            sb.append("الميل: ").append(analysis.slopePct).append("%\n")
            sb.append("موقع السعر: ").append(analysis.positionPct).append("%\n")
            sb.append("النمط: ").append(analysis.pattern).append("\n")
            sb.append("الثيم: ").append(analysis.detectedTheme).append("\n")
            sb.append("قمم: ").append(analysis.peaks.size).append(" | قيعان: ").append(analysis.troughs.size)
            tvResult.text = sb.toString()
        } catch (e: Exception) {
            tvResult.text = "خطأ: ${e.localizedMessage}"
        }
    }
}
