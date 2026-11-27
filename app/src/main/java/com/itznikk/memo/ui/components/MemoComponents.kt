package com.itznikk.memo.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.itznikk.memo.domain.model.AiProcessingStatus
import com.itznikk.memo.domain.model.MemoryCollection
import com.itznikk.memo.domain.model.MemoryItem
import com.itznikk.memo.domain.model.MemoryType
import com.itznikk.memo.ui.theme.LocalMemoColors
import com.itznikk.memo.ui.theme.MemoMotion
import com.itznikk.memo.ui.theme.MemoShapes
import com.itznikk.memo.ui.theme.MemoSpacing
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MemoAuroraBackdrop(
    modifier: Modifier = Modifier
) {
    val colors = LocalMemoColors.current
    val transition = rememberInfiniteTransition(label = "aurora_ambient")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_drift"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val alphaScale = if (colors.isDark) 0.14f else 0.10f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.auroraMint.copy(alpha = alphaScale), Color.Transparent),
                center = Offset(w * (0.22f + 0.14f * drift), h * 0.08f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * (0.22f + 0.14f * drift), h * 0.08f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.auroraIris.copy(alpha = alphaScale * 0.9f), Color.Transparent),
                center = Offset(w * (0.82f - 0.12f * drift), h * 0.14f),
                radius = w * 0.58f
            ),
            radius = w * 0.58f,
            center = Offset(w * (0.82f - 0.12f * drift), h * 0.14f)
        )
    }
}

@Composable
fun MemoGlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = MemoShapes.card,
    elevated: Boolean = false,
    borderColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalMemoColors.current
    val bg = if (elevated) colors.surfaceElevated else colors.surface
    val border = borderColor ?: colors.hairline

    Surface(
        modifier = modifier,
        shape = shape,
        color = bg,
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
        border = BorderStroke(0.8.dp, border)
    ) {
        Box(content = content)
    }
}

@Composable
fun MemoTagChip(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accent: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalMemoColors.current
    val resolvedAccent = accent ?: colors.accentPrimary
    val bgColor by animateColorAsState(
        targetValue = if (selected) resolvedAccent.copy(alpha = 0.18f) else colors.surfaceElevated,
        animationSpec = MemoMotion.standardTween(200),
        label = "chip_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) resolvedAccent else colors.textSecondary,
        animationSpec = MemoMotion.standardTween(200),
        label = "chip_fg"
    )

    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = MemoShapes.pill,
        color = bgColor,
        border = BorderStroke(
            0.8.dp,
            if (selected) resolvedAccent.copy(alpha = 0.45f) else colors.hairline
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun MemoFloatingBottomBar(
    items: List<NavDestinationItem>,
    selectedRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMemoColors.current
    val haptics = LocalHapticFeedback.current
    val selectedIndex = items.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = MemoSpacing.md, vertical = MemoSpacing.xs),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MemoShapes.pill,
            color = colors.surfaceGlass,
            shadowElevation = if (colors.isDark) 12.dp else 10.dp,
            border = BorderStroke(0.8.dp, colors.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == selectedIndex
                        val itemScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.04f else 1f,
                            animationSpec = MemoMotion.expressiveSpring,
                            label = "nav_scale_$index"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) colors.accentPrimary else colors.textSecondary,
                            animationSpec = MemoMotion.standardTween(220),
                            label = "nav_tint_$index"
                        )
                        val pillBg by animateColorAsState(
                            targetValue = if (isSelected) colors.accentPrimary.copy(alpha = 0.14f) else Color.Transparent,
                            animationSpec = MemoMotion.standardTween(220),
                            label = "nav_pill_$index"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(MemoShapes.pill)
                                .background(pillBg)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (!isSelected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(item.route)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.scale(itemScale)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = iconTint,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = iconTint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryPreviewCard(
    memory: MemoryItem,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMemoColors.current
    val dateStr = remember(memory.createdAt) {
        SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(memory.createdAt))
    }
    val cardBorder = if (isSelected) colors.accentPrimary else colors.hairline
    val thumbPath = memory.thumbnailPath ?: memory.imagePath

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MemoShapes.card)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = MemoShapes.card,
        color = if (isSelected) colors.accentPrimary.copy(alpha = 0.08f) else colors.surface,
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
        border = BorderStroke(if (isSelected) 1.5.dp else 0.8.dp, cardBorder)
    ) {
        Column(modifier = Modifier.padding(MemoSpacing.md)) {
            // Top source & status row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = memoryTypeIcon(memory.memoryType),
                        contentDescription = null,
                        tint = colors.auroraBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = memory.sourceAppName.ifBlank { memory.memoryType.label },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "· $dateStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1
                    )
                }

                if (inSelectionMode) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = if (isSelected) "Selected" else "Select",
                        tint = if (isSelected) colors.accentPrimary else colors.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (memory.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (memory.isFavorite) colors.auroraRose else colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Type-adapted content preview
            when {
                !thumbPath.isNullOrBlank() && File(thumbPath).exists() &&
                    (memory.memoryType == MemoryType.SCREENSHOT || memory.memoryType == MemoryType.IMAGE) -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        AsyncImage(
                            model = File(thumbPath),
                            contentDescription = memory.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(84.dp)
                                .aspectRatio(0.75f)
                                .clip(MemoShapes.compact)
                                .border(0.6.dp, colors.hairline, MemoShapes.compact)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = memory.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (memory.summary.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = memory.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                memory.memoryType == MemoryType.TEXT_SNIPPET -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MemoShapes.compact)
                            .background(colors.surfaceElevated)
                            .padding(12.dp)
                    ) {
                        Column {
                            Text(
                                text = memory.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = memory.rawText.ifBlank { memory.summary },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                else -> {
                    Text(
                        text = memory.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!memory.sourceUrl.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = memory.sourceUrl,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.auroraBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (memory.summary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = memory.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (memory.aiStatus == AiProcessingStatus.PENDING || memory.aiStatus == AiProcessingStatus.PROCESSING) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(MemoShapes.pill),
                    color = colors.auroraMint,
                    trackColor = colors.surfaceElevated
                )
            } else if (memory.keywords.isNotEmpty() || memory.suggestedCollectionName != null) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    memory.suggestedCollectionName?.let { colName ->
                        MemoTagChip(
                            label = colName,
                            selected = true,
                            accent = colors.auroraIris
                        )
                    }
                    memory.keywords.take(3).forEach { kw ->
                        MemoTagChip(label = "#$kw")
                    }
                }
            }
        }
    }
}

@Composable
fun CollectionMosaicCard(
    collection: MemoryCollection,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMemoColors.current
    val accent = Color(collection.accentColorHex)

    MemoGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MemoShapes.card)
            .clickable(onClick = onClick),
        borderColor = accent.copy(alpha = 0.25f)
    ) {
        Column(modifier = Modifier.padding(MemoSpacing.sm)) {
            // Cover mosaic or procedural aurora treatment
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .clip(MemoShapes.compact)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.24f),
                                colors.surfaceElevated
                            )
                        )
                    )
            ) {
                val validThumbs = collection.previewThumbnails.filter { File(it).exists() }
                if (validThumbs.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        validThumbs.take(3).forEach { path ->
                            AsyncImage(
                                model = File(path),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = collection.name,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${collection.memoryCount} ${if (collection.memoryCount == 1) "memory" else "memories"}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
fun MemoEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalMemoColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MemoSpacing.xl, vertical = MemoSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(colors.auroraMint.copy(alpha = 0.22f), colors.surfaceElevated)
                    )
                )
                .border(0.8.dp, colors.hairline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accentPrimary,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(MemoSpacing.md))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(MemoSpacing.md))
            Surface(
                shape = MemoShapes.pill,
                color = colors.accentPrimary,
                modifier = Modifier.clickable(onClick = onAction)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onAccentPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}

fun memoryTypeIcon(type: MemoryType): ImageVector = when (type) {
    MemoryType.SCREENSHOT -> Icons.Rounded.Screenshot
    MemoryType.ARTICLE -> Icons.Rounded.Description
    MemoryType.WEBSITE -> Icons.Rounded.Language
    MemoryType.TEXT_SNIPPET -> Icons.Rounded.FormatQuote
    MemoryType.IMAGE -> Icons.Rounded.PhotoLibrary
    MemoryType.DOCUMENT -> Icons.Rounded.Bookmark
    MemoryType.SHARED -> Icons.Rounded.AutoAwesome
}
