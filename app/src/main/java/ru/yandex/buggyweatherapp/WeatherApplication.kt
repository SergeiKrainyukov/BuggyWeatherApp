package ru.yandex.buggyweatherapp

import android.app.Application
import android.content.Context

class WeatherApplication : Application() {


    companion object {
        lateinit var appContext: Context
            private set
    }

    override fun onCreate() {
        super.onCreate()


        appContext = this

        // ИСПРАВЛЕНИЕ КАЧЕСТВА КОДА #20: Удалена инициализация ImageLoader
        // Причина: ImageLoader заменен на Coil, который не требует инициализации

        // ИСПРАВЛЕНИЕ КАЧЕСТВА КОДА #22: Удалена инициализация LocationTracker
        // Приложение получает локацию через FusedLocationProviderClient в LocationRepository
        // одноразовым запросом, а не постоянным отслеживанием.
    }
}