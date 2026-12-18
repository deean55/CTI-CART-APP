package com.example.cti_cart.ui.machineforms

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.cti_cart.ui.designsystem.CtiTextField
import com.example.cti_cart.ui.theme.CtiTheme

private val numeric = KeyboardOptions(keyboardType = KeyboardType.Number)

@Composable
private fun RowScope.NumField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    suffix: String? = null
) {
    CtiTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        suffix = suffix,
        keyboardOptions = numeric,
        modifier = Modifier.weight(1f)
    )
}

@Composable
private fun ThreeUp(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

/** Small caption above a group of fields inside the Specs card. */
@Composable
fun SpecGroupLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = CtiTheme.colors.inkMute,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

/** X / Y / Z travel side by side (Y omitted for turning centres). */
@Composable
private fun TravelRow(
    xTravel: String, onXTravelChange: (String) -> Unit,
    yTravel: String?, onYTravelChange: ((String) -> Unit)?,
    zTravel: String, onZTravelChange: (String) -> Unit
) {
    SpecGroupLabel("Travel")
    ThreeUp {
        NumField("X", xTravel, onXTravelChange, "mm")
        if (yTravel != null && onYTravelChange != null) NumField("Y", yTravel, onYTravelChange, "mm")
        NumField("Z", zTravel, onZTravelChange, "mm")
    }
}

@Composable
private fun ControlFields(
    spindleTaper: String, onSpindleTaperChange: (String) -> Unit,
    controlSystem: String, onControlSystemChange: (String) -> Unit,
    axisCount: String, onAxisCountChange: (String) -> Unit
) {
    Spacer(Modifier.height(16.dp))
    SpecGroupLabel("Spindle & control")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CtiTextField(spindleTaper, onSpindleTaperChange, "Spindle Taper", Modifier.weight(1f))
        CtiTextField(axisCount, onAxisCountChange, "Axis Count", Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    CtiTextField(controlSystem, onControlSystemChange, "Control System", Modifier.fillMaxWidth())
}

@Composable
fun VMCForm(
    xTravel: String,
    onXTravelChange: (String) -> Unit,

    yTravel: String,
    onYTravelChange: (String) -> Unit,

    zTravel: String,
    onZTravelChange: (String) -> Unit,

    spindleTaper: String,
    onSpindleTaperChange: (String) -> Unit,

    controlSystem: String,
    onControlSystemChange: (String) -> Unit,

    axisCount: String,
    onAxisCountChange: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        TravelRow(xTravel, onXTravelChange, yTravel, onYTravelChange, zTravel, onZTravelChange)
        ControlFields(
            spindleTaper, onSpindleTaperChange,
            controlSystem, onControlSystemChange,
            axisCount, onAxisCountChange
        )
    }
}

// HMC FORM

@Composable
fun HMCForm(
    xTravel: String,
    onXTravelChange: (String) -> Unit,

    yTravel: String,
    onYTravelChange: (String) -> Unit,

    zTravel: String,
    onZTravelChange: (String) -> Unit,

    spindleTaper: String,
    onSpindleTaperChange: (String) -> Unit,

    controlSystem: String,
    onControlSystemChange: (String) -> Unit,

    axisCount: String,
    onAxisCountChange: (String) -> Unit,

    palletSize: String,
    onPalletSizeChange: (String) -> Unit,

    numberOfPallets: String,
    onNumberOfPalletsChange: (String) -> Unit,

    bAxis: Boolean,
    onBAxisChange: (Boolean) -> Unit,

    bAxisDegree: String,
    onBAxisDegreeChange: (String) -> Unit
) {
    val c = CtiTheme.colors
    Column(Modifier.fillMaxWidth()) {
        VMCForm(
            xTravel = xTravel,
            onXTravelChange = onXTravelChange,
            yTravel = yTravel,
            onYTravelChange = onYTravelChange,
            zTravel = zTravel,
            onZTravelChange = onZTravelChange,
            spindleTaper = spindleTaper,
            onSpindleTaperChange = onSpindleTaperChange,
            controlSystem = controlSystem,
            onControlSystemChange = onControlSystemChange,
            axisCount = axisCount,
            onAxisCountChange = onAxisCountChange
        )

        Spacer(Modifier.height(18.dp))
        HorizontalDivider(color = c.hairline)
        Spacer(Modifier.height(14.dp))
        SpecGroupLabel("HMC specific")

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("Pallet Size", palletSize, onPalletSizeChange, "mm")
            NumField("No. of Pallets", numberOfPallets, onNumberOfPalletsChange)
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("B Axis", style = MaterialTheme.typography.titleSmall, color = c.ink)
                Text("Rotary table on the B axis", style = MaterialTheme.typography.bodySmall, color = c.inkMute)
            }
            Switch(
                checked = bAxis,
                onCheckedChange = onBAxisChange,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = c.accent,
                    checkedThumbColor = c.onAccent,
                    checkedBorderColor = c.accent,
                    uncheckedTrackColor = c.surfaceTint,
                    uncheckedThumbColor = c.inkDim,
                    uncheckedBorderColor = c.hairline
                )
            )
        }

        Spacer(Modifier.height(6.dp))
        CtiTextField(
                value = bAxisDegree,
                onValueChange = onBAxisDegreeChange,
                label = "B Axis Degree",
                suffix = "°",
                modifier = Modifier.fillMaxWidth()
            )
    }
}

// TURNING CENTRE / CNC LATHE FORM

@Composable
fun TurningCentreForm(
    xTravel: String,
    onXTravelChange: (String) -> Unit,

    zTravel: String,
    onZTravelChange: (String) -> Unit,

    spindleTaper: String,
    onSpindleTaperChange: (String) -> Unit,

    controlSystem: String,
    onControlSystemChange: (String) -> Unit,

    axisCount: String,
    onAxisCountChange: (String) -> Unit,

    maxTurningDiameter: String,
    onMaxTurningDiameterChange: (String) -> Unit,

    maxTurningLength: String,
    onMaxTurningLengthChange: (String) -> Unit,

    chuckSize: String,
    onChuckSizeChange: (String) -> Unit,

    spindleBore: String,
    onSpindleBoreChange: (String) -> Unit,

    spindleSpeed: String,
    onSpindleSpeedChange: (String) -> Unit
) {
    val c = CtiTheme.colors
    Column(Modifier.fillMaxWidth()) {
        TravelRow(xTravel, onXTravelChange, null, null, zTravel, onZTravelChange)
        ControlFields(
            spindleTaper, onSpindleTaperChange,
            controlSystem, onControlSystemChange,
            axisCount, onAxisCountChange
        )

        Spacer(Modifier.height(18.dp))
        HorizontalDivider(color = c.hairline)
        Spacer(Modifier.height(14.dp))
        SpecGroupLabel("Turning centre specific")

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("Max Turning Ø", maxTurningDiameter, onMaxTurningDiameterChange, "mm")
            NumField("Max Turning Length", maxTurningLength, onMaxTurningLengthChange, "mm")
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("Chuck Size", chuckSize, onChuckSizeChange, "inch")
            NumField("Spindle Bore", spindleBore, onSpindleBoreChange, "mm")
        }
        Spacer(Modifier.height(10.dp))
        CtiTextField(
            value = spindleSpeed,
            onValueChange = onSpindleSpeedChange,
            label = "Max Spindle Speed",
            suffix = "RPM",
            keyboardOptions = numeric,
            modifier = Modifier.fillMaxWidth()
        )
    }
}


// ---------------------------------------------------------------------------------------
// NEW MACHINE TYPES: VTL, Double Column VMC, Turnmill, Gear Machines, Press Machines
// ---------------------------------------------------------------------------------------

private val decimal = KeyboardOptions(keyboardType = KeyboardType.Decimal)

@Composable
private fun RowScope.TextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String? = null
) {
    CtiTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        modifier = Modifier.weight(1f)
    )
}

/** Divider + caption that opens a type-specific group (same look as the HMC / turning groups). */
@Composable
private fun SpecificGroup(title: String) {
    val c = CtiTheme.colors
    Spacer(Modifier.height(18.dp))
    HorizontalDivider(color = c.hairline)
    Spacer(Modifier.height(14.dp))
    SpecGroupLabel(title)
}

/** Gold-tinted toggle row (same look as the HMC "B Axis" switch). */
@Composable
private fun SpecSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = CtiTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkMute)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = c.accent,
                checkedThumbColor = c.onAccent,
                checkedBorderColor = c.accent,
                uncheckedTrackColor = c.surfaceTint,
                uncheckedThumbColor = c.inkDim,
                uncheckedBorderColor = c.hairline
            )
        )
    }
}

/** Single-choice row of dark-glass / gold pills (gear type, press type). */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SpecChoiceChips(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val c = CtiTheme.colors
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = selected.equals(option, ignoreCase = true)
            val bg = if (isSelected) c.accent else androidx.compose.ui.graphics.Color(0x12FFFFFF)
            val fg = if (isSelected) c.onAccent else c.inkDim
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clip(com.example.cti_cart.ui.theme.CtiShapes.pill)
                    .background(bg)
                    .then(
                        if (!isSelected) Modifier.border(1.dp, c.hairline, com.example.cti_cart.ui.theme.CtiShapes.pill)
                        else Modifier
                    )
                    .clickable(role = androidx.compose.ui.semantics.Role.RadioButton) { onSelect(option) }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isSelected) {
                    androidx.compose.material3.Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(option, color = fg, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** "Control" group without spindle taper (gear machines). */
@Composable
private fun ControlOnlyFields(
    controlSystem: String, onControlSystemChange: (String) -> Unit,
    axisCount: String, onAxisCountChange: (String) -> Unit
) {
    SpecGroupLabel("Control")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CtiTextField(controlSystem, onControlSystemChange, "Control System", Modifier.weight(1f))
        CtiTextField(axisCount, onAxisCountChange, "Axis Count", Modifier.weight(1f))
    }
}

val gearMachineTypes = listOf("Hobbing", "Shaping", "Grinding", "Shaving", "Skiving", "Broaching")
val pressTypes = listOf("Hydraulic", "Mechanical", "Pneumatic", "Servo", "Power Press")

// VTL FORM

@Composable
fun VTLForm(
    xTravel: String,
    onXTravelChange: (String) -> Unit,
    zTravel: String,
    onZTravelChange: (String) -> Unit,
    spindleTaper: String,
    onSpindleTaperChange: (String) -> Unit,
    controlSystem: String,
    onControlSystemChange: (String) -> Unit,
    axisCount: String,
    onAxisCountChange: (String) -> Unit,
    tableDiameter: String,
    onTableDiameterChange: (String) -> Unit,
    maxTurningDiameter: String,
    onMaxTurningDiameterChange: (String) -> Unit,
    maxTurningHeight: String,
    onMaxTurningHeightChange: (String) -> Unit,
    maxTableLoad: String,
    onMaxTableLoadChange: (String) -> Unit,
    spindleSpeed: String,
    onSpindleSpeedChange: (String) -> Unit,
    liveTooling: Boolean,
    onLiveToolingChange: (Boolean) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        TravelRow(xTravel, onXTravelChange, null, null, zTravel, onZTravelChange)
        ControlFields(
            spindleTaper, onSpindleTaperChange,
            controlSystem, onControlSystemChange,
            axisCount, onAxisCountChange
        )

        SpecificGroup("VTL specific")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("Table / Chuck Ø", tableDiameter, onTableDiameterChange, "mm")
            NumField("Max Turning Ø", maxTurningDiameter, onMaxTurningDiameterChange, "mm")
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("Max Turning Height", maxTurningHeight, onMaxTurningHeightChange, "mm")
            NumField("Max Table Load", maxTableLoad, onMaxTableLoadChange, "kg")
        }
        Spacer(Modifier.height(10.dp))
        CtiTextField(
            value = spindleSpeed,
            onValueChange = onSpindleSpeedChange,
            label = "Max Table Speed",
            suffix = "RPM",
            keyboardOptions = numeric,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        SpecSwitchRow("Live Tooling", "Driven tools for milling / drilling", liveTooling, onLiveToolingChange)
    }
}

// DOUBLE COLUMN VMC FORM

@Composable
fun DoubleColumnVMCForm(
    xTravel: String,
    onXTravelChange: (String) -> Unit,
    yTravel: String,
    onYTravelChange: (String) -> Unit,
    zTravel: String,
    onZTravelChange: (String) -> Unit,
    spindleTaper: String,
    onSpindleTaperChange: (String) -> Unit,
    controlSystem: String,
    onControlSystemChange: (String) -> Unit,
    axisCount: String,
    onAxisCountChange: (String) -> Unit,
    columnDistance: String,
    onColumnDistanceChange: (String) -> Unit,
    tableSize: String,
    onTableSizeChange: (String) -> Unit,
    maxTableLoad: String,
    onMaxTableLoadChange: (String) -> Unit,
    spindleSpeed: String,
    onSpindleSpeedChange: (String) -> Unit,
    atcCapacity: String,
    onAtcCapacityChange: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        VMCForm(
            xTravel = xTravel,
            onXTravelChange = onXTravelChange,
            yTravel = yTravel,
            onYTravelChange = onYTravelChange,
            zTravel = zTravel,
            onZTravelChange = onZTravelChange,
            spindleTaper = spindleTaper,
            onSpindleTaperChange = onSpindleTaperChange,
            controlSystem = controlSystem,
            onControlSystemChange = onControlSystemChange,
            axisCount = axisCount,
            onAxisCountChange = onAxisCountChange
        )

        SpecificGroup("Double Column VMC specific")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("Distance Between Columns", columnDistance, onColumnDistanceChange, "mm")
        }
        Spacer(Modifier.height(10.dp))
        CtiTextField(
            value = tableSize,
            onValueChange = onTableSizeChange,
            label = "Table Size",
            placeholder = "e.g. 2000 x 1200 mm",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("Max Table Load", maxTableLoad, onMaxTableLoadChange, "kg")
            NumField("Max Spindle Speed", spindleSpeed, onSpindleSpeedChange, "RPM")
        }
        Spacer(Modifier.height(10.dp))
        CtiTextField(
            value = atcCapacity,
            onValueChange = onAtcCapacityChange,
            label = "ATC Capacity",
            suffix = "tools",
            keyboardOptions = numeric,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// TURNMILL FORM

@Composable
fun TurnmillForm(
    xTravel: String,
    onXTravelChange: (String) -> Unit,
    yTravel: String,
    onYTravelChange: (String) -> Unit,
    zTravel: String,
    onZTravelChange: (String) -> Unit,
    spindleTaper: String,
    onSpindleTaperChange: (String) -> Unit,
    controlSystem: String,
    onControlSystemChange: (String) -> Unit,
    axisCount: String,
    onAxisCountChange: (String) -> Unit,
    maxTurningDiameter: String,
    onMaxTurningDiameterChange: (String) -> Unit,
    maxTurningLength: String,
    onMaxTurningLengthChange: (String) -> Unit,
    chuckSize: String,
    onChuckSizeChange: (String) -> Unit,
    spindleBore: String,
    onSpindleBoreChange: (String) -> Unit,
    spindleSpeed: String,
    onSpindleSpeedChange: (String) -> Unit,
    millingSpindleSpeed: String,
    onMillingSpindleSpeedChange: (String) -> Unit,
    subSpindle: Boolean,
    onSubSpindleChange: (Boolean) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        TravelRow(xTravel, onXTravelChange, yTravel, onYTravelChange, zTravel, onZTravelChange)
        ControlFields(
            spindleTaper, onSpindleTaperChange,
            controlSystem, onControlSystemChange,
            axisCount, onAxisCountChange
        )

        SpecificGroup("Turnmill specific")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("Max Turning Ø", maxTurningDiameter, onMaxTurningDiameterChange, "mm")
            NumField("Max Turning Length", maxTurningLength, onMaxTurningLengthChange, "mm")
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("Chuck Size", chuckSize, onChuckSizeChange, "inch")
            NumField("Spindle Bore", spindleBore, onSpindleBoreChange, "mm")
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("Max Spindle Speed", spindleSpeed, onSpindleSpeedChange, "RPM")
            NumField("Milling Spindle Speed", millingSpindleSpeed, onMillingSpindleSpeedChange, "RPM")
        }
        Spacer(Modifier.height(6.dp))
        SpecSwitchRow("Sub-Spindle", "Second spindle for back-side machining", subSpindle, onSubSpindleChange)
    }
}

// GEAR MACHINES FORM

@Composable
fun GearMachineForm(
    gearMachineType: String,
    onGearMachineTypeChange: (String) -> Unit,
    controlSystem: String,
    onControlSystemChange: (String) -> Unit,
    axisCount: String,
    onAxisCountChange: (String) -> Unit,
    maxModule: String,
    onMaxModuleChange: (String) -> Unit,
    maxWorkpieceDiameter: String,
    onMaxWorkpieceDiameterChange: (String) -> Unit,
    maxFaceWidth: String,
    onMaxFaceWidthChange: (String) -> Unit,
    maxHelixAngle: String,
    onMaxHelixAngleChange: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        SpecGroupLabel("Gear machine type")
        SpecChoiceChips(gearMachineTypes, gearMachineType, onGearMachineTypeChange)

        Spacer(Modifier.height(16.dp))
        ControlOnlyFields(
            controlSystem, onControlSystemChange,
            axisCount, onAxisCountChange
        )

        SpecificGroup("Gear machine specific")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CtiTextField(
                value = maxModule,
                onValueChange = onMaxModuleChange,
                label = "Max Module",
                suffix = "mm",
                keyboardOptions = decimal,
                modifier = Modifier.weight(1f)
            )
            NumField("Max Workpiece Ø", maxWorkpieceDiameter, onMaxWorkpieceDiameterChange, "mm")
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("Max Face Width", maxFaceWidth, onMaxFaceWidthChange, "mm")
            CtiTextField(
                value = maxHelixAngle,
                onValueChange = onMaxHelixAngleChange,
                label = "Max Helix Angle",
                suffix = "°",
                keyboardOptions = decimal,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// PRESS MACHINES FORM

@Composable
fun PressMachineForm(
    pressType: String,
    onPressTypeChange: (String) -> Unit,
    pressCapacity: String,
    onPressCapacityChange: (String) -> Unit,
    strokeLength: String,
    onStrokeLengthChange: (String) -> Unit,
    shutHeight: String,
    onShutHeightChange: (String) -> Unit,
    bedSize: String,
    onBedSizeChange: (String) -> Unit,
    strokesPerMinute: String,
    onStrokesPerMinuteChange: (String) -> Unit,
    controlSystem: String,
    onControlSystemChange: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        SpecGroupLabel("Press type")
        SpecChoiceChips(pressTypes, pressType, onPressTypeChange)

        SpecificGroup("Press machine specific")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CtiTextField(
                value = pressCapacity,
                onValueChange = onPressCapacityChange,
                label = "Capacity / Tonnage",
                suffix = "Ton",
                keyboardOptions = decimal,
                modifier = Modifier.weight(1f)
            )
            NumField("Stroke Length", strokeLength, onStrokeLengthChange, "mm")
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("Shut Height", shutHeight, onShutHeightChange, "mm")
            TextField("Bed / Bolster Size", bedSize, onBedSizeChange, "e.g. 1200 x 800 mm")
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("Strokes Per Minute", strokesPerMinute, onStrokesPerMinuteChange, "SPM")
            TextField("Control System", controlSystem, onControlSystemChange, "e.g. PLC / CNC / Manual")
        }
    }
}
