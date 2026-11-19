package com.keepsake.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * A generic renderer for [UiState]. Each screen passes its [content] composable
 * for the Ready state and an optional [retry] callback for the Error state.
 */
@Composable
fun <T> StateRenderer(
    state: UiState<T>,
    retry: (() -> Unit)? = null,
    content: @Composable (T) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        when (state) {
            UiState.Loading -> CircularProgressIndicator()
            UiState.Empty -> EmptyPlaceholder()
            is UiState.Ready -> content(state.data)
            is UiState.Error -> {
                Text(
                    text = state.message,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
                if (retry != null) {
                    androidx.compose.material3.TextButton(onClick = retry) {
                        Text(stringResource(R.string.retry))
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyPlaceholder() {
    Text(
        text = stringResource(R.string.empty),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
