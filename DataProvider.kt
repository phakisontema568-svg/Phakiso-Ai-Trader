package com.phakiso.aitrader

import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

interface MarketDataProvider {
    fun candles(symbol: String, interval: String, apiKey: String): List<Candle>
}

class TwelveDataProvider : MarketDataProvider {
    override fun candles(symbol: String, interval: String, apiKey: String): List<Candle> {
        val encodedSymbol = URLEncoder.encode(symbol, "UTF-8")
        val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
        val endpoint = "https://api.twelvedata.com/time_series?symbol=$encodedSymbol&interval=$interval&outputsize=120&apikey=$encodedKey"
        val json = JSONObject(URL(endpoint).readText())
        if (json.has("status") && json.optString("status") == "error") {
            throw Exception(json.optString("message"))
        }
        val values = json.optJSONArray("values") ?: throw Exception("No candle data")
        val candles = mutableListOf<Candle>()
        for (index in values.length() - 1 downTo 0) {
            val item = values.getJSONObject(index)
            candles.add(Candle(
                item.optString("datetime"),
                item.getDouble("open"),
                item.getDouble("high"),
                item.getDouble("low"),
                item.getDouble("close"),
                item.optDouble("volume", 0.0)
            ))
        }
        if (candles.size < 55) throw Exception("Not enough history for $interval")
        return candles
    }
}
