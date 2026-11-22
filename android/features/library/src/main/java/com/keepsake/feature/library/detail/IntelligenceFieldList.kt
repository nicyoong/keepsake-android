package com.keepsake.feature.library.detail
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.keepsake.domain.intelligence.ExtractedField
import com.keepsake.domain.intelligence.FieldAction
@Composable
internal fun IntelligenceFieldList(
    fields: List<ExtractedField>,
    onReview: (String, FieldAction, String?) -> Unit,
) {
    if (fields.isEmpty()) Text("No metadata values were found")
    fields.forEach { field -> IntelligenceFieldRow(field, onReview) }
}
@Composable
private fun IntelligenceFieldRow(
    field: ExtractedField,
    onReview: (String, FieldAction, String?) -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember(field.value) { mutableStateOf(field.value) }
    val value = listOfNotNull(field.currency, field.value).joinToString(" ")
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(field.label, style = MaterialTheme.typography.bodyMedium)
        Text("$value (${field.confidence.name})", style = MaterialTheme.typography.bodyMedium)
    }
    field.evidence?.let { evidence ->
        Text(
            "Page ${evidence.pageNumber ?: "?"}: ${evidence.quote}",
            style = MaterialTheme.typography.bodySmall,
        )
    } ?: Text("Unverified value", style = MaterialTheme.typography.bodySmall)
    Row {
        TextButton(onClick = { onReview(field.id, FieldAction.CONFIRM, null) }) { Text("Confirm") }
        TextButton(onClick = { editing = true }) { Text("Edit") }
        TextButton(onClick = { onReview(field.id, FieldAction.UNCERTAIN, null) }) { Text("Uncertain") }
        TextButton(onClick = { onReview(field.id, FieldAction.REJECT, null) }) { Text("Reject") }
    }
    if (editing) {
        IntelligenceFieldEditDialog(
            field = field,
            onDismiss = { editing = false },
            onSave = { value ->
                onReview(field.id, FieldAction.EDIT, value)
                editing = false
            },
        )
    }

}
