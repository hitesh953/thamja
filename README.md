# Thamja

Premium minimalist Android app for digital wellbeing and app blocking. When you open a restricted app during your focus window, Thamja draws a full-screen "Take a Break" overlay with a 5-second countdown before you can continue.

Kotlin, Jetpack Compose, single-Activity, Material 3.

## Architecture

Clean separation between UI / Service / Data layers. No DI framework — the dependency graph is small enough to wire by hand in `ThamjaApplication`.

```
com.thamja.wellbeing
├── ThamjaApplication.kt      // Hand-rolled DI container (singletons)
├── MainActivity.kt           // Single Compose-hosting activity
├── data/                     // Persistence + domain models
│   ├── model/
│   │   ├── Schedule.kt
│   │   ├── InstalledApp.kt
│   │   └── BlockEvent.kt
│   ├── PreferencesManager.kt // DataStore<Preferences> wrapper
│   ├── BlockingRepository.kt // SoT — DataStore + in-memory StateFlows
│   └── InstalledAppsProvider.kt
├── accessibility/
│   └── AppMonitorService.kt  // AccessibilityService — detects foreground app
├── overlay/
│   ├── OverlayService.kt     // Foreground service + WindowManager overlay
│   ├── OverlayContent.kt     // Compose UI for the block screen
│   └── OverlayLifecycleOwner.kt
├── ui/
│   ├── theme/                // Color/Type/Theme tokens
│   ├── components/           // Cards, rows, search bar, metric card
│   ├── screens/              // Dashboard, App selection, Schedule, Permissions
│   ├── navigation/           // ThamjaApp shell + bottom bar
│   └── viewmodel/            // BlockingViewModel
└── util/
    ├── TimeRangeChecker.kt   // Same-day + overnight window logic
    └── PermissionHelper.kt   // Overlay + accessibility permission helpers
```

## How blocking works end-to-end

1. **AppMonitorService** (AccessibilityService) receives `TYPE_WINDOW_STATE_CHANGED` and reads the foreground package name.
2. The service calls `BlockingRepository.shouldBlock(pkg)` — a synchronous check against in-memory StateFlows kept in sync with DataStore. The check covers: schedule enabled, package on the blocked list, current time inside the focus window, package not currently snoozed.
3. If the answer is yes, `OverlayService` is started with the offending package as an extra.
4. **OverlayService** promotes itself to a foreground service (Android 14+ requires `specialUse` type), then attaches a `ComposeView` to `WindowManager` as a `TYPE_APPLICATION_OVERLAY`.
5. **OverlayContent** renders the dark "Take a Break" screen with a circular countdown. *Continue Anyway* stays disabled until the countdown finishes; *Close App* is always live and routes the user to the launcher.
6. *Continue Anyway* triggers `repository.snooze(pkg)` (5-minute window) so the overlay doesn't re-fire on every subsequent window event from the same app.

## Time-range logic

`TimeRangeChecker.isWithin(now, start, end)`:

- **same-day** (start < end): `start <= now < end`
- **overnight** (start > end): `now >= start || now < end` (e.g. 22:00 → 08:00)
- **start == end**: treated as 24-hour window

## Required permissions

Both must be granted by the user in system Settings — neither can be requested via the runtime permission API.

| Permission | Why | Where to grant |
|---|---|---|
| `SYSTEM_ALERT_WINDOW` | Draw the block overlay above other apps | Settings → Apps → Thamja → Display over other apps |
| `BIND_ACCESSIBILITY_SERVICE` | Detect which app is in the foreground | Settings → Accessibility → Thamja App Monitor |

The Permissions screen deep-links into both via `PermissionHelper`.

`POST_NOTIFICATIONS` is requested implicitly (Android 13+) for the overlay foreground service notification.

## Build

```bash
./gradlew assembleDebug
./gradlew installDebug
```

- minSdk 26 (Android 8) — needed for `LocalTime`, `TYPE_APPLICATION_OVERLAY`, foreground services with overlay.
- targetSdk 34
- Compose BOM 2024.06.00, Kotlin 1.9.24

## Why these design choices

**AccessibilityService over UsageStatsManager.** UsageStatsManager has multi-second polling latency; the user can browse a blocked app for 3–5s before we'd notice. AccessibilityService delivers `TYPE_WINDOW_STATE_CHANGED` in <100ms.

**Foreground service for the overlay.** Background-start restrictions on Android 11+ make plain Services unreliable for showing overlays. Foreground promotion guarantees the window goes up.

**Custom `LifecycleOwner` for the ComposeView.** ComposeView needs a `LifecycleOwner`, `ViewModelStoreOwner`, and `SavedStateRegistryOwner`. Activities provide all three; a WindowManager-attached View does not. `OverlayLifecycleOwner` supplies them and is driven manually (CREATED → STARTED → RESUMED → DESTROYED) by `OverlayService`.

**StateFlow mirror in front of DataStore.** The AccessibilityService callback runs on a binder thread and must answer "block?" synchronously. `BlockingRepository` mirrors DataStore into StateFlows so `shouldBlock()` is a fast in-memory lookup.

**No Hilt/Dagger/Koin.** The graph is three singletons. Hand wiring in `ThamjaApplication` is faster to read and adds zero APK weight.

## Test it manually

1. Install a debug build, launch the app.
2. Tap "Grant permissions" and enable both toggles in Settings.
3. Go to Apps tab, switch on a couple of apps you have installed.
4. Schedule tab: set a focus window that includes "now" — easiest is start time = a couple of minutes ago, end time = an hour from now.
5. Press home, open one of the apps you toggled on. The overlay should appear within ~1 second.

## Known follow-ups (intentionally out of scope)

- Per-app schedules (currently one global window).
- Persisted block-event history beyond today's count.
- Light theme variant (the dark scheme is the brand).
- Coil-backed icon loading for the App Selection list (current Drawable-to-Bitmap conversion is fine for typical phone sizes).
