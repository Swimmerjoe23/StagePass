package com.stagepass.admin.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.stagepass.admin.ui.analytics.AnalyticsScreen
import com.stagepass.admin.ui.auth.AdminLoginScreen
import com.stagepass.admin.ui.auth.AdminSplashScreen
import com.stagepass.admin.ui.dashboard.DashboardScreen
import com.stagepass.admin.ui.drivers.DriversScreen
import com.stagepass.admin.ui.livemap.LiveMapScreen
import com.stagepass.admin.ui.routes.RoutesScreen

sealed class AdminScreen(val route: String) {
    object Splash : AdminScreen("splash")
    object Login : AdminScreen("login")
    object Dashboard : AdminScreen("dashboard")
    object LiveMap : AdminScreen("live_map")
    object Routes : AdminScreen("routes")
    object Drivers : AdminScreen("drivers")
    object Analytics : AdminScreen("analytics")
}

@Composable
fun AdminNavGraph() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val mainRoutes = listOf(
        AdminScreen.Dashboard.route, AdminScreen.LiveMap.route,
        AdminScreen.Routes.route, AdminScreen.Drivers.route, AdminScreen.Analytics.route
    )
    val showBottomBar = currentRoute in mainRoutes

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    val currentDestination = navBackStackEntry?.destination
                    listOf(
                        Triple(AdminScreen.Dashboard, Icons.Filled.Dashboard, "Dashboard"),
                        Triple(AdminScreen.LiveMap, Icons.Filled.Map, "Live Map"),
                        Triple(AdminScreen.Routes, Icons.Filled.Route, "Routes"),
                        Triple(AdminScreen.Drivers, Icons.Filled.DirectionsBus, "Drivers"),
                        Triple(AdminScreen.Analytics, Icons.Filled.Analytics, "Analytics")
                    ).forEach { (screen, icon, label) ->
                        NavigationBarItem(
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AdminScreen.Splash.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AdminScreen.Splash.route) {
                AdminSplashScreen(
                    onNavigateToDashboard = {
                        navController.navigate(AdminScreen.Dashboard.route) {
                            popUpTo(AdminScreen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        navController.navigate(AdminScreen.Login.route) {
                            popUpTo(AdminScreen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(AdminScreen.Login.route) {
                AdminLoginScreen(
                    onLoginSuccess = {
                        navController.navigate(AdminScreen.Dashboard.route) {
                            popUpTo(AdminScreen.Login.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(AdminScreen.Dashboard.route) { DashboardScreen() }
            composable(AdminScreen.LiveMap.route) { LiveMapScreen() }
            composable(AdminScreen.Routes.route) { RoutesScreen() }
            composable(AdminScreen.Drivers.route) { DriversScreen() }
            composable(AdminScreen.Analytics.route) { AnalyticsScreen() }
        }
    }
}
