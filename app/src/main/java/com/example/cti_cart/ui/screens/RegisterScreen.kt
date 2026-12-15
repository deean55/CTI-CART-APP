package com.example.cti_cart.ui.screens

import com.example.cti_cart.ui.designsystem.rememberShakeState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import android.Manifest
import android.annotation.SuppressLint
import android.widget.Toast
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.CtiPasswordField
import com.example.cti_cart.ui.designsystem.CtiTextField
import com.example.cti_cart.ui.theme.CtiTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.navigation.NavController
import com.google.android.gms.location.LocationServices
import java.util.*
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.model.User
import androidx.compose.runtime.saveable.rememberSaveable


@Composable
fun RegisterScreen(navController: NavController) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    var name by rememberSaveable  { mutableStateOf("") }
    var phone by rememberSaveable  { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var company by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var registering by rememberSaveable { mutableStateOf(false) }
    val registerShake = rememberShakeState()
    var flashName by remember { mutableIntStateOf(0) }
    var flashPhone by remember { mutableIntStateOf(0) }
    var flashEmail by remember { mutableIntStateOf(0) }
    var flashPassword by remember { mutableIntStateOf(0) }
    var latitude by rememberSaveable { mutableStateOf(0.0) }
    var longitude by rememberSaveable { mutableStateOf(0.0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            getLocation(context, fusedLocationClient) { address, lat, lng ->
                location = address
                latitude = lat
                longitude = lng
                loading = false
            }
        } else {
            loading = false
        }
    }
    val savedStateHandle = navController.currentBackStackEntry?.savedStateHandle

    LaunchedEffect(savedStateHandle) {
        savedStateHandle?.getLiveData<String>("selected_location")
            ?.observeForever { selected ->
                location = selected
            }
        savedStateHandle?.getLiveData<Double>("selected_latitude")
            ?.observeForever { selectedLat ->
                latitude = selectedLat
            }

        savedStateHandle?.getLiveData<Double>("selected_longitude")
            ?.observeForever { selectedLng ->
                longitude = selectedLng
            }
    }
    AuthScaffold(
        title = "Create account",
        subtitle = "Set up your company profile. You will pick your role next.",
        onBack = if (navController.previousBackStackEntry != null) {
            { navController.popBackStack() }
        } else null,
        footer = {
            TextButton(onClick = { navController.navigate("login") }) {
                Text(
                    "Already have an account? Log in",
                    color = CtiTheme.colors.accentOnSurface,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    ) {

        CtiTextField(name, { name = it }, label = "Full name", leadingIcon = Icons.Default.Person, modifier = Modifier.fillMaxWidth(), flashKey = flashName)

        CtiTextField(
            phone, { phone = it }, label = "Phone", leadingIcon = Icons.Default.Phone,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
            flashKey = flashPhone
        )

        CtiTextField(
            email, { email = it }, label = "Email", leadingIcon = Icons.Default.Email,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
            flashKey = flashEmail
        )

        CtiPasswordField(
            password,
            { password = it },
            label = "Password",
            leadingIcon = Icons.Default.Lock,
            flashKey = flashPassword,
            modifier = Modifier.fillMaxWidth()
        )

        CtiTextField(company, { company = it }, label = "Company name", leadingIcon = Icons.Default.Business, modifier = Modifier.fillMaxWidth())

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    navController.navigateToMapPicker(latitude, longitude, hasSavedLocation = location.isNotBlank())
                }
        ) {
            CtiTextField(
                value = location,
                onValueChange = {},
                readOnly = true,
                label = "Location",
                placeholder = "Pick on map or detect",
                leadingIcon = Icons.Default.Place,
                singleLine = false,
                modifier = Modifier.fillMaxWidth(),

                trailing = {
                    Row {

                        IconButton(
                            onClick = {
                                navController.navigateToMapPicker(latitude, longitude, hasSavedLocation = location.isNotBlank())
                            }
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = "Pick Location"
                            )
                        }

                        IconButton(
                            onClick = {

                                loading = true

                                if (
                                    ActivityCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                ) {

                                    getLocation(
                                        context,
                                        fusedLocationClient
                                    ) { address, lat, lng ->

                                        location = address
                                        latitude = lat
                                        longitude = lng
                                        loading = false
                                    }

                                } else {
                                    permissionLauncher.launch(
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                }
                            }
                        ) {
                            Icon(
                                Icons.Default.MyLocation,
                                contentDescription = "Auto Detect"
                            )
                        }
                    }
                }
            )
        }

        CtiButton(
            text = "Create account",
            loading = registering,
            shake = registerShake,
            onClick = {

                if (name.isBlank() || phone.isBlank() || email.isBlank() || password.isBlank()) {
                    println("Please fill all fields")
                    registerShake.shake()
                    when {
                        name.isBlank() -> flashName++
                        phone.isBlank() -> flashPhone++
                        email.isBlank() -> flashEmail++
                        else -> flashPassword++
                    }
                    return@CtiButton
                }

                registering = true
                val auth = FirebaseRepository.auth

                auth.createUserWithEmailAndPassword(email.trim(), password)
                    .addOnSuccessListener { result ->

                        val uid = result.user!!.uid

                        val user = User(
                            fullName = name,
                            phone = phone,
                            email = email,
                            companyName = company,
                            address = location,
                            city = location,
                            latitude = latitude,
                            longitude = longitude,
                            role = ""
                        )

                        FirebaseRepository.firestore.collection("users")
                            .document(uid)
                            .set(user)
                            .addOnSuccessListener {
                                registering = false   // 👈 add here
                                navController.navigate("role") {
                                    popUpTo("register") { inclusive = true }
                                }
                            }
                            .addOnFailureListener {
                                registering = false
                                Toast.makeText(
                                    context,
                                    "Database save failed: ${it.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                    }
                    .addOnFailureListener {
                        registering = false   // 👈 add here
                        Toast.makeText(
                            context,
                            "Register failed: ${it.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
@SuppressLint("MissingPermission")
fun getLocation(
    context: Context,
    fusedLocationClient: com.google.android.gms.location.FusedLocationProviderClient,
    onResult: (String, Double, Double) -> Unit
) {

    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
        onResult("Enable GPS and try again", 0.0, 0.0)
        return
    }

    fusedLocationClient.lastLocation
        .addOnSuccessListener { loc ->

            if (loc != null) {

                val geocoder = Geocoder(context, Locale.getDefault())
                val address = geocoder.getFromLocation(
                    loc.latitude,
                    loc.longitude,
                    1
                )?.firstOrNull()?.getAddressLine(0)
                    ?: "${loc.latitude}, ${loc.longitude}"

                onResult(address, loc.latitude, loc.longitude)

            } else {
                // fallback to current location
                fusedLocationClient.getCurrentLocation(
                    com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
                    null
                ).addOnSuccessListener { current ->

                    current?.let {
                        val geocoder = Geocoder(context, Locale.getDefault())
                        val address = geocoder.getFromLocation(
                            it.latitude,
                            it.longitude,
                            1
                        )?.firstOrNull()?.getAddressLine(0)
                            ?: "${it.latitude}, ${it.longitude}"

                        onResult(address, it.latitude, it.longitude)
                    }
                }
            }
        }
}

