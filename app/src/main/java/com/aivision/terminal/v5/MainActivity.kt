package com.aivision.terminal.v5

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var tvResult: TextView
    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) analyzeUri(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        tvResult = findViewById(R.id.tvResult)
        findViewById<Button>(R.id.btnPickImage).setOnClickListener { pickImage.launch("image/*") }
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
