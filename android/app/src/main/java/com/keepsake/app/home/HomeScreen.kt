package com.keepsake.app.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeSectionHeader

/** The home destination. All content comes from immutable state. */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onSearch: () -> Unit,
    onImport: () -> Unit = {},
    onSync: () -> Unit = {},
    onAutomations: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = Dimens.ContentMaxWidth)
                .verticalScroll(rememberScrollState())
                .padding(Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
        ) {
            HomeHeader(greeting = state.greeting)
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMd)) {
                KeepsakeSectionHeader(title = "Quick actions")
                HomeQuickActions(onSearch = onSearch, onImport = onImport, onSync = onSync, onAutomations = onAutomations)
            }
            HomeActivitySection(state)
            HomeOverview(state)
        }
    }
}

/** Collects view model state with the lifecycle and hands it to [HomeScreen]. */
@Composable
fun HomeEntry(
    onSearch: () -> Unit,
    onImport: () -> Unit = {},
    onSync: () -> Unit = {},
    onAutomations: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        state = state, onSearch = onSearch, onImport = onImport, onSync = onSync, onAutomations = onAutomations,
        modifier = modifier,
    )
}
