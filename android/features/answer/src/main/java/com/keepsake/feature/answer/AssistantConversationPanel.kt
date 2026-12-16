package com.keepsake.feature.answer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.keepsake.core.ui.Dimens
import com.keepsake.domain.assistant.AssistantConversation

/** Saved conversation list with select, new, rename and delete actions. */
@Composable
fun AssistantConversationPanel(
    conversations: List<AssistantConversation>,
    activeConversationId: String?,
    onSelect: (String) -> Unit,
    onNew: () -> Unit,
    onDelete: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onClose: () -> Unit,
) {
    Surface(shape = MaterialTheme.shapes.large, tonalElevation = Dimens.ElevationLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.ScreenPadding), verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Conversations", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onNew) { Text("New") }
                TextButton(onClick = onClose) { Text("Close") }
            }
            if (conversations.isEmpty()) Text("No saved conversations yet. Ask a question to start one.")
            LazyColumn(Modifier.heightIn(max = 320.dp)) {
                items(conversations, key = { it.id }) { conversation ->
                    var renaming by remember { mutableStateOf(false) }
                    var draft by remember(conversation.title) { mutableStateOf(conversation.title) }
                    Row(Modifier.fillMaxWidth().clickable { onSelect(conversation.id) }, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(conversation.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (conversation.id == activeConversationId) Text("Active", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { renaming = true }) { Text("Rename") }
                        TextButton(onClick = { onDelete(conversation.id) }) { Text("Delete") }
                    }
                    if (renaming) Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(draft, { draft = it }, singleLine = true, modifier = Modifier.weight(1f))
                        TextButton(onClick = { if (draft.isNotBlank()) { onRename(conversation.id, draft); renaming = false } }) { Text("Save") }
                    }
                }
            }
        }
    }
}
