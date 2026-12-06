package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object CurrencyUtils {
    private val indianSymbols = DecimalFormatSymbols(Locale("en", "IN"))

    fun formatPaise(paise: Long, includeSymbol: Boolean = true): String {
        val absRupees = BigDecimal(kotlin.math.abs(paise)).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        val formatted = formatIndianDecimal(absRupees)
        val prefix = when {
            paise < 0 -> if (includeSymbol) "-₹" else "-"
            includeSymbol -> "₹"
            else -> ""
        }
        return "$prefix$formatted"
    }

    fun formatIndianDecimal(amount: BigDecimal): String {
        val scaled = amount.setScale(2, RoundingMode.HALF_UP)
        val plain = scaled.toPlainString()
        val parts = plain.split(".")
        val intPart = parts[0]
        val decPart = if (parts.size > 1) parts[1] else "00"

        val groupedInt = if (intPart.length <= 3) {
            intPart
        } else {
            val lastThree = intPart.takeLast(3)
            val rest = intPart.dropLast(3)
            val restGrouped = rest.reversed().chunked(2).joinToString(",").reversed()
            "$restGrouped,$lastThree"
        }
        return if (decPart == "00") groupedInt else "$groupedInt.$decPart"
    }

    fun formatPaiseFullDecimals(paise: Long): String {
        val absRupees = BigDecimal(kotlin.math.abs(paise)).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        val df = DecimalFormat("#,##0.00", indianSymbols)
        val num = df.format(absRupees)
        return if (paise < 0) "-₹$num" else "₹$num"
    }

    fun parseRupeesToPaise(input: String): Long? {
        val clean = input.trim().replace(",", "").replace("₹", "")
        if (clean.isEmpty()) return null
        return try {
            val bd = BigDecimal(clean)
            if (bd < BigDecimal.ZERO) return null
            bd.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun parseSignedRupeesToPaise(input: String): Long? {
        val clean = input.trim().replace(",", "").replace("₹", "")
        if (clean.isEmpty()) return null
        return try {
            val bd = BigDecimal(clean)
            bd.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun paiseToEditableString(paise: Long): String {
        if (paise == 0L) return ""
        val bd = BigDecimal(paise).divide(BigDecimal(100), 2, RoundingMode.HALF_UP).stripTrailingZeros()
        return bd.toPlainString()
    }

    fun computeTaxPaise(taxableAmountPaise: Long, gstPercent: Long): Long {
        if (taxableAmountPaise <= 0L || gstPercent <= 0L) return 0L
        return BigDecimal(taxableAmountPaise)
            .multiply(BigDecimal(gstPercent))
            .divide(BigDecimal(100), 0, RoundingMode.HALF_UP)
            .longValueExact()
    }
}

object DateUtils {
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    private val dateOnlyFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val shortDateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())

    fun formatDateTime(millis: Long): String = dateTimeFormat.format(Date(millis))
    fun formatDate(millis: Long): String = dateOnlyFormat.format(Date(millis))
    fun formatShortDate(millis: Long): String = shortDateFormat.format(Date(millis))

    fun startOfTodayMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun startOfWeekMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun startOfMonthMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
