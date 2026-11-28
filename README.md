# PostMe

**PostMe** is a phone-only, **Bring Your Own Keys (BYOK)** Android social media management, AI-assisted composing, and bulk scheduling app built with Kotlin, Jetpack Compose, Room, and WorkManager.

## Features
- **Home Studio Dashboard:** Overview of connected channels, scheduled/published/failed counts, upcoming & recent posts, and activity/error logs.
- **Calendar Schedule & Queue:** 7-day calendar strip with post indicators, status filters, and **Bulk CSV Import** (`content,scheduled_at_iso,platforms,media_url`).
- **Compose + Gemini AI:** Post title/name, caption, **Auto Post**, **Hashtags**, and **AI Image** generation via your Gemini API key, plus local Image/Video attachments.
- **Open Channels List:** Configure and test Bluesky, Mastodon, X (Twitter), Telegram, Discord, Facebook Pages, Instagram, and Dev.to directly from your phone.
- **On-Device Security:** All API keys, bot tokens, and OAuth secrets are encrypted locally via **Android Keystore (`EncryptedSharedPreferences`)**.
- **In-App Updates:** PostMe checks GitHub Releases on launch, asks before downloading, and installs the new APK from inside the app.
- **Copyable App Logs:** View and copy timestamped activity/error logs from Settings.

## Build & Test
```bash
./gradlew testDebugUnitTest assembleDebug
```
The compiled APK is output to `app/build/outputs/apk/debug/app-debug.apk`.
