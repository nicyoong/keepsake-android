package com.keepsake.app.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.keepsake.core.ui.KeepsakeIcons

/**
 * The five primary destinations. Screens are wired in KeepsakeNavHost, so this
 * catalog has no dependency on any screen implementation.
 */
enum class TopDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    Home(HomeRoute, "Home", KeepsakeIcons.HomeSelected, KeepsakeIcons.Home),
    Library(
        LibraryRoute(),
        "Library",
        KeepsakeIcons.LibrarySelected,
        KeepsakeIcons.Library,
    ),
    Search(SearchRoute, "Search", KeepsakeIcons.SearchSelected, KeepsakeIcons.Search),
    Timeline(
        TimelineRoute(),
        "Timeline",
        KeepsakeIcons.TimelineSelected,
        KeepsakeIcons.Timeline,
    ),
    Assistant(
        AssistantRoute,
        "Assistant",
        KeepsakeIcons.AssistantSelected,
        KeepsakeIcons.Assistant,
    ),
    ;

    companion object { val start: TopDestination = Home }
}
