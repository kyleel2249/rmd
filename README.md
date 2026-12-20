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
gradle assembleDebug -PrmdApiBase=https://rmd-api.<your-subdomain>.workers.dev
```
Without `rmdApiBase` the More tab reports the backend as "Not configured".
APK: `app/build/outputs/apk/debug/app-debug.apk`

## Firebase deployment
```bash
firebase deploy --only firestore:rules,hosting
```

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
The Android shell, mobile navigation, dashboard, Firebase SDK configuration and deployment scaffolding are present. Cloudflare currently exposes health, public configuration and agent catalogue metadata only. Live agent execution, AI provider integrations, content/media generation, campaign storage and social publishing are not yet implemented. No authentication or sign-in screens are included.
