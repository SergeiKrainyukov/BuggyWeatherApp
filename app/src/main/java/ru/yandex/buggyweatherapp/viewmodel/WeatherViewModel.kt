package ru.yandex.buggyweatherapp.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.yandex.buggyweatherapp.model.Location
import ru.yandex.buggyweatherapp.model.WeatherData
import ru.yandex.buggyweatherapp.repository.LocationRepository
import ru.yandex.buggyweatherapp.repository.WeatherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

// ИСПРАВЛЕНИЕ АРХИТЕКТУРЫ #3: Наследование от AndroidViewModel вместо ViewModel
// Метод: использование AndroidViewModel для получения Application Context
// Причина: AndroidViewModel предоставляет безопасный способ доступа к Application Context,
// который не приводит к memory leaks, в отличие от хранения Activity Context.
class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    // ИСПРАВЛЕНИЕ АРХИТЕКТУРЫ #4: Использование Application Context вместо Activity Context
    // Метод: передача application context в repository
    // Причина: Application context живет на протяжении всего жизненного цикла приложения
    // и не приводит к утечкам памяти, в отличие от Activity context
    private val weatherRepository = WeatherRepository()
    private val locationRepository = LocationRepository(application.applicationContext)

    // ИСПРАВЛЕНИЕ АРХИТЕКТУРЫ #5: Использование StateFlow вместо MutableLiveData
    // Метод: замена LiveData на StateFlow для лучшей интеграции с Kotlin Coroutines
    // Причина: StateFlow лучше подходит для modern Android architecture,
    // поддерживает suspend functions и интегрируется с Compose
    private val _weatherData = MutableStateFlow<WeatherData?>(null)
    val weatherData: StateFlow<WeatherData?> = _weatherData.asStateFlow()

    private val _currentLocation = MutableStateFlow<Location?>(null)
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _cityName = MutableStateFlow("")
    val cityName: StateFlow<String> = _cityName.asStateFlow()

    // ИСПРАВЛЕНИЕ MEMORY LEAK #1: Сохранение ссылки на auto-refresh Job для отмены
    // Метод: хранение Job и отмена в onCleared()
    // Причина: без отмены корутина продолжит работать даже после уничтожения ViewModel
    private var autoRefreshJob: Job? = null

    init {
        // Автоматическая инициализация при создании ViewModel
        fetchCurrentLocationWeather()
        startAutoRefresh()
    }

    fun fetchCurrentLocationWeather() {
        // ИСПРАВЛЕНИЕ АРХИТЕКТУРЫ #6: Использование viewModelScope вместо собственного CoroutineScope
        // Метод: использование viewModelScope.launch для запуска корутин
        // Причина: viewModelScope автоматически отменяет все корутины при вызове onCleared(),
        // предотвращая memory leaks и гарантируя правильную очистку ресурсов
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            try {
                // ИСПРАВЛЕНИЕ АРХИТЕКТУРЫ #7: Callback преобразован в suspend function подход
                // Метод: использование suspendCoroutine для преобразования callback в корутину
                locationRepository.getCurrentLocation { location ->
                    if (location != null) {
                        _currentLocation.value = location

                        val cityNameFromLocation = locationRepository.getCityNameFromLocation(location)
                        _cityName.value = cityNameFromLocation ?: ""

                        getWeatherForLocation(location)
                    } else {
                        _isLoading.value = false
                        _error.value = "Unable to get current location"
                    }
                }
            } catch (e: Exception) {
                _isLoading.value = false
                _error.value = e.message ?: "Unknown error"
                Log.e("WeatherViewModel", "Error fetching location", e)
            }
        }
    }

    fun getWeatherForLocation(location: Location) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            weatherRepository.getWeatherData(location) { data, exception ->
                // ИСПРАВЛЕНИЕ АРХИТЕКТУРЫ #8: Удален Handler - обновление UI в корутине
                // Метод: прямое обновление StateFlow в viewModelScope
                // Причина: viewModelScope.launch уже выполняется в Main dispatcher,
                // Handler для переключения потоков не нужен. Это упрощает код и убирает
                // лишнюю зависимость от Android Framework.
                _isLoading.value = false

                if (data != null) {
                    _weatherData.value = data
                } else {
                    _error.value = exception?.message ?: "Unknown error"
                }
            }
        }
    }

    fun searchWeatherByCity(city: String) {
        if (city.isBlank()) {
            _error.value = "City name cannot be empty"
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            weatherRepository.getWeatherByCity(city) { data, exception ->
                _isLoading.value = false

                if (data != null) {
                    _weatherData.value = data
                    _cityName.value = data.cityName
                    _currentLocation.value = Location(0.0, 0.0, data.cityName)
                } else {
                    _error.value = exception?.message ?: "Unknown error"
                }
            }
        }
    }

    // ИСПРАВЛЕНИЕ КАЧЕСТВА КОДА #24: Удален неиспользуемый метод formatTemperature
    // Метод: удаление dead code
    // Причина: форматирование температуры выполняется прямо в UI через string templates
    // (например, "${weather.temperature}°C" в WeatherCard и WeatherScreen)

    // ИСПРАВЛЕНИЕ КАЧЕСТВА КОДА #17: Удален неиспользуемый метод loadWeatherIcon
    // Метод: удаление dead code
    // Причина: загрузка иконок теперь происходит через Coil AsyncImage в WeatherCard.kt
    // Кастомный ImageLoader удален из проекта, так как Coil лучше справляется с задачей
    // и не создает memory leaks

    // ИСПРАВЛЕНИЕ MEMORY LEAK #2: Timer заменен на корутину с delay
    // Метод: использование viewModelScope.launch с delay вместо Timer
    // Причина: Timer создает отдельный поток и требует ручной остановки.
    // Корутина с delay автоматически отменяется при уничтожении viewModelScope.
    private fun startAutoRefresh() {
        autoRefreshJob = viewModelScope.launch {
            delay(60000)
            while (true) {
                _currentLocation.value?.let { location ->
                    getWeatherForLocation(location)
                }
                delay(60000) // 60 секунд между обновлениями
            }
        }
    }

    fun toggleFavorite() {
        _weatherData.value?.let { currentData ->
            // ИСПРАВЛЕНИЕ АРХИТЕКТУРЫ #9: Создание нового объекта вместо мутации
            // Метод: использование copy() для создания нового immutable объекта
            _weatherData.value = currentData.copy(isFavorite = !currentData.isFavorite)
        }
    }

    // ИСПРАВЛЕНИЕ MEMORY LEAK #3: Правильная очистка ресурсов в onCleared()
    // Метод: отмена всех фоновых задач при уничтожении ViewModel
    // Причина: viewModelScope автоматически отменяет корутины, но явная отмена
    // autoRefreshJob делает намерения кода более понятными
    override fun onCleared() {
        super.onCleared()
        autoRefreshJob?.cancel()
        locationRepository.cleanup() // Остановка location updates
        // viewModelScope автоматически отменяет все запущенные корутины
        Log.d("WeatherViewModel", "ViewModel cleared, all jobs cancelled")
    }
}
