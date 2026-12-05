package com.lawfirm.manager.util

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun LocalDate.toMillis(): Long = atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

object Fmt {
    /** Arabic language with Latin digits – clearer for legal numbers. */
    val locale: Locale = Locale.forLanguageTag("ar-EG-u-nu-latn")
    private val long = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale)
    private val short = DateTimeFormatter.ofPattern("d/M/yyyy", locale)
    private val number = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 }

    fun dateLong(d: LocalDate): String = long.format(d)
    fun date(d: LocalDate): String = short.format(d)
    fun date(millis: Long): String = short.format(millis.toLocalDate())
    fun dateLong(millis: Long): String = long.format(millis.toLocalDate())
    fun money(v: Double): String = number.format(v)
    fun percent(v: Double): String = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 }.format(v) + "%"
}
