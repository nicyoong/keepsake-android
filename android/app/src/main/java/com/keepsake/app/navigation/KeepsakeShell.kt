package com.keepsake.app.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.components.KeepsakeBottomNavigation
import com.keepsake.core.ui.components.KeepsakeDestination
import com.keepsake.core.ui.components.KeepsakeScaffold
import com.keepsake.core.ui.components.KeepsakeTopBar

/**
 * Reusable application shell: brand top bar, primary bottom navigation, and a
 * padded content container. It holds no feature logic and owns no navigation
 * state, so the caller decides where each destination goes.
 */
@Composable
fun KeepsakeShell(
    destination: TopDestination,
    onDestinationSelected: (TopDestination) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    KeepsakeScaffold(
        modifier = modifier,
        topBar = { KeepsakeTopBar(title = "Keepsake") },
        bottomBar = {
            KeepsakeBottomNavigation(
                destinations = TopDestination.entries.map { entry ->
                    KeepsakeDestination(entry.label, entry.selectedIcon, entry.unselectedIcon)
                },
                selectedIndex = destination.ordinal,
                onSelected = { index -> onDestinationSelected(TopDestination.entries[index]) },
            )
        },
        content = content,
    )
}
