package com.stagepass.driver.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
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
import com.stagepass.driver.ui.auth.DriverAuthViewModel
import com.stagepass.driver.ui.auth.DriverOtpScreen
import com.stagepass.driver.ui.auth.DriverPhoneEntryScreen
import com.stagepass.driver.ui.auth.DriverSplashScreen
import com.stagepass.driver.ui.earnings.EarningsScreen
import com.stagepass.driver.ui.history.DriverTripHistoryScreen
import com.stagepass.driver.ui.home.DriverHomeScreen
import com.stagepass.driver.ui.profile.DriverProfileScreen

sealed class DriverScreen(val route: String) {
    object Splash : DriverScreen("splash")
    object PhoneEntry : DriverScreen("phone_entry")
    object Otp : DriverScreen("otp/{verificationId}") {
        fun createRoute(v: String) = "otp/$v"
    }
    object Home : DriverScreen("home")
    object Earnings : DriverScreen("earnings")
    object History : DriverScreen("history")
    object Profile : DriverScreen("profile")
}

@Composable
fun DriverNavGraph() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in listOf(
        DriverScreen.Home.route, DriverScreen.Earnings.route,
        DriverScreen.History.route, DriverScreen.Profile.route
    )

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    val currentDestination = navBackStackEntry?.destination
                    listOf(
                        Triple(DriverScreen.Home, Icons.Filled.Home, "Home"),
                        Triple(DriverScreen.Earnings, Icons.Filled.AttachMoney, "Earnings"),
                        Triple(DriverScreen.History, Icons.Filled.History, "Trips"),
                        Triple(DriverScreen.Profile, Icons.Filled.Person, "Profile")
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
            startDestination = DriverScreen.Splash.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(DriverScreen.Splash.route) {
                DriverSplashScreen(
                    onNavigateToHome = {
                        navController.navigate(DriverScreen.Home.route) {
                            popUpTo(DriverScreen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToAuth = {
                        navController.navigate(DriverScreen.PhoneEntry.route) {
                            popUpTo(DriverScreen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(DriverScreen.PhoneEntry.route) {
                DriverPhoneEntryScreen(
                    onOtpSent = { verificationId ->
                        navController.navigate(DriverScreen.Otp.createRoute(verificationId))
                    }
                )
            }
            composable(DriverScreen.Otp.route) { backStackEntry ->
                DriverOtpScreen(
                    verificationId = backStackEntry.arguments?.getString("verificationId") ?: "",
                    onSuccess = {
                        navController.navigate(DriverScreen.Home.route) {
                            popUpTo(DriverScreen.PhoneEntry.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(DriverScreen.Home.route) { DriverHomeScreen() }
            composable(DriverScreen.Earnings.route) { EarningsScreen() }
            composable(DriverScreen.History.route) { DriverTripHistoryScreen() }
            composable(DriverScreen.Profile.route) {
                DriverProfileScreen(
                    onSignOut = {
                        navController.navigate(DriverScreen.PhoneEntry.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
