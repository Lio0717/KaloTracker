package com.example.domain.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * API-24-compatible date helper using java.util.Calendar and SimpleDateFormat
 * so KaloTracker runs cleanly on all physical devices from Android 7.0 (API 24) to Android 16 (API 36)
 * without requiring core library desugaring.
 */
data class KaloDate(
    val year: Int,
    val month: Int, // 1..12
    val dayOfMonth: Int
) : Comparable<KaloDate> {

    fun toEpochDay(): Long {
        val cal = Calendar.getInstance(UTC_TZ).apply {
            clear()
            set(year, month - 1, dayOfMonth, 0, 0, 0)
        }
        return cal.timeInMillis / MILLIS_PER_DAY
    }

    fun toUtcStartOfDayMillis(): Long {
        val cal = Calendar.getInstance(UTC_TZ).apply {
            clear()
            set(year, month - 1, dayOfMonth, 0, 0, 0)
        }
        return cal.timeInMillis
    }

    fun plusDays(days: Int): KaloDate {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, dayOfMonth, 12, 0, 0)
            add(Calendar.DAY_OF_YEAR, days)
        }
        return KaloDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun minusDays(days: Int): KaloDate = plusDays(-days)

    fun format(pattern: String, locale: Locale = Locale.getDefault()): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, dayOfMonth, 12, 0, 0)
        }
        return SimpleDateFormat(pattern, locale).format(cal.time)
    }

    fun shortDayOfWeek(locale: Locale = Locale.getDefault()): String {
        return format("EEE", locale).take(3)
    }

    override fun compareTo(other: KaloDate): Int {
        return compareValuesBy(this, other, { it.year }, { it.month }, { it.dayOfMonth })
    }

    companion object {
        private const val MILLIS_PER_DAY = 86_400_000L
        private val UTC_TZ: TimeZone = TimeZone.getTimeZone("UTC")

        fun today(): KaloDate {
            val cal = Calendar.getInstance()
            return KaloDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromUtcMillis(millis: Long): KaloDate {
            val cal = Calendar.getInstance(UTC_TZ).apply {
                timeInMillis = millis
            }
            return KaloDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromEpochDay(epochDay: Long): KaloDate = fromUtcMillis(epochDay * MILLIS_PER_DAY)

        fun currentHourOfDay(): Int {
            return Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        }

        fun formatTime(timestampMillis: Long, locale: Locale = Locale.getDefault()): String {
            val cal = Calendar.getInstance().apply {
                timeInMillis = timestampMillis
            }
            return SimpleDateFormat("h:mm a", locale).format(cal.time)
        }
    }
}
