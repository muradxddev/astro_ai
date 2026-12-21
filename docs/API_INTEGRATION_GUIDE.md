# ASTRO AI — API & Native Android Integration Guide

## 1. Cloudinary Backend Signing Contract
All cloud images, AI avatars, profile photos, and videos use **Cloudinary exclusively** (no Firebase Storage).

- **Upload signature endpoint:** `POST {CLOUDINARY_SIGNING_ENDPOINT}`
  - Request JSON: `{ "folder": "astro/{uid}/{purpose}", "resource_type": "image" | "video" }`
  - Response JSON: `{ "api_key": "...", "timestamp": 1700000000, "signature": "..." }`
- **Remote delete endpoint:** `POST {CLOUDINARY_SIGNING_ENDPOINT}/delete`
  - Request JSON: `{ "public_id": "...", "resource_type": "image" | "video" }`
  - Must authenticate the caller's Firebase ID token and delete using server-side `CLOUDINARY_API_SECRET`.

## 2. Multi-AI Provider Router (`AiBrainService`)
Implemented in `app/src/main/java/com/example/data/AiEngine.kt`.
- **Active:** `FirebaseAiEngine` using `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic split-timeout failover (`25s` → `35s`) to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`).
- **Prepared adapters:** `OpenAI`, `Anthropic Claude`, and `Custom Self-Hosted Endpoint`.
- **Recommended backend proxy endpoint:** `POST {ASTRO_BACKEND_URL}/v1/chat/completions` verifying Firebase Auth JWT (`Authorization: Bearer <idToken>`) and forwarding to the selected upstream LLM provider with server-side API keys.

## 3. External AI Video Rendering Contract
`VideoCreatorScreen` generates full scripts & storyboard JSON scenes directly via Gemini and stores them in `/users/{userId}/videoProjects/{projectId}`.
To connect actual MP4 video rendering:
1. Build a backend job endpoint: `POST {ASTRO_BACKEND_URL}/v1/video/render` accepting `{ projectId, title, aspectRatio, durationSec, visualStyle, scenes[] }`.
2. Call your chosen video generation API server-side (plus TTS narration + subtitle burn-in).
3. Upload the rendered MP4 to Cloudinary server-side and save the resulting `MediaAsset` metadata record into `/users/{userId}/mediaAssets/{assetId}`.

## 4. Android Native Integration Layer (`AndroidControlService.kt`)
### Currently Working Without Root
- Real battery/charging/OS telemetry via Android `BatteryManager` & `Build`
- Flashlight toggle via `CameraManager.setTorchMode()`
- Safe app launcher & settings shortcuts via explicit Android `Intent`s (using `<queries>` declarations in `AndroidManifest.xml`)

### Requires Explicit Native Extension & User Consent
- Cross-app UI automation requires a dedicated Android `AccessibilityService` (`android.permission.BIND_ACCESSIBILITY_SERVICE`), prominent disclosure, and explicit Play policy review.
- Notification reading/action requires a `NotificationListenerService`.
- Screen sharing requires `MediaProjection` API with explicit system consent dialog per session.
- Root access is **not** required or used.
