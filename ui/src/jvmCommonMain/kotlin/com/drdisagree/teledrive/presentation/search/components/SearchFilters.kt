package com.drdisagree.teledrive.presentation.search.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.presentation.components.HorizontalScrollbar
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.presentation.components.label
import com.drdisagree.teledrive.presentation.search.SearchUiState
import com.drdisagree.teledrive.presentation.search.SearchViewModel
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.app_backed_up
import com.drdisagree.teledrive.resources.app_not_backed_up
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SearchFilters(state: SearchUiState, viewModel: SearchViewModel) {
    val glass = LocalGlassBackdrop.current != null

    Column(
        modifier = Modifier.background(
            if (glass) Color.Transparent else MaterialTheme.colorScheme.background
        )
    ) {
        val filterScroll = rememberScrollState()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(filterScroll)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.scopeName?.let { name ->
                SearchFilterChip(
                    selected = state.scoped,
                    onClick = viewModel::toggleScope,
                    label = name,
                    leadingIcon = Icons.Outlined.Folder
                )
            }

            SearchFilterChip(
                selected = state.filters.backedUpOnly,
                onClick = { viewModel.setBackedUpOnly(!state.filters.backedUpOnly) },
                label = stringResource(Res.string.app_backed_up)
            )

            SearchFilterChip(
                selected = state.filters.notBackedUpOnly,
                onClick = { viewModel.setNotBackedUpOnly(!state.filters.notBackedUpOnly) },
                label = stringResource(Res.string.app_not_backed_up)
            )

            FileCategory.entries.forEach { category ->
                SearchFilterChip(
                    selected = state.filters.category == category,
                    onClick = {
                        viewModel.setCategory(
                            if (state.filters.category == category) null else category
                        )
                    },
                    label = category.label()
                )
            }
        }

        HorizontalScrollbar(filterScroll)
    }
}
