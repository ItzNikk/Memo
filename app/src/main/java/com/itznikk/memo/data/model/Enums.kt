package com.itznikk.memo.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class MemoryType(val label: String) {
    SCREENSHOT("Screenshot"),
    ARTICLE("Article"),
    WEBSITE("Website"),
    TEXT_SNIPPET("Note"),
    IMAGE("Image"),
    DOCUMENT("Document"),
    SHARED("Shared")
}

@Serializable
enum class AiProcessingStatus(val label: String) {
    PENDING("Queued"),
    PROCESSING("Understanding"),
    INDEXED_BASIC("Indexed"),
    INDEXED_AI("AI Enriched"),
    FAILED("Needs Retry")
}

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class EdgeSide(val label: String) {
    LEFT("Left Edge"),
    RIGHT("Right Edge")
}

enum class CaptureAnimationStyle(val label: String, val subtitle: String) {
    AURORA_FLOW("Aurora Flow", "Luminous edge waves & frosted floating card"),
    MINIMAL_PULSE("Minimal Pulse", "Subtle edge glow & compact confirmation"),
    GLASS_SHRINK("Glass Shrink", "Frosted snapshot contraction without particles")
}

enum class ModelRuntimeType(val label: String) {
    ONNX("ONNX Runtime"),
    LITERT("LiteRT"),
    LLAMA_CPP("llama.cpp (GGUF)")
}

enum class ModelCapability {
    EMBEDDINGS,
    GENERATION
}

enum class ModelStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    VERIFYING,
    READY,
    ERROR
}
