package com.keepsake.app.navigation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TopDestinationTest {

    @Test
    fun fivePrimaryDestinationsExistInOrder() {
        assertEquals(
            listOf("Home", "Library", "Search", "Timeline", "Assistant"),
            TopDestination.entries.map { it.label },
        )
        assertEquals(TopDestination.Home, TopDestination.start)
    }

    @Test
    fun routesAreUniqueAndSerializable() {
        val names = TopDestination.entries.map { it.route::class.simpleName }
        assertEquals(names.size, names.toSet().size)
        TopDestination.entries.forEach { destination ->
            val serializable = destination.route::class.annotations.any {
                it is kotlinx.serialization.Serializable
            }
            assertTrue(serializable)
        }
        assertTrue(Json.encodeToString(HomeRoute).isNotBlank())
    }

    @Test
    fun everyDestinationHasDistinctIcons() {
        TopDestination.entries.forEach { destination ->
            assertNotEquals(destination.selectedIcon, destination.unselectedIcon)
        }
    }
}
