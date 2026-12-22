package com.novaguard.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.novaguard.presentation.applimits.AppLimitsScreen
import com.novaguard.presentation.applimits.AppLimitsViewModel
import com.novaguard.presentation.dashboard.DashboardScreen
import com.novaguard.presentation.dashboard.DashboardViewModel
import com.novaguard.presentation.interaction.InteractionScreen
import com.novaguard.presentation.interaction.InteractionViewModel
import com.novaguard.presentation.notifications.NotificationsScreen
import com.novaguard.presentation.notifications.NotificationsViewModel
import com.novaguard.presentation.pairing.PairingScreen
import com.novaguard.presentation.pairing.PairingViewModel
import com.novaguard.presentation.settings.SettingsScreen
import com.novaguard.presentation.settings.SettingsViewModel
import com.novaguard.ui.theme.NovaColors
import com.novaguard.ui.theme.NovaGradients

@Composable
fun NovaGuardRoot(factory: ViewModelProvider.Factory) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val shellViewModel: ShellViewModel = viewModel(factory = factory)
    val unread by shellViewModel.unreadCount.collectAsStateWithLifecycle()

    val showBottomBar = TopLevelDestination.entries.any { it.route == currentRoute }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaGradients.background)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(containerColor = NovaColors.Navy800) {
                        TopLevelDestination.entries.forEach { destination ->
                            NavigationBarItem(
                                selected = currentRoute == destination.route,
                                onClick = {
                                    navController.navigate(destination.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    if (destination == TopLevelDestination.NOTIFICATIONS && unread > 0) {
                                        BadgedBox(badge = { Badge { Text(if (unread > 99) "99+" else unread.toString()) } }) {
                                            Icon(destination.icon, contentDescription = destination.label)
                                        }
                                    } else {
                                        Icon(destination.icon, contentDescription = destination.label)
                                    }
                                },
                                label = { Text(destination.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NovaColors.Cyan,
                                    selectedTextColor = NovaColors.Cyan,
                                    unselectedIconColor = NovaColors.TextSecondary,
                                    unselectedTextColor = NovaColors.TextSecondary,
                                    indicatorColor = NovaColors.SurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = TopLevelDestination.DASHBOARD.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(TopLevelDestination.DASHBOARD.route) {
                    val vm: DashboardViewModel = viewModel(factory = factory)
                    DashboardScreen(
                        viewModel = vm,
                        onConnectChild = { navController.navigate(Routes.PAIRING) },
                        onOpenAppLimits = { navController.navigate(TopLevelDestination.APP_LIMITS.route) },
                        onOpenNotifications = { navController.navigate(TopLevelDestination.NOTIFICATIONS.route) }
                    )
                }
                composable(TopLevelDestination.APP_LIMITS.route) {
                    val vm: AppLimitsViewModel = viewModel(factory = factory)
                    AppLimitsScreen(vm)
                }
                composable(TopLevelDestination.NOTIFICATIONS.route) {
                    val vm: NotificationsViewModel = viewModel(factory = factory)
                    NotificationsScreen(vm)
                }
                composable(TopLevelDestination.INTERACTION.route) {
                    val vm: InteractionViewModel = viewModel(factory = factory)
                    InteractionScreen(vm)
                }
                composable(TopLevelDestination.SETTINGS.route) {
                    val vm: SettingsViewModel = viewModel(factory = factory)
                    SettingsScreen(vm)
                }
                composable(Routes.PAIRING) {
                    val vm: PairingViewModel = viewModel(factory = factory)
                    PairingScreen(viewModel = vm, onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
