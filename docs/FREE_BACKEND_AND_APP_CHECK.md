# ASTRO AI: Free backend + Chat/Voice setup

## App Check debug token fix
- Firebase Console has the manually generated token registered under the Android app `com.astro.ai`.
- Add GitHub Actions Secret `APP_CHECK_DEBUG_TOKEN` with that exact value (never print it or commit it).
- The updated workflow passes the secret only to debug Gradle tasks; `app/build.gradle.kts` generates `BuildConfig.APP_CHECK_DEBUG_TOKEN` for debug and an empty value for release.
- `AppCheckHelper.kt` writes the supplied token to the Firebase App Check debug provider's local debug store before installing `DebugAppCheckProviderFactory`.
- This is for debug APKs only. Do not distribute a debug APK publicly. Release uses the configured production provider; Play Integrity provider setup should be implemented and tested before enforcing production App Check.

## Chat and Voice
- Chat response generation currently uses Firebase AI Logic (Gemini) and needs a valid App Check token.
- Voice uses Android SpeechRecognizer for speech-to-text and Android TextToSpeech for spoken output, then sends recognized text through the same `AiBrainService.streamChat` path. Therefore App Check repair is also required for voice AI replies.
- Microphone permission and a device speech recognition/TTS service are required. Offline STT/TTS availability depends on Android language packs/device.

## GitHub Actions build secrets
- `APP_CHECK_DEBUG_TOKEN` — required to use the Firebase Console registered debug token in debug CI APK.
- `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_UPLOAD_PRESET`, `CLOUDINARY_SIGNING_ENDPOINT` — optional client config; upload preset must be restricted. Never pass `CLOUDINARY_API_SECRET` to Android BuildConfig.
- `GEMINI_API_KEY`, `GROQ_API_KEY`, `OPENROUTER_API_KEY`, and `OPENAI_API_KEY` are not read by the Android client build. Put Groq/OpenRouter keys only in Cloudflare Worker secrets; do not add private provider keys to Android BuildConfig or GitHub build env.

## Cloudflare free Worker
See `backend/cloudflare-worker/README.md`. Deploy it separately and add Groq/OpenRouter/Cloudinary private keys as Worker secrets. The Android `AiEngine` now supports an optional Worker route for text Chat and Voice responses when `ASTRO_BACKEND_URL` is a valid HTTPS URL in the CI build. With that URL unset, it continues using Firebase AI Logic. Image chat and Vision remain on Firebase AI Logic/App Check.

## Honest status
A code change cannot make a backend live by itself. Cloudflare deployment, Worker secrets, Firebase App Check debug-token registration, and a new APK installation/real-device test are still required. Free quotas and provider model availability can change.
