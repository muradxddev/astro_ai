# ASTRO AI Free Cloudflare Worker backend

This is an optional free-tier backend starter for Firebase-authenticated AI chat and Cloudinary signing/deletion. It is not automatically live until deployed to your Cloudflare account and environment secrets are configured. Free provider quotas can run out or change.

## Deploy
1. Create a Cloudflare account and open Workers & Pages.
2. On Termux or Cloudflare's web editor, deploy this Worker (Wrangler deploy is the CLI path).
3. Set Worker secrets: `GROQ_API_KEY`, `OPENROUTER_API_KEY`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`. Keep them in Worker secrets, never Android/GitHub client BuildConfig.
4. Set vars: `FIREBASE_PROJECT_ID=gen-lang-client-0601973821`, `CLOUDINARY_CLOUD_NAME`, and optionally `ALLOWED_ORIGIN`.
5. Add GitHub Actions Secret `ASTRO_BACKEND_URL` with the deployed Worker HTTPS root URL (example `https://astro-ai-free-backend.<your-subdomain>.workers.dev`). This makes the Android Chat and Voice response path use the Worker; image chat and Vision remain on Firebase AI Logic.
6. Test `GET /health`; then authenticated POST `/v1/chat`, `/v1/cloudinary/sign`, and `/v1/cloudinary/delete` with a Firebase Auth ID token.

## API
- `GET /health` — public status check.
- `POST /v1/chat` — Firebase ID token required; JSON `{ "message":"Hi", "history":[] }`; tries Groq then OpenRouter free model, subject to configured keys and provider quota.
- `POST /v1/cloudinary/sign` — Firebase ID token required; JSON `{ "folder":"media", "resource_type":"image" }`; signs only a user-owned `astro/<uid>/...` folder.
- `POST /v1/cloudinary/delete` — Firebase ID token required; JSON `{ "public_id":"astro/<uid>/...", "resource_type":"image" }`; refuses cross-user public IDs.

## Important current client state
The Android app currently calls Firebase AI Logic directly for Chat and Voice response generation. This Worker is a deployable backend component but **is not yet wired into Android's AiEngine**; the existing chat/voice path depends on Firebase App Check being configured correctly. Cloudinary client already supports a signing endpoint, which can be set to this Worker `/v1/cloudinary/sign` after deployment; delete endpoint adapter may need the app's `/delete` route configured to match.
