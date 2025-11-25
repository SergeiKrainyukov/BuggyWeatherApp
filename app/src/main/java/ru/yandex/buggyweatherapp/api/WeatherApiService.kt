package ru.yandex.buggyweatherapp.api

import com.google.gson.JsonObject
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query
import ru.yandex.buggyweatherapp.BuildConfig

interface WeatherApiService {

    companion object {
        // ИСПРАВЛЕНИЕ БЕЗОПАСНОСТИ #2: API ключ удален из кода и вынесен в BuildConfig
        // Метод: использование BuildConfig.WEATHER_API_KEY вместо hardcoded значения
        private const val API_KEY = BuildConfig.WEATHER_API_KEY

        // ИСПРАВЛЕНИЕ БЕЗОПАСНОСТИ #3: Изменен протокол с HTTP на HTTPS
        // Метод: использование HTTPS для защиты данных при передаче
        // Причина: HTTP передает данные в открытом виде, HTTPS шифрует трафик
        const val BASE_URL = "https://api.openweathermap.org/data/2.5/"
    }


    @GET("weather")
    fun getCurrentWeather(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
        @Query("appid") apiKey: String = API_KEY,
        @Query("units") units: String = "metric"
    ): Call<JsonObject>

    @GET("weather")
    fun getWeatherByCity(
        @Query("q") cityName: String,
        @Query("appid") apiKey: String = API_KEY,
        @Query("units") units: String = "metric"
    ): Call<JsonObject>

    // ИСПРАВЛЕНИЕ КАЧЕСТВА КОДА #23: Удален неиспользуемый метод getForecast
    // Метод: удаление dead code
    // Причина: приложение показывает только текущую погоду, а не прогноз на несколько дней.
    // Если в будущем понадобится прогноз, можно будет добавить этот метод обратно.
}