package com.drdisagree.teledrive.presentation.files

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.presentation.applock.LocalHiddenLock
import com.drdisagree.teledrive.presentation.components.FolderMatch
import com.drdisagree.teledrive.presentation.components.FolderPickerDialog
import kotlinx.coroutines.launch

@Composable
internal fun FolderPickerHost(
    title: String,
    confirmLabel: String,
    loadChildren: suspend (String?) -> List<DriveFolder>,
    searchFolders: suspend (String) -> List<List<DriveFolder>>,
    createFolder: suspend (String?, String) -> Boolean,
    onConfirm: (String?) -> Unit,
    onDismiss: () -> Unit,
    excludedFolderIds: Set<String> = emptySet()
) {
    val hiddenLocked = LocalHiddenLock.current.locked

    key(hiddenLocked) {
        FolderPickerContent(
            title = title,
            confirmLabel = confirmLabel,
            loadChildren = { parentId ->
                loadChildren(parentId).filterNot { hiddenLocked && it.isHidden }
            },
            searchFolders = searchFolders,
            createFolder = createFolder,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
            excludedFolderIds = excludedFolderIds
        )
    }
}

@Composable
private fun FolderPickerContent(
    title: String,
    confirmLabel: String,
    loadChildren: suspend (String?) -> List<DriveFolder>,
    searchFolders: suspend (String) -> List<List<DriveFolder>>,
    createFolder: suspend (String?, String) -> Boolean,
    onConfirm: (String?) -> Unit,
    onDismiss: () -> Unit,
    excludedFolderIds: Set<String>
) {
    val childrenCache = remember { mutableStateMapOf<String, List<DriveFolder>>() }
    val namesCache = remember { mutableStateMapOf<String, String>() }
    val parentsCache = remember { mutableStateMapOf<String, String?>() }
    var requestedLevel by remember { mutableStateOf<String?>(ROOT_KEY) }
    var reloadToken by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(requestedLevel, reloadToken) {
        val level = requestedLevel ?: return@LaunchedEffect
        val parentId = level.takeIf { it != ROOT_KEY }
        val folders = loadChildren(parentId)

        childrenCache[level] = folders
        folders.forEach { folder ->
            namesCache[folder.id] = folder.name
            parentsCache[folder.id] = parentId
        }
    }

    FolderPickerDialog(
        title = title,
        confirmLabel = confirmLabel,
        childrenOf = { parentId ->
            val key = parentId ?: ROOT_KEY
            childrenCache[key] ?: run {
                requestedLevel = key
                null
            }
        },
        nameOf = { namesCache[it].orEmpty() },
        parentOf = { parentsCache[it] },
        excludedFolderIds = excludedFolderIds,
        searchFolders = { query ->
            val paths = searchFolders(query)
                .filter { path -> path.none { it.id in excludedFolderIds } }

            paths.forEach { path ->
                path.forEachIndexed { depth, folder ->
                    namesCache[folder.id] = folder.name
                    parentsCache[folder.id] = path.getOrNull(depth - 1)?.id
                }
            }

            paths.map { path ->
                FolderMatch(
                    folder = path.last().copy(isArchived = path.any { it.isArchived }),
                    location = path.dropLast(1).joinToString(" / ") { it.name }
                )
            }
        },
        onCreateFolder = { parentId, name ->
            scope.launch {
                if (createFolder(parentId, name)) {
                    childrenCache.remove(parentId ?: ROOT_KEY)
                    requestedLevel = parentId ?: ROOT_KEY
                    reloadToken++
                }
            }
        },
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

private const val ROOT_KEY = "__root__"
