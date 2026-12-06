package com.phakiso.aitrader

class SignalEngine {
    fun evaluate(symbol: String, frames: Map<String, List<Candle>>): Signal {
        val ordered = listOf("D1", "H4", "H1", "M15", "M5")
        val results = ordered.mapNotNull { timeframe ->
            frames[timeframe]?.takeIf { it.size >= 55 }?.let { Indicators.frame(timeframe, it) }
        }
        val m5 = frames["M5"].orEmpty()
        val price = m5.lastOrNull()?.close ?: 0.0
        val reasons = mutableListOf<String>()
        val bullishCount = results.count { it.bias == "BULLISH" }
        val bearishCount = results.count { it.bias == "BEARISH" }
        val m5Result = results.firstOrNull { it.timeframe == "M5" }
        val last = m5.lastOrNull()
        val previous = m5.getOrNull(m5.size - 2)
        val atr = m5Result?.atr ?: 0.0
        var buyScore = bullishCount * 13
        var sellScore = bearishCount * 13

        if (m5Result != null) {
            if (m5Result.ema20 > m5Result.ema50) buyScore += 12 else sellScore += 12
            if (m5Result.macd > m5Result.macdSignal) buyScore += 10 else sellScore += 10
            if (m5Result.rsi in 52.0..70.0) buyScore += 10
            if (m5Result.rsi in 30.0..48.0) sellScore += 10
            if (m5Result.structure == "BOS UP") buyScore += 15
            if (m5Result.structure == "BOS DOWN") sellScore += 15
            if (last != null && previous != null) {
                if (last.close > previous.high) buyScore += 10
                if (last.close < previous.low) sellScore += 10
            }
        }

        val direction = when {
            buyScore >= 68 && buyScore > sellScore && bullishCount >= 3 -> "BUY"
            sellScore >= 68 && sellScore > buyScore && bearishCount >= 3 -> "SELL"
            else -> "WAIT"
        }
        val score = when (direction) {
            "BUY" -> buyScore
            "SELL" -> sellScore
            else -> maxOf(buyScore, sellScore)
        }
        if (bullishCount >= 3) reasons.add("Higher-timeframe bullish alignment ($bullishCount/5)")
        if (bearishCount >= 3) reasons.add("Higher-timeframe bearish alignment ($bearishCount/5)")
        m5Result?.let { reasons.add("M5 RSI ${it.rsi.toInt()} • ${it.structure} • EMA trend ${it.bias}") }
        if (direction == "WAIT") reasons.add("Confirmation threshold not met; avoid forcing a trade")

        val risk = maxOf(atr * 1.5, price * 0.001)
        val entry = price
        val stop = when (direction) { "BUY" -> entry - risk; "SELL" -> entry + risk; else -> entry }
        val target1 = when (direction) { "BUY" -> entry + risk; "SELL" -> entry - risk; else -> entry }
        val target2 = when (direction) { "BUY" -> entry + risk * 2; "SELL" -> entry - risk * 2; else -> entry }
        val target3 = when (direction) { "BUY" -> entry + risk * 3; "SELL" -> entry - risk * 3; else -> entry }
        return Signal(symbol, direction, score.coerceIn(0, 100), entry, stop, target1, target2, target3, 2.0,
            results, reasons, System.currentTimeMillis())
    }
}
