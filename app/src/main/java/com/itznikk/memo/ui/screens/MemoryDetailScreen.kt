package com.itznikk.memo.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import com.itznikk.memo.domain.model.EntityKind
import com.itznikk.memo.domain.model.MemoryCollection
import com.itznikk.memo.domain.model.MemoryItem
import com.itznikk.memo.ui.components.LiquidGlassButton
import com.itznikk.memo.ui.components.LiquidGlassDialog
import com.itznikk.memo.ui.components.LiquidGlassIconButton
import com.itznikk.memo.ui.components.LiquidGlassTextField
import com.itznikk.memo.ui.components.MemoGlassSurface
import com.itznikk.memo.ui.components.MemoTagChip
import com.itznikk.memo.ui.theme.LocalMemoColors
import com.itznikk.memo.ui.theme.MemoShapes
import com.itznikk.memo.ui.theme.MemoSpacing
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryDetailScreen(
    memory: MemoryItem,
    collections: List<MemoryCollection>,
    relatedMemories: List<MemoryItem>,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onUpdateTitleSummary: (String, String) -> Unit,
    onMoveToCollection: (Long?) -> Unit,
    onDelete: () -> Unit,
    onOpenRelated: (Long) -> Unit
) {
    val colors = LocalMemoColors.current
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var showEditDialog by remember { mutableStateOf(false) }
    var showMoveSheet by remember { mutableStateOf(false) }

    val collectionName = collections.firstOrNull { it.id == memory.collectionId }?.name
        ?: memory.suggestedCollectionName
    val formattedDate = remember(memory.createdAt) {
        SimpleDateFormat("EEEE, MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(memory.createdAt))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MemoSpacing.md, vertical = MemoSpacing.sm)
    ) {
        // Liquid Glass Top Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (showBackButton) {
                LiquidGlassIconButton(
                    onClick = onBack,
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LiquidGlassIconButton(
                    onClick = onToggleFavorite,
                    icon = if (memory.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (memory.isFavorite) colors.auroraRose else colors.textPrimary,
                    accent = if (memory.isFavorite) colors.auroraRose else null,
                    size = 38.dp
                )
                LiquidGlassIconButton(
                    onClick = { showEditDialog = true },
                    icon = Icons.Rounded.Edit,
                    contentDescription = "Edit title and summary",
                    size = 38.dp
                )
                LiquidGlassIconButton(
                    onClick = { showMoveSheet = true },
                    icon = Icons.Rounded.DriveFileMove,
                    contentDescription = "Move collection",
                    size = 38.dp
                )
                LiquidGlassIconButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            val imgFile = memory.imagePath?.let { File(it) }?.takeIf { it.exists() }
                            if (imgFile != null) {
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imgFile)
                                type = "image/jpeg"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_TEXT, "${memory.title}\n\n${memory.summary}")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            } else {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, memory.title)
                                putExtra(Intent.EXTRA_TEXT, "${memory.title}\n\n${memory.combinedSearchText}")
                            }
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share memory"))
                    },
                    icon = Icons.Rounded.Share,
                    contentDescription = "Share",
                    size = 38.dp
                )
                LiquidGlassIconButton(
                    onClick = onDelete,
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete",
                    tint = colors.danger,
                    accent = colors.danger,
                    size = 38.dp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Metadata pills
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MemoTagChip(label = memory.memoryType.label, selected = true, accent = colors.auroraBlue)
            if (!collectionName.isNullOrBlank()) {
                MemoTagChip(label = collectionName, selected = true, accent = colors.auroraIris)
            }
            if (memory.sourceAppName.isNotBlank()) {
                MemoTagChip(label = memory.sourceAppName)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = memory.title,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = formattedDate,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted
        )

        if (!memory.sourceUrl.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            MemoGlassSurface(
                shape = MemoShapes.compact,
                elevated = true,
                accentTint = colors.auroraBlue,
                borderColor = colors.auroraBlue.copy(alpha = 0.50f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MemoShapes.compact)
                    .clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(memory.sourceUrl)))
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = memory.sourceUrl,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.auroraBlue,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.OpenInNew, contentDescription = "Open URL", tint = colors.auroraBlue, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Original captured screenshot / image
        val imgFile = memory.imagePath?.let { File(it) }?.takeIf { it.exists() }
        if (imgFile != null) {
            Spacer(modifier = Modifier.height(MemoSpacing.md))
            MemoGlassSurface(shape = MemoShapes.card, elevated = true) {
                AsyncImage(
                    model = imgFile,
                    contentDescription = memory.title,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MemoShapes.card)
                )
            }
        }

        if (memory.summary.isNotBlank()) {
            Spacer(modifier = Modifier.height(MemoSpacing.md))
            MemoGlassSurface(elevated = true, accentTint = colors.auroraMint) {
                Column(modifier = Modifier.padding(MemoSpacing.md)) {
                    Text(
                        text = "Summary",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.auroraMint
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = memory.summary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary
                    )
                }
            }
        }

        if (memory.extractedEntities.isNotEmpty()) {
            Spacer(modifier = Modifier.height(MemoSpacing.md))
            Text(
                text = "Extracted Details",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                memory.extractedEntities.forEach { entity ->
                    MemoTagChip(
                        label = "${entity.kind.name.lowercase().replaceFirstChar { it.uppercase() }}: ${entity.value}",
                        selected = entity.kind == EntityKind.DATE || entity.kind == EntityKind.PRICE,
                        accent = colors.auroraMint,
                        onClick = {
                            clipboard.setText(AnnotatedString(entity.value))
                        }
                    )
                }
            }
        }

        val fullText = listOf(memory.ocrText, memory.accessibilityText, memory.rawText)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("\n\n")

        if (fullText.isNotBlank()) {
            Spacer(modifier = Modifier.height(MemoSpacing.md))
            MemoGlassSurface {
                Column(modifier = Modifier.padding(MemoSpacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recognized Text (OCR & Context)",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        LiquidGlassIconButton(
                            onClick = { clipboard.setText(AnnotatedString(fullText)) },
                            icon = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy text",
                            tint = colors.textSecondary,
                            size = 34.dp
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = fullText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                }
            }
        }

        if (relatedMemories.isNotEmpty()) {
            Spacer(modifier = Modifier.height(MemoSpacing.lg))
            Text(
                text = "Related Memories",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                relatedMemories.forEach { related ->
                    MemoGlassSurface(
                        elevated = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MemoShapes.card)
                            .clickable { onOpenRelated(related.id) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = related.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            if (related.summary.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = related.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(MemoSpacing.xxl))
    }

    if (showEditDialog) {
        var editTitle by remember(memory.id) { mutableStateOf(memory.title) }
        var editSummary by remember(memory.id) { mutableStateOf(memory.summary) }
        LiquidGlassDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = "Title",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LiquidGlassTextField(
                        value = editSummary,
                        onValueChange = { editSummary = it },
                        label = "Summary",
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                LiquidGlassButton(
                    onClick = {
                        onUpdateTitleSummary(editTitle, editSummary)
                        showEditDialog = false
                    }
                ) {
                    Text("Save", style = MaterialTheme.typography.labelLarge, color = colors.onAccentPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showMoveSheet) {
        MoveToCollectionBottomSheet(
            collections = collections,
            onSelectCollection = { colId ->
                onMoveToCollection(colId)
                showMoveSheet = false
            },
            onDismiss = { showMoveSheet = false }
        )
    }
}
