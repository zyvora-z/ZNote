# ZNote

ZYVORA offline notes for Android 7+ (API 24+). Built with Kotlin and XML; APK is produced by GitHub Actions.

## Security
- Note titles and bodies are encrypted locally with AES-GCM using an Android Keystore key.
- CVV2 is intentionally not collected or stored.
- Location is requested only after tapping the location button; Android permission is required.

## Build
Run `gradle assembleDebug` with JDK 17 and Android SDK installed. The APK is at `app/build/outputs/apk/debug/app-debug.apk`.
