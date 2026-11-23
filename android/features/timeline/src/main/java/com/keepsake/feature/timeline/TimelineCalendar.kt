package com.keepsake.feature.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.keepsake.core.ui.Dimens
import java.time.LocalDate
import java.time.YearMonth

/**
 * A month grid used to navigate the document timeline. It shows today, the selected day
 * and a dot per day that holds events, and it is not a general purpose calendar.
 */
@Composable
fun TimelineCalendar(
    month: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate?,
    density: Map<LocalDate, Int>,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            (0..6).forEach { index ->
                val day = java.time.DayOfWeek.MONDAY.plus(index.toLong())
                Text(
                    text = TimelineFormat.weekdayInitial(day),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        TimelineFormat.monthGrid(month).chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    DayCell(
                        date = date,
                        inMonth = YearMonth.from(date) == month,
                        isToday = date == today,
                        selected = date == selectedDate,
                        events = density[date] ?: 0,
                        onClick = { onSelectDate(date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    selected: Boolean,
    events: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = buildString {
        append(date.dayOfMonth)
        append(' ')
        append(date.month.name.lowercase())
        if (events > 0) append(", $events events")
        if (isToday) append(", today")
    }
    val background = when {
        selected -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val content = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        inMonth -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }
    Column(
        modifier = modifier
            .padding(Dimens.SpacingXs / 2)
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(background)
            .then(
                if (isToday && !selected) {
                    Modifier.border(Dimens.BorderWidthStrong, MaterialTheme.colorScheme.primary, CircleShape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            color = content,
        )
        Box(modifier = Modifier.size(Dimens.SpacingSm)) {
            val dots = minOf(events, MAX_DOTS)
            if (dots > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    repeat(dots) {
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(if (selected) content else MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
    }
}

private const val MAX_DOTS = 3
