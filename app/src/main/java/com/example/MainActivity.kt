package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.AdminModeStatusBanner
import com.example.ui.components.FloatingNavTab
import com.example.ui.components.SwissFloatingBottomBar
import com.example.ui.screens.AdminPinDialog
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.DiaryScreen
import com.example.ui.screens.GradesScreen
import com.example.ui.screens.PortalScreen
import com.example.ui.screens.PortalWebViewScreen
import com.example.ui.theme.DnevnikLoTheme
import com.example.ui.viewmodel.DiaryUiState
import com.example.ui.viewmodel.DiaryViewModel

private object Routes {
    const val DIARY = "diary"
    const val GRADES = "grades"
    const val PORTAL = "portal"
    const val ADMIN = "admin"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: DiaryViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            val useDarkTheme = when (state.darkThemeMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }

            DnevnikLoTheme(
                darkTheme = useDarkTheme,
                dynamicColor = state.useDynamicColor
            ) {
                DnevnikLoApp(
                    viewModel = viewModel,
                    state = state
                )
            }
        }
    }
}

@Composable
private fun DnevnikLoApp(
    viewModel: DiaryViewModel,
    state: DiaryUiState
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.DIARY

    LaunchedEffect(state.syncStatusMessage) {
        val msg = state.syncStatusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissStatusMessage()
        }
    }

    LaunchedEffect(state.isAdminMode, currentRoute) {
        if (!state.isAdminMode && currentRoute == Routes.ADMIN) {
            navController.navigate(Routes.DIARY) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val navItems = remember(state.isAdminMode) {
        buildList {
            add(
                FloatingNavTab(
                    route = Routes.DIARY,
                    label = "Дневник",
                    selectedIcon = Icons.Rounded.CalendarToday,
                    unselectedIcon = Icons.Outlined.CalendarToday,
                    testTag = "nav_diary"
                )
            )
            add(
                FloatingNavTab(
                    route = Routes.GRADES,
                    label = "Оценки",
                    selectedIcon = Icons.Rounded.Assessment,
                    unselectedIcon = Icons.Outlined.Assessment,
                    testTag = "nav_grades"
                )
            )
            add(
                FloatingNavTab(
                    route = Routes.PORTAL,
                    label = "Портал",
                    selectedIcon = Icons.Rounded.CloudQueue,
                    unselectedIcon = Icons.Outlined.CloudQueue,
                    testTag = "nav_portal"
                )
            )
            if (state.isAdminMode) {
                add(
                    FloatingNavTab(
                        route = Routes.ADMIN,
                        label = "Проверка",
                        selectedIcon = Icons.Rounded.AdminPanelSettings,
                        unselectedIcon = Icons.Outlined.AdminPanelSettings,
                        testTag = "nav_admin"
                    )
                )
            }
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (state.showPortalWebView) {
        PortalWebViewScreen(
            baseUrl = state.portalBaseUrl,
            onSnapshotCaptured = viewModel::onWebViewSnapshotCaptured,
            onClose = viewModel::closePortalLogin
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (!useRail) 88.dp else 12.dp)
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                modifier = Modifier.fillMaxHeight(),
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                navItems.forEach { item ->
                                    val selected = currentRoute == item.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(item.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = { Text(item.label) },
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            AdminModeStatusBanner(
                                visible = state.isAdminMode,
                                isFixtureActive = state.isUsingVerificationFixture,
                                onOpenAdminTab = { navigateToTab(Routes.ADMIN) },
                                onExitAdmin = viewModel::exitAdminMode
                            )

                            Box(modifier = Modifier.weight(1f)) {
                                NavHost(
                                    navController = navController,
                                    startDestination = Routes.DIARY,
                                    enterTransition = {
                                        fadeIn(animationSpec = tween(230)) +
                                            scaleIn(
                                                initialScale = 0.97f,
                                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                                            ) +
                                            slideInVertically(
                                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                                                initialOffsetY = { it / 28 }
                                            )
                                    },
                                    exitTransition = {
                                        fadeOut(animationSpec = tween(160))
                                    }
                                ) {
                                    composable(Routes.DIARY) {
                                        DiaryScreen(
                                            state = state,
                                            onSelectDay = viewModel::selectDay,
                                            onToggleHomework = viewModel::toggleHomework,
                                            onSyncNow = viewModel::syncWithPortal,
                                            onOpenPortalLogin = viewModel::openPortalLogin,
                                            onOpenAdminPin = viewModel::openAdminPinDialog
                                        )
                                    }
                                    composable(Routes.GRADES) {
                                        GradesScreen(
                                            state = state,
                                            onSelectTerm = viewModel::selectTerm,
                                            onSyncNow = viewModel::syncWithPortal,
                                            onOpenPortalLogin = viewModel::openPortalLogin
                                        )
                                    }
                                    composable(Routes.PORTAL) {
                                        PortalScreen(
                                            state = state,
                                            onOpenPortalLogin = viewModel::openPortalLogin,
                                            onSyncNow = viewModel::syncWithPortal,
                                            onPingPortal = viewModel::pingPortalNow,
                                            onClearCache = viewModel::clearSessionAndCache,
                                            onToggleDynamicColor = viewModel::setUseDynamicColor,
                                            onSelectDarkThemeMode = viewModel::setDarkThemeMode,
                                            onOpenAdminMode = viewModel::openAdminPinDialog,
                                            onExitAdminMode = viewModel::exitAdminMode
                                        )
                                    }
                                    composable(Routes.ADMIN) {
                                        AdminScreen(
                                            state = state,
                                            onPingPortal = viewModel::pingPortalNow,
                                            onProbeEndpoint = viewModel::probeCustomEndpoint,
                                            onLoadVerificationFixture = viewModel::loadVerificationFixture,
                                            onClearVerificationFixtures = viewModel::clearVerificationFixtures,
                                            onClearAllCache = viewModel::clearSessionAndCache,
                                            onClearLogs = viewModel::clearHttpLogs,
                                            onSelectLog = viewModel::selectHttpLog,
                                            onUpdatePortalBaseUrl = viewModel::updatePortalBaseUrl,
                                            onUpdateAdminPin = viewModel::updateAdminPin,
                                            onExitAdminMode = viewModel::exitAdminMode
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!useRail) {
                        SwissFloatingBottomBar(
                            items = navItems,
                            currentRoute = currentRoute,
                            onSelect = ::navigateToTab,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }

    if (state.showAdminPinDialog) {
        AdminPinDialog(
            errorText = state.adminPinError,
            onDismiss = viewModel::dismissAdminPinDialog,
            onSubmitPin = viewModel::submitAdminPin
        )
    }
}
