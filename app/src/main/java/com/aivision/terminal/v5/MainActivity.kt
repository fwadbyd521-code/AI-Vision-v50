package com.aivision.terminal.v5

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<TextView>(R.id.tvStatus).text =
            "AI Vision Terminal v5.0\nالمرحلة 1: الهيكل جاهز ✅"
    }
}
