package com.itznikk.memo.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itznikk.memo.domain.model.ChatMessage
import com.itznikk.memo.domain.model.ChatRole
import com.itznikk.memo.domain.model.MemoryItem
import com.itznikk.memo.domain.model.ModelInstallState
import com.itznikk.memo.ui.MemoMainUiState
import com.itznikk.memo.ui.components.LiquidGlassIconButton
import com.itznikk.memo.ui.components.LiquidGlassTextField
import com.itznikk.memo.ui.components.MemoEmptyState
import com.itznikk.memo.ui.components.MemoGlassSurface
import com.itznikk.memo.ui.components.MemoTagChip
import com.itznikk.memo.ui.theme.LocalMemoColors
import com.itznikk.memo.ui.theme.MemoShapes
import com.itznikk.memo.ui.theme.MemoSpacing

@Composable
fun AskAiScreen(
    uiState: MemoMainUiState,
    onAskQuestion: (String) -> Unit,
    onCancelInference: () -> Unit,
    onClearChat: () -> Unit,
    onOpenMemory: (Long) -> Unit,
    onOpenModelManager: () -> Unit,
    bottomContentPadding: Dp
) {
    val colors = LocalMemoColors.current
    var prompt by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val installedActiveModel = uiState.models.firstOrNull {
        it.isActive && it.state == ModelInstallState.INSTALLED
    }
    val memoryById = remember(uiState.memories) { uiState.memories.associateBy { it.id } }

    val suggestedQuestions = remember(uiState.memories) {
        buildList {
            add("What did I save this week?")
            add("Summarize my recent screenshots")
            uiState.memories.firstOrNull { it.keywords.isNotEmpty() }?.let { m ->
                add("What did I save about ${m.keywords.first()}?")
            }
            add("Any addresses, prices, or dates saved?")
        }
    }

    LaunchedEffect(uiState.chatMessages.size, uiState.streamingAnswer.partialText) {
        val total = uiState.chatMessages.size + if (uiState.streamingAnswer.isGenerating) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(bottom = bottomContentPadding)
    ) {
        // Header + Model availability banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MemoSpacing.md, vertical = MemoSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ask Mind Space",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary
                )
                Text(
                    text = if (installedActiveModel != null) {
                        "Local AI: ${installedActiveModel.spec.name}"
                    } else {
                        "Offline retrieval mode · Grounded in your saved memories"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (installedActiveModel != null) colors.auroraMint else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassIconButton(
                    onClick = onOpenModelManager,
                    icon = Icons.Rounded.Tune,
                    contentDescription = "AI Models"
                )
                if (uiState.chatMessages.isNotEmpty()) {
                    LiquidGlassIconButton(
                        onClick = onClearChat,
                        icon = Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear conversation",
                        tint = colors.textSecondary
                    )
                }
            }
        }

        // Messages area
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = MemoSpacing.md, vertical = MemoSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(MemoSpacing.sm)
        ) {
            if (uiState.chatMessages.isEmpty() && !uiState.streamingAnswer.isGenerating) {
                item {
                    MemoEmptyState(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Ask anything about your memories",
                        subtitle = if (installedActiveModel == null) {
                            "Answers are strictly grounded in your locally saved screenshots, OCR text, links, and notes. Download an optional local model for generative synthesis."
                        } else {
                            "Your local model answers using retrieved memories and cites every source."
                        }
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(suggestedQuestions) { q ->
                            MemoTagChip(
                                label = q,
                                selected = false,
                                onClick = { onAskQuestion(q) }
                            )
                        }
                    }
                }
            }

            items(uiState.chatMessages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    referencedMemories = msg.referencedMemoryIds.mapNotNull { memoryById[it] },
                    onOpenMemory = onOpenMemory
                )
            }

            if (uiState.streamingAnswer.isGenerating || uiState.streamingAnswer.partialText.isNotBlank()) {
                item {
                    ChatBubble(
                        message = ChatMessage(
                            id = -1L,
                            conversationId = "default",
                            role = ChatRole.ASSISTANT,
                            content = uiState.streamingAnswer.partialText.ifBlank { "Searching local memories..." },
                            referencedMemoryIds = uiState.streamingAnswer.referencedMemories.map { it.id },
                            isGroundedRetrievalOnly = uiState.streamingAnswer.isGroundedRetrievalOnly,
                            createdAt = System.currentTimeMillis()
                        ),
                        referencedMemories = uiState.streamingAnswer.referencedMemories,
                        onOpenMemory = onOpenMemory
                    )
                }
            }
        }

        // Floating Liquid Glass composer bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MemoSpacing.md, vertical = MemoSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = "Ask about saved info...",
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (prompt.isNotBlank()) {
                            onAskQuestion(prompt)
                            prompt = ""
                        }
                    }
                ),
                shape = MemoShapes.card,
                modifier = Modifier.weight(1f)
            )

            if (uiState.streamingAnswer.isGenerating) {
                LiquidGlassIconButton(
                    onClick = onCancelInference,
                    icon = Icons.Rounded.StopCircle,
                    contentDescription = "Stop",
                    tint = colors.danger,
                    accent = colors.danger,
                    size = 48.dp
                )
            } else {
                LiquidGlassIconButton(
                    onClick = {
                        if (prompt.isNotBlank()) {
                            onAskQuestion(prompt)
                            prompt = ""
                        }
                    },
                    icon = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Ask",
                    tint = if (prompt.isNotBlank()) colors.accentPrimary else colors.textMuted,
                    accent = if (prompt.isNotBlank()) colors.accentPrimary else null,
                    size = 48.dp
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    referencedMemories: List<MemoryItem>,
    onOpenMemory: (Long) -> Unit
) {
    val colors = LocalMemoColors.current
    val isUser = message.role == ChatRole.USER

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        MemoGlassSurface(
            shape = MemoShapes.card,
            elevated = isUser,
            accentTint = if (isUser) colors.accentPrimary else colors.auroraBlue,
            borderColor = if (isUser) colors.accentPrimary.copy(alpha = 0.55f) else null,
            modifier = Modifier.fillMaxWidth(if (isUser) 0.84f else 0.96f)
        ) {
            Column(modifier = Modifier.padding(MemoSpacing.md)) {
                if (!isUser) {
                    Text(
                        text = if (message.isGroundedRetrievalOnly) "Retrieved Evidence" else "Grounded AI Response",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.auroraMint
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary
                )
            }
        }

        if (!isUser && referencedMemories.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(referencedMemories, key = { it.id }) { mem ->
                    MemoGlassSurface(
                        elevated = true,
                        shape = MemoShapes.compact,
                        accentTint = colors.auroraBlue,
                        modifier = Modifier
                            .width(210.dp)
                            .clip(MemoShapes.compact)
                            .clickable { onOpenMemory(mem.id) }
                    ) {
                        Column(modifier = Modifier.padding(11.dp)) {
                            Text(
                                text = mem.sourceAppName.ifBlank { mem.memoryType.label },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.auroraBlue
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = mem.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
