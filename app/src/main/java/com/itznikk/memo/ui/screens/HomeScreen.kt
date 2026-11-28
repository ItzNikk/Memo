package com.itznikk.memo.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itznikk.memo.capture.CaptureBridge
import com.itznikk.memo.domain.model.MemoryCollection
import com.itznikk.memo.domain.model.MemoryItem
import com.itznikk.memo.ui.MemoMainUiState
import com.itznikk.memo.ui.components.LiquidGlassBottomSheet
import com.itznikk.memo.ui.components.LiquidGlassButton
import com.itznikk.memo.ui.components.LiquidGlassIconButton
import com.itznikk.memo.ui.components.LiquidGlassTextField
import com.itznikk.memo.ui.components.MemoEmptyState
import com.itznikk.memo.ui.components.MemoGlassSurface
import com.itznikk.memo.ui.components.MemoTagChip
import com.itznikk.memo.ui.components.MemoryPreviewCard
import com.itznikk.memo.ui.theme.LocalMemoColors
import com.itznikk.memo.ui.theme.MemoShapes
import com.itznikk.memo.ui.theme.MemoSpacing

@Composable
fun HomeScreen(
    uiState: MemoMainUiState,
    columns: Int,
    onOpenMemory: (Long) -> Unit,
    onToggleSelectMemory: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onToggleFavorite: (MemoryItem) -> Unit,
    onDeleteSelected: () -> Unit,
    onMoveSelectedToCollection: (Long?) -> Unit,
    onCreateQuickNote: (String, String) -> Unit,
    onImportImages: (List<android.net.Uri>) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCollection: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccessibilityGuide: () -> Unit,
    bottomContentPadding: androidx.compose.ui.unit.Dp
) {
    val colors = LocalMemoColors.current
    var showQuickNoteSheet by remember { mutableStateOf(false) }
    var showMoveCollectionSheet by remember { mutableStateOf(false) }
    var filterFavoritesOnly by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) onImportImages(uris)
    }

    val displayedMemories = remember(uiState.memories, filterFavoritesOnly) {
        if (filterFavoritesOnly) uiState.favorites else uiState.memories
    }

    val inSelection = uiState.selectedMemoryIds.isNotEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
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
            // Header
            item(span = { GridItemSpan(columns) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Mind Space",
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.textPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${uiState.memories.size} memories stored locally",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            if (uiState.processingCount > 0) {
                                MemoTagChip(
                                    label = "Analyzing ${uiState.processingCount}",
                                    selected = true,
                                    accent = colors.auroraMint
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassIconButton(
                            onClick = onOpenSearch,
                            icon = Icons.Rounded.Search,
                            contentDescription = "Search memories"
                        )
                        LiquidGlassIconButton(
                            onClick = onOpenSettings,
                            icon = Icons.Rounded.Settings,
                            contentDescription = "Settings"
                        )
                    }
                }
            }

            // Accessibility setup prompt when disconnected
            if (!uiState.accessibilityConnected) {
                item(span = { GridItemSpan(columns) }) {
                    MemoGlassSurface(
                        elevated = true,
                        borderColor = colors.auroraMint.copy(alpha = 0.55f),
                        accentTint = colors.auroraMint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MemoShapes.card)
                            .clickable(onClick = onOpenAccessibilityGuide)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(MemoSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Enable System-Wide Capture",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Activate Memo's capture service to save any screen via edge swipe, floating pill, or Quick Settings.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            LiquidGlassButton(onClick = onOpenAccessibilityGuide) {
                                Text(
                                    text = "Set up",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.onAccentPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Quick Actions Strip
            item(span = { GridItemSpan(columns) }) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(MemoSpacing.xs)
                ) {
                    if (uiState.accessibilityConnected) {
                        item {
                            QuickActionPill(
                                icon = Icons.Rounded.CameraAlt,
                                label = "Capture Screen",
                                accent = colors.auroraMint,
                                onClick = { CaptureBridge.requestCapture("home_button") }
                            )
                        }
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Rounded.EditNote,
                            label = "Quick Note",
                            accent = colors.auroraBlue,
                            onClick = { showQuickNoteSheet = true }
                        )
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Rounded.PhotoLibrary,
                            label = "Import Images",
                            accent = colors.auroraIris,
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                    }
                    item {
                        MemoTagChip(
                            label = if (filterFavoritesOnly) "Favorites Only" else "All Memories",
                            selected = filterFavoritesOnly,
                            accent = colors.auroraRose,
                            onClick = { filterFavoritesOnly = !filterFavoritesOnly }
                        )
                    }
                }
            }

            // Smart Collections Suggestions Strip
            val activeCollections = uiState.collections.filter { it.memoryCount > 0 }.take(6)
            if (activeCollections.isNotEmpty() && !filterFavoritesOnly) {
                item(span = { GridItemSpan(columns) }) {
                    Column {
                        Text(
                            text = "Smart Collections",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(activeCollections, key = { it.id }) { col ->
                                MemoTagChip(
                                    label = "${col.name} · ${col.memoryCount}",
                                    selected = false,
                                    onClick = { onOpenCollection(col.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Multi-selection action bar
            if (inSelection) {
                item(span = { GridItemSpan(columns) }) {
                    MemoGlassSurface(
                        elevated = true,
                        borderColor = colors.accentPrimary.copy(alpha = 0.60f),
                        accentTint = colors.accentPrimary
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LiquidGlassIconButton(
                                    onClick = onClearSelection,
                                    icon = Icons.Rounded.Close,
                                    contentDescription = "Clear selection",
                                    size = 36.dp
                                )
                                Text(
                                    text = "${uiState.selectedMemoryIds.size} selected",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LiquidGlassIconButton(
                                    onClick = { showMoveCollectionSheet = true },
                                    icon = Icons.Rounded.DriveFileMove,
                                    contentDescription = "Move to collection",
                                    tint = colors.auroraBlue,
                                    accent = colors.auroraBlue,
                                    size = 38.dp
                                )
                                LiquidGlassIconButton(
                                    onClick = onDeleteSelected,
                                    icon = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete selected",
                                    tint = colors.danger,
                                    accent = colors.danger,
                                    size = 38.dp
                                )
                            }
                        }
                    }
                }
            }

            // Memories Feed or Empty State
            if (displayedMemories.isEmpty()) {
                item(span = { GridItemSpan(columns) }) {
                    MemoEmptyState(
                        icon = Icons.Rounded.AutoAwesome,
                        title = if (filterFavoritesOnly) "No favorite memories yet" else "Your Mind Space is ready",
                        subtitle = if (filterFavoritesOnly) {
                            "Tap the heart on any memory to pin it here."
                        } else {
                            "Capture from any app using your edge swipe or Quick Settings tile, share content to Memo, or add a quick note."
                        },
                        actionLabel = if (filterFavoritesOnly) "Show all" else "Create Quick Note",
                        onAction = {
                            if (filterFavoritesOnly) filterFavoritesOnly = false else showQuickNoteSheet = true
                        }
                    )
                }
            } else {
                items(
                    items = displayedMemories,
                    key = { it.id }
                ) { memory ->
                    val isSelected = memory.id in uiState.selectedMemoryIds
                    MemoryPreviewCard(
                        memory = memory,
                        isSelected = isSelected,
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
    }

    if (showQuickNoteSheet) {
        QuickNoteBottomSheet(
            onDismiss = { showQuickNoteSheet = false },
            onSave = { title, body ->
                onCreateQuickNote(title, body)
                showQuickNoteSheet = false
            }
        )
    }

    if (showMoveCollectionSheet) {
        MoveToCollectionBottomSheet(
            collections = uiState.collections,
            onSelectCollection = { colId ->
                onMoveSelectedToCollection(colId)
                showMoveCollectionSheet = false
            },
            onDismiss = { showMoveCollectionSheet = false }
        )
    }
}

@Composable
private fun QuickActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val colors = LocalMemoColors.current
    MemoGlassSurface(
        shape = MemoShapes.pill,
        elevated = true,
        borderColor = accent.copy(alpha = 0.55f),
        accentTint = accent,
        modifier = Modifier
            .clip(MemoShapes.pill)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun QuickNoteBottomSheet(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val colors = LocalMemoColors.current
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    LiquidGlassBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MemoSpacing.lg)
                .padding(bottom = MemoSpacing.xl)
        ) {
            Text(
                text = "New Memory",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Automatically extracts keywords, dates, links, and assigns a smart collection.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(MemoSpacing.md))
            LiquidGlassTextField(
                value = title,
                onValueChange = { title = it },
                label = "Title (optional — auto-generated if blank)",
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(MemoSpacing.sm))
            LiquidGlassTextField(
                value = body,
                onValueChange = { body = it },
                label = "Paste text, link, idea, or reminder",
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(MemoSpacing.md))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = colors.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                LiquidGlassButton(
                    onClick = { onSave(title, body) },
                    enabled = body.isNotBlank()
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colors.onAccentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Save Memory",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onAccentPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun MoveToCollectionBottomSheet(
    collections: List<MemoryCollection>,
    onSelectCollection: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMemoColors.current
    LiquidGlassBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MemoSpacing.lg)
                .padding(bottom = MemoSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Move to Collection",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            collections.forEach { col ->
                MemoGlassSurface(
                    shape = MemoShapes.compact,
                    elevated = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MemoShapes.compact)
                        .clickable { onSelectCollection(col.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = col.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        MemoTagChip(label = "${col.memoryCount}")
                    }
                }
            }
        }
    }
}
