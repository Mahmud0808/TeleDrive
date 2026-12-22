package com.drdisagree.teledrive.presentation.preview.pdf

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.preview_pdf_close_search
import com.drdisagree.teledrive.resources.preview_pdf_next_match
import com.drdisagree.teledrive.resources.preview_pdf_previous_match
import com.drdisagree.teledrive.resources.preview_pdf_search
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PdfSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    matchLabel: String?,
    hasMatches: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 3.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = { Text(stringResource(Res.string.preview_pdf_search)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onNext() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                        when (event.key) {
                            Key.Enter, Key.NumPadEnter -> {
                                if (event.isShiftPressed) onPrevious() else onNext()
                                true
                            }

                            Key.Escape -> {
                                onClose()
                                true
                            }

                            else -> false
                        }
                    }
            )

            matchLabel?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            val previousLabel = stringResource(Res.string.preview_pdf_previous_match)
            IconTooltip(previousLabel) {
                IconButton(onClick = onPrevious, enabled = hasMatches) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = previousLabel)
                }
            }

            val nextLabel = stringResource(Res.string.preview_pdf_next_match)
            IconTooltip(nextLabel) {
                IconButton(onClick = onNext, enabled = hasMatches) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = nextLabel)
                }
            }

            val closeLabel = stringResource(Res.string.preview_pdf_close_search)
            IconTooltip(closeLabel) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = closeLabel)
                }
            }
        }
    }
}
