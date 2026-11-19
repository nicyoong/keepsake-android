package com.keepsake.core.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** A single destination for [KeepsakeBottomNavigation]. */
data class KeepsakeDestination(
    val label: String,
    val selectedIcon: @Composable () -> Unit,
    val unselectedIcon: @Composable () -> Unit,
)

/**
 * Bottom navigation for the main destinations. The caller decides which index
 * is selected; no feature navigation logic lives here.
 */
@Composable
fun KeepsakeBottomNavigation(
    destinations: List<KeepsakeDestination>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        destinations.forEachIndexed { index, destination ->
            NavigationBarItem(
                selected = index == selectedIndex,
                onClick = { onSelected(index) },
                icon = {
                    if (index == selectedIndex) destination.selectedIcon()
                    else destination.unselectedIcon()
                },
                label = {
                    Text(
                        text = destination.label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
            )
        }
    }
}
