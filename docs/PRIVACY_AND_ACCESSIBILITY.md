# Privacy & Accessibility Architecture

## Privacy Guarantees

1. **Local-First Storage**: All captured screenshots, thumbnails, OCR text, semantic embeddings, collections, and chat histories are stored strictly in app-private storage (`filesDir` and Room SQLite).
2. **Zero Telemetry**: Memo contains no analytics SDKs, crash trackers, advertising identifiers, or background telemetry.
3. **Explicit Capture Only**: `MemoAccessibilityService` leaves `onAccessibilityEvent` as a strict no-op. Screen context and screenshots are accessed **only** at the exact moment the user triggers a capture.
4. **Protected Content Respect**:
   - Password fields (`AccessibilityNodeInfo.isPassword`) trigger an immediate privacy abort.
   - `FLAG_SECURE` / DRM screens are blocked by Android's `takeScreenshot()` API and handled cleanly.
   - Users can exclude any installed app from capture in **Settings → Excluded Apps**.
5. **Network Transparency**: Outbound HTTPS requests occur only when:
   - The user explicitly downloads an optional local AI model in **Settings → Local AI Models**.
   - The app checks GitHub Releases (`api.github.com/repos/ItzNikk/Memo/releases/latest`) for app updates (can be disabled in Settings).

## Accessibility Service Disclosure

- `android:isAccessibilityTool="false"` is explicitly declared in `res/xml/accessibility_service_config.xml`. Memo does **not** misrepresent itself as a disability-support tool.
- `FLAG_REQUEST_TOUCH_EXPLORATION_MODE` is never enabled; normal touchscreen gestures across the OS remain unaffected.
