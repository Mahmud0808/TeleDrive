package com.drdisagree.teledrive.presentation.common

import com.drdisagree.teledrive.domain.model.AppLanguage
import java.text.DateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

object Formatters {

    fun bytes(value: Long): String {
        if (value <= 0) return leftToRight("0 B")

        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val exponent = (ln(value.toDouble()) / ln(1024.0)).toInt().coerceIn(0, units.size - 1)
        val scaled = value / 1024.0.pow(exponent)

        return leftToRight(
            if (exponent == 0) {
                "$value B"
            } else {
                String.format(Locale.getDefault(), "%.1f %s", scaled, units[exponent])
            }
        )
    }

    fun leftToRight(text: String): String =
        if (AppLanguage.fromCode(Locale.getDefault().language).rightToLeft) {
            "\u2066$text\u2069"
        } else {
            text
        }

    fun badgeCount(count: Int): String =
        if (count > MAX_BADGE_COUNT) "$MAX_BADGE_COUNT+" else count.toString()

    fun speed(bytesPerSecond: Long): String = leftToRight("${bytes(bytesPerSecond)}/s")

    fun percent(fraction: Float): String =
        "${(fraction.coerceIn(0f, 1f) * 100).roundToInt()}%"

    fun date(epochMillis: Long): String =
        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(epochMillis))

    fun dayStart(epochMillis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = epochMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun dayBucket(dayStartMillis: Long, now: Long = System.currentTimeMillis()): DayBucket {
        val zone = ZoneId.systemDefault()
        val days = ChronoUnit.DAYS.between(
            Instant.ofEpochMilli(dayStartMillis).atZone(zone).toLocalDate(),
            Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        ).toInt()

        return when {
            days < 0 -> DayBucket.Absolute(date(dayStartMillis))
            days == 0 -> DayBucket.Today
            days == 1 -> DayBucket.Yesterday
            days <= 7 -> DayBucket.DaysAgo(days)
            else -> DayBucket.Absolute(date(dayStartMillis))
        }
    }

    fun dateTime(epochMillis: Long): String =
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(epochMillis))

    fun duration(durationMs: Long): String {
        val totalSeconds = durationMs / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        return if (hours > 0) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
        }
    }

    private const val MAX_BADGE_COUNT = 99

    fun relativeAge(epochMillis: Long, now: Long = System.currentTimeMillis()): AgeBucket {
        val elapsed = (now - epochMillis).coerceAtLeast(0L)
        val minutes = elapsed / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L

        return when {
            minutes < 1L -> AgeBucket.JustNow
            minutes < 60L -> AgeBucket.Minutes(minutes.toInt())
            hours < 24L -> AgeBucket.Hours(hours.toInt())
            days < 30L -> AgeBucket.Days(days.toInt())
            else -> AgeBucket.Longer(epochMillis)
        }
    }
}
