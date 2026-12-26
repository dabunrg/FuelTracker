package kz.fueltracker.ui

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Интерфейс тілі. Телефон ағылшынша болса да, күн мен сан интерфейс тілінде шығады. */
var appLocale: Locale = Locale.getDefault()

fun formatDate(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(appLocale))

fun formatShortDate(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("dd.MM", appLocale))

fun formatMonth(month: YearMonth): String = month.format(DateTimeFormatter.ofPattern("LLL", appLocale))

fun formatNumber(value: Double, digits: Int = 1): String = "%,.${digits}f".format(appLocale, value)

fun formatNumber(value: Int): String = "%,d".format(appLocale, value)
