package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkConnectViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: ParkConnectViewModel = viewModel()
            val themePreference by mainViewModel.themePreference.collectAsState()
            val darkTheme = when (themePreference) {
                "light" -> false
                "dark" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            MyApplicationTheme(darkTheme = darkTheme) {
                val navController = rememberNavController()

                // Bottom bar visible routes
                val bottomBarRoutes = listOf("home", "profile", "settings")
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        val currentRoute = currentDestination?.route
                        if (currentRoute != null && bottomBarRoutes.contains(currentRoute)) {
                            NavigationBar(
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .testTag("main_bottom_nav"),
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 8.dp
                            ) {
                                // Home Tab
                                NavigationBarItem(
                                    selected = currentDestination.hierarchy.any { it.route == "home" },
                                    onClick = {
                                        navController.navigate("home") {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentDestination.hierarchy.any { it.route == "home" }) Icons.Filled.Home else Icons.Outlined.Home,
                                            contentDescription = "Home"
                                        )
                                    },
                                    label = { Text("Home") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )

                                // Search Tab
                                NavigationBarItem(
                                    selected = false, // Always trigger search route on tap rather than keeping selection
                                    onClick = {
                                        mainViewModel.resetSearch()
                                        navController.navigate("vehicle_search")
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = "Search"
                                        )
                                    },
                                    label = { Text("Search") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )

                                // Profile Tab
                                NavigationBarItem(
                                    selected = currentDestination.hierarchy.any { it.route == "profile" },
                                    onClick = {
                                        navController.navigate("profile") {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentDestination.hierarchy.any { it.route == "profile" }) Icons.Filled.Person else Icons.Outlined.Person,
                                            contentDescription = "Profile"
                                        )
                                    },
                                    label = { Text("Profile") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )

                                // Settings Tab
                                NavigationBarItem(
                                    selected = currentDestination.hierarchy.any { it.route == "settings" },
                                    onClick = {
                                        navController.navigate("settings") {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentDestination.hierarchy.any { it.route == "settings" }) Icons.Filled.Settings else Icons.Outlined.Settings,
                                            contentDescription = "Settings"
                                        )
                                    },
                                    label = { Text("Settings") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "splash",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        // Splash Screen
                        composable("splash") {
                            SplashScreen(
                                viewModel = mainViewModel,
                                onNavigateToOnboarding = {
                                    navController.navigate("onboarding") {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                },
                                onNavigateToHome = {
                                    navController.navigate("home") {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                }
                            )
                        }

                        // Onboarding Screen
                        composable("onboarding") {
                            OnboardingScreen(
                                onNavigateToLogin = {
                                    navController.navigate("login") {
                                        popUpTo("onboarding") { inclusive = true }
                                    }
                                }
                            )
                        }

                        // Login Screen
                        composable("login") {
                            OtpLoginScreen(
                                viewModel = mainViewModel,
                                onNavigateToHome = {
                                    navController.navigate("home") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                }
                            )
                        }

                        // Home Screen
                        composable("home") {
                            HomeScreen(
                                viewModel = mainViewModel,
                                onNavigateToSearch = { navController.navigate("vehicle_search") },
                                onNavigateToRegisterVehicle = { navController.navigate("vehicle_registration") },
                                onNavigateToChat = { reqId -> navController.navigate("chat/$reqId") },
                                onNavigateToNotifications = { navController.navigate("notifications") },
                                onNavigateToSettings = { navController.navigate("settings") }
                            )
                        }

                        // Vehicle Registration
                        composable("vehicle_registration") {
                            VehicleRegistrationScreen(
                                viewModel = mainViewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        // Vehicle Search
                        composable("vehicle_search") {
                            VehicleSearchScreen(
                                viewModel = mainViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateToIssueSelection = { navController.navigate("issue_selection") }
                            )
                        }

                        // Issue Selection
                        composable("issue_selection") {
                            IssueSelectionScreen(
                                viewModel = mainViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateToChat = { reqId ->
                                    navController.navigate("chat/$reqId") {
                                        popUpTo("issue_selection") { inclusive = true }
                                        popUpTo("vehicle_search") { inclusive = true }
                                    }
                                }
                            )
                        }

                        // Anonymous Chat Room
                        composable(
                            route = "chat/{requestId}",
                            arguments = listOf(navArgument("requestId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
                            // Synchronize room
                            LaunchedEffect(requestId) {
                                mainViewModel.openChatRoom(requestId)
                            }
                            AnonymousChatScreen(
                                viewModel = mainViewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        // Notifications Tray
                        composable("notifications") {
                            NotificationsScreen(
                                viewModel = mainViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateToChat = { reqId -> navController.navigate("chat/$reqId") }
                            )
                        }

                        // Profile Screen
                        composable("profile") {
                            ProfileScreen(
                                viewModel = mainViewModel,
                                onNavigateBack = { navController.navigate("home") },
                                onNavigateToLogin = {
                                    navController.navigate("login") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                },
                                onNavigateToRegisterVehicle = { navController.navigate("vehicle_registration") }
                            )
                        }

                        // Settings Screen
                        composable("settings") {
                            SettingsScreen(
                                viewModel = mainViewModel,
                                onNavigateBack = { navController.navigate("home") },
                                onNavigateToIssueSelection = { navController.navigate("issue_selection") }
                            )
                        }
                    }
                }
            }
        }
    }
}
