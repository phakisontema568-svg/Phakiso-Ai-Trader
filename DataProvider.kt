package com.phakiso.aitrader

import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

interface MarketDataProvider { fun candles(symbol: String, interval: String, apiKey: String): List<Candle> }

/** Twelve Data adapter. Replace/add providers without changing signal logic. */
class TwelveDataProvider : MarketDataProvider {
    override fun candles(symbol: String, interval: String, apiKey: String): List<Candle> {
        val u=URLEncoder.encode(symbol,"UTF-8")
        val url="https://api.twelvedata.com/time_series?symbol=$u&interval=$interval&outputsize=120&apikey=${URLEncoder.encode(apiKey,"UTF-8")}"
        val j=JSONObject(URL(url).readText())
        if (j.has("status") && j.optString("status")=="error") throw Exception(j.optString("message"))
        val arr=j.optJSONArray("values") ?: throw Exception("No candle data")
        val out=mutableListOf<Candle>()
        for (i in arr.length()-1 downTo 0) {
            val x=arr.getJSONObject(i)
            out.add(Candle(x.optString("datetime"),x.getDouble("open"),x.getDouble("high"),x.getDouble("low"),x.getDouble("close"),x.optDouble("volume",0.0)))
        }
        if(out.size<55) throw Exception("Not enough history for $interval")
        return out
    }
}
