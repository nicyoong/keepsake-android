package com.keepsake.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.model.Document
import com.keepsake.core.ui.Dimens

/** A database page rendered as rows. Pagination and selection stay caller owned. */
@Composable
internal fun LibraryDocumentList(
    documents: List<Document>,
    selectedIds: Set<String>,
    onClick: (Document) -> Unit,
    onLongClick: (Document) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = Dimens.SpacingSm),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
    ) {
        items(documents, key = { it.id }) { document ->
            LibraryDocumentRow(
                document = document,
                selected = document.id in selectedIds,
                onClick = { onClick(document) },
                onLongClick = { onLongClick(document) },
            )
        }
    }
}

/** The same page rendered as a two column grid of cards. */
@Composable
internal fun LibraryDocumentGrid(
    documents: List<Document>,
    selectedIds: Set<String>,
    onClick: (Document) -> Unit,
    onLongClick: (Document) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = Dimens.SpacingSm),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
    ) {
        items(documents, key = { it.id }) { document ->
            LibraryDocumentCard(
                document = document,
                selected = document.id in selectedIds,
                onClick = { onClick(document) },
                onLongClick = { onLongClick(document) },
            )
        }
    }
}
