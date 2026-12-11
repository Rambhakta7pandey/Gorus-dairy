package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DairyFormat {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false
    }
    private val shortLabelFormat = SimpleDateFormat("MM/dd", Locale.US)
    private val moneyFormat = DecimalFormat("#,##0.00")
    private val litreFormat = DecimalFormat("#,##0.##")

    fun todayDate(): String = dateFormat.format(Date())

    fun currentMonthPrefix(): String = todayDate().substring(0, 7)

    fun daysAgo(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return dateFormat.format(cal.time)
    }

    fun lastNDays(days: Int): List<String> {
        return (days - 1 downTo 0).map { offset -> daysAgo(offset) }
    }

    fun shortDateLabel(yyyyMmDd: String): String {
        return try {
            val parsed = dateFormat.parse(yyyyMmDd) ?: return yyyyMmDd
            shortLabelFormat.format(parsed)
        } catch (_: Exception) {
            yyyyMmDd
        }
    }

    fun isValidDate(yyyyMmDd: String): Boolean {
        if (!Regex("""^\d{4}-\d{2}-\d{2}$""").matches(yyyyMmDd)) return false
        return try {
            dateFormat.parse(yyyyMmDd) != null
        } catch (_: Exception) {
            false
        }
    }

    fun formatMoney(amount: Double, symbol: String = "Rs."): String {
        val sign = if (amount < 0) "-" else ""
        return "$sign$symbol ${moneyFormat.format(kotlin.math.abs(amount))}"
    }

    fun formatLitres(litres: Double, unit: String = "L"): String {
        return "${litreFormat.format(litres)} $unit"
    }

    fun isWithinRange(dateStr: String, from: String, to: String): Boolean {
        if (from.isNotBlank() && dateStr < from) return false
        if (to.isNotBlank() && dateStr > to) return false
        return true
    }
}
