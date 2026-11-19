package com.keepsake.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.KeepsakeShapes

/**
 * A standard labeled text field. Supports optional label, error, and helper text.
 */
@Composable
fun KeepsakeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    error: String? = null,
    helperText: String? = null,
    readOnly: Boolean = false,
) {
    val labelContent: (@Composable () -> Unit)? =
        if (label != null) {
            {
                Text(text = label)
            }
        } else {
            null
        }
    val helperContent: (@Composable () -> Unit)? =
        if (helperText != null) {
            {
                Text(text = helperText)
            }
        } else {
            null
        }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = labelContent,
        isError = error != null,
        supportingText = helperContent,
        readOnly = readOnly,
        singleLine = true,
        shape = KeepsakeShapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        ),
    )
}
