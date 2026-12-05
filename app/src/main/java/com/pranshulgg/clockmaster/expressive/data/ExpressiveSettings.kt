package com.pranshulgg.clockmaster.expressive.data

import com.pranshulgg.clockmaster.expressive.ui.theme.Palette
import java.time.DayOfWeek

enum class WorldClockStyle(val label: String) { ANALOGUE("Analogue"), DIGITAL("Digital") }

data class WorldClockSettings(
    val defaultStyle: WorldClockStyle = WorldClockStyle.ANALOGUE,
    val deleteTutorialShown: Boolean = false,
    val showSeconds: Boolean = false,
    val hourFormat: HourFormat = HourFormat.SYSTEM,
)

enum class DarkMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

enum class HourFormat(val label: String) { SYSTEM("System default"), H12("12-hour"), H24("24-hour") }

enum class WeekStart(val label: String, val day: DayOfWeek?) {
    SYSTEM("System default", null),
    SATURDAY("Saturday", DayOfWeek.SATURDAY),
    SUNDAY("Sunday", DayOfWeek.SUNDAY),
    MONDAY("Monday", DayOfWeek.MONDAY),
}

fun WeekStart.order(systemFirst: DayOfWeek): List<DayOfWeek> {
    val first = day ?: systemFirst
    val all = DayOfWeek.entries
    val idx = all.indexOf(first)
    return all.drop(idx) + all.take(idx)
}

data class ThemeSettings(
    val dynamicColor: Boolean = true,
    val palette: Palette = Palette.CONCEPT,
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val dynamicIsland: Boolean = false,
)

val DEFAULT_TIMER_PRESETS: List<Int> = listOf(60, 120, 300, 600)
const val SILENT = "silent"

fun formatPresetLabel(seconds: Int): String = when {
    seconds >= 3600 && seconds % 3600 == 0 -> "${seconds / 3600}h"
    seconds >= 3600 -> "${seconds / 3600}h ${(seconds % 3600) / 60}m"
    seconds >= 60 && seconds % 60 == 0 -> "${seconds / 60} min"
    seconds >= 60 -> "${seconds / 60}m ${seconds % 60}s"
    else -> "${seconds}s"
}
