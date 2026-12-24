package com.aivision.terminal.v5

import kotlin.math.abs

object SignalEngine {

    enum class Kind { STRONG_BUY, BUY, WAIT, SELL, STRONG_SELL }

    data class Signal(
        val kind: Kind,
        val score: Int,
        val reason: String?
    ) {
        fun textArabic(): String = when (kind) {
            Kind.STRONG_BUY -> "شراء قوي · STRONG BUY"
            Kind.BUY -> "شراء · BUY"
            Kind.WAIT -> "انتظار · WAIT"
            Kind.SELL -> "بيع · SELL"
            Kind.STRONG_SELL -> "بيع قوي · STRONG SELL"
        }

        fun spokenText(): String = when (kind) {
            Kind.STRONG_BUY -> "شراء قوي بثقة $score بالمئة"
            Kind.BUY -> "شراء بثقة $score بالمئة"
            Kind.STRONG_SELL -> "بيع قوي بثقة $score بالمئة"
            Kind.SELL -> "بيع بثقة $score بالمئة"
            Kind.WAIT -> ""
        }
    }

    fun evaluate(a: AnalysisResult): Signal {
        if (a.candleCount == 0) {
            return Signal(Kind.WAIT, 30, a.pattern)
        }

        val diff = a.buyPct - 50
        var score = (50.0 + diff * 0.55 + a.slopePct * 0.25).toInt().coerceIn(5, 95)
        var kind = when {
            score >= 62 -> Kind.BUY
            score <= 38 -> Kind.SELL
            else -> Kind.WAIT
        }
        var reason: String? = null

        // 1) عدد الشموع قليل
        if (a.candleCount < 12) {
            kind = Kind.WAIT
            score = score.coerceAtMost(50)
            reason = "عدد الشموع قليل (${a.candleCount}) — وسّع منطقة المعايرة"
        }

        // 2) لا تشترِ في القمة
        if (kind == Kind.BUY && a.positionPct >= 85) {
            kind = Kind.WAIT
            score = score.coerceAtMost(50)
            reason = "تحذير: السعر عند قمة/مقاومة (${a.positionPct}%) — لا تشترِ في القمة"
        }

        // 3) لا تبع في القاع
        if (kind == Kind.SELL && a.positionPct <= 15) {
            kind = Kind.WAIT
            score = score.coerceAtMost(50)
            reason = "تحذير: السعر عند قاع/دعم (${100 - a.positionPct}%) — لا تبع في القاع"
        }

        // 4) توازن الشراء والبيع
        if (abs(diff) < 8 && kind != Kind.WAIT) {
            kind = Kind.WAIT
            score = score.coerceAtMost(55)
            reason = "توازن بين الشراء (${a.buyPct}%) والبيع (${100 - a.buyPct}%) — لا أفضلية"
        }

        // 5) النمط يعارض الإشارة
        val bullishPattern = a.pattern.contains("شرائ") || a.pattern.contains("مطرقة")
        val bearishPattern = a.pattern.contains("بيعي") || a.pattern.contains("هابطة") || a.pattern.contains("نجمة")
        if (bullishPattern && kind == Kind.SELL) {
            score = (score - 25).coerceAtLeast(5)
            reason = "النمط (${a.pattern}) يعارض البيع"
            if (score < 60) kind = Kind.WAIT
        }
        if (bearishPattern && kind == Kind.BUY) {
            score = (score - 25).coerceAtLeast(5)
            reason = "النمط (${a.pattern}) يعارض الشراء"
            if (score < 60) kind = Kind.WAIT
        }

        // 6) دوجي/تردد
        if (a.pattern.contains("دوجي") && kind != Kind.WAIT) {
            kind = Kind.WAIT
            score = score.coerceAtMost(55)
            reason = "النمط دوجي/تردد — السوق غير حاسم"
        }

        // 7) ميل ضعيف
        if (abs(a.slopePct) < 5 && kind != Kind.WAIT) {
            kind = Kind.WAIT
            score = score.coerceAtMost(55)
            reason = "الميل ضعيف (${a.slopePct}%) — اتجاه غير واضح"
        }

        // 8) STRONG فقط عند الثقة العالية
        kind = when {
            kind == Kind.BUY && score >= 75 -> Kind.STRONG_BUY
            kind == Kind.SELL && score >= 75 -> Kind.STRONG_SELL
            else -> kind
        }

        return Signal(kind, score, reason)
    }
}
