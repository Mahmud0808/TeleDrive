package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_dismiss
import org.jetbrains.compose.resources.stringResource

@Composable
fun GlassSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    backdrop: GlassBackdrop? = LocalGlassMenuBackdrop.current
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        if (backdrop == null) {
            Snackbar(data)
        } else {
            GlassSnackbar(data, backdrop)
        }
    }
}

@Composable
private fun GlassSnackbar(data: SnackbarData, backdrop: GlassBackdrop) {
    val actionColor = SnackbarDefaults.actionColor
    val actionLabel = data.visuals.actionLabel

    val action: (@Composable () -> Unit)? = actionLabel?.let { label ->
        {
            TextButton(
                onClick = data::performAction,
                colors = ButtonDefaults.textButtonColors(contentColor = actionColor)
            ) {
                Text(label)
            }
        }
    }

    val dismissAction: (@Composable () -> Unit)? = if (data.visuals.withDismissAction) {
        {
            IconTooltip(label = stringResource(Res.string.common_dismiss)) {
                IconButton(onClick = data::dismiss) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(Res.string.common_dismiss)
                    )
                }
            }
        }
    } else {
        null
    }

    CompositionLocalProvider(LocalContentColor provides SnackbarDefaults.contentColor) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth()
                .liquidGlass(backdrop, GlassStyles.dialog(SNACKBAR_CORNER, SnackbarDefaults.color))
                .pointerInput(Unit) {}
                .heightIn(min = 48.dp)
                .padding(start = 16.dp, end = if (action == null && dismissAction == null) 16.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 14.dp)
            )

            action?.invoke()
            dismissAction?.let {
                CompositionLocalProvider(
                    LocalContentColor provides SnackbarDefaults.dismissActionContentColor
                ) {
                    it()
                }
            }
        }
    }
}

private val SNACKBAR_CORNER = 4.dp
