package com.warmap.shared.util

import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt

fun todayDate(): LocalDate =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

fun currentTime(): LocalTime =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).time

fun LocalDate.plusDaysCompat(days: Int): LocalDate =
    this.plus(DatePeriod(days = days))

fun LocalDate.minusDaysCompat(days: Int): LocalDate =
    this.minus(DatePeriod(days = days))

fun LocalDate.dayOfYearCompat(): Int =
    LocalDate(year, 1, 1).daysUntil(this) + 1

fun isLeapYearCompat(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

fun daysInMonthCompat(year: Int, monthNumber: Int): Int = when (monthNumber) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (isLeapYearCompat(year)) 29 else 28
    else -> 30
}

fun LocalDate.withMonthDayCompat(month: Int, day: Int): LocalDate =
    LocalDate(year, month, day.coerceIn(1, daysInMonthCompat(year, month)))

fun LocalDate.plusMonthsCompat(months: Int): LocalDate {
    val totalMonths = (year * 12 + (monthNumber - 1)) + months
    val newYear = totalMonths.floorDiv(12)
    val newMonth = totalMonths.mod(12) + 1
    return LocalDate(newYear, newMonth, dayOfMonth.coerceAtMost(daysInMonthCompat(newYear, newMonth)))
}

fun LocalDate.dowIsoNumber(): Int = dayOfWeek.isoDayNumber // 1=Mon .. 7=Sun

private val MonthFullNames = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

private val DowFullNames = listOf(
    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
)

fun monthFullName(monthNumber: Int): String =
    MonthFullNames.getOrElse(monthNumber - 1) { "January" }

fun monthShortUpper(monthNumber: Int): String =
    monthFullName(monthNumber).take(3).uppercase()

fun LocalDate.dowFullName(): String =
    DowFullNames.getOrElse(dowIsoNumber() - 1) { "Monday" }

fun format1Decimal(value: Float): String {
    val tenths = (value * 10f).roundToInt()
    val whole = tenths / 10
    val frac = kotlin.math.abs(tenths % 10)
    return "$whole.$frac%"
}
