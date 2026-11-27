# Memo — Native Android AI Mind Space

Memo is a privacy-first, offline-capable native Kotlin & Jetpack Compose Mind Space application for Android. Capture anything on your screen from any app, automatically extract text and structured details offline, organize memories into smart collections, and query them using hybrid local search and retrieval-grounded AI.

## Core Architecture

- **100% Native Kotlin & Jetpack Compose** (`com.itznikk.memo`): Material 3, Material 3 Adaptive (`NavigationRail` on tablets/foldables, floating translucent bottom bar on compact phones, list-detail split view on expanded displays).
- **System-Wide Capture (`MemoAccessibilityService`)**:
  - Explicit user-triggered capture only (never continuous monitoring).
  - Supports **Edge Swipe Strip**, **Floating Capture Pill**, **Quick Settings Tile**, **Accessibility Button**, **Volume Up+Down Chord**, **Android Share Sheet**, and **Gallery Image Import**.
  - Respects `FLAG_SECURE`, password fields, and configurable excluded packages.
- **Native Aurora Capture Overlay (`CaptureAuroraOverlayView`)**:
  - `WindowManager` (`TYPE_ACCESSIBILITY_OVERLAY`) + `Choreographer` frame loop synced to 60/90/120 Hz.
  - Android 13+ (API 33+) **AGSL `RuntimeShader`** organic edge aurora with hardware `Canvas` fallback on Android 8–12, pre-allocated drawing objects, spring-animated screenshot preview card, reduced-motion awareness, and guaranteed overlay cleanup.
- **Offline Intelligence & Hybrid Search**:
  - Bundled **Google ML Kit** on-device OCR combined with accessibility context deduplication.
  - Local title/summary synthesis, keyword extraction, date/price/address/URL/task extraction, perceptual `dHash` + SHA-256 duplicate detection, and 128-dim semantic embeddings.
  - Room **SQLite FTS4** + natural-language temporal/type query parser + semantic vector re-ranking.
- **Optional Local AI Models (`ModelManager` & `LocalInferenceEngine`)**:
  - Retrieval-augmented Q&A works out of the box with zero downloaded LLM.
  - Optional **ONNX Runtime** model downloads (`all-MiniLM-L6-v2`, `Qwen 2.5 0.5B`, `Gemma 2B`) with RAM/storage checks, streaming progress, cancellation, and SHA-256 verification.
- **Automated Releases & Native In-App Updater (`GitHubUpdateManager`)**:
  - GitHub Actions CI + automated signed GitHub Releases with `update-metadata.json`.
  - In-app updater checks GitHub Releases, verifies SHA-256 and signing certificates, and launches `FileProvider` installation.

## Known Platform Limitations

- **Three-finger swipe/tap gestures**: Stock Android public `AccessibilityService` APIs do not grant third-party apps global multi-finger gesture interception without enabling Touch Exploration (`FLAG_REQUEST_TOUCH_EXPLORATION_MODE`), which alters standard touchscreen behavior. Rather than degrading normal touch interaction, Memo implements non-intrusive Edge Swipe triggers, a Floating Pill, Quick Settings Tile, Accessibility Button, and Volume Chord shortcuts.
- **Protected Windows (`FLAG_SECURE`) & DRM**: Android blocks `AccessibilityService.takeScreenshot()` on secure/banking/DRM surfaces; Memo handles this gracefully and alerts the user without leaving stuck overlays.

## Building Locally

Requires **JDK 21** and **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`):

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest lintDebug
```

See `docs/RELEASE_SIGNING.md` for GitHub Actions release signing setup and `docs/PRIVACY_AND_ACCESSIBILITY.md` for privacy architecture details.
