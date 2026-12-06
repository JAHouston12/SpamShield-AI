package com.spamshield.mobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.BottomNavigation
import androidx.compose.material.BottomNavigationItem
import androidx.compose.material.Icon
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.spamshield.mobile.ui.about.AboutScreen
import com.spamshield.mobile.ui.game.GameScreen
import com.spamshield.mobile.ui.game.GameViewModel
import com.spamshield.mobile.ui.scan.JuryScreen
import com.spamshield.mobile.ui.scan.ScanScreen
import com.spamshield.mobile.ui.scan.ScanViewModel
import com.spamshield.mobile.ui.theme.SsColors

object Routes {
    const val SCAN = "scan"
    const val JURY = "jury"
    const val GAME = "game"
    const val ABOUT = "about"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.SCAN, "Scan", Icons.Default.Search),
    Tab(Routes.GAME, "Spot the Scam", Icons.Default.Star),
    Tab(Routes.ABOUT, "About", Icons.Default.Info),
)

@Composable
fun SpamShieldApp(scanViewModel: ScanViewModel) {
    val navController = rememberNavController()
    val gameViewModel: GameViewModel = viewModel()
    val sharedTick by scanViewModel.sharedTick.collectAsState()

    // Text arriving from the share sheet always lands on the Scan tab.
    LaunchedEffect(sharedTick) {
        if (sharedTick > 0 && !navController.popBackStack(Routes.SCAN, inclusive = false)) {
            navController.navigateToTab(Routes.SCAN)
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    // The jury screen lives under the Scan tab.
    val selectedRoute = if (currentRoute == Routes.JURY) Routes.SCAN else currentRoute

    Scaffold(
        backgroundColor = SsColors.Background,
        bottomBar = {
            BottomNavigation(backgroundColor = SsColors.Surface, contentColor = SsColors.Cyan, elevation = 0.dp) {
                tabs.forEach { tab ->
                    BottomNavigationItem(
                        selected = selectedRoute == tab.route,
                        onClick = {
                            if (tab.route == Routes.SCAN && currentRoute == Routes.JURY) {
                                navController.popBackStack(Routes.SCAN, inclusive = false)
                            } else {
                                navController.navigateToTab(tab.route)
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        selectedContentColor = SsColors.Cyan,
                        unselectedContentColor = SsColors.Muted,
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            NavHost(navController = navController, startDestination = Routes.SCAN) {
                composable(Routes.SCAN) {
                    ScanScreen(
                        viewModel = scanViewModel,
                        onOpenJury = {
                            scanViewModel.convene()
                            navController.navigate(Routes.JURY)
                        },
                    )
                }
                composable(Routes.JURY) {
                    JuryScreen(viewModel = scanViewModel, onBack = { navController.popBackStack() })
                }
                composable(Routes.GAME) { GameScreen(viewModel = gameViewModel) }
                composable(Routes.ABOUT) { AboutScreen(viewModel = scanViewModel) }
            }
        }
    }
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
