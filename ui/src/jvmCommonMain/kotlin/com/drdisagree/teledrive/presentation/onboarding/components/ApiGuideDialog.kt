package com.drdisagree.teledrive.presentation.onboarding.components

import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.onboarding_choose_api_dev_tools
import com.drdisagree.teledrive.resources.onboarding_copy_api_keys
import com.drdisagree.teledrive.resources.onboarding_get_api_keys
import com.drdisagree.teledrive.resources.onboarding_got
import com.drdisagree.teledrive.resources.onboarding_my_telegram_org
import com.drdisagree.teledrive.resources.onboarding_open_dev_page
import org.jetbrains.compose.resources.stringResource
import androidx.compose.material.icons.automirrored.filled.OpenInNew

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ApiGuideDialog(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.onboarding_get_api_keys)) },
        text = {
            FocusRingHost {
                Column {
                    InstructionCard(number = 1) {
                        Column {
                            Text(
                                stringResource(Res.string.onboarding_open_dev_page),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(10.dp))
                            FilledTonalButton(
                                onClick = { uriHandler.openUri("https://my.telegram.org") },
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(Res.string.onboarding_my_telegram_org))
                            }
                        }
                    }

                    InstructionCard(number = 2) {
                        Text(
                            stringResource(Res.string.onboarding_choose_api_dev_tools),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    InstructionCard(number = 3) {
                        Text(
                            stringResource(Res.string.onboarding_copy_api_keys),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes()
                ) { Text(stringResource(Res.string.onboarding_got)) }
            }
        }
    )
}
