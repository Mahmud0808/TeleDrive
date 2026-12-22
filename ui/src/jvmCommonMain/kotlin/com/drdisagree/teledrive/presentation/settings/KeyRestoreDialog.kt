package com.drdisagree.teledrive.presentation.settings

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
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.dpadExit
import com.drdisagree.teledrive.resources.settings_key_hint
import com.drdisagree.teledrive.resources.settings_key_no_hint
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_restore
import com.drdisagree.teledrive.resources.settings_enter_passphrase_used_backing
import com.drdisagree.teledrive.resources.settings_looking_for_key_backup
import com.drdisagree.teledrive.resources.settings_no_key_backup_found
import com.drdisagree.teledrive.resources.settings_passphrase
import com.drdisagree.teledrive.resources.settings_restore_encryption_key

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KeyRestoreDialog(
    working: Boolean,
    hint: KeyHint,
    onConfirm: (passphrase: String) -> Unit,
    onDismiss: () -> Unit
) {
    var passphrase by remember { mutableStateOf("") }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.settings_restore_encryption_key)) },
        text = {
            FocusRingHost {
                Column {
                    Text(
                        text = stringResource(Res.string.settings_enter_passphrase_used_backing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(8.dp))
                    when (hint) {
                        KeyHint.Unknown, KeyHint.Loading, KeyHint.Failed -> Text(
                            text = stringResource(Res.string.settings_looking_for_key_backup),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        is KeyHint.Missing -> Text(
                            text = stringResource(Res.string.settings_no_key_backup_found),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )

                        is KeyHint.Loaded -> Text(
                            text = hint.text?.let { saved -> stringResource(Res.string.settings_key_hint, saved) }
                                ?: stringResource(Res.string.settings_key_no_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (hint != KeyHint.Missing) {
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = passphrase,
                            onValueChange = { passphrase = it },
                            label = { Text(stringResource(Res.string.settings_passphrase)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth().dpadExit()
                        )
                    }
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(
                    onClick = { onConfirm(passphrase) },
                    shapes = ButtonDefaults.shapes(),
                    enabled = passphrase.isNotEmpty() && !working && hint != KeyHint.Missing
                ) { Text(stringResource(Res.string.common_restore)) }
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
