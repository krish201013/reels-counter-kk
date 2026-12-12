package com.reelscounter.kk.ui

import com.reelscounter.kk.data.ReelEvent
import java.time.LocalDate
import java.time.format.TextStyle as DayStyle
import java.util.Locale

fun fmtMs(ms: Long): String {
    val m = ms / 60000
    return if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
}

/** Days in a row (up to 30, never before install) where the count stayed at or under the limit. */
fun streakOf(ev: List<ReelEvent>, today: Long, limit: Int, installDay: Long): Int {
    val counts = ev.groupingBy { it.day }.eachCount()
    var s = 0
    var d = today
    while (d >= installDay && d >= today - 29 && (counts[d] ?: 0) <= limit) { s++; d-- }
    return s
}

fun dayLabel(d: Long): String = LocalDate.ofEpochDay(d).dayOfWeek.getDisplayName(DayStyle.SHORT, Locale.getDefault())
