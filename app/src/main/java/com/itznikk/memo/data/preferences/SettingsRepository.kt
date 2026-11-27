package com.itznikk.memo.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AnimationStyle(val label: String, val description: String) {
    AURORA_FLOW("Aurora Flow", "Organic luminous edge aurora with glass preview"),
    MINIMAL_PULSE("Minimal Pulse", "Subtle soft-glow rim and compact save badge"),
    GLASS_SHRINK("Glass Shrink", "Frosted snapshot card morphing smoothly to edge")
}

enum class EdgeSide(val label: String) {
    RIGHT("Right Edge"),
    LEFT("Left Edge")
}

@Immutable
data class MemoSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val edgeTriggerEnabled: Boolean = true,
    val edgeSide: EdgeSide = EdgeSide.RIGHT,
    val edgeOffsetFraction: Float = 0.42f,
    val edgeHeightDp: Int = 116,
    val edgeSensitivity: Float = 0.65f,
    val floatingPillEnabled: Boolean = false,
    val volumeChordEnabled: Boolean = false,
    val animationStyle: AnimationStyle = AnimationStyle.AURORA_FLOW,
    val animationIntensity: Float = 0.85f,
    val animationDurationMs: Int = 1350,
    val hapticsEnabled: Boolean = true,
    val excludedPackages: Set<String> = DEFAULT_EXCLUDED_PACKAGES,
    val biometricLockEnabled: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val lastUpdateCheckMs: Long = 0L,
    val skippedUpdateVersionCode: Int = 0,
    val activeLlmModelId: String? = null,
    val activeEmbeddingModelId: String? = null,
    val onboardingCompleted: Boolean = false
) {
    companion object {
        val DEFAULT_EXCLUDED_PACKAGES = setOf(
            "com.android.systemui",
            "com.itznikk.memo",
            "com.itznikk.memo.debug"
        )
    }
}

private val Context.memoDataStore: DataStore<Preferences> by preferencesDataStore(name = "memo_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val EDGE_TRIGGER_ENABLED = booleanPreferencesKey("edge_trigger_enabled")
        val EDGE_SIDE = stringPreferencesKey("edge_side")
        val EDGE_OFFSET_FRACTION = floatPreferencesKey("edge_offset_fraction")
        val EDGE_HEIGHT_DP = intPreferencesKey("edge_height_dp")
        val EDGE_SENSITIVITY = floatPreferencesKey("edge_sensitivity")
        val FLOATING_PILL_ENABLED = booleanPreferencesKey("floating_pill_enabled")
        val VOLUME_CHORD_ENABLED = booleanPreferencesKey("volume_chord_enabled")
        val ANIMATION_STYLE = stringPreferencesKey("animation_style")
        val ANIMATION_INTENSITY = floatPreferencesKey("animation_intensity")
        val ANIMATION_DURATION_MS = intPreferencesKey("animation_duration_ms")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val EXCLUDED_PACKAGES = stringSetPreferencesKey("excluded_packages")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val SKIPPED_UPDATE_VERSION = intPreferencesKey("skipped_update_version")
        val ACTIVE_LLM_MODEL = stringPreferencesKey("active_llm_model")
        val ACTIVE_EMBEDDING_MODEL = stringPreferencesKey("active_embedding_model")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<MemoSettings> = context.memoDataStore.data.map { prefs ->
        MemoSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            useDynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            edgeTriggerEnabled = prefs[Keys.EDGE_TRIGGER_ENABLED] ?: true,
            edgeSide = prefs[Keys.EDGE_SIDE]?.let { runCatching { EdgeSide.valueOf(it) }.getOrNull() } ?: EdgeSide.RIGHT,
            edgeOffsetFraction = (prefs[Keys.EDGE_OFFSET_FRACTION] ?: 0.42f).coerceIn(0.15f, 0.85f),
            edgeHeightDp = (prefs[Keys.EDGE_HEIGHT_DP] ?: 116).coerceIn(72, 220),
            edgeSensitivity = (prefs[Keys.EDGE_SENSITIVITY] ?: 0.65f).coerceIn(0.2f, 1.0f),
            floatingPillEnabled = prefs[Keys.FLOATING_PILL_ENABLED] ?: false,
            volumeChordEnabled = prefs[Keys.VOLUME_CHORD_ENABLED] ?: false,
            animationStyle = prefs[Keys.ANIMATION_STYLE]?.let { runCatching { AnimationStyle.valueOf(it) }.getOrNull() }
                ?: AnimationStyle.AURORA_FLOW,
            animationIntensity = (prefs[Keys.ANIMATION_INTENSITY] ?: 0.85f).coerceIn(0.2f, 1.0f),
            animationDurationMs = (prefs[Keys.ANIMATION_DURATION_MS] ?: 1350).coerceIn(600, 2400),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            excludedPackages = prefs[Keys.EXCLUDED_PACKAGES] ?: MemoSettings.DEFAULT_EXCLUDED_PACKAGES,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
            skippedUpdateVersionCode = prefs[Keys.SKIPPED_UPDATE_VERSION] ?: 0,
            activeLlmModelId = prefs[Keys.ACTIVE_LLM_MODEL],
            activeEmbeddingModelId = prefs[Keys.ACTIVE_EMBEDDING_MODEL],
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    suspend fun update(transform: (MemoSettings) -> MemoSettings) {
        context.memoDataStore.edit { prefs ->
            val current = MemoSettings(
                themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
                useDynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
                edgeTriggerEnabled = prefs[Keys.EDGE_TRIGGER_ENABLED] ?: true,
                edgeSide = prefs[Keys.EDGE_SIDE]?.let { runCatching { EdgeSide.valueOf(it) }.getOrNull() } ?: EdgeSide.RIGHT,
                edgeOffsetFraction = prefs[Keys.EDGE_OFFSET_FRACTION] ?: 0.42f,
                edgeHeightDp = prefs[Keys.EDGE_HEIGHT_DP] ?: 116,
                edgeSensitivity = prefs[Keys.EDGE_SENSITIVITY] ?: 0.65f,
                floatingPillEnabled = prefs[Keys.FLOATING_PILL_ENABLED] ?: false,
                volumeChordEnabled = prefs[Keys.VOLUME_CHORD_ENABLED] ?: false,
                animationStyle = prefs[Keys.ANIMATION_STYLE]?.let { runCatching { AnimationStyle.valueOf(it) }.getOrNull() }
                    ?: AnimationStyle.AURORA_FLOW,
                animationIntensity = prefs[Keys.ANIMATION_INTENSITY] ?: 0.85f,
                animationDurationMs = prefs[Keys.ANIMATION_DURATION_MS] ?: 1350,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                excludedPackages = prefs[Keys.EXCLUDED_PACKAGES] ?: MemoSettings.DEFAULT_EXCLUDED_PACKAGES,
                biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
                autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
                lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
                skippedUpdateVersionCode = prefs[Keys.SKIPPED_UPDATE_VERSION] ?: 0,
                activeLlmModelId = prefs[Keys.ACTIVE_LLM_MODEL],
                activeEmbeddingModelId = prefs[Keys.ACTIVE_EMBEDDING_MODEL],
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
            )
            val updated = transform(current)
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.DYNAMIC_COLOR] = updated.useDynamicColor
            prefs[Keys.EDGE_TRIGGER_ENABLED] = updated.edgeTriggerEnabled
            prefs[Keys.EDGE_SIDE] = updated.edgeSide.name
            prefs[Keys.EDGE_OFFSET_FRACTION] = updated.edgeOffsetFraction
            prefs[Keys.EDGE_HEIGHT_DP] = updated.edgeHeightDp
            prefs[Keys.EDGE_SENSITIVITY] = updated.edgeSensitivity
            prefs[Keys.FLOATING_PILL_ENABLED] = updated.floatingPillEnabled
            prefs[Keys.VOLUME_CHORD_ENABLED] = updated.volumeChordEnabled
            prefs[Keys.ANIMATION_STYLE] = updated.animationStyle.name
            prefs[Keys.ANIMATION_INTENSITY] = updated.animationIntensity
            prefs[Keys.ANIMATION_DURATION_MS] = updated.animationDurationMs
            prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
            prefs[Keys.EXCLUDED_PACKAGES] = updated.excludedPackages
            prefs[Keys.BIOMETRIC_LOCK] = updated.biometricLockEnabled
            prefs[Keys.AUTO_CHECK_UPDATES] = updated.autoCheckUpdates
            prefs[Keys.LAST_UPDATE_CHECK_MS] = updated.lastUpdateCheckMs
            prefs[Keys.SKIPPED_UPDATE_VERSION] = updated.skippedUpdateVersionCode
            if (updated.activeLlmModelId != null) prefs[Keys.ACTIVE_LLM_MODEL] = updated.activeLlmModelId else prefs.remove(Keys.ACTIVE_LLM_MODEL)
            if (updated.activeEmbeddingModelId != null) prefs[Keys.ACTIVE_EMBEDDING_MODEL] = updated.activeEmbeddingModelId else prefs.remove(Keys.ACTIVE_EMBEDDING_MODEL)
            prefs[Keys.ONBOARDING_COMPLETED] = updated.onboardingCompleted
        }
    }
}
