package com.itznikk.memo.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.itznikk.memo.BuildConfig
import com.itznikk.memo.capture.CaptureBridge
import com.itznikk.memo.data.preferences.AnimationStyle
import com.itznikk.memo.data.preferences.EdgeSide
import com.itznikk.memo.data.preferences.MemoSettings
import com.itznikk.memo.data.preferences.ThemeMode
import com.itznikk.memo.domain.model.LocalModelKind
import com.itznikk.memo.domain.model.LocalModelStatus
import com.itznikk.memo.domain.model.ModelInstallState
import com.itznikk.memo.ui.MemoMainUiState
import com.itznikk.memo.ui.components.LiquidGlassBottomSheet
import com.itznikk.memo.ui.components.LiquidGlassButton
import com.itznikk.memo.ui.components.LiquidGlassDialog
import com.itznikk.memo.ui.components.LiquidGlassIconButton
import com.itznikk.memo.ui.components.MemoGlassSurface
import com.itznikk.memo.ui.components.MemoTagChip
import com.itznikk.memo.ui.theme.LocalMemoColors
import com.itznikk.memo.ui.theme.MemoShapes
import com.itznikk.memo.ui.theme.MemoSpacing
import com.itznikk.memo.update.GitHubUpdateManager
import com.itznikk.memo.update.ReleaseUpdateMetadata
import com.itznikk.memo.update.UpdateUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: MemoMainUiState,
    updateManager: GitHubUpdateManager,
    onBack: () -> Unit,
    onUpdateSettings: ((MemoSettings) -> MemoSettings) -> Unit,
    onStartModelDownload: (String) -> Unit,
    onCancelModelDownload: (String) -> Unit,
    onDeleteModel: (String) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri) -> Unit,
    onClearAllData: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onStartApkDownload: (ReleaseUpdateMetadata) -> Unit,
    onCancelApkDownload: (ReleaseUpdateMetadata?) -> Unit,
    onDismissUpdateSheet: () -> Unit
) {
    val colors = LocalMemoColors.current
    val context = LocalContext.current
    val settings = uiState.settings

    var showAccessibilitySheet by remember { mutableStateOf(false) }
    var showModelManagerSheet by remember { mutableStateOf(false) }
    var showExclusionsDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreBackup(uri)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = MemoSpacing.md,
            end = MemoSpacing.md,
            top = MemoSpacing.sm,
            bottom = MemoSpacing.xxl
        ),
        verticalArrangement = Arrangement.spacedBy(MemoSpacing.md)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LiquidGlassIconButton(
                    onClick = onBack,
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
            }
        }

        // 1. System Capture & Accessibility
        item {
            SectionTitle("System Capture")
            MemoGlassSurface {
                Column(
                    modifier = Modifier.padding(MemoSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MemoShapes.compact)
                            .clickable { showAccessibilitySheet = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.AccessibilityNew,
                                contentDescription = null,
                                tint = if (uiState.accessibilityConnected) colors.success else colors.warning
                            )
                            Column {
                                Text(
                                    text = if (uiState.accessibilityConnected) "Capture Service Active" else "Capture Service Disabled",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Tap to view privacy disclosure or open Accessibility settings",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        MemoTagChip(
                            label = if (uiState.accessibilityConnected) "Active" else "Enable",
                            selected = uiState.accessibilityConnected,
                            accent = if (uiState.accessibilityConnected) colors.success else colors.warning
                        )
                    }

                    SettingsSwitchRow(
                        title = "Edge Swipe Trigger",
                        subtitle = "Swipe inward from the screen edge strip to capture",
                        checked = settings.edgeTriggerEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(edgeTriggerEnabled = v) } }
                    )

                    if (settings.edgeTriggerEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EdgeSide.entries.forEach { side ->
                                MemoTagChip(
                                    label = side.label,
                                    selected = settings.edgeSide == side,
                                    onClick = { onUpdateSettings { it.copy(edgeSide = side) } }
                                )
                            }
                        }

                        LabeledSlider(
                            label = "Edge Sensitivity",
                            valueText = "${(settings.edgeSensitivity * 100).roundToInt()}%",
                            value = settings.edgeSensitivity,
                            valueRange = 0.2f..1.0f,
                            onValueChange = { v -> onUpdateSettings { it.copy(edgeSensitivity = v) } }
                        )

                        LabeledSlider(
                            label = "Edge Vertical Position",
                            valueText = "${(settings.edgeOffsetFraction * 100).roundToInt()}%",
                            value = settings.edgeOffsetFraction,
                            valueRange = 0.15f..0.85f,
                            onValueChange = { v -> onUpdateSettings { it.copy(edgeOffsetFraction = v) } }
                        )
                    }

                    SettingsSwitchRow(
                        title = "Floating Capture Pill",
                        subtitle = "Draggable translucent glass capture button over other apps",
                        checked = settings.floatingPillEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(floatingPillEnabled = v) } }
                    )

                    SettingsSwitchRow(
                        title = "Volume Up + Down Chord",
                        subtitle = "Press both volume keys simultaneously to trigger capture",
                        checked = settings.volumeChordEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(volumeChordEnabled = v) } }
                    )
                }
            }
        }

        // 2. Capture Animation & Haptics
        item {
            SectionTitle("Capture Animation & Haptics")
            MemoGlassSurface {
                Column(
                    modifier = Modifier.padding(MemoSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnimationStyle.entries.forEach { style ->
                            MemoTagChip(
                                label = style.label,
                                selected = settings.animationStyle == style,
                                onClick = { onUpdateSettings { it.copy(animationStyle = style) } }
                            )
                        }
                    }

                    LabeledSlider(
                        label = "Aurora Intensity",
                        valueText = "${(settings.animationIntensity * 100).roundToInt()}%",
                        value = settings.animationIntensity,
                        valueRange = 0.25f..1.0f,
                        onValueChange = { v -> onUpdateSettings { it.copy(animationIntensity = v) } }
                    )

                    LabeledSlider(
                        label = "Animation Duration",
                        valueText = "${settings.animationDurationMs} ms",
                        value = settings.animationDurationMs.toFloat(),
                        valueRange = 700f..2200f,
                        onValueChange = { v -> onUpdateSettings { it.copy(animationDurationMs = v.roundToInt()) } }
                    )

                    SettingsSwitchRow(
                        title = "Capture Haptics",
                        subtitle = "Subtle tactile pulse when capture triggers",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } }
                    )

                    if (uiState.accessibilityConnected) {
                        LiquidGlassButton(
                            onClick = { CaptureBridge.requestCapture("settings_preview") },
                            filled = false,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Preview System Capture Animation",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.accentPrimary
                            )
                        }
                    }
                }
            }
        }

        // 3. Appearance
        item {
            SectionTitle("Appearance")
            MemoGlassSurface {
                Column(
                    modifier = Modifier.padding(MemoSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = colors.auroraIris)
                        Text("Theme", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            MemoTagChip(
                                label = mode.label,
                                selected = settings.themeMode == mode,
                                onClick = { onUpdateSettings { it.copy(themeMode = mode) } }
                            )
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SettingsSwitchRow(
                            title = "Material You Dynamic Colors",
                            subtitle = "Blend system wallpaper palette into Liquid Glass surfaces",
                            checked = settings.useDynamicColor,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(useDynamicColor = v) } }
                        )
                    }
                }
            }
        }

        // 4. Local AI Models
        item {
            SectionTitle("Offline AI Intelligence")
            MemoGlassSurface(
                elevated = true,
                accentTint = colors.auroraMint,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MemoShapes.card)
                    .clickable { showModelManagerSheet = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(MemoSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = colors.auroraMint)
                        Column {
                            Text("Manage Local AI Models", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            val installedCount = uiState.models.count { it.state == ModelInstallState.INSTALLED }
                            Text(
                                text = "$installedCount installed · Core OCR & semantic search always available offline",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                    MemoTagChip(label = "Models", selected = true)
                }
            }
        }

        // 5. Privacy, Security & Storage
        item {
            SectionTitle("Privacy, Backup & Storage")
            MemoGlassSurface {
                Column(
                    modifier = Modifier.padding(MemoSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Shield,
                        title = "Excluded Apps (${settings.excludedPackages.size})",
                        subtitle = "Block captures automatically inside sensitive apps",
                        onClick = { showExclusionsDialog = true }
                    )
                    SettingsSwitchRow(
                        title = "Biometric App Lock",
                        subtitle = "Require fingerprint or face unlock when opening Memo",
                        checked = settings.biometricLockEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(biometricLockEnabled = v) } }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Backup,
                        title = "Export Local Backup",
                        subtitle = "Save memories and collections as a local JSON archive",
                        onClick = { exportLauncher.launch("memo-backup-${System.currentTimeMillis()}.json") }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Restore,
                        title = "Restore Local Backup",
                        subtitle = "Import memories from a previously exported Memo archive",
                        onClick = { importLauncher.launch(arrayOf("application/json")) }
                    )
                    val mb = String.format(Locale.US, "%.1f MB", uiState.storageUsageBytes / (1024f * 1024f))
                    SettingsActionRow(
                        icon = Icons.Rounded.DeleteForever,
                        title = "Local Storage Used: $mb",
                        subtitle = "Tap to permanently clear all stored memories and screenshots",
                        tintDanger = true,
                        onClick = { showClearConfirmDialog = true }
                    )
                }
            }
        }

        // 6. Updates & About
        item {
            SectionTitle("Updates & About")
            MemoGlassSurface {
                Column(
                    modifier = Modifier.padding(MemoSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsSwitchRow(
                        title = "Check GitHub Releases Automatically",
                        subtitle = "Checks silently at most once every 6 hours",
                        checked = settings.autoCheckUpdates,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoCheckUpdates = v) } }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.SystemUpdate,
                        title = "Check for Updates",
                        subtitle = "Installed v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE} · ${BuildConfig.BUILD_COMMIT_SHA.take(7)})",
                        onClick = onCheckForUpdates
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = "Open-Source Licenses & Privacy",
                        subtitle = "Apache 2.0 · Zero telemetry · 100% local by default",
                        onClick = { showLicensesDialog = true }
                    )
                }
            }
        }
    }

    if (showAccessibilitySheet) {
        AccessibilityOnboardingSheet(
            isConnected = uiState.accessibilityConnected,
            onOpenSystemSettings = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            },
            onDismiss = { showAccessibilitySheet = false }
        )
    }

    if (showModelManagerSheet) {
        ModelManagerSheet(
            models = uiState.models,
            settings = settings,
            onDownload = onStartModelDownload,
            onCancel = onCancelModelDownload,
            onDelete = onDeleteModel,
            onSelectActive = { spec ->
                onUpdateSettings { s ->
                    when (spec.kind) {
                        LocalModelKind.TEXT_GENERATION -> s.copy(activeLlmModelId = spec.id)
                        LocalModelKind.EMBEDDING -> s.copy(activeEmbeddingModelId = spec.id)
                    }
                }
            },
            onDismiss = { showModelManagerSheet = false }
        )
    }

    if (showExclusionsDialog) {
        AppExclusionsDialog(
            excluded = settings.excludedPackages,
            onTogglePackage = { pkg ->
                onUpdateSettings { s ->
                    val next = if (pkg in s.excludedPackages) s.excludedPackages - pkg else s.excludedPackages + pkg
                    s.copy(excludedPackages = next)
                }
            },
            onDismiss = { showExclusionsDialog = false }
        )
    }

    if (showClearConfirmDialog) {
        LiquidGlassDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Clear all local memories?") },
            text = { Text("This permanently removes all saved screenshots, OCR text, collections contents, and thumbnails from this device.") },
            confirmButton = {
                LiquidGlassButton(
                    onClick = {
                        onClearAllData()
                        showClearConfirmDialog = false
                    },
                    accent = colors.danger
                ) {
                    Text("Delete Permanently", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                }
            },
            dismissButton = { TextButton(onClick = { showClearConfirmDialog = false }) { Text("Cancel") } }
        )
    }

    if (showLicensesDialog) {
        LiquidGlassDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Licenses & Privacy") },
            text = {
                Text(
                    "Memo is open-source under the Apache License 2.0.\n\n" +
                        "Key local libraries: Jetpack Compose, AndroidX Room (SQLite FTS4), DataStore, WorkManager, Coil 3, " +
                        "Google ML Kit Text Recognition (on-device), Microsoft ONNX Runtime, OkHttp, and Kotlinx Serialization.\n\n" +
                        "Privacy: All captures, OCR text, and search indices remain strictly on your device. " +
                        "Network access is used solely when you download optional models or check GitHub Releases for updates."
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) { Text("Close") }
            }
        )
    }

    val updateState = uiState.updateState
    if (updateState is UpdateUiState.UpdateAvailable ||
        updateState is UpdateUiState.Downloading ||
        updateState is UpdateUiState.Verifying ||
        updateState is UpdateUiState.ReadyToInstall ||
        (updateState is UpdateUiState.Error && updateState.metadata != null)
    ) {
        UpdateAvailabilitySheet(
            state = updateState,
            updateManager = updateManager,
            onStartDownload = onStartApkDownload,
            onCancelDownload = onCancelApkDownload,
            onDismiss = onDismissUpdateSheet
        )
    }
}

@Composable
fun AccessibilityOnboardingSheet(
    isConnected: Boolean,
    onOpenSystemSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMemoColors.current
    LiquidGlassBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MemoSpacing.lg)
                .padding(bottom = MemoSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "System-Wide Capture Permission",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Text(
                text = "Memo uses Android's AccessibilityService strictly to capture a screenshot and visible context when YOU trigger an explicit capture (via Edge Swipe, Floating Pill, Quick Settings Tile, Accessibility Button, or Volume Chord).",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary
            )
            Text(
                text = "• Never continuously monitors or records your screen\n" +
                    "• Never reads password fields or FLAG_SECURE protected apps\n" +
                    "• Does not enable TalkBack / touch exploration\n" +
                    "• Note on 3-finger gestures: stock Android does not expose global 3-finger gestures to third-party apps without enabling touch exploration, so Memo uses non-intrusive Edge Swipes, Floating Pill, Volume Chord, and Quick Settings instead.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            LiquidGlassButton(
                onClick = onOpenSystemSettings,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isConnected) "Manage in Android Accessibility Settings" else "Open Accessibility Settings",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onAccentPrimary
                )
            }
        }
    }
}

@Composable
private fun ModelManagerSheet(
    models: List<LocalModelStatus>,
    settings: MemoSettings,
    onDownload: (String) -> Unit,
    onCancel: (String) -> Unit,
    onDelete: (String) -> Unit,
    onSelectActive: (com.itznikk.memo.domain.model.LocalModelSpec) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMemoColors.current
    LiquidGlassBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MemoSpacing.lg)
                .padding(bottom = MemoSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Local AI Models", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            Text(
                "Offline OCR, semantic retrieval, and smart collections work out of the box. Download optional ONNX models below for expanded neural capabilities.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )

            models.forEach { item ->
                val spec = item.spec
                MemoGlassSurface(elevated = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(MemoSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spec.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(
                                    "${spec.formatLabel} · ${spec.sizeBytes / (1024 * 1024)} MB · ${item.compatibilityNote.orEmpty()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (item.isRecommendedForDevice) colors.auroraMint else colors.warning
                                )
                            }
                        }
                        Text(spec.description, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

                        when (item.state) {
                            ModelInstallState.NOT_INSTALLED -> {
                                LiquidGlassButton(onClick = { onDownload(spec.id) }) {
                                    Icon(
                                        Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = colors.onAccentPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Download", style = MaterialTheme.typography.labelLarge, color = colors.onAccentPrimary)
                                }
                            }
                            ModelInstallState.DOWNLOADING -> {
                                LinearProgressIndicator(
                                    progress = { item.progress },
                                    modifier = Modifier.fillMaxWidth().clip(MemoShapes.pill),
                                    color = colors.auroraMint
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${(item.progress * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                    TextButton(onClick = { onCancel(spec.id) }) { Text("Cancel") }
                                }
                            }
                            ModelInstallState.VERIFYING -> {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.auroraBlue)
                                Text("Verifying SHA-256 integrity...", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            }
                            ModelInstallState.INSTALLED -> {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val active = (spec.kind == LocalModelKind.TEXT_GENERATION && settings.activeLlmModelId == spec.id) ||
                                        (spec.kind == LocalModelKind.EMBEDDING && settings.activeEmbeddingModelId == spec.id)
                                    LiquidGlassButton(
                                        onClick = { onSelectActive(spec) },
                                        accent = if (active) colors.success else colors.accentPrimary,
                                        filled = active
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = if (active) colors.onAccentPrimary else colors.textPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (active) "Active" else "Use Model",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (active) colors.onAccentPrimary else colors.textPrimary
                                        )
                                    }
                                    TextButton(onClick = { onDelete(spec.id) }) {
                                        Text("Delete", color = colors.danger)
                                    }
                                }
                            }
                            ModelInstallState.ERROR -> {
                                Text(item.errorMessage ?: "Download failed", style = MaterialTheme.typography.labelMedium, color = colors.danger)
                                TextButton(onClick = { onDownload(spec.id) }) { Text("Retry") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UpdateAvailabilitySheet(
    state: UpdateUiState,
    updateManager: GitHubUpdateManager,
    onStartDownload: (ReleaseUpdateMetadata) -> Unit,
    onCancelDownload: (ReleaseUpdateMetadata?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMemoColors.current
    val context = LocalContext.current

    LiquidGlassBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MemoSpacing.lg)
                .padding(bottom = MemoSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state) {
                is UpdateUiState.UpdateAvailable -> {
                    val m = state.metadata
                    Text("Memo v${m.versionName} Available", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text(
                        "Build ${m.versionCode} · ${String.format(Locale.US, "%.1f MB", m.apkSizeBytes / (1024f * 1024f))}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.auroraMint
                    )
                    if (m.releaseNotes.isNotBlank()) {
                        Text(m.releaseNotes, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) { Text("Later") }
                        LiquidGlassButton(onClick = { onStartDownload(m) }) {
                            Text("Download & Verify APK", style = MaterialTheme.typography.labelLarge, color = colors.onAccentPrimary)
                        }
                    }
                }
                is UpdateUiState.Downloading -> {
                    Text("Downloading Memo v${state.metadata.versionName}", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth().clip(MemoShapes.pill),
                        color = colors.auroraMint
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${(state.progress * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                        TextButton(onClick = { onCancelDownload(state.metadata) }) { Text("Cancel") }
                    }
                }
                is UpdateUiState.Verifying -> {
                    Text("Verifying APK Signature & SHA-256...", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.auroraBlue)
                }
                is UpdateUiState.ReadyToInstall -> {
                    Text("Ready to Install v${state.metadata.versionName}", style = MaterialTheme.typography.titleLarge, color = colors.success)
                    Text("SHA-256 and package signature verified.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    LiquidGlassButton(
                        onClick = {
                            if (!updateManager.canRequestPackageInstalls()) {
                                context.startActivity(updateManager.createUnknownSourcesPermissionIntent())
                            } else {
                                context.startActivity(updateManager.createInstallApkIntent(state.apkFile))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (updateManager.canRequestPackageInstalls()) "Install Update"
                            else "Allow App Installs from Memo",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onAccentPrimary
                        )
                    }
                }
                is UpdateUiState.Error -> {
                    Text("Update Error", style = MaterialTheme.typography.titleLarge, color = colors.danger)
                    Text(state.message, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    state.metadata?.let { meta ->
                        LiquidGlassButton(onClick = { onStartDownload(meta) }) {
                            Text("Retry Download", style = MaterialTheme.typography.labelLarge, color = colors.onAccentPrimary)
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun AppExclusionsDialog(
    excluded: Set<String>,
    onTogglePackage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMemoColors.current
    val pm = LocalContext.current.packageManager
    val installedApps = remember {
        pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
            .map { it.packageName to pm.getApplicationLabel(it).toString() }
            .sortedBy { it.second.lowercase() }
    }

    LiquidGlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Excluded Apps") },
        text = {
            LazyColumn(modifier = Modifier.height(340.dp)) {
                items(installedApps, key = { it.first }) { (pkg, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onTogglePackage(pkg) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = pkg in excluded, onCheckedChange = { onTogglePackage(pkg) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                            Text(pkg, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
private fun SectionTitle(text: String) {
    val colors = LocalMemoColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = colors.auroraMint,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalMemoColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tintDanger: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalMemoColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MemoShapes.compact)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (tintDanger) colors.danger else colors.auroraBlue
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (tintDanger) colors.danger else colors.textPrimary
            )
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val colors = LocalMemoColors.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = colors.auroraMint)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = colors.accentPrimary,
                activeTrackColor = colors.accentPrimary,
                inactiveTrackColor = colors.surfaceElevated
            )
        )
    }
}
