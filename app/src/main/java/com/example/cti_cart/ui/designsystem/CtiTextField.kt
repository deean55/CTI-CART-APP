package com.example.cti_cart.ui.designsystem

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme

@Composable
fun ctiFieldColors() = CtiTheme.colors.let { c ->
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = c.accentOnSurface,
        unfocusedBorderColor = c.hairline,
        disabledBorderColor = c.hairline,
        focusedContainerColor = c.surface,
        unfocusedContainerColor = c.surface,
        disabledContainerColor = c.surfaceTint,
        focusedLabelColor = c.accentOnSurface,
        unfocusedLabelColor = c.inkMute,
        focusedLeadingIconColor = c.accentOnSurface,
        unfocusedLeadingIconColor = c.inkMute,
        focusedTrailingIconColor = c.accentOnSurface,
        unfocusedTrailingIconColor = c.inkMute,
        cursorColor = c.accentOnSurface,
        focusedTextColor = c.ink,
        unfocusedTextColor = c.ink,
        disabledTextColor = c.inkDim,
        focusedPlaceholderColor = c.inkMute,
        unfocusedPlaceholderColor = c.inkMute,
        focusedSuffixColor = c.inkDim,
        unfocusedSuffixColor = c.inkMute
    )
}

/** Rounded outlined field with optional leading icon and unit suffix. */
@Composable
fun CtiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    suffix: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    minLines: Int = 1,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
        trailingIcon = trailing,
        suffix = suffix?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        singleLine = singleLine,
        minLines = minLines,
        readOnly = readOnly,
        enabled = enabled,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        shape = CtiShapes.field,
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = ctiFieldColors()
    )
}

/** Password field with a show/hide toggle. */
@Composable
fun CtiPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    var visible by remember { mutableStateOf(false) }
    CtiTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        leadingIcon = leadingIcon,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (visible) "Hide password" else "Show password"
                )
            }
        }
    )
}
