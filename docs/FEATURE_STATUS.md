# ASTRO AI — Honest Feature Status Matrix

Status tags match the in-app **Integration Status Matrix** inside **Hub → ASTRO Cloud, VIP & Status**.

| Feature / Subsystem | Status | Details |
| --- | --- | --- |
| Google Sign-In (Credential Manager) | **Fully Functional** | Real Firebase Auth via `GetSignInWithGoogleOption` |
| Cloud Firestore Database & Security Rules | **Fully Functional** | Named Enterprise DB, strict per-user isolation under `/users/{userId}/...` |
| ASTRO AI Chat (Gemini Streaming) | **Fully Functional** | `gemini-4-hydrogen` + `gemini-3.5-flash-lite` failover, 6 modes, history/pin/edit/copy/TTS |
| ASTRO Home Command Center & Notifications | **Fully Functional** | Live Neural Orb/Avatar, telemetry, dynamic alerts modal sheet |
| ASTRO Memory System | **Fully Functional** | Cloud-synced CRUD, categories, importance 1–5, privacy filter, export |
| Personal Life Assistant | **Fully Functional** | Cloud-synced Tasks, Reminders, Notes, Habits & Expenses |
| ASTRO Soul & Avatar Selector | **Fully Functional** | Nova, Orion, Neural Core, custom Cloudinary avatar override, 5 personalities |
| Android App Launcher & Flashlight | **Fully Functional** | Real native `Intent`s, battery telemetry & `CameraManager` torch |
| ASTRO Voice (STT / TTS) | **Permission Required** | Uses native Android `SpeechRecognizer` + `TextToSpeech` (English/Bangla/Banglish) |
| ASTRO Vision (CameraX & Photo Picker) | **Permission Required** | Zero-permission Photo Picker works immediately; live camera requires `CAMERA` permission |
| Cloudinary Media Gallery | **API Required** | Full service & UI built; requires `CLOUDINARY_CLOUD_NAME` + preset (dev) or HTTPS signer (prod) |
| OpenAI / Anthropic / Custom VPS LLM | **Backend Not Connected** | Optional. Provider registry ready; leave `ASTRO_BACKEND_URL` empty to keep using Gemini via Firebase AI Logic |
| AI Video MP4 Cloud Rendering | **Backend Not Connected** | Script & storyboard JSON generation is **Fully Functional**; MP4 rendering waits for a real HTTPS backend |
| Autonomous Web / Email / Calendar Tools | **Backend Not Connected** | Task planning & approval gates are **Fully Functional**; external execution tools pause honestly |
| Deep Android Accessibility Automation | **Native Integration Required** | Requires user-enabled `AccessibilityService` / `NotificationListenerService` |
| VIP Subscription Payments | **Not Yet Connected** | Free / Monthly VIP / Yearly VIP preview cards only; no fake checkout |
| Admin RBAC Dashboard | **Backend Not Connected** | Must be enforced via server-side admin claims & a real HTTPS backend |
| Email/Password Auth & Password Reset | **Not Yet Connected** | Environment provisions Google Sign-In via Credential Manager exclusively |
