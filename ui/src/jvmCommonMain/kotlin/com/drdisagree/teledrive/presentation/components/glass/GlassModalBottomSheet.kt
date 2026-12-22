package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    contentWindowInsets: (@Composable () -> WindowInsets)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val backdrop = LocalGlassDialogBackdrop.current

    if (backdrop == null) {
        if (contentWindowInsets == null) {
            ModalBottomSheet(
                onDismissRequest = onDismissRequest,
                modifier = modifier,
                sheetState = sheetState,
                content = content
            )
        } else {
            ModalBottomSheet(
                onDismissRequest = onDismissRequest,
                modifier = modifier,
                sheetState = sheetState,
                contentWindowInsets = contentWindowInsets,
                content = content
            )
        }

        return
    }

    val sheetColor = BottomSheetDefaults.ContainerColor
    val style = GlassStyles.dialog(SHEET_CORNER, sheetColor)
    val insets = contentWindowInsets ?: { BottomSheetDefaults.windowInsets }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        contentColor = contentColorFor(sheetColor),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Layout(
            content = {
                Spacer(Modifier.liquidGlass(backdrop, style))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(insets())
                ) {
                    BottomSheetDefaults.DragHandle(Modifier.align(Alignment.CenterHorizontally))
                    content()
                }
            }
        ) { measurables, constraints ->
            val body = measurables[1].measure(constraints)
            val glass = measurables[0].measure(
                Constraints.fixed(body.width, body.height + SHEET_CORNER.roundToPx())
            )

            layout(body.width, body.height) {
                glass.place(0, 0)
                body.place(0, 0)
            }
        }
    }
}

private val SHEET_CORNER = 28.dp
