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
    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? -> if (uri != null) analyzeUri(uri) }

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
    override fun onResume() { super.onResume(); if (::prefs.isInitialized) refreshUi() }
