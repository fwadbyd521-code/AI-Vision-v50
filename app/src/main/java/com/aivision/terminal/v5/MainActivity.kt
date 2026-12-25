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

class MainActivity : AppCompatActivity() {
    private lateinit var prefs: OverlayPreferences
    private lateinit var tvPlatform: TextView
    private lateinit var tvRoi: TextView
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
        tvRoi = findViewById(R.id.tvRoiInfo)
        tvResult = findViewById(R.id.tvResult)

        findViewById<Button>(R.id.btnSwitchPlatform).setOnClickListener {
            val next = TradingPlatforms.nextAfter(prefs.selectedPlatformId)
            prefs.selectedPlatformId = next.id
            refreshUi()
        }
        findViewById<Button>(R.id.btnCalibrate).setOnClickListener { startCalibration() }
        findViewById<Button>(R.id.btnPickImage).setOnClickListener { pickImage.launch("image/*") }
        refreshUi()
    }

    override fun onResume() {
        super.onResume()
        if (::prefs.isInitialized) refreshUi()
    }

    private fun refreshUi() {
        val p = TradingPlatforms.byId(prefs.selectedPlatformId)
        tvPlatform.text = "المنصة: ${p.displayName}"
        val perm = if (canOverlay()) "مفعّلة" else "غير مفعّلة"
        val port = p.resolveRoi(false, prefs)
        tvRoi.text = "النافذة العائمة: $perm\nROI: ${"%.2f".format(port.left)}, ${"%.2f".format(port.top)}, ${"%.2f".format(port.right)}, ${"%.2f".format(port.bottom)}"
    }

    private fun canOverlay() = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)

    private fun startCalibration() {
        if (!canOverlay()) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        if (cropView != null) return
        val platform = TradingPlatforms.byId(prefs.selectedPlatformId)
        val isLand = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val current = platform.resolveRoi(isLand, prefs)

        val view = OverlayCropView(
            this,
            current,
            { roi ->
                prefs.saveCustomRoi(platform.id, isLand, roi)
                removeCrop()
                refreshUi()
                Toast.makeText(this, "تم حفظ المنطقة", Toast.LENGTH_SHORT).show()
            },
            { removeCrop() }
        )
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }
        runCatching { wm.addView(view, lp); cropView = view }
    }

    private fun removeCrop() {
        val v = cropView ?: return
        runCatching { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(v) }
        cropView = null
    }

    override fun onDestroy() {
        removeCrop()
        super.onDestroy()
    }

    private fun analyzeUri(uri: Uri) {
        try {
            val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            if (bmp == null) { tvResult.text = "تعذر قراءة الصورة"; return }
            val a = ChartAnalyzer.analyze(bmp)
            val s = SignalEngine.evaluate(a)
            tvResult.text = "الإشارة: ${s.textArabic()}\nالثقة: ${s.score}%\n" +
                (if (s.reason != null) "السبب: ${s.reason}\n\n" else "\n") +
                "الشموع: ${a.candleCount} (${a.bullishCandles}/${a.bearishCandles})\n" +
                "شراء/بيع: ${a.buyPct}% / ${100 - a.buyPct}%\n" +
                "الميل: ${a.slopePct}%\nموقع السعر: ${a.positionPct}%\n" +
                "النمط: ${a.pattern}\nالثيم: ${a.detectedTheme}"
        } catch (e: Exception) {
            tvResult.text = "خطأ: ${e.localizedMessage}"
        }
    }
}
