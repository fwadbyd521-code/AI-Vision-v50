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
