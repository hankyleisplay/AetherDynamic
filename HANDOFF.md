# HANDOFF — AetherDynamic v0.5.0 (Aether Glass Evolution)

- **Branch**: `feat/v0-5-0-aether-glass-evolution` (branched from `main` at `5e566d1`, `v0.4.1` / `versionCode = 18`)
- **Target Version**: `v0.5.0` (`versionCode = 19`, `versionName = "0.5.0"`)
- **Status**: Implementation complete across 6 phased commits; ready for Pull Request review against `main`. **Not merged to `main` and no Release published.**
- **License**: No `LICENSE` file exists in the repository. Per project rules, none was created — please confirm desired open-source license (e.g., MIT, Apache-2.0, GPL-3.0).
- **Hard constraints honored**: Zero WebView/HTML/CSS UI faking, zero ads/trackers/paywalls, zero formal signing/secret changes, zero debug-key fallback, zero unauthorized cross-app screen capture (`MediaProjection`, Accessibility screenshots, root, hidden APIs), brand-neutral UI/docs/new code.

---

## 1. Architecture Summary (6 Phased Commits)

### Commit 1 (`8cbc5a7`) — P0: Power Engine 2.0
- **[`PowerScheduleCoordinator.kt`](app/src/main/java/com/aether/dynamic/island/PowerScheduleCoordinator.kt)**: Pure JVM scheduler computing the next exact wake delay. Returns `null` (zero polling) when screen is off or idle. Uses monotonic `elapsedRealtime()` for timer expiry and filters strictly future wall-clock timestamps (`> nowWallMs`) so already-expired notifications sitting in `IslandBus.notifications` never trigger a busy loop.
- **[`IslandLiveClockLeaves.kt`](app/src/main/java/com/aether/dynamic/island/IslandLiveClockLeaves.kt)**: Leaf Composables (`LiveClockText`, `LiveDateText`, `LiveRelativeTimeText`, `LiveElapsedText`, `LiveCountdownLeafText`, `LiveTimerProgressRing`, `rememberLiveMusicPositionMs`) isolating per-second/per-frame ticks from the outer `IslandCapsule`.
- **[`IslandState.kt`](app/src/main/java/com/aether/dynamic/island/IslandState.kt)**, **[`MediaWatcher.kt`](app/src/main/java/com/aether/dynamic/island/MediaWatcher.kt)**, **[`IslandService.kt`](app/src/main/java/com/aether/dynamic/island/IslandService.kt)**, **[`IslandOverlayController.kt`](app/src/main/java/com/aether/dynamic/island/IslandOverlayController.kt)**, **[`IslandContent.kt`](app/src/main/java/com/aether/dynamic/island/IslandContent.kt)**, **[`MainActivity.kt`](app/src/main/java/com/aether/dynamic/MainActivity.kt)**: Replaced periodic `startTicker()` / 1500ms `nowMillisFlow` with `collectLatest` deadline scheduling (`IslandBus.deadlineEpoch`), immediate sync on `ACTION_SCREEN_ON` / `USER_PRESENT`, monotonic `TimerState.endAtElapsedRealtimeMs` / `MediaState.lastUpdatedElapsedMs` / `expandedSinceElapsedMs`, and `useLiveLeafClocks = true`.

### Commit 2 (`2a56c6b`) — P1: Motion Engine 3.0
- **[`IslandMotionEngine.kt`](app/src/main/java/com/aether/dynamic/island/IslandMotionEngine.kt)**: Added `MotionTuningOverrides`, `LocalIslandMotionTuning`, `springParams(..., tuning)`, `springSpec`, `animationSpec(..., tuning)`, `estimatedSettleMs`, `targetPhaseFor`, and `PhaseTransitionTracker.transitionCount`.
- **[`IslandEffects.kt`](app/src/main/java/com/aether/dynamic/island/IslandEffects.kt)**, **[`IslandContent.kt`](app/src/main/java/com/aether/dynamic/island/IslandContent.kt)**, **[`IslandOverlayController.kt`](app/src/main/java/com/aether/dynamic/island/IslandOverlayController.kt)**: Delegated `islandSpringSpec`, `islandMorphSpringSpec`, `islandTransitionSpec`, `IslandContentTransition`, waveform thumb spring, and `overlayTopOffset` to `IslandMotionEngine`; wired live `PhaseTransitionTracker` inside `IslandCapsule` forwarding `IslandBus.observedPhase` with stale-token protection and Reduce Motion support.

### Commit 3 (`56018b6`) — P2: Native Liquid Glass 3.0
- **[`LiquidGlassMaterialConfig.kt`](app/src/main/java/com/aether/dynamic/ui/LiquidGlassMaterialConfig.kt)**: All 10 tunable optical/spring parameters with non-finite/range clamping, `LocalLiquidGlassConfig`, `GlassFallbackReason`, and `GlassPipelineDiagnostics`.
- **[`LiquidGlassBackdropHost.kt`](app/src/main/java/com/aether/dynamic/ui/LiquidGlassBackdropHost.kt)**: Pure-GPU `rememberGraphicsLayer()` (`RenderNode`) backdrop host (`LiquidGlassBackdropState`, `LocalGlassBackdropState`, `LiquidGlassBackdropSource`). Zero `Bitmap` allocations, zero GPU→CPU pixel readbacks, non-recursive recording (`@Volatile` flags).
- **[`LiquidGlassEngine.kt`](app/src/main/java/com/aether/dynamic/ui/LiquidGlassEngine.kt)**, **[`AetherDesignSystem.kt`](app/src/main/java/com/aether/dynamic/ui/AetherDesignSystem.kt)**, **[`LiquidGlass.kt`](app/src/main/java/com/aether/dynamic/ui/LiquidGlass.kt)**, **[`MainActivity.kt`](app/src/main/java/com/aether/dynamic/MainActivity.kt)**: Implemented `LIQUID_GLASS_REFRACTION_AGSL` (`uniform shader uBackdrop`) chained after Gaussian blur via `RenderEffect.createChainEffect(refractEffect, blurEffect)` on Layer 1 strictly behind unblurred `content()`. Phone layout wraps `tabContent()` in `LiquidGlassBackdropSource` with `nestedScroll` invalidation behind overlaid `LiquidGlassBottomBar` (with `96.dp` bottom clearance).

### Commit 4 (`d467741`) — P3: Island Glass Engine & GPU Metaball Fusion
- **[`IslandGlassRenderer.kt`](app/src/main/java/com/aether/dynamic/island/IslandGlassRenderer.kt)** & **[`IslandContent.kt`](app/src/main/java/com/aether/dynamic/island/IslandContent.kt)**:
  - `IslandGlassBackend` + `resolveIslandGlassBackend` (checks API 33+, `performanceProfile.effectiveTier`, `!DevicePerformanceProfile.isSoftwareRendererDevice()`, and runtime shader-init guard).
  - `ISLAND_CAPSULE_AGSL` → `IslandOpticalSurface` for main capsule and `SecondarySatelliteBubble` (independent top/bottom corner radii, SDF rim lighting, directional specular highlight).
  - `ISLAND_ALBUM_ART_AGSL` → `Modifier.islandAlbumArtOpticalEffect` (legal optical lens sheen on own album artwork only).
  - `ISLAND_METABALL_AGSL` → `IslandMetaballBridge` (`smin` smooth-union dual-activity fusion with automatic Canvas Bézier fallback).

### Commit 5 (`8102056`) — P4: Material Debug Lab
- **[`MaterialDebugLabScreen.kt`](app/src/main/java/com/aether/dynamic/ui/MaterialDebugLabScreen.kt)**, **[`AppStrings.kt`](app/src/main/java/com/aether/dynamic/ui/AppStrings.kt)**, **[`MainActivity.kt`](app/src/main/java/com/aether/dynamic/MainActivity.kt)**:
  - Entry card under **Style / 外觀** tab with `BackHandler`.
  - Real `withFrameNanos` rolling 30-frame FPS & frame time ms readout (no fake metrics).
  - Live `GlassPipelineDiagnostics` card + `RenderQualityMode` chips.
  - `LiquidGlassBackdropSource` stage with Checkerboard / Gradient / Scrollable Content, v0.5 Real vs v0.4 Simulated toggle (side-by-side on wide layouts), 5-preset live `IslandCapsule` preview displaying `observedPhase`, all 10 sliders, and Reset Defaults.

### Commit 6 — P5 & P6: SettingsBackup v2, Lint Cleanup, Gradle Wrapper, Compose UI Tests, CI & Docs
- **[`SettingsBackup.kt`](app/src/main/java/com/aether/dynamic/island/SettingsBackup.kt)**, **[`SettingsCards.kt`](app/src/main/java/com/aether/dynamic/ui/SettingsCards.kt)**, **[`MainActivity.kt`](app/src/main/java/com/aether/dynamic/MainActivity.kt)**: Upgraded to `SCHEMA_VERSION = 2` including `sidebarMode: NavigationSidebarMode?` with clean v1 upgrade (`null`, 0 warnings) and invalid-value warning.
- **[`LauncherAppIcon.kt`](app/src/main/java/com/aether/dynamic/ui/LauncherAppIcon.kt)**: Resolved all 3 Lint cosmetic/KTX hints (`modifier` ordering, `createBitmap`, `LocalResources.current`).
- **`app/build.gradle.kts` & `gradle/libs.versions.toml`**: Bumped `versionCode = 19`, `versionName = "0.5.0"`; added Compose UI & AndroidX test dependencies.
- **`gradlew` / `gradlew.bat` / `gradle/wrapper/gradle-wrapper.jar`**: Added Gradle 8.13 Wrapper (matching existing `gradle-wrapper.properties`).
- **[`MainActivityUiTest.kt`](app/src/androidTest/java/com/aether/dynamic/MainActivityUiTest.kt)** & **[`SidebarAndRotationUiTest.kt`](app/src/androidTest/java/com/aether/dynamic/SidebarAndRotationUiTest.kt)**: Compose UI instrumentation tests for dashboard controls, tabs, Material Debug Lab entry/exit, backup card, `IslandCapsule` phase transitions & landscape geometry, and 3-mode `LiquidGlassNavigationSidebar` cycling.
- **[`.github/workflows/ci.yml`](.github/workflows/ci.yml)**: Switched to `./gradlew`, added `:app:lintDebug` (with HTML report artifact), `:app:assembleDebugAndroidTest`, and `am instrument` execution inside `emulator-smoke-test` (`push` / `workflow_dispatch`), keeping formal signing & secret gating unchanged.
- Updated `README.md`, `CHANGELOG.md`, `docs/DEVELOPMENT_PROGRESS.md`, and `HANDOFF.md`.

---

## 2. Liquid Glass 3.0 Pipeline — Real Backdrop Sampling vs. Cross-App Optics

| Surface | API 33+ Hardware GPU (`HIGH`) | API 31–32 or Shader Failure | API 29–30 / Eco / Battery Saver / Software GPU | Pixel Source |
| --- | --- | --- | --- | --- |
| In-app `LiquidGlassBackdropSource` cards, bottom bar & Material Lab | Real GPU `GraphicsLayer` (`RenderNode`) → `RenderEffect.createChainEffect(refractEffect, blurEffect)` using `LIQUID_GLASS_REFRACTION_AGSL` (`uniform shader uBackdrop`) | `RenderEffect` blur (`RENDER_EFFECT_BLUR`) without refraction shader | `FROSTED_STATIC` flat translucent surface + subtle rim | **Real app-owned background pixels** (strictly non-recursive, unblurred foreground) |
| Cross-app floating `IslandCapsule` & `SecondarySatelliteBubble` | Analytical `ISLAND_CAPSULE_AGSL` SDF bevel, rim lighting & directional specular highlight | Canvas frosted optical gradient + rim highlight | Flat minimal surface / `FROSTED_STATIC` | **Analytical simulation only** — never reads other apps' pixels |
| Expanded `MusicExpanded` album art | `ISLAND_ALBUM_ART_AGSL` subtle optical lens sheen | Standard clipped `Image` | Standard clipped `Image` | **Own album artwork pixels** from `MediaSession` |
| Dual-activity liquid bridge | `ISLAND_METABALL_AGSL` GPU `smin` smooth-union | Canvas Bézier liquid bridge | Canvas Bézier liquid bridge | Geometry only |

---

## 3. Verification Matrix (Honest Status)

| Check | Status | Actual Output |
| --- | --- | --- |
| `./gradlew :app:testDebugUnitTest` | **PASS** | **134 tests, 0 failures, 0 errors, 0 skipped** across **20 suites** (`+18` vs `v0.4.1`) |
| `./gradlew :app:lintDebug` | **PASS** | **0 Errors, 17 Warnings** (`AndroidGradlePluginVersion`: 2, `GradleDependency`: 9, `NewerVersionAvailable`: 3, `ObsoleteSdkInt`: 3; 0 hits in `LauncherAppIcon.kt`) |
| `./gradlew :app:assembleDebug` | **PASS** | `app/build/outputs/apk/debug/app-debug.apk` (`61M`) |
| `./gradlew :app:assembleDebugAndroidTest` | **PASS** | `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` (`2.4M`) |
| `aapt2 dump permissions` | **PASS** | Zero unauthorized capture permissions; only manifest permissions + AndroidX receiver permission |
| CI YAML validation | **PASS** | `YAML OK` |
| Brand neutrality scan | **PASS** | 0 matches in `app/src/main/`, `app/src/androidTest/`, and `README.md` |
| PR CI (`verify-and-test`) | Pending | Runs automatically once PR is opened |
| Signed Release APK (`release-build`) | **CI-gated** | Runs on `push` to `main` / tag / `workflow_dispatch` (signing secrets never exposed on PRs) |
| Android 15 Emulator smoke + Compose UI instrumentation run | **CI-gated / NOT run locally** | No `/dev/kvm` in this cloud VM; wired in `emulator-smoke-test` on `push` / `workflow_dispatch` |
| Physical hardware verification (Galaxy Tab A9+ & phones) | **NOT verified** | No physical Android device attached; no real-device FPS, rotation, battery, or screenshot claims fabricated |

### Physical Device Validation Checklist (Post-Merge)
- [ ] Screen-off idle power draw & timer expiry accuracy via `elapsedRealtime()` (confirm immediate sync on screen wake).
- [ ] Smoothness of `IslandMotionEngine 3.0` rapid taps, dual-activity split/merge, and Reduce Motion toggle across 60/90/120Hz.
- [ ] In-app real GPU refraction while scrolling on phone (`LiquidGlassBottomBar`) and inside **Style → Material Debug Lab** (measure real hardware FPS).
- [ ] Verify `IslandGlassRenderer` AGSL optics & GPU metaball bridge on Android 13+ hardware vs fallback on Android 10–12 / Eco mode.
- [ ] Export/import `SettingsBackup` v2 JSON preserving `NavigationSidebarMode` and upgrade compatibility from a v1 JSON file.
- [ ] Portrait / `ROTATION_90` / `ROTATION_270` 20+ rotations on Samsung Galaxy Tab A9+ (confirm `hideInLandscape` stays respected).
