package com.doryemta.app.data

import android.content.Context
import org.json.JSONObject
import java.util.UUID

/**
 * تخزين البلاغات والمفضلة على الجهاز نفسه (مفيش سيرفر).
 * البلاغ الواحد لكل مكان بيتحفظ بتاريخه، والمفضلة بتتحفظ كمجموعة أرقام أماكن.
 */
class ReportStore(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private var cachedReports: MutableMap<String, Report>? = null

    fun allReports(): Map<String, Report> {
        cachedReports?.let { return it.toMap() }
        val raw = prefs.getString(KEY_REPORTS, null)
        val result = mutableMapOf<String, Report>()
        if (!raw.isNullOrBlank()) {
            runCatching {
                val json = JSONObject(raw)
                for (placeId in json.keys()) {
                    val entry = json.optJSONObject(placeId) ?: continue
                    val value = ReportValue.fromKey(entry.optString(KEY_VALUE)) ?: continue
                    val timestamp = entry.optLong(KEY_TIMESTAMP, 0L)
                    if (timestamp <= 0L) continue
                    result[placeId] = Report(placeId, value, timestamp)
                }
            }
        }
        cachedReports = result
        return result.toMap()
    }

    fun lastReport(placeId: String): Report? = allReports()[placeId]

    fun saveReport(placeId: String, value: ReportValue, timestamp: Long): Report {
        val reports = (cachedReports ?: allReports().toMutableMap()).toMutableMap()
        val report = Report(placeId, value, timestamp)
        reports[placeId] = report
        cachedReports = reports
        prefs.edit().putString(KEY_REPORTS, toJson(reports)).apply()
        return report
    }

    fun favorites(): Set<String> =
        prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()

    fun isFavorite(placeId: String): Boolean = favorites().contains(placeId)

    fun toggleFavorite(placeId: String): Boolean {
        val current = favorites().toMutableSet()
        val added = if (current.contains(placeId)) {
            current.remove(placeId)
            false
        } else {
            current.add(placeId)
            true
        }
        prefs.edit().putStringSet(KEY_FAVORITES, current).apply()
        return added
    }

    fun clearReports() {
        cachedReports = mutableMapOf()
        prefs.edit().remove(KEY_REPORTS).apply()
    }

    /** معرّف عشوائي للتثبيت، بيتحفظ مع البلاغ المشترك عشان نعرف نمنع التكرار من نفس الجهاز. */
    fun deviceId(): String {
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_DEVICE_ID, generated).apply()
        return generated
    }

    /** آخر نسخة من البلاغات المشتركة، محفوظة عشان التطبيق يفتح وفيها بلاغات لو النت قطع. */
    fun remoteSnapshot(): Map<String, Report> = readReports(KEY_REMOTE_REPORTS)

    fun saveRemoteSnapshot(reports: Map<String, Report>) {
        prefs.edit().putString(KEY_REMOTE_REPORTS, toJson(reports)).apply()
    }

    private fun readReports(key: String): Map<String, Report> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        if (raw.isBlank()) return emptyMap()
        val result = mutableMapOf<String, Report>()
        runCatching {
            val json = JSONObject(raw)
            for (placeId in json.keys()) {
                val entry = json.optJSONObject(placeId) ?: continue
                val value = ReportValue.fromKey(entry.optString(KEY_VALUE)) ?: continue
                val timestamp = entry.optLong(KEY_TIMESTAMP, 0L)
                if (timestamp <= 0L) continue
                result[placeId] = Report(placeId, value, timestamp)
            }
        }
        return result
    }

    private fun toJson(reports: Map<String, Report>): String {
        val json = JSONObject()
        reports.forEach { (placeId, report) ->
            val entry = JSONObject()
            entry.put(KEY_VALUE, report.value.key)
            entry.put(KEY_TIMESTAMP, report.timestamp)
            json.put(placeId, entry)
        }
        return json.toString()
    }

    private companion object {
        const val PREFS_NAME = "dory_emta_reports"
        const val KEY_REPORTS = "reports"
        const val KEY_FAVORITES = "favorites"
        const val KEY_REMOTE_REPORTS = "remote_reports"
        const val KEY_DEVICE_ID = "device_id"
        const val KEY_VALUE = "v"
        const val KEY_TIMESTAMP = "t"
    }
}
