package com.aivision.terminal.v5

data class NormPoint(val x: Float, val y: Float)

data class Candle(
    val x0: Int,
    val x1: Int,
    val highY: Int,
    val lowY: Int,
    val bodyTop: Int,
    val bodyBottom: Int,
    val isBull: Boolean,
    val green: Int,
    val red: Int
)

data class AnalysisResult(
    val candleCount: Int,
    val bullishCandles: Int,
    val bearishCandles: Int,
    val buyPct: Int,
    val slopePct: Int,
    val positionPct: Int,
    val pattern: String,
    val detectedTheme: String,
    val supportNormY: Float?,
    val resistanceNormY: Float?,
    val peaks: List<NormPoint>,
    val troughs: List<NormPoint>
) {
    companion object {
        fun empty(reason: String): AnalysisResult = AnalysisResult(
            candleCount = 0,
            bullishCandles = 0,
            bearishCandles = 0,
            buyPct = 50,
            slopePct = 0,
            positionPct = 50,
            pattern = reason,
            detectedTheme = "—",
            supportNormY = null,
            resistanceNormY = null,
            peaks = emptyList(),
            troughs = emptyList()
        )
    }
}
