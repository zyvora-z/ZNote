# ZYVORA ZNote

ZNote is an offline-first Android notebook for Android 7.0 (API 24) and newer. It is built with Kotlin, XML layouts and SQLite. No account or cloud service is required.

## Features
- Create, edit, search and delete text notes.
- Local AES-GCM encryption for note titles and bodies using Android Keystore.
- Save bank/account details in a separate encrypted database table; tap a record to copy its details and long-press to delete it.
- Distinguish records owned by you from records belonging to another person.
- Add the last known network/GPS location to a note after granting Android location permission.
- Export and import all notes and bank records as password-encrypted `.znote` files. Backups use PBKDF2-derived AES-256-GCM encryption.
- Persian interface and Android system document picker for moving backup files between devices.

## Security notes
- CVV2 and card PIN are never requested for storage and are not saved.
- Location is accessed only after the user taps the location button; there is no background tracking.
- Local database encryption is tied to the Android Keystore on that device. Use the password-protected `.znote` backup to move data to another device.
- Imported backup data is added to existing records; importing does not erase current data.

## Build
GitHub Actions builds the debug APK on every push to `main`. The artifact is named `ZNote-debug-apk`. The build uses JDK 17, Android SDK 35 and Gradle 8.9.

For a local build, run `gradle assembleDebug`. Output: `app/build/outputs/apk/debug/app-debug.apk`.
