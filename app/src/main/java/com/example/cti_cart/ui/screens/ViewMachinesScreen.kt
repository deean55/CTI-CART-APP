package com.example.cti_cart.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import com.example.cti_cart.ui.theme.White
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.cti_cart.ui.components.MachineListCard
import com.example.cti_cart.ui.components.MachineUi
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.designsystem.revealOnce
import com.example.cti_cart.ui.designsystem.rememberRevealSet
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme

/** "View machines": the supplier's own machines, in the Cobalt Studio supplier (emerald) theme. */
@Composable
fun ViewMachinesScreen(navController: NavController) {
    RoleTheme(supplier = true) { ViewMachinesContent(navController) }
}

@Composable
private fun ViewMachinesContent(navController: NavController) {
    val state = rememberSupplierMachines()
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<MachineUi?>(null) }

    ViewMachinesLayout(
        state = state,
        onBack = { navController.popBackStack() },
        onAdd = { navController.navigate("add_machine") },
        onEdit = { m -> if (m.id.isNotEmpty()) navController.navigate("add_machine/${m.id}") },
        onDelete = { m -> pendingDelete = m }
    )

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

/** Stateless layout so it can be rendered with sample data in screenshot tests. */
@Composable
fun ViewMachinesLayout(
    state: SupplierMachinesState,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (MachineUi) -> Unit,
    onDelete: (MachineUi) -> Unit
) {
    val c = CtiTheme.colors
    val count = state.machines.size
    val subtitle = when {
        state.isLoading -> "Loading…"
        count == 0 -> "No machines yet"
        count == 1 -> "1 machine"
        else -> "$count machines"
    }

    Box(
        Modifier
            .fillMaxSize()
            .glassScreen()
    ) {
        androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
            CtiTopBar(
                title = "My Machines",
                subtitle = subtitle,
                onBack = onBack,
                actions = {
                    if (!state.isLoading && state.machines.isNotEmpty()) {
                        AddMachinePill(onAdd)
                    }
                }
            )

            if (!state.isLoading && state.error == null && state.machines.isNotEmpty()) {
                val seen = rememberRevealSet()
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    itemsIndexed(state.machines, key = { i, m -> m.id.ifEmpty { "m$i" } }) { index, m ->
                        MachineListCard(
                            machine = m,
                            modifier = Modifier.revealOnce(seen, m.id.ifEmpty { "m$index" }, index),
                            onEdit = { onEdit(m) },
                            onDelete = { onDelete(m) }
                        )
                    }
                }
            } else {
                MachineListBody(
                    state = state,
                    embedded = false,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    onAdd = onAdd,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
        }

    }
}

/** "+ Add" pill in the top bar: adds a machine without covering any card. */
@Composable
private fun AddMachinePill(onClick: () -> Unit) {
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
        Text("Add", color = c.onAccent, style = MaterialTheme.typography.labelLarge)
    }
}
