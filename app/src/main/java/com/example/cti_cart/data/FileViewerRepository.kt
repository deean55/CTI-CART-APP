package com.example.cti_cart.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

enum class FileKind { Image, Pdf, Other }

data class LoadedFile(
    val file: File,
    val fileName: String,
    val mimeType: String,
    val kind: FileKind
)

/**
 * Downloads a drawing / certificate into cacheDir/viewer so it can be rendered natively
 * (images, PDFs via PdfRenderer) or handed to another app through the existing FileProvider.
 */
object FileViewerRepository {

    const val AUTHORITY_SUFFIX = ".fileprovider"

    private val imageExt = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")

    fun viewerDir(context: Context): File = File(context.cacheDir, "viewer").apply { mkdirs() }

    /** Best-effort file name from the URL (Firebase Storage paths are URL-encoded: .../o/dir%2Fname.pdf?...). */
    fun fileNameFromUrl(url: String): String {
        val uri = Uri.parse(url)
        val fromQuery = uri.getQueryParameter("filename")
        val raw = fromQuery ?: run {
            val path = uri.encodedPath ?: ""
            val last = path.substringAfterLast('/')
            try { URLDecoder.decode(last, "UTF-8") } catch (e: Exception) { last }
        }
        val name = raw.substringAfterLast('/').substringAfterLast('\\').trim()
        return sanitize(name).ifBlank { "file" }
    }

    private fun sanitize(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").take(120)

    private fun ext(name: String): String = name.substringAfterLast('.', "").lowercase()

    private fun extForMime(mime: String): String = when (mime.substringBefore(';').trim().lowercase()) {
        "application/pdf" -> "pdf"
        "image/jpeg" -> "jpg"
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        "image/bmp" -> "bmp"
        "image/heic" -> "heic"
        else -> ""
    }

    fun mimeForName(name: String): String = when (ext(name)) {
        "pdf" -> "application/pdf"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "bmp" -> "image/bmp"
        "heic", "heif" -> "image/heic"
        "doc" -> "application/msword"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xls" -> "application/vnd.ms-excel"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "dwg" -> "image/vnd.dwg"
        "dxf" -> "image/vnd.dxf"
        "zip" -> "application/zip"
        "txt" -> "text/plain"
        "step", "stp" -> "application/step"
        else -> "application/octet-stream"
    }

    /** File type from magic bytes, which beats any name or header. */
    private fun sniff(file: File): FileKind? = try {
        val b = ByteArray(12)
        val n = file.inputStream().use { it.read(b) }
        fun at(i: Int) = b[i].toInt() and 0xFF
        when {
            n >= 4 && b[0] == '%'.code.toByte() && b[1] == 'P'.code.toByte() && b[2] == 'D'.code.toByte() && b[3] == 'F'.code.toByte() -> FileKind.Pdf
            n >= 3 && at(0) == 0xFF && at(1) == 0xD8 -> FileKind.Image
            n >= 4 && at(0) == 0x89 && b[1] == 'P'.code.toByte() && b[2] == 'N'.code.toByte() -> FileKind.Image
            n >= 6 && b[0] == 'G'.code.toByte() && b[1] == 'I'.code.toByte() && b[2] == 'F'.code.toByte() -> FileKind.Image
            n >= 2 && b[0] == 'B'.code.toByte() && b[1] == 'M'.code.toByte() -> FileKind.Image
            n >= 12 && b[0] == 'R'.code.toByte() && b[1] == 'I'.code.toByte() && b[8] == 'W'.code.toByte() && b[9] == 'E'.code.toByte() -> FileKind.Image
            n >= 12 && b[4] == 'f'.code.toByte() && b[5] == 't'.code.toByte() && b[6] == 'y'.code.toByte() && b[7] == 'p'.code.toByte() &&
                String(b, 8, 4).startsWith("hei") -> FileKind.Image
            else -> null
        }
    } catch (e: Exception) {
        null
    }

    fun detectKind(file: File, fileName: String, mime: String): FileKind {
        sniff(file)?.let { return it }
        val m = mime.substringBefore(';').trim().lowercase()
        if (m == "application/pdf") return FileKind.Pdf
        if (m.startsWith("image/") && !m.contains("dwg") && !m.contains("dxf")) return FileKind.Image
        return when (ext(fileName)) {
            "pdf" -> FileKind.Pdf
            in imageExt -> FileKind.Image
            else -> FileKind.Other
        }
    }

    /**
     * Fetch [url] (http/https, content:// or file://) into cacheDir/viewer.
     * [onProgress] gets 0f..1f, or -1f when the size is unknown.
     */
    suspend fun load(context: Context, url: String, onProgress: (Float) -> Unit): LoadedFile = withContext(Dispatchers.IO) {
        val dir = viewerDir(context)
        // Drop files older than a day so the cache doesn't grow forever.
        dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000L }?.forEach { it.delete() }

        val uri = Uri.parse(url)
        val scheme = uri.scheme?.lowercase()
        var name = fileNameFromUrl(url)
        var mime = ""

        val key = MessageDigest.getInstance("MD5").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)
        val target = File(dir, "${key}_$name")
        val meta = File(dir, "${key}_$name.meta")

        if (scheme == "content" || scheme == "file" || scheme == "android.resource") {
            if (scheme == "content") {
                mime = context.contentResolver.getType(uri) ?: ""
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0)?.takeIf { it.isNotBlank() }?.let { name = sanitize(it) }
                }
            }
            val local = File(dir, "${key}_$name")
            context.contentResolver.openInputStream(uri)?.use { input ->
                local.outputStream().use { input.copyTo(it) }
            } ?: throw Exception("Couldn't open this file.")
            onProgress(1f)
            return@withContext LoadedFile(local, name, mime.ifBlank { mimeForName(name) }, detectKind(local, name, mime))
        }

        if (scheme != "http" && scheme != "https") throw Exception("This file link isn't supported.")

        if (target.exists() && target.length() > 0 && meta.exists()) {
            mime = meta.readText().trim()
            onProgress(1f)
            return@withContext LoadedFile(target, name, mime.ifBlank { mimeForName(name) }, detectKind(target, name, mime))
        }

        val part = File(dir, "${key}_$name.part")
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            instanceFollowRedirects = true
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw Exception("Couldn't download the file (HTTP $code).")
            mime = conn.contentType ?: ""
            val disposition = conn.getHeaderField("Content-Disposition")
            if (disposition != null) {
                val star = Regex("filename\\*=(?:UTF-8'')?([^;]+)", RegexOption.IGNORE_CASE).find(disposition)?.groupValues?.get(1)
                val plain = Regex("filename=\"?([^\";]+)\"?", RegexOption.IGNORE_CASE).find(disposition)?.groupValues?.get(1)
                val dn = (star?.let { try { URLDecoder.decode(it.trim().trim('"'), "UTF-8") } catch (e: Exception) { null } } ?: plain)
                    ?.trim()?.trim('"')
                if (!dn.isNullOrBlank()) name = sanitize(dn.substringAfterLast('/'))
            }
            val total = conn.contentLengthLong
            var read = 0L
            conn.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        read += n
                        onProgress(if (total > 0) (read.toFloat() / total).coerceIn(0f, 1f) else -1f)
                    }
                }
            }
            if (part.length() == 0L) throw Exception("The file is empty.")
        } finally {
            conn.disconnect()
        }

        // Rename to include a name learned from Content-Disposition, and add an extension if missing.
        var finalName = name
        if (ext(finalName).isBlank()) {
            val e = extForMime(mime).ifBlank { if (sniff(part) == FileKind.Pdf) "pdf" else "" }
            if (e.isNotBlank()) finalName = "$finalName.$e"
        }
        val finalFile = File(dir, "${key}_$finalName")
        part.renameTo(finalFile)
        File(dir, "${key}_$finalName.meta").writeText(mime)
        onProgress(1f)
        val shownMime = mime.ifBlank { mimeForName(finalName) }
        LoadedFile(finalFile, finalName, shownMime, detectKind(finalFile, finalName, shownMime))
    }

    /** Content URI other apps can read (existing FileProvider). */
    fun shareUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, file)
}
