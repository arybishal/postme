# PostMe — Private BYOK Android Social Media Scheduler & AI Publishing Studio

![PostMe Studio Feature Banner](docs/images/feature-banner.svg)

**PostMe** is an open-source, phone-only, **Bring Your Own Keys (BYOK)** Android social media scheduler, AI content studio, and bulk publishing manager. Built with **Kotlin**, **Jetpack Compose**, **Room**, and **WorkManager**, PostMe lets creators, developers, and teams schedule and publish posts across **8+ social platforms** directly from Android — with **zero cloud servers**, **120Hz spring-animated UI**, **mandatory App Lock**, and **AES-256-GCM encrypted ZIP backups**.

---

## Feature Showcase (In-App Onboarding Slides)

| 01. Multi-Platform Scheduling | 02. Gemini AI Content Studio | 03. Zero-Cloud Vault & Lock |
| :---: | :---: | :---: |
| ![Schedule Everywhere](docs/images/slide-1-schedule.jpg) | ![AI-Powered Studio](docs/images/slide-2-ai-studio.jpg) | ![Private & Encrypted](docs/images/slide-3-vault-lock.svg) |
| **Schedule Everywhere** — Plan posts across 8+ platforms on a 7-day color-coded timeline with 120Hz swipeable tabs. | **AI-Powered Studio** — Generate posts, hashtags, and AI images with your Gemini API key, or bulk-import via CSV. | **Private & Encrypted** — Mandatory App Lock (Mobile Number/Password + Fingerprint/Device PIN) and encrypted ZIP backups. |

---

## What PostMe Does

- **Unified Multi-Platform Publishing:** Publish immediately or schedule future posts to **Bluesky, Mastodon, X (Twitter), Telegram, Discord, Facebook Pages, Instagram, Dev.to, LinkedIn, and TikTok** from a single Compose screen.
- **120Hz Swipeable Studio UI:** Clean light-canvas design system with Coral-Orange (`#F25C2A`), Amber (`#F4C414`), Periwinkle (`#6C8AE4`), and Mint (`#3CD070`) schedule cards, stacked upcoming decks, 2x2 post detail grids, and a compact dark bottom navigation bar.
- **7-Day Calendar Timeline & Bulk CSV Import:** Filter scheduled, published, and failed posts by day or status, inspect full post details, or import entire content calendars via CSV.
- **Gemini AI Assistant (BYOK):** Generate post drafts, relevant hashtags, and custom AI images directly inside the composer using your own Google Gemini API key.
- **Mandatory App Lock & Security:** Protects all stored API keys, OAuth tokens, and scheduled posts with a required **Mobile Number / Password** and side-by-side **Fingerprint / Device PIN** unlock — stored in **Android Keystore (`EncryptedSharedPreferences`)** with no extra database.
- **AES-256-GCM Encrypted ZIP Backup & Restore:** Export all past posts, schedules, Gemini/Cloudinary keys, logs, and social channel credentials into a password-encrypted `.zip` archive that cannot be read until imported back into PostMe.
- **In-App Updates & Activity Logs:** Checks GitHub Releases for updates and records copyable activity/error logs on-device.

---

## How to Use PostMe

1. **Complete Onboarding & Set Mandatory App Lock:** On first launch, swipe through the 3 feature slides and set your **Mobile Number / Password** (plus optional **Fingerprint / Device PIN** side-by-side unlock).
2. **Connect Social Channels:** Open the **Channels** tab, select any platform, follow the in-app setup instructions, paste your API key/token, and tap **Save** (PostMe verifies the connection automatically).
3. **Compose or Bulk Schedule:**
   - Open the center **Compose** button, pick target channels, write your post (or use **Auto post**, **Hashtags**, and **AI image**), attach local media, and choose **Post now** or **Schedule**.
   - To bulk-schedule, open the **Schedule** tab, tap the **CSV Import** icon in the top-right, and paste rows formatted as:
     ```csv
     content,scheduled_at_iso,platforms,media_url
     "Launching v1.0 today!",2026-12-01T14:30,all,
     ```
4. **Back Up Your Data Safely:** Open the **Account** tab and tap **Export ZIP** under **Encrypted Backup & Restore**. Enter a strong passphrase to generate an encrypted `.zip` file containing all posts, schedules, APIs, and channel passwords. Use **Import ZIP** with the same passphrase on any device to restore everything.

---

## Social Media & AI API Setup Guide

PostMe stores all credentials locally inside **Android Keystore (`EncryptedSharedPreferences`)**. Follow the steps below to obtain keys for each supported platform.

### 1. Bluesky
- **Required Fields:** `Bluesky Handle`, `App Password`
- **How to Get Keys:**
  1. Open Bluesky and go to **Settings > Privacy and Security > App Passwords**.
  2. Click **Add App Password**, give it a name (e.g., `PostMe`), and copy the generated `xxxx-xxxx-xxxx-xxxx` password.
  3. Enter your full handle (e.g., `yourname.bsky.social`) and the App Password in PostMe.

### 2. Mastodon
- **Required Fields:** `Instance URL`, `Access Token`
- **How to Get Keys:**
  1. Log in to your Mastodon instance (e.g., `https://mastodon.social`).
  2. Go to **Preferences > Development > New Application**.
  3. Name the app `PostMe`, enable scopes **`read`**, **`write:statuses`**, and **`write:media`**, then submit.
  4. Open the created application and copy **Your access token**.

### 3. X (Twitter)
- **Required Fields:** `API Key (Consumer Key)`, `API Secret`, `Access Token`, `Access Token Secret`
- **How to Get Keys:**
  1. Open the **X Developer Portal** and select or create a Project & App.
  2. Under **User authentication settings**, enable **OAuth 1.0a** with **Read and Write** app permissions.
  3. Go to **Keys and Tokens** and generate both **Consumer Keys** (`API Key` & `API Secret`) and **Authentication Tokens** (`Access Token` & `Access Token Secret`).
  4. Paste all 4 OAuth 1.0a keys into PostMe.

### 4. Telegram
- **Required Fields:** `Bot Token`, `Channel / Chat ID`
- **How to Get Keys:**
  1. Message **`@BotFather`** on Telegram and run `/newbot` to create a bot and copy its **Bot Token** (`123456:ABC-DEF...`).
  2. Add your bot as an **Administrator** to your target Telegram Channel or Group (with permission to post messages).
  3. Enter your `@channel_username` (for public channels) or numeric chat ID (e.g., `-1001234567890` for private channels/groups).

### 5. Discord
- **Required Fields:** `Webhook URL`
- **How to Get Keys:**
  1. Open your Discord server and go to **Channel Settings > Integrations > Webhooks**.
  2. Click **New Webhook**, choose the target channel, and click **Copy Webhook URL**.
  3. Paste the URL into PostMe.

### 6. Facebook Pages
- **Required Fields:** `Page ID`, `Page Access Token`
- **How to Get Keys:**
  1. Open **Meta for Developers > Tools > Graph API Explorer**.
  2. Select your Meta App, choose **Get Page Access Token**, and grant **`pages_manage_posts`** and **`pages_read_engagement`** permissions.
  3. Copy your numeric **Facebook Page ID** and the **Page Access Token** (exchange for a long-lived token for uninterrupted scheduling).

### 7. Instagram (Professional / Business)
- **Required Fields:** `IG Business User ID`, `Access Token`
- **How to Get Keys:**
  1. Ensure your Instagram Professional/Business account is linked to a Facebook Page.
  2. In **Meta Graph API Explorer**, generate a token with **`instagram_basic`** and **`instagram_content_publish`** permissions.
  3. Query `/{page-id}?fields=instagram_business_account` to get your numeric **IG Business User ID**.
  4. To upload local photos from your phone to Instagram, also configure **Cloudinary** in PostMe's **Account** tab (Instagram's API requires a public image URL).

### 8. Dev.to
- **Required Fields:** `Dev.to API Key`
- **How to Get Keys:**
  1. Sign in to **Dev.to** and go to **Settings > Extensions**.
  2. Scroll to **DEV Community API Keys**, enter a description (`PostMe`), and click **Generate API Key**.

### 9. LinkedIn
- **Required Fields:** `OAuth Access Token`, `Author URN (Optional)`
- **How to Get Keys:**
  1. Open **LinkedIn Developers** and create an App linked to a LinkedIn Page.
  2. Under **Products**, request **Share on LinkedIn** and **Sign In with LinkedIn using OpenID Connect**.
  3. Open **Auth > OAuth 2.0 tools** and generate a token with **`openid`**, **`profile`**, and **`w_member_social`** scopes.
  4. Paste the Access Token into PostMe (leave Author URN blank for your personal profile, or enter `urn:li:organization:ID` for a Company Page).

### 10. TikTok
- **Required Fields:** `OAuth Access Token`
- **How to Get Keys:**
  1. Open **TikTok for Developers** and create an App.
  2. Enable **Login Kit** and **Content Posting API** (`user.info.basic`, `video.publish`).
  3. Authorize your account via OAuth and paste the **User Access Token** into PostMe.
  4. Configure **Cloudinary** in **Account > Public media host** so local videos/photos get a public URL for TikTok.

### 11. Google Gemini AI (Optional — For AI Studio)
- **Required Field:** `Gemini API Key` (in **Account > Gemini AI key & model**)
- **How to Get Key & Verify Model:**
  1. Open **Google AI Studio** and click **Get API key > Create API key**.
  2. Paste the `AIza...` key into **Account > Gemini AI key & model** and tap **Load models**.
  3. Select any available model for your key and tap **Test API & Use Selected Model**. Once the test passes, PostMe locks in that verified model for **Auto post**, **Auto trending hashtags**, and **AI image** generation.

### 12. Cloudinary Public Media Host (Optional — For Local Instagram & TikTok Uploads)
- **Required Fields:** `Cloud Name`, `Unsigned Upload Preset` (in **Account > Public media host**)
- **How to Get Keys:**
  1. Create a free Cloudinary account and copy your **Cloud Name** from the dashboard.
  2. Go to **Settings > Upload > Upload presets > Add upload preset**, set **Signing Mode** to **Unsigned**, and save.

---

## Build & Test

```bash
./gradlew testDebugUnitTest assembleDebug
```

- Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK output: `app/build/outputs/apk/release/app-release-unsigned.apk`

---

## Keywords

Android social media scheduler, open-source social media manager, BYOK social publishing app, multi-platform auto poster Android, Jetpack Compose social media app, Bluesky Mastodon X Telegram Discord Instagram Dev.to scheduler, Gemini AI post generator, bulk CSV social scheduler, encrypted offline credential vault, WorkManager background post scheduler.
