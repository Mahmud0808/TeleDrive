package com.drdisagree.teledrive.presentation.navigation

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import com.drdisagree.teledrive.core.security.HiddenPinManager
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.presentation.collection.CollectionType
import com.drdisagree.teledrive.presentation.security.HiddenPinUnlockDialog
import com.drdisagree.teledrive.resources.settings_hidden_pin_enter
import com.drdisagree.teledrive.resources.settings_hidden_pin_unlock
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.album_not_in_folder
import com.drdisagree.teledrive.presentation.channels.ChannelsScreen
import com.drdisagree.teledrive.presentation.collection.CollectionScreen
import com.drdisagree.teledrive.presentation.files.FilesScreen
import com.drdisagree.teledrive.presentation.gallery.GalleryScreen
import com.drdisagree.teledrive.presentation.home.HomeScreen
import com.drdisagree.teledrive.presentation.navigateTopLevel
import com.drdisagree.teledrive.presentation.platform.LocalPlatformScreens
import com.drdisagree.teledrive.presentation.navigation.NavigationTransitions.isPeerSwitch
import com.drdisagree.teledrive.presentation.navigation.NavigationTransitions.movesForward
import com.drdisagree.teledrive.presentation.note.NoteEditorScreen
import com.drdisagree.teledrive.presentation.onboarding.OnboardingScreen
import com.drdisagree.teledrive.presentation.search.SearchScreen
import com.drdisagree.teledrive.presentation.proxy.ProxyScreen
import com.drdisagree.teledrive.presentation.settings.ExclusionsScreen
import com.drdisagree.teledrive.presentation.settings.SettingsScreen
import com.drdisagree.teledrive.presentation.settings.SettingsSectionScreen
import com.drdisagree.teledrive.presentation.settings.SettingsSectionType
import com.drdisagree.teledrive.presentation.transfers.TransfersScreen
import com.drdisagree.teledrive.presentation.trash.TrashScreen

@Composable
fun AppNavHost(
    navController: NavHostController,
    startDestination: Route,
    tabSwitch: TabSwitch,
    modifier: Modifier = Modifier,
    verticalTabMotion: Boolean = false
) {
    val currentEntry by navController.currentBackStackEntryAsState()
    val pin: HiddenPinManager = koinInject()
    LaunchedEffect(currentEntry) {
        tabSwitch.end()
        val entry = currentEntry ?: return@LaunchedEffect
        val destination = entry.destination
        val inside = when {
            destination.hasRoute(Route.Collection::class) ->
                entry.toRoute<Route.Collection>().type == CollectionType.HIDDEN.name
            destination.hasRoute(Route.Files::class) -> entry.toRoute<Route.Files>().hidden
            destination.hasRoute(Route.Preview::class) -> entry.toRoute<Route.Preview>().hiddenOnly
            else -> destination.hasRoute(Route.NoteEditor::class)
        }
        if (!inside) pin.lockNow()
    }
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = {
            val tab = tabSwitch.forward
            when {
                tab != null -> tabEnterFor(verticalTabMotion, tab)
                isPeerSwitch() -> tabEnterFor(verticalTabMotion, movesForward())
                else -> NavigationTransitions.sharedAxisEnter(forward = true)
            }
        },
        exitTransition = {
            val tab = tabSwitch.forward
            when {
                tab != null -> tabExitFor(verticalTabMotion, tab)
                isPeerSwitch() -> tabExitFor(verticalTabMotion, movesForward())
                else -> NavigationTransitions.sharedAxisExit(forward = true)
            }
        },
        popEnterTransition = {
            val tab = tabSwitch.forward
            when {
                tab != null -> tabEnterFor(verticalTabMotion, tab)
                isPeerSwitch() -> tabEnterFor(verticalTabMotion, movesForward())
                else -> NavigationTransitions.sharedAxisEnter(forward = false)
            }
        },
        popExitTransition = {
            val tab = tabSwitch.forward
            when {
                tab != null -> tabExitFor(verticalTabMotion, tab)
                isPeerSwitch() -> tabExitFor(verticalTabMotion, movesForward())
                else -> NavigationTransitions.sharedAxisExit(forward = false)
            }
        }
    ) {
        composable<Route.Onboarding> {
            OnboardingScreen(
                onOpenProxy = { navController.navigateOnce(Route.Proxy) },
                onFinished = {
                    navController.navigateOnce(Route.Home) {
                        popUpTo(Route.Onboarding) { inclusive = true }
                    }
                }
            )
        }
        composable<Route.Home> {
            UnderBottomBar {
                HomeScreen(
                    onOpenFile = { id, sequence ->
                        navController.navigateOnce(sequence.routeFor(id))
                    },
                    onOpenFolder = { navController.navigateOnce(Route.Files(it)) },
                    onOpenTransfers = { navController.navigateOnce(Route.Transfers) },
                    onOpenTrash = { navController.navigateOnce(Route.Trash) },
                    onOpenChannels = { navController.navigateOnce(Route.Channels) },
                    onOpenCollection = { navController.navigateOnce(Route.Collection(it.name)) },
                    onOpenAllFiles = {
                        navigateTopLevel(
                            navController,
                            tabSwitch,
                            TopLevelDestination.HOME.ordinal,
                            TopLevelDestination.FILES
                        )
                    },
                    onOpenCategory = { navController.navigateOnce(Route.Search(it.name)) },
                    onOpenBackupSettings = {
                        navController.navigateOnce(
                            Route.SettingsSection(SettingsSectionType.BACKUP.name)
                        )
                    },
                    onOpenSecuritySettings = {
                        navController.navigateOnce(
                            Route.SettingsSection(SettingsSectionType.SECURITY.name)
                        )
                    }
                )
            }
        }
        composable<Route.Files> { entry ->
            val filesRoute = entry.toRoute<Route.Files>()
            HiddenGate(navController, filesRoute.hidden, folderId = filesRoute.folderId) {
                UnderBottomBar {
                    val isRoot = filesRoute.folderId == null
                    FilesScreen(
                        focusFileId = filesRoute.focusFileId,
                        onOpenFolder = { navController.navigateOnce(Route.Files(it, hidden = filesRoute.hidden)) },
                        onOpenCrumb = { folderId ->
                            val route = Route.Files(folderId, hidden = folderId != null && filesRoute.hidden)
                            if (!navController.popBackStack(route, inclusive = false)) {
                                navController.navigateOnce(route)
                            }
                        },
                        onOpenFile = { id, sequence ->
                            navController.navigateOnce(sequence.copy(hiddenOnly = filesRoute.hidden).routeFor(id))
                        },
                        onOpenSearch = { navController.navigateOnce(Route.Search()) },
                        onNewNote = { folderId ->
                            navController.navigateOnce(Route.NoteEditor(folderId = folderId))
                        },
                        onEditNote = { fileId, title ->
                            navController.navigateOnce(
                                Route.NoteEditor(fileId = fileId, title = title)
                            )
                        },
                        onBack = if (isRoot) null else ({ navController.popBackStackOnce() }),
                        onReplaceFolder = { survivorId ->
                            navController.navigate(Route.Files(survivorId, hidden = filesRoute.hidden)) {
                                popUpTo(filesRoute) { inclusive = true }
                            }
                        }
                    )
                }
            }
        }
        composable<Route.Gallery> {
            UnderBottomBar {
                val unfiledAlbumName = stringResource(Res.string.album_not_in_folder)
                GalleryScreen(
                    onOpenFile = { id, sequence ->
                        navController.navigateOnce(sequence.routeFor(id))
                    },
                    onOpenAlbum = { album ->
                        navController.navigateOnce(
                            Route.GalleryAlbum(album.folderId, album.name ?: unfiledAlbumName)
                        )
                    },
                    onOpenFolder = { folderId, fileId ->
                        navController.navigateOnce(Route.Files(folderId, fileId))
                    }
                )
            }
        }
        composable<Route.GalleryAlbum> { entry ->
            HiddenGate(navController, false, folderId = entry.toRoute<Route.GalleryAlbum>().folderId) {
                UnderBottomBar {
                    GalleryScreen(
                        onOpenFile = { id, sequence ->
                            navController.navigateOnce(sequence.routeFor(id))
                        },
                        onOpenFolder = { folderId, fileId ->
                            navController.navigateOnce(Route.Files(folderId, fileId))
                        },
                        onBack = { navController.popBackStackOnce() }
                    )
                }
            }
        }
        composable<Route.Preview>(
            enterTransition = { NavigationTransitions.previewEnter() },
            exitTransition = { NavigationTransitions.fadeThroughExit() },
            popEnterTransition = { NavigationTransitions.fadeThroughEnter() },
            popExitTransition = { NavigationTransitions.previewExit() }
        ) { entry ->
            val preview = entry.toRoute<Route.Preview>()
            val parent = preview.folderId.takeIf {
                preview.hiddenOnly && preview.filterByFolder && preview.categories == null
            }
            HiddenGate(navController, preview.hiddenOnly, folderId = parent) {
                LocalPlatformScreens.current.Preview(
                    onBack = { navController.popBackStackOnce() },
                    onEditNote = { fileId, title ->
                        navController.navigateOnce(
                            Route.NoteEditor(fileId = fileId, title = title)
                        )
                    }
                )
            }
        }
        composable<Route.Transfers> {
            TransfersScreen(onBack = { navController.popBackStackOnce() })
        }
        composable<Route.Search> {
            SearchScreen(
                onBack = { navController.popBackStackOnce() },
                onOpenFile = { id, sequence ->
                    navController.navigateOnce(sequence.routeFor(id))
                },
                onOpenFolder = { folderId, fileId ->
                    navController.navigateOnce(Route.Files(folderId, fileId))
                }
            )
        }
        composable<Route.Collection> { entry ->
            val hidden = entry.toRoute<Route.Collection>().type == CollectionType.HIDDEN.name
            HiddenGate(navController, hidden) {
                CollectionScreen(
                    onBack = { navController.popBackStackOnce() },
                    onOpenFile = { id, sequence ->
                        navController.navigateOnce(sequence.routeFor(id))
                    },
                    onOpenFolder = { navController.navigateOnce(Route.Files(it, hidden = hidden)) }
                )
            }
        }
        composable<Route.NoteEditor> { entry ->
            val note = entry.toRoute<Route.NoteEditor>()
            HiddenGate(navController, null, note.folderId, note.fileId) {
                NoteEditorScreen(onBack = { navController.popBackStackOnce() })
            }
        }
        composable<Route.Channels> {
            ChannelsScreen(onBack = { navController.popBackStackOnce() })
        }
        composable<Route.Trash> {
            TrashScreen(onBack = { navController.popBackStackOnce() })
        }
        composable<Route.Settings> {
            UnderBottomBar {
                SettingsScreen(
                    onBack = null,
                    onOpenSection = { section ->
                        navController.navigateOnce(Route.SettingsSection(section.name))
                    }
                )
            }
        }
        composable<Route.SettingsSection> { entry ->
            val route = entry.toRoute<Route.SettingsSection>()
            val section = SettingsSectionType.entries
                .firstOrNull { it.name == route.section }
                ?: SettingsSectionType.ACCOUNT
            SettingsSectionScreen(
                section = section,
                onOpenChannels = { navController.navigateOnce(Route.Channels) },
                onBack = { navController.popBackStackOnce() },
                onOpenExclusions = { navController.navigateOnce(Route.Exclusions) },
                onOpenProxy = { navController.navigateOnce(Route.Proxy) },
                onLoggedOut = {
                    navController.navigateOnce(Route.Onboarding) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable<Route.Exclusions> {
            ExclusionsScreen(onBack = { navController.popBackStackOnce() })
        }
        composable<Route.Proxy> {
            ProxyScreen(onBack = { navController.popBackStackOnce() })
        }
    }
}

/** Do not compose a protected screen (or start its viewer) until access is known. */
@Composable
private fun HiddenGate(
    navController: NavHostController,
    hidden: Boolean?,
    folderId: String? = null,
    fileId: String? = null,
    content: @Composable () -> Unit
) {
    val protected = if (folderId != null || fileId != null) {
        val files: FileRepository = koinInject()
        val location by remember(folderId, fileId) {
            files.observeHiddenLocation(folderId, fileId)
        }.collectAsState(initial = null)
        val current = location ?: return
        if (hidden != null && current != hidden) {
            LaunchedEffect(Unit) { navController.popBackStackOnce() }
            return
        }
        current
    } else hidden == true

    if (!protected) {
        content()
        return
    }

    val manager: HiddenPinManager = koinInject()
    HiddenPinGate(manager, onDismiss = { navController.popBackStackOnce() }, content)
}

@Composable
internal fun HiddenPinGate(
    manager: HiddenPinManager,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val open by manager.open.collectAsState(initial = null)
    when (open) {
        null -> return
        true -> content()
        false -> {
            val lifecycle = LocalLifecycleOwner.current.lifecycle
            val state by lifecycle.currentStateFlow.collectAsState()
            if (state != Lifecycle.State.RESUMED) return
            val scope = rememberCoroutineScope()
            var wrong by remember { mutableStateOf(false) }
            var working by remember { mutableStateOf(false) }
            HiddenPinUnlockDialog(
                title = stringResource(Res.string.settings_hidden_pin_enter),
                confirmLabel = stringResource(Res.string.settings_hidden_pin_unlock),
                wrongPin = wrong,
                working = working,
                onPinChange = { wrong = false },
                onConfirm = { pin ->
                    working = true
                    scope.launch {
                        try {
                            wrong = !manager.unlock(pin.toCharArray())
                        } finally {
                            working = false
                        }
                    }
                },
                onDismiss = onDismiss
            )
        }
    }
}

private fun tabEnterFor(vertical: Boolean, forward: Boolean) =
    if (vertical) NavigationTransitions.tabEnterVertical(forward)
    else NavigationTransitions.tabEnter(forward)

private fun tabExitFor(vertical: Boolean, forward: Boolean) =
    if (vertical) NavigationTransitions.tabExitVertical(forward)
    else NavigationTransitions.tabExit(forward)

/** Read per screen, so an outgoing screen's padding stays steady while it animates away. */
@Composable
private fun UnderBottomBar(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalBottomBarInset provides LocalBottomBarHeight.current,
        content = content
    )
}
