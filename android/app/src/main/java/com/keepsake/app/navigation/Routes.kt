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

/** The timeline, optionally opening one event from a reminder notification. */
@Serializable
data class TimelineRoute(val openEventId: String? = null)

@Serializable
data object SyncRoute

@Serializable
data object AutomationRoute

@Serializable
data object AssistantRoute

/** The relationship explorer, rooted at one document or one entity. */
@Serializable
data class GraphRoute(
    val documentId: String? = null,
    val entityId: String? = null,
)

/**
 * One stored document, optionally opened at the page a search matched. The
 * highlight is the phrase to mark in the extracted text, never a PDF viewer
 * position: only extracted text navigation exists.
 */
@Serializable
data class DocumentDetailRoute(
    val documentId: String,
    val page: Int? = null,
    val chunkId: String? = null,
    val highlight: String? = null,
)
