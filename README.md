# Church Finances Offline (Android)

Offline-first Android app for local church finance recording and reporting.
No account, no cloud login, no internet required for core usage.

## Highlights
- Kotlin + Jetpack Compose UI
- Room local database (single church profile per device)
- Dashboard with month-based interactive bar chart
- Fixed giving categories:
  - Tithes and Offering
  - Pledge
  - Mission
  - Conference Pledge
- Record flow with date picker and service selection
- History with search, filters, month navigation, edit and delete
- Report screen with month navigation, service filter, totals, and allocation breakdown
- Settings with allocation editing, backup import/export text payload, integrity check, and clear-data tools
- Dark-themed UI with custom floating bottom navigation

## Tech Stack
- Kotlin
- Jetpack Compose
- Navigation Compose
- Room
- Coroutines
- Gradle Kotlin DSL

## Project Structure
- app/src/main/java/com/churchfinances/offline/ui/screens/Screens.kt: Main Compose screens and shared UI
- app/src/main/java/com/churchfinances/offline/ui/navigation/AppNavGraph.kt: Navigation graph and bottom nav
- app/src/main/java/com/churchfinances/offline/data/repository/OfflineFinanceRepository.kt: Repository/business logic
- app/src/main/java/com/churchfinances/offline/data/local: Room entities, DAOs, database

## Requirements
- Android Studio (latest stable recommended)
- Java 17 (Android Studio bundled JBR works)
- Android SDK installed (see local.properties for sdk.dir)

## Build and Run
From project root:

```powershell
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat :app:assembleDebug
```

Debug APK is typically produced at one of these paths depending on Gradle/AGP output routing:
- app/build/intermediates/apk/debug/app-debug.apk
- app/build/outputs/apk/debug/app-debug.apk

## Release Signing (Local, Not Play Store)
This project supports local release signing through local.properties values:
- RELEASE_STORE_FILE
- RELEASE_STORE_PASSWORD
- RELEASE_KEY_ALIAS
- RELEASE_KEY_PASSWORD

Build a signed release APK:

```powershell
.\gradlew.bat :app:assembleRelease
```

Release APK:
- app/build/outputs/apk/release/app-release.apk

A convenience copy may also exist at repository root:
- church-finances-release.apk

## Important Notes About "Trusted" Installs
A release-signed APK is production-style signed, but Android/Play Protect warnings can still appear for sideloaded apps.
The most trusted installation flow is distribution through Google Play (internal testing, closed testing, or production).

## Current UI/Behavior Notes
- Home tab shows month navigation controls (previous/next month)
- Home chart compresses gaps by plotting only days with giving data
- Tapping a bar shows date and amount details
- Top bars include logo beside page title
- Home title format: Dashboard - <Church Name>

## Repository Notes
- release-keystore.jks is ignored in .gitignore
- local.properties is not committed by default
- Do not publish private keystore passwords in tracked files

## Release Checklist
Use this checklist for every new APK release.

1. Update app version in app/build.gradle.kts:
  - Increase versionCode
  - Update versionName
2. Run a fast compile check:
  - .\gradlew.bat :app:compileDebugKotlin
3. Build and test debug APK on device:
  - .\gradlew.bat :app:assembleDebug
4. Build signed release APK:
  - .\gradlew.bat :app:assembleRelease
5. Verify release artifact exists:
  - app/build/outputs/apk/release/app-release.apk
6. Smoke-test release APK install on a clean device:
  - App opens
  - Record save works
  - History and Report render expected month data
  - Settings export/import still works
7. Update changelog section in PROJECT-NOTES.md with what changed
8. Commit with clear message and create a Git tag (example: v1.0.1)
9. Keep release-keystore.jks and passwords private

## License
Private/internal project unless you add an explicit license file.
