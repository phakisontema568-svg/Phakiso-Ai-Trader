package com.phakiso.aitrader

class SignalEngine {
    fun evaluate(symbol: String, frames: Map<String,List<Candle>>): Signal {
        val ordered=listOf("D1","H4","H1","M15","M5")
        val results=ordered.mapNotNull { tf -> frames[tf]?.takeIf { it.size>=55 }?.let { Indicators.frame(tf,it) } }
        val m5=frames["M5"].orEmpty()
        val price=m5.lastOrNull()?.close ?: 0.0
        val reasons=mutableListOf<String>()
        val bull=results.count { it.bias=="BULLISH" }
        val bear=results.count { it.bias=="BEARISH" }
        val m=results.firstOrNull { it.timeframe=="M5" }
        val last=m5.lastOrNull(); val prev=m5.getOrNull(m5.size-2)
        val atr=m?.atr ?: 0.0
        var buy=bull*13
        var sell=bear*13
        if (m!=null) {
            if (m.ema20>m.ema50) buy+=12 else sell+=12
            if (m.macd>m.macdSignal) buy+=10 else sell+=10
            if (m.rsi in 52.0..70.0) buy+=10
            if (m.rsi in 30.0..48.0) sell+=10
            if (m.structure=="BOS UP") buy+=15
            if (m.structure=="BOS DOWN") sell+=15
            if (last!=null && prev!=null) {
                if (last.close>prev.high) buy+=10
                if (last.close<prev.low) sell+=10
            }
        }
        val dir=when { buy>=68 && buy>sell && bull>=3 -> "BUY"; sell>=68 && sell>buy && bear>=3 -> "SELL"; else -> "WAIT" }
        val score=when(dir) { "BUY"->buy; "SELL"->sell; else->maxOf(buy,sell) }
        if (bull>=3) reasons.add("Higher-timeframe bullish alignment ($bull/5)")
        if (bear>=3) reasons.add("Higher-timeframe bearish alignment ($bear/5)")
        m?.let { reasons.add("M5 RSI ${it.rsi.toInt()} • ${it.structure} • EMA trend ${it.bias}") }
        if (dir=="WAIT") reasons.add("Confirmation threshold not met; avoid forcing a trade")
        val risk=maxOf(atr*1.5,price*0.001)
        val entry=price
        val stop=when(dir) { "BUY"->entry-risk; "SELL"->entry+risk; else->entry }
        val t1=when(dir) { "BUY"->entry+risk; "SELL"->entry-risk; else->entry }
        val t2=when(dir) { "BUY"->entry+risk*2; "SELL"->entry-risk*2; else->entry }
        val t3=when(dir) { "BUY"->entry+risk*3; "SELL"->entry-risk*3; else->entry }
        return Signal(symbol,dir,score.coerceIn(0,100),entry,stop,t1,t2,t3,2.0,results,reasons,System.currentTimeMillis())
    }
}
