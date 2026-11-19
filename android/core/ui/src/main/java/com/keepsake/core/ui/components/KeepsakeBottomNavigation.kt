package com.keepsake.core.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.keepsake.core.ui.KeepsakeIcons

/** A main navigation destination. Icons are outlined at rest and filled when selected. */
data class KeepsakeDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

/** The eventual five main destinations. No navigation state lives here. */
object KeepsakeDestinations {
    val primary: List<KeepsakeDestination> = listOf(
        KeepsakeDestination("Home", KeepsakeIcons.HomeSelected, KeepsakeIcons.Home),
        KeepsakeDestination("Library", KeepsakeIcons.LibrarySelected, KeepsakeIcons.Library),
        KeepsakeDestination("Search", KeepsakeIcons.SearchSelected, KeepsakeIcons.Search),
        KeepsakeDestination("Timeline", KeepsakeIcons.TimelineSelected, KeepsakeIcons.Timeline),
        KeepsakeDestination("Assistant", KeepsakeIcons.AssistantSelected, KeepsakeIcons.Assistant),
    )
}

/**
 * Bottom navigation for the main destinations. The caller owns selection and
 * route handling.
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
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        destinations.forEachIndexed { index, destination ->
            val selected = index == selectedIndex
            NavigationBarItem(
                selected = selected,
                onClick = { onSelected(index) },
                icon = {
                    Icon(
                        imageVector = if (selected) {
                            destination.selectedIcon
                        } else {
                            destination.unselectedIcon
                        },
                        contentDescription = null,
                    )
                },
                label = {
                    Text(
                        text = destination.label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
