package com.keepsake.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeTag
import com.keepsake.domain.search.SearchResult
import com.keepsake.domain.search.SearchSnippet

/** One result: identity, match category, page and a highlighted source snippet. */
@Composable
fun SearchResultCard(
    result: SearchResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = Dimens.ElevationLow,
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(Dimens.SpacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = result.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                KeepsakeTag(label = result.type.label())
            }
            if (!result.snippet.isEmpty) {
                Text(
                    text = highlightedSnippet(result.snippet),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
            ) {
                val location = when {
                    result.page != null -> "Page ${result.page}"
                    result.category.name == "TITLE" -> "Title match"
                    result.category.name == "FILENAME" -> "File name match"
                    else -> "Metadata match"
                }
                Text(location, style = MaterialTheme.typography.labelSmall)
                Text(result.fileName, style = MaterialTheme.typography.labelSmall)
                if (result.state != IngestState.READY) {
                    KeepsakeTag(label = result.state.label())
                }
            }
        }
    }
}

/**
 * Builds styled text from parsed snippet segments. Extracted text is never parsed
 * as markup: only the segment flags decide what is highlighted.
 */
@Composable
internal fun highlightedSnippet(snippet: SearchSnippet): AnnotatedString =
    buildAnnotatedString {
        val highlight = SpanStyle(
            background = MaterialTheme.colorScheme.primaryContainer,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.SemiBold,
        )
        snippet.segments.forEach { segment ->
            if (segment.highlighted) {
                withStyle(highlight) { append(segment.text) }
            } else {
                append(segment.text)
            }
        }
    }

internal fun DocType.label(): String = name

internal fun IngestState.label(): String = when (this) {
    IngestState.QUEUED -> "Queued"
    IngestState.PARSING -> "Parsing"
    IngestState.EXTRACTED -> "Extracted"
    IngestState.EMBEDDED -> "Embedded"
    IngestState.READY -> "Ready"
    IngestState.FAILED -> "Failed"
}
