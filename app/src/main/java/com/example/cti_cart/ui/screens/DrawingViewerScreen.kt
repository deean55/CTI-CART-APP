package com.example.cti_cart.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.SubcomposeAsyncImage
import com.example.cti_cart.data.FileKind
import com.example.cti_cart.data.FileViewerRepository
import com.example.cti_cart.data.LoadedFile
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiButtonStyle
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiIconButton
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.IconBadge
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// -------------------- SCREEN --------------------

@Composable
fun DrawingViewerScreen(
    navController: NavController,
    fileUrl: String
) {
    val context = LocalContext.current
    var loaded by remember(fileUrl) { mutableStateOf<LoadedFile?>(null) }
    var error by remember(fileUrl) { mutableStateOf<String?>(null) }
    var progress by remember(fileUrl) { mutableFloatStateOf(0f) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(fileUrl, reloadKey) {
        error = null
        progress = 0f
        try {
            loaded = FileViewerRepository.load(context, fileUrl) { progress = it }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "Couldn't load this file."
        }
    }

    ViewerLayout(
        title = loaded?.fileName ?: FileViewerRepository.fileNameFromUrl(fileUrl),
        loaded = loaded,
        error = error,
        progress = progress,
        onBack = { navController.popBackStack() },
        onRetry = { reloadKey++ },
        onShare = { loaded?.let { shareFile(context, it) } },
        onOpenWith = { loaded?.let { openFile(context, it) } }
    )
}

private fun mimeFor(f: LoadedFile): String =
    f.mimeType.takeIf { it.isNotBlank() && it != "application/octet-stream" }
        ?: FileViewerRepository.mimeForName(f.fileName)

private fun openFile(context: Context, f: LoadedFile) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(FileViewerRepository.shareUri(context, f.file), mimeFor(f))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Open with").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No app on this phone can open this file.", Toast.LENGTH_SHORT).show()
    }
}

private fun shareFile(context: Context, f: LoadedFile) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeFor(f)
        putExtra(Intent.EXTRA_STREAM, FileViewerRepository.shareUri(context, f.file))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No app to share with.", Toast.LENGTH_SHORT).show()
    }
}

// -------------------- LAYOUT --------------------

/** Stateless layout (also used for previews). [contentOverride] replaces the file body in previews. */
@Composable
fun ViewerLayout(
    title: String,
    loaded: LoadedFile?,
    error: String?,
    progress: Float,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onShare: () -> Unit,
    onOpenWith: () -> Unit,
    contentOverride: (@Composable () -> Unit)? = null
) {
    val c = CtiTheme.colors
    val ready = loaded != null
    Column(Modifier.fillMaxSize().glassScreen()) {
        CtiTopBar(
            title = title,
            subtitle = loaded?.let {
                when (it.kind) { FileKind.Pdf -> "PDF document"; FileKind.Image -> "Image"; FileKind.Other -> "File" }
            },
            onBack = onBack,
            actions = {
                CtiIconButton(Icons.Filled.Share, "Share", onShare, enabled = ready, tint = if (ready) c.ink else c.inkMute)
                Spacer(Modifier.width(8.dp))
                CtiIconButton(Icons.AutoMirrored.Filled.OpenInNew, "Open with", onOpenWith, enabled = ready, tint = if (ready) c.ink else c.inkMute)
            }
        )
        if (ready && progress in 0f..0.999f) {
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = c.accent)
        }
        Box(Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()) {
            when {
                contentOverride != null -> contentOverride()
                error != null -> ViewerMessage(
                    icon = Icons.Filled.BrokenImage,
                    title = "Couldn't open this file",
                    message = error,
                    actionText = "Try again",
                    onAction = onRetry
                )
                loaded == null -> DownloadProgress(title, progress)
                loaded.kind == FileKind.Image -> ZoomableImage(loaded)
                loaded.kind == FileKind.Pdf -> PdfPages(loaded, onOpenWith)
                else -> OtherFileCard(loaded, onOpenWith, onShare)
            }
        }
    }
}

@Composable
private fun DownloadProgress(name: String, progress: Float) {
    val c = CtiTheme.colors
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (progress > 0f) {
            CircularProgressIndicator(progress = { progress }, color = c.accentOnSurface, trackColor = c.surfaceTint)
        } else {
            CircularProgressIndicator(color = c.accentOnSurface, trackColor = c.surfaceTint)
        }
        Spacer(Modifier.height(18.dp))
        Text("Downloading…", style = MaterialTheme.typography.titleMedium, color = c.ink)
        Spacer(Modifier.height(4.dp))
        Text(
            if (progress > 0f) "$name · ${(progress * 100).toInt()}%" else name,
            style = MaterialTheme.typography.bodySmall,
            color = c.inkMute,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ViewerMessage(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    message: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = CtiTheme.colors
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconBadge(icon, c.inkDim, size = 64.dp)
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = c.inkDim, textAlign = TextAlign.Center)
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            CtiButton(actionText, onAction, height = 48.dp)
        }
    }
}

// -------------------- ZOOM / PAN --------------------

private class ZoomState {
    var scale by mutableFloatStateOf(1f)
    var offset by mutableStateOf(Offset.Zero)
    var size by mutableStateOf(IntSize.Zero)

    fun clamp(o: Offset, s: Float): Offset {
        val maxX = size.width * (s - 1f) / 2f
        val maxY = size.height * (s - 1f) / 2f
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }

    fun reset() { scale = 1f; offset = Offset.Zero }

    fun toggleDoubleTap() {
        if (scale > 1.05f) reset() else { scale = 2.5f; offset = Offset.Zero }
    }
}

/**
 * Pinch to zoom, drag to pan (only while zoomed, so a list underneath still scrolls at 1x),
 * double-tap to zoom in / out.
 */
private fun Modifier.zoomPan(state: ZoomState, maxScale: Float = 5f): Modifier = this
    .onSizeChanged { state.size = it }
    .clipToBounds()
    .pointerInput(state) {
        detectTapGestures(onDoubleTap = { state.toggleDoubleTap() })
    }
    .pointerInput(state) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            do {
                val event = awaitPointerEvent()
                val pressed = event.changes.count { it.pressed }
                if (pressed >= 2 || (pressed == 1 && state.scale > 1.01f)) {
                    val zoom = if (pressed >= 2) event.calculateZoom() else 1f
                    val pan = event.calculatePan()
                    val newScale = (state.scale * zoom).coerceIn(1f, maxScale)
                    state.scale = newScale
                    state.offset = if (newScale <= 1.01f) Offset.Zero else state.clamp(state.offset + pan * newScale, newScale)
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }

private fun Modifier.zoomLayer(state: ZoomState): Modifier = graphicsLayer {
    scaleX = state.scale
    scaleY = state.scale
    translationX = state.offset.x
    translationY = state.offset.y
}

// -------------------- IMAGE --------------------

@Composable
private fun ZoomableImage(loaded: LoadedFile) {
    val c = CtiTheme.colors
    val zoom = remember(loaded.file) { ZoomState() }
    Box(Modifier.fillMaxSize().zoomPan(zoom)) {
        SubcomposeAsyncImage(
            model = loaded.file,
            contentDescription = loaded.fileName,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().padding(8.dp).zoomLayer(zoom),
            loading = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.accentOnSurface)
                }
            },
            error = {
                ViewerMessage(Icons.Filled.BrokenImage, "Couldn't show this image", "The file may be damaged or in a format this phone can't display.")
            }
        )
    }
}

// -------------------- PDF --------------------

/** Keeps one PdfRenderer open; renders are serialised because PdfRenderer allows one open page at a time. */
private class PdfDoc(file: java.io.File) {
    private val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = PdfRenderer(pfd)
    private val lock = Mutex()
    val pageCount: Int get() = renderer.pageCount

    suspend fun render(index: Int, widthPx: Int): Pair<Bitmap, Float>? = withContext(Dispatchers.IO) {
        lock.withLock {
            try {
                renderer.openPage(index).use { page ->
                    val ratio = page.height.toFloat() / page.width.toFloat()
                    // Render sharper than the screen so zooming stays legible, capped for memory.
                    val w = (widthPx * 2).coerceIn(300, 2400)
                    val h = (w * ratio).toInt().coerceAtMost(4800)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(AndroidColor.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp to ratio
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    fun close() {
        try { renderer.close() } catch (e: Exception) {}
        try { pfd.close() } catch (e: Exception) {}
    }
}

@Composable
private fun PdfPages(loaded: LoadedFile, onOpenWith: () -> Unit) {
    val c = CtiTheme.colors
    var failed by remember(loaded.file) { mutableStateOf(false) }
    val doc by produceState<PdfDoc?>(null, loaded.file) {
        value = try { PdfDoc(loaded.file) } catch (e: Throwable) { failed = true; null }
        awaitDispose { value?.close() }
    }
    val d = doc
    when {
        failed -> ViewerMessage(
            Icons.Filled.PictureAsPdf, "Couldn't open this PDF",
            "It may be password-protected or damaged. Try opening it in another app.",
            "Open in another app", onOpenWith
        )
        d == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = c.accentOnSurface)
        }
        else -> PdfPagesContent(d)
    }
}

@Composable
private fun PdfPagesContent(doc: PdfDoc) {
    val c = CtiTheme.colors
    val listState = rememberLazyListState()
    val zoom = remember { ZoomState() }
    var widthPx by remember { mutableIntStateOf(0) }
    val current by remember { derivedStateOf { listState.firstVisibleItemIndex + 1 } }

    Box(Modifier.fillMaxSize().onSizeChanged { widthPx = it.width }.zoomPan(zoom)) {
        if (widthPx > 0) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().zoomLayer(zoom),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 64.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(doc.pageCount) { index ->
                    PdfPage(doc, index, widthPx)
                }
            }
        }
        if (doc.pageCount > 0) {
            Surface(
                shape = CtiShapes.pill,
                color = c.surface.copy(alpha = 0.92f),
                border = androidx.compose.foundation.BorderStroke(1.dp, com.example.cti_cart.ui.designsystem.GlassTokens.GoldBorderBrush),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
            ) {
                Text(
                    "$current / ${doc.pageCount}",
                    color = c.accentOnSurface,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun PdfPage(doc: PdfDoc, index: Int, widthPx: Int) {
    val c = CtiTheme.colors
    val rendered by produceState<Pair<Bitmap, Float>?>(null, doc, index, widthPx) {
        value = doc.render(index, widthPx)
    }
    val r = rendered
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White)
    ) {
        if (r != null) {
            Image(
                bitmap = r.first.asImageBitmap(),
                contentDescription = "Page ${index + 1}",
                modifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.FillWidth
            )
        } else {
            Box(
                Modifier.fillMaxWidth().height(420.dp),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator(color = c.accentOnSurface, modifier = Modifier.size(28.dp)) }
        }
    }
}

// -------------------- OTHER FILES --------------------

@Composable
private fun OtherFileCard(loaded: LoadedFile, onOpenWith: () -> Unit, onShare: () -> Unit) {
    val c = CtiTheme.colors
    val ext = loaded.fileName.substringAfterLast('.', "").uppercase()
    val sizeKb = loaded.file.length() / 1024.0
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center) {
        CtiCard(Modifier.fillMaxWidth(), contentPadding = 24.dp) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                IconBadge(Icons.Filled.InsertDriveFile, c.accentOnSurface, size = 72.dp)
                Spacer(Modifier.height(16.dp))
                Text(loaded.fileName, style = MaterialTheme.typography.titleMedium, color = c.ink, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(
                    listOfNotNull(
                        ext.takeIf { it.isNotBlank() && it.length <= 5 }?.let { "$it file" },
                        if (sizeKb >= 1024) String.format("%.1f MB", sizeKb / 1024) else String.format("%.0f KB", sizeKb)
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkMute
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "This file type can't be shown here. Open it in another app to view it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.inkDim,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                CtiButton(
                    "Open in another app", onOpenWith,
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                CtiButton(
                    "Share", onShare,
                    style = CtiButtonStyle.Secondary,
                    icon = Icons.Filled.Share,
                    height = 50.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
