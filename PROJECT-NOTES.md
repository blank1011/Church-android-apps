# Church Finances Offline — Project Notes

## Snapshot
Offline-first Android church finance app built with Kotlin, Compose, and Room.
Single-church profile per device, no login required, core flows work without internet.

- Min SDK: 24
- Target SDK: 35
- Package: com.churchfinances.offline

## Finalized Functional Scope

### Core Data and Persistence
- Room entities for church profile, services, givers, giving records, and app settings
- Repository-driven CRUD and range-based totals
- Data update path fixed to avoid data loss when editing church profile

### Record Flow
- Fixed categories:
	- Tithes and Offering
	- Pledge
	- Mission
	- Conference Pledge
- Fixed service options
- Date picker supports recording past/future giving dates
- Allocation behavior supports tithes split and non-tithes direct allocation target

### Dashboard (Home)
- Top title format: Dashboard - <Church Name>
- Month navigation controls with previous/next month
- Month-focused interactive bar chart
- Bars show only giving days (reduced visual gaps)
- Tap a bar to display date and amount detail
- Summary cards for Today, Week, Month, and All
- Header church info card removed (moved into top title)

### History
- Search by giver
- Range filters (All, Today, Week, Month)
- Month navigation supports past and future months
- Swipe-to-delete and edit support

### Report
- Range filters plus month navigation
- Service filtering
- Allocation breakdown and grouped summaries
- Month navigation supports future-dated records

### Settings and Data Utilities
- Church profile editing
- Allocation editor (add/edit/delete)
- Haptics/date-format settings
- Backup export/import (text payload)
- Integrity check utilities

### Branding and Visual Polish
- Dark-first visual style
- Top bar includes app logo beside section title
- Launcher icon updated with adaptive transparent foreground
- Bottom-tab interaction ripple/flash removed for smoother transitions

## Release Signing Status
- Local release signing is configured from local.properties entries:
	- RELEASE_STORE_FILE
	- RELEASE_STORE_PASSWORD
	- RELEASE_KEY_ALIAS
	- RELEASE_KEY_PASSWORD
- Keystore file used locally: release-keystore.jks
- Keystore excluded via .gitignore

## Build Outputs

### Debug
- Typical paths:
	- app/build/intermediates/apk/debug/app-debug.apk
	- app/build/outputs/apk/debug/app-debug.apk

### Release
- Signed release APK:
	- app/build/outputs/apk/release/app-release.apk
- Convenience root copy:
	- church-finances-release.apk

## Notes for GitHub Upload
- local.properties should remain untracked
- Do not commit keystore passwords or private keys
- Keep release-keystore.jks private
- Sideloaded APKs may still show Play Protect warnings; this is normal before Play distribution

## Recommended Next Steps
- Add screenshots and a short demo GIF for repository presentation
- Add LICENSE if project is intended for sharing
- Add versioning/release notes policy before broader distribution
