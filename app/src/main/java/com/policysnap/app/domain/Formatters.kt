package com.policysnap.app.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val indianLocale = Locale("en", "IN")

    /**
     * Formats an amount using Indian numbering (e.g., ₹1,25,000 or ₹12,500.50).
     */
    fun formatInr(amount: Double, includeSymbol: Boolean = true): String {
        val negative = amount < 0
        val absValue = abs(amount)
        val hasDecimals = abs(absValue - absValue.toLong()) > 0.004
        val wholePart = absValue.toLong()
        val wholeFormatted = formatIndianGrouping(wholePart)
        val numberStr = if (hasDecimals) {
            val dec = DecimalFormat(".00", DecimalFormatSymbols(Locale.US)).format(absValue - wholePart)
            "$wholeFormatted$dec"
        } else {
            wholeFormatted
        }
        val prefix = when {
            negative && includeSymbol -> "-₹"
            negative -> "-"
            includeSymbol -> "₹"
            else -> ""
        }
        return "$prefix$numberStr"
    }

    private fun formatIndianGrouping(number: Long): String {
        val s = number.toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        val rest = s.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in rest.length - 1 downTo 0) {
            sb.append(rest[i])
            count++
            if (count == 2 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        return "${sb.reverse()},$lastThree"
    }

    fun formatDateTime(timestampMs: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", indianLocale)
        return sdf.format(Date(timestampMs))
    }

    fun formatShortDate(timestampMs: Long): String {
        val sdf = SimpleDateFormat("dd MMM", indianLocale)
        return sdf.format(Date(timestampMs))
    }

    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0].first()}${parts[1].first()}".uppercase()
        }
    }

    fun parseAmountInput(input: String): Double? {
        val cleaned = input
            .replace("₹", "")
            .replace("INR", "", ignoreCase = true)
            .replace("Rs.", "", ignoreCase = true)
            .replace("Rs", "", ignoreCase = true)
            .replace(",", "")
            .replace(" ", "")
            .trim()
        return cleaned.toDoubleOrNull()?.takeIf { it >= 0.0 }
    }

    fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuotes) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }
}
