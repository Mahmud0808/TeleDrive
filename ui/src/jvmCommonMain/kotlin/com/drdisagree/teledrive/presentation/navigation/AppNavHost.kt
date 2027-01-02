package com.drdisagree.teledrive.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import org.jetbrains.compose.resources.stringResource
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.album_not_in_folder
import com.drdisagree.teledrive.resources.collection_favorites_title
import com.drdisagree.teledrive.presentation.channels.ChannelsScreen
import com.drdisagree.teledrive.presentation.collection.CollectionScreen
import com.drdisagree.teledrive.presentation.files.FilesScreen
import com.drdisagree.teledrive.presentation.gallery.GalleryScreen
import com.drdisagree.teledrive.presentation.home.HomeScreen
import com.drdisagree.teledrive.presentation.navigateTopLevel
import com.drdisagree.teledrive.presentation.platform.LocalPlatformScreens
import com.drdisagree.teledrive.presentation.navigation.NavigationTransitions.isPeerSwitch
import com.drdisagree.teledrive.presentation.navigation.NavigationTransitions.isPreview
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
import com.drdisagree.teledrive.presentation.navigation.components.UnderBottomBar
import com.drdisagree.teledrive.presentation.applock.HiddenGate
import com.drdisagree.teledrive.presentation.sharing.DriveSharingScreen

@Composable
fun AppNavHost(
    navController: NavHostController,
    startDestination: Route,
    tabSwitch: TabSwitch,
    modifier: Modifier = Modifier,
    verticalTabMotion: Boolean = false
) {
    val currentEntry by navController.currentBackStackEntryAsState()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    LaunchedEffect(currentEntry) { tabSwitch.end() }

    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        val tab = tabSwitch.forward

        when {
            tab != null -> tabEnterFor(verticalTabMotion, tab, rtl)
            isPeerSwitch() -> tabEnterFor(verticalTabMotion, movesForward(), rtl)
            else -> NavigationTransitions.sharedAxisEnter(forward = false, rtl = rtl)
        }
    }

    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        val tab = tabSwitch.forward

        when {
            tab != null -> tabExitFor(verticalTabMotion, tab, rtl)
            isPeerSwitch() -> tabExitFor(verticalTabMotion, movesForward(), rtl)
            else -> NavigationTransitions.sharedAxisExit(forward = false, rtl = rtl)
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = {
            val tab = tabSwitch.forward

            when {
                tab != null -> tabEnterFor(verticalTabMotion, tab, rtl)
                isPeerSwitch() -> tabEnterFor(verticalTabMotion, movesForward(), rtl)
                else -> NavigationTransitions.sharedAxisEnter(forward = true, rtl = rtl)
            }
        },
        exitTransition = {
            val tab = tabSwitch.forward

            when {
                tab != null -> tabExitFor(verticalTabMotion, tab, rtl)
                isPeerSwitch() -> tabExitFor(verticalTabMotion, movesForward(), rtl)
                else -> NavigationTransitions.sharedAxisExit(forward = true, rtl = rtl)
            }
        },
        popEnterTransition = popEnter,
        popExitTransition = popExit,
        predictivePopEnterTransition = {
            if (targetState.isPreview()) NavigationTransitions.fadeThroughEnter() else popEnter()
        },
        predictivePopExitTransition = {
            if (initialState.isPreview()) NavigationTransitions.previewExit() else popExit()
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
            HiddenGate(isHidden = { entry.toRoute<Route.Files>().folderId != null && navController.isInsideHidden() }) {
                UnderBottomBar {
                    val filesRoute = entry.toRoute<Route.Files>()
                    val isRoot = filesRoute.folderId == null

                    FilesScreen(
                        focusFileId = filesRoute.focusFileId,
                        onOpenFolder = { navController.navigateOnce(Route.Files(it)) },
                        onOpenCrumb = { folderId ->
                            val route = Route.Files(folderId)
                            if (!navController.popBackStack(route, inclusive = false)) {
                                navController.navigateOnce(route)
                            }
                        },
                        onOpenFile = { id, sequence ->
                            navController.navigateOnce(sequence.routeFor(id))
                        },
                        onOpenSearch = { folderId -> navController.navigateOnce(Route.Search(folderId = folderId)) },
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
                            navController.navigate(Route.Files(survivorId)) {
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
                val favoritesAlbumName = stringResource(Res.string.collection_favorites_title)

                GalleryScreen(
                    onOpenFile = { id, sequence ->
                        navController.navigateOnce(sequence.routeFor(id))
                    },
                    onOpenAlbum = { album ->
                        navController.navigateOnce(
                            Route.GalleryAlbum(
                                folderId = album.folderId,
                                title = if (album.favorites) favoritesAlbumName else album.name ?: unfiledAlbumName,
                                favorites = album.favorites
                            )
                        )
                    },
                    onOpenFolder = { folderId, fileId ->
                        navController.navigateOnce(Route.Files(folderId, fileId))
                    }
                )
            }
        }

        composable<Route.GalleryAlbum> {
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

        composable<Route.Preview>(
            enterTransition = { NavigationTransitions.previewEnter() },
            exitTransition = { NavigationTransitions.fadeThroughExit() },
            popEnterTransition = { NavigationTransitions.fadeThroughEnter() },
            popExitTransition = { NavigationTransitions.previewExit() }
        ) {
            HiddenGate(isHidden = navController::isInsideHidden) {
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
            HiddenGate(isHidden = navController::isInsideHidden) {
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
        }

        composable<Route.Collection> {
            HiddenGate(isHidden = navController::isInsideHidden) {
                CollectionScreen(
                    onBack = { navController.popBackStackOnce() },
                    onOpenFile = { id, sequence ->
                        navController.navigateOnce(sequence.routeFor(id))
                    },
                    onOpenFolder = { navController.navigateOnce(Route.Files(it)) }
                )
            }
        }

        composable<Route.NoteEditor> { entry ->
            HiddenGate(isHidden = { entry.toRoute<Route.NoteEditor>().isStored && navController.isInsideHidden() }) {
                NoteEditorScreen(onBack = { navController.popBackStackOnce() })
            }
        }

        composable<Route.Channels> {
            ChannelsScreen(
                onBack = { navController.popBackStackOnce() },
                onShareDrive = { navController.navigateOnce(Route.DriveSharing(it)) }
            )
        }

        composable<Route.DriveSharing> {
            DriveSharingScreen(onBack = { navController.popBackStackOnce() })
        }

        composable<Route.Trash> {
            TrashScreen(onBack = { navController.popBackStackOnce() })
        }

        composable<Route.Settings> {
            UnderBottomBar {
                SettingsScreen(
                    onBack = null,
                    onOpenSection = { section, target ->
                        navController.navigateOnce(Route.SettingsSection(section.name, target))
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
                target = route.target,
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

private fun tabEnterFor(vertical: Boolean, forward: Boolean, rtl: Boolean) =
    if (vertical) NavigationTransitions.tabEnterVertical(forward)
    else NavigationTransitions.tabEnter(forward, rtl)

private fun tabExitFor(vertical: Boolean, forward: Boolean, rtl: Boolean) =
    if (vertical) NavigationTransitions.tabExitVertical(forward)
    else NavigationTransitions.tabExit(forward, rtl)
