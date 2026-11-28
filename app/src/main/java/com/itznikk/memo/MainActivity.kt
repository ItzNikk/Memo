package com.itznikk.memo

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itznikk.memo.capture.CaptureBridge
import com.itznikk.memo.capture.MemoQuickSettingsTileService
import com.itznikk.memo.ui.MemoViewModel
import com.itznikk.memo.ui.UiFeedback
import com.itznikk.memo.ui.components.LiquidGlassButton
import com.itznikk.memo.ui.components.MemoAuroraBackdrop
import com.itznikk.memo.ui.components.MemoFloatingBottomBar
import com.itznikk.memo.ui.components.MemoGlassSurface
import com.itznikk.memo.ui.components.NavDestinationItem
import com.itznikk.memo.ui.screens.AccessibilityOnboardingSheet
import com.itznikk.memo.ui.screens.AskAiScreen
import com.itznikk.memo.ui.screens.CollectionsScreen
import com.itznikk.memo.ui.screens.HomeScreen
import com.itznikk.memo.ui.screens.MemoryDetailScreen
import com.itznikk.memo.ui.screens.SearchScreen
import com.itznikk.memo.ui.screens.SettingsScreen
import com.itznikk.memo.ui.theme.LocalMemoColors
import com.itznikk.memo.ui.theme.MemoMotion
import com.itznikk.memo.ui.theme.MemoShapes
import com.itznikk.memo.ui.theme.MemoSpacing
import com.itznikk.memo.ui.theme.MemoTheme

private object MemoRoutes {
    const val HOME = "home"
    const val COLLECTIONS = "collections"
    const val SEARCH = "search"
    const val ASK_AI = "ask_ai"
}

class MainActivity : FragmentActivity() {

    private val viewModel: MemoViewModel by viewModels {
        MemoViewModel.Factory((application as MemoApplication).container)
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        handleQuickSettingsIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val windowSizeClass = calculateWindowSizeClass(this)
            val widthClass = windowSizeClass.widthSizeClass

            var isUnlocked by rememberSaveable { mutableStateOf(true) }
            var lockCheckedOnce by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(uiState.settings.biometricLockEnabled) {
                if (uiState.settings.biometricLockEnabled && !lockCheckedOnce) {
                    lockCheckedOnce = true
                    isUnlocked = false
                    promptBiometricUnlock { success ->
                        if (success) isUnlocked = true
                    }
                }
            }

            MemoTheme(
                themeMode = uiState.settings.themeMode,
                useDynamicColor = uiState.settings.useDynamicColor
            ) {
                if (!isUnlocked && uiState.settings.biometricLockEnabled) {
                    BiometricLockGate(
                        onRetry = {
                            promptBiometricUnlock { success ->
                                if (success) isUnlocked = true
                            }
                        }
                    )
                } else {
                    MemoRootShell(
                        viewModel = viewModel,
                        widthClass = widthClass
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleQuickSettingsIntent(intent)
    }

    private fun handleQuickSettingsIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(MemoQuickSettingsTileService.EXTRA_QS_CAPTURE, false) == true) {
            intent.removeExtra(MemoQuickSettingsTileService.EXTRA_QS_CAPTURE)
            moveTaskToBack(true)
            Handler(Looper.getMainLooper()).postDelayed({
                CaptureBridge.requestCapture("quick_settings")
            }, 420L)
        }
    }

    private fun promptBiometricUnlock(onResult: (Boolean) -> Unit) {
        val bm = BiometricManager.from(this)
        val canAuth = bm.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            onResult(true)
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onResult(true)
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Memo Mind Space")
            .setSubtitle("Verify your identity to access local memories")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        prompt.authenticate(info)
    }
}

@Composable
private fun MemoRootShell(
    viewModel: MemoViewModel,
    widthClass: WindowWidthSizeClass
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalMemoColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by rememberSaveable { mutableStateOf(MemoRoutes.HOME) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showAccessibilitySheet by rememberSaveable { mutableStateOf(false) }

    val navItems = remember {
        listOf(
            NavDestinationItem(MemoRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
            NavDestinationItem(MemoRoutes.COLLECTIONS, "Collections", Icons.Rounded.FolderCopy, Icons.Outlined.FolderCopy),
            NavDestinationItem(MemoRoutes.SEARCH, "Search", Icons.Rounded.Search, Icons.Outlined.Search),
            NavDestinationItem(MemoRoutes.ASK_AI, "Ask AI", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
        )
    }

    val isExpandedLayout = widthClass != WindowWidthSizeClass.Compact
    val feedColumns = when (widthClass) {
        WindowWidthSizeClass.Compact -> 1
        WindowWidthSizeClass.Medium -> 2
        else -> 2
    }

    LaunchedEffect(Unit) {
        viewModel.feedback.collect { fb ->
            when (fb) {
                is UiFeedback.Message -> {
                    val res = snackbarHostState.showSnackbar(
                        message = fb.text,
                        actionLabel = if (fb.undoDeleteIds.isNotEmpty()) "Undo" else null,
                        duration = SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed && fb.undoDeleteIds.isNotEmpty()) {
                        viewModel.undoDelete(fb.undoDeleteIds)
                    }
                }
            }
        }
    }

    // Predictive back support
    BackHandler(enabled = showSettings || uiState.activeMemory != null || uiState.activeCollectionId != null) {
        when {
            showSettings -> showSettings = false
            uiState.activeMemory != null -> viewModel.selectMemory(null)
            uiState.activeCollectionId != null -> viewModel.selectCollection(null)
        }
    }

    val container = (androidx.compose.ui.platform.LocalContext.current.applicationContext as MemoApplication).container

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        MemoAuroraBackdrop()

        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = MemoShapes.pill,
                        containerColor = colors.glassSheet,
                        contentColor = colors.textPrimary,
                        actionColor = colors.accentPrimary
                    )
                }
            },
            bottomBar = {
                if (!isExpandedLayout && !showSettings && uiState.activeMemory == null) {
                    MemoFloatingBottomBar(
                        items = navItems,
                        selectedRoute = selectedTab,
                        onSelect = { selectedTab = it }
                    )
                }
            }
        ) { innerPadding ->
            val bottomPad = if (!isExpandedLayout && !showSettings && uiState.activeMemory == null) 90.dp else innerPadding.calculateBottomPadding()

            Row(modifier = Modifier.fillMaxSize()) {
                // NavigationRail on Tablets, Foldables & Desktop/Landscape
                if (isExpandedLayout && !showSettings) {
                    NavigationRail(
                        containerColor = colors.surfaceGlass,
                        modifier = Modifier.fillMaxHeight().statusBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        navItems.forEach { item ->
                            val selected = selectedTab == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = item.route },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = showSettings,
                            onClick = { showSettings = true },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                            label = { Text("Settings") }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    VerticalDivider(color = colors.hairline, thickness = 0.8.dp)
                }

                // Primary content area (plus 2-pane detail on Medium/Expanded!)
                if (showSettings) {
                    SettingsScreen(
                        uiState = uiState,
                        updateManager = container.updateManager,
                        onBack = { showSettings = false },
                        onUpdateSettings = viewModel::updateSettings,
                        onStartModelDownload = viewModel::startModelDownload,
                        onCancelModelDownload = viewModel::cancelModelDownload,
                        onDeleteModel = viewModel::deleteModel,
                        onExportBackup = viewModel::exportBackup,
                        onRestoreBackup = viewModel::restoreBackup,
                        onClearAllData = viewModel::clearAllMemories,
                        onCheckForUpdates = { viewModel.checkForUpdates(silent = false) },
                        onStartApkDownload = viewModel::startApkDownload,
                        onCancelApkDownload = viewModel::cancelApkDownload,
                        onDismissUpdateSheet = viewModel::dismissUpdateSheet
                    )
                } else if (!isExpandedLayout && uiState.activeMemory != null) {
                    val activeMem = uiState.activeMemory!!
                    MemoryDetailScreen(
                        memory = activeMem,
                        collections = uiState.collections,
                        relatedMemories = viewModel.relatedMemoriesFor(activeMem),
                        showBackButton = true,
                        onBack = { viewModel.selectMemory(null) },
                        onToggleFavorite = { viewModel.toggleFavorite(activeMem) },
                        onUpdateTitleSummary = { t, s -> viewModel.updateMemoryTitleAndSummary(activeMem.id, t, s) },
                        onMoveToCollection = { colId -> viewModel.moveMemoriesToCollection(listOf(activeMem.id), colId) },
                        onDelete = { viewModel.deleteMemoriesWithUndo(listOf(activeMem.id)) },
                        onOpenRelated = { viewModel.selectMemory(it) }
                    )
                } else {
                    val activeMem = uiState.activeMemory
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    fadeIn(MemoMotion.standardTween(200)) togetherWith fadeOut(MemoMotion.standardTween(160))
                                },
                                label = "main_tabs"
                            ) { route ->
                                when (route) {
                                    MemoRoutes.HOME -> HomeScreen(
                                        uiState = uiState,
                                        columns = feedColumns,
                                        onOpenMemory = { viewModel.selectMemory(it) },
                                        onToggleSelectMemory = viewModel::toggleMemorySelection,
                                        onClearSelection = viewModel::clearSelection,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onDeleteSelected = { viewModel.deleteMemoriesWithUndo(uiState.selectedMemoryIds.toList()) },
                                        onMoveSelectedToCollection = { colId ->
                                            viewModel.moveMemoriesToCollection(uiState.selectedMemoryIds.toList(), colId)
                                        },
                                        onCreateQuickNote = viewModel::createQuickNote,
                                        onImportImages = viewModel::importImages,
                                        onOpenSearch = { selectedTab = MemoRoutes.SEARCH },
                                        onOpenCollection = { colId ->
                                            viewModel.selectCollection(colId)
                                            selectedTab = MemoRoutes.COLLECTIONS
                                        },
                                        onOpenSettings = { showSettings = true },
                                        onOpenAccessibilityGuide = { showAccessibilitySheet = true },
                                        bottomContentPadding = bottomPad
                                    )
                                    MemoRoutes.COLLECTIONS -> CollectionsScreen(
                                        uiState = uiState,
                                        columns = feedColumns,
                                        onSelectCollection = viewModel::selectCollection,
                                        onCreateCollection = viewModel::createCollection,
                                        onRenameCollection = viewModel::renameCollection,
                                        onMergeCollection = viewModel::mergeCollections,
                                        onDeleteCollection = viewModel::deleteCollection,
                                        onOpenMemory = { viewModel.selectMemory(it) },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onToggleSelectMemory = viewModel::toggleMemorySelection,
                                        bottomContentPadding = bottomPad
                                    )
                                    MemoRoutes.SEARCH -> SearchScreen(
                                        uiState = uiState,
                                        onQueryChange = viewModel::updateSearchQuery,
                                        onFilterChange = viewModel::updateSearchFilter,
                                        onOpenMemory = { viewModel.selectMemory(it) },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        bottomContentPadding = bottomPad
                                    )
                                    MemoRoutes.ASK_AI -> AskAiScreen(
                                        uiState = uiState,
                                        onAskQuestion = viewModel::askQuestion,
                                        onCancelInference = viewModel::cancelInference,
                                        onClearChat = viewModel::clearChatHistory,
                                        onOpenMemory = { viewModel.selectMemory(it) },
                                        onOpenModelManager = { showSettings = true },
                                        bottomContentPadding = bottomPad
                                    )
                                }
                            }
                        }

                        // Adaptive List-Detail Side Pane on Tablets / Foldables
                        if (isExpandedLayout && activeMem != null) {
                            VerticalDivider(color = colors.hairline, thickness = 0.8.dp)
                            Box(modifier = Modifier.weight(0.92f).fillMaxHeight()) {
                                MemoryDetailScreen(
                                    memory = activeMem,
                                    collections = uiState.collections,
                                    relatedMemories = viewModel.relatedMemoriesFor(activeMem),
                                    showBackButton = true,
                                    onBack = { viewModel.selectMemory(null) },
                                    onToggleFavorite = { viewModel.toggleFavorite(activeMem) },
                                    onUpdateTitleSummary = { t, s -> viewModel.updateMemoryTitleAndSummary(activeMem.id, t, s) },
                                    onMoveToCollection = { colId -> viewModel.moveMemoriesToCollection(listOf(activeMem.id), colId) },
                                    onDelete = { viewModel.deleteMemoriesWithUndo(listOf(activeMem.id)) },
                                    onOpenRelated = { viewModel.selectMemory(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccessibilitySheet) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        AccessibilityOnboardingSheet(
            isConnected = uiState.accessibilityConnected,
            onOpenSystemSettings = {
                ctx.startActivity(
                    Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            },
            onDismiss = { showAccessibilitySheet = false }
        )
    }
}

@Composable
private fun BiometricLockGate(onRetry: () -> Unit) {
    val colors = LocalMemoColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentAlignment = Alignment.Center
    ) {
        MemoAuroraBackdrop()
        MemoGlassSurface(
            elevated = true,
            accentTint = colors.auroraMint,
            modifier = Modifier.padding(MemoSpacing.xl)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = MemoSpacing.xl, vertical = MemoSpacing.xl)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = null,
                    tint = colors.accentPrimary,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Memo Mind Space Locked",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))
                LiquidGlassButton(onClick = onRetry) {
                    Text(
                        text = "Unlock",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onAccentPrimary
                    )
                }
            }
        }
    }
}
