package com.keepsake.app.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeIcons

/**
 * Home identity block. Settings is disabled until the settings feature exists,
 * and its description says so instead of pretending to work.
 */
@Composable
fun HomeHeader(
    greeting: String,
    modifier: Modifier = Modifier,
    onSettings: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
        ) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "Everything you keep, in one calm place.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = { onSettings?.invoke() }, enabled = onSettings != null) {
            Icon(
                imageVector = KeepsakeIcons.Settings,
                contentDescription = if (onSettings == null) "Settings, coming soon" else "Settings",
            )
        }
    }
}
