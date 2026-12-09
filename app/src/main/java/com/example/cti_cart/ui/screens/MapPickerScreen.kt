package com.example.cti_cart.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiIconButton
import com.example.cti_cart.ui.designsystem.IconBadge
import com.example.cti_cart.ui.theme.CtiTheme
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/** savedStateHandle keys used to pass an already-chosen point into the map picker. */
const val MAP_PICKER_INITIAL_LAT = "map_picker_initial_lat"
const val MAP_PICKER_INITIAL_LNG = "map_picker_initial_lng"
const val MAP_PICKER_HAS_SAVED = "map_picker_has_saved"

/**
 * Open the map picker. If [lat]/[lng] are given (a previously saved/selected point), the picker
 * opens there; otherwise it auto-selects the device's current location.
 */
fun NavController.navigateToMapPicker(
    lat: Double? = null,
    lng: Double? = null,
    hasSavedLocation: Boolean = false
) {
    currentBackStackEntry?.savedStateHandle?.let { h ->
        if (lat != null && lng != null && (lat != 0.0 || lng != 0.0)) {
            h[MAP_PICKER_INITIAL_LAT] = lat
            h[MAP_PICKER_INITIAL_LNG] = lng
        } else {
            h.remove<Double>(MAP_PICKER_INITIAL_LAT)
            h.remove<Double>(MAP_PICKER_INITIAL_LNG)
        }
        h[MAP_PICKER_HAS_SAVED] = hasSavedLocation
    }
    navigate("map_picker")
}

private val DEFAULT_POSITION = LatLng(12.9716, 77.5946) // Bengaluru (fallback)

private fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun isLocationEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        lm.isLocationEnabled
    } else {
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
}

/** Reverse-geocode off the main thread; falls back to "lat, lng". */
private suspend fun reverseGeocode(context: Context, latLng: LatLng): String = withContext(Dispatchers.IO) {
    val line = try {
        @Suppress("DEPRECATION")
        Geocoder(context, Locale.getDefault())
            .getFromLocation(latLng.latitude, latLng.longitude, 1)
            ?.firstOrNull()?.getAddressLine(0)
    } catch (e: Exception) {
        null
    }
    line?.takeIf { it.isNotBlank() } ?: String.format(Locale.US, "%.6f, %.6f", latLng.latitude, latLng.longitude)
}

/** Current location: fresh high-accuracy fix, falling back to the last known location. */
@SuppressLint("MissingPermission")
private fun fetchCurrentLocation(context: Context, onResult: (LatLng?) -> Unit) {
    if (!hasLocationPermission(context)) {
        onResult(null)
        return
    }
    val client = LocationServices.getFusedLocationProviderClient(context)
    fun fallbackToLast() {
        client.lastLocation
            .addOnSuccessListener { last -> onResult(last?.let { LatLng(it.latitude, it.longitude) }) }
            .addOnFailureListener { onResult(null) }
    }
    try {
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc != null) onResult(LatLng(loc.latitude, loc.longitude)) else fallbackToLast()
            }
            .addOnFailureListener { fallbackToLast() }
    } catch (e: SecurityException) {
        onResult(null)
    }
}

@Composable
fun MapPickerScreen(navController: NavController) {
    MapPickerContent(navController)
}

@Composable
private fun MapPickerContent(navController: NavController) {
    val context = LocalContext.current
    val c = CtiTheme.colors
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Already-chosen point passed by the calling screen (if any)
    val callerHandle = navController.previousBackStackEntry?.savedStateHandle
    val initialLat = remember { callerHandle?.get<Double>(MAP_PICKER_INITIAL_LAT) }
    val initialLng = remember { callerHandle?.get<Double>(MAP_PICKER_INITIAL_LNG) }
    val hasInitial = initialLat != null && initialLng != null
    // The caller already has a location text but no coordinates: don't auto-replace it with GPS
    val callerHasSaved = remember { callerHandle?.get<Boolean>(MAP_PICKER_HAS_SAVED) ?: false }

    val startPosition = if (hasInitial) LatLng(initialLat, initialLng) else DEFAULT_POSITION

    var markerPosition by rememberSaveable(stateSaver = LatLngSaver) { mutableStateOf(startPosition) }
    var hasSelection by rememberSaveable { mutableStateOf(hasInitial) }
    var address by rememberSaveable { mutableStateOf("") }
    var locating by remember { mutableStateOf(false) }
    // Only run the automatic "use my location" once per picker visit
    var autoLocateDone by rememberSaveable { mutableStateOf(hasInitial || callerHasSaved) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(startPosition, if (hasInitial) 16f else 12f)
    }

    fun selectPoint(latLng: LatLng, animate: Boolean) {
        markerPosition = latLng
        hasSelection = true
        scope.launch {
            if (animate) {
                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(latLng, 16f), 800)
            }
            val resolved = reverseGeocode(context, latLng)
            if (markerPosition == latLng) address = resolved
        }
    }

    fun useCurrentLocation() {
        if (!isLocationEnabled(context)) {
            scope.launch { snackbarHostState.showSnackbar("Location is turned off. Turn on GPS or tap the map to choose.") }
            return
        }
        locating = true
        fetchCurrentLocation(context) { latLng ->
            locating = false
            if (latLng != null) {
                selectPoint(latLng, animate = true)
            } else {
                scope.launch { snackbarHostState.showSnackbar("Couldn't get current location. Tap the map to choose.") }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            useCurrentLocation()
        } else {
            scope.launch { snackbarHostState.showSnackbar("Location permission denied. Tap the map to choose a location.") }
        }
    }

    fun requestOrLocate() {
        if (hasLocationPermission(context)) useCurrentLocation()
        else permissionLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    // On open: show the saved point, or auto-select current location when nothing was chosen yet
    LaunchedEffect(Unit) {
        if (hasInitial) {
            if (address.isEmpty()) address = reverseGeocode(context, startPosition)
        } else if (!autoLocateDone && !callerHasSaved) {
            autoLocateDone = true
            requestOrLocate()
        }
    }

    // maps-compose 2.x crashes on recomposition while the Activity is stopped (e.g. camera app);
    // keep the map composed while paused (permission dialog) and only drop it when stopped
    val lifecycleOwner = LocalLifecycleOwner.current
    var started by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            started = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val markerState = remember { MarkerState(position = markerPosition) }
    LaunchedEffect(markerPosition) {
        if (markerState.position != markerPosition) markerState.position = markerPosition
    }
    // Dragging the pin selects the dropped point
    LaunchedEffect(markerState) {
        snapshotFlow { markerState.dragState to markerState.position }
            .collect { (drag, pos) ->
                if (drag == DragState.END && pos != markerPosition) selectPoint(pos, animate = false)
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
    ) {
            if (started) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    onMapClick = { latLng -> selectPoint(latLng, animate = false) }
                ) {
                    if (hasSelection) {
                        Marker(
                            state = markerState,
                            title = "Selected Location",
                            draggable = true
                        )
                    }
                }
            }

            // Back button
            CtiIconButton(
                Icons.AutoMirrored.Filled.ArrowBack,
                "Back",
                onClick = { navController.popBackStack() },
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(16.dp)
                    .align(Alignment.TopStart)
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp),
                horizontalAlignment = Alignment.End
            ) {
                // My location: re-center and re-select current location
                CtiIconButton(
                    Icons.Filled.MyLocation,
                    "My location",
                    onClick = { requestOrLocate() },
                    tint = c.accentOnSurface,
                    size = 52.dp
                )

                Spacer(modifier = Modifier.height(12.dp))

                CtiCard(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Filled.LocationOn, c.accentOnSurface, size = 40.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Selected location",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.inkMute
                            )
                            Text(
                                text = when {
                                    locating -> "Finding your current location…"
                                    address.isNotEmpty() -> address
                                    else -> "Tap on map to select location"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = c.ink
                            )
                        }
                        if (locating) {
                            Spacer(modifier = Modifier.width(8.dp))
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = c.accentOnSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    CtiButton(
                        text = "Confirm location",
                        icon = Icons.Filled.Check,
                        enabled = hasSelection && !locating && address.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val prev = navController.previousBackStackEntry?.savedStateHandle
                            prev?.set("selected_location", address)
                            prev?.set("selected_latitude", markerPosition.latitude)
                            prev?.set("selected_longitude", markerPosition.longitude)
                            navController.popBackStack()
                        }
                    )
                }
            }

            // Messages (permission denied / location off) shown at the top, clear of the bottom card
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 72.dp, start = 8.dp, end = 8.dp)
            )
        }
}

/** Save LatLng across configuration changes / process death. */
private val LatLngSaver = androidx.compose.runtime.saveable.listSaver<LatLng, Double>(
    save = { listOf(it.latitude, it.longitude) },
    restore = { LatLng(it[0], it[1]) }
)
