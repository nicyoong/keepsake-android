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
import androidx.navigation.toRoute
import com.keepsake.app.automation.AutomationEntry
import com.keepsake.app.home.HomeEntry
import com.keepsake.feature.answer.AssistantEntry
import com.keepsake.feature.graph.GraphEntry
import com.keepsake.feature.library.LibraryEntry
import com.keepsake.feature.library.detail.DocumentDetailEntry
import com.keepsake.feature.search.SearchEntry
import com.keepsake.feature.sync.SyncScreen
import com.keepsake.feature.timeline.TimelineEntry

/** Main navigation host. Each tab keeps and restores its own saved state. */
@Composable
fun KeepsakeNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: Any = TopDestination.start.route,
    library: @Composable (openImport: Boolean, onOpenDocument: (String) -> Unit) -> Unit = { openImport, open ->
        LibraryEntry(onOpenDocument = open, openImport = openImport)
    },
    documentDetail: @Composable (onBack: () -> Unit, onRelationships: () -> Unit) -> Unit =
        { back, relationships ->
            DocumentDetailEntry(onBack = back, onRelationships = relationships)
        },
    graph: @Composable (
        documentId: String?,
        entityId: String?,
        onOpenDocument: (String) -> Unit,
        onOpenEvent: (String) -> Unit,
    ) -> Unit = { documentId, entityId, openDocument, openEvent ->
        GraphEntry(
            onOpenDocument = openDocument,
            onOpenEvent = openEvent,
            documentId = documentId,
            entityId = entityId,
        )
    },
    search: @Composable (onOpenDocument: (String, Int?, String?, String?) -> Unit) -> Unit = { open ->
        SearchEntry(onOpenDocument = open)
    },
    timeline: @Composable (openEventId: String?, onOpenDocument: (String) -> Unit) -> Unit =
        { openEventId, open -> TimelineEntry(openEventId = openEventId, onOpenDocument = open) },
    assistant: @Composable (onOpenDocument: (String, Int?, String?, String?) -> Unit) -> Unit = { open ->
        AssistantEntry(onOpenDocument = open)
    },
    openEventId: String? = null,
    openDocumentId: String? = null,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    androidx.compose.runtime.LaunchedEffect(openEventId, openDocumentId) {
        when {
            openDocumentId != null -> navController.navigate(DocumentDetailRoute(openDocumentId))
            openEventId != null -> navController.navigate(TimelineRoute(openEventId))
        }
    }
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
                HomeEntry(
                    onSearch = { navController.navigateToTopLevel(TopDestination.Search) },
                    onImport = { navController.navigate(LibraryRoute(openImport = true)) },
                    onSync = { navController.navigate(SyncRoute) },
                    onAutomations = { navController.navigate(AutomationRoute) },
                )
            }
            composable<LibraryRoute> { entry ->
                val openImport = entry.toRoute<LibraryRoute>().openImport
                library(openImport) { id -> navController.navigate(DocumentDetailRoute(id)) }
            }
            composable<DocumentDetailRoute> { entry ->
                val route = entry.toRoute<DocumentDetailRoute>()
                documentDetail(
                    { navController.popBackStack() },
                    { navController.navigate(GraphRoute(documentId = route.documentId)) },
                )
            }
            composable<GraphRoute> { entry ->
                val route = entry.toRoute<GraphRoute>()
                graph(
                    route.documentId,
                    route.entityId,
                    { documentId -> navController.navigate(DocumentDetailRoute(documentId)) },
                    { eventId -> navController.navigate(TimelineRoute(eventId)) },
                )
            }
            composable<SearchRoute> {
                search { documentId, page, chunkId, highlight ->
                    navController.navigate(
                        DocumentDetailRoute(documentId, page, chunkId, highlight),
                    )
                }
            }
            composable<TimelineRoute> { entry ->
                val route = entry.toRoute<TimelineRoute>()
                timeline(route.openEventId ?: openEventId) { documentId ->
                    navController.navigate(DocumentDetailRoute(documentId))
                }
            }
            composable<AssistantRoute> {
                assistant { documentId, page, chunkId, highlight ->
                    navController.navigate(DocumentDetailRoute(documentId, page, chunkId, highlight))
                }
            }
            composable<SyncRoute> { SyncScreen() }
            composable<AutomationRoute> { AutomationEntry() }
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
