package com.drdisagree.teledrive.presentation.proxy.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.dpadExit
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.proxy_import
import com.drdisagree.teledrive.resources.proxy_link
import com.drdisagree.teledrive.resources.proxy_paste_link
import com.drdisagree.teledrive.resources.proxy_paste_link_summary
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ImportLinkSheet(onImport: (String) -> Unit, onDismiss: () -> Unit) {
    var link by remember { mutableStateOf("") }

    GlassModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = formSheetState(),
        contentWindowInsets = { SheetTopInset }
    ) {
        FocusRingHost {
            Box {
                val editScroll = rememberScrollState()

                Column(
                    modifier = Modifier
                        .verticalScroll(editScroll)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = sheetBottomPadding() + 24.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.proxy_paste_link),
                        style = MaterialTheme.typography.headlineSmallEmphasized
                    )

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(Res.string.proxy_paste_link_summary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(20.dp))
                    OutlinedTextField(
                        value = link,
                        onValueChange = { link = it },
                        label = { Text(stringResource(Res.string.proxy_link)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().dpadExit()
                    )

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
                            onClick = { onImport(link) },
                            shapes = ButtonDefaults.shapes(),
                            enabled = link.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(Res.string.proxy_import)) }
                    }
                }

                VerticalScrollbar(editScroll)
            }
        }
    }
}
