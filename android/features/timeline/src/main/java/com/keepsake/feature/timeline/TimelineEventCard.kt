package com.keepsake.feature.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeIcons
import com.keepsake.core.ui.components.KeepsakeStatusIndicator
import com.keepsake.core.ui.components.KeepsakeStatusTone
import com.keepsake.core.ui.components.KeepsakeTag
import com.keepsake.core.ui.components.KeepsakeTagTone
import com.keepsake.domain.intelligence.ReviewStatus
import com.keepsake.domain.timeline.DeadlineState
import com.keepsake.domain.timeline.TimelineEvent
import java.time.ZoneId

/** One event in the chronological list: time, title, category and its source. */
@Composable
fun TimelineEventCard(
    event: TimelineEvent,
    zone: ZoneId,
    deadlineState: DeadlineState,
    deadlineLabel: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(Dimens.SpacingMd),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingMd),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.width(64.dp)) {
                Text(
                    text = TimelineFormat.time(event, zone),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (event.isCompleted) {
                    Icon(
                        imageVector = KeepsakeIcons.Check,
                        contentDescription = "Completed",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = Dimens.SpacingXs),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
            ) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KeepsakeTag(
                        label = event.category.label,
                        tone = if (event.category.deadline) {
                            KeepsakeTagTone.Accent
                        } else {
                            KeepsakeTagTone.Neutral
                        },
                    )
                    VerificationLabel(event)
                }
                event.primarySource?.documentTitle?.let { title ->
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (deadlineLabel != null && deadlineState != DeadlineState.COMPLETED) {
                    Text(
                        text = deadlineLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (deadlineState == DeadlineState.OVERDUE) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun VerificationLabel(event: TimelineEvent) {
    when {
        event.userCreated -> KeepsakeStatusIndicator(
            label = "Yours",
            tone = KeepsakeStatusTone.Neutral,
        )
        event.needsReview -> KeepsakeStatusIndicator(
            label = "Needs review",
            tone = KeepsakeStatusTone.Warning,
        )
        event.verification == ReviewStatus.CONFIRMED -> KeepsakeStatusIndicator(
            label = "Confirmed",
            tone = KeepsakeStatusTone.Success,
        )
        event.verification == ReviewStatus.EDITED -> KeepsakeStatusIndicator(
            label = "Edited",
            tone = KeepsakeStatusTone.Info,
        )
        event.sources.isNotEmpty() -> KeepsakeStatusIndicator(
            label = "From a document",
            tone = KeepsakeStatusTone.Neutral,
        )
    }
}
