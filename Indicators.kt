package com.phakiso.aitrader

import kotlin.math.abs
import kotlin.math.max

object Indicators {
    fun ema(values: List<Double>, period: Int): Double {
        if (values.isEmpty()) return 0.0
        val k = 2.0 / (period + 1.0)
        var result = values.take(period).average()
        for (value in values.drop(period)) result = value * k + result * (1 - k)
        return result
    }

    fun rsi(candles: List<Candle>, period: Int = 14): Double {
        if (candles.size <= period) return 50.0
        var gain = 0.0
        var loss = 0.0
        for (i in candles.size - period until candles.size) {
            val change = candles[i].close - candles[i - 1].close
            if (change > 0) gain += change else loss -= change
        }
        if (loss == 0.0) return 100.0
        val relativeStrength = (gain / period) / (loss / period)
        return 100.0 - 100.0 / (1.0 + relativeStrength)
    }

    fun atr(candles: List<Candle>, period: Int = 14): Double {
        if (candles.size < 2) return 0.0
        val trueRanges = (1 until candles.size).map { i ->
            max(candles[i].high - candles[i].low,
                max(abs(candles[i].high - candles[i - 1].close), abs(candles[i].low - candles[i - 1].close)))
        }
        return trueRanges.takeLast(period).average()
    }

    fun macd(values: List<Double>): Pair<Double, Double> {
        val recent = values.takeLast(40)
        val fast = ema(recent, 12)
        val slow = ema(recent, 26)
        val line = fast - slow
        val macdSeries = values.indices.map { i ->
            val subset = values.take(i + 1)
            ema(subset, 12) - ema(subset, 26)
        }
        return line to ema(macdSeries.takeLast(9), 9)
    }

    fun frame(name: String, candles: List<Candle>): FrameResult {
        val closes = candles.map { it.close }
        val ema20 = ema(closes, 20)
        val ema50 = ema(closes, 50)
        val rsi = rsi(candles)
        val atr = atr(candles)
        val macd = macd(closes)
        val bias = when {
            closes.last() > ema20 && ema20 > ema50 -> "BULLISH"
            closes.last() < ema20 && ema20 < ema50 -> "BEARISH"
            else -> "MIXED"
        }
        val last = candles.last()
        val previous = candles.takeLast(21).dropLast(1)
        val priorHigh = previous.maxOf { it.high }
        val priorLow = previous.minOf { it.low }
        val structure = when {
            last.close > priorHigh -> "BOS UP"
            last.close < priorLow -> "BOS DOWN"
            else -> "RANGE"
        }
        return FrameResult(name, bias, ema20, ema50, rsi, atr, macd.first, macd.second, structure)
    }
}
