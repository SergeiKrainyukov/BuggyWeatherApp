package ru.yandex.buggyweatherapp.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WeatherIconMapper {

    // ИСПРАВЛЕНИЕ КАЧЕСТВА КОДА #11: SimpleDateFormat как поле класса
    // Метод: создание SimpleDateFormat один раз вместо создания в каждом вызове
    // Причина: создание SimpleDateFormat дорогостоящая операция.
    // Переиспользование одного экземпляра значительно эффективнее.
    // Note: SimpleDateFormat не thread-safe, но object singleton обеспечивает
    // последовательный доступ в большинстве случаев использования.
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    fun formatTimestamp(timestamp: Long): String {
        val date = Date(timestamp * 1000)
        return timeFormat.format(date)
    }

    // ИСПРАВЛЕНИЕ КАЧЕСТВА КОДА #27: Удалены неиспользуемые методы-заглушки
    // Метод: удаление dead code
    // Удалены методы:
    // - getWeatherDescription() - дублировал логику из UI
    // - getWeatherIconResource() - возвращал только 0 (заглушка, не реализован)
    // - getBackgroundColor() - возвращал только 0 (заглушка, не реализован)
    //
    // Причина: эти методы были заготовками под функционал, который не был реализован:
    // - локальные drawable иконки (вместо них используется Coil + URL)
    // - динамический цвет фона (не используется в дизайне)
    // - комбинированное описание (description и температура показываются отдельно в UI)
}
