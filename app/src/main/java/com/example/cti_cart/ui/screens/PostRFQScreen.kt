package com.example.cti_cart.ui.screens

import android.app.DatePickerDialog
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.navigation.NavController
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.data.model.RFQ
import java.util.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawBehind
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiTextField
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme

@Composable
fun PostRFQScreen(navController: NavController) {
    RoleTheme(supplier = false) { PostRFQContent(navController) }
}

@Composable
private fun PostRFQContent(navController: NavController) {

    val context = LocalContext.current

    var partName by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var requiredBy by remember { mutableStateOf("") }
    var selectedMachine by remember { mutableStateOf("CNC VMC") }
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedFileUri = uri
    }

    val machineOptions = listOf(
        "CNC Turning", "VMC", "Laser Cutting", "Grinding", "Sheet Metal"
    )

    var expanded by remember { mutableStateOf(false) }

    val calendar = Calendar.getInstance()
    val datePickerDialog = DatePickerDialog(
        context,
        com.example.cti_cart.R.style.Theme_CTICART_DatePicker,
        { _, year, month, day ->
            requiredBy = "$day/${month + 1}/$year"
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val c = CtiTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .glassScreen()
            .imePadding()
            .navigationBarsPadding()
    ) {

        CtiTopBar(
            title = "Post a job",
            subtitle = "Get quotes from machine shops near you",
            onBack = { navController.popBackStack() }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            CtiCard(Modifier.fillMaxWidth().enterAnimation(0), contentPadding = 18.dp) {
                Text("Part details", style = MaterialTheme.typography.titleMedium, color = c.ink)
                Spacer(modifier = Modifier.height(14.dp))

                CtiTextField(
                    value = partName,
                    onValueChange = { partName = it },
                    label = "Part name",
                    placeholder = "e.g. Flange Ø120",
                    leadingIcon = Icons.Filled.Settings,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                CtiTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = "Quantity",
                    leadingIcon = Icons.Filled.Inventory2,
                    suffix = "pcs",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                CtiTextField(
                    value = requiredBy,
                    onValueChange = {selectedMachine = it},
                    label = "Required by",
                    placeholder = "Pick a date",
                    leadingIcon = Icons.Filled.Event,
                    readOnly = false,
                    modifier = Modifier.fillMaxWidth(),
                    trailing = {
                        IconButton(onClick = { datePickerDialog.show() }) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = "Pick date")
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
                CtiTextField(
                    value = selectedMachine,
                    onValueChange = { selectedMachine = it },
                    label = "Machine required",
                    leadingIcon = Icons.Filled.PrecisionManufacturing,
                    modifier = Modifier.fillMaxWidth()
                )

        /*  Dropdown Code Inactive
        Box {
            OutlinedTextField(
                value = selectedMachine,
                onValueChange = {},
                readOnly = true,
                label = { Text("Machine Required") },
                modifier = Modifier.fillMaxWidth()
            )

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                machineOptions.forEach {
                    DropdownMenuItem(
                        text = { Text(it) },
                        onClick = {
                            selectedMachine = it
                            expanded = false
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { expanded = true }
            )
        } */
            }

            // Upload
            CtiCard(
                Modifier.fillMaxWidth().enterAnimation(1),
                onClick = { filePickerLauncher.launch("image/*") },
                contentPadding = 18.dp
            ) {
                Text("Drawing", style = MaterialTheme.typography.titleMedium, color = c.ink)
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .dashedBorder(if (selectedFileUri != null) c.status.accepted.content else c.inkMute)
                        .background(
                            if (selectedFileUri != null) c.status.accepted.container else c.surfaceTint,
                            RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            if (selectedFileUri != null) Icons.Filled.CheckCircle else Icons.Default.CloudUpload,
                            contentDescription = null,
                            tint = if (selectedFileUri != null) c.status.accepted.content else c.accentOnSurface,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            if (selectedFileUri != null) "File Selected · tap to change" else "Upload Drawing (PDF / Image / STEP / DXF)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selectedFileUri != null) c.status.accepted.content else c.inkDim
                        )
                    }
                }
            }
        }

        // Submit
        CtiButton(
            text = "Post job",
            icon = Icons.AutoMirrored.Filled.Send,
            loading = isLoading,
            onClick = {
                    Log.d("USER", FirebaseRepository.auth.currentUser?.uid ?: "NULL")
                    // 🔥 FIX: Auth check
                    if (FirebaseRepository.auth.currentUser == null) {
                        Toast.makeText(context, "User not logged in", Toast.LENGTH_LONG).show()
                        return@CtiButton
                    }

                    isLoading = true



                    val buyerId =
                        FirebaseRepository.auth.currentUser?.uid ?: run {
                            isLoading = false
                            return@CtiButton
                        }

                    FirebaseRepository.firestore
                        .collection("users")
                        .document(buyerId)
                        .get()
                        .addOnSuccessListener { userDoc ->

                            val latitude =
                                userDoc.getDouble("latitude") ?: 0.0

                            val longitude =
                                userDoc.getDouble("longitude") ?: 0.0

                            if (selectedFileUri != null) {

                                FirebaseRepository.uploadFile(
                                    uri = selectedFileUri!!,
                                    onSuccess = { fileUrl ->

                                        val rfq = RFQ(
                                            partName = partName,
                                            quantity = quantity,
                                            machine = selectedMachine,
                                            requiredBy = requiredBy,
                                            fileUrl = fileUrl,
                                            latitude = latitude,
                                            longitude = longitude
                                        )

                                        FirebaseRepository.saveRFQ(
                                            rfq,
                                            onSuccess = {
                                                isLoading = false

                                                Toast.makeText(
                                                    context,
                                                    "RFQ Posted",
                                                    Toast.LENGTH_SHORT
                                                ).show()

                                                navController.navigate("my_rfqs") {
                                                    popUpTo(
                                                        navController.currentBackStackEntry
                                                            ?.destination
                                                            ?.route ?: "post_job"
                                                    ) {
                                                        inclusive = true
                                                    }
                                                }
                                            },
                                            onFailure = {
                                                isLoading = false

                                                Toast.makeText(
                                                    context,
                                                    "Error: ${it.message}",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        )
                                    },
                                    onFailure = {
                                        isLoading = false

                                        Toast.makeText(
                                            context,
                                            "Upload failed: ${it.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                )

                            } else {

                                val rfq = RFQ(
                                    partName = partName,
                                    quantity = quantity,
                                    machine = selectedMachine,
                                    requiredBy = requiredBy,
                                    latitude = latitude,
                                    longitude = longitude
                                )

                                FirebaseRepository.saveRFQ(
                                    rfq,
                                    onSuccess = {
                                        isLoading = false

                                        Toast.makeText(
                                            context,
                                            "RFQ Posted",
                                            Toast.LENGTH_SHORT
                                        ).show()

                                        navController.navigate("my_rfqs") {
                                            popUpTo(
                                                navController.currentBackStackEntry
                                                    ?.destination
                                                    ?.route ?: "post_job"
                                            ) {
                                                inclusive = true
                                            }
                                        }
                                    },
                                    onFailure = {
                                        isLoading = false

                                        Toast.makeText(
                                            context,
                                            "Error: ${it.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                )
                            }
                        }
                        .addOnFailureListener {

                            isLoading = false

                            Toast.makeText(
                                context,
                                "Unable to read buyer location",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            enabled = partName.isNotEmpty() && quantity.isNotEmpty() && !isLoading
        )
    }
}

/** Dashed rounded outline for the upload drop-zone. */
private fun Modifier.dashedBorder(color: androidx.compose.ui.graphics.Color): Modifier = this.drawBehind {
    val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
        width = 1.5.dp.toPx(),
        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    )
    drawRoundRect(color = color.copy(alpha = 0.6f), style = stroke, cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()))
}
