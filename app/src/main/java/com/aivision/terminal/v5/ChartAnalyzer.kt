package com.aivision.terminal.v5

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object ChartAnalyzer {
    fun analyze(source: Bitmap): AnalysisResult {
        if (source.width < 24 || source.height < 24) return AnalysisResult.empty("الصورة صغيرة جداً")
        val bmp = if (max(source.width, source.height) > 900) {
            val s = 900f / max(source.width, source.height)
            Bitmap.createScaledBitmap(source, max(24, (source.width * s).roundToInt()), max(24, (source.height * s).roundToInt()), true)
        } else source

        val w = bmp.width; val h = bmp.height
        val px = IntArray(w * h); bmp.getPixels(px, 0, w, 0, 0, w, h)
        val mask = Array(h) { ByteArray(w) }
        var dark = 0; var light = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val p = px[y * w + x]
                val r = (p shr 16) and 0xFF; val g = (p shr 8) and 0xFF; val b = p and 0xFF
                if (g > 95 && g > r + 25 && g > b + 10) mask[y][x] = 1
                else if (r > 120 && r > g + 35 && r > b + 20) mask[y][x] = 2
                else if ((0.299 * r + 0.587 * g + 0.114 * b) < 120) dark++ else light++
            }
        }
        val cols = IntArray(w)
        for (y in 0 until h) for (x in 0 until w) if (mask[y][x].toInt() != 0) cols[x]++

        val candles = ArrayList<Candle>()
        var i = 0
        while (i < w) {
            if (cols[i] == 0) { i++; continue }
            val start = i; var end = i
            while (i < w && cols[i] > 0) { end = i; i++ }
            val cw = end - start + 1
            if (cw < 2 || cw > (w * 0.35f).toInt()) continue
            var minY = h; var maxY = -1; val rowW = IntArray(h)
            for (yy in 0 until h) {
                var cnt = 0
                for (xx in start..end) if (mask[yy][xx].toInt() != 0) cnt++
                rowW[yy] = cnt
                if (cnt > 0) { if (yy < minY) minY = yy; if (yy > maxY) maxY = yy }
            }
            if (maxY - minY < 3) continue
            val th = max(1, cw / 2); var bt = -1; var bb = -1
            for (yy in minY..maxY) if (rowW[yy] >= th) { if (bt == -1) bt = yy; bb = yy }
            if (bt == -1) { bt = minY; bb = maxY }
            var gr = 0; var rd = 0
            for (yy in minY..maxY) for (xx in start..end) {
                when (mask[yy][xx].toInt()) { 1 -> gr++; 2 -> rd++ }
            }
            if (gr + rd < 6) continue
            candles.add(Candle(start, end, minY, maxY, bt, bb, gr >= rd, gr, rd))
        }
        if (candles.isEmpty()) return AnalysisResult.empty("لم يتم العثور على شموع — استخدم صورة شارت مقصوصة")
        val n = candles.size
        var bull = 0; var bear = 0; var gt = 0; var rt = 0
        for (c in candles) { if (c.isBull) bull++ else bear++; gt += c.green; rt += c.red }
        val buyPct = (100f * gt / max(1, gt + rt)).roundToInt().coerceIn(1, 99)
        val supY = candles.maxOf { it.lowY }; val resY = candles.minOf { it.highY }
        val range = max(1, supY - resY)
        val last = candles.last()
        val lastCloseY = if (last.isBull) last.bodyTop else last.bodyBottom
        val pos = ((supY - lastCloseY) * 100f / range).roundToInt().coerceIn(0, 100)

        var sx = 0.0; var sy = 0.0; var sxy = 0.0; var sxx = 0.0
        candles.forEachIndexed { idx, c ->
            val cy = if (c.isBull) c.bodyTop else c.bodyBottom
            val v = ((supY - cy) / range.toFloat()).coerceIn(0f, 1f).toDouble()
            sx += idx; sy += v; sxy += idx * v; sxx += idx * idx.toDouble()
        }
        val den = n * sxx - sx * sx
        val slope = if (abs(den) > 1e-6) (n * sxy - sx * sy) / den else 0.0
        val slopePct = (slope * (n - 1) * 100.0).roundToInt().coerceIn(-100, 100)

        val peaks = ArrayList<NormPoint>(); val troughs = ArrayList<NormPoint>()
        for (k in 1 until n - 1) {
            val a = candles[k - 1]; val b = candles[k]; val c = candles[k + 1]
            val cx = ((b.x0 + b.x1) / 2f) / w
            if (b.highY <= a.highY && b.highY <= c.highY) peaks.add(NormPoint(cx, b.highY.toFloat() / h))
            if (b.lowY >= a.lowY && b.lowY >= c.lowY) troughs.add(NormPoint(cx, b.lowY.toFloat() / h))
        }
        val pattern = detectPattern(candles)
        return AnalysisResult(n, bull, bear, buyPct, slopePct, pos, pattern, if (dark >= light) "داكن" else "فاتح", supY.toFloat() / h, resY.toFloat() / h, peaks.takeLast(10), troughs.takeLast(10))
    }

    private fun detectPattern(candles: List<Candle>): String {
        if (candles.size < 2) return "غير محدد"
        val last = candles.last(); val prev = candles[candles.size - 2]
        val body = abs(last.bodyBottom - last.bodyTop).coerceAtLeast(1)
        val rng = (last.lowY - last.highY).coerceAtLeast(1)
        val up = last.bodyTop - last.highY; val low = last.lowY - last.bodyBottom
        val pBody = abs(prev.bodyBottom - prev.bodyTop).coerceAtLeast(1)
        if (body <= max(2, (rng * 0.15f).toInt())) return "دوجي / تردد"
        if (low >= body * 2 && up <= body) return "مطرقة شرائية"
        if (up >= body * 2 && low <= body) return "نجمة هابطة"
        val engulf = last.bodyTop <= prev.bodyTop && last.bodyBottom >= prev.bodyBottom && body > pBody
        if (engulf && last.isBull && !prev.isBull) return "ابتلاع شرائي"
        if (engulf && !last.isBull && prev.isBull) return "ابتلاع بيعي"
        return "استمرار طبيعي"
    }
}
