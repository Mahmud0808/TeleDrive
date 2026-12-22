package com.drdisagree.teledrive.presentation.note

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.presentation.common.CollectSnackbarMessages
import com.drdisagree.teledrive.presentation.components.BottomBarSnackbarHost
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.glassAwareTopAppBarColors
import com.drdisagree.teledrive.presentation.note.components.MarkdownToolbar
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.note_body_hint
import com.drdisagree.teledrive.resources.note_edit
import com.drdisagree.teledrive.resources.note_link_text
import com.drdisagree.teledrive.resources.note_link_url
import com.drdisagree.teledrive.resources.note_new
import com.drdisagree.teledrive.resources.note_save
import com.drdisagree.teledrive.resources.note_title_hint
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    onBack: () -> Unit,
    viewModel: NoteEditorViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var body by remember(state.loading) { mutableStateOf(TextFieldValue(state.body)) }

    val linkText = stringResource(Res.string.note_link_text)
    val linkUrl = stringResource(Res.string.note_link_url)

    CollectSnackbarMessages(viewModel.messages, snackbarHostState)
    LaunchedEffect(Unit) { viewModel.saved.collect { onBack() } }

    GlassScaffold(
        modifier = Modifier.imePadding(),
        snackbarHost = { BottomBarSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = glassAwareTopAppBarColors(),
                title = {
                    GlassToolbarTitle {
                        Text(
                            stringResource(
                                if (state.isNew) Res.string.note_new else Res.string.note_edit
                            )
                        )
                    }
                },
                navigationIcon = {
                    GlassToolbarItem {
                        IconTooltip(label = stringResource(Res.string.common_back)) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(Res.string.common_back)
                                )
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (!state.loading) {
                val canSave = body.text.isNotBlank() && !state.saving

                IconTooltip(label = stringResource(Res.string.note_save)) {
                    FloatingActionButton(
                        onClick = { if (canSave) viewModel.save() },
                        containerColor = if (canSave) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        contentColor = if (canSave) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = DISABLED_ALPHA)
                        }
                    ) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = stringResource(Res.string.note_save)
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (state.loading) {
            LoadingState(modifier = Modifier.padding(padding))
            return@GlassScaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TextField(
                value = state.title,
                onValueChange = viewModel::setTitle,
                placeholder = {
                    Text(
                        text = stringResource(Res.string.note_title_hint),
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                textStyle = MaterialTheme.typography.headlineSmall,
                singleLine = true,
                enabled = !state.saving,
                colors = borderlessColors(),
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MarkdownToolbar(
                enabled = !state.saving,
                onAction = { action ->
                    body = body.apply(action, linkText, linkUrl)
                    viewModel.setBody(body.text)
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            TextField(
                value = body,
                onValueChange = {
                    body = it
                    viewModel.setBody(it.text)
                },
                placeholder = { Text(stringResource(Res.string.note_body_hint)) },
                enabled = !state.saving,
                colors = borderlessColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = SAVE_BUTTON_CLEARANCE)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun borderlessColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent
)

private const val DISABLED_ALPHA = 0.38f
private val SAVE_BUTTON_CLEARANCE = 88.dp
