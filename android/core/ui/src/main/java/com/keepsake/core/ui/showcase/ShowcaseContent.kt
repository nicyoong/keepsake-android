package com.keepsake.core.ui.showcase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeBottomNavigation
import com.keepsake.core.ui.components.KeepsakeDestinations
import com.keepsake.core.ui.components.KeepsakeDocumentItem
import com.keepsake.core.ui.components.KeepsakeDocumentThumbnail
import com.keepsake.core.ui.components.KeepsakeMetadataRow
import com.keepsake.core.ui.components.KeepsakeStatusIndicator
import com.keepsake.core.ui.components.KeepsakeStatusTone
import com.keepsake.core.ui.components.KeepsakeTag
import com.keepsake.core.ui.components.KeepsakeTagTone

@Composable
internal fun ShowcaseContent() {
    SectionDivider()
    SectionLabel("Documents")
    KeepsakeDocumentItem(
        title = "Annual report 2026",
        metadata = "PDF, 12 pages, 2 MB",
        onClick = {},
        trailing = {
            KeepsakeStatusIndicator("Ready", tone = KeepsakeStatusTone.Success)
        },
    )
    KeepsakeDocumentItem(
        title = "Meeting notes",
        metadata = "Markdown, 3 pages, 40 KB",
        onClick = {},
        selected = true,
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
        modifier = Modifier.padding(vertical = Dimens.SpacingSm),
    ) {
        KeepsakeDocumentThumbnail()
        KeepsakeDocumentThumbnail(selected = true)
    }
    KeepsakeMetadataRow(label = "Created", value = "Nov 19, 2026")
    KeepsakeMetadataRow(label = "Source", value = "Local import")
    Row(
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
        modifier = Modifier.padding(vertical = Dimens.SpacingSm),
    ) {
        KeepsakeTag("Personal")
        KeepsakeTag("Finance", tone = KeepsakeTagTone.Accent)
        KeepsakeTag("Indexed", tone = KeepsakeTagTone.Success)
        KeepsakeTag("Review", tone = KeepsakeTagTone.Warning)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingMd)) {
        KeepsakeStatusIndicator("Ready", tone = KeepsakeStatusTone.Success)
        KeepsakeStatusIndicator("Processing", tone = KeepsakeStatusTone.Warning)
        KeepsakeStatusIndicator("Failed", tone = KeepsakeStatusTone.Danger)
    }
    SectionDivider()

    SectionLabel("Navigation")
    var selectedDestination by rememberSaveable { mutableStateOf(0) }
    KeepsakeBottomNavigation(
        destinations = KeepsakeDestinations.primary,
        selectedIndex = selectedDestination,
        onSelected = { selectedDestination = it },
    )
}
