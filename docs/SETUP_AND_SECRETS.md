# ASTRO AI — Setup, Secrets, Build & Deployment Guide

## 1. Architecture Summary
- **Client:** Native Android (Kotlin + Jetpack Compose + Material 3)
- **Authentication & Database:** Firebase Authentication (Google Sign-In via Credential Manager) + Cloud Firestore Enterprise (`firestore.rules` per-user isolation)
- **Gemini AI Engine:** Firebase AI Logic protected by **Firebase App Check** (no client-side `GEMINI_API_KEY` required)
- **Media Storage:** **Cloudinary ONLY** (Firebase Storage is intentionally NOT used)
- **Future Backend / VPS:** Optional HTTPS relay for signed Cloudinary uploads/deletes, external LLM providers (OpenAI, Claude), video rendering APIs, VIP billing, and admin RBAC

## 2. Installation & Local Build
1. Clone the repository and open in Android Studio (Meerkat+ / AGP 9.x compatible).
2. Ensure JDK 17 is configured.
3. Verify `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` match your Firebase project.
4. Build and run:
   ```bash
   ./gradlew :app:compileDebugKotlin
   ./gradlew :app:assembleDebug
   ```

## 3. Secrets Management (Critical Security Rules)
### Never commit or bundle private secrets in Android client code
GitHub Secrets are **only** available inside GitHub Actions workflows — they are NOT automatically injected at runtime on user devices.

| Variable | Where It Belongs | Purpose |
| --- | --- | --- |
| `FIREBASE_API_KEY` / `PROJECT_ID` / `APP_ID` / `AUTH_DOMAIN` / `MESSAGING_SENDER_ID` | `app/google-services.json` (client config) | Firebase project wiring |
| `CLOUDINARY_CLOUD_NAME` | `.env` / AI Studio Secrets / GitHub Secrets (Optional) | Public Cloudinary cloud identifier (separate from custom backend) |
| `CLOUDINARY_UPLOAD_PRESET` | `.env` / AI Studio Secrets / GitHub Secrets (Optional) | Restricted **unsigned** dev upload preset |
| `CLOUDINARY_SIGNING_ENDPOINT` | `.env` / AI Studio Secrets / GitHub Secrets (Optional) | HTTPS backend endpoint for signed uploads/deletes |
| `ASTRO_BACKEND_URL` | `.env` / AI Studio Secrets / GitHub Secrets (**Optional**) | Not required to build or run. Leave empty until a real `https://` backend is deployed (never `localhost` or fake URLs). |
| `CLOUDINARY_API_KEY` / `CLOUDINARY_API_SECRET` | **Server-side backend env ONLY** | Signed Cloudinary uploads & privileged asset deletion |
| `OPENAI_API_KEY` | **Server-side backend env ONLY** | OpenAI proxy relay |
| `ANTHROPIC_API_KEY` | **Server-side backend env ONLY** | Anthropic Claude proxy relay |
| `GEMINI_API_KEY` | **Not needed** (Firebase AI Logic uses App Check) | Only needed on custom external servers |
| `ASTRO_BACKEND_SECRET` | **Server-side backend env ONLY** | Backend internal signing/service secret |

### Configuring GitHub Secrets
1. Go to your GitHub repo → **Settings → Secrets and variables → Actions → New repository secret**.
2. Optionally add non-secret Android build keys (`CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_UPLOAD_PRESET`, `CLOUDINARY_SIGNING_ENDPOINT`) for `.github/workflows/android-build.yml`. Leave `ASTRO_BACKEND_URL` unset until you deploy a real production `https://` backend — CI builds and runs without it.
3. Add signing secrets (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`) only when configuring automated release AAB/APK publishing.
4. Keep backend keys (`CLOUDINARY_API_SECRET`, `OPENAI_API_KEY`, `ANTHROPIC_API_KEY`, `ASTRO_BACKEND_SECRET`) strictly in your VPS / Cloud Run / Render / Railway server environment variables.

## 4. Release Build & Deployment
1. Configure a release upload keystore via CI environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`).
2. Run:
   ```bash
   ./gradlew :app:bundleRelease
   ```
3. Publish the generated `.aab` to Google Play Console after ensuring Play Data Safety disclosures accurately list Camera, Microphone, and Google Sign-In.

## 5. Firestore Rules Deployment & Testing
1. Start the local Firestore emulator on port `8085`.
2. Run:
   ```bash
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```
3. Deploy rules via Firebase CLI (`firebase deploy --only firestore:rules`) or AI Studio's rules deployment flow.

## 6. Troubleshooting
- **HTTP 403 on Gemini calls:** Ensure Firebase AI Logic is provisioned and `configureAppCheck(this, intent)` runs before `setContent` in `MainActivity.onCreate()`.
- **Google Sign-In cancelled (`GetCredentialCancellationException`):** Confirm the signing APK's SHA-1 fingerprint matches `oauth_client[].android_info.certificate_hash` in `app/google-services.json`.
- **Cloudinary upload rejected:** Verify `CLOUDINARY_CLOUD_NAME` and ensure either a valid restricted unsigned upload preset OR an HTTPS signing endpoint is set in **Hub → ASTRO Cloud, VIP & Status**.
- **Video render button shows API required:** Connect a server-side Text-to-Video provider (e.g., Veo/Runway/Kling via your HTTPS backend); scripts and storyboard scenes are already saved in Firestore.
