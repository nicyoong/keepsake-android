package com.keepsake.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.keepsake.core.ui.components.KeepsakeEmptyState
import com.keepsake.core.ui.components.KeepsakeErrorState
import com.keepsake.core.ui.components.KeepsakeLoadingIndicator

/**
 * A generic renderer for [UiState]. Screens pass their [content] composable for
 * the Ready state and an optional retry callback for the Error state.
 */
@Composable
fun <T> StateRenderer(
    state: UiState<T>,
    retry: (() -> Unit)? = null,
    content: @Composable (T) -> Unit,
) {
    when (state) {
        UiState.Loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            KeepsakeLoadingIndicator()
        }
        UiState.Empty -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            KeepsakeEmptyState(title = stringResource(R.string.empty))
        }
        is UiState.Ready -> content(state.data)
        is UiState.Error -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            KeepsakeErrorState(
                message = state.message,
                retryLabel = if (retry != null) stringResource(R.string.retry) else null,
                onRetry = retry,
            )
        }
    }
}
