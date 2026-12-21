# ASTRO AI — Your Personal Intelligent Life Assistant

**ASTRO AI** is a native Android personal intelligence platform built with **Kotlin**, **Jetpack Compose (Material 3)**, **Firebase AI Logic (Gemini)**, **Cloud Firestore Enterprise**, **Google Sign-In (Credential Manager)**, **Cloudinary Media Storage** (zero Firebase Storage), **CameraX**, **Android SpeechRecognizer / TextToSpeech**, and **DataStore Preferences**.

> **No custom backend required:** `ASTRO_BACKEND_URL` is strictly **optional**. Gemini AI runs via **Firebase AI Logic** (protected by App Check) and app data syncs via **Cloud Firestore**. Backend-dependent features remain clearly labeled **Backend Not Connected** until a real production `https://` backend URL is configured (never `localhost` or a fake placeholder URL).

## Key Features
- **Command Center Dashboard**: Animated Neural Orb & avatar presence, live date/time, dynamic **System Notifications Center**, telemetry strip, quick shortcuts, Multi-AI status, and recent chats/tasks.
- **ASTRO Core Chat**: Streaming Gemini (`gemini-4-hydrogen` + `gemini-3.5-flash-lite` automatic failover), 6 AI modes (Normal, Smart, Deep Thinking, Research, Creative, Autonomous Agent), markdown & code highlighting, Photo Picker attachments, cloud-synced history, search, pin, edit, copy, regenerate, and TTS.
- **ASTRO Voice Assistant**: Native Android `SpeechRecognizer` STT + `TextToSpeech` with reactive waveform, English / Bangla (বাংলা) / Banglish support, and speech speed control.
- **ASTRO Vision**: Live CameraX preview (front/rear) + zero-permission Android Photo Picker + multimodal Gemini visual Q&A and OCR.
- **ASTRO Autonomous Agent**: Structured JSON task decomposition with human-in-the-loop approval gates; disconnected external tools (`web_search`, `email`, `calendar`, `video_provider`) pause transparently.
- **ASTRO Video Studio**: 10 video creation modes, Gemini script & storyboard scene generator, aspect ratio/duration/style/language controls, and Firestore project history (final MP4 cloud rendering is labeled **Backend Not Connected** until a real backend is deployed).
- **ASTRO Memory & Personal Life Hub**: Cloud-synced long-term memories (with privacy toggle excluding private items from prompts), plus Tasks, Reminders, Notes, Habits, and Expenses.
- **Android Phone Control**: Real battery/OS telemetry, flashlight toggle (`CameraManager`), and non-root app/settings intent launcher.
- **ASTRO Soul & Multi-AI Brain**: Nova, Orion, and Neural Core avatars + personality tuning + provider registry (Gemini **LIVE**; OpenAI, Anthropic Claude, and custom endpoints labeled **Backend Not Connected**).
- **Cloudinary Media Gallery**: Separate, secure exclusive cloud media provider for profile images, AI avatars, uploaded images, and videos with upload progress, CDN thumbnails, and metadata synced to Firestore (`/users/{userId}/mediaAssets/{assetId}`). **Firebase Storage is not used.**
- **ASTRO Cloud, Integration Matrix & VIP**: Centralized **Integration Status Matrix**, optional `ASTRO_BACKEND_URL` validator (rejects `localhost`, non-HTTPS, and placeholders), Cloudinary config, Free/VIP tier preview (no fake billing), and backend-gated admin notice.

## Quick Links
- [Setup, Build, Deployment & GitHub Secrets Guide](docs/SETUP_AND_SECRETS.md)
- [API & Native Android Integration Guide](docs/API_INTEGRATION_GUIDE.md)
- [Honest Feature Status Matrix](docs/FEATURE_STATUS.md)

## Quick Start
1. Open in **Android Studio** (or AI Studio Build).
2. Copy `.env.example` to `.env` if you want to configure non-secret Cloudinary dev values (`CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_UPLOAD_PRESET`, `CLOUDINARY_SIGNING_ENDPOINT`). **Leave `ASTRO_BACKEND_URL` unset/empty** until you deploy a real HTTPS backend. Never put private API secrets in the Android client.
3. Ensure `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` are provisioned for your Firebase project (App Check protects Gemini AI Logic calls without needing `GEMINI_API_KEY`).
4. Build:
   ```bash
   ./gradlew :app:compileDebugKotlin
   ./gradlew :app:assembleDebug
   ```

## Local Firestore Security Rules Tests
```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

## Export Source Archive (ZIP)
Run the included packaging script (excludes secrets, keystores, `.gradle`, and build artifacts):
```bash
bash scripts/export-zip.sh
```
Or export directly from AI Studio's Settings / Export menu.
