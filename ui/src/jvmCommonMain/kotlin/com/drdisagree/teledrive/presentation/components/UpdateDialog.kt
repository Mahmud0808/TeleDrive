package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.core.update.UpdateFailure
import com.drdisagree.teledrive.core.update.UpdateSession
import com.drdisagree.teledrive.core.update.UpdateState
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.common.MarkdownText
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.about_update_download
import com.drdisagree.teledrive.resources.about_update_downloading
import com.drdisagree.teledrive.resources.about_update_error_failed
import com.drdisagree.teledrive.resources.about_update_error_install
import com.drdisagree.teledrive.resources.about_update_error_verify
import com.drdisagree.teledrive.resources.about_update_from
import com.drdisagree.teledrive.resources.about_update_install
import com.drdisagree.teledrive.resources.about_update_later
import com.drdisagree.teledrive.resources.about_update_quits_note
import com.drdisagree.teledrive.resources.about_update_ready_install
import com.drdisagree.teledrive.resources.about_update_releases_page
import com.drdisagree.teledrive.resources.about_update_title
import com.drdisagree.teledrive.resources.about_update_transfers_note
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_retry
import com.drdisagree.teledrive.resources.error_insufficient_storage
import com.drdisagree.teledrive.resources.error_no_internet
import org.jetbrains.compose.resources.stringResource

@Composable
fun UpdateDialog(
    session: UpdateSession,
    currentVersion: String,
    onOpenUrl: (String) -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.about_update_title, session.release.version)) },
        text = {
            FocusRingHost {
                UpdateDialogBody(session, currentVersion, onOpenUrl, onCancel)
            }
        },
        confirmButton = {
            FocusRingHost {
                UpdateDialogConfirmButton(session, onOpenUrl, onDownload, onRetry, onInstall, onDismiss)
            }
        },
        dismissButton = {
            FocusRingHost {
                OutlinedButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.about_update_later))
                }
            }
        }
    )
}

@Composable
private fun UpdateDialogBody(
    session: UpdateSession,
    currentVersion: String,
    onOpenUrl: (String) -> Unit,
    onCancel: () -> Unit
) {
    val release = session.release
    val target = session.target
    val state = session.state

    Box {
        val notesScroll = rememberScrollState()

        Column(modifier = Modifier.verticalScroll(notesScroll)) {
            Text(
                text = stringResource(Res.string.about_update_from, currentVersion, release.version),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (target != null && state is UpdateState.Available) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = Formatters.bytes(target.asset.sizeBytes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            UpdateDialogStateContent(session, onOpenUrl)

            if (target != null) {
                Spacer(Modifier.height(8.dp))
                FlowRow {
                    TextButton(onClick = { onOpenUrl(release.pageUrl) }) {
                        Text(stringResource(Res.string.about_update_releases_page))
                    }

                    if (state is UpdateState.Downloading) {
                        TextButton(onClick = onCancel) {
                            Text(stringResource(Res.string.common_cancel))
                        }
                    }
                }
            }
        }

        VerticalScrollbar(notesScroll)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UpdateDialogStateContent(
    session: UpdateSession,
    onOpenUrl: (String) -> Unit
) {
    when (val state = session.state) {
        UpdateState.Available -> if (session.release.notes.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            MarkdownText(text = session.release.notes, onOpenUrl = onOpenUrl)
        }

        is UpdateState.Downloading -> {
            Spacer(Modifier.height(16.dp))
            val progress = if (state.totalBytes > 0L) {
                (state.downloadedBytes.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            LinearWavyProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(
                    Res.string.about_update_downloading,
                    Formatters.bytes(state.downloadedBytes),
                    Formatters.bytes(state.totalBytes)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        is UpdateState.Ready -> UpdateReadyContent(session)

        is UpdateState.Failed -> {
            Spacer(Modifier.height(12.dp))
            Text(
                text = updateFailureText(state.reason),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun UpdateReadyContent(session: UpdateSession) {
    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(Res.string.about_update_ready_install, session.release.version),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
    if (session.activeTransferCount > 0) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(Res.string.about_update_transfers_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (session.quitsOnInstall) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(Res.string.about_update_quits_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UpdateDialogConfirmButton(
    session: UpdateSession,
    onOpenUrl: (String) -> Unit,
    onDownload: () -> Unit,
    onRetry: () -> Unit,
    onInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    val (labelRes, action) = when {
        session.target == null -> Res.string.about_update_download to {
            onDismiss()
            onOpenUrl(session.release.pageUrl)
        }
        session.state is UpdateState.Available -> Res.string.about_update_download to onDownload
        session.state is UpdateState.Downloading || session.state is UpdateState.Ready ->
            Res.string.about_update_install to onInstall
        else -> Res.string.common_retry to onRetry
    }
    Button(
        onClick = action,
        shapes = ButtonDefaults.shapes(),
        enabled = session.state !is UpdateState.Downloading
    ) {
        Text(stringResource(labelRes))
    }
}

@Composable
internal fun updateFailureText(failure: UpdateFailure): String = when (failure) {
    UpdateFailure.Offline -> stringResource(Res.string.error_no_internet)
    is UpdateFailure.InsufficientSpace -> stringResource(
        Res.string.error_insufficient_storage,
        Formatters.bytes(failure.requiredBytes),
        Formatters.bytes(failure.availableBytes)
    )
    UpdateFailure.VerificationFailed -> stringResource(Res.string.about_update_error_verify)
    UpdateFailure.DownloadFailed -> stringResource(Res.string.about_update_error_failed)
    UpdateFailure.InstallFailed -> stringResource(Res.string.about_update_error_install)
}
