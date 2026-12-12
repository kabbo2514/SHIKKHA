package com.nctb.learn.ui.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** ISO timestamps from Supabase: 2026-12-04T21:35:00.123456+00:00 */
fun parseIso(iso: String?): Date? {
    if (iso.isNullOrBlank()) return null
    val head = iso.take(19)
    return runCatching {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        fmt.parse(head)
    }.getOrNull()
}

fun dayKey(date: Date?): String {
    if (date == null) return ""
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(date)
}

fun dayKeyOf(iso: String?): String = dayKey(parseIso(iso))

fun LocalDayLabel(date: Date?): String {
    if (date == null) return ""
    val fmt = SimpleDateFormat("EEE d MMM", Locale.US)
    return fmt.format(date)
}

fun fmtClock(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    val m = s / 60
    val r = s % 60
    return "%02d:%02d".format(m, r)
}

fun fmtNum(n: Long): String = "%,d".format(n)

fun fmtNum(n: Int): String = fmtNum(n.toLong())

fun timeAgo(iso: String?): String {
    val date = parseIso(iso) ?: return "just now"
    val diff = (System.currentTimeMillis() - date.time) / 1000
    return when {
        diff < 60 -> "just now"
        diff < 3600 -> "${diff / 60}m ago"
        diff < 86_400 -> "${diff / 3600}h ago"
        diff < 604_800 -> "${diff / 86_400}d ago"
        else -> {
            val fmt = SimpleDateFormat("d MMM", Locale.US)
            fmt.format(date)
        }
    }
}

fun greetingForHour(hour: Int): String = when {
    hour < 12 -> "Good morning"
    hour < 17 -> "Good afternoon"
    else -> "Good evening"
}

fun todayLong(): String {
    val fmt = SimpleDateFormat("EEEE, d MMMM", Locale.US)
    return fmt.format(Date())
}

/** Current local hour. */
fun currentHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

/** Consecutive-day streak from a set of yyyy-MM-dd keys (today or yesterday may start it). */
fun streakFromDays(days: Set<String>): Int {
    if (days.isEmpty()) return 0
    val cal = Calendar.getInstance()
    if (!days.contains(dayKey(cal.time))) {
        cal.add(Calendar.DAY_OF_YEAR, -1)
        if (!days.contains(dayKey(cal.time))) return 0
    }
    var count = 0
    while (days.contains(dayKey(cal.time))) {
        count++
        cal.add(Calendar.DAY_OF_YEAR, -1)
    }
    return count
}
