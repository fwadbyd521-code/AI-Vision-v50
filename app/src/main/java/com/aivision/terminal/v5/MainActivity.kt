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
EOF2
