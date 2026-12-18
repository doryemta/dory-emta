package com.doryemta.app.util

import kotlin.math.roundToInt

/** المسافة: أقل من كيلو بالمتر، وأكتر من كيلو بالكيلومتر. */
fun formatDistance(meters: Double?): String? {
    if (meters == null) return null
    return if (meters < 1000) {
        "${meters.roundToInt()} م"
    } else {
        val km = meters / 1000.0
        val rounded = (km * 10).roundToInt() / 10.0
        val text = if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
        "$text كم"
    }
}

/** عمر البلاغ بالكلام العادي: "دلوقتي"، "من ١٠ دقايق"، "من ساعتين"، وبعد ساعتين "قديم". */
fun formatReportAge(timestamp: Long, now: Long, staleAfterMs: Long): String {
    val diff = (now - timestamp).coerceAtLeast(0L)
    if (diff > staleAfterMs) return "قديم"
    val minutes = (diff / 60000L).toInt()
    return when {
        minutes < 1 -> "دلوقتي"
        minutes < 60 -> "من ${minutesText(minutes)}"
        else -> {
            val hours = minutes / 60
            if (minutes % 60 >= 30) "من ${hoursText(hours)} ونص" else "من ${hoursText(hours)}"
        }
    }
}

private fun minutesText(minutes: Int): String = when {
    minutes == 1 -> "دقيقة"
    minutes == 2 -> "دقيقتين"
    minutes in 3..10 -> "$minutes دقايق"
    else -> "$minutes دقيقة"
}

private fun hoursText(hours: Int): String = when {
    hours == 1 -> "ساعة"
    hours == 2 -> "ساعتين"
    hours in 3..10 -> "$hours ساعات"
    else -> "$hours ساعة"
}

/** الوقت الباقي قبل ما يقدر يبعت بلاغ تاني لنفس المكان. */
fun cooldownText(remainingMs: Long): String {
    val minutes = (remainingMs / 60000L).toInt().coerceAtLeast(1)
    return "استنى $minutes دقيقة"
}
