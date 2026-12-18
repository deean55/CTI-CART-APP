package com.example.cti_cart.ui.screens

import com.example.cti_cart.ui.designsystem.rememberShakeState
import androidx.compose.runtime.mutableIntStateOf
import com.example.cti_cart.ui.designsystem.GlassBottomSheet
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import java.io.File
import coil.compose.AsyncImage
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.model.CompanyDetails
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiTextField
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.IconBadge
import com.example.cti_cart.ui.designsystem.SkeletonList
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme

/** Company name: required, at least 2 characters. */
private fun companyNameError(value: String): String? = when {
    value.isBlank() -> "Company name is required"
    value.trim().length < 2 -> "Enter a valid company name"
    else -> null
}

/** Contact: required, 10–15 digits (optional leading +, spaces/dashes allowed). */
private fun contactError(value: String): String? {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return "Contact number is required"
    val digits = trimmed.filter { it.isDigit() }
    val allowed = trimmed.all { it.isDigit() || it in "+ -()" }
    return if (!allowed || digits.length !in 10..15) "Enter a valid phone number (10–15 digits)" else null
}

private fun displayNameOf(context: android.content.Context, uri: Uri): String {
    try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0) c.getString(i)?.let { if (it.isNotBlank()) return it }
            }
        }
    } catch (_: Exception) {
    }
    return uri.lastPathSegment ?: "Selected file"
}

@Composable
fun AddDetailsScreen(navController: NavController) {
    RoleTheme(supplier = true) { AddDetailsContent(navController) }
}

@Composable
private fun AddDetailsContent(navController: NavController) {
    val context = LocalContext.current
    val c = CtiTheme.colors

    // Form state is saveable so it survives going to the map picker and back.
    var companyName by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf("") }
    var photoUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var certificateUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var savedPhotoUrl by rememberSaveable { mutableStateOf("") }
    var savedCertificateUrl by rememberSaveable { mutableStateOf("") }
    var latitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var longitude by rememberSaveable { mutableStateOf<Double?>(null) }

    var prefilled by rememberSaveable { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf("") }
    var saveError by remember { mutableStateOf("") }
    var showValidation by rememberSaveable { mutableStateOf(false) }

    // Prefill from saved company details (once)
    LaunchedEffect(Unit) {
        if (prefilled) {
            isLoading = false
            return@LaunchedEffect
        }
        FirebaseRepository.loadCompanyDetails(
            onResult = { d ->
                if (d != null && !prefilled) {
                    if (companyName.isBlank()) companyName = d.companyName
                    if (location.isBlank()) location = d.location
                    if (address.isBlank()) address = d.address
                    if (contact.isBlank()) contact = d.contact
                    savedPhotoUrl = d.photoUrl
                    savedCertificateUrl = d.certificateUrl
                    if (latitude == null) latitude = d.latitude
                    if (longitude == null) longitude = d.longitude
                    prefilled = true
                }
                isLoading = false
            },
            onFailure = {
                loadError = it.message ?: "Unable to load company details."
                isLoading = false
            }
        )
    }

    // Receive selected location from MapPickerScreen
    val handle = navController.currentBackStackEntry?.savedStateHandle
    val selectedLocation = handle?.getStateFlow("selected_location", "")?.collectAsState()
    val selectedLat = handle?.getStateFlow("selected_latitude", 0.0)?.collectAsState()
    val selectedLng = handle?.getStateFlow("selected_longitude", 0.0)?.collectAsState()

    LaunchedEffect(selectedLocation?.value) {
        val picked = selectedLocation?.value
        if (!picked.isNullOrEmpty()) {
            location = picked
            val lat = selectedLat?.value ?: 0.0
            val lng = selectedLng?.value ?: 0.0
            if (lat != 0.0 || lng != 0.0) {
                latitude = lat
                longitude = lng
            }
            // Prefill Address with the geocoded address if the user hasn't typed one
            if (address.isBlank()) address = picked
            // Consume so reopening the screen later doesn't re-apply an old pick
            handle["selected_location"] = ""
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) photoUri = uri
    }
    val certPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) certificateUri = uri
    }

    // Which upload block the chooser / camera is for: "photo" or "certificate" ("" = none).
    // Saveable so a camera capture still lands in the right block if the app is killed meanwhile.
    var chooserTarget by rememberSaveable { mutableStateOf("") }
    var cameraTarget by rememberSaveable { mutableStateOf("") }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val captured = pendingCameraUri
        if (success && captured != null) {
            if (cameraTarget == "photo") photoUri = captured
            else if (cameraTarget == "certificate") certificateUri = captured
        } else if (captured != null) {
            // Cancelled: remove the empty temp file
            runCatching { context.contentResolver.delete(captured, null, null) }
        }
        pendingCameraUri = null
        cameraTarget = ""
    }

    fun launchCamera(target: String) {
        try {
            val uri = createCameraImageUri(context, target)
            pendingCameraUri = uri
            cameraTarget = target
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            pendingCameraUri = null
            cameraTarget = ""
            Toast.makeText(context, "Couldn't open camera: ${e.message ?: "unknown error"}", Toast.LENGTH_LONG).show()
        }
    }

    fun launchGallery(target: String) {
        if (target == "photo") photoPicker.launch("image/*") else certPicker.launch("image/*")
    }

    val nameErr = companyNameError(companyName)
    val contactErr = contactError(contact)

    val saveShake = rememberShakeState()
    var flashName by remember { mutableIntStateOf(0) }
    var flashContact by remember { mutableIntStateOf(0) }

    fun save() {
        showValidation = true
        if (nameErr != null || contactErr != null) {
            saveShake.shake()
            if (nameErr != null) flashName++ else flashContact++
            return
        }
        isSaving = true
        saveError = ""
        FirebaseRepository.saveCompanyDetails(
            details = CompanyDetails(
                companyName = companyName.trim(),
                location = location.trim(),
                address = address.trim(),
                contact = contact.trim(),
                photoUrl = savedPhotoUrl,
                certificateUrl = savedCertificateUrl,
                latitude = latitude,
                longitude = longitude
            ),
            newPhotoUri = photoUri,
            newCertificateUri = certificateUri,
            onSuccess = {
                isSaving = false
                Toast.makeText(context, "Company details saved", Toast.LENGTH_SHORT).show()
                navController.popBackStack()
            },
            onFailure = {
                isSaving = false
                saveError = it.message ?: "Unable to save company details."
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .glassScreen()
            .imePadding()
            .navigationBarsPadding()
    ) {
        CtiTopBar(
            title = "Company details",
            subtitle = "Your workshop profile for buyers",
            onBack = { if (!isSaving) navController.popBackStack() }
        )

        if (isLoading) {
            SkeletonList(count = 3, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            return@Column
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (loadError.isNotEmpty()) ErrorBanner(loadError)
            if (saveError.isNotEmpty()) ErrorBanner(saveError)

            // Company
            CtiCard(Modifier.fillMaxWidth().enterAnimation(0), contentPadding = 18.dp) {
                CardTitle(Icons.Filled.Business, "Company")
                Spacer(Modifier.height(14.dp))
                CtiTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = "Company name *",
                    leadingIcon = Icons.Filled.Business,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSaving,
                    isError = showValidation && nameErr != null,
                    flashKey = flashName,
                    supportingText = if (showValidation) nameErr else null
                )
                Spacer(Modifier.height(12.dp))
                CtiTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = "Contact number *",
                    placeholder = "e.g. +91 98765 43210",
                    leadingIcon = Icons.Filled.Phone,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = showValidation && contactErr != null,
                    flashKey = flashContact,
                    supportingText = if (showValidation) contactErr else null
                )
            }

            // Location
            CtiCard(Modifier.fillMaxWidth().enterAnimation(1), contentPadding = 18.dp) {
                CardTitle(Icons.Filled.LocationOn, "Location")
                Spacer(Modifier.height(14.dp))
                Box {
                    CtiTextField(
                        value = location,
                        onValueChange = {},
                        label = "Location",
                        placeholder = "Pick on map",
                        leadingIcon = Icons.Filled.LocationOn,
                        modifier = Modifier.fillMaxWidth(),
                        readOnly = true,
                        singleLine = false,
                        trailing = {
                            IconButton(onClick = { navController.navigateToMapPicker(latitude, longitude, hasSavedLocation = location.isNotBlank()) }, enabled = !isSaving) {
                                Icon(Icons.Filled.Map, contentDescription = "Pick Location")
                            }
                        }
                    )
                    // Tapping anywhere on the field opens the map picker
                    Box(
                        Modifier
                            .matchParentSize()
                            .padding(end = 52.dp)
                            .clickable(enabled = !isSaving) { navController.navigateToMapPicker(latitude, longitude, hasSavedLocation = location.isNotBlank()) }
                    )
                }
                Spacer(Modifier.height(12.dp))
                CtiTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = "Address",
                    placeholder = "Plot / street, area, city, PIN",
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSaving
                )
            }

            // Documents
            CtiCard(Modifier.fillMaxWidth().enterAnimation(2), contentPadding = 18.dp) {
                CardTitle(Icons.Filled.WorkspacePremium, "Photo & certification")
                Spacer(Modifier.height(14.dp))
                UploadCard(
                    title = "Company photo",
                    emptyHint = "Tap to upload a photo of your workshop",
                    icon = Icons.Filled.Image,
                    newUri = photoUri,
                    savedUrl = savedPhotoUrl,
                    enabled = !isSaving,
                    onClick = { chooserTarget = "photo" }
                )
                Spacer(Modifier.height(12.dp))
                UploadCard(
                    title = "Certification",
                    emptyHint = "Tap to upload a certificate (image)",
                    icon = Icons.Filled.WorkspacePremium,
                    newUri = certificateUri,
                    savedUrl = savedCertificateUrl,
                    enabled = !isSaving,
                    onClick = { chooserTarget = "certificate" }
                )
            }
            Spacer(Modifier.height(4.dp))
        }

        if (chooserTarget.isNotEmpty()) {
            val target = chooserTarget
            ImageSourceSheet(
                title = if (target == "photo") "Company photo" else "Certification",
                onDismiss = { chooserTarget = "" },
                onCamera = {
                    chooserTarget = ""
                    launchCamera(target)
                },
                onGallery = {
                    chooserTarget = ""
                    launchGallery(target)
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            CtiButton(
                text = "Save details",
                icon = Icons.Filled.Save,
                loading = isSaving,
                enabled = !isSaving,
                shake = saveShake,
                modifier = Modifier.fillMaxWidth(),
                onClick = { save() }
            )
        }
    }
}

@Composable
private fun CardTitle(icon: ImageVector, title: String) {
    val c = CtiTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, c.accentOnSurface, size = 34.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink)
    }
}

@Composable
private fun ErrorBanner(message: String) {
    val c = CtiTheme.colors
    val tone = c.status.rejected
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tone.container)
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = tone.content, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = tone.content)
    }
}

/** Upload drop-zone showing a thumbnail + file name when something is selected or already saved. */
@Composable
private fun UploadCard(
    title: String,
    emptyHint: String,
    icon: ImageVector,
    newUri: Uri?,
    savedUrl: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val c = CtiTheme.colors
    val hasFile = newUri != null || savedUrl.isNotBlank()
    val tone = c.status.accepted
    val outline = if (hasFile) tone.content else c.inkMute
    val shape = RoundedCornerShape(18.dp)

    val subtitle = when {
        newUri != null -> displayNameOf(context, newUri) + " · new, tap to change"
        savedUrl.isNotBlank() -> "Uploaded · tap to change"
        else -> emptyHint
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (hasFile) tone.container.copy(alpha = if (c.isDark) 0.5f else 0.6f) else c.surfaceTint)
            .border(1.5.dp, outline.copy(alpha = 0.55f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(c.surface),
            contentAlignment = Alignment.Center
        ) {
            if (hasFile) {
                AsyncImage(
                    model = newUri ?: savedUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(icon, contentDescription = null, tint = c.accentOnSurface, modifier = Modifier.size(28.dp))
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink)
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (hasFile) tone.content else c.inkDim,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            if (hasFile) Icons.Filled.CheckCircle else Icons.Filled.CloudUpload,
            contentDescription = null,
            tint = if (hasFile) tone.content else c.accentOnSurface,
            modifier = Modifier.size(24.dp)
        )
    }
}

/** Creates an empty JPG in cacheDir/camera and returns a FileProvider content Uri for the camera app. */
private fun createCameraImageUri(context: Context, target: String): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File.createTempFile("${target}_", ".jpg", dir)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

/** Bottom sheet: Take photo (camera) or Choose from gallery. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImageSourceSheet(
    title: String,
    onDismiss: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit
) {
    val c = CtiTheme.colors
    GlassBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = c.ink)
            Text(
                "Take a new photo or choose one from your gallery",
                style = MaterialTheme.typography.bodyMedium,
                color = c.inkMute
            )
            Spacer(Modifier.height(4.dp))
            ImageSourceOption(
                icon = Icons.Filled.PhotoCamera,
                title = "Take photo",
                subtitle = "Use the camera",
                onClick = onCamera
            )
            ImageSourceOption(
                icon = Icons.Filled.PhotoLibrary,
                title = "Choose from gallery",
                subtitle = "Pick an existing image",
                onClick = onGallery
            )
        }
    }
}

@Composable
private fun ImageSourceOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val c = CtiTheme.colors
    CtiCard(Modifier.fillMaxWidth(), onClick = onClick, color = c.surfaceTint, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, c.accentOnSurface, size = 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkMute)
            }
        }
    }
}
