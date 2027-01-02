package com.drdisagree.teledrive.presentation.sharing

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.DriveMember
import com.drdisagree.teledrive.presentation.common.CollectSnackbarMessages
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.resolve
import com.drdisagree.teledrive.presentation.components.ErrorState
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.presentation.components.RefreshableContent
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassSnackbarHost
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.presentation.preview.pdf.plainTextClipEntry
import com.drdisagree.teledrive.presentation.sharing.components.SharingContent
import com.drdisagree.teledrive.presentation.sharing.components.SharingDialogs
import com.drdisagree.teledrive.presentation.sharing.components.SharingTopBar
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.sharing_link_copied
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DriveSharingScreen(
    onBack: () -> Unit,
    viewModel: DriveSharingViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val lifted by rememberToolbarLift(scrollState)

    var removeTarget by remember { mutableStateOf<DriveMember?>(null) }
    var editorTarget by remember { mutableStateOf<DriveMember?>(null) }

    CollectSnackbarMessages(viewModel.messages, snackbarHostState)

    SharingDialogs(
        removeTarget = removeTarget,
        editorTarget = editorTarget,
        onRemove = { member ->
            removeTarget = null
            viewModel.remove(member)
        },
        onAllowEditing = { member ->
            editorTarget = null
            viewModel.setAccess(member, DriveAccess.EDIT)
        },
        onDismiss = {
            removeTarget = null
            editorTarget = null
        }
    )

    GlassScaffold(
        snackbarHost = { GlassSnackbarHost(snackbarHostState) },
        topBar = {
            SharingTopBar(state.driveName, lifted, state.refreshing, onBack, viewModel::refresh)
        }
    ) { padding ->
        SharingBody(
            state = state,
            padding = padding,
            scrollState = scrollState,
            viewModel = viewModel,
            onEdit = { editorTarget = it },
            onRemove = { removeTarget = it }
        )
    }
}

@Composable
private fun SharingBody(
    state: DriveSharingUiState,
    padding: PaddingValues,
    scrollState: ScrollState,
    viewModel: DriveSharingViewModel,
    onEdit: (DriveMember) -> Unit,
    onRemove: (DriveMember) -> Unit
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val error = state.error

    when {
        state.loading -> LoadingState(modifier = Modifier.padding(padding))

        error != null -> ErrorState(
            message = error.resolve(),
            modifier = Modifier.padding(padding),
            onRetry = viewModel::refresh
        )

        else -> RefreshableContent(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
            indicatorPadding = PaddingValues(top = padding.calculateTopPadding())
        ) {
            SharingContent(
                state = state,
                padding = padding,
                scrollState = scrollState,
                onQueryChange = viewModel::setQuery,
                onAdd = viewModel::add,
                onCreateLink = viewModel::createLink,
                onCopyLink = { link ->
                    scope.launch {
                        clipboard.setClipEntry(plainTextClipEntry(link))
                        viewModel.notify(UiText.Resource(Res.string.sharing_link_copied))
                    }
                },
                onView = { viewModel.setAccess(it, DriveAccess.VIEW) },
                onEdit = onEdit,
                onRemove = onRemove
            )
        }
    }
}
