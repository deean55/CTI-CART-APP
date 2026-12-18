package com.example.cti_cart.ui.components

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.cti_cart.model.Machine
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiIconButton
import com.example.cti_cart.ui.designsystem.SpecChip
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.NumberText

/**
 * Read-only view of one `machines` document. Only fields the app already writes
 * (see FirebaseRepository.uploadMachineWithImage / AddMachineScreen.updateMachine) are read.
 */
data class MachineUi(
    val id: String,
    val name: String,
    val machineType: String,
    val imageUrl: String?,
    val hourlyRate: String,
    val utilization: String,
    val status: String,
    val specs: List<String>,
    /** Every photo on the document in display order (see [machinePhotoUrls]); the first is the cover. */
    val imageUrls: List<String> = emptyList()
)

private fun List<*>?.photoStrings(): List<String> =
    this?.filterIsInstance<String>()?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

/**
 * Every photo of a machine, in display order (first = cover):
 * `imageUrls` (written by the multi-photo build) when present, otherwise the older `imageUrl` /
 * `images` fields. De-duplicated.
 */
fun machinePhotoUrls(machine: Map<String, Any>): List<String> {
    val multi = (machine["imageUrls"] as? List<*>).photoStrings()
    if (multi.isNotEmpty()) return multi.distinct()
    val single = (machine["imageUrl"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
    return (listOfNotNull(single) + (machine["images"] as? List<*>).photoStrings()).distinct()
}

private fun Map<String, Any>.str(key: String): String = when (val v = this[key]) {
    null -> ""
    is String -> v.trim()
    is Double -> if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
    else -> v.toString().trim()
}

/** Number as text, or "" when missing / zero (forms store 0 for blank fields). */
private fun Map<String, Any>.num(key: String): String {
    val s = str(key)
    val d = s.toDoubleOrNull() ?: return s
    return if (d == 0.0) "" else if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()
}

/**
 * Availability label for a machine card. Reads the status field, falling back to the older
 * availability / available fields (text or boolean). Machines saved without any
 * availability field (the current Add Machine flow never wrote one) count as Available,
 * so a machine is only shown as busy / unavailable when it is explicitly marked so.
 */
internal fun machineAvailability(machine: Map<String, Any>): String {
    for (key in listOf("status", "availability", "available")) {
        when (val v = machine[key]) {
            null -> continue
            is Boolean -> return if (v) "Available" else "Unavailable"
            else -> {
                val s = v.toString().trim()
                if (s.isEmpty()) continue
                return when (s.lowercase()) {
                    "available", "true", "yes", "free", "idle" -> "Available"
                    "unavailable", "false", "no" -> "Unavailable"
                    "busy", "in use", "in_use" -> "Busy"
                    "maintenance" -> "Maintenance"
                    else -> s.replaceFirstChar { it.uppercase() }
                }
            }
        }
    }
    return "Available"
}

fun machineUiFrom(machine: Map<String, Any>, documentId: String? = null): MachineUi {
    val type = machine.str("machineType")
    val t = type.trim().lowercase()
    val isHmc = t == "hmc"

    val specs = mutableListOf<String>()
    fun addNum(key: String, prefix: String = "", suffix: String = "") {
        machine.num(key).takeIf { it.isNotEmpty() }?.let { specs += "$prefix$it$suffix" }
    }
    fun addStr(key: String, prefix: String = "", suffix: String = "") {
        machine.str(key).takeIf { it.isNotEmpty() }?.let { specs += "$prefix$it$suffix" }
    }
    fun addTravel() {
        val travels = listOf("xTravel" to "X", "yTravel" to "Y", "zTravel" to "Z")
            .mapNotNull { (k, axis) -> machine.num(k).takeIf { it.isNotEmpty() }?.let { axis to it } }
        if (travels.isNotEmpty()) {
            specs += if (travels.size >= 2) {
                "${travels.joinToString(" × ") { it.first }} ${travels.joinToString(" × ") { it.second }} mm"
            } else {
                "${travels[0].first} travel ${travels[0].second} mm"
            }
        }
    }
    fun addControl() {
        addStr("axisCount")
        addStr("spindleTaper")
        addStr("controlSystem")
    }
    /** Table size / bed size text; adds "mm" only when the text has no unit yet. */
    fun addSize(key: String, prefix: String) {
        val v = machine.str(key)
        if (v.isNotEmpty()) specs += prefix + v + if (v.any { it.isLetter() }) "" else " mm"
    }

    when (t) {
        "vtl" -> {
            addNum("tableDiameter", "Table Ø ", " mm")
            addNum("maxTurningDiameter", "Max Ø ", " mm")
            addNum("maxTurningHeight", "Height ", " mm")
            addTravel()
            addNum("maxTableLoad", "Load ", " kg")
            addNum("spindleSpeed", "", " RPM")
            if (machine["liveTooling"] == true) specs += "Live tooling"
            addControl()
        }
        "double column vmc" -> {
            addTravel()
            addNum("columnDistance", "Columns ", " mm")
            addSize("tableSize", "Table ")
            addNum("maxTableLoad", "Load ", " kg")
            addNum("atcCapacity", "ATC ", " tools")
            addNum("spindleSpeed", "", " RPM")
            addControl()
        }
        "turnmill" -> {
            addNum("maxTurningDiameter", "Max Ø ", " mm")
            addNum("maxTurningLength", "Length ", " mm")
            addNum("chuckSize", "Chuck ", "\"")
            addTravel()
            addControl()
            addNum("spindleBore", "Bore ", " mm")
            addNum("spindleSpeed", "", " RPM")
            addNum("millingSpindleSpeed", "Mill ", " RPM")
            if (machine["subSpindle"] == true) specs += "Sub-spindle"
        }
        "gear machines" -> {
            addStr("gearMachineType")
            addNum("maxModule", "Module ", " mm")
            addNum("maxWorkpieceDiameter", "Workpiece Ø ", " mm")
            addNum("maxFaceWidth", "Face ", " mm")
            addNum("maxHelixAngle", "Helix ", "°")
            addStr("axisCount")
            addStr("controlSystem")
        }
        "press machines" -> {
            addStr("pressType")
            addNum("pressCapacity", "", " Ton")
            addNum("strokeLength", "Stroke ", " mm")
            addNum("shutHeight", "Shut ", " mm")
            addSize("bedSize", "Bed ")
            addNum("strokesPerMinute", "", " SPM")
            addStr("controlSystem")
        }
        else -> {
            // Existing types: VMC, HMC, CNC Turning Center, Horizontal Boring Machine (unchanged).
            val isTurning = type.contains("turn", ignoreCase = true)
            if (isTurning) {
                machine.num("maxTurningDiameter").takeIf { it.isNotEmpty() }?.let { specs += "Max Ø $it mm" }
                machine.num("maxTurningLength").takeIf { it.isNotEmpty() }?.let { specs += "Length $it mm" }
                machine.num("chuckSize").takeIf { it.isNotEmpty() }?.let { specs += "Chuck $it\"" }
            }

            addTravel()
            addControl()

            if (isTurning) {
                machine.num("spindleBore").takeIf { it.isNotEmpty() }?.let { specs += "Bore $it mm" }
                machine.num("spindleSpeed").takeIf { it.isNotEmpty() }?.let { specs += "$it RPM" }
            }
            if (isHmc) {
                machine.num("palletSize").takeIf { it.isNotEmpty() }?.let { specs += "Pallet $it mm" }
                machine.num("numberOfPallets").takeIf { it.isNotEmpty() }?.let { specs += "$it pallets" }
                if (machine["bAxis"] == true) {
                    val deg = machine.str("bAxisDegree")
                    specs += if (deg.isNotEmpty() && deg != "0") "B axis $deg°" else "B axis"
                }
            }
        }
    }

    val photos = machinePhotoUrls(machine)
    val image = photos.firstOrNull()

    return MachineUi(
        id = machine.str("id").ifEmpty { documentId.orEmpty() },
        name = machine.str("name"),
        machineType = type,
        imageUrl = image,
        hourlyRate = machine.str("hourlyRate"),
        utilization = machine.num("utilization"),
        status = machineAvailability(machine),
        specs = specs,
        imageUrls = photos
    )
}

/** Rounded machine photo with a tinted placeholder when there is no image. */
@Composable
fun MachinePhoto(
    imageUrl: String?,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(18.dp)
) {
    val c = CtiTheme.colors
    Box(
        modifier = modifier
            .clip(shape)
            .background(c.surfaceTint),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.PrecisionManufacturing,
            contentDescription = null,
            tint = c.accentOnSurface.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxSize(0.42f)
        )
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = "Machine photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Swipeable photo carousel: scale + parallax per page and gold page-indicator dots.
 * Falls back to the plain [MachinePhoto] when there is at most one photo.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MachinePhotoPager(
    imageUrls: List<String>,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(18.dp)
) {
    if (imageUrls.size <= 1) {
        MachinePhoto(imageUrls.firstOrNull(), modifier, shape)
        return
    }
    val c = CtiTheme.colors
    val pagerState = androidx.compose.foundation.pager.rememberPagerState { imageUrls.size }
    Box(modifier.clip(shape).background(c.surfaceTint)) {
        androidx.compose.foundation.pager.HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1
        ) { page ->
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // distance of this page from the settled page, -1..1
                        val offset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        val a = kotlin.math.abs(offset).coerceIn(0f, 1f)
                        val s = 1f - 0.08f * a
                        scaleX = s; scaleY = s
                        alpha = 1f - 0.35f * a
                    }
            ) {
                AsyncImage(
                    model = imageUrls[page],
                    contentDescription = "Machine photo ${page + 1} of ${imageUrls.size}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // parallax: the photo drifts slower than the page
                            val offset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                            translationX = offset * size.width * 0.25f
                            val s = 1.18f
                            scaleX = s; scaleY = s
                        }
                )
            }
        }
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.38f))
                .padding(horizontal = 7.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(imageUrls.size) { i ->
                val selected = pagerState.currentPage == i
                val w by androidx.compose.animation.core.animateDpAsState(if (selected) 14.dp else 5.dp, label = "dotW")
                Box(
                    Modifier
                        .height(5.dp)
                        .width(w)
                        .clip(CircleShape)
                        .background(if (selected) c.accent else c.accent.copy(alpha = 0.35f))
                )
            }
        }
        // "2 / 4" counter in the top-right corner
        val counter = "${pagerState.currentPage + 1} / ${imageUrls.size}"
        Text(
            counter,
            color = c.accent,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .border(1.dp, c.accent.copy(alpha = 0.55f), CircleShape)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/** Availability badge (Available in teal; busy / unavailable / maintenance in amber). */
@Composable
fun MachineStatusBadge(status: String, modifier: Modifier = Modifier) {
    if (status.isBlank()) return
    val t = CtiTheme.colors.status
    val key = status.trim().lowercase()
    val tone = when (key) {
        "available" -> t.accepted
        "busy", "in use", "unavailable", "maintenance" -> t.pending
        else -> t.neutral
    }
    Row(
        modifier = modifier
            .height(26.dp)
            .clip(CtiShapes.pill)
            .background(tone.container)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(tone.content))
        Text(
            status.trim().replaceFirstChar { it.uppercase() },
            color = tone.content,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

/**
 * Cobalt Studio machine card: photo, name + type, spec chips, rate / utilization,
 * optional availability badge and optional Edit / Delete actions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MachineListCard(
    machine: MachineUi,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val c = CtiTheme.colors
    val photos = machine.imageUrls.ifEmpty { listOfNotNull(machine.imageUrl) }
    val multiPhoto = photos.size > 1
    CtiCard(modifier = modifier.fillMaxWidth(), contentPadding = 14.dp) {
        if (multiPhoto) {
            // Several photos: full-width banner carousel on top so swiping is easy,
            // details underneath.
            MachinePhotoPager(
                imageUrls = photos,
                modifier = Modifier.fillMaxWidth().height(190.dp)
            )
            Spacer(Modifier.height(12.dp))
        }
        Row(verticalAlignment = Alignment.Top) {
            if (!multiPhoto) {
                MachinePhotoPager(
                    imageUrls = photos,
                    modifier = Modifier.size(width = 108.dp, height = 124.dp)
                )
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            machine.name.ifBlank { "Unnamed machine" },
                            style = MaterialTheme.typography.titleMedium,
                            color = c.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (machine.machineType.isNotBlank()) {
                            Text(
                                machine.machineType,
                                style = MaterialTheme.typography.labelMedium,
                                color = c.accentOnSurface
                            )
                        }
                    }
                    if (machine.status.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        MachineStatusBadge(machine.status)
                    }
                }
                if (machine.specs.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        machine.specs.forEach { SpecChip(it, numeric = it.any(Char::isDigit)) }
                    }
                }
            }
        }

        if (machine.hourlyRate.isNotBlank() || machine.utilization.isNotBlank() || onEdit != null || onDelete != null) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = c.hairline)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (machine.hourlyRate.isNotBlank()) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("₹${machine.hourlyRate}", style = NumberText.value.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize), color = c.ink)
                        Text(" / hr", style = MaterialTheme.typography.bodySmall, color = c.inkMute)
                    }
                }
                if (machine.utilization.isNotBlank()) {
                    if (machine.hourlyRate.isNotBlank()) {
                        Text("  ·  ", style = MaterialTheme.typography.bodySmall, color = c.inkMute)
                    }
                    Text("Utilization ", style = MaterialTheme.typography.bodySmall, color = c.inkMute)
                    Text("${machine.utilization}%", style = NumberText.small, color = c.inkDim)
                }
                Spacer(Modifier.weight(1f))
                if (onEdit != null) {
                    CtiIconButton(
                        Icons.Filled.Edit, "Edit machine", onEdit,
                        tint = c.accentOnSurface, container = c.surfaceTint, size = 38.dp
                    )
                }
                if (onDelete != null) {
                    Spacer(Modifier.width(8.dp))
                    CtiIconButton(
                        Icons.Filled.DeleteOutline, "Delete machine", onDelete,
                        tint = MaterialTheme.colorScheme.error,
                        container = c.status.rejected.container, size = 38.dp
                    )
                }
            }
        }
    }
}

/** Kept for compatibility with older callers that use the [Machine] model. */
@Composable
fun MachineCard(machine: Machine) {
    MachineListCard(
        MachineUi(
            id = machine.id,
            name = machine.name,
            machineType = "",
            imageUrl = machine.imageUrl.takeIf { it.isNotBlank() },
            hourlyRate = machine.hourlyRate,
            utilization = machine.utilization,
            status = "",
            specs = emptyList()
        )
    )
}
