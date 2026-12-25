package com.kaiqiu.app.ui

import android.text.Html
import java.net.URLDecoder
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val EVENT_DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.CHINA)
private val DATE_ONLY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.CHINA)
private val COMPACT_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.CHINA)
private val CHINA_ZONE: ZoneId = ZoneId.of("Asia/Shanghai")

fun formatEventDate(raw: String): String {
    val value = raw.trim()
    if (value.isEmpty()) return "时间待定"
    val dateTime = runCatching { LocalDateTime.parse(value, EVENT_DATETIME_FORMATTER) }.getOrNull()
    if (dateTime != null) {
        val weekday = when (dateTime.dayOfWeek) {
            DayOfWeek.MONDAY -> "周一"
            DayOfWeek.TUESDAY -> "周二"
            DayOfWeek.WEDNESDAY -> "周三"
            DayOfWeek.THURSDAY -> "周四"
            DayOfWeek.FRIDAY -> "周五"
            DayOfWeek.SATURDAY -> "周六"
            DayOfWeek.SUNDAY -> "周日"
        }
        return "${dateTime.monthValue}月${dateTime.dayOfMonth}日 $weekday ${dateTime.hour.toString().padStart(2, '0')}:${
            dateTime.minute.toString().padStart(2, '0')
        }"
    }
    val date = runCatching { LocalDate.parse(value, DATE_ONLY_FORMATTER) }.getOrNull()
    if (date != null) return "${date.monthValue}月${date.dayOfMonth}日"
    return value
}

/** Compact date string, e.g. 2026-12-24 -> 12.24 */
fun formatShortDate(raw: String): String {
    val value = raw.trim()
    if (value.length < 10) return value
    val date = runCatching { LocalDate.parse(value.take(10), DATE_ONLY_FORMATTER) }.getOrNull() ?: return value
    return "${date.monthValue}.${date.dayOfMonth.toString().padStart(2, '0')}"
}

/** 20261224 -> 2026.12.24; used by the score trend chart. */
fun formatScoreDate(raw: String): String {
    val value = raw.trim()
    if (value.length >= 10 && value[4] == '-') return value.take(10).replace('-', '.')
    val compact = value.take(8)
    if (compact.length < 8) return compact
    return "${compact.substring(0, 4)}.${compact.substring(4, 6)}.${compact.substring(6, 8)}"
}

fun formatEpochTime(epochSeconds: Long?): String {
    if (epochSeconds == null || epochSeconds <= 0L) return ""
    return Instant.ofEpochSecond(epochSeconds).atZone(CHINA_ZONE)
        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.CHINA))
}

fun formatLocalDate(date: LocalDate?): String =
    date?.format(DateTimeFormatter.ofPattern("yyyy.MM.dd", Locale.CHINA)) ?: "不限"

fun formatPresetDateRange(start: LocalDate?, end: LocalDate?): String {
    if (start == null && end == null) return "不限日期"
    if (start != null && end != null) {
        if (start == end) return formatLocalDate(start)
        return "${start.monthValue}.${start.dayOfMonth} - ${end.monthValue}.${end.dayOfMonth}"
    }
    return formatLocalDate(start ?: end)
}

fun formatCount(value: Int): String {
    return when {
        value >= 100_000_000 -> String.format(Locale.CHINA, "%.1f亿", value / 100_000_000f)
        value >= 10_000 -> String.format(Locale.CHINA, "%.1f万", value / 10_000f)
        else -> value.toString()
    }
}

fun formatDistanceLabel(distance: String, juliKm: Double?): String {
    if (distance.isNotBlank()) return "距你 ${distance.trim()}"
    if (juliKm != null && juliKm >= 0 && juliKm.isFinite()) {
        return if (juliKm < 1.0) "距你 ${(juliKm * 1000).toInt()} 米" else String.format(Locale.CHINA, "距你 %.1f 公里", juliKm)
    }
    return ""
}

fun formatSigned(value: String): String {
    val text = value.trim()
    val number = text.toIntOrNull() ?: return text
    return if (number > 0) "+$number" else number.toString()
}

fun formatSignedInt(value: Int): String = if (value > 0) "+$value" else value.toString()

fun formatPrice(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return "免费"
    val number = text.toDoubleOrNull() ?: return "¥$text"
    if (abs(number) < 0.005) return "免费"
    if (number == number.toLong().toDouble()) return "¥${number.toLong()}"
    return "¥" + String.format(Locale.CHINA, "%.2f", number).trimEnd('0').trimEnd('.')
}

fun parseDateOnly(raw: String): LocalDate? =
    runCatching { LocalDate.parse(raw.take(10), DATE_ONLY_FORMATTER) }.getOrNull()

fun epochDayToLocalDate(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)

/** Decodes the legacy encodeURIComponent payload without turning '+' into a space. */
fun decodeEncodedText(raw: String): String {
    if (raw.isBlank()) return ""
    return runCatching { URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8") }.getOrDefault(raw)
}

/** The API stores event descriptions as URL-encoded HTML. Convert it to clean readable text. */
fun htmlDescriptionToText(encoded: String): String {
    if (encoded.isBlank()) return ""
    val decoded = decodeEncodedText(encoded)
    val withLineBreaks = decoded
        .replace(Regex("(?i)<br\\s*/?>"), "\n")
        .replace(Regex("(?i)</p\\s*>"), "\n\n")
        .replace(Regex("(?i)</(div|li|h[1-6])\\s*>"), "\n")
    val text = runCatching { Html.fromHtml(withLineBreaks, Html.FROM_HTML_MODE_LEGACY).toString() }
        .getOrDefault(withLineBreaks.replace(Regex("<[^>]+>"), ""))
    return text
        .replace('\u00A0', ' ')
        .replace("\r\n", "\n")
        .replace(Regex("[ \\t]+\\n"), "\n")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
}

fun LocalDate.toDisplayDate(): String = format(DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA))
