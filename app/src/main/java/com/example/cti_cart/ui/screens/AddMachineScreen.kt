package com.example.cti_cart.ui.screens
import com.example.cti_cart.ui.designsystem.errorFlash
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.Box
import com.example.cti_cart.ui.machineforms.HMCForm
import com.example.cti_cart.ui.machineforms.TurningCentreForm
import com.example.cti_cart.ui.machineforms.VTLForm
import com.example.cti_cart.ui.machineforms.DoubleColumnVMCForm
import com.example.cti_cart.ui.machineforms.TurnmillForm
import com.example.cti_cart.ui.machineforms.GearMachineForm
import com.example.cti_cart.ui.machineforms.PressMachineForm
import com.google.firebase.firestore.DocumentSnapshot

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import coil.compose.AsyncImage
import com.example.cti_cart.ui.components.ImageSourceSheet
import com.example.cti_cart.ui.components.createCameraImageUri
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiTextField
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.IconBadge
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme
import com.example.cti_cart.ui.theme.White
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.navigation.NavController
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.cti_cart.data.FirebaseRepository
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.cti_cart.ui.machineforms.VMCForm

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddMachineScreen(
    navController: NavController,
    machineId: String? = null // 🔥 NULL = ADD | NOT NULL = EDIT
) {
    RoleTheme(supplier = true) { AddMachineContent(navController, machineId) }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddMachineContent(
    navController: NavController,
    machineId: String?
) {

    val context = LocalContext.current

    var machineName by remember { mutableStateOf("") }
    var hourlyRate by remember { mutableStateOf("") }
    var utilization by remember { mutableStateOf("") }

    // Basic Details
    var machineType by remember { mutableStateOf("") }


    val machineTypes = listOf(
        "VMC",
        "HMC",
        "CNC Turning Center",
        "VTL",
        "Double Column VMC",
        "Turnmill",
        "Gear Machines",
        "Press Machines",
        "Horizontal Boring Machine"
    )
    //HMC Variables
    var palletSize by remember { mutableStateOf("") }

    var numberOfPallets by remember { mutableStateOf("") }

    var bAxis by remember { mutableStateOf(false) }

    var bAxisDegree by remember { mutableStateOf("") }

    // TURNING CENTRE Variables
    var maxTurningDiameter by remember { mutableStateOf("") }

    var maxTurningLength by remember { mutableStateOf("") }

    var chuckSize by remember { mutableStateOf("") }

    var spindleBore by remember { mutableStateOf("") }

    var spindleSpeed by remember { mutableStateOf("") }

    // NEW MACHINE TYPES (VTL, Double Column VMC, Turnmill, Gear, Press)
    // Shared: maxTableLoad (VTL, Double Column VMC)
    var tableDiameter by remember { mutableStateOf("") }
    var maxTurningHeight by remember { mutableStateOf("") }
    var maxTableLoad by remember { mutableStateOf("") }
    var liveTooling by remember { mutableStateOf(false) }
    var columnDistance by remember { mutableStateOf("") }
    var tableSize by remember { mutableStateOf("") }
    var atcCapacity by remember { mutableStateOf("") }
    var millingSpindleSpeed by remember { mutableStateOf("") }
    var subSpindle by remember { mutableStateOf(false) }
    var gearMachineType by remember { mutableStateOf("") }
    var maxModule by remember { mutableStateOf("") }
    var maxWorkpieceDiameter by remember { mutableStateOf("") }
    var maxFaceWidth by remember { mutableStateOf("") }
    var maxHelixAngle by remember { mutableStateOf("") }
    var pressType by remember { mutableStateOf("") }
    var pressCapacity by remember { mutableStateOf("") }
    var strokeLength by remember { mutableStateOf("") }
    var shutHeight by remember { mutableStateOf("") }
    var bedSize by remember { mutableStateOf("") }
    var strokesPerMinute by remember { mutableStateOf("") }

    // Specs that belong to the selected machine type only (merged into the Firestore document).
    val extraSpecs: () -> Map<String, Any> = {
        machineExtraSpecs(
            machineType = machineType,
            tableDiameter = tableDiameter,
            maxTurningHeight = maxTurningHeight,
            maxTableLoad = maxTableLoad,
            liveTooling = liveTooling,
            columnDistance = columnDistance,
            tableSize = tableSize,
            atcCapacity = atcCapacity,
            millingSpindleSpeed = millingSpindleSpeed,
            subSpindle = subSpindle,
            gearMachineType = gearMachineType,
            maxModule = maxModule,
            maxWorkpieceDiameter = maxWorkpieceDiameter,
            maxFaceWidth = maxFaceWidth,
            maxHelixAngle = maxHelixAngle,
            pressType = pressType,
            pressCapacity = pressCapacity,
            strokeLength = strokeLength,
            shutHeight = shutHeight,
            bedSize = bedSize,
            strokesPerMinute = strokesPerMinute
        )
    }

// Travel Size
    var xTravel by remember { mutableStateOf("") }
    var yTravel by remember { mutableStateOf("") }
    var zTravel by remember { mutableStateOf("") }

// Dropdowns
    var spindleTaper by remember { mutableStateOf("BT40") }
    var controlSystem by remember { mutableStateOf("Fanuc") }
    var axisCount by remember { mutableStateOf("3 Axis") }

    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var existingImageUrl by remember { mutableStateOf<String?>(null) }

    var isLoading by remember { mutableStateOf(false) }
    var isEditMode = machineId != null

    // ---------------- LOAD DATA FOR EDIT ----------------

    LaunchedEffect(machineId) {
        if (machineId != null) {
            isLoading = true

            FirebaseRepository.firestore
                .collection("machines")
                .document(machineId)
                .get()
                .addOnSuccessListener {

                    machineName = it.getString("name") ?: ""
                    hourlyRate = it.getString("hourlyRate") ?: ""
                    utilization = it.getString("utilization") ?: ""

                    machineType = it.getString("machineType") ?: ""

                    xTravel = (it.getLong("xTravel") ?: 0L).toString()
                    yTravel = (it.getLong("yTravel") ?: 0L).toString()
                    zTravel = (it.getLong("zTravel") ?: 0L).toString()

                    spindleTaper = it.getString("spindleTaper") ?: "BT40"
                    controlSystem = it.getString("controlSystem") ?: "Fanuc"
                    axisCount = it.getString("axisCount") ?: "3 Axis"

                    palletSize = (it.getLong("palletSize") ?: 0L).toString()

                    numberOfPallets = (it.getLong("numberOfPallets") ?: 0L).toString()

                    bAxis = it.getBoolean("bAxis") ?: false

                    bAxisDegree = it.getString("bAxisDegree") ?: ""

                    // TURNING CENTRE
                    maxTurningDiameter =
                        (it.getLong("maxTurningDiameter") ?: 0L).toString()

                    maxTurningLength =
                        (it.getLong("maxTurningLength") ?: 0L).toString()

                    chuckSize =
                        (it.getLong("chuckSize") ?: 0L).toString()

                    spindleBore =
                        (it.getLong("spindleBore") ?: 0L).toString()

                    spindleSpeed =
                        (it.getLong("spindleSpeed") ?: 0L).toString()

                    // NEW MACHINE TYPES
                    tableDiameter = it.specText("tableDiameter")
                    maxTurningHeight = it.specText("maxTurningHeight")
                    maxTableLoad = it.specText("maxTableLoad")
                    liveTooling = it.getBoolean("liveTooling") ?: false
                    columnDistance = it.specText("columnDistance")
                    tableSize = it.specText("tableSize")
                    atcCapacity = it.specText("atcCapacity")
                    millingSpindleSpeed = it.specText("millingSpindleSpeed")
                    subSpindle = it.getBoolean("subSpindle") ?: false
                    gearMachineType = it.getString("gearMachineType") ?: ""
                    maxModule = it.specText("maxModule")
                    maxWorkpieceDiameter = it.specText("maxWorkpieceDiameter")
                    maxFaceWidth = it.specText("maxFaceWidth")
                    maxHelixAngle = it.specText("maxHelixAngle")
                    pressType = it.getString("pressType") ?: ""
                    pressCapacity = it.specText("pressCapacity")
                    strokeLength = it.specText("strokeLength")
                    shutHeight = it.specText("shutHeight")
                    bedSize = it.specText("bedSize")
                    strokesPerMinute = it.specText("strokesPerMinute")

                    existingImageUrl =
                        it.getString("imageUrl")
                            ?: (it.get("images") as? List<*>)?.firstOrNull() as? String

                    isLoading = false
                }
        }
    }

    // ---------------- ADDED MACHINES LIST (shared state so saves can refresh it) ----------------

    val machinesState = rememberSupplierMachines()

    // ---------------- IMAGE PICKER (gallery + camera) ----------------

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) imageUri = uri
    }

    var showImageSheet by remember { mutableStateOf(false) }
    // Saveable so a camera capture still lands if the app is killed while the camera is open
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val captured = pendingCameraUri
        if (success && captured != null) {
            imageUri = captured
        } else if (captured != null) {
            runCatching { context.contentResolver.delete(captured, null, null) }
        }
        pendingCameraUri = null
    }

    fun launchCamera() {
        try {
            val uri = createCameraImageUri(context, "machine")
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            pendingCameraUri = null
            Toast.makeText(context, "Couldn't open camera: ${e.message ?: "unknown error"}", Toast.LENGTH_LONG).show()
        }
    }

    var saveError by remember { mutableStateOf("") }
    // Validation feedback (shake the Save button + highlight the first problem field)
    val saveShake = com.example.cti_cart.ui.designsystem.rememberShakeState()
    var flashName by remember { mutableIntStateOf(0) }
    var flashRate by remember { mutableIntStateOf(0) }
    var flashUtil by remember { mutableIntStateOf(0) }
    var flashType by remember { mutableIntStateOf(0) }
    var flashPhoto by remember { mutableIntStateOf(0) }

    val submit: () -> Unit = submit@{

                saveError = ""

                if (machineName.isBlank() || hourlyRate.isBlank() || utilization.isBlank()) {
                    Toast.makeText(context, "Fill all fields", Toast.LENGTH_SHORT).show()
                    saveShake.shake()
                    when {
                        machineName.isBlank() -> flashName++
                        hourlyRate.isBlank() -> flashRate++
                        else -> flashUtil++
                    }
                    return@submit
                }
                //SUBMIT without selecting a machine type checking

                if (machineType.isBlank()) {
                    Toast.makeText(
                        context,
                        "Please select a Machine Type",
                        Toast.LENGTH_SHORT
                    ).show()
                    saveShake.shake()
                    flashType++
                    return@submit
                }

                isLoading = true

                // 🔥 EDIT MODE
                if (isEditMode) {

                    if (imageUri != null) {
                        // New image → upload first
                        FirebaseRepository.uploadImage(
                            uri = imageUri!!,
                            onSuccess = { newUrl ->

                                updateMachine(
                                    machineId = machineId!!,
                                    name = machineName,
                                    rate = hourlyRate,
                                    utilization = utilization,

                                    machineType = machineType,

                                    xTravel = xTravel,
                                    yTravel = yTravel,
                                    zTravel = zTravel,


                                    spindleTaper = spindleTaper,
                                    controlSystem = controlSystem,
                                    axisCount = axisCount,

                                    // HMC
                                    palletSize = palletSize,
                                    numberOfPallets = numberOfPallets,
                                    bAxis = bAxis,
                                    bAxisDegree = bAxisDegree,

                                    imageUrl = newUrl,

                                    // TURNING CENTRE
                                    maxTurningDiameter = maxTurningDiameter,
                                    maxTurningLength = maxTurningLength,
                                    chuckSize = chuckSize,
                                    spindleBore = spindleBore,
                                    spindleSpeed = spindleSpeed,
                                    context = context,
                                    extraSpecs = extraSpecs(),
                                    onFailure = {
                                        isLoading = false
                                        saveError = it.message ?: "Couldn't save the machine. Please check your connection and try again."
                                    }
                                ) {
                                    isLoading = false
                                    machinesState.reload()
                                    Toast.makeText(
                                        context,
                                        "Machine Updated",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onFailure = {
                                isLoading = false
                                saveError = it.message ?: "Couldn't save the machine. Please check your connection and try again."
                            }
                        )
                    } else {
                        // No new image → keep old
                        updateMachine(
                            machineId = machineId!!,
                            name = machineName,
                            rate = hourlyRate,
                            utilization = utilization,

                            machineType = machineType,

                            xTravel = xTravel,
                            yTravel = yTravel,
                            zTravel = zTravel,

                            spindleTaper = spindleTaper,
                            controlSystem = controlSystem,
                            axisCount = axisCount,

                            // HMC
                            palletSize = palletSize,
                            numberOfPallets = numberOfPallets,
                            bAxis = bAxis,
                            bAxisDegree = bAxisDegree,

                            imageUrl = existingImageUrl,

                            // TURNING CENTRE
                            maxTurningDiameter = maxTurningDiameter,
                            maxTurningLength = maxTurningLength,
                            chuckSize = chuckSize,
                            spindleBore = spindleBore,
                            spindleSpeed = spindleSpeed,
                            context = context,
                            extraSpecs = extraSpecs(),
                            onFailure = {
                                isLoading = false
                                saveError = it.message ?: "Couldn't save the machine. Please check your connection and try again."
                            }
                        )  {
                            isLoading = false
                            machinesState.reload()
                            Toast.makeText(context, "Machine Updated", Toast.LENGTH_SHORT).show()
                        }
                    }

                } else {
                    // 🔥 ADD MODE
                    if (imageUri == null) {
                        Toast.makeText(context, "Select an image", Toast.LENGTH_SHORT).show()
                        isLoading = false
                        saveShake.shake()
                        flashPhoto++
                        return@submit
                    }

                    FirebaseRepository.uploadMachineWithImage(
                        name = machineName,
                        rate = hourlyRate,
                        utilization = utilization,

                        machineType = machineType,

                        xTravel = xTravel,
                        yTravel = yTravel,
                        zTravel = zTravel,

                        spindleTaper = spindleTaper,
                        controlSystem = controlSystem,
                        axisCount = axisCount,

                        // HMC
                        palletSize = palletSize,
                        numberOfPallets = numberOfPallets,
                        bAxis = bAxis,
                        bAxisDegree = bAxisDegree,

                        // TURNING CENTRE
                        maxTurningDiameter = maxTurningDiameter,
                        maxTurningLength = maxTurningLength,
                        chuckSize = chuckSize,
                        spindleBore = spindleBore,
                        spindleSpeed = spindleSpeed,
                        extraSpecs = extraSpecs(),

                        imageUri = imageUri!!,
                        onSuccess = {
                            isLoading = false
                            machinesState.reload()
                            Toast.makeText(context, "Machine Added", Toast.LENGTH_SHORT).show()
                            machineName = ""
                            hourlyRate = ""
                            utilization = ""
                            imageUri = null
                        },
                        onFailure = {
                            isLoading = false
                            saveError = it?.message ?: "Couldn't save the machine. Please check your connection and try again."
                        }
                    )
                }
    }

    // ---------------- UI ----------------

    val c = CtiTheme.colors
    val comingSoonTypes = listOf("Horizontal Boring Machine")
    val hasSpecs = machineType in listOf(
        "VMC", "HMC", "CNC Turning Center", "VTL", "Double Column VMC",
        "Turnmill", "Gear Machines", "Press Machines"
    )

    Column(
        Modifier
            .fillMaxSize()
            .glassScreen()
    ) {
            CtiTopBar(
                title = if (isEditMode) "Edit Machine" else "Add Machine",
                subtitle = if (isEditMode) "Update this machine's details" else "Add a machine to your workshop",
                onBack = { navController.popBackStack() }
            )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // -------- BASICS --------
            FormSectionCard("Basics", Icons.Filled.PrecisionManufacturing) {
                CtiTextField(
                    value = machineName,
                    onValueChange = { machineName = it },
                    label = "Machine Name",
                    placeholder = "e.g. HAAS VF-2SS",
                    modifier = Modifier.fillMaxWidth(),
                    flashKey = flashName
                )
                Spacer(Modifier.height(16.dp))
                Text("Machine Type", style = MaterialTheme.typography.labelMedium, color = c.inkDim)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.errorFlash(flashType),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    machineTypes.forEach { type ->
                        MachineTypeChip(
                            label = type,
                            selected = machineType == type,
                            comingSoon = type in comingSoonTypes,
                            onClick = { machineType = type }
                        )
                    }
                }
            }

            // -------- PHOTO --------
            FormSectionCard("Photo", Icons.Filled.PhotoCamera) {
                Box(Modifier.errorFlash(flashPhoto, com.example.cti_cart.ui.theme.CtiShapes.card)) {
                    MachinePhotoPicker(
                        newUri = imageUri,
                        existingUrl = existingImageUrl,
                        onClick = { showImageSheet = true }
                    )
                }
            }

            // -------- SPECS --------
            FormSectionCard(
                if (machineType.isBlank()) "Specs" else "Specs · $machineType",
                Icons.Filled.Tune
            ) {
                when (machineType) {

                    "VMC" -> VMCForm(
                        xTravel = xTravel,
                        onXTravelChange = { xTravel = it },
                        yTravel = yTravel,
                        onYTravelChange = { yTravel = it },
                        zTravel = zTravel,
                        onZTravelChange = { zTravel = it },
                        spindleTaper = spindleTaper,
                        onSpindleTaperChange = { spindleTaper = it },
                        controlSystem = controlSystem,
                        onControlSystemChange = { controlSystem = it },
                        axisCount = axisCount,
                        onAxisCountChange = { axisCount = it }
                    )

                    "HMC" -> HMCForm(
                        xTravel = xTravel,
                        onXTravelChange = { xTravel = it },
                        yTravel = yTravel,
                        onYTravelChange = { yTravel = it },
                        zTravel = zTravel,
                        onZTravelChange = { zTravel = it },
                        spindleTaper = spindleTaper,
                        onSpindleTaperChange = { spindleTaper = it },
                        controlSystem = controlSystem,
                        onControlSystemChange = { controlSystem = it },
                        axisCount = axisCount,
                        onAxisCountChange = { axisCount = it },
                        palletSize = palletSize,
                        onPalletSizeChange = { palletSize = it },
                        numberOfPallets = numberOfPallets,
                        onNumberOfPalletsChange = { numberOfPallets = it },
                        bAxis = bAxis,
                        onBAxisChange = { bAxis = it },
                        bAxisDegree = bAxisDegree,
                        onBAxisDegreeChange = { bAxisDegree = it }
                    )

                    "CNC Turning Center" -> TurningCentreForm(
                        xTravel = xTravel,
                        onXTravelChange = { xTravel = it },
                        zTravel = zTravel,
                        onZTravelChange = { zTravel = it },
                        spindleTaper = spindleTaper,
                        onSpindleTaperChange = { spindleTaper = it },
                        controlSystem = controlSystem,
                        onControlSystemChange = { controlSystem = it },
                        axisCount = axisCount,
                        onAxisCountChange = { axisCount = it },
                        maxTurningDiameter = maxTurningDiameter,
                        onMaxTurningDiameterChange = { maxTurningDiameter = it },
                        maxTurningLength = maxTurningLength,
                        onMaxTurningLengthChange = { maxTurningLength = it },
                        chuckSize = chuckSize,
                        onChuckSizeChange = { chuckSize = it },
                        spindleBore = spindleBore,
                        onSpindleBoreChange = { spindleBore = it },
                        spindleSpeed = spindleSpeed,
                        onSpindleSpeedChange = { spindleSpeed = it }
                    )

                    "VTL" -> VTLForm(
                        xTravel = xTravel,
                        onXTravelChange = { xTravel = it },
                        zTravel = zTravel,
                        onZTravelChange = { zTravel = it },
                        spindleTaper = spindleTaper,
                        onSpindleTaperChange = { spindleTaper = it },
                        controlSystem = controlSystem,
                        onControlSystemChange = { controlSystem = it },
                        axisCount = axisCount,
                        onAxisCountChange = { axisCount = it },
                        tableDiameter = tableDiameter,
                        onTableDiameterChange = { tableDiameter = it },
                        maxTurningDiameter = maxTurningDiameter,
                        onMaxTurningDiameterChange = { maxTurningDiameter = it },
                        maxTurningHeight = maxTurningHeight,
                        onMaxTurningHeightChange = { maxTurningHeight = it },
                        maxTableLoad = maxTableLoad,
                        onMaxTableLoadChange = { maxTableLoad = it },
                        spindleSpeed = spindleSpeed,
                        onSpindleSpeedChange = { spindleSpeed = it },
                        liveTooling = liveTooling,
                        onLiveToolingChange = { liveTooling = it }
                    )

                    "Double Column VMC" -> DoubleColumnVMCForm(
                        xTravel = xTravel,
                        onXTravelChange = { xTravel = it },
                        yTravel = yTravel,
                        onYTravelChange = { yTravel = it },
                        zTravel = zTravel,
                        onZTravelChange = { zTravel = it },
                        spindleTaper = spindleTaper,
                        onSpindleTaperChange = { spindleTaper = it },
                        controlSystem = controlSystem,
                        onControlSystemChange = { controlSystem = it },
                        axisCount = axisCount,
                        onAxisCountChange = { axisCount = it },
                        columnDistance = columnDistance,
                        onColumnDistanceChange = { columnDistance = it },
                        tableSize = tableSize,
                        onTableSizeChange = { tableSize = it },
                        maxTableLoad = maxTableLoad,
                        onMaxTableLoadChange = { maxTableLoad = it },
                        spindleSpeed = spindleSpeed,
                        onSpindleSpeedChange = { spindleSpeed = it },
                        atcCapacity = atcCapacity,
                        onAtcCapacityChange = { atcCapacity = it }
                    )

                    "Turnmill" -> TurnmillForm(
                        xTravel = xTravel,
                        onXTravelChange = { xTravel = it },
                        yTravel = yTravel,
                        onYTravelChange = { yTravel = it },
                        zTravel = zTravel,
                        onZTravelChange = { zTravel = it },
                        spindleTaper = spindleTaper,
                        onSpindleTaperChange = { spindleTaper = it },
                        controlSystem = controlSystem,
                        onControlSystemChange = { controlSystem = it },
                        axisCount = axisCount,
                        onAxisCountChange = { axisCount = it },
                        maxTurningDiameter = maxTurningDiameter,
                        onMaxTurningDiameterChange = { maxTurningDiameter = it },
                        maxTurningLength = maxTurningLength,
                        onMaxTurningLengthChange = { maxTurningLength = it },
                        chuckSize = chuckSize,
                        onChuckSizeChange = { chuckSize = it },
                        spindleBore = spindleBore,
                        onSpindleBoreChange = { spindleBore = it },
                        spindleSpeed = spindleSpeed,
                        onSpindleSpeedChange = { spindleSpeed = it },
                        millingSpindleSpeed = millingSpindleSpeed,
                        onMillingSpindleSpeedChange = { millingSpindleSpeed = it },
                        subSpindle = subSpindle,
                        onSubSpindleChange = { subSpindle = it }
                    )

                    "Gear Machines" -> GearMachineForm(
                        gearMachineType = gearMachineType,
                        onGearMachineTypeChange = { gearMachineType = it },
                        controlSystem = controlSystem,
                        onControlSystemChange = { controlSystem = it },
                        axisCount = axisCount,
                        onAxisCountChange = { axisCount = it },
                        maxModule = maxModule,
                        onMaxModuleChange = { maxModule = it },
                        maxWorkpieceDiameter = maxWorkpieceDiameter,
                        onMaxWorkpieceDiameterChange = { maxWorkpieceDiameter = it },
                        maxFaceWidth = maxFaceWidth,
                        onMaxFaceWidthChange = { maxFaceWidth = it },
                        maxHelixAngle = maxHelixAngle,
                        onMaxHelixAngleChange = { maxHelixAngle = it }
                    )

                    "Press Machines" -> PressMachineForm(
                        pressType = pressType,
                        onPressTypeChange = { pressType = it },
                        pressCapacity = pressCapacity,
                        onPressCapacityChange = { pressCapacity = it },
                        strokeLength = strokeLength,
                        onStrokeLengthChange = { strokeLength = it },
                        shutHeight = shutHeight,
                        onShutHeightChange = { shutHeight = it },
                        bedSize = bedSize,
                        onBedSizeChange = { bedSize = it },
                        strokesPerMinute = strokesPerMinute,
                        onStrokesPerMinuteChange = { strokesPerMinute = it },
                        controlSystem = controlSystem,
                        onControlSystemChange = { controlSystem = it }
                    )

                    "Horizontal Boring Machine" ->
                        ComingSoonSpecs(machineType)

                    else -> Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Filled.TouchApp, c.accentOnSurface, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Choose a machine type above to enter its specifications.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkDim
                        )
                    }
                }
            }

            // -------- COMMERCIALS --------
            FormSectionCard("Commercials", Icons.Filled.Payments) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CtiTextField(
                        value = hourlyRate,
                        onValueChange = { hourlyRate = it },
                        label = "Hourly Rate",
                        suffix = "₹/hr",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        flashKey = flashRate
                    )
                    CtiTextField(
                        value = utilization,
                        onValueChange = { utilization = it },
                        label = "Utilization",
                        suffix = "%",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        flashKey = flashUtil
                    )
                }
            }

            if (!hasSpecs && machineType in comingSoonTypes) {
                Text(
                    "You can still save this machine with its name, photo and commercials.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkMute,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Spacer(Modifier.height(4.dp))

            MachineListSection(navController, machinesState)
            Spacer(Modifier.height(8.dp))
        }

        // Sticky Save / Update bar
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(com.example.cti_cart.ui.designsystem.GlassTokens.SheetFill)
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 14.dp)
            ) {
                if (saveError.isNotEmpty()) {
                    MachineErrorBanner(saveError)
                    Spacer(Modifier.height(10.dp))
                }
                CtiButton(
                    text = if (isEditMode) "Update machine" else "Save machine",
                    onClick = submit,
                    enabled = !isLoading,
                    loading = isLoading,
                    shake = saveShake,
                    modifier = Modifier.fillMaxWidth()
                )
            }
    }

    if (showImageSheet) {
        ImageSourceSheet(
            title = "Machine photo",
            onDismiss = { showImageSheet = false },
            onCamera = {
                showImageSheet = false
                launchCamera()
            },
            onGallery = {
                showImageSheet = false
                launcher.launch("image/*")
            }
        )
    }
}


// ---------------- UPDATE FUNCTION ----------------

fun updateMachine(
    machineId: String,
    name: String,
    rate: String,
    utilization: String,

    machineType: String,

    xTravel: String,
    yTravel: String,
    zTravel: String,

    spindleTaper: String,
    controlSystem: String,
    axisCount: String,

    // HMC
    palletSize: String,
    numberOfPallets: String,
    bAxis: Boolean,
    bAxisDegree: String,

    // TURNING CENTRE
    maxTurningDiameter: String,
    maxTurningLength: String,
    chuckSize: String,
    spindleBore: String,
    spindleSpeed: String,

    imageUrl: String?,
    /** Type-specific specs for the newer machine types (see [machineExtraSpecs]). */
    extraSpecs: Map<String, Any> = emptyMap(),
    context: Context,
    onFailure: (Exception) -> Unit = {},
    onDone: () -> Unit


) {

    val data = mutableMapOf<String, Any>(
        "name" to name,
        "hourlyRate" to rate,
        "utilization" to utilization,

        "machineType" to machineType,
        // Common Travel
        "xTravel" to (xTravel.toIntOrNull() ?: 0),
        "yTravel" to (yTravel.toIntOrNull() ?: 0),
        "zTravel" to (zTravel.toIntOrNull() ?: 0),

        // HMC
        "palletSize" to (palletSize.toIntOrNull() ?: 0),
        "numberOfPallets" to (numberOfPallets.toIntOrNull() ?: 0),
        "bAxis" to bAxis,
        "bAxisDegree" to bAxisDegree,

        // TURNING CENTRE
        "maxTurningDiameter" to (maxTurningDiameter.toIntOrNull() ?: 0),
        "maxTurningLength" to (maxTurningLength.toIntOrNull() ?: 0),
        "chuckSize" to (chuckSize.toIntOrNull() ?: 0),
        "spindleBore" to (spindleBore.toIntOrNull() ?: 0),
        "spindleSpeed" to (spindleSpeed.toIntOrNull() ?: 0),

        // Common
        "spindleTaper" to spindleTaper,
        "controlSystem" to controlSystem,
        "axisCount" to axisCount
    )
    data.putAll(extraSpecs)

    imageUrl?.let {
        data["imageUrl"] = it
        data["images"] = listOf(it)
    }

    FirebaseRepository.firestore
        .collection("machines")
        .document(machineId)
        .update(data)
        .addOnSuccessListener {
            Toast.makeText(context, "Updated", Toast.LENGTH_SHORT).show()
            onDone()
        }
        .addOnFailureListener {
            onFailure(it)
        }
}

// ---------------- FORM PIECES (Cobalt Studio) ----------------

/** Section card with a tinted icon badge and title (Basics, Photo, Specs, Commercials). */
@Composable
private fun FormSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    val c = CtiTheme.colors
    CtiCard(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, c.accentOnSurface, size = 34.dp)
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink)
        }
        Spacer(Modifier.height(16.dp))
        content()
    }
}

/** Selectable pill for the machine type; coming-soon types carry a small "Soon" tag. */
@Composable
private fun MachineTypeChip(
    label: String,
    selected: Boolean,
    comingSoon: Boolean,
    onClick: () -> Unit
) {
    val c = CtiTheme.colors
    val bg = if (selected) c.accent else Color(0x12FFFFFF)
    val fg = if (selected) c.onAccent else c.inkDim
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(CtiShapes.pill)
            .background(bg)
            .then(if (!selected) Modifier.border(1.dp, c.hairline, CtiShapes.pill) else Modifier)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (selected) Icon(Icons.Filled.Check, null, tint = fg, modifier = Modifier.size(16.dp))
        Text(label, color = fg, style = MaterialTheme.typography.labelMedium)
        if (comingSoon) {
            val tagBg = if (selected) c.onAccent.copy(alpha = 0.18f) else c.status.pending.container
            val tagFg = if (selected) c.onAccent else c.status.pending.content
            Text(
                "Soon",
                color = tagFg,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .clip(CtiShapes.pill)
                    .background(tagBg)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

/** Photo card: wide thumbnail when a photo is chosen / already saved, drop zone otherwise. */
@Composable
private fun MachinePhotoPicker(
    newUri: Uri?,
    existingUrl: String?,
    onClick: () -> Unit
) {
    val c = CtiTheme.colors
    val model: Any? = newUri ?: existingUrl?.takeIf { it.isNotBlank() }
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(shape)
            .background(c.surfaceTint)
            .border(1.dp, if (model != null) c.hairline else c.accentOnSurface.copy(alpha = 0.35f), shape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = "Machine photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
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
                Icon(Icons.Filled.PhotoCamera, null, tint = c.accentOnSurface, modifier = Modifier.size(16.dp))
                Text("Change photo", color = c.ink, style = MaterialTheme.typography.labelMedium)
            }
            if (newUri != null) {
                Text(
                    "New photo",
                    color = c.onAccent,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(CtiShapes.pill)
                        .background(c.accent)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconBadge(Icons.Filled.AddAPhoto, c.accentOnSurface, size = 52.dp)
                Spacer(Modifier.height(10.dp))
                Text("Add machine photo", style = MaterialTheme.typography.titleSmall, color = c.ink)
                Text(
                    "Take a photo or choose from gallery",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkMute
                )
            }
        }
    }
}

/** Tidy placeholder for machine types whose spec form isn't built yet. */
@Composable
private fun ComingSoonSpecs(type: String) {
    val c = CtiTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surfaceTint)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconBadge(Icons.Filled.HourglassTop, c.status.pending.content, size = 48.dp, container = c.status.pending.container)
        Spacer(Modifier.height(12.dp))
        Text("$type specs coming soon", style = MaterialTheme.typography.titleSmall, color = c.ink)
        Spacer(Modifier.height(4.dp))
        Text(
            "Detailed specifications for this machine type will be added in a future update.",
            style = MaterialTheme.typography.bodySmall,
            color = c.inkDim,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

/** Red banner for Firebase save errors. */
@Composable
private fun MachineErrorBanner(message: String) {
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


// ---------------- NEW MACHINE TYPE SPECS ----------------

/** Reads a spec stored as a number (or text) as editable text; blank when missing or 0. */
private fun DocumentSnapshot.specText(key: String): String = when (val v = get(key)) {
    null -> ""
    is Number -> {
        val d = v.toDouble()
        if (d == 0.0) "" else if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()
    }
    else -> v.toString().trim()
}

/** Whole numbers as Long, decimals as Double, blank / invalid as 0 (same idea as the older specs). */
private fun numValue(s: String): Any {
    val t = s.trim()
    return t.toLongOrNull() ?: t.toDoubleOrNull() ?: 0L
}

/**
 * Type-specific Firestore fields for VTL, Double Column VMC, Turnmill, Gear Machines and Press Machines.
 * Only the selected type's fields are written; the reused fields (maxTurningDiameter, spindleSpeed, ...)
 * are still written by the existing save code. Empty for VMC / HMC / CNC Turning Center.
 */
fun machineExtraSpecs(
    machineType: String,
    tableDiameter: String,
    maxTurningHeight: String,
    maxTableLoad: String,
    liveTooling: Boolean,
    columnDistance: String,
    tableSize: String,
    atcCapacity: String,
    millingSpindleSpeed: String,
    subSpindle: Boolean,
    gearMachineType: String,
    maxModule: String,
    maxWorkpieceDiameter: String,
    maxFaceWidth: String,
    maxHelixAngle: String,
    pressType: String,
    pressCapacity: String,
    strokeLength: String,
    shutHeight: String,
    bedSize: String,
    strokesPerMinute: String
): Map<String, Any> = when (machineType) {
    "VTL" -> mapOf(
        "tableDiameter" to numValue(tableDiameter),
        "maxTurningHeight" to numValue(maxTurningHeight),
        "maxTableLoad" to numValue(maxTableLoad),
        "liveTooling" to liveTooling
    )
    "Double Column VMC" -> mapOf(
        "columnDistance" to numValue(columnDistance),
        "tableSize" to tableSize.trim(),
        "maxTableLoad" to numValue(maxTableLoad),
        "atcCapacity" to numValue(atcCapacity)
    )
    "Turnmill" -> mapOf(
        "millingSpindleSpeed" to numValue(millingSpindleSpeed),
        "subSpindle" to subSpindle
    )
    "Gear Machines" -> mapOf(
        "gearMachineType" to gearMachineType,
        "maxModule" to numValue(maxModule),
        "maxWorkpieceDiameter" to numValue(maxWorkpieceDiameter),
        "maxFaceWidth" to numValue(maxFaceWidth),
        "maxHelixAngle" to numValue(maxHelixAngle),
        // Not asked for gear machines: clear the form defaults so cards don't show them.
        "spindleTaper" to ""
    )
    "Press Machines" -> mapOf(
        "pressType" to pressType,
        "pressCapacity" to numValue(pressCapacity),
        "strokeLength" to numValue(strokeLength),
        "shutHeight" to numValue(shutHeight),
        "bedSize" to bedSize.trim(),
        "strokesPerMinute" to numValue(strokesPerMinute),
        // Not asked for presses: clear the form defaults so cards don't show them.
        "spindleTaper" to "",
        "axisCount" to ""
    )
    else -> emptyMap()
}
