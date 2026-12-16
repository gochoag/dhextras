# Android App (`android/`)

Native Android APK for **DH Extras** built with Kotlin, Jetpack Compose, Material Design 3, Room (offline-first), WorkManager, Android Keystore AES-256-GCM session storage, and Clean Architecture + MVVM (UDF).

## Architecture

- `core/domain/`: pure Kotlin domain entities, `LotCode`, `WorkDatePolicy`, `BossReportFormatter`, `WorkerValidation`, `AppError`, and `AppClock` (zero Android, Room, or HTTP dependencies).
- `core/data/`: Room local database (`work_entries` with unique `(user_id, entry_type, work_date)` index), Android Keystore encrypted session storage, OkHttp + Kotlinx Serialization `ApiClient` with single-flight 401 refresh rotation, `ConnectivityMonitor`, WorkManager background sync, and smart daily reminder worker.
- `core/ui/`: daylight-only (`Claro solar`) Material Design 3 theme implementing all three chromatic worlds (Hours agricultural green, Days harvest earth ochre, Superadmin deep slate), offline `Atkinson Hyperlegible Next` fonts, custom vector icons, and reusable senior-first components.
- `feature/auth/`, `feature/entries/`, `feature/admin/`: isolated feature domain, data, and Compose presentation layers.
- `di/AppContainer.kt`: explicit constructor dependency injection container.

## Local Build and Tests

Make sure `android/local.properties` points to your Android SDK (`sdk.dir=...`, gitignored).

Run all JVM unit tests:

```powershell
cd android
.\gradlew.bat testDebugUnitTest
```

Build debug and minified release APKs:

```powershell
cd android
.\gradlew.bat assembleDebug assembleRelease
```

Configure the production HTTPS API base URL for release builds via Gradle property:

```powershell
cd android
.\gradlew.bat assembleRelease -PDHEXTRAS_API_BASE_URL=https://api.example.com
```

## Installing on a Physical Device over WiFi LAN (No `adb reverse`)

1. Copy `android/.env.example` to `android/.env` (gitignored) and set `ANDROID_DEBUG_API_BASE_URL=http://<YOUR_PC_LAN_IP>:8090`.
2. Copy `backend/.env.example` to `backend/.env` (gitignored), configure your local PostgreSQL `DATABASE_URL`, and start the backend with `cd backend` and `bun dev`.
3. Verify the device is connected: `adb devices`
4. For fast R8-optimized local testing (true production smoothness over WiFi LAN):
   ```powershell
   cd android
   .\gradlew.bat assembleLocalRelease
   adb install -r app\build\outputs\apk\localRelease\app-localRelease.apk
   ```
5. Or for fast incremental debug builds: `adb install -r android\app\build\outputs\apk\debug\app-debug.apk`
