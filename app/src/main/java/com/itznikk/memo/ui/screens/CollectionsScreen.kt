package com.itznikk.memo.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itznikk.memo.domain.model.MemoryCollection
import com.itznikk.memo.domain.model.MemoryItem
import com.itznikk.memo.ui.MemoMainUiState
import com.itznikk.memo.ui.components.CollectionMosaicCard
import com.itznikk.memo.ui.components.LiquidGlassButton
import com.itznikk.memo.ui.components.LiquidGlassDialog
import com.itznikk.memo.ui.components.LiquidGlassIconButton
import com.itznikk.memo.ui.components.LiquidGlassTextField
import com.itznikk.memo.ui.components.MemoEmptyState
import com.itznikk.memo.ui.components.MemoGlassSurface
import com.itznikk.memo.ui.components.MemoryPreviewCard
import com.itznikk.memo.ui.theme.LocalMemoColors
import com.itznikk.memo.ui.theme.MemoShapes
import com.itznikk.memo.ui.theme.MemoSpacing

@Composable
fun CollectionsScreen(
    uiState: MemoMainUiState,
    columns: Int,
    onSelectCollection: (Long?) -> Unit,
    onCreateCollection: (String, String, Long) -> Unit,
    onRenameCollection: (Long, String, String) -> Unit,
    onMergeCollection: (Long, Long) -> Unit,
    onDeleteCollection: (Long) -> Unit,
    onOpenMemory: (Long) -> Unit,
    onToggleFavorite: (MemoryItem) -> Unit,
    onToggleSelectMemory: (Long) -> Unit,
    bottomContentPadding: Dp
) {
    val colors = LocalMemoColors.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf<MemoryCollection?>(null) }
    var showMergeDialog by remember { mutableStateOf<MemoryCollection?>(null) }

    val activeCollection = uiState.activeCollection

    if (activeCollection != null) {
        val colMemories = remember(uiState.memories, activeCollection.id) {
            uiState.memories.filter { it.collectionId == activeCollection.id }
        }
        val inSelection = uiState.selectedMemoryIds.isNotEmpty()

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = MemoSpacing.md,
                end = MemoSpacing.md,
                top = MemoSpacing.sm,
                bottom = bottomContentPadding + MemoSpacing.lg
            ),
            horizontalArrangement = Arrangement.spacedBy(MemoSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MemoSpacing.sm)
        ) {
            item(span = { GridItemSpan(columns) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        LiquidGlassIconButton(
                            onClick = { onSelectCollection(null) },
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                        Column {
                            Text(
                                text = activeCollection.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = activeCollection.description.ifBlank { "${colMemories.size} memories" },
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LiquidGlassIconButton(
                            onClick = { showRenameDialog = activeCollection },
                            icon = Icons.Rounded.Edit,
                            contentDescription = "Rename",
                            size = 38.dp
                        )
                        LiquidGlassIconButton(
                            onClick = { showMergeDialog = activeCollection },
                            icon = Icons.Rounded.MergeType,
                            contentDescription = "Merge collection",
                            size = 38.dp
                        )
                        if (!activeCollection.isSystem) {
                            LiquidGlassIconButton(
                                onClick = { onDeleteCollection(activeCollection.id) },
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete collection",
                                tint = colors.danger,
                                accent = colors.danger,
                                size = 38.dp
                            )
                        }
                    }
                }
            }

            if (colMemories.isEmpty()) {
                item(span = { GridItemSpan(columns) }) {
                    MemoEmptyState(
                        icon = Icons.Rounded.FolderCopy,
                        title = "Nothing in ${activeCollection.name}",
                        subtitle = "Captured memories matching this topic will appear here automatically."
                    )
                }
            } else {
                items(colMemories, key = { it.id }) { memory ->
                    MemoryPreviewCard(
                        memory = memory,
                        isSelected = memory.id in uiState.selectedMemoryIds,
                        inSelectionMode = inSelection,
                        onClick = {
                            if (inSelection) onToggleSelectMemory(memory.id) else onOpenMemory(memory.id)
                        },
                        onLongClick = { onToggleSelectMemory(memory.id) },
                        onToggleFavorite = { onToggleFavorite(memory) }
                    )
                }
            }
        }
    } else {
        val gridCols = (columns + 1).coerceAtMost(4)
        LazyVerticalGrid(
            columns = GridCells.Fixed(gridCols),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = MemoSpacing.md,
                end = MemoSpacing.md,
                top = MemoSpacing.sm,
                bottom = bottomContentPadding + MemoSpacing.lg
            ),
            horizontalArrangement = Arrangement.spacedBy(MemoSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MemoSpacing.sm)
        ) {
            item(span = { GridItemSpan(gridCols) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Collections",
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Auto-organized spaces for your captures",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                    LiquidGlassButton(onClick = { showCreateDialog = true }) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            tint = colors.onAccentPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "New",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onAccentPrimary
                        )
                    }
                }
            }

            items(uiState.collections, key = { it.id }) { collection ->
                CollectionMosaicCard(
                    collection = collection,
                    onClick = { onSelectCollection(collection.id) }
                )
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        val palette = listOf(0xFF7CF7D4L, 0xFF63B3FFL, 0xFFB88BFFL, 0xFFFF9A62L, 0xFFF5A6E6L)
        val chosenColor = remember { palette.first() }

        LiquidGlassDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Collection name",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LiquidGlassTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = "Description (optional)",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                LiquidGlassButton(
                    onClick = {
                        onCreateCollection(name, desc, chosenColor)
                        showCreateDialog = false
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text("Create", style = MaterialTheme.typography.labelLarge, color = colors.onAccentPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    showRenameDialog?.let { target ->
        var name by remember(target.id) { mutableStateOf(target.name) }
        var desc by remember(target.id) { mutableStateOf(target.description) }
        LiquidGlassDialog(
            onDismissRequest = { showRenameDialog = null },
            title = { Text("Rename Collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Name",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LiquidGlassTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = "Description",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                LiquidGlassButton(
                    onClick = {
                        onRenameCollection(target.id, name, desc)
                        showRenameDialog = null
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text("Save", style = MaterialTheme.typography.labelLarge, color = colors.onAccentPrimary)
                }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = null }) { Text("Cancel") } }
        )
    }

    showMergeDialog?.let { source ->
        val targets = uiState.collections.filter { it.id != source.id }
        LiquidGlassDialog(
            onDismissRequest = { showMergeDialog = null },
            title = { Text("Merge \"${source.name}\" into...") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    targets.forEach { target ->
                        MemoGlassSurface(
                            shape = MemoShapes.compact,
                            elevated = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MemoShapes.compact)
                                .clickable {
                                    onMergeCollection(source.id, target.id)
                                    showMergeDialog = null
                                }
                        ) {
                            Text(
                                text = "${target.name} (${target.memoryCount})",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showMergeDialog = null }) { Text("Cancel") } }
        )
    }
}
