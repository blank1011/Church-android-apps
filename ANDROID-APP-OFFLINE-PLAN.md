# Android App Plan (Offline, No Church Login)

## Goal
Build an Android app that matches the core web app behavior for recording and managing church finances, but:
- No church login/auth flow
- Works fully offline by default
- Data stays on device unless export/import is used

## Product Direction
- Single-church mode per installation (the device belongs to one church setup)
- Fast data entry first, reporting second, admin tools third
- Mobile-first UX with strong support for low-connectivity environments

## Core Screens (Match Web App)
- Home/Dashboard
- Record
- History
- Report
- Settings
- Admin (optional as a section under Settings if needed)

## Features To Build

### 1) Church Setup (No Login)
- First-run setup wizard:
  - Church name
  - Default currency
  - Optional address/contact
- Save locally as app profile
- Ability to edit church info in Settings

### 2) Dashboard/Home
- Totals summary:
  - Today
  - This week
  - This month
  - Selected period
- Trend chart (daily/weekly)
- Quick actions:
  - Add giving
  - Add service
  - View recent records
- Empty state UI when no records

### 3) Record Flow
- Add service (date, service name/type, notes)
- Add giving record:
  - Giver (optional or selected from saved givers)
  - Amount
  - Category/allocation tags
  - Service/date reference
  - Notes
- Validation for required fields and numeric amounts
- Success/error feedback (toast/snackbar)
- Optional vibration feedback for save/delete

### 4) History
- List all records by date
- Search and filter:
  - Date range
  - Giver
  - Category
- Swipe-to-delete with confirmation
- Edit existing entry
- Pull-to-refresh should refresh local queries/state

### 5) Report
- Range-based reports (daily, weekly, monthly, custom)
- Breakdown by allocation/category
- Total collections summary
- Service-based summaries
- Export report to CSV/PDF (phase 2)

### 6) Settings
- Allocation percentages/values (same logic as web)
- Manage givers list (add/edit/delete)
- App preferences:
  - Currency
  - Date format
  - Haptics on/off
- Data tools:
  - Export local backup
  - Import backup
  - Clear all data with safety confirmation

### 7) Admin (Optional)
- Migration/debug tools for local data
- Data integrity check (invalid amounts, orphan records)
- Recalculate summaries/caches

## Offline-First Technical Design

### Local Database
- Use Room (SQLite) as source of truth
- Entities:
  - ChurchProfile
  - Service
  - Giving
  - Giver
  - Settings

### Data Access
- Repository layer between UI and Room
- Use Kotlin Flow for reactive UI updates
- Keep derived totals in queries or computed view models

### No Login Model
- Remove auth and token handling entirely
- Store a single local church profile ID
- Scope all data to that local profile

### Backup Strategy
- JSON export/import for full data portability
- Optional encrypted backup file in phase 2

## Suggested Tech Stack
- Kotlin + Jetpack Compose
- Room + Kotlin Coroutines + Flow
- Navigation Compose
- ViewModel + state holder pattern
- MPAndroidChart or Compose chart library for trends
- WorkManager only if future sync is added

## Data Model Draft

### ChurchProfile
- id
- name
- currency
- address
- contact
- createdAt
- updatedAt

### Service
- id
- churchProfileId
- serviceDate
- serviceName
- notes
- createdAt
- updatedAt

### Giver
- id
- churchProfileId
- name
- contact
- isActive
- createdAt
- updatedAt

### Giving
- id
- churchProfileId
- serviceId (nullable)
- giverId (nullable)
- amount
- category
- notes
- givingDate
- createdAt
- updatedAt

### Settings
- id
- churchProfileId
- allocationConfig (json)
- hapticsEnabled
- dateFormat
- updatedAt

## Non-Functional Requirements
- App opens and works with no network
- Cold start under 2 seconds on mid-range Android device
- All CRUD actions complete without internet
- No cross-church data leakage by design (single-church local scope)
- Basic accessibility: readable text sizes, contrast, touch target sizes

## Delivery Plan

### Phase 1 (MVP)
- Church setup (no login)
- Record, History, Dashboard basic summaries
- Settings allocations + givers
- Local database + migrations

### Phase 2
- Advanced reports + chart polish
- Export/import backup
- Better empty states, skeleton loaders, haptics tuning

### Phase 3
- Admin maintenance tools
- Optional cloud sync strategy (still no login by default)

## QA Checklist
- Fresh install setup works offline
- Add/edit/delete giving and service records
- History filters return correct local data
- Reports match History totals
- Settings allocations persist across app restarts
- Backup export/import round-trip is valid
- Large dataset performance check (10k records)

## New Session Starter
Use this prompt when starting a new build session:

"Build the Android app MVP for church finance tracking using Kotlin + Compose + Room. No login/auth. Offline-first only. Implement Church Setup, Record, History, Dashboard, and Settings (allocations + givers). Use a clean architecture with repositories, ViewModels, and Flow. Start with the database schema and feature-by-feature screens."
