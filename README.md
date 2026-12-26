# Blogspud Android App (`com.tnblogspud.com`)

Native Android application for the **BlogSpud Job Portal** (`https://blogspud.com`), built with Kotlin, Jetpack Compose, Material 3, Room, Retrofit/Moshi, Firebase Cloud Messaging, and Google AdMob.

- **Application ID / Namespace:** `com.tnblogspud.com`
- **Version:** `3030.0` (`versionCode = 3030`)
- **SDK Targets:** `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1`
- **WordPress REST API:** `https://blogspud.com/wp-json/wp/v2/`

## Architecture

Source code lives under `app/src/main/java/com/tnblogspud/com/`:

- `data/api/` — Retrofit service (`BlogspudApiService`), OkHttp client with offline caching and host-restricted auth (`RetrofitClient`, `WordPressAuthInterceptor`), Moshi models, and `WpFlexibleObjectAdapterFactory`.
- `data/db/` — Room database (`AppDatabase`, `exportSchema = true`, explicit `MIGRATION_1_2`) with `bookmarks` and `notifications` entities/DAOs. Schema JSON files are exported to `app/schemas/`.
- `data/repository/` — Data orchestration and pagination/normalization layer (`BlogspudRepository`).
- `service/` — Firebase Cloud Messaging handler (`BlogspudFirebaseMessagingService`) managing notification history, preference filtering, and topic subscriptions (`all_announcements`, `all_job_alerts`).
- `ui/` — Jetpack Compose screens, navigation (`MainAppScreen`), `BlogspudViewModel`, reusable components, and Material 3 theming.
- `util/` — AdMob configuration and ad helpers (`AdMobConfig`, `AppOpenAdHelper`, `InterstitialAdHelper`, `RewardedAdHelper`), notifications (`NotificationHelper`), and recruiter/WhatsApp linking (`RecruiterContactHelper`, `WhatsAppHelper`).

## Environment Variables & Secrets

Configure signing and optional secrets via environment variables or `.env` (managed by the Secrets Gradle Plugin; see `.env.example`):

| Variable | Required | Purpose |
| --- | --- | --- |
| `KEYSTORE_PATH` | For signed release builds | Path to the release keystore file. When unset or missing, `assembleRelease` builds an unsigned release artifact. |
| `STORE_PASSWORD` | For signed release builds | Keystore password. |
| `KEY_ALIAS` | Optional (defaults to `upload`) | Release signing key alias. |
| `KEY_PASSWORD` | For signed release builds | Private key password. |
| `GEMINI_API_KEY` | Optional (commented out by default) | Only needed if optional Gemini features are enabled in `.env`. |

## Firebase (`google-services.json`)

The project configures `googleServices.missing.passthrough=true` in `gradle.properties` and `MissingGoogleServicesStrategy.WARN` in `app/build.gradle.kts`, so builds continue with a warning if `app/google-services.json` is absent. Place a valid `app/google-services.json` for full FCM delivery.

Firebase Analytics collection, AdID collection, automatic screen reporting, default ad/analytics consent signals, and Privacy Sandbox AdServices permissions are disabled/removed in `AndroidManifest.xml`.

## Build & Test Commands

Run commands from the repository root with `./gradlew`:

```bash
# Run unit & Robolectric tests
./gradlew testDebugUnitTest --no-daemon

# Build debug APK
./gradlew assembleDebug --no-daemon

# Build release APK (R8 minification, resource shrinking, and release lint enabled)
./gradlew assembleRelease --no-daemon
```
