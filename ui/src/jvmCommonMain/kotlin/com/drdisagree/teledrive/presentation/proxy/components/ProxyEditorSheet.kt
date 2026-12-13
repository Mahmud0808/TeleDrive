package com.drdisagree.teledrive.presentation.proxy.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.core.telegram.ProxyLink
import com.drdisagree.teledrive.core.telegram.TelegramProxyType
import com.drdisagree.teledrive.domain.model.ProxyServer
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.dpadExit
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_save
import com.drdisagree.teledrive.resources.proxy_add
import com.drdisagree.teledrive.resources.proxy_edit
import com.drdisagree.teledrive.resources.proxy_host
import com.drdisagree.teledrive.resources.proxy_name_optional
import com.drdisagree.teledrive.resources.proxy_password_optional
import com.drdisagree.teledrive.resources.proxy_port
import com.drdisagree.teledrive.resources.proxy_secret
import com.drdisagree.teledrive.resources.proxy_username_optional
import java.util.UUID
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProxyEditorSheet(
    original: ProxyServer?,
    onSave: (ProxyServer) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf(original?.type ?: TelegramProxyType.SOCKS5) }
    var label by remember { mutableStateOf(original?.label.orEmpty()) }
    var host by remember { mutableStateOf(original?.host.orEmpty()) }
    var port by remember { mutableStateOf(original?.port?.toString().orEmpty()) }
    var username by remember { mutableStateOf(original?.username.orEmpty()) }
    var password by remember { mutableStateOf(original?.password.orEmpty()) }
    var secret by remember { mutableStateOf(original?.secret.orEmpty()) }

    val portNumber = port.toIntOrNull()
    val valid = host.isNotBlank() &&
            portNumber != null &&
            portNumber in ProxyLink.MIN_PORT..ProxyLink.MAX_PORT &&
            (type != TelegramProxyType.MTPROTO || secret.isNotBlank())

    GlassModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = formSheetState(),
        contentWindowInsets = { SheetTopInset }
    ) {
        FocusRingHost {
            Box {
                val addScroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .verticalScroll(addScroll)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = sheetBottomPadding() + 24.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (original == null) Res.string.proxy_add else Res.string.proxy_edit
                        ),
                        style = MaterialTheme.typography.headlineSmallEmphasized
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(
                            ButtonGroupDefaults.ConnectedSpaceBetween
                        )
                    ) {
                        val types = TelegramProxyType.entries
                        types.forEachIndexed { index, option ->
                            ToggleButton(
                                checked = type == option,
                                onCheckedChange = { type = option },
                                shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    types.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                },
                                colors = ToggleButtonDefaults.toggleButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                                contentPadding = ButtonDefaults.ContentPadding,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(typeLabel(option), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text(stringResource(Res.string.proxy_name_optional)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().dpadExit()
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = host,
                            onValueChange = { host = it.trim() },
                            label = { Text(stringResource(Res.string.proxy_host)) },
                            singleLine = true,
                            modifier = Modifier.weight(2f).dpadExit()
                        )
                        Spacer(Modifier.width(12.dp))
                        OutlinedTextField(
                            value = port,
                            onValueChange = { value -> port = value.filter { it.isDigit() } },
                            label = { Text(stringResource(Res.string.proxy_port)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).dpadExit()
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    AnimatedContent(
                        targetState = type == TelegramProxyType.MTPROTO,
                        label = CREDENTIALS_LABEL
                    ) { mtproto ->
                        Column {
                            if (mtproto) {
                                OutlinedTextField(
                                    value = secret,
                                    onValueChange = { secret = it.trim() },
                                    label = { Text(stringResource(Res.string.proxy_secret)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().dpadExit()
                                )
                            } else {
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = { Text(stringResource(Res.string.proxy_username_optional)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().dpadExit()
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text(stringResource(Res.string.proxy_password_optional)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().dpadExit()
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(Res.string.common_cancel)) }
                        Button(
                            onClick = {
                                onSave(
                                    ProxyServer(
                                        id = original?.id ?: UUID.randomUUID().toString(),
                                        label = label.trim().ifBlank { host.trim() },
                                        type = type,
                                        host = host.trim(),
                                        port = portNumber ?: return@Button,
                                        username = username.takeIf {
                                            type != TelegramProxyType.MTPROTO && it.isNotBlank()
                                        },
                                        password = password.takeIf {
                                            type != TelegramProxyType.MTPROTO && it.isNotBlank()
                                        },
                                        secret = secret.takeIf {
                                            type == TelegramProxyType.MTPROTO && it.isNotBlank()
                                        },
                                        isActive = original?.isActive == true
                                    )
                                )
                            },
                            shapes = ButtonDefaults.shapes(),
                            enabled = valid,
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(Res.string.common_save)) }
                    }
                }
                VerticalScrollbar(addScroll)
            }
        }
    }
}

private const val CREDENTIALS_LABEL = "credentials"
