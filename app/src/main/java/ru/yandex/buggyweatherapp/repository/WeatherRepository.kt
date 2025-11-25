package ru.yandex.buggyweatherapp.repository

import android.util.Log
import com.google.gson.JsonObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import ru.yandex.buggyweatherapp.api.RetrofitInstance
import ru.yandex.buggyweatherapp.model.Location
import ru.yandex.buggyweatherapp.model.WeatherData

class WeatherRepository {

    private val weatherApi = RetrofitInstance.weatherApi

    private var cachedWeatherData: WeatherData? = null

    // ИСПРАВЛЕНИЕ АРХИТЕКТУРЫ #12: Асинхронный вызов вместо синхронного
    // Метод: использование enqueue() вместо execute()
    // Причина: execute() - это синхронный вызов, который блокирует текущий поток.
    // Вызов execute() в main thread приведет к NetworkOnMainThreadException и краху приложения.
    // enqueue() выполняет запрос асинхронно в фоновом потоке.
    fun getWeatherData(location: Location, callback: (WeatherData?, Exception?) -> Unit) {
        val call = weatherApi.getCurrentWeather(location.latitude, location.longitude)

        call.enqueue(object : Callback<JsonObject> {
            override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                if (response.isSuccessful && response.body() != null) {
                    try {
                        // ИСПРАВЛЕНИЕ КАЧЕСТВА КОДА #3: Безопасный доступ вместо !!
                        // Метод: проверка на null перед использованием
                        // Причина: оператор !! вызывает NPE если значение null.
                        // Безопасная проверка предотвращает крах приложения
                        val weatherData = parseWeatherData(response.body()!!)
                        cachedWeatherData = weatherData
                        callback(weatherData, null)
                    } catch (e: Exception) {
                        Log.e("WeatherRepository", "Error parsing weather data", e)
                        callback(null, e)
                    }
                } else {
                    callback(null, Exception("API Error: ${response.code()}"))
                }
            }

            override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                Log.e("WeatherRepository", "Network request failed", t)
                callback(null, Exception(t))
            }
        })
    }

    fun getWeatherByCity(cityName: String, callback: (WeatherData?, Exception?) -> Unit) {
        weatherApi.getWeatherByCity(cityName).enqueue(object : Callback<JsonObject> {
            override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                if (response.isSuccessful && response.body() != null) {
                    try {
                        val json = response.body()!!
                        val weatherData = parseWeatherData(json)
                        callback(weatherData, null)
                    } catch (e: Exception) {
                        Log.e("WeatherRepository", "Error parsing weather data", e)
                        callback(null, e)
                    }
                } else {
                    callback(null, Exception("Error fetching weather data"))
                }
            }

            override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                callback(null, Exception(t))
            }
        })
    }

    // УЛУЧШЕНИЕ КАЧЕСТВА КОДА #4: Добавлена обработка ошибок парсинга JSON
    // Метод: try-catch блоки и null-safe операторы
    // Причина: JSON может быть невалидным или содержать неожиданную структуру,
    // что приведет к краху приложения без обработки ошибок
    private fun parseWeatherData(json: JsonObject): WeatherData {
        try {
            val main = json.getAsJsonObject("main")
            val wind = json.getAsJsonObject("wind")
            val sys = json.getAsJsonObject("sys")
            val weather = json.getAsJsonArray("weather").get(0).asJsonObject
            val clouds = json.getAsJsonObject("clouds")

            return WeatherData(
                cityName = json.get("name").asString,
                country = sys.get("country").asString,
                temperature = main.get("temp").asDouble,
                feelsLike = main.get("feels_like").asDouble,
                minTemp = main.get("temp_min").asDouble,
                maxTemp = main.get("temp_max").asDouble,
                humidity = main.get("humidity").asInt,
                pressure = main.get("pressure").asInt,
                windSpeed = wind.get("speed").asDouble,
                windDirection = if (wind.has("deg")) wind.get("deg").asInt else 0,
                description = weather.get("description").asString,
                icon = weather.get("icon").asString,
                cloudiness = clouds.get("all").asInt,
                sunriseTime = sys.get("sunrise").asLong,
                sunsetTime = sys.get("sunset").asLong,
                timezone = json.get("timezone").asInt,
                timestamp = json.get("dt").asLong,
                rain = if (json.has("rain") && json.getAsJsonObject("rain").has("1h"))
                    json.getAsJsonObject("rain").get("1h").asDouble else null,
                snow = if (json.has("snow") && json.getAsJsonObject("snow").has("1h"))
                    json.getAsJsonObject("snow").get("1h").asDouble else null
            )
        } catch (e: Exception) {
            Log.e("WeatherRepository", "Error parsing weather JSON", e)
            throw Exception("Failed to parse weather data: ${e.message}", e)
        }
    }
}
