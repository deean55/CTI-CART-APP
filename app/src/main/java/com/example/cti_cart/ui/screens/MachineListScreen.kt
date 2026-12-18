package com.example.cti_cart.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import com.example.cti_cart.ui.designsystem.GlassAlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.ui.components.MachineListCard
import com.example.cti_cart.ui.components.MachineUi
import com.example.cti_cart.ui.components.machineUiFrom
import com.example.cti_cart.ui.components.machinePhotoUrls
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.CtiButtonStyle
import com.example.cti_cart.ui.designsystem.EmptyState
import com.example.cti_cart.ui.designsystem.IconBadge
import com.example.cti_cart.ui.designsystem.LineArts
import com.example.cti_cart.ui.designsystem.SectionHeader
import com.example.cti_cart.ui.designsystem.SkeletonList
import com.example.cti_cart.ui.theme.CtiTheme

// -------------------- SHARED LOADING / DELETE STATE --------------------

/** Loads the signed-in supplier's machines and reloads whenever the screen resumes. */
class SupplierMachinesState {
    var machines by mutableStateOf<List<MachineUi>>(emptyList())
    var raw by mutableStateOf<List<Map<String, Any>>>(emptyList())
    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
    internal var reloadKey by mutableIntStateOf(0)

    fun reload() {
        reloadKey++
    }
}

@Composable
fun rememberSupplierMachines(): SupplierMachinesState {
    val state = remember { SupplierMachinesState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) state.reload()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.reloadKey) {
        if (state.machines.isEmpty()) state.isLoading = true
        FirebaseRepository.getMachinesBySupplier(
            onResult = { list ->
                state.raw = list
                state.machines = list.map { machineUiFrom(it) }
                state.error = null
                state.isLoading = false
            },
            onFailure = { e ->
                state.error = e.message ?: "Couldn't load your machines."
                state.isLoading = false
            }
        )
    }
    return state
}

private fun imageUrlOf(machine: Map<String, Any>): String? =
    (machine["imageUrl"] as? String)?.takeIf { it.isNotBlank() }
        ?: (machine["images"] as? List<*>)?.firstOrNull { it is String && it.isNotBlank() } as? String

// -------------------- MACHINE LIST SECTION (bottom of Add Machine) --------------------

@Composable
fun MachineListSection(
    navController: NavController,
    state: SupplierMachinesState = rememberSupplierMachines()
) {
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<MachineUi?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = if (state.isLoading) "Added machines"
            else "Added machines (${state.machines.size})",
            actionText = if (state.machines.isNotEmpty()) "View all" else null,
            onAction = if (state.machines.isNotEmpty()) ({ navController.navigate("view_machines") }) else null
        )
        MachineListBody(
            state = state,
            embedded = true,
            onEdit = { m -> if (m.id.isNotEmpty()) navController.navigate("add_machine/${m.id}") },
            onDelete = { m -> pendingDelete = m },
            onAdd = null
        )
    }

    pendingDelete?.let { m ->
        DeleteMachineDialog(
            machine = m,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                pendingDelete = null
                deleteMachine(state, m, context)
            }
        )
    }
}

internal fun deleteMachine(state: SupplierMachinesState, m: MachineUi, context: android.content.Context) {
    if (m.id.isEmpty()) {
        Toast.makeText(context, "This machine can't be deleted (missing id)", Toast.LENGTH_SHORT).show()
        return
    }
    val raw = state.raw.firstOrNull { (it["id"] as? String) == m.id }
    FirebaseRepository.deleteMachine(
        documentId = m.id,
        imageUrl = raw?.let { imageUrlOf(it) } ?: m.imageUrl,
        imageUrls = raw?.let { machinePhotoUrls(it) } ?: m.imageUrls,
        onSuccess = {
            Toast.makeText(context, "Machine deleted", Toast.LENGTH_SHORT).show()
            state.reload()
        },
        onFailure = {
            Toast.makeText(context, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    )
}

// -------------------- LIST BODY: loading / error / empty / cards --------------------

@Composable
fun MachineListBody(
    state: SupplierMachinesState,
    embedded: Boolean,
    onEdit: (MachineUi) -> Unit,
    onDelete: (MachineUi) -> Unit,
    onAdd: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    when {
        state.isLoading -> SkeletonList(count = if (embedded) 2 else 3, modifier = modifier)

        state.error != null && state.machines.isEmpty() -> Column(
            modifier = modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                state.error ?: "",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            CtiButton("Try again", { state.reload() }, style = CtiButtonStyle.Secondary, height = 44.dp)
        }

        state.machines.isEmpty() -> EmptyState(
            title = "No machines added yet",
            message = "Add your first machine so buyers know what your workshop can make.",
            art = LineArts.vmc,
            actionText = if (onAdd != null) "Add machine" else null,
            onAction = onAdd,
            modifier = modifier
        )

        else -> Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            state.machines.forEach { m ->
                MachineListCard(
                    machine = m,
                    onEdit = { onEdit(m) },
                    onDelete = { onDelete(m) }
                )
            }
        }
    }
}

// -------------------- DELETE CONFIRMATION --------------------

@Composable
fun DeleteMachineDialog(
    machine: MachineUi,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val c = CtiTheme.colors
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        icon = { IconBadge(Icons.Filled.DeleteOutline, MaterialTheme.colorScheme.error, size = 48.dp) },
        title = { Text("Delete machine?", color = c.ink) },
        text = {
            Text(
                "\"${machine.name.ifBlank { "This machine" }}\" will be removed from your workshop. This can't be undone.",
                color = c.inkDim
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.inkDim) }
        }
    )
}

