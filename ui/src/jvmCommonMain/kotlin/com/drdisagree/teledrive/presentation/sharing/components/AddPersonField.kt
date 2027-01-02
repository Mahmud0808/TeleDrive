package com.drdisagree.teledrive.presentation.sharing.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.dpadExit
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_add
import com.drdisagree.teledrive.resources.sharing_add_hint
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AddPersonField(
    query: String,
    adding: Boolean,
    canAdd: Boolean,
    onQueryChange: (String) -> Unit,
    onAdd: () -> Unit
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(Res.string.sharing_add_hint)) },
        leadingIcon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) },
        trailingIcon = if (adding || canAdd) ({ AddAction(adding, onAdd) }) else null,
        singleLine = true,
        enabled = !adding,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onAdd() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .dpadExit()
    )
}

@Composable
private fun AddAction(adding: Boolean, onAdd: () -> Unit) {
    if (adding) {
        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
    } else {
        TextButton(onClick = onAdd) { Text(stringResource(Res.string.common_add)) }
    }
}
