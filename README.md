# RMD — Android-first Autonomous Marketing Intelligence

RMD is a native Android application. It is not a web app or a mobile web wrapper.

## Architecture
- **Android:** Kotlin, Jetpack Compose, Material 3, responsive bottom navigation.
- **Firebase:** Authentication and Firestore data plane; Hosting provides a minimal project landing/config endpoint.
- **Cloudflare Workers:** API edge, health/config and agent catalogue endpoints.
- **CI:** GitHub Actions builds and verifies a debug APK on every Android source change and uploads it as an artifact.

## Build APK locally
Requires JDK 17 and Gradle 8.9+.
```bash
gradle assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`

## Firebase setup
1. Create a Firebase project and enable Authentication and Cloud Firestore.
2. Set Firestore rules with `firebase deploy --only firestore:rules`.
3. Set Gradle properties `FIREBASE_API_KEY` and `FIREBASE_PROJECT_ID` only when implementing Firebase client initialization.
4. Configure Firebase Hosting with `firebase deploy --only hosting`.

No Firebase credentials, service-account keys or API secrets belong in Git.

## Cloudflare setup
```bash
cd cloudflare
npx wrangler secret put FIREBASE_PROJECT_ID
npx wrangler deploy
```
Set `ALLOWED_ORIGIN` to the production app/API origin when applicable. Android native requests do not rely on browser CORS.

## Current scope
The Android shell, mobile navigation, dashboard and deployment scaffolding are implemented. Cloudflare endpoints currently expose health, public configuration and agent catalogue metadata. Firebase rules are supplied, but Firebase project credentials, Auth screens, Firestore repositories, AI provider credentials, media generation and live social publishing still require configuration and implementation. Agent execution is not represented as live until those integrations are connected.
