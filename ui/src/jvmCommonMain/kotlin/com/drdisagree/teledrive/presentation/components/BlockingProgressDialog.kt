package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.drdisagree.teledrive.presentation.components.glass.GlassStyles
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassDialogBackdrop
import com.drdisagree.teledrive.presentation.components.glass.liquidGlass

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BlockingProgressDialog(message: String) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        val backdrop = LocalGlassDialogBackdrop.current
        val color = MaterialTheme.colorScheme.surfaceContainerHigh

        FocusRingHost {
            Surface(
                modifier = if (backdrop == null) {
                    Modifier
                } else {
                    Modifier.liquidGlass(backdrop, GlassStyles.dialog(DIALOG_CORNER, color))
                },
                shape = MaterialTheme.shapes.extraLarge,
                color = if (backdrop == null) color else Color.Transparent,
                tonalElevation = if (backdrop == null) 6.dp else 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LoadingIndicator(modifier = Modifier.size(32.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private val DIALOG_CORNER = 28.dp
