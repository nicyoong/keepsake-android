package com.keepsake.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.keepsake.app.home.HomeEntry
import com.keepsake.app.screens.AssistantScreen
import com.keepsake.app.screens.LibraryScreen
import com.keepsake.app.screens.SearchScreen
import com.keepsake.app.screens.TimelineScreen

/** Main navigation host. Each tab keeps and restores its own saved state. */
@Composable
fun KeepsakeNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: Any = TopDestination.start.route,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    KeepsakeShell(
        destination = backStackEntry?.destination.topDestination(),
        onDestinationSelected = navController::navigateToTopLevel,
        modifier = modifier,
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(padding),
        ) {
            composable<HomeRoute> {
                HomeEntry(onSearch = { navController.navigateToTopLevel(TopDestination.Search) })
            }
            composable<LibraryRoute> { LibraryScreen() }
            composable<SearchRoute> { SearchScreen() }
            composable<TimelineRoute> { TimelineScreen() }
            composable<AssistantRoute> { AssistantScreen() }
        }
    }
}

/** Maps the current destination to its primary tab. */
internal fun NavDestination?.topDestination(): TopDestination =
    TopDestination.entries.firstOrNull { it.route::class.qualifiedName == this?.route }
        ?: TopDestination.start

/** Switches tabs without stacking duplicates and restores each tab's state. */
internal fun NavHostController.navigateToTopLevel(destination: TopDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
