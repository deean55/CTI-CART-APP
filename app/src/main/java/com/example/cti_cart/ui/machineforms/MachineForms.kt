package com.example.cti_cart.ui.machineforms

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

