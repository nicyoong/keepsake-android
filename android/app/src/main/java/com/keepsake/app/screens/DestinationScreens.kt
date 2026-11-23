package com.keepsake.app.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.KeepsakeIcons

/** Destination screens exist as honest structure until their milestone lands. */
@Composable
fun AssistantScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(
        icon = KeepsakeIcons.Assistant,
        summary = "Ask your archive.",
        detail = "Questions are answered from your own documents, with citations.",
        emptyTitle = "The assistant is not ready",
        emptyHint = "Grounded answers arrive in a later milestone.",
        modifier = modifier,
    )
}

