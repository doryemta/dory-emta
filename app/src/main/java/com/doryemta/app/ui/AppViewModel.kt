package com.doryemta.app.ui

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.doryemta.app.data.FirestoreReportSource
import com.doryemta.app.data.LocationTracker
import com.doryemta.app.data.Place
import com.doryemta.app.data.PlaceItem
import com.doryemta.app.data.PlaceKind
import com.doryemta.app.data.PlaceRepository
import com.doryemta.app.data.Report
import com.doryemta.app.data.ReportMerge
import com.doryemta.app.data.ReportRules
import com.doryemta.app.data.ReportStore
import com.doryemta.app.data.ReportValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** التابات اللي تحت: ماكينات، فروع، مفضلة. */
enum class Destination { ATM, BANK, FAVORITES }

enum class LocationState { UNKNOWN, GRANTED, DENIED }

data class UiState(
    val loading: Boolean = true,
    val destination: Destination = Destination.ATM,
    val selectedBank: String? = null,
    val selectedAreaId: String? = null,
    val query: String = "",
    val cashOnly: Boolean = false,
    val items: List<PlaceItem> = emptyList(),
    val banks: List<String> = emptyList(),
    val areas: List<Pair<String, String>> = emptyList(),
    val locationState: LocationState = LocationState.UNKNOWN,
    val userLocation: Pair<Double, Double>? = null,
    val now: Long = System.currentTimeMillis(),
    val message: String? = null,
    val locationsWithData: Int = 0
)

/** نتيجة محاولة إرسال بلاغ. */
sealed interface ReportAttempt {
    data object Success : ReportAttempt
    data class TooFar(val meters: Double) : ReportAttempt
    data class Cooldown(val remainingMs: Long) : ReportAttempt
    data object NoLocation : ReportAttempt
    data object WrongValue : ReportAttempt
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PlaceRepository(application)
    private val store = ReportStore(application)
    private val locationTracker = LocationTracker(application)

    /** البلاغات المشتركة اللي جاية من Firestore (آخر نسخة مقروءة). */
    private var sharedReports: Map<String, Report> = emptyMap()
    private val remote = FirestoreReportSource(application)
    private var lastRemoteRefresh = 0L
    private var offlineNotified = false

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var places: List<Place> = emptyList()

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { repository.loadPlaces() }
            places = loaded
            val banks = loaded.map { it.bank }.distinct().sorted()
            val areas = loaded.map { it.areaId to it.area }.distinct().sortedBy { it.first }
            _state.value = _state.value.copy(
                loading = false,
                banks = banks,
                areas = areas
            )
            sharedReports = withContext(Dispatchers.IO) { store.remoteSnapshot() }
            recompute()
            if (locationTracker.hasPermission()) {
                requestLocation()
            }
            refreshSharedReports()
        }
    }

    fun selectDestination(destination: Destination) {
        _state.value = _state.value.copy(destination = destination)
        recompute()
    }

    fun selectBank(bank: String?) {
        _state.value = _state.value.copy(selectedBank = bank)
        recompute()
    }

    fun selectArea(areaId: String?) {
        _state.value = _state.value.copy(selectedAreaId = areaId)
        recompute()
    }

    fun setQuery(query: String) {
        _state.value = _state.value.copy(query = query)
        recompute()
    }

    fun toggleCashOnly() {
        _state.value = _state.value.copy(cashOnly = !_state.value.cashOnly)
        recompute()
    }

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            requestLocation()
        } else {
            _state.value = _state.value.copy(locationState = LocationState.DENIED)
        }
    }

    fun requestLocation() {
        if (!locationTracker.hasPermission()) {
            _state.value = _state.value.copy(locationState = LocationState.DENIED)
            return
        }
        locationTracker.requestSingleUpdate { location ->
            applyLocation(location)
        }
    }

    private fun applyLocation(location: Location?) {
        if (location == null) {
            _state.value = _state.value.copy(
                locationState = LocationState.DENIED,
                message = "معرفناش نجيب موقعك. الترتيب بالأقرب شغال لما الموقع يفتح."
            )
            return
        }
        _state.value = _state.value.copy(
            locationState = LocationState.GRANTED,
            userLocation = location.latitude to location.longitude
        )
        recompute()
    }

    fun toggleFavorite(placeId: String) {
        val added = store.toggleFavorite(placeId)
        _state.value = _state.value.copy(
            message = if (added) "اتضاف للمفضلة" else "اتشال من المفضلة"
        )
        recompute()
    }

    fun submitReport(place: Place, value: ReportValue): ReportAttempt {
        val current = _state.value
        val now = System.currentTimeMillis()
        if (!ReportRules.isValidValue(place.kind, value)) return ReportAttempt.WrongValue

        val meters = distanceTo(place, current.userLocation)
        if (meters == null) return ReportAttempt.NoLocation
        if (!ReportRules.isWithinReportRange(meters)) return ReportAttempt.TooFar(meters)

        val last = store.lastReport(place.id)
        val remaining = ReportRules.cooldownRemainingMs(last?.timestamp, now)
        if (remaining > 0L) return ReportAttempt.Cooldown(remaining)

        val saved = store.saveReport(place.id, value, now)
        remote.publish(saved, store.deviceId())
        recompute()
        _state.value = _state.value.copy(message = "اتسجل بلاغك. شكرًا!")
        return ReportAttempt.Success
    }

    fun tick() {
        val now = System.currentTimeMillis()
        _state.value = _state.value.copy(now = now)
        if (now - lastRemoteRefresh > SHARED_REFRESH_MS) refreshSharedReports()
        recompute()
    }

    /**
     * بيقرا البلاغات المشتركة من Firestore. لو النت قطع أو القراءة فشلت، التطبيق بيكمل
     * بآخر نسخة محفوظة على الجهاز (مش بيقف ومش بيعرض شاشة فاضية).
     */
    fun refreshSharedReports() {
        if (!remote.isAvailable) return
        lastRemoteRefresh = System.currentTimeMillis()
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val fetched = withContext(Dispatchers.IO) {
                remote.fetchRecent(now - ReportMerge.READ_WINDOW_MS)
            }
            if (fetched == null) {
                if (!offlineNotified) {
                    offlineNotified = true
                    _state.value = _state.value.copy(
                        message = "مفيش نت دلوقتي. بتشوف آخر بلاغات محفوظة على الجهاز."
                    )
                }
                recompute()
                return@launch
            }
            offlineNotified = false
            val merged = ReportMerge.latestPerPlace(ReportMerge.recent(fetched, now))
            sharedReports = merged
            withContext(Dispatchers.IO) { store.saveRemoteSnapshot(merged) }
            recompute()
        }
    }

    fun showMessage(text: String) {
        _state.value = _state.value.copy(message = text)
    }

    fun consumeMessage() {
        if (_state.value.message != null) {
            _state.value = _state.value.copy(message = null)
        }
    }

    fun placeById(placeId: String): Place? = places.firstOrNull { it.id == placeId }

    private fun recompute() {
        val current = _state.value
        val reports = ReportMerge.latestPerPlace(store.allReports().values + sharedReports.values)
        val favorites = store.favorites()
        val now = current.now

        val filtered = places.filter { place ->
            val matchesDestination = when (current.destination) {
                Destination.ATM -> place.kind == PlaceKind.ATM
                Destination.BANK -> place.kind == PlaceKind.BANK
                Destination.FAVORITES -> favorites.contains(place.id)
            }
            if (!matchesDestination) return@filter false

            val bank = current.selectedBank
            if (bank != null && place.bank != bank) return@filter false

            val areaId = current.selectedAreaId
            if (areaId != null && place.areaId != areaId) return@filter false

            if (current.query.isNotBlank()) {
                val needle = current.query.trim()
                val haystack = "${place.name} ${place.bank} ${place.address} ${place.nameEn}"
                if (!haystack.contains(needle, ignoreCase = true)) return@filter false
            }

            if (current.cashOnly) {
                val report = reports[place.id] ?: return@filter false
                if (report.value != ReportValue.HAS_CASH) return@filter false
                if (ReportRules.isStale(report.timestamp, now)) return@filter false
            }
            true
        }

        val items = filtered.map { place ->
            val report = reports[place.id]
            PlaceItem(
                place = place,
                meters = distanceTo(place, current.userLocation),
                report = report,
                favorite = favorites.contains(place.id),
                reportIsStale = report != null && ReportRules.isStale(report.timestamp, now)
            )
        }.sortedWith(
            compareBy<PlaceItem> { it.meters ?: Double.MAX_VALUE }
                .thenBy { it.place.areaId }
                .thenBy { it.place.bank }
                .thenBy { it.place.name }
        )

        _state.value = current.copy(
            items = items,
            locationsWithData = items.count { it.report != null && !it.reportIsStale }
        )
    }

    private fun distanceTo(place: Place, user: Pair<Double, Double>?): Double? {
        if (user == null) return null
        return haversineMeters(user.first, user.second, place.latitude, place.longitude)
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadius = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * asin(min(1.0, sqrt(a)))
        return earthRadius * c
    }

    fun latestReport(placeId: String): Report? =
        ReportMerge.latestPerPlace(store.allReports().values + sharedReports.values)[placeId]

    private companion object {
        /** كل قد إيه نعيد قراءة البلاغات المشتركة. */
        const val SHARED_REFRESH_MS = 3 * 60 * 1000L
    }
}
