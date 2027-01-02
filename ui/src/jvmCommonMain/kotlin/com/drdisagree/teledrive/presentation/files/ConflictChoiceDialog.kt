package com.drdisagree.teledrive.presentation.files

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.files_conflict_apply_all
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ConflictChoiceDialog(
    title: String,
    message: String,
    names: List<String>,
    options: List<Pair<T, String>>,
    initial: T,
    confirmLabel: String,
    onConfirm: (List<T>) -> Unit,
    onDismiss: () -> Unit
) {
    val choices = remember(names) {
        mutableStateListOf<T>().apply { repeat(names.size) { add(initial) } }
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            FocusRingHost {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(message)

                    if (names.size > 1) {
                        ConflictChoiceRow(
                            name = stringResource(Res.string.files_conflict_apply_all),
                            options = options,
                            selected = choices.distinct().singleOrNull(),
                            onSelect = { choice -> choices.indices.forEach { choices[it] = choice } }
                        )

                        HorizontalDivider()
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.heightIn(max = LIST_MAX_HEIGHT.dp)
                    ) {
                        itemsIndexed(names) { index, name ->
                            ConflictChoiceRow(
                                name = name,
                                options = options,
                                selected = choices[index],
                                onSelect = { choices[index] = it }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(onClick = { onConfirm(choices.toList()) }, shapes = ButtonDefaults.shapes()) {
                    Text(confirmLabel)
                }
            }
        },
        dismissButton = {
            FocusRingHost {
                OutlinedButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        }
    )
}

@Composable
private fun <T> ConflictChoiceRow(
    name: String,
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.MiddleEllipsis
        )

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { position, (choice, label) ->
                SegmentedButton(
                    selected = selected == choice,
                    onClick = { onSelect(choice) },
                    shape = SegmentedButtonDefaults.itemShape(position, options.size),
                    icon = {},
                    label = {
                        Text(
                            label,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                )
            }
        }
    }
}

private const val LIST_MAX_HEIGHT = 320
