package com.doryemta.app.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat

/**
 * بيجيب موقع المستخدم مرة واحدة بس، من غير أي مكتبات خارجية.
 * لو مفيش إذن أو مفيش موقع معروف بيرجع null، والتطبيق بيكمل من غير ترتيب بالأقرب.
 */
class LocationTracker(private val context: Context) {

    fun hasPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun lastKnownLocation(): Location? {
        if (!hasPermission()) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        var best: Location? = null
        for (provider in listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )) {
            val location = runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
                ?: continue
            if (best == null || location.time > best.time) best = location
        }
        return best
    }

    /** بيطلب تحديث واحد، ولو مفيش نتيجة في ١٥ ثانية بيرجع آخر موقع معروف. */
    fun requestSingleUpdate(onResult: (Location?) -> Unit) {
        if (!hasPermission()) {
            onResult(null)
            return
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (manager == null) {
            onResult(lastKnownLocation())
            return
        }
        val provider = when {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> null
        }
        if (provider == null) {
            onResult(lastKnownLocation())
            return
        }

        val handler = Handler(Looper.getMainLooper())
        var delivered = false

        fun finish(location: Location?) {
            if (delivered) return
            delivered = true
            handler.removeCallbacksAndMessages(null)
            onResult(location)
        }

        val listener = object : android.location.LocationListener {
            override fun onLocationChanged(location: Location) = finish(location)
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }

        runCatching {
            manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
        }.onFailure {
            finish(lastKnownLocation())
            return
        }

        handler.postDelayed({
            runCatching { manager.removeUpdates(listener) }
            finish(lastKnownLocation())
        }, LOCATION_TIMEOUT_MS)
    }

    private companion object {
        const val LOCATION_TIMEOUT_MS = 15_000L
    }
}
