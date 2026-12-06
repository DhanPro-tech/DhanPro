package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DaySlot(
    val isoDate: String,
    val dayShort: String,
    val dayNumber: String,
    val isToday: Boolean
)

object WorkspaceDateUtils {
    private val idLocale = Locale("id", "ID")

    fun todayIso(): String = formatIso(Calendar.getInstance())

    fun formatIso(cal: Calendar): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    fun todayReadableHeader(): String {
        val sdf = SimpleDateFormat("EEEE, dd MMM yyyy", idLocale)
        return sdf.format(Date())
    }

    fun formatShortDate(millis: Long?): String {
        if (millis == null || millis <= 0L) return "Baru saja"
        val sdf = SimpleDateFormat("dd MMM yyyy", idLocale)
        return sdf.format(Date(millis))
    }

    fun greetingByHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..10 -> "Selamat Pagi"
            in 11..14 -> "Selamat Siang"
            in 15..18 -> "Selamat Sore"
            else -> "Selamat Malam"
        }
    }

    /**
     * Returns Monday (Sen) through Sunday (Min) for the week containing [anchorIso] (or today).
     */
    fun currentWeekSlots(anchorIso: String = todayIso()): List<DaySlot> {
        val today = todayIso()
        val cal = parseIsoToCalendar(anchorIso)
        cal.firstDayOfWeek = Calendar.MONDAY
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val diffFromMonday = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
        cal.add(Calendar.DAY_OF_MONTH, diffFromMonday)

        val labels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
        return labels.mapIndexed { idx, label ->
            val iso = formatIso(cal)
            val num = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
            val slot = DaySlot(
                isoDate = iso,
                dayShort = label,
                dayNumber = num,
                isToday = iso == today
            )
            if (idx < 6) cal.add(Calendar.DAY_OF_MONTH, 1)
            slot
        }
    }

    fun parseIsoToCalendar(iso: String): Calendar {
        val cal = Calendar.getInstance()
        return try {
            val parts = iso.split("-")
            if (parts.size == 3) {
                cal.set(Calendar.YEAR, parts[0].toInt())
                cal.set(Calendar.MONTH, parts[1].toInt() - 1)
                cal.set(Calendar.DAY_OF_MONTH, parts[2].toInt())
            }
            cal
        } catch (_: Exception) {
            Calendar.getInstance()
        }
    }

    fun daysUntil(dueIso: String): Int? {
        if (dueIso.isBlank()) return null
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val target = sdf.parse(dueIso) ?: return null
            val today = sdf.parse(todayIso()) ?: return null
            ((target.time - today.time) / (1000L * 60 * 60 * 24)).toInt()
        } catch (_: Exception) {
            null
        }
    }

    fun monthYearLabel(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM yyyy", idLocale).format(cal.time)
    }

    fun daysInMonthGrid(year: Int, monthZeroBased: Int): List<String?> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        // Monday = 0 ... Sunday = 6
        val leadingEmpty = if (firstDayOfWeek == Calendar.SUNDAY) 6 else firstDayOfWeek - Calendar.MONDAY
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val cells = mutableListOf<String?>()
        repeat(leadingEmpty) { cells.add(null) }
        for (day in 1..maxDay) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            cells.add(formatIso(cal))
        }
        while (cells.size % 7 != 0) cells.add(null)
        return cells
    }

    /**
     * Computes consecutive active days ending today (or yesterday if nothing logged today yet)
     * from the set of ISO date strings where the user completed tasks or logged focus sessions.
     */
    fun computeConsecutiveStreak(activeDates: Set<String>): Int {
        if (activeDates.isEmpty()) return 0
        val cal = Calendar.getInstance()
        val today = formatIso(cal)
        if (!activeDates.contains(today)) {
            cal.add(Calendar.DAY_OF_MONTH, -1)
            if (!activeDates.contains(formatIso(cal))) return 0
        }
        var streak = 0
        while (activeDates.contains(formatIso(cal))) {
            streak++
            cal.add(Calendar.DAY_OF_MONTH, -1)
        }
        return streak
    }
}
