package com.itznikk.memo.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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

/**
 * Multi-layered animated liquid-aurora ambient mesh that sits behind all screens
 * so translucent Liquid Glass surfaces refract rich organic depth.
 */
@Composable
fun MemoAuroraBackdrop(
    modifier: Modifier = Modifier
) {
    val colors = LocalMemoColors.current
    val transition = rememberInfiniteTransition(label = "liquid_aurora_ambient")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_drift"
    )
    val driftB by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_drift_b"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val alphaScale = if (colors.isDark) 0.24f else 0.22f

        // Top-left luminous mint orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.auroraMint.copy(alpha = alphaScale), Color.Transparent),
                center = Offset(w * (0.16f + 0.16f * drift), h * (0.08f + 0.04f * driftB)),
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = Offset(w * (0.16f + 0.16f * drift), h * (0.08f + 0.04f * driftB))
        )
        // Top-right iris orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.auroraIris.copy(alpha = alphaScale * 0.92f), Color.Transparent),
                center = Offset(w * (0.86f - 0.14f * drift), h * (0.18f + 0.05f * drift)),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * (0.86f - 0.14f * drift), h * (0.18f + 0.05f * drift))
        )
        // Mid-left sapphire refraction orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.auroraBlue.copy(alpha = alphaScale * 0.78f), Color.Transparent),
                center = Offset(w * (0.20f + 0.12f * driftB), h * (0.56f - 0.06f * drift)),
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = Offset(w * (0.20f + 0.12f * driftB), h * (0.56f - 0.06f * drift))
        )
        // Lower-right rose caustic orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.auroraRose.copy(alpha = alphaScale * 0.65f), Color.Transparent),
                center = Offset(w * (0.82f - 0.10f * driftB), h * (0.84f - 0.05f * drift)),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * (0.82f - 0.10f * driftB), h * (0.84f - 0.05f * drift))
        )
    }
}

/**
 * Core Liquid Glass container with translucent frosted body, directional specular top sheen,
 * and diagonal refractive rim lighting.
 */
@Composable
fun MemoGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MemoShapes.card,
    elevated: Boolean = false,
    borderColor: Color? = null,
    accentTint: Color? = null,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalMemoColors.current
    val baseFill = if (elevated) colors.surfaceElevated else colors.surface
    val topGlaze = if (elevated) colors.glassElevatedTop else colors.glassFillTop
    val bottomGlaze = if (elevated) colors.glassElevatedBottom else colors.glassFillBottom

    val rimBrush = if (borderColor != null) {
        Brush.linearGradient(
            colors = listOf(
                borderColor.copy(alpha = 0.85f),
                colors.glassRimLight.copy(alpha = 0.45f),
                borderColor.copy(alpha = 0.35f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                colors.glassRimLight,
                colors.hairline,
                colors.glassRimShadow,
                colors.glassRimLight.copy(alpha = 0.4f)
            )
        )
    }

    val shadowColor = if (colors.isDark) Color(0x66000000) else Color(0x22234078)

    Box(
        modifier = modifier
            .shadow(
                elevation = if (elevated) 10.dp else 6.dp,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
                clip = false
            )
            .clip(shape)
            .background(baseFill)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        topGlaze.copy(alpha = if (colors.isDark) 0.16f else 0.52f),
                        bottomGlaze.copy(alpha = if (colors.isDark) 0.06f else 0.22f)
                    )
                )
            )
            .then(
                if (accentTint != null) {
                    Modifier.background(
                        Brush.linearGradient(
                            colors = listOf(
                                accentTint.copy(alpha = if (colors.isDark) 0.18f else 0.14f),
                                Color.Transparent
                            )
                        )
                    )
                } else {
                    Modifier
                }
            )
            .drawBehind {
                // Soft top liquid-glass specular sheen
                val sheenHeight = (size.height * 0.36f).coerceAtMost(72.dp.toPx())
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.glassSpecular.copy(alpha = if (colors.isDark) 0.22f else 0.55f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = sheenHeight
                    ),
                    size = Size(size.width, sheenHeight),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                )
            }
            .border(width = borderWidth, brush = rimBrush, shape = shape),
        content = content
    )
}

/**
 * Luminous Liquid Glass primary/secondary pill button.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color? = null,
    filled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val colors = LocalMemoColors.current
    val resolvedAccent = accent ?: colors.accentPrimary
    val effectiveAlpha = if (enabled) 1f else 0.45f

    val bgBrush = if (filled) {
        Brush.linearGradient(
            colors = listOf(
                resolvedAccent.copy(alpha = 0.92f * effectiveAlpha),
                resolvedAccent.copy(alpha = 0.72f * effectiveAlpha)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                colors.surfaceElevated.copy(alpha = 0.85f * effectiveAlpha),
                colors.surface.copy(alpha = 0.72f * effectiveAlpha)
            )
        )
    }

    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (filled) 0.65f else 0.45f),
            resolvedAccent.copy(alpha = 0.45f)
        )
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = if (filled && enabled) 8.dp else 3.dp,
                shape = MemoShapes.pill,
                ambientColor = resolvedAccent.copy(alpha = 0.35f),
                spotColor = resolvedAccent.copy(alpha = 0.35f),
                clip = false
            )
            .clip(MemoShapes.pill)
            .background(bgBrush)
            .border(1.dp, rimBrush, MemoShapes.pill)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

/**
 * Circular Liquid Glass icon button for headers and toolbars.
 */
@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    accent: Color? = null,
    size: Dp = 42.dp
) {
    val colors = LocalMemoColors.current
    MemoGlassSurface(
        shape = CircleShape,
        elevated = true,
        accentTint = accent,
        borderColor = accent?.copy(alpha = 0.55f),
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint ?: colors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Frosted Liquid Glass TextField wrapper for search, composer, and dialogs.
 */
@Composable
fun LiquidGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    label: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    shape: Shape = MemoShapes.compact,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val colors = LocalMemoColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder?.let { { Text(it, color = colors.textMuted) } },
        label = label?.let { { Text(it) } },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = shape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceElevated.copy(alpha = if (colors.isDark) 0.72f else 0.88f),
            unfocusedContainerColor = colors.surface.copy(alpha = if (colors.isDark) 0.62f else 0.78f),
            focusedBorderColor = colors.accentPrimary.copy(alpha = 0.85f),
            unfocusedBorderColor = colors.glassRimLight.copy(alpha = if (colors.isDark) 0.34f else 0.72f),
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            cursorColor = colors.accentPrimary
        ),
        modifier = modifier
    )
}

/**
 * Frosted Liquid Glass Bottom Sheet with glowing rim and translucent canvas.
 */
@Composable
fun LiquidGlassBottomSheet(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalMemoColors.current
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = colors.glassSheet,
        scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.58f else 0.34f),
        shape = MemoShapes.sheet,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 10.dp)
                    .width(44.dp)
                    .height(4.5.dp)
                    .clip(MemoShapes.pill)
                    .background(colors.glassRimLight.copy(alpha = 0.65f))
            )
        }
    ) {
        content()
    }
}

/**
 * Frosted Liquid Glass AlertDialog.
 */
@Composable
fun LiquidGlassDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null
) {
    val colors = LocalMemoColors.current
    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = colors.glassSheet,
        shape = MemoShapes.dialog,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = title,
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton
    )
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
        targetValue = if (selected) {
            resolvedAccent.copy(alpha = if (colors.isDark) 0.24f else 0.18f)
        } else {
            colors.surfaceElevated.copy(alpha = if (colors.isDark) 0.68f else 0.78f)
        },
        animationSpec = MemoMotion.standardTween(200),
        label = "chip_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            if (colors.isDark) resolvedAccent else resolvedAccent
        } else {
            colors.textSecondary
        },
        animationSpec = MemoMotion.standardTween(200),
        label = "chip_fg"
    )

    val rimBrush = Brush.linearGradient(
        colors = if (selected) {
            listOf(resolvedAccent.copy(alpha = 0.78f), colors.glassRimLight.copy(alpha = 0.55f))
        } else {
            listOf(colors.glassRimLight.copy(alpha = 0.55f), colors.hairline)
        }
    )

    Box(
        modifier = modifier
            .clip(MemoShapes.pill)
            .background(bgColor)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.glassSpecular.copy(alpha = if (colors.isDark) 0.14f else 0.45f),
                        Color.Transparent
                    )
                )
            )
            .border(0.9.dp, rimBrush, MemoShapes.pill)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

/**
 * Floating Liquid Glass navigation capsule with refractive specular rim
 * and luminous active glass pill indicator.
 */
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
        MemoGlassSurface(
            shape = MemoShapes.pill,
            elevated = true,
            borderWidth = 1.1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == selectedIndex
                        val itemScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.05f else 1f,
                            animationSpec = MemoMotion.expressiveSpring,
                            label = "nav_scale_$index"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) colors.accentPrimary else colors.textSecondary,
                            animationSpec = MemoMotion.standardTween(220),
                            label = "nav_tint_$index"
                        )
                        val pillBg by animateColorAsState(
                            targetValue = if (isSelected) {
                                colors.accentPrimary.copy(alpha = if (colors.isDark) 0.20f else 0.16f)
                            } else {
                                Color.Transparent
                            },
                            animationSpec = MemoMotion.standardTween(220),
                            label = "nav_pill_$index"
                        )
                        val pillBorder by animateColorAsState(
                            targetValue = if (isSelected) {
                                colors.accentPrimary.copy(alpha = 0.50f)
                            } else {
                                Color.Transparent
                            },
                            animationSpec = MemoMotion.standardTween(220),
                            label = "nav_pill_border_$index"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(MemoShapes.pill)
                                .background(pillBg)
                                .border(0.9.dp, pillBorder, MemoShapes.pill)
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
                                    modifier = Modifier.size(22.dp)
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
    val thumbPath = memory.thumbnailPath ?: memory.imagePath

    MemoGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MemoShapes.card)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = MemoShapes.card,
        elevated = isSelected,
        borderColor = if (isSelected) colors.accentPrimary else null,
        accentTint = if (isSelected) colors.accentPrimary else null,
        borderWidth = if (isSelected) 1.5.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(MemoSpacing.md)) {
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
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(colors.auroraBlue.copy(alpha = 0.16f))
                            .border(0.7.dp, colors.auroraBlue.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = memoryTypeIcon(memory.memoryType),
                            contentDescription = null,
                            tint = colors.auroraBlue,
                            modifier = Modifier.size(13.dp)
                        )
                    }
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

            Spacer(modifier = Modifier.height(10.dp))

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
                                .width(86.dp)
                                .aspectRatio(0.75f)
                                .clip(MemoShapes.compact)
                                .border(0.9.dp, colors.glassRimLight.copy(alpha = 0.55f), MemoShapes.compact)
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
                            .background(colors.surfaceElevated.copy(alpha = if (colors.isDark) 0.55f else 0.70f))
                            .border(0.8.dp, colors.hairline, MemoShapes.compact)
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
                        .height(3.dp)
                        .clip(MemoShapes.pill),
                    color = colors.auroraMint,
                    trackColor = colors.surfaceElevated.copy(alpha = 0.55f)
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
        borderColor = accent.copy(alpha = 0.42f),
        accentTint = accent
    ) {
        Column(modifier = Modifier.padding(MemoSpacing.sm)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .clip(MemoShapes.compact)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.30f),
                                colors.surfaceElevated.copy(alpha = 0.45f)
                            )
                        )
                    )
                    .border(0.8.dp, colors.glassRimLight.copy(alpha = 0.38f), MemoShapes.compact)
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
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.22f))
                                .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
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
    MemoGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = MemoSpacing.md),
        elevated = false,
        accentTint = colors.auroraBlue
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MemoSpacing.lg, vertical = MemoSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(colors.auroraMint.copy(alpha = 0.30f), colors.surfaceElevated.copy(alpha = 0.55f))
                        )
                    )
                    .border(1.dp, colors.glassRimLight.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accentPrimary,
                    modifier = Modifier.size(30.dp)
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
                LiquidGlassButton(onClick = onAction) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onAccentPrimary
                    )
                }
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
