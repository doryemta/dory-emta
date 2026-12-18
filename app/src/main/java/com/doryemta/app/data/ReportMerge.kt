package com.doryemta.app.data

/**
 * دمج بلاغات الجهاز مع البلاغات اللي جاية من Firestore (بلاغات المستخدمين التانيين).
 * القواعد نفسها: لكل مكان بنعرض أحدث بلاغ، والبلاغ بيبقى قديم بعد ساعتين.
 * منطق نضيف من غير أي حاجة بتاعة أندرويد عشان يتختبر لوحده.
 */
object ReportMerge {

    /** أقدم بلاغ ممكن نعتبره لسه مفيد (٦ ساعات) — الأقدم من كده مش بيتحمّل أصلًا. */
    const val READ_WINDOW_MS: Long = 6 * 60 * 60 * 1000L

    /** هامش فروق ساعات الموبايلات، عشان بلاغ بساعة غلط ميعتبرش «من المستقبل». */
    const val CLOCK_SKEW_MS: Long = 10 * 60 * 1000L

    /** بترجع أحدث بلاغ لكل مكان. لو في بلاغين بنفس اللحظة، اللي جاي الأول بيفضل. */
    fun latestPerPlace(reports: Iterable<Report>): Map<String, Report> {
        val result = mutableMapOf<String, Report>()
        reports.forEach { report ->
            if (report.timestamp <= 0L) return@forEach
            val current = result[report.placeId]
            if (current == null || report.timestamp > current.timestamp) {
                result[report.placeId] = report
            }
        }
        return result
    }

    /** البلاغات اللي لسه في نافذة القراءة: مش أقدم من النافذة، ومش من المستقبل. */
    fun recent(reports: Iterable<Report>, now: Long, windowMs: Long = READ_WINDOW_MS): List<Report> =
        reports.filter { report ->
            report.timestamp > 0L &&
                now - report.timestamp <= windowMs &&
                report.timestamp <= now + CLOCK_SKEW_MS
        }

    /** البلاغات اللي لسه طازة (أقل من ساعتين) لكل مكان. */
    fun freshPerPlace(reports: Iterable<Report>, now: Long): Map<String, Report> =
        latestPerPlace(reports).filterValues { !ReportRules.isStale(it.timestamp, now) }
}
