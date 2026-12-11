package com.example.cti_cart.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.IconBadge
import com.example.cti_cart.ui.theme.CtiTheme
import java.io.File

/** Creates an empty JPG in cacheDir/camera and returns a FileProvider content Uri for the camera app. */
fun createCameraImageUri(context: Context, target: String): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File.createTempFile("${target}_", ".jpg", dir)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

/** Bottom sheet: Take photo (camera) or Choose from gallery. Same design as Company details. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageSourceSheet(
    title: String,
    onDismiss: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onPdf: (() -> Unit)? = null
) {
    val c = CtiTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        contentColor = c.ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = c.hairline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = c.ink)
            Text(
                if (onPdf != null) "Take a photo, choose an image, or upload a PDF"
                else "Take a new photo or choose one from your gallery",
                style = MaterialTheme.typography.bodyMedium,
                color = c.inkMute
            )
            Spacer(Modifier.height(4.dp))
            ImageSourceOption(Icons.Filled.PhotoCamera, "Take photo", "Use the camera", onCamera)
            ImageSourceOption(Icons.Filled.PhotoLibrary, "Choose from gallery", "Pick an existing image", onGallery)
            if (onPdf != null) {
                ImageSourceOption(Icons.Filled.PictureAsPdf, "Upload PDF", "Pick a PDF document", onPdf)
            }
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
