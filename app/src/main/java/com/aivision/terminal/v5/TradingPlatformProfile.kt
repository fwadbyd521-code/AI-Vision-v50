package com.aivision.terminal.v5

data class PlatformRoi(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun clamped(): PlatformRoi {
        val l = left.coerceIn(0f, 0.98f)
        val t = top.coerceIn(0f, 0.98f)
        val r = right.coerceIn(l + 0.02f, 1f)
        val b = bottom.coerceIn(t + 0.02f, 1f)
        return PlatformRoi(l, t, r, b)
    }

    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

data class TradingPlatformProfile(
    val id: String,
    val displayName: String,
    val defaultPortRoi: PlatformRoi,
    val defaultLandRoi: PlatformRoi
) {
    fun resolveRoi(isLandscape: Boolean, prefs: OverlayPreferences): PlatformRoi {
        prefs.getCustomRoi(id, isLandscape)?.let { return it }
        return if (isLandscape) defaultLandRoi else defaultPortRoi
    }
}

object TradingPlatforms {
    val ALL: List<TradingPlatformProfile> = listOf(
        TradingPlatformProfile("universal", "شامل", PlatformRoi(0.02f, 0.15f, 0.95f, 0.75f), PlatformRoi(0.15f, 0.10f, 0.95f, 0.85f)),
        TradingPlatformProfile("pocket_option", "Pocket Option", PlatformRoi(0.12f, 0.18f, 0.95f, 0.74f), PlatformRoi(0.18f, 0.10f, 0.95f, 0.80f)),
        TradingPlatformProfile("quotex", "Quotex", PlatformRoi(0.03f, 0.14f, 0.93f, 0.78f), PlatformRoi(0.12f, 0.08f, 0.95f, 0.84f)),
        TradingPlatformProfile("olymp_trade", "Olymp Trade", PlatformRoi(0.05f, 0.16f, 0.94f, 0.76f), PlatformRoi(0.14f, 0.10f, 0.95f, 0.84f)),
        TradingPlatformProfile("tradingview", "TradingView", PlatformRoi(0.02f, 0.12f, 0.96f, 0.88f), PlatformRoi(0.10f, 0.08f, 0.96f, 0.90f)),
        TradingPlatformProfile("mt5", "MetaTrader 5", PlatformRoi(0.05f, 0.15f, 0.92f, 0.80f), PlatformRoi(0.12f, 0.08f, 0.94f, 0.86f)),
        TradingPlatformProfile("mt4", "MetaTrader 4", PlatformRoi(0.05f, 0.15f, 0.92f, 0.80f), PlatformRoi(0.12f, 0.08f, 0.94f, 0.86f)),
        TradingPlatformProfile("binance", "Binance", PlatformRoi(0.03f, 0.28f, 0.95f, 0.78f), PlatformRoi(0.10f, 0.18f, 0.95f, 0.85f)),
        TradingPlatformProfile("bybit", "Bybit", PlatformRoi(0.03f, 0.28f, 0.95f, 0.78f), PlatformRoi(0.10f, 0.18f, 0.95f, 0.85f)),
        TradingPlatformProfile("okx", "OKX", PlatformRoi(0.03f, 0.26f, 0.95f, 0.78f), PlatformRoi(0.10f, 0.16f, 0.95f, 0.85f)),
        TradingPlatformProfile("exness", "Exness", PlatformRoi(0.05f, 0.15f, 0.92f, 0.80f), PlatformRoi(0.12f, 0.08f, 0.94f, 0.86f))
    )

    fun byId(id: String): TradingPlatformProfile = ALL.firstOrNull { it.id == id } ?: ALL.first()

    fun nextAfter(id: String): TradingPlatformProfile {
        val idx = ALL.indexOfFirst { it.id == id }
        if (idx < 0) return ALL.first()
        return ALL[(idx + 1) % ALL.size]
    }
}
