package com.drdisagree.teledrive.presentation.security

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.core.security.HiddenPinManager
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.dpadExit
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_save
import com.drdisagree.teledrive.resources.settings_hidden_pin_change
import com.drdisagree.teledrive.resources.settings_hidden_pin_pin
import com.drdisagree.teledrive.resources.settings_hidden_pin_current
import com.drdisagree.teledrive.resources.settings_hidden_pin_length
import com.drdisagree.teledrive.resources.settings_hidden_pin_mismatch
import com.drdisagree.teledrive.resources.settings_hidden_pin_new
import com.drdisagree.teledrive.resources.settings_hidden_pin_repeat
import com.drdisagree.teledrive.resources.settings_hidden_pin_set_title
import com.drdisagree.teledrive.resources.settings_hidden_pin_wrong
import org.jetbrains.compose.resources.stringResource

private fun digitsOnly(value: String): String =
    value.filter { it.isDigit() }.take(HiddenPinManager.MAX_PIN_LENGTH)

@Composable
private fun pinField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isError: Boolean,
    supportingText: (@Composable () -> Unit)?
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(digitsOnly(it)) },
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        supportingText = supportingText,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth().dpadExit()
    )
}

/**
 * Asks for the PIN before showing something hidden. The caller verifies the PIN and reports a
 * wrong one back through [wrongPin]; typing again clears the error.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HiddenPinUnlockDialog(
    title: String,
    confirmLabel: String,
    wrongPin: Boolean,
    working: Boolean,
    onPinChange: () -> Unit,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            FocusRingHost {
                Column {
                    pinField(
                        value = pin,
                        onValueChange = {
                            pin = it
                            onPinChange()
                        },
                        label = stringResource(Res.string.settings_hidden_pin_pin),
                        isError = wrongPin,
                        supportingText = if (wrongPin) {
                            {
                                Text(stringResource(Res.string.settings_hidden_pin_wrong))
                            }
                        } else null
                    )
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(
                    onClick = { onConfirm(pin) },
                    shapes = ButtonDefaults.shapes(),
                    enabled = pin.length >= HiddenPinManager.MIN_PIN_LENGTH && !working
                ) { Text(confirmLabel) }
            }
        },
        dismissButton = {
            FocusRingHost {
                OutlinedButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes()
                ) { Text(stringResource(Res.string.common_cancel)) }
            }
        }
    )
}

/**
 * Sets the PIN for the first time, or changes it. When a PIN already exists ([hasPin]), the
 * current one is asked first; setting and changing both ask the new PIN twice.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HiddenPinManageDialog(
    hasPin: Boolean,
    wrongCurrentPin: Boolean,
    working: Boolean,
    onPinChange: () -> Unit,
    onConfirm: (currentPin: String?, newPin: String) -> Unit,
    onDismiss: () -> Unit
) {
    var current by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    val tooShort = newPin.isNotEmpty() && newPin.length < HiddenPinManager.MIN_PIN_LENGTH
    val mismatch = repeated.isNotEmpty() && newPin != repeated
    val valid = newPin.length >= HiddenPinManager.MIN_PIN_LENGTH && newPin == repeated

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (hasPin) Res.string.settings_hidden_pin_change else Res.string.settings_hidden_pin_set_title
                )
            )
        },
        text = {
            FocusRingHost {
                Column {
                    if (hasPin) {
                        pinField(
                            value = current,
                            onValueChange = {
                                current = it
                                onPinChange()
                            },
                            label = stringResource(Res.string.settings_hidden_pin_current),
                            isError = wrongCurrentPin,
                            supportingText = if (wrongCurrentPin) {
                                {
                                    Text(stringResource(Res.string.settings_hidden_pin_wrong))
                                }
                            } else null
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    pinField(
                        value = newPin,
                        onValueChange = {
                            newPin = it
                            onPinChange()
                        },
                        label = stringResource(Res.string.settings_hidden_pin_new),
                        isError = tooShort,
                        supportingText = if (tooShort) {
                            {
                                Text(
                                    stringResource(
                                        Res.string.settings_hidden_pin_length,
                                        HiddenPinManager.MIN_PIN_LENGTH,
                                        HiddenPinManager.MAX_PIN_LENGTH
                                    )
                                )
                            }
                        } else null
                    )
                    Spacer(Modifier.height(8.dp))
                    pinField(
                        value = repeated,
                        onValueChange = {
                            repeated = it
                            onPinChange()
                        },
                        label = stringResource(Res.string.settings_hidden_pin_repeat),
                        isError = mismatch,
                        supportingText = if (mismatch) {
                            {
                                Text(stringResource(Res.string.settings_hidden_pin_mismatch))
                            }
                        } else null
                    )
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(
                    onClick = { onConfirm(current.takeIf { hasPin }, newPin) },
                    shapes = ButtonDefaults.shapes(),
                    enabled = valid && !working
                ) { Text(stringResource(Res.string.common_save)) }
            }
        },
        dismissButton = {
            FocusRingHost {
                OutlinedButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes()
                ) { Text(stringResource(Res.string.common_cancel)) }
            }
        }
    )
}
