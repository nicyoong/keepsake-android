package com.keepsake.feature.library.detail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.domain.intelligence.DocumentIntelligence

@Composable
internal fun IntelligenceFacts(intelligence: DocumentIntelligence) {
    Column(Modifier.fillMaxWidth()) {
        if (intelligence.events.isNotEmpty()) {
            Text("Dates", style = MaterialTheme.typography.titleSmall)
            intelligence.events.forEach { event ->
                Text(
                    "${event.type.label}: ${event.date ?: event.startAt} " +
                        "(${event.confidence.name})",
                    style = MaterialTheme.typography.bodyMedium,
                )
                event.evidence?.let { Text(it.quote, style = MaterialTheme.typography.bodySmall) }
            }
        }
        if (intelligence.entities.isNotEmpty()) {
            Text("Entities", style = MaterialTheme.typography.titleSmall)
            intelligence.entities.forEach { entity ->
                Text(
                    "${entity.surface} (${entity.kind.name}, ${entity.confidence.name})",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
