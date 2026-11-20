package com.keepsake.app.navigation

import kotlinx.serialization.Serializable

/** Type safe routes for the five primary destinations. */
@Serializable
data object HomeRoute

/** The library, optionally opening the import picker when it starts. */
@Serializable
data class LibraryRoute(val openImport: Boolean = false)

@Serializable
data object SearchRoute

@Serializable
data object TimelineRoute

@Serializable
data object AssistantRoute

/** One stored document, opened from the library. */
@Serializable
data class DocumentDetailRoute(val documentId: String)
