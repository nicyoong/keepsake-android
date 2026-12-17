package com.keepsake.feature.answer
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.keepsake.core.ui.Dimens
import com.keepsake.domain.assistant.*
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistantMessageCard(
    message: AssistantMessage,
    onCitation: (CitationRef) -> Unit,
    onSuggestion: (String) -> Unit,
    onFeedback: (String, FeedbackRating) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isUser = message.role == MessageRole.USER
    val answer = message.answer
    Column(modifier.fillMaxWidth(), horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
        Surface(
            color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(if (isUser) 0.9f else 1f),
        ) {
            Column(Modifier.padding(Dimens.SpacingMd), verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
                Text(assistantMarkdown(if (isUser) message.text else answer?.text ?: message.text), style = MaterialTheme.typography.bodyMedium)
                if (!isUser && message.status == MessageStatus.FAILED) Text("This answer did not finish. Try again.", color = MaterialTheme.colorScheme.error)
                if (!isUser && (answer?.status == AnswerStatus.CONTRADICTORY || !answer?.contradictions.isNullOrEmpty())) Text("Sources conflict on this point. Review the citations before acting.", color = MaterialTheme.colorScheme.error)
                if (!isUser && answer?.status == AnswerStatus.INSUFFICIENT_EVIDENCE) Text("Your documents do not contain enough evidence to answer this.")
                if (!isUser && answer?.isProvisional == true) Text("Provisional answer. Evidence validation is still running.")
                if (!isUser && !answer?.citations.isNullOrEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingXs)) {
                    answer!!.citations.forEachIndexed { index, citation ->
                        val page = citation.pageNumber?.let { " p.$it" }.orEmpty()
                        AssistChip(onClick = { onCitation(citation) }, label = { Text("${index + 1} ${citation.documentTitle ?: "Document"}$page", maxLines = 1, overflow = TextOverflow.Ellipsis) })
                    }
                }
                if (!isUser && !answer?.followUpSuggestions.isNullOrEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingXs)) {
                    answer!!.followUpSuggestions.forEach { suggestion -> TextButton(onClick = { onSuggestion(suggestion) }) { Text(suggestion, maxLines = 2, overflow = TextOverflow.Ellipsis) } }
                }
                if (!isUser && message.isComplete) Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
                    TextButton(onClick = { onFeedback(message.id, FeedbackRating.HELPFUL) }) { Text("Helpful") }
                    TextButton(onClick = { onFeedback(message.id, FeedbackRating.NOT_HELPFUL) }) { Text("Not helpful") }
                }
            }
        }
    }
}
