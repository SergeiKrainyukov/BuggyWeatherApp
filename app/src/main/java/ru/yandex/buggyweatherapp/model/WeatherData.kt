package ru.yandex.buggyweatherapp.model

// ИСПРАВЛЕНИЕ АРХИТЕКТУРЫ #14: Immutable data class
// Метод: замена var на val для всех полей
// Причина: data class должен быть immutable для предотвращения неожиданных изменений состояния.
// Использование var нарушает принципы функционального программирования и может привести
// к ошибкам в многопоточной среде. Для изменения состояния следует использовать copy().
data class WeatherData(
    val cityName: String,
    val country: String,
    val temperature: Double,
    val feelsLike: Double,
    val minTemp: Double,
    val maxTemp: Double,
    val humidity: Int,
    val pressure: Int,
    val windSpeed: Double,
    val windDirection: Int,
    val description: String,
    val icon: String,
    val rain: Double? = null,
    val snow: Double? = null,
    val cloudiness: Int,
    val sunriseTime: Long,
    val sunsetTime: Long,
    val timezone: Int,
    val timestamp: Long,

    // ИСПРАВЛЕНИЕ КАЧЕСТВА КОДА #25: Удалено неиспользуемое поле rawApiData
    // Метод: удаление dead code
    // Причина: rawApiData сохранялся, но никогда не использовался.
    // Сырой JSON не нужен, так как все данные распарсены в типизированные поля.

    // ИСПРАВЛЕНИЕ КАЧЕСТВА КОДА #26: Удалено неиспользуемое поле isSelected
    // Метод: удаление dead code
    // Причина: поле isSelected никогда не использовалось и не изменялось.

    // Теперь это поле immutable - для изменения используется copy()
    val isFavorite: Boolean = false
)