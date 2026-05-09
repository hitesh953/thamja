# Thamja Project Context

## Project Overview
**Thamja** is a premium minimalist Android app for digital wellbeing and app blocking. When users open a restricted app during a configured focus window, the app displays a full-screen "Take a Break" overlay with a 5-second countdown before access is granted.

## Tech Stack
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Architecture**: Single-Activity app with Material 3 design
- **Min SDK**: 26 (Android 8) — required for `LocalTime`, `TYPE_APPLICATION_OVERLAY`, foreground services with overlay
- **Target SDK**: 34
- **Compose BOM**: 2024.06.00
- **Kotlin**: 1.9.24

## Core Architecture

The app follows a clean three-layer separation:

```
UI Layer
├── Screens (Dashboard, App selection, Schedule, Permissions)
├── Components (Cards, rows, search bar, metric cards)
├── Navigation (Bottom bar with ThamjaApp shell)
└── ViewModel (BlockingViewModel)

Service Layer
├── AppMonitorService (AccessibilityService — detects foreground app)
├── OverlayService (Foreground service + WindowManager overlay)
└── ThamjaApplication (Hand-rolled DI container, no frameworks)

Data Layer
├── PreferencesManager (DataStore<Preferences> wrapper)
├── BlockingRepository (Single source of truth — DataStore + in-memory StateFlows)
├── InstalledAppsProvider (App enumeration)
└── Models (Schedule, InstalledApp, BlockEvent)
```

**No DI Framework**: Dependency graph is small enough to wire by hand in `ThamjaApplication`.

## How App Blocking Works (End-to-End)

1. **Detection** — `AppMonitorService` (AccessibilityService) detects `TYPE_WINDOW_STATE_CHANGED` and reads the foreground package name
2. **Decision** — Calls `BlockingRepository.shouldBlock(pkg)` — a synchronous in-memory check against StateFlows (synced with DataStore). Covers:
   - Schedule enabled
   - Package on blocked list
   - Current time inside focus window
   - Package not snoozed
3. **Trigger** — If block is needed, `OverlayService` is started with the package as an extra
4. **Display** — OverlayService promotes itself to foreground (required for Android 14+ with `specialUse` type), then attaches a ComposeView to WindowManager as TYPE_APPLICATION_OVERLAY
5. **UI** — OverlayContent renders dark "Take a Break" screen with circular countdown. *Continue Anyway* disabled until countdown finishes; *Close App* always live (routes to launcher)
6. **Snooze** — *Continue Anyway* triggers `repository.snooze(pkg)` (5-minute window) so overlay doesn't re-fire on subsequent events from same app

## Time-Range Logic

`TimeRangeChecker.isWithin(now, start, end)`:
- **Same-day** (start < end): `start <= now < end`
- **Overnight** (start > end): `now >= start || now < end` (e.g., 22:00 → 08:00)
- **All-day** (start == end): treated as 24-hour window

## Required Permissions

Both must be granted by user in system Settings (not via runtime API):

| Permission | Purpose | Where to Grant |
|---|---|---|
| `SYSTEM_ALERT_WINDOW` | Draw block overlay above other apps | Settings → Apps → Thamja → Display over other apps |
| `BIND_ACCESSIBILITY_SERVICE` | Detect foreground app | Settings → Accessibility → Thamja App Monitor |

`POST_NOTIFICATIONS` is requested implicitly (Android 13+) for foreground service notification.

## Key Design Decisions

| Decision | Rationale |
|---|---|
| **AccessibilityService** over UsageStatsManager | UsageStatsManager has multi-second polling latency; AccessibilityService delivers TYPE_WINDOW_STATE_CHANGED in <100ms |
| **Foreground service for overlay** | Background-start restrictions on Android 11+ make plain Services unreliable for overlays; foreground promotion guarantees the window goes up |
| **Custom LifecycleOwner** | ComposeView attached to WindowManager needs LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner — Activities provide these, but Views don't; `OverlayLifecycleOwner` supplies them manually (CREATED → STARTED → RESUMED → DESTROYED) |
| **StateFlow mirror in DataStore** | Accessibility callback runs on binder thread and must answer "block?" synchronously; StateFlow mirror keeps an in-memory copy for fast lookup |
| **Hand-rolled DI** | Small dependency graph (3 singletons); adds zero APK weight; faster to read than framework-based DI |

## Build Commands

```bash
# Debug build
./gradlew assembleDebug

# Install debug build
./gradlew installDebug

# Run tests
./gradlew test
```

## Manual Testing

1. Install debug build and launch app
2. Tap "Grant permissions" and enable both toggles in Settings
3. Go to Apps tab, toggle on a couple of apps
4. Schedule tab: set focus window that includes "now" (easiest: start = 2 mins ago, end = 1 hour from now)
5. Press home, open one of the toggled apps — overlay should appear within ~1 second

## Known Follow-ups (Out of Scope)

- Per-app schedules (currently one global window)
- Persisted block-event history beyond today's count
- Light theme variant (dark scheme is the brand)
- Coil-backed icon loading for App Selection list

## File Structure Summary

```
com.thamja.wellbeing/
├── ThamjaApplication.kt       # Hand-rolled DI container
├── MainActivity.kt            # Single Compose-hosting activity
├── data/                      # Persistence + domain models
├── accessibility/             # AppMonitorService (AccessibilityService)
├── overlay/                   # OverlayService + OverlayContent + LifecycleOwner
├── ui/                        # Theme, components, screens, navigation, viewmodel
└── util/                      # TimeRangeChecker, PermissionHelper
```

## Project Status

- Active development
- Kotlin 1.9.24, Compose BOM 2024.06.00
- No external DI framework (hand-wired in ThamjaApplication)
- Single Activity architecture with Material 3 design
