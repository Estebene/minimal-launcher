package com.este.launcher.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.este.launcher.data.AppEntry
import com.este.launcher.ui.theme.LocalLauncherColors
import com.este.launcher.ui.theme.MinimalLauncherTheme

@Composable
fun LauncherApp(viewModel: LauncherViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var actionMenuApp by remember { mutableStateOf<Pair<AppEntry, Boolean>?>(null) }
    var renamingApp by remember { mutableStateOf<AppEntry?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    // Home screen intercepts Back so pressing Back never exits the launcher;
    // Drawer & Settings navigate smoothly back to Home.
    BackHandler(enabled = true) {
        if (state.destination != LauncherDestination.HOME) {
            viewModel.openHome()
        }
    }

    MinimalLauncherTheme(themeMode = state.settings.themeMode) {
        val colors = LocalLauncherColors.current

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            AnimatedContent(
                targetState = state.destination,
                transitionSpec = {
                    when {
                        targetState == LauncherDestination.DRAWER && initialState == LauncherDestination.HOME -> {
                            (slideInVertically { it / 5 } + fadeIn()) togetherWith fadeOut()
                        }
                        targetState == LauncherDestination.HOME && initialState == LauncherDestination.DRAWER -> {
                            fadeIn() togetherWith (slideOutVertically { it / 5 } + fadeOut())
                        }
                        else -> fadeIn() togetherWith fadeOut()
                    }
                },
                label = "launcher_navigation",
            ) { destination ->
                when (destination) {
                    LauncherDestination.HOME -> {
                        HomeScreen(
                            favorites = state.favoriteApps,
                            settings = state.settings,
                            onAppClick = viewModel::launchApp,
                            onAppLongClick = { app -> actionMenuApp = app to true },
                            onOpenDrawer = viewModel::openDrawer,
                            onOpenSettings = viewModel::openSettings,
                            onClockClick = viewModel::openClockApp,
                            onDateClick = viewModel::openCalendarApp,
                        )
                    }

                    LauncherDestination.DRAWER -> {
                        AppDrawerScreen(
                            apps = state.drawerApps,
                            searchQuery = state.searchQuery,
                            settings = state.settings,
                            onSearchQueryChange = viewModel::onSearchQueryChanged,
                            onSubmitSearch = viewModel::launchTopSearchMatch,
                            onAppClick = viewModel::launchApp,
                            onAppLongClick = { app -> actionMenuApp = app to false },
                            onCloseDrawer = viewModel::openHome,
                            onOpenSettings = viewModel::openSettings,
                        )
                    }

                    LauncherDestination.SETTINGS -> {
                        SettingsScreen(
                            settings = state.settings,
                            hiddenApps = state.hiddenApps,
                            renamedApps = state.renamedApps,
                            onBack = viewModel::openHome,
                            onOpenDefaultHomeSettings = viewModel::openDefaultHomeSettings,
                            onThemeModeChange = viewModel::setThemeMode,
                            onAlignmentChange = viewModel::setHomeAlignment,
                            onTextSizeChange = viewModel::setTextSize,
                            onShowClockChange = viewModel::setShowClockAndDate,
                            onUse24HourChange = viewModel::setUse24HourClock,
                            onAutoOpenKeyboardChange = viewModel::setAutoOpenKeyboard,
                            onAutoLaunchChange = viewModel::setAutoLaunchSingleMatch,
                            onLaunchHiddenApp = viewModel::launchApp,
                            onUnhideApp = { app -> viewModel.setAppHidden(app, hidden = false) },
                            onRenameAppClick = { app -> renamingApp = app },
                            onResetAppName = { app -> viewModel.renameApp(app, null) },
                        )
                    }
                }
            }

            actionMenuApp?.let { (app, isFromHome) ->
                val favIndex = state.favoriteApps.indexOfFirst { it.id == app.id }
                AppActionsDialog(
                    app = app,
                    isFromHomeFavorites = isFromHome,
                    canMoveUp = favIndex > 0,
                    canMoveDown = favIndex in 0 until state.favoriteApps.lastIndex,
                    onDismiss = { actionMenuApp = null },
                    onToggleFavorite = { viewModel.toggleFavorite(app) },
                    onMoveUp = { viewModel.moveFavoriteUp(app) },
                    onMoveDown = { viewModel.moveFavoriteDown(app) },
                    onRenameClick = { renamingApp = app },
                    onToggleHidden = { viewModel.setAppHidden(app, hidden = !app.isHidden) },
                    onAppInfo = { viewModel.openAppInfo(app) },
                    onUninstall = { viewModel.requestUninstall(app) },
                )
            }

            renamingApp?.let { app ->
                RenameAppDialog(
                    app = app,
                    onDismiss = { renamingApp = null },
                    onConfirm = { newName -> viewModel.renameApp(app, newName) },
                )
            }
        }
    }
}
