# RMD — Native Android Autonomous Marketing Intelligence

RMD is a native Android application, not a web app or WebView wrapper.

## Architecture
- **Android:** Kotlin, Jetpack Compose, Material 3, responsive bottom navigation.
- **Firebase:** Google Services Gradle plugin, Firestore and Analytics SDKs. No Firebase Authentication dependency or sign-in flow is included.
- **Cloudflare Workers:** API edge, health/config and agent catalogue endpoints.
- **CI:** GitHub Actions builds and verifies a debug APK and uploads it as an artifact.

## Firebase Android configuration
The Firebase Android app is registered as package `com.jprmda.ai`.
The Firebase client configuration is stored in `app/google-services.json` and consumed by the Google Services Gradle plugin.

The Firebase API key in this file is a client identifier, not a server credential. Restrict it in Google Cloud API key settings and enforce security with Firebase Rules. Never put service-account private keys or other server secrets in the Android app or Git.

RMD deliberately does not include Firebase Authentication. Firestore client rules therefore deny all direct reads and writes. Add a trusted Cloudflare/server-side data API before enabling data access; server Admin SDK credentials must remain in server-side secrets.

## Build APK
Requires JDK 17 and Gradle 8.14.3 (the version CI pins).
```bash
gradle assembleDebug
# optional: enable the in-app backend connection check
gradle assembleDebug -PrmdApiBase=https://rmd.<your-subdomain>.workers.dev
```
Without `rmdApiBase` the More tab reports the backend as "Not configured".
APK: `app/build/outputs/apk/debug/app-debug.apk`

## Firebase deployment
Manual workflow: Actions → "RMD Firebase deploy (manual)" (needs the `FIREBASE_SERVICE_ACCOUNT` secret in the `production` environment; untested until you add it). Or locally:
```bash
firebase deploy --only firestore:rules,hosting
```

## AI agents via OpenRouter
All 36 agents run through the Cloudflare Worker (`POST /v1/agents/run`), which forwards to OpenRouter. The OpenRouter key is a Worker secret and is never in the Android app or Git.
```bash
cd cloudflare
npx wrangler secret put OPENROUTER_API_KEY
npx wrangler secret put RMD_CLIENT_KEY   # optional shared key
npx wrangler deploy
```
Build the app against it: `gradle assembleDebug -PrmdApiBase=https://<worker-url> [-PrmdClientKey=<same key>]`. Set `OPENROUTER_MODEL` in `wrangler.toml` (default `openrouter/auto`).
Limits: task capped at 4000 chars, output at 900 tokens, agent names allow-listed server-side. A client key embedded in an APK can be extracted; add a Cloudflare rate-limiting rule on `/v1/agents/run` and cap spend in your OpenRouter dashboard. Agents only draft content; publishing is not implemented.

## Worker checks
```bash
cd cloudflare && npm ci && npm run typecheck && npm test
```

## Cloudflare deployment
Set the Worker project ID and allowed origin in `cloudflare/wrangler.toml`, then:
```bash
cd cloudflare
npx wrangler deploy
```

## Current scope
The Android shell, mobile navigation, dashboard, Firebase SDK configuration and deployment scaffolding are present. Cloudflare exposes health, configuration, the agent catalogue and OpenRouter-backed agent runs (text drafts). Autonomous multi-step execution, content/media generation, campaign storage and social publishing are not yet implemented. No authentication or sign-in screens are included.
