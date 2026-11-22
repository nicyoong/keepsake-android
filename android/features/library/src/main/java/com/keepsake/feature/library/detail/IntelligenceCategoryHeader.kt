package com.keepsake.feature.library.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.DocumentIntelligence

@Composable
internal fun IntelligenceCategoryHeader(
    intelligence: DocumentIntelligence,
    onCorrectCategory: (DocumentCategory) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(intelligence.category.label, style = MaterialTheme.typography.titleSmall)
        Text(intelligence.categoryConfidence.name, style = MaterialTheme.typography.labelMedium)
    }
    Column {
        TextButton(onClick = { expanded = true }) { Text("Change category") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DocumentCategory.entries.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category.label) },
                    onClick = {
                        expanded = false
                        onCorrectCategory(category)
                    },
                )
            }
        }
    }
}
