package com.phakiso.aitrader

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import android.text.InputType
import kotlin.concurrent.thread
import java.util.Locale

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("phakiso", MODE_PRIVATE) }
    private lateinit var api: EditText
    private lateinit var symbols: EditText
    private lateinit var status: TextView
    private lateinit var output: LinearLayout
    private val provider: MarketDataProvider = TwelveDataProvider()
    private val engine = SignalEngine()
    private val intervals = mapOf("D1" to "1day", "H4" to "4h", "H1" to "1h", "M15" to "15min", "M5" to "5min")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(10, 16, 29)
        window.navigationBarColor = Color.BLACK
        val root = LinearLayout(this).apply {
            orientation = 1
            setPadding(22, 20, 22, 18)
            setBackgroundColor(Color.rgb(10, 16, 29))
        }
        root.addView(TextView(this).apply {
            text = "PHAKISO AI TRADER"; textSize = 24f; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER; setPadding(0, 0, 0, 6)
        })
        root.addView(TextView(this).apply {
            text = "ADVANCED MULTI-TIMEFRAME SIGNAL SCANNER"; textSize = 11f
            setTextColor(Color.rgb(130, 170, 220)); gravity = Gravity.CENTER
            setPadding(0, 0, 0, 16)
        })
        api = EditText(this).apply {
            hint = "Twelve Data API key"; setSingleLine(); inputType = InputType.TYPE_CLASS_TEXT
            setText(prefs.getString("key", "")); setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
        }
        root.addView(api)
        symbols = EditText(this).apply {
            hint = "Pairs: EUR/USD,GBP/USD,XAU/USD,BTC/USD"
            setText(prefs.getString("symbols", "EUR/USD,GBP/USD,USD/JPY,GBP/JPY,XAU/USD,BTC/USD,ETH/USD"))
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
        }
        root.addView(symbols)
        val row = LinearLayout(this).apply { orientation = 0 }
        val scan = Button(this).apply { text = "SCAN ALL" }
        val save = Button(this).apply { text = "SAVE" }
        row.addView(scan, LinearLayout.LayoutParams(0, -2, 2f))
        row.addView(save, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(row)
        status = TextView(this).apply {
            text = "Ready • Enter API key to fetch live market data"; setTextColor(Color.LTGRAY)
            textSize = 13f; setPadding(0, 12, 0, 12)
        }
        root.addView(status)
        val scroll = ScrollView(this)
        output = LinearLayout(this).apply { orientation = 1 }
        scroll.addView(output)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        save.setOnClickListener {
            prefs.edit().putString("key", api.text.toString().trim())
                .putString("symbols", symbols.text.toString()).apply()
            status.text = "Settings saved on this device."
        }
        scan.setOnClickListener {
            val key = api.text.toString().trim()
            if (key.isBlank()) { status.text = "API key required. No live signals generated."; return@setOnClickListener }
            val list = symbols.text.toString().split(",").map { it.trim() }.filter { it.isNotBlank() }
            if (list.isEmpty()) { status.text = "Enter at least one symbol."; return@setOnClickListener }
            prefs.edit().putString("key", key).putString("symbols", symbols.text.toString()).apply()
            scan.isEnabled = false
            output.removeAllViews()
            status.text = "Scanning ${list.size} symbols across D1/H4/H1/M15/M5..."
            thread {
                val signals = mutableListOf<Pair<String, Signal?>>()
                var errors = 0
                for (symbol in list) {
                    try {
                        val data = mutableMapOf<String, List<Candle>>()
                        intervals.forEach { (tf, interval) -> data[tf] = provider.candles(symbol, interval, key) }
                        signals.add(symbol to engine.evaluate(symbol, data))
                    } catch (_: Exception) {
                        errors++
                        signals.add(symbol to null)
                    }
                }
                runOnUiThread {
                    signals.forEach { (symbol, signal) ->
                        val cardText = if (signal == null) "$symbol\nDATA UNAVAILABLE • Check provider symbol, API plan, or network" else format(signal)
                        val card = TextView(this).apply {
                            text = cardText; textSize = 14f; setTextColor(Color.WHITE); setPadding(18, 16, 18, 16)
                            setBackgroundColor(if (signal?.direction == "BUY") Color.rgb(18, 68, 58) else if (signal?.direction == "SELL") Color.rgb(78, 35, 43) else Color.rgb(27, 39, 58))
                        }
                        val lp = LinearLayout.LayoutParams(-1, -2)
                        lp.setMargins(0, 0, 0, 10)
                        output.addView(card, lp)
                    }
                    status.text = "Scan finished • ${signals.size - errors} analyzed • $errors data errors"
                    scan.isEnabled = true
                }
            }
        }
    }

    private fun format(signal: Signal): String {
        val lines = mutableListOf("${signal.symbol} • ${signal.direction} • ${signal.score}/100")
        if (signal.direction != "WAIT") {
            lines.add("ENTRY ${fmt(signal.entry)}   SL ${fmt(signal.stop)}\nTP1 ${fmt(signal.tp1)}   TP2 ${fmt(signal.tp2)}   TP3 ${fmt(signal.tp3)}")
        }
        signal.reasons.forEach { lines.add("• $it") }
        lines.add("Frames: " + signal.frames.joinToString(" | ") { "${it.timeframe}:${it.bias}" })
        lines.add("Confirm broker spread/contract size; signal is informational.")
        return lines.joinToString("\n")
    }
    private fun fmt(value: Double) = String.format(Locale.US, "%.5f", value)
}
