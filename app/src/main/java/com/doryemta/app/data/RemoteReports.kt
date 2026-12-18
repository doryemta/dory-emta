package com.doryemta.app.data

import android.content.Context
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * البلاغات المشتركة بين المستخدمين على Firestore.
 *
 * - القراءة متاحة للكل، والكتابة بس «إنشاء» بلاغ جديد: محدش يقدر يعدّل أو يمسح بلاغ حد تاني
 *   (قواعد الأمان في `firestore.rules`).
 * - لو النت قطع، Firestore بيحفظ الكتابة في الطابور ويرفعها لما النت يرجع، والقراءة
 *   بترجع آخر نسخة محفوظة على الجهاز.
 * - لو Firebase مش متظبط أصلًا (مفيش `google-services.json`)، [isAvailable] بتبقى false
 *   والتطبيق بيكمل ببلاغات الجهاز بس.
 */
class FirestoreReportSource(context: Context) {

    private val appContext = context.applicationContext

    private val db: FirebaseFirestore? = runCatching {
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        FirebaseFirestore.getInstance().apply {
            firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
        }
    }.onFailure { error ->
        Log.w(TAG, "Firestore مش متاح، هنشتغل ببلاغات الجهاز", error)
    }.getOrNull()

    val isAvailable: Boolean get() = db != null

    /** بيقرا البلاغات اللي اتعملت بعد [sinceMs] (الأحدث الأول). بيرجع null لو القراءة فشلت. */
    suspend fun fetchRecent(sinceMs: Long, limit: Long = FETCH_LIMIT): List<Report>? {
        val firestore = db ?: return null
        val snapshot = runCatching {
            firestore.collection(COLLECTION)
                .whereGreaterThan(FIELD_TIME, sinceMs)
                .orderBy(FIELD_TIME, Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .awaitResult()
        }.onFailure { error ->
            Log.w(TAG, "قراءة البلاغات المشتركة فشلت", error)
        }.getOrNull() ?: return null

        return snapshot.documents.mapNotNull { doc ->
            val placeId = doc.getString(FIELD_PLACE_ID)
            val value = ReportValue.fromKey(doc.getString(FIELD_VALUE) ?: "")
            val timestamp = doc.getLong(FIELD_TIME)
            if (placeId.isNullOrBlank() || value == null || timestamp == null || timestamp <= 0L) {
                null
            } else {
                Report(placeId, value, timestamp)
            }
        }
    }

    /**
     * بيبعت بلاغ جديد. لو الجهاز أوفلاين Firestore بيحفظه ويبعته لما النت يرجع،
     * فمفيش داعي نوقف المستخدم أو نرجّع رسالة خطأ.
     */
    fun publish(report: Report, deviceId: String) {
        val firestore = db ?: return
        val data = mapOf(
            FIELD_PLACE_ID to report.placeId,
            FIELD_VALUE to report.value.key,
            FIELD_TIME to report.timestamp,
            FIELD_DEVICE_ID to deviceId
        )
        firestore.collection(COLLECTION).add(data).addOnFailureListener { error ->
            Log.w(TAG, "رفع البلاغ المشترك فشل", error)
        }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            if (task.isSuccessful) {
                continuation.resume(task.result)
            } else {
                continuation.resumeWithException(
                    task.exception ?: IllegalStateException("Firestore task failed")
                )
            }
        }
    }

    private companion object {
        const val TAG = "DoryEmtaFirestore"
        const val COLLECTION = "reports"
        const val FIELD_PLACE_ID = "placeId"
        const val FIELD_VALUE = "value"
        const val FIELD_TIME = "reportedAt"
        const val FIELD_DEVICE_ID = "deviceId"
        const val FETCH_LIMIT = 500L
    }
}
