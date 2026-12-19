package com.talha.messmanager.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.talha.messmanager.ui.MessViewModel
import com.talha.messmanager.ui.screens.DashboardScreen
import com.talha.messmanager.ui.screens.MealsScreen
import com.talha.messmanager.ui.screens.MemberDetailScreen
import com.talha.messmanager.ui.screens.MembersScreen
import com.talha.messmanager.ui.screens.ReportsScreen
import com.talha.messmanager.ui.screens.SettingsScreen
import com.talha.messmanager.ui.screens.TransactionsScreen
import com.talha.messmanager.ui.theme.MessBackground

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    data object Home : Screen("home", "Home", Icons.Filled.Home)
    data object Members : Screen("members", "Members", Icons.Filled.Group)
    data object Meals : Screen("meals", "Meals", Icons.Filled.Restaurant)
    data object Transactions : Screen("transactions", "Transactions", Icons.Filled.Receipt)
    data object Reports : Screen("reports", "Reports", Icons.Filled.BarChart)
}

val bottomTabs = listOf(
    Screen.Home, Screen.Members, Screen.Meals, Screen.Transactions, Screen.Reports
)

@Composable
fun MessManagerRoot(viewModel: MessViewModel) {
    val navController = rememberNavController()
    val snackbar = remember { SnackbarHostState() }

    // ViewModel er success/error message Snackbar e dekhabe
    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbar.showSnackbar(it) }
    }

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = bottomTabs.any { it.route == currentRoute }

    MessBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (showBottomBar) {
                    GlassBottomBar(currentRoute) { screen ->
                        navController.navigate(screen.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                modifier = Modifier.padding(padding)
            ) {
                composable(Screen.Home.route) {
                    DashboardScreen(viewModel) { navController.navigate("settings") }
                }
                composable(Screen.Members.route) {
                    MembersScreen(viewModel) { id -> navController.navigate("member/$id") }
                }
                composable(
                    route = "member/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType })
                ) { entry ->
                    MemberDetailScreen(
                        vm = viewModel,
                        memberId = entry.arguments!!.getLong("id"),
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.Meals.route) { MealsScreen(viewModel) }
                composable(Screen.Transactions.route) { TransactionsScreen(viewModel) }
                composable(Screen.Reports.route) { ReportsScreen(viewModel) }
                composable("settings") {
                    SettingsScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun GlassBottomBar(currentRoute: String?, onSelect: (Screen) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
        bottomTabs.forEach { screen ->
            NavigationBarItem(
                selected = currentRoute == screen.route,
                onClick = { onSelect(screen) },
                icon = { Icon(screen.icon, contentDescription = screen.label) },
                label = { Text(screen.label, maxLines = 1, fontSize = 11.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
