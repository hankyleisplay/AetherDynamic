# HANDOFF — AetherDynamic Liquid Glass 2.1 Final Polish

- **Branch**: `main` (`425aabe`, PR #5 merged from `feat/liquid-glass-2-1-polish`)
- **Status**: **PR #5 merged into `main` (`425aabe`)** and releasing **`v0.4.1` (`versionCode = 18`)**. All `main` CI jobs (Unit Tests, Signed Release APK, Android 15 Emulator Smoke Test) passed (`53282235387`).
- **Prior release**: PR #4 merged (`022e5d4`) and `v0.4.0` published with passing CI (`53135928315`).
- **Constraints honored**: Zero signing/Secrets/manifest/LICENSE edits, zero WebView, zero ads/paywalls/tracking, zero unauthorized cross-app screen capture, brand-neutral UI/docs/comments, zero drawn substitute brand icons.

## 1. P0 — Landscape Overlay Fix (Samsung Galaxy Tab A9+)

Real-device report on **Samsung Galaxy Tab A9+** after `v0.4.0`:
- Portrait works → Landscape disappears → Portrait auto-recovers.

### Proven Root Cause
- Prior versions (`<= v0.3.1`) defaulted `IslandSettings.hideInLandscape = true`, so `Prefs.save()` wrote `"hideInLandscape" = true` into `aether_dynamic_prefs`.
- `v0.4.0` only changed the fallback default when the key was absent (`p.getBoolean("hideInLandscape", false)`). Upgraded Tab A9+ installations therefore still loaded the persisted `true` value, hiding the overlay on every landscape rotation and restoring on portrait.
- Additionally, manual `horizontalOffsetDp` was not clamped across narrow split-screen/landscape viewports, and expanded `topOffsetDp` could drop to `2dp` on bezel tablets (`statusBarHeightDp = 28`).
- Game Mode was verified to be completely independent of orientation (`IslandEngine` checks `foregroundGameActive || manualGameModeActive`, never `isLandscape`).

### Implemented Fix (`131dc33`)
- [`OverlayRotationCoordinator.kt`](app/src/main/java/com/aether/dynamic/island/OverlayRotationCoordinator.kt):
  - Added `PREF_SCHEMA_VERSION_LANDSCAPE_OPT_IN = 2` and `migrateHideInLandscape(storedSchemaVersion, storedHideInLandscape)`.
  - Added `clampHorizontalOffsetDp(horizontalOffsetDp, screenWidthDp, capsuleWidthDp)` and `resolveSafeTopOffsetDp(userTopOffsetDp, statusBarHeightDp, cutoutBottomDp, expanded, fillStatusBarGap)`.
- [`IslandState.kt`](app/src/main/java/com/aether/dynamic/island/IslandState.kt): `Prefs.load()` reads `prefSchemaVersion` (default `1`), migrates `< 2` to `hideInLandscape = false` once, writes `prefSchemaVersion = 2`, and `Prefs.save()` always persists `prefSchemaVersion = 2` so future user toggles are honored.
- [`ExpandedIslandMetrics.kt`](app/src/main/java/com/aether/dynamic/island/ExpandedIslandMetrics.kt) & [`IslandOverlayController.kt`](app/src/main/java/com/aether/dynamic/island/IslandOverlayController.kt):
  - Routed expanded `topOffsetDp` and `animatedTopOffset` through `resolveSafeTopOffsetDp(...)` (`>= 12dp` breathing clearance on bezel tablets without top cutout; `>= maxOf(userTopOffsetDp, 10)` when a top cutout is present).
  - Clamped `horizontalOffsetDp` in both `composeView` and `buildProxyLayoutParams`.
  - Added concise privacy-safe `Log.d("AetherOverlay", ...)` diagnostics on rotation/display-change, visibility flips, and window reattach (never logs notification text, titles, or package names).
- [`AppStrings.kt`](app/src/main/java/com/aether/dynamic/ui/AppStrings.kt): Updated bilingual `hideLandscapeTitle` / `hideLandscapeDesc` to explicitly state off-by-default and auto-restore in portrait.

## 2. P1 — Liquid Glass 2.1 Final Polish (`dcc1d54`)
- **Restrained Optical Halo**:
  - [`Theme.kt`](app/src/main/java/com/aether/dynamic/ui/Theme.kt): Dialed down `glassBorderTop`, `glassSpecularTop`, and `navBarBorder` across `DarkGlassPalette` and `LightGlassPalette`; brightened `AetherPurple` to `0xFFC978FF`.
  - [`LiquidGlassEngine.kt`](app/src/main/java/com/aether/dynamic/ui/LiquidGlassEngine.kt): Lowered AGSL `rimAlpha` / `lineAlpha` / `glazeAlpha` and alpha clamp (`0.30`), tightened `borderWidth` (`0.65 / 0.75 / 0.85 / 0.90.dp`), and added subtle inner bottom-edge shading in both `FROSTED_STATIC` and non-AGSL `RENDER_EFFECT_BLUR` paths.
- **Dark-Surface Accent Contrast**:
  - [`AetherDesignSystem.kt`](app/src/main/java/com/aether/dynamic/ui/AetherDesignSystem.kt): Added pure JVM-testable `ensureDarkSurfaceTextArgb(...)` / `ensureDarkSurfaceTextColor(...)` lifting dark purples/navies to relative luminance `>= 0.36f`.
  - Applied in [`DynamicNotificationListener.kt`](app/src/main/java/com/aether/dynamic/notify/DynamicNotificationListener.kt) (`notification.color`) and [`IslandContent.kt`](app/src/main/java/com/aether/dynamic/island/IslandContent.kt) (`NotificationExpanded`, `DownloadExpanded`, `PersistentActivityExpanded`, `DualActivityExpandedHeader`, pager dots).
- **Expanded Content & Switcher Readability** ([`IslandContent.kt`](app/src/main/java/com/aether/dynamic/island/IslandContent.kt)):
  - Boosted notification Reply/standard action pill contrast and `ActionPillButton` (`14dp x 8dp` padding, `13.5.sp`).
  - Restructured `MusicExpanded` (`56.dp` artwork, `11.dp` gap, Row 1 = 2-line `media.title` + compact `IslandWaveform`, Row 2 = `artist · appLabel` + audio output pill + `flanking.extra`) so long song titles no longer truncate prematurely.
  - Upgraded `DualActivityExpandedHeader` to a segmented glass trough honoring Reduce Motion, and refined >2-item pager dots (`4.dp` height, `18/5.dp` width) with a tabular `x/y` indicator.

## 3. P3 — Collapsible Navigation Sidebar (DataStore) & Launcher App Icon Sync (`3686441`)
- **Jetpack DataStore Persistence**: Added `androidx.datastore:datastore-preferences:1.1.7` (`gradle/libs.versions.toml`, `app/build.gradle.kts`).
- [`NavigationSidebarState.kt`](app/src/main/java/com/aether/dynamic/ui/NavigationSidebarState.kt):
  - `NavigationSidebarMode { EXPANDED, COMPACT, COLLAPSED }`.
  - Pure JVM-testable `NavigationSidebarSpec` (`212dp / 76dp / 0dp` widths, `collapseStep`, `expandStep`, `cycleMode`, `parseMode` defaulting to `COMPACT`).
  - `NavigationSidebarPrefs` persisting mode in `aether_navigation_prefs` DataStore Preferences across app restarts.
- [`AdaptiveLayout.kt`](app/src/main/java/com/aether/dynamic/ui/AdaptiveLayout.kt): Reclaims full window width (`railWidth = 0f`, `gutter = 0f`) when `COLLAPSED` and raises `maxSingleColumnWidthDp` (`860f`) and `maxTwoColumnWidthDp` (`1320f`).
- [`LiquidGlass.kt`](app/src/main/java/com/aether/dynamic/ui/LiquidGlass.kt) & [`MainActivity.kt`](app/src/main/java/com/aether/dynamic/MainActivity.kt):
  - Replaced the fixed drawn-emblem rail with `LiquidGlassNavigationSidebar` (spring-animated width, `clipToBounds`, 44dp+ bottom mode buttons, bilingual accessibility descriptions, Reduce Motion support).
  - Added floating `LiquidGlassSidebarExpandHandle` rendered inside a clean `AnimatedVisibility` top row when `COLLAPSED` so cards are never overlapped.
  - Preserved `tabContent()` in the exact same `Box(Modifier.weight(1f).fillMaxSize())` slot across all 3 modes so active tab and scroll positions never reset.
- [`LauncherAppIcon.kt`](app/src/main/java/com/aether/dynamic/ui/LauncherAppIcon.kt) & [`DashboardComponents.kt`](app/src/main/java/com/aether/dynamic/ui/DashboardComponents.kt):
  - Loads the real installed icon via `PackageManager.getApplicationIcon(context.applicationInfo)` rendered at exact physical pixel size (supports Android Adaptive Icons and automatically tracks `AndroidManifest` & Build Variant icon changes).
  - Shown at the top of `LiquidGlassNavigationSidebar` (when visible), inside `LiquidGlassSidebarExpandHandle` (when collapsed), and left of `"Aether Dynamic"` in `DashboardMasterHeader` on phones or collapsed tablet mode.

## 4. P2 — Verification Matrix (Honest Disclosure)

| Check | Status | Notes |
| --- | --- | --- |
| Gradle `:app:testDebugUnitTest` | PASS | **116 tests, 0 failures, 0 errors, 0 skipped** across **19 suites** (+10 new tests: `OverlayRotationCoordinatorTest` +5, `LiquidGlassEngineTest` +1, `ExpandedIslandMetricsTest` +1, `NavigationSidebarTest` +3, `AppStringsTest` expanded). |
| Gradle `:app:lintDebug` | PASS | **0 Errors**, 16 warnings (12 baseline dependency/SDK warnings + 1 DataStore newer-version hint + 3 minor cosmetic hints in `LauncherAppIcon.kt`). |
| Gradle `:app:assembleDebug` | PASS | `app/build/outputs/apk/debug/app-debug.apk` (`61M`). |
| `aapt2 dump permissions` | PASS | No unexpected permissions added (only standard AndroidX `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` merged alongside existing manifest permissions). |
| Brand neutrality scan (`app/src/main/`) | PASS | Zero unauthorized brand wording; only the 4 pre-existing legacy preference migration keys remain in `IslandState.kt` and `SettingsBackup.kt`. |
| PR GitHub Actions CI | Pending | Triggered upon opening PR against `main`. |
| **Physical Samsung Galaxy Tab A9+ tests** | **NOT verified in VM** | No `/dev/kvm` or physical tablet hardware is attached to this cloud Linux VM. **No real-device FPS, GPU timing, or hardware screenshot claims are fabricated.** |

### Physical Device Regression Checklist (Samsung Galaxy Tab A9+)
- [ ] Upgrade directly from `v0.3.1` / `v0.4.0` → confirm `hideInLandscape` migrates to **off** and Dynamic Island renders in both `ROTATION_90` and `ROTATION_270`.
- [ ] Toggle `hideInLandscape` **on** → hides in landscape, auto-restores in portrait, and persists across app restarts.
- [ ] 20+ consecutive rotations while collapsed, expanded, music playing, and dual-activity active.
- [ ] Verify Game Mode stays completely independent of orientation.
- [ ] Verify sidebar `EXPANDED` / `COMPACT` / `COLLAPSED` switching, spring motion, scroll preservation, DataStore persistence after app restart, and launcher icon match on both sidebar and Dashboard header.

## 5. Known Android Platform Limitations
- Android isolates pixels rendered by other apps; cross-app Dynamic Island overlays use safe Fresnel-inspired rim lighting and subtle optical shading rather than unauthorized screen capture.
- Physical device rotation timing and real Adaptive Icon masking vary slightly by OEM launcher/system theme; verify on target hardware after PR merge.

## 6. Phased Commits on `feat/liquid-glass-2-1-polish`
1. `131dc33` — `fix(landscape): migrate legacy hideInLandscape default and harden both landscape orientations`
2. `dcc1d54` — `feat(ui): polish Liquid Glass 2.1 optics, purple contrast, and expanded music/switcher layouts`
3. `3686441` — `feat(nav): add collapsible DataStore Liquid Glass sidebar and sync Launcher App Icon`
4. Commit #4 — `docs: update HANDOFF for Liquid Glass 2.1 Final Polish`
