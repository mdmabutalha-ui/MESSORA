package com.talha.messmanager.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs

object DateUtils {
    private val fmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

    fun today(): Long = LocalDate.now().toEpochDay()

    fun format(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(fmt)

    fun monthStart(epochDay: Long): Long =
        LocalDate.ofEpochDay(epochDay).withDayOfMonth(1).toEpochDay()

    fun monthEnd(epochDay: Long): Long =
        LocalDate.ofEpochDay(epochDay).with(TemporalAdjusters.lastDayOfMonth()).toEpochDay()
}

/** start/end null mane "shuru theke / shesh porjonto" */
data class DateRange(val start: Long?, val end: Long?) {
    companion object {
        fun currentMonth(): DateRange {
            val t = DateUtils.today()
            return DateRange(DateUtils.monthStart(t), DateUtils.monthEnd(t))
        }
        fun all() = DateRange(null, null)
    }
}

/** 1234.5 -> ৳1,234.50 */
fun Double.money(): String {
    val v = if (abs(this) < 0.005) 0.0 else this
    return "৳" + String.format(Locale.US, "%,.2f", v)
}

/** 3.0 -> "3", 2.5 -> "2.5" */
fun Double.count(): String =
    if (this % 1.0 == 0.0) this.toLong().toString() else String.format(Locale.US, "%.1f", this)
