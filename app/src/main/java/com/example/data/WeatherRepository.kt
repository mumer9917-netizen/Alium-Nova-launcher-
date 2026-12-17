package com.example.data

import com.example.model.WeatherInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class WeatherRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    suspend fun fetchWeatherForCity(cityQuery: String): WeatherInfo = withContext(Dispatchers.IO) {
        val cleanCity = cityQuery.trim().ifEmpty { "Lahore" }
        try {
            val encodedCity = URLEncoder.encode(cleanCity, "UTF-8")
            val geoReq = Request.Builder()
                .url("https://geocoding-api.open-meteo.com/v1/search?name=$encodedCity&count=1&language=en&format=json")
                .build()
            val geoBody = client.newCall(geoReq).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext fallbackWeather(cleanCity)
                resp.body?.string()
            } ?: return@withContext fallbackWeather(cleanCity)

            val geoJson = JSONObject(geoBody)
            val results = geoJson.optJSONArray("results") ?: return@withContext fallbackWeather(cleanCity)
            if (results.length() == 0) return@withContext fallbackWeather(cleanCity)

            val first = results.getJSONObject(0)
            val resolvedName = first.optString("name", cleanCity)
            val lat = first.getDouble("latitude")
            val lon = first.getDouble("longitude")

            val weatherUrl =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min&timezone=auto"
            val weatherReq = Request.Builder().url(weatherUrl).build()
            val weatherBody = client.newCall(weatherReq).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext fallbackWeather(resolvedName)
                resp.body?.string()
            } ?: return@withContext fallbackWeather(resolvedName)

            val wJson = JSONObject(weatherBody)
            val current = wJson.getJSONObject("current")
            val temp = current.getDouble("temperature_2m").roundToInt()
            val code = current.optInt("weather_code", 0)
            val daily = wJson.optJSONObject("daily")
            val high = daily?.optJSONArray("temperature_2m_max")?.optDouble(0, temp + 3.0)?.roundToInt() ?: (temp + 3)
            val low = daily?.optJSONArray("temperature_2m_min")?.optDouble(0, temp - 4.0)?.roundToInt() ?: (temp - 4)

            WeatherInfo(
                city = resolvedName,
                tempCelsius = temp,
                highCelsius = high,
                lowCelsius = low,
                conditionLabel = mapWmoCode(code),
                weatherCode = code,
                isLive = true,
                timestampMillis = System.currentTimeMillis(),
            )
        } catch (e: Exception) {
            android.util.Log.w("WeatherRepository", "Failed to fetch live weather for $cleanCity", e)
            fallbackWeather(cleanCity)
        }
    }

    private fun fallbackWeather(city: String): WeatherInfo = WeatherInfo(
        city = city,
        tempCelsius = null,
        highCelsius = null,
        lowCelsius = null,
        conditionLabel = "Unavailable",
        weatherCode = -1,
        isLive = false,
    )

    private fun mapWmoCode(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55, 61, 63, 65 -> "Rainy"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Clear"
    }
}
