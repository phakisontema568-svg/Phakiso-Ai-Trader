package com.phakiso.aitrader

data class Candle(
    val time: String,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double = 0.0
)

data class FrameResult(
    val timeframe: String,
    val bias: String,
    val ema20: Double,
    val ema50: Double,
    val rsi: Double,
    val atr: Double,
    val macd: Double,
    val macdSignal: Double,
    val structure: String
)

data class Signal(
    val symbol: String,
    val direction: String,
    val score: Int,
    val entry: Double,
    val stop: Double,
    val tp1: Double,
    val tp2: Double,
    val tp3: Double,
    val rr: Double,
    val frames: List<FrameResult>,
    val reasons: List<String>,
    val timestamp: Long
)
