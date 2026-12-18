package com.doryemta.app.data

/**
 * قواعد البلاغات. منفصلة عن أي حاجة بتاعة أندرويد عشان تتختبر لوحدها.
 *
 * - البلاغ بيبان "قديم" بعد ساعتين.
 * - نفس الجهاز ميقدرش يبعت بلاغ جديد لنفس المكان قبل ما تعدي ساعة.
 * - البلاغ ميتقبلش غير لو المستخدم واقف جنب المكان (٣٠٠ متر أو أقل).
 */
object ReportRules {

    const val REPORT_TTL_MS: Long = 2 * 60 * 60 * 1000L
    const val REPORT_COOLDOWN_MS: Long = 60 * 60 * 1000L
    const val MAX_REPORT_DISTANCE_METERS: Double = 300.0

    fun isStale(timestamp: Long, now: Long): Boolean = now - timestamp > REPORT_TTL_MS

    fun cooldownRemainingMs(lastReportAt: Long?, now: Long): Long {
        if (lastReportAt == null) return 0L
        val remaining = REPORT_COOLDOWN_MS - (now - lastReportAt)
        return if (remaining > 0L) remaining else 0L
    }

    fun isWithinReportRange(meters: Double?): Boolean =
        meters != null && meters <= MAX_REPORT_DISTANCE_METERS

    fun isValidValue(kind: PlaceKind, value: ReportValue): Boolean = when (kind) {
        PlaceKind.ATM -> value == ReportValue.HAS_CASH || value == ReportValue.NO_CASH
        PlaceKind.BANK -> value == ReportValue.QUIET ||
            value == ReportValue.MEDIUM ||
            value == ReportValue.CROWDED
    }
}
