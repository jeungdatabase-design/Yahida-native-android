package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    private val ID_LOCALE = Locale.forLanguageTag("id-ID")
    private val MONTHS_SHORT = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )
    private val MONTHS_LONG = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    private val DAYS_LONG = arrayOf(
        "Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"
    )

    fun todayIso(): String {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        return "$y-$m-$d"
    }

    fun dayAndMonth(isoDate: String): Pair<String, String> {
        val parts = isoDate.take(10).split("-")
        if (parts.size != 3) return "-" to "-"
        val day = parts[2].toIntOrNull()?.toString() ?: parts[2]
        val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
        val month = MONTHS_SHORT.getOrElse(monthIdx) { "-" }
        return day to month
    }

    fun formatShortDate(isoDate: String): String {
        val (d, m) = dayAndMonth(isoDate)
        return "$d $m"
    }

    fun formatFullToday(): String {
        val cal = Calendar.getInstance()
        val dayName = DAYS_LONG.getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 1) { "" }
        val dayNum = cal.get(Calendar.DAY_OF_MONTH)
        val monthName = MONTHS_LONG.getOrElse(cal.get(Calendar.MONTH)) { "" }
        val year = cal.get(Calendar.YEAR)
        return "$dayName, $dayNum $monthName $year"
    }

    fun formatTimestamp(ms: Long): String {
        if (ms <= 0L) return "-"
        val sdf = SimpleDateFormat("d MMM HH:mm", ID_LOCALE)
        return sdf.format(Date(ms))
    }

    fun formatFullTimestamp(ms: Long): String {
        if (ms <= 0L) return "-"
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", ID_LOCALE)
        return sdf.format(Date(ms))
    }

    fun endOfDayMillis(isoDate: String): Long {
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            sdf.parse("${isoDate.take(10)} 23:59:59")?.time ?: Long.MAX_VALUE
        }.getOrDefault(Long.MAX_VALUE)
    }

    fun parseIsoMillis(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        // Normalize fractional seconds and timezone for SimpleDateFormat on API 24+
        val cleaned = iso.trim()
            .replace(" ", "T")
            .replace(Regex("\\.\\d+"), "")
            .replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
            .let { if (it.endsWith("Z")) it.dropLast(1) + "+0000" else it }

        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd"
        )
        for (pattern in patterns) {
            val result = runCatching {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                if (!pattern.endsWith("Z")) {
                    sdf.timeZone = TimeZone.getTimeZone("UTC")
                }
                sdf.parse(cleaned)?.time
            }.getOrNull()
            if (result != null) return result
        }
        return 0L
    }

    fun greetingByHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 11 -> "Selamat pagi"
            hour < 15 -> "Selamat siang"
            hour < 18 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }
}
