package com.example.cti_cart.ui.screens

import androidx.compose.runtime.mutableIntStateOf
import com.example.cti_cart.ui.designsystem.errorFlash
import android.app.DatePickerDialog
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.model.Certificate
import com.example.cti_cart.ui.components.ImageSourceSheet
import com.example.cti_cart.ui.components.createCameraImageUri
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiButtonStyle
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiTextField
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.IconBadge
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme
import java.util.Calendar

@Composable
fun CertificateFormScreen(navController: NavController, certId: String? = null) {
    RoleTheme(supplier = true) { CertificateFormContent(navController, certId) }
}

@Composable
private fun CertificateFormContent(navController: NavController, certId: String?) {
    val context = LocalContext.current
    val c = CtiTheme.colors
    val isEdit = certId != null

    var name by rememberSaveable { mutableStateOf("") }
    var issuer by rememberSaveable { mutableStateOf("") }
    var expiryMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var newFileUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var newFileIsPdf by rememberSaveable { mutableStateOf(false) }
    var existing by remember { mutableStateOf<Certificate?>(null) }
    var loadingExisting by remember { mutableStateOf(isEdit) }

    var showSheet by remember { mutableStateOf(false) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var showValidation by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf("") }
    var showDelete by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }

    LaunchedEffect(certId) {
        if (certId != null) {
            FirebaseRepository.getCertificate(
                certId,
                onResult = { cert ->
                    if (cert != null) {
                        existing = cert
                        name = cert.name
                        issuer = cert.issuer
                        expiryMillis = cert.expiryMillis
                    } else {
                        saveError = "This certificate no longer exists."
                    }
                    loadingExisting = false
                },
                onFailure = {
                    saveError = it.message ?: "Couldn't load this certificate."
                    loadingExisting = false
                }
            )
        }
    }

    // ---------------- PICKERS ----------------
    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { newFileUri = uri; newFileIsPdf = false }
    }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { newFileUri = uri; newFileIsPdf = true }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val captured = pendingCameraUri
        if (success && captured != null) {
            newFileUri = captured; newFileIsPdf = false
        } else if (captured != null) {
            runCatching { context.contentResolver.delete(captured, null, null) }
        }
        pendingCameraUri = null
    }
    fun launchCamera() {
        try {
            val uri = createCameraImageUri(context, "certificate")
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            pendingCameraUri = null
            Toast.makeText(context, "Couldn't open camera: ${e.message ?: "unknown error"}", Toast.LENGTH_LONG).show()
        }
    }

    fun showDatePicker() {
        val cal = Calendar.getInstance().apply { expiryMillis?.let { timeInMillis = it } }
        DatePickerDialog(
            context,
            com.example.cti_cart.R.style.Theme_CTICART_DatePicker,
            { _, y, m, d ->
                expiryMillis = Calendar.getInstance().apply {
                    clear(); set(y, m, d)
                }.timeInMillis
            },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // ---------------- VALIDATION ----------------
    val nameError = if (name.isBlank()) "Enter the certificate name" else null
    val hasFile = newFileUri != null || !existing?.fileUrl.isNullOrBlank()
    val fileError = if (!hasFile) "Add the certificate file (photo or PDF)" else null

    val saveShake = com.example.cti_cart.ui.designsystem.rememberShakeState()
    var flashName by remember { mutableIntStateOf(0) }
    var flashFile by remember { mutableIntStateOf(0) }

    fun save() {
        showValidation = true
        if (nameError != null || fileError != null) {
            saveShake.shake()
            if (nameError != null) flashName++ else flashFile++
            return
        }
        isSaving = true
        saveError = ""
        FirebaseRepository.saveCertificate(
            certId = certId,
            name = name.trim(),
            issuer = issuer.trim(),
            expiryMillis = expiryMillis,
            newFileUri = newFileUri,
            existingFileUrl = existing?.fileUrl ?: "",
            existingFileType = existing?.fileType ?: "image",
            onSuccess = {
                isSaving = false
                Toast.makeText(context, if (isEdit) "Certificate updated" else "Certificate added", Toast.LENGTH_SHORT).show()
                navController.popBackStack()
            },
            onFailure = {
                isSaving = false
                saveError = it.message ?: "Couldn't save the certificate. Please check your connection and try again."
            }
        )
    }

    // ---------------- UI ----------------
    Column(
        Modifier
            .fillMaxSize()
            .glassScreen()
    ) {
        CtiTopBar(
            title = if (isEdit) "Edit Certificate" else "Add Certificate",
            subtitle = if (isEdit) "Update this certificate" else "Add a certification to your workshop",
            onBack = { navController.popBackStack() }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CtiCard(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                SectionTitle("Details", Icons.Filled.Description)
                Spacer(Modifier.height(16.dp))
                CtiTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Certificate name *",
                    placeholder = "e.g. ISO 9001",
                    isError = showValidation && nameError != null,
                    supportingText = if (showValidation) nameError else null,
                    flashKey = flashName,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                CtiTextField(
                    value = issuer,
                    onValueChange = { issuer = it },
                    label = "Issuing body",
                    placeholder = "e.g. TÜV SÜD",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                ExpiryField(
                    expiryMillis = expiryMillis,
                    onPick = { showDatePicker() },
                    onClear = { expiryMillis = null }
                )
            }

            CtiCard(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                SectionTitle("Certificate file", Icons.Filled.UploadFile)
                Spacer(Modifier.height(16.dp))
                Box(Modifier.errorFlash(flashFile, com.example.cti_cart.ui.theme.CtiShapes.card)) {
                CertificateFilePicker(
                    newUri = newFileUri,
                    newIsPdf = newFileIsPdf,
                    existing = existing,
                    isError = showValidation && fileError != null,
                    onClick = { showSheet = true }
                )
                }
                if (showValidation && fileError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(fileError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }

            if (isEdit && existing != null) {
                CtiButton(
                    text = "Delete certificate",
                    onClick = { showDelete = true },
                    style = CtiButtonStyle.Danger,
                    icon = Icons.Filled.DeleteOutline,
                    enabled = !isSaving && !isDeleting,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Sticky save bar
        Column(
            Modifier
                .fillMaxWidth()
                .glassScreen()
                .imePadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 14.dp)
        ) {
            if (saveError.isNotEmpty()) {
                CertErrorBanner(saveError)
                Spacer(Modifier.height(10.dp))
            }
            CtiButton(
                text = if (isEdit) "Update certificate" else "Save certificate",
                onClick = { save() },
                enabled = !isSaving && !isDeleting && !loadingExisting,
                loading = isSaving || loadingExisting,
                shake = saveShake,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showSheet) {
        ImageSourceSheet(
            title = "Certificate file",
            onDismiss = { showSheet = false },
            onCamera = { showSheet = false; launchCamera() },
            onGallery = { showSheet = false; galleryPicker.launch("image/*") },
            onPdf = { showSheet = false; pdfPicker.launch(arrayOf("application/pdf")) }
        )
    }

    val toDelete = existing
    if (showDelete && toDelete != null) {
        DeleteCertificateDialog(
            cert = toDelete,
            deleting = isDeleting,
            onDismiss = { if (!isDeleting) showDelete = false },
            onConfirm = {
                isDeleting = true
                FirebaseRepository.deleteCertificate(
                    toDelete,
                    onSuccess = {
                        isDeleting = false
                        showDelete = false
                        Toast.makeText(context, "Certificate deleted", Toast.LENGTH_SHORT).show()
                        navController.popBackStack()
                    },
                    onFailure = {
                        isDeleting = false
                        showDelete = false
                        saveError = it.message ?: "Couldn't delete the certificate."
                    }
                )
            }
        )
    }
}

@Composable
private fun SectionTitle(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val c = CtiTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, c.accentOnSurface, size = 34.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink)
    }
}

/** Looks like a text field; tapping opens the date picker. Optional, with a clear button. */
@Composable
private fun ExpiryField(expiryMillis: Long?, onPick: () -> Unit, onClear: () -> Unit) {
    val c = CtiTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(CtiShapes.field)
            .background(c.surfaceTint)
            .border(1.dp, c.hairline, CtiShapes.field)
            .clickable(role = Role.Button, onClick = onPick)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Expiry date (optional)", style = MaterialTheme.typography.labelSmall, color = c.inkMute)
            Text(
                expiryMillis?.let { formatCertDate(it) } ?: "Tap to choose a date",
                style = MaterialTheme.typography.bodyLarge,
                color = if (expiryMillis != null) c.ink else c.inkMute
            )
        }
        if (expiryMillis != null) {
            if (isCertExpired(expiryMillis)) {
                ExpiredTag()
                Spacer(Modifier.width(4.dp))
            }
            Box(
                Modifier.size(36.dp).clip(CtiShapes.pill).clickable(role = Role.Button, onClick = onClear),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Clear expiry date", tint = c.inkMute, modifier = Modifier.size(18.dp))
            }
        } else {
            Icon(Icons.Filled.CalendarMonth, null, tint = c.accentOnSurface, modifier = Modifier.padding(end = 8.dp).size(22.dp))
        }
    }
}

@Composable
private fun CertificateFilePicker(
    newUri: Uri?,
    newIsPdf: Boolean,
    existing: Certificate?,
    isError: Boolean,
    onClick: () -> Unit
) {
    val c = CtiTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val existingUrl = existing?.fileUrl?.takeIf { it.isNotBlank() }
    val isPdf = if (newUri != null) newIsPdf else (existing?.isPdf == true)
    val hasFile = newUri != null || existingUrl != null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(shape)
            .background(c.surfaceTint)
            .border(
                1.dp,
                when {
                    isError -> MaterialTheme.colorScheme.error
                    hasFile -> c.hairline
                    else -> c.accentOnSurface.copy(alpha = 0.35f)
                },
                shape
            )
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when {
            !hasFile -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconBadge(Icons.Filled.AddAPhoto, c.accentOnSurface, size = 52.dp)
                Spacer(Modifier.height(10.dp))
                Text("Add certificate file", style = MaterialTheme.typography.titleSmall, color = c.ink)
                Text("Take a photo, choose an image, or upload a PDF", style = MaterialTheme.typography.bodySmall, color = c.inkMute)
            }
            isPdf -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconBadge(Icons.Filled.PictureAsPdf, c.status.rejected.content, size = 60.dp, container = c.status.rejected.container)
                Spacer(Modifier.height(10.dp))
                Text("PDF certificate", style = MaterialTheme.typography.titleSmall, color = c.ink)
                Text(if (newUri != null) "New file selected" else "Saved PDF", style = MaterialTheme.typography.bodySmall, color = c.inkMute)
            }
            else -> AsyncImage(
                model = newUri ?: existingUrl,
                contentDescription = "Certificate image",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (hasFile) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .clip(CtiShapes.pill)
                    .background(c.surface.copy(alpha = 0.92f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.UploadFile, null, tint = c.accentOnSurface, modifier = Modifier.size(16.dp))
                Text("Change file", color = c.ink, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun CertErrorBanner(message: String) {
    val tone = CtiTheme.colors.status.rejected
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
