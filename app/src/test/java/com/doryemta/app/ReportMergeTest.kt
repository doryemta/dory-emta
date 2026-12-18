package com.doryemta.app

import com.doryemta.app.data.Report
import com.doryemta.app.data.ReportMerge
import com.doryemta.app.data.ReportRules
import com.doryemta.app.data.ReportValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportMergeTest {

    private fun report(placeId: String, value: ReportValue, timestamp: Long) =
        Report(placeId, value, timestamp)

    @Test
    fun newest_report_wins_for_the_same_place() {
        val now = 10_000_000L
        val merged = ReportMerge.latestPerPlace(
            listOf(
                report("atm-1", ReportValue.NO_CASH, now - 30_000L),
                report("atm-1", ReportValue.HAS_CASH, now - 5_000L),
                report("bank-2", ReportValue.CROWDED, now - 60_000L)
            )
        )
        assertEquals(ReportValue.HAS_CASH, merged.getValue("atm-1").value)
        assertEquals(ReportValue.CROWDED, merged.getValue("bank-2").value)
        assertEquals(2, merged.size)
    }

    @Test
    fun report_from_another_user_can_beat_the_local_one() {
        val now = 10_000_000L
        val local = mapOf("atm-1" to report("atm-1", ReportValue.NO_CASH, now - 40_000L))
        val shared = listOf(report("atm-1", ReportValue.HAS_CASH, now - 10_000L))
        val merged = ReportMerge.latestPerPlace(local.values + shared)
        assertEquals(ReportValue.HAS_CASH, merged.getValue("atm-1").value)
    }

    @Test
    fun old_reports_are_outside_the_read_window() {
        val now = 10_000_000L
        val reports = listOf(
            report("atm-1", ReportValue.HAS_CASH, now - 1_000L),
            report("atm-2", ReportValue.HAS_CASH, now - ReportMerge.READ_WINDOW_MS - 1_000L)
        )
        val recent = ReportMerge.recent(reports, now)
        assertEquals(1, recent.size)
        assertEquals("atm-1", recent.first().placeId)
    }

    @Test
    fun reports_from_the_future_are_ignored() {
        val now = 10_000_000L
        val reports = listOf(
            report("atm-1", ReportValue.HAS_CASH, now + ReportMerge.CLOCK_SKEW_MS + 60_000L),
            report("atm-2", ReportValue.HAS_CASH, now - 1_000L)
        )
        val recent = ReportMerge.recent(reports, now)
        assertEquals(1, recent.size)
        assertEquals("atm-2", recent.first().placeId)
    }

    @Test
    fun fresh_per_place_drops_stale_reports() {
        val now = 10_000_000L
        val merged = ReportMerge.freshPerPlace(
            listOf(
                report("atm-1", ReportValue.HAS_CASH, now - 1_000L),
                report("atm-2", ReportValue.NO_CASH, now - ReportRules.REPORT_TTL_MS - 1_000L)
            ),
            now
        )
        assertTrue(merged.containsKey("atm-1"))
        assertFalse(merged.containsKey("atm-2"))
    }

    @Test
    fun reports_without_a_timestamp_are_dropped() {
        val merged = ReportMerge.latestPerPlace(
            listOf(
                report("atm-1", ReportValue.HAS_CASH, 0L),
                report("atm-2", ReportValue.HAS_CASH, 10_000_000L)
            )
        )
        assertEquals(setOf("atm-2"), merged.keys)
    }
}
