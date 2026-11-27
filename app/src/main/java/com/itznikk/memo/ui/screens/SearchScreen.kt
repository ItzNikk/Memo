package com.itznikk.memo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itznikk.memo.domain.model.MemoryItem
import com.itznikk.memo.domain.model.MemoryType
import com.itznikk.memo.domain.model.SearchFilter
import com.itznikk.memo.ui.MemoMainUiState
import com.itznikk.memo.ui.components.MemoEmptyState
import com.itznikk.memo.ui.components.MemoGlassSurface
import com.itznikk.memo.ui.components.MemoTagChip
import com.itznikk.memo.ui.components.MemoryPreviewCard
import com.itznikk.memo.ui.theme.LocalMemoColors
import com.itznikk.memo.ui.theme.MemoShapes
import com.itznikk.memo.ui.theme.MemoSpacing

@Composable
fun SearchScreen(
    uiState: MemoMainUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onOpenMemory: (Long) -> Unit,
    onToggleFavorite: (MemoryItem) -> Unit,
    bottomContentPadding: Dp
) {
    val colors = LocalMemoColors.current
    val keyboard = LocalSoftwareKeyboardController.current
    val filter = uiState.searchFilter

    LaunchedEffect(Unit) {
        if (uiState.searchResults.isEmpty() && uiState.memories.isNotEmpty()) {
            onFilterChange(filter)
        }
    }

    val exampleQueries = listOf(
        "article about investing last week",
        "shoes yesterday",
        "accounting questions",
        "address in screenshot"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MemoSpacing.md, vertical = MemoSpacing.sm)
        ) {
            Text(
                text = "Search",
                style = MaterialTheme.typography.displaySmall,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = filter.query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search naturally: \"article saved last week\"...") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.accentPrimary)
                },
                trailingIcon = {
                    if (filter.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                shape = MemoShapes.pill,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = colors.accentPrimary,
                    unfocusedBorderColor = colors.hairline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (uiState.isSearching) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(MemoShapes.pill),
                    color = colors.auroraMint,
                    trackColor = colors.surfaceElevated
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Type & favorite filters
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    MemoTagChip(
                        label = "Favorites",
                        selected = filter.favoritesOnly,
                        accent = colors.auroraRose,
                        onClick = { onFilterChange(filter.copy(favoritesOnly = !filter.favoritesOnly)) }
                    )
                }
                items(MemoryType.entries) { type ->
                    MemoTagChip(
                        label = type.label,
                        selected = filter.memoryType == type,
                        accent = colors.auroraBlue,
                        onClick = {
                            val next = if (filter.memoryType == type) null else type
                            onFilterChange(filter.copy(memoryType = next))
                        }
                    )
                }
            }

            if (uiState.distinctSources.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.distinctSources, key = { it.source_package }) { source ->
                        MemoTagChip(
                            label = source.source_app_name,
                            selected = filter.sourcePackage == source.source_package,
                            accent = colors.auroraIris,
                            onClick = {
                                val next = if (filter.sourcePackage == source.source_package) null else source.source_package
                                onFilterChange(filter.copy(sourcePackage = next))
                            }
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = MemoSpacing.md,
                end = MemoSpacing.md,
                top = MemoSpacing.xs,
                bottom = bottomContentPadding + MemoSpacing.lg
            ),
            verticalArrangement = Arrangement.spacedBy(MemoSpacing.sm)
        ) {
            if (filter.query.isBlank() && uiState.memories.isNotEmpty()) {
                item {
                    Column {
                        Text(
                            text = "Try natural queries",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(exampleQueries) { prompt ->
                                MemoTagChip(
                                    label = "\"$prompt\"",
                                    onClick = { onQueryChange(prompt) }
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.searchResults.isEmpty()) {
                item {
                    MemoEmptyState(
                        icon = Icons.Rounded.Search,
                        title = if (uiState.memories.isEmpty()) "No memories saved yet" else "No matching memories",
                        subtitle = if (uiState.memories.isEmpty()) {
                            "Capture screenshots, articles, or notes first to search them instantly offline."
                        } else {
                            "Try removing a filter or using broader keywords."
                        }
                    )
                }
            } else {
                items(uiState.searchResults, key = { it.memory.id }) { result ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (filter.query.isNotBlank()) {
                            MemoGlassSurface(
                                elevated = true,
                                shape = MemoShapes.compact,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenMemory(result.memory.id) }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = result.matchReason,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.auroraMint
                                    )
                                    result.highlightedSnippets.firstOrNull()?.let { snippet ->
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = snippet,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        MemoryPreviewCard(
                            memory = result.memory,
                            isSelected = false,
                            inSelectionMode = false,
                            onClick = { onOpenMemory(result.memory.id) },
                            onLongClick = {},
                            onToggleFavorite = { onToggleFavorite(result.memory) }
                        )
                    }
                }
            }
        }
    }
}
