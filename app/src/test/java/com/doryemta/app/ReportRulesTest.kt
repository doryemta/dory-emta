package com.doryemta.app

import com.doryemta.app.data.PlaceKind
import com.doryemta.app.data.ReportRules
import com.doryemta.app.data.ReportValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportRulesTest {

    @Test
    fun report_goes_stale_after_two_hours() {
        val now = 10_000_000L
        assertFalse(ReportRules.isStale(now - 119 * 60 * 1000L, now))
        assertTrue(ReportRules.isStale(now - 121 * 60 * 1000L, now))
    }

    @Test
    fun cooldown_blocks_a_second_report_within_the_hour() {
        val now = 10_000_000L
        assertTrue(ReportRules.cooldownRemainingMs(now - 10 * 60 * 1000L, now) > 0L)
        assertEquals(0L, ReportRules.cooldownRemainingMs(now - 61 * 60 * 1000L, now))
        assertEquals(0L, ReportRules.cooldownRemainingMs(null, now))
    }

    @Test
    fun report_needs_to_be_close_to_the_place() {
        assertTrue(ReportRules.isWithinReportRange(120.0))
        assertFalse(ReportRules.isWithinReportRange(450.0))
        assertFalse(ReportRules.isWithinReportRange(null))
    }

    @Test
    fun values_match_place_kind() {
        assertTrue(ReportRules.isValidValue(PlaceKind.ATM, ReportValue.HAS_CASH))
        assertFalse(ReportRules.isValidValue(PlaceKind.ATM, ReportValue.CROWDED))
        assertTrue(ReportRules.isValidValue(PlaceKind.BANK, ReportValue.CROWDED))
        assertFalse(ReportRules.isValidValue(PlaceKind.BANK, ReportValue.HAS_CASH))
    }
}
