package com.example.cti_cart.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WorkspacePremium
import com.example.cti_cart.ui.designsystem.GlassAlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.model.Certificate
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiButtonStyle
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiIconButton
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.EmptyState
import com.example.cti_cart.ui.designsystem.IconBadge
import com.example.cti_cart.ui.designsystem.LineArts
import com.example.cti_cart.ui.designsystem.SkeletonList
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.designsystem.revealOnce
import com.example.cti_cart.ui.designsystem.rememberRevealSet
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme
import com.example.cti_cart.ui.theme.White
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// -------------------- HELPERS --------------------

fun formatCertDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(millis))

private fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

/** Expired once the expiry day is over (valid through the expiry date itself). */
fun isCertExpired(expiryMillis: Long?, now: Long = System.currentTimeMillis()): Boolean =
    expiryMillis != null && startOfDay(now) > startOfDay(expiryMillis)

/** Days until expiry (0 = today); null when no expiry. */
fun daysUntilExpiry(expiryMillis: Long, now: Long = System.currentTimeMillis()): Long =
    Math.round((startOfDay(expiryMillis) - startOfDay(now)) / 86_400_000.0)

fun openCertificateViewer(navController: NavController, url: String) {
    if (url.isBlank()) return
    navController.navigate("viewer/${Uri.encode(url)}")
}

// -------------------- STATE --------------------

class CertificatesState {
    var certificates by mutableStateOf<List<Certificate>>(emptyList())
    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
    var importedCompanyCertificate by mutableStateOf(false)
    internal var reloadKey by mutableIntStateOf(0)
    fun reload() { reloadKey++ }
}

@Composable
fun rememberCertificates(): CertificatesState {
    val state = remember { CertificatesState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) state.reload()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.reloadKey) {
        if (state.certificates.isEmpty()) state.isLoading = true
        FirebaseRepository.getCertificates(
            onResult = { list ->
                FirebaseRepository.seedCompanyCertificateIfNeeded(list) { created ->
                    if (created) {
                        state.importedCompanyCertificate = true
                        FirebaseRepository.getCertificates(
                            onResult = {
                                state.certificates = it
                                state.error = null
                                state.isLoading = false
                            },
                            onFailure = {
                                state.error = it.message ?: "Couldn't load your certificates."
                                state.isLoading = false
                            }
                        )
                    } else {
                        state.certificates = list
                        state.error = null
                        state.isLoading = false
                    }
                }
            },
            onFailure = {
                state.error = it.message ?: "Couldn't load your certificates."
                state.isLoading = false
            }
        )
    }
    return state
}

// -------------------- MY CERTIFICATES --------------------

@Composable
fun CertificatesScreen(navController: NavController) {
    RoleTheme(supplier = true) {
        val state = rememberCertificates()
        CertificatesLayout(
            state = state,
            onBack = { navController.popBackStack() },
            onAdd = { navController.navigate("upload_certificate") },
            onEdit = { c -> navController.navigate("upload_certificate/${c.id}") },
            onOpen = { c -> openCertificateViewer(navController, c.fileUrl) }
        )
    }
}

@Composable
fun CertificatesLayout(
    state: CertificatesState,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Certificate) -> Unit,
    onOpen: (Certificate) -> Unit
) {
    val c = CtiTheme.colors
    val count = state.certificates.size
    val expired = state.certificates.count { isCertExpired(it.expiryMillis) }
    val subtitle = when {
        state.isLoading -> "Loading…"
        count == 0 -> "No certificates yet"
        else -> buildString {
            append(if (count == 1) "1 certificate" else "$count certificates")
            if (expired > 0) append(" · $expired expired")
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .glassScreen()
    ) {
        CtiTopBar(
            title = "My Certificates",
            subtitle = subtitle,
            onBack = onBack,
            actions = {
                if (!state.isLoading && state.certificates.isNotEmpty()) AddPill("Add", onAdd)
            }
        )

        when {
            state.isLoading -> SkeletonList(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))

            state.error != null && state.certificates.isEmpty() -> Column(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(state.error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                CtiButton("Try again", { state.reload() }, style = CtiButtonStyle.Secondary, height = 44.dp)
            }

            state.certificates.isEmpty() -> EmptyState(
                title = "No certificates yet",
                message = "Add your ISO, quality or other certifications so buyers can trust your workshop.",
                art = LineArts.drawing,
                actionText = "Add certificate",
                onAction = onAdd
            )

            else -> {
                val seen = rememberRevealSet()
                LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.navigationBarsPadding()
            ) {
                if (state.importedCompanyCertificate) {
                    item {
                        Text(
                            "Your certificate from Company details was imported as \"Company certificate\". Tap Edit to give it a name.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkDim,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
                itemsIndexed(state.certificates, key = { _, it -> it.id }) { index, cert ->
                    CertificateCard(
                        cert = cert,
                        modifier = Modifier.revealOnce(seen, cert.id, index),
                        onClick = { if (cert.fileUrl.isNotBlank()) onOpen(cert) else onEdit(cert) },
                        onEdit = { onEdit(cert) }
                    )
                }
            }
            }
        }
    }
}

/** Gold "+ Add" pill for the top bar (same as My Machines). */
@Composable
fun AddPill(label: String, onClick: () -> Unit) {
    val c = CtiTheme.colors
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(CtiShapes.pill)
            .background(com.example.cti_cart.ui.designsystem.accentBrush())
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 12.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(18.dp))
        Text(label, color = c.onAccent, style = MaterialTheme.typography.labelLarge)
    }
}

// -------------------- CARD --------------------

@Composable
fun CertificateThumbnail(cert: Certificate, modifier: Modifier = Modifier) {
    val c = CtiTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (cert.isPdf) c.status.rejected.container else c.surfaceTint),
        contentAlignment = Alignment.Center
    ) {
        if (cert.isPdf) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF", tint = c.status.rejected.content, modifier = Modifier.size(34.dp))
                Text("PDF", color = c.status.rejected.content, style = MaterialTheme.typography.labelSmall)
            }
        } else {
            Icon(
                Icons.Filled.WorkspacePremium, null,
                tint = c.accentOnSurface.copy(alpha = 0.55f),
                modifier = Modifier.size(34.dp)
            )
            if (cert.fileUrl.isNotBlank()) {
                AsyncImage(
                    model = cert.fileUrl,
                    contentDescription = "Certificate image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun CertificateCard(
    cert: Certificate,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val c = CtiTheme.colors
    val expired = isCertExpired(cert.expiryMillis)
    CtiCard(modifier = modifier.fillMaxWidth(), onClick = onClick, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CertificateThumbnail(cert, Modifier.size(width = 84.dp, height = 104.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        cert.name.ifBlank { "Untitled certificate" },
                        style = MaterialTheme.typography.titleMedium,
                        color = c.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (expired) {
                        Spacer(Modifier.width(8.dp))
                        ExpiredTag()
                    }
                }
                if (cert.issuer.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        cert.issuer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.inkDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, null, tint = c.inkMute, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    val exp = cert.expiryMillis
                    val soon = exp != null && !expired && daysUntilExpiry(exp) <= 30
                    Text(
                        when {
                            exp == null -> "No expiry date"
                            expired -> "Expired ${formatCertDate(exp)}"
                            else -> "Expires ${formatCertDate(exp)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            expired -> c.status.rejected.content
                            soon -> c.status.pending.content
                            else -> c.inkMute
                        }
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            CtiIconButton(
                Icons.Filled.Edit, "Edit certificate", onEdit,
                tint = c.accentOnSurface, container = c.surfaceTint, size = 38.dp
            )
        }
    }
}

@Composable
fun ExpiredTag(modifier: Modifier = Modifier) {
    val tone = CtiTheme.colors.status.rejected
    Row(
        modifier = modifier
            .height(24.dp)
            .clip(CtiShapes.pill)
            .background(tone.container)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Filled.ErrorOutline, null, tint = tone.content, modifier = Modifier.size(12.dp))
        Text("Expired", color = tone.content, style = MaterialTheme.typography.labelSmall)
    }
}

// -------------------- DELETE CONFIRMATION --------------------

@Composable
fun DeleteCertificateDialog(
    cert: Certificate,
    deleting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val c = CtiTheme.colors
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        icon = { IconBadge(Icons.Filled.DeleteOutline, MaterialTheme.colorScheme.error, size = 48.dp) },
        title = { Text("Delete certificate?", color = c.ink) },
        text = {
            Text(
                "\"${cert.name.ifBlank { "This certificate" }}\" and its file will be removed. This can't be undone.",
                color = c.inkDim
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !deleting) {
                Text(if (deleting) "Deleting…" else "Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.inkDim) } }
    )
}
