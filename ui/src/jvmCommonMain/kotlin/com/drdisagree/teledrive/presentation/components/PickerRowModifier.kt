package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

internal fun Modifier.pickerRow(onClick: () -> Unit): Modifier = this
    .fillMaxWidth()
    .clip(RoundedCornerShape(ROW_CORNER))
    .clickable(role = Role.Button, onClick = onClick)
    .padding(horizontal = PICKER_ROW_INSET, vertical = 10.dp)

internal val PICKER_ROW_INSET = 12.dp
private val ROW_CORNER = 12.dp
