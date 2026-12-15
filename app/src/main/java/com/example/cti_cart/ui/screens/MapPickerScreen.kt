package com.example.cti_cart.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiButtonStyle
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiIconButton
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.IconBadge
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.NumberText
import com.example.cti_cart.ui.theme.RoleTheme
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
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

/** Where the device location stands, for the picker's status banners. */
enum class LocationIssue { None, PermissionDenied, GpsOff, Failed }

/** Reverse-geocode off the main thread; null when no address could be found. */
private suspend fun reverseGeocodeOrNull(context: Context, latLng: LatLng): String? = withContext(Dispatchers.IO) {
    val line = try {
        @Suppress("DEPRECATION")
        Geocoder(context, Locale.getDefault())
            .getFromLocation(latLng.latitude, latLng.longitude, 1)
            ?.firstOrNull()?.getAddressLine(0)
    } catch (e: Exception) {
        null
    }
    line?.takeIf { it.isNotBlank() }
}

fun formatCoordinates(latLng: LatLng): String =
    String.format(Locale.US, "%.6f, %.6f", latLng.latitude, latLng.longitude)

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

/**
 * Role of the signed-in user for theming: true = supplier, false = buyer,
 * null = not known yet / not chosen (e.g. during registration) -> neutral app theme.
 */
@Composable
private fun rememberRoleIsSupplier(): Boolean? {
    var supplier by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        val uid = FirebaseRepository.auth.currentUser?.uid ?: return@LaunchedEffect
        FirebaseRepository.getUserRole(uid) { role ->
            supplier = when (role.trim().lowercase()) {
                "supplier" -> true
                "buyer" -> false
                else -> null
            }
        }
    }
    return supplier
}

@Composable
fun MapPickerScreen(navController: NavController) {
    val supplier = rememberRoleIsSupplier()
    if (supplier == null) MapPickerContent(navController)
    else RoleTheme(supplier = supplier) { MapPickerContent(navController) }
}

@Composable
private fun MapPickerContent(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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
    /** What gets returned as "selected_location": address, or "lat, lng" when none (unchanged behaviour). */
    var address by rememberSaveable { mutableStateOf("") }
    /** True when [address] is a real reverse-geocoded address. */
    var addressResolved by rememberSaveable { mutableStateOf(false) }
    var locating by remember { mutableStateOf(false) }
    var issue by remember { mutableStateOf(LocationIssue.None) }
    // Only run the automatic "use my location" once per picker visit
    var autoLocateDone by rememberSaveable { mutableStateOf(hasInitial || callerHasSaved) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(startPosition, if (hasInitial) 16f else 12f)
    }

    fun selectPoint(latLng: LatLng, animate: Boolean) {
        markerPosition = latLng
        hasSelection = true
        address = ""
        addressResolved = false
        scope.launch {
            if (animate) {
                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(latLng, 16f), 800)
            }
            val resolved = reverseGeocodeOrNull(context, latLng)
            if (markerPosition == latLng) {
                address = resolved ?: formatCoordinates(latLng)
                addressResolved = resolved != null
            }
        }
    }

    fun useCurrentLocation() {
        if (!isLocationEnabled(context)) {
            issue = LocationIssue.GpsOff
            return
        }
        issue = LocationIssue.None
        locating = true
        fetchCurrentLocation(context) { latLng ->
            locating = false
            if (latLng != null) {
                selectPoint(latLng, animate = true)
            } else {
                issue = if (isLocationEnabled(context)) LocationIssue.Failed else LocationIssue.GpsOff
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
            issue = LocationIssue.PermissionDenied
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
            if (address.isEmpty()) {
                val resolved = reverseGeocodeOrNull(context, startPosition)
                if (markerPosition == startPosition && address.isEmpty()) {
                    address = resolved ?: formatCoordinates(startPosition)
                    addressResolved = resolved != null
                }
            }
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
    // Returning from Settings (permission / location toggle): clear a resolved issue
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            started = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            if (event == Lifecycle.Event.ON_RESUME) {
                if (issue == LocationIssue.PermissionDenied && hasLocationPermission(context)) issue = LocationIssue.None
                if (issue == LocationIssue.GpsOff && isLocationEnabled(context)) issue = LocationIssue.None
            }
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

    MapPickerLayout(
        markerPosition = markerPosition,
        hasSelection = hasSelection,
        address = address,
        addressResolved = addressResolved,
        locating = locating,
        issue = issue,
        onBack = { navController.popBackStack() },
        onMyLocation = { requestOrLocate() },
        onIssueAction = {
            when (issue) {
                LocationIssue.PermissionDenied -> context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                )
                LocationIssue.GpsOff -> context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                else -> requestOrLocate()
            }
        },
        onDismissIssue = { issue = LocationIssue.None },
        onConfirm = {
            val prev = navController.previousBackStackEntry?.savedStateHandle
            prev?.set("selected_location", address)
            prev?.set("selected_latitude", markerPosition.latitude)
            prev?.set("selected_longitude", markerPosition.longitude)
            navController.popBackStack()
        },
        map = { modifier ->
            if (started) {
                GoogleMap(
                    modifier = modifier,
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(mapStyleOptions = MapStyleOptions(DARK_GOLD_MAP_STYLE)),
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
        }
    )
}

/** Dark navy map with muted gold roads, to match the dark glass + gold theme. */
private const val DARK_GOLD_MAP_STYLE = """[
 {"elementType":"geometry","stylers":[{"color":"#0e1424"}]},
 {"elementType":"labels.text.fill","stylers":[{"color":"#b9b2a2"}]},
 {"elementType":"labels.text.stroke","stylers":[{"color":"#0e1424"}]},
 {"featureType":"administrative","elementType":"geometry","stylers":[{"color":"#3a3320"}]},
 {"featureType":"poi","elementType":"geometry","stylers":[{"color":"#151b2c"}]},
 {"featureType":"poi","elementType":"labels.text.fill","stylers":[{"color":"#8d8776"}]},
 {"featureType":"poi.park","elementType":"geometry","stylers":[{"color":"#10241f"}]},
 {"featureType":"road","elementType":"geometry","stylers":[{"color":"#2a2f3d"}]},
 {"featureType":"road","elementType":"geometry.stroke","stylers":[{"color":"#1a1f2c"}]},
 {"featureType":"road.arterial","elementType":"geometry","stylers":[{"color":"#3b3a36"}]},
 {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#7a6335"}]},
 {"featureType":"road.highway","elementType":"labels.text.fill","stylers":[{"color":"#e3be78"}]},
 {"featureType":"transit","elementType":"geometry","stylers":[{"color":"#151b2c"}]},
 {"featureType":"water","elementType":"geometry","stylers":[{"color":"#0a2230"}]},
 {"featureType":"water","elementType":"labels.text.fill","stylers":[{"color":"#4f7f93"}]}
]"""

// -------------------- LAYOUT --------------------

/** Stateless layout; [map] draws the map (a placeholder in screenshot previews). */
@Composable
fun MapPickerLayout(
    markerPosition: LatLng,
    hasSelection: Boolean,
    address: String,
    addressResolved: Boolean,
    locating: Boolean,
    issue: LocationIssue,
    onBack: () -> Unit,
    onMyLocation: () -> Unit,
    onIssueAction: () -> Unit,
    onDismissIssue: () -> Unit,
    onConfirm: () -> Unit,
    map: @Composable (Modifier) -> Unit
) {
    val c = CtiTheme.colors
    val coordinates = formatCoordinates(markerPosition)

    Column(Modifier.fillMaxSize().glassScreen()) {
        CtiTopBar(title = "Pick location", subtitle = "Tap the map or drag the pin", onBack = onBack)

        Box(Modifier.weight(1f).fillMaxWidth()) {
            map(Modifier.fillMaxSize())

            // Top: address card when reverse-geocoded, otherwise a coordinates chip
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (hasSelection && !locating) {
                    if (addressResolved && address.isNotBlank()) {
                        Surface(
                            shape = CtiShapes.pill,
                            color = c.surface,
                            shadowElevation = 6.dp,
                            border = androidx.compose.foundation.BorderStroke(1.dp, com.example.cti_cart.ui.designsystem.GlassTokens.GoldBorderBrush),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Place, null, tint = c.accentOnSurface, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    address,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Surface(shape = CtiShapes.pill, color = c.surface, shadowElevation = 6.dp,
                            border = androidx.compose.foundation.BorderStroke(1.dp, com.example.cti_cart.ui.designsystem.GlassTokens.GoldBorderBrush)) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Place, null, tint = c.accentOnSurface, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(coordinates, style = NumberText.small, color = c.ink)
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = locating) {
                    Surface(shape = CtiShapes.pill, color = c.surface, shadowElevation = 6.dp,
                            border = androidx.compose.foundation.BorderStroke(1.dp, com.example.cti_cart.ui.designsystem.GlassTokens.GoldBorderBrush)) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = c.accentOnSurface)
                            Spacer(Modifier.width(10.dp))
                            Text("Finding your location…", style = MaterialTheme.typography.labelLarge, color = c.ink)
                        }
                    }
                }

                AnimatedVisibility(visible = issue != LocationIssue.None) {
                    LocationIssueBanner(issue, onIssueAction, onDismissIssue, Modifier.padding(top = 10.dp))
                }
            }

            // Bottom: My location FAB + sheet card
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.End
            ) {
                Box(
                    Modifier
                        .size(56.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(c.surface),
                    contentAlignment = Alignment.Center
                ) {
                    if (locating) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.5.dp, color = c.accentOnSurface)
                    } else {
                        CtiIconButton(
                            Icons.Filled.MyLocation,
                            "My location",
                            onClick = onMyLocation,
                            tint = c.accentOnSurface,
                            container = c.surface,
                            size = 56.dp
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                CtiCard(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = 18.dp
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CtiShapes.pill)
                            .background(c.hairline)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Filled.LocationOn, c.accentOnSurface, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Selected location", style = MaterialTheme.typography.labelMedium, color = c.inkMute)
                            Text(
                                text = when {
                                    locating -> "Finding your current location…"
                                    !hasSelection -> "Tap on the map to choose a location"
                                    address.isNotEmpty() -> address
                                    else -> "Looking up address…"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (hasSelection) c.ink else c.inkDim,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (hasSelection && addressResolved) {
                                Text(coordinates, style = NumberText.small, color = c.inkMute)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    CtiButton(
                        text = "Confirm location",
                        icon = Icons.Filled.Check,
                        enabled = hasSelection && !locating && address.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onConfirm
                    )
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun LocationIssueBanner(
    issue: LocationIssue,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = CtiTheme.colors
    val tone = c.status.pending
    val (title, message, action) = when (issue) {
        LocationIssue.PermissionDenied -> Triple(
            "Location permission denied",
            "Allow location access to use your current position, or tap the map to choose.",
            "Open settings"
        )
        LocationIssue.GpsOff -> Triple(
            "Location is turned off",
            "Turn on GPS to use your current position, or tap the map to choose.",
            "Turn on"
        )
        else -> Triple(
            "Couldn't find your location",
            "Try again, or tap the map to choose a location.",
            "Try again"
        )
    }
    Surface(shape = RoundedCornerShape(20.dp), color = c.surface, shadowElevation = 6.dp,
                            border = androidx.compose.foundation.BorderStroke(1.dp, com.example.cti_cart.ui.designsystem.GlassTokens.GoldBorderBrush), modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.Top) {
            IconBadge(Icons.Filled.LocationOff, tone.content, size = 36.dp, container = tone.container)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink)
                Text(message, style = MaterialTheme.typography.bodySmall, color = c.inkDim)
                CtiButton(action, onAction, style = CtiButtonStyle.Text, height = 34.dp)
            }
            CtiIconButton(Icons.Filled.Close, "Dismiss", onDismiss, tint = c.inkMute, container = c.surface, size = 34.dp)
        }
    }
}

/** Save LatLng across configuration changes / process death. */
private val LatLngSaver = androidx.compose.runtime.saveable.listSaver<LatLng, Double>(
    save = { listOf(it.latitude, it.longitude) },
    restore = { LatLng(it[0], it[1]) }
)
