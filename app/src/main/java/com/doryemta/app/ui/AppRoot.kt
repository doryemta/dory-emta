package com.doryemta.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.doryemta.app.data.PlaceItem
import com.doryemta.app.data.PlaceKind
import com.doryemta.app.data.ReportRules
import com.doryemta.app.ui.components.FilterBar
import com.doryemta.app.ui.components.PlaceCard
import com.doryemta.app.ui.components.ReportSheet
import com.doryemta.app.ui.theme.GreyMuted
import com.doryemta.app.util.cooldownText
import com.doryemta.app.util.formatDistance
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(viewModel: AppViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var reportTarget by remember { mutableStateOf<PlaceItem?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        viewModel.onLocationPermissionResult(result.values.any { granted -> granted })
    }

    LaunchedEffect(Unit) {
        if (state.locationState == LocationState.UNKNOWN && !hasLocationPermission(context)) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            viewModel.tick()
        }
    }

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = "دوري امتي", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "بلاغات الناس عن الماكينات والفروع",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.requestLocation() }) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "حدّث موقعي"
                        )
                    }
                    IconButton(onClick = { shareFeedback(context) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "ابعت اقتراح أو شكوى"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = state.destination == Destination.ATM,
                    onClick = { viewModel.selectDestination(Destination.ATM) },
                    icon = { Icon(Icons.Filled.Place, contentDescription = null) },
                    label = { Text("ماكينات") }
                )
                NavigationBarItem(
                    selected = state.destination == Destination.BANK,
                    onClick = { viewModel.selectDestination(Destination.BANK) },
                    icon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                    label = { Text("فروع") }
                )
                NavigationBarItem(
                    selected = state.destination == Destination.FAVORITES,
                    onClick = { viewModel.selectDestination(Destination.FAVORITES) },
                    icon = { Icon(Icons.Filled.Favorite, contentDescription = null) },
                    label = { Text("المفضلة") }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp)
        ) {
            FilterBar(
                state = state,
                onQueryChange = viewModel::setQuery,
                onBankSelected = viewModel::selectBank,
                onAreaSelected = viewModel::selectArea,
                onToggleCashOnly = viewModel::toggleCashOnly
            )

            if (state.loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp)
            ) {
                Text(
                    text = if (state.userLocation != null) {
                        "الأقرب الأول · ${state.items.size} مكان"
                    } else {
                        "${state.items.size} مكان · فعّل الموقع للترتيب بالأقرب"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = GreyMuted
                )
            }

            if (state.items.isEmpty() && !state.loading) {
                EmptyState(destination = state.destination)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = state.items, key = { it.place.id }) { item ->
                        PlaceCard(
                            item = item,
                            now = state.now,
                            onReport = { reportTarget = item },
                            onDirections = { openDirections(context, item) },
                            onToggleFavorite = { viewModel.toggleFavorite(item.place.id) },
                            modifier = Modifier.padding(bottom = 0.dp)
                        )
                    }
                    item {
                        Text(
                            text = "بيانات الأماكن من OpenStreetMap (ODbL) — الإحداثيات تقريبية على مستوى الشارع.",
                            style = MaterialTheme.typography.labelMedium,
                            color = GreyMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                        )
                    }
                }
            }
        }
    }

    reportTarget?.let { target ->
        ReportSheet(
            item = target,
            onDismiss = { reportTarget = null },
            onPick = { value ->
                when (val attempt = viewModel.submitReport(target.place, value)) {
                    is ReportAttempt.Success -> reportTarget = null
                    is ReportAttempt.TooFar -> {
                        reportTarget = null
                        val distance = formatDistance(attempt.meters)
                        viewModel.showMessage(
                            "انت بعيد عن المكان ($distance). البلاغ بيتقبل وانت جنبه."
                        )
                    }
                    is ReportAttempt.Cooldown -> {
                        reportTarget = null
                        viewModel.showMessage(
                            "بعت بلاغ للمكان ده قريب. ${cooldownText(attempt.remainingMs)}"
                        )
                    }
                    is ReportAttempt.NoLocation -> {
                        reportTarget = null
                        viewModel.showMessage("شغّل الموقع الأول عشان نقبل البلاغ.")
                    }
                    is ReportAttempt.WrongValue -> {
                        reportTarget = null
                        viewModel.showMessage("البلاغ ده مش مناسب لنوع المكان.")
                    }
                }
            }
        )
    }
}

@Composable
private fun EmptyState(destination: Destination) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = when (destination) {
                Destination.ATM -> "مفيش ماكينات بالفلتر ده. جرّب تغيّر البنك أو المنطقة."
                Destination.BANK -> "مفيش فروع بالفلتر ده. جرّب تغيّر البنك أو المنطقة."
                Destination.FAVORITES -> "لسه مضفتش حاجة للمفضلة. دوس على القلب جنب أي مكان."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = GreyMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp)
        )
    }
}

private fun hasLocationPermission(context: Context): Boolean {
    val fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    val coarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
    return fine == android.content.pm.PackageManager.PERMISSION_GRANTED ||
        coarse == android.content.pm.PackageManager.PERMISSION_GRANTED
}

private fun openDirections(context: Context, item: PlaceItem) {
    val place = item.place
    val label = Uri.encode(place.name)
    val geoUri = Uri.parse("geo:${place.latitude},${place.longitude}?q=${place.latitude},${place.longitude}($label)")
    val intent = Intent(Intent.ACTION_VIEW, geoUri)
    val fallback = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://www.google.com/maps/search/?api=1&query=${place.latitude},${place.longitude}")
    )
    val resolved = runCatching { context.startActivity(intent) }
    if (resolved.isFailure) {
        runCatching { context.startActivity(fallback) }
    }
}

private fun shareFeedback(context: Context) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "دوري امتي — اقتراح أو شكوى")
        putExtra(
            Intent.EXTRA_TEXT,
            "اقتراح أو شكوى عن تطبيق دوري امتي:\n\n"
        )
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "ابعت الاقتراح أو الشكوى"))
    }
}
