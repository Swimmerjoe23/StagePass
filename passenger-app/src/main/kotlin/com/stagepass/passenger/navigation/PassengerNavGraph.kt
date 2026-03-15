package com.stagepass.passenger.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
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
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.stagepass.passenger.ui.auth.OtpScreen
import com.stagepass.passenger.ui.auth.PhoneEntryScreen
import com.stagepass.passenger.ui.auth.SplashScreen
import com.stagepass.passenger.ui.booking.BookingConfirmScreen
import com.stagepass.passenger.ui.history.TripHistoryScreen
import com.stagepass.passenger.ui.home.HomeScreen
import com.stagepass.passenger.ui.payment.PaymentScreen
import com.stagepass.passenger.ui.profile.ProfileScreen
import com.stagepass.passenger.ui.tracking.LiveTrackingScreen

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object PhoneEntry : Screen("phone_entry")
    object Otp : Screen("otp/{verificationId}") {
        fun createRoute(verificationId: String) = "otp/$verificationId"
    }
    object Home : Screen("home")
    object BookingConfirm : Screen("booking_confirm/{matatuId}") {
        fun createRoute(matatuId: String) = "booking_confirm/$matatuId"
    }
    object Payment : Screen("payment/{bookingId}") {
        fun createRoute(bookingId: String) = "payment/$bookingId"
    }
    object LiveTracking : Screen("live_tracking/{bookingId}") {
        fun createRoute(bookingId: String) = "live_tracking/$bookingId"
    }
    object TripHistory : Screen("trip_history")
    object Profile : Screen("profile")
}

private val bottomNavScreens = listOf(Screen.Home, Screen.TripHistory, Screen.Profile)

@Composable
fun PassengerNavGraph() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in listOf(
        Screen.Home.route, Screen.TripHistory.route, Screen.Profile.route
    )

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    val currentDestination = navBackStackEntry?.destination
                    listOf(
                        Triple(Screen.Home, Icons.Filled.Home, "Home"),
                        Triple(Screen.TripHistory, Icons.Filled.History, "Trips"),
                        Triple(Screen.Profile, Icons.Filled.Person, "Profile")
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
            startDestination = Screen.Splash.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Splash.route) {
                SplashScreen(
                    onNavigateToHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToAuth = {
                        navController.navigate(Screen.PhoneEntry.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.PhoneEntry.route) {
                PhoneEntryScreen(
                    onOtpSent = { verificationId ->
                        navController.navigate(Screen.Otp.createRoute(verificationId))
                    }
                )
            }
            composable(
                route = Screen.Otp.route,
                arguments = listOf(navArgument("verificationId") { type = NavType.StringType })
            ) { backStackEntry ->
                OtpScreen(
                    verificationId = backStackEntry.arguments?.getString("verificationId") ?: "",
                    onSuccess = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.PhoneEntry.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Home.route) {
                HomeScreen(
                    onBookMatatu = { matatuId ->
                        navController.navigate(Screen.BookingConfirm.createRoute(matatuId))
                    },
                    onViewActiveTrip = { bookingId ->
                        navController.navigate(Screen.LiveTracking.createRoute(bookingId))
                    }
                )
            }
            composable(
                route = Screen.BookingConfirm.route,
                arguments = listOf(navArgument("matatuId") { type = NavType.StringType })
            ) { backStackEntry ->
                BookingConfirmScreen(
                    matatuId = backStackEntry.arguments?.getString("matatuId") ?: "",
                    onBooked = { bookingId, isMpesa ->
                        if (isMpesa) {
                            navController.navigate(Screen.Payment.createRoute(bookingId))
                        } else {
                            navController.navigate(Screen.LiveTracking.createRoute(bookingId)) {
                                popUpTo(Screen.Home.route)
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = Screen.Payment.route,
                arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
            ) { backStackEntry ->
                PaymentScreen(
                    bookingId = backStackEntry.arguments?.getString("bookingId") ?: "",
                    onSuccess = { bookingId ->
                        navController.navigate(Screen.LiveTracking.createRoute(bookingId)) {
                            popUpTo(Screen.Home.route)
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = Screen.LiveTracking.route,
                arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
            ) { backStackEntry ->
                LiveTrackingScreen(
                    bookingId = backStackEntry.arguments?.getString("bookingId") ?: "",
                    onTripComplete = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.TripHistory.route) {
                TripHistoryScreen()
            }
            composable(Screen.Profile.route) {
                ProfileScreen(
                    onSignOut = {
                        navController.navigate(Screen.PhoneEntry.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
