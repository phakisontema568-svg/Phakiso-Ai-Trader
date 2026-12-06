package com.phakiso.aitrader

import kotlin.math.max
import kotlin.math.min

object Indicators {
    fun ema(values: List<Double>, period: Int): Double {
        if (values.isEmpty()) return 0.0
        val k = 2.0 / (period + 1.0)
        var result = values.take(period).average()
        for (v in values.drop(period)) result = v * k + result * (1-k)
        return result
    }
    fun rsi(c: List<Candle>, period: Int = 14): Double {
        if (c.size <= period) return 50.0
        var gain=0.0; var loss=0.0
        for (i in c.size-period until c.size) {
            val d=c[i].close-c[i-1].close
            if (d>0) gain+=d else loss-=d
        }
        if (loss==0.0) return 100.0
        val rs=(gain/period)/(loss/period)
        return 100.0-100.0/(1.0+rs)
    }
    fun atr(c: List<Candle>, period: Int = 14): Double {
        if (c.size<2) return 0.0
        val trs=(1 until c.size).map { i ->
            max(c[i].high-c[i].low, max(kotlin.math.abs(c[i].high-c[i-1].close), kotlin.math.abs(c[i].low-c[i-1].close)))
        }
        return trs.takeLast(period).average()
    }
    fun macd(values: List<Double>): Pair<Double,Double> {
        val fast=values.takeLast(40).let { ema(it,12) }
        val slow=values.takeLast(40).let { ema(it,26) }
        val line=fast-slow
        val series=values.indices.map { i ->
            val sub=values.take(i+1)
            ema(sub,12)-ema(sub,26)
        }
        return line to ema(series.takeLast(9),9)
    }
    fun frame(name: String, c: List<Candle>): FrameResult {
        val closes=c.map { it.close }
        val e20=ema(closes,20); val e50=ema(closes,50)
        val r=rsi(c); val a=atr(c); val m=macd(closes)
        val bias=when { closes.last()>e20 && e20>e50 -> "BULLISH"; closes.last()<e20 && e20<e50 -> "BEARISH"; else -> "MIXED" }
        val last=c.last()
        val priorHigh=c.takeLast(21).dropLast(1).maxOf { it.high }
        val priorLow=c.takeLast(21).dropLast(1).minOf { it.low }
        val structure=when { last.close>priorHigh -> "BOS UP"; last.close<priorLow -> "BOS DOWN"; else -> "RANGE" }
        return FrameResult(name,bias,e20,e50,r,a,m.first,m.second,structure)
    }
}
