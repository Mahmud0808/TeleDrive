package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.files_search
import com.drdisagree.teledrive.resources.preview_pdf_close_search
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FolderSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier.padding(bottom = 12.dp),
    autoFocus: Boolean = true,
    onAutoFocused: () -> Unit = {},
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors()
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(focusRequester, autoFocus) {
        if (autoFocus) {
            focusRequester.requestFocus()
            onAutoFocused()
        }
    }

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(Res.string.files_search)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = onClose) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(Res.string.preview_pdf_close_search)
                )
            }
        },
        colors = colors,
        singleLine = true,
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onFocusChanged { onFocusChange(it.isFocused) }
            .dpadExit()
    )
}
