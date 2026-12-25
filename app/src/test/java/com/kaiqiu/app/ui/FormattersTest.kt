package com.kaiqiu.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FormattersTest {
    @Test
    fun eventDate_isHumanReadableWithChineseWeekday() {
        assertEquals("12月24日 周四 18:30", formatEventDate("2026-12-24 18:30"))
        assertEquals("1月9日 周六 08:30", formatEventDate("2027-01-09 08:30"))
        assertEquals("12月24日", formatEventDate("2026-12-24"))
        assertEquals("时间待定", formatEventDate(""))
        assertEquals("自定义时间", formatEventDate("自定义时间"))
    }

    @Test
    fun shortAndScoreDates_useExpectedPatterns() {
        assertEquals("12.24", formatShortDate("2026-12-24 18:30"))
        assertEquals("2026.12.24", formatScoreDate("20261224"))
        assertEquals("2026.12.24", formatScoreDate("2026-12-24"))
        assertEquals("未知", formatScoreDate("未知"))
    }

    @Test
    fun epochFormatter_usesChinaTimeZone() {
        assertEquals("10:30", formatEpochTime(1798079400L))
        assertEquals("", formatEpochTime(null))
        assertEquals("", formatEpochTime(0L))
    }

    @Test
    fun countsDistanceAndSignedNumbers_areCompact() {
        assertEquals("16.6万", formatCount(165917))
        assertEquals("9460", formatCount(9460))
        assertEquals("1.2亿", formatCount(120_000_000))
        assertEquals("距你 123公里", formatDistanceLabel("123公里", 123.0))
        assertEquals("距你 3.5 公里", formatDistanceLabel("", 3.456))
        assertEquals("距你 500 米", formatDistanceLabel("", 0.5))
        assertEquals("", formatDistanceLabel("", null))

        assertEquals("+23", formatSigned("23"))
        assertEquals("-4", formatSigned("-4"))
        assertEquals("0", formatSigned("0"))
        assertEquals("尚未计算", formatSigned("尚未计算"))
        assertEquals("+23", formatSignedInt(23))
    }

    @Test
    fun prices_areFriendly() {
        assertEquals("¥35", formatPrice("35.00"))
        assertEquals("免费", formatPrice("0"))
        assertEquals("免费", formatPrice("0.00"))
        assertEquals("免费", formatPrice(""))
        assertEquals("¥12.5", formatPrice("12.5"))
    }

    @Test
    fun presetDateRange_andSingleDates_readNaturally() {
        val start = LocalDate.of(2026, 12, 24)
        val end = LocalDate.of(2026, 12, 26)
        assertEquals("不限日期", formatPresetDateRange(null, null))
        assertEquals("2026.12.24", formatPresetDateRange(start, start))
        assertEquals("12.24 - 12.26", formatPresetDateRange(start, end))
        assertEquals("2026.12.24", formatLocalDate(start))
    }

    @Test
    fun urlEncodedText_preservesPlusAndDecodesChinese() {
        assertEquals("开球+网", decodeEncodedText("%E5%BC%80%E7%90%83+%E7%BD%91"))
        assertEquals("", decodeEncodedText(""))
        assertEquals("plain", decodeEncodedText("plain"))
    }
}
