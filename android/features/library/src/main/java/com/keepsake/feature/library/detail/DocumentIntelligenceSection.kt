package com.keepsake.feature.library.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.DocumentIntelligence
import com.keepsake.domain.intelligence.FieldAction

/** Classification, exact fields, evidence and review controls for one document. */
@Composable
fun DocumentIntelligenceSection(
    intelligence: DocumentIntelligence?,
    isAnalyzing: Boolean,
    onAnalyze: () -> Unit,
    onReview: (String, FieldAction, String?) -> Unit,
    onCorrectCategory: (DocumentCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Intelligence", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onAnalyze, enabled = !isAnalyzing) {
                Text(if (intelligence == null) "Analyze" else "Re-analyze")
            }
        }
        if (intelligence == null) {
            Text("No analysis yet. Run the local analysis after text extraction.")
        } else {
            IntelligenceCategoryHeader(intelligence, onCorrectCategory)
            if (intelligence.needsReview) Text("Some values need your review")
            intelligence.issues.forEach { issue ->
                Text(
                    "${issue.severity.name}: ${issue.message}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            IntelligenceFieldList(intelligence.fields, onReview)
            IntelligenceFacts(intelligence)
        }
    }
}
