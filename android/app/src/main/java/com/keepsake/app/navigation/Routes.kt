package com.keepsake.app.navigation

import kotlinx.serialization.Serializable

/** Type safe routes for the five primary destinations. */
@Serializable
data object HomeRoute

@Serializable
data object LibraryRoute

@Serializable
data object SearchRoute

@Serializable
data object TimelineRoute

@Serializable
data object AssistantRoute

/** One stored document, opened from the library. */
@Serializable
data class DocumentDetailRoute(val documentId: String)
