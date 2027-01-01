# HANDOFF — AetherDynamic Liquid Glass 2.0 & Stability Update

- **Branch**: `feat/liquid-glass-2-and-rotation-fix` (branched from `main` at `f9f2670`, `v0.3.1` / `versionCode = 16`)
- **Status**: **PR #4 merged into `main` (`022e5d4`)** and releasing **`v0.4.0` (`versionCode = 17`)**. All `main` CI jobs (Unit Tests, Signed Release APK, Android 15 Emulator Smoke Test) passed (`53134838176`).
- **Constraints honored**: Zero new Gradle dependencies, zero WebView, zero signing/Secrets/manifest/LICENSE edits, zero unauthorized cross-app screen capture, brand-neutral UI/docs/comments.

## 1. P0 — Critical Rotation Bug Root-Cause & Fix Report

Target device report: **Samsung Galaxy Tab A9+** (`顯示層級: 無障礙置頂` → `IslandAccessibilityService` owns `TYPE_ACCESSIBILITY_OVERLAY`). Repro: Portrait → Landscape → island disappears → Portrait → island never recovers until manual service restart.

### Proven Root Causes
1. **Fatal `View.GONE` ↔ `ComposeView` `LaunchedEffect` Deadlock (`IslandOverlayController.kt`)**:
   - `contentVisible` was previously mutated exclusively inside a `LaunchedEffect` running inside `ComposeView`.
   - With `IslandSettings.hideInLandscape = true` (old default), rotating Portrait → Landscape hid the overlay by setting `rootContainer.visibility = View.GONE` and `touchProxyView.visibility = View.GONE`.
   - On Android 14/15, a `WindowManager` root view set to `View.GONE` stops receiving `Choreographer` / `ViewRootImpl` frames, so Compose's `Recomposer` never runs `LaunchedEffect`. Rotating back to Portrait called `applyLayout()`, which read stale `contentVisible == false` and left the overlay `View.GONE` permanently.
2. **Stale `context.resources.displayMetrics` & Missing `DisplayManager.DisplayListener`**:
   - Both services relied on deprecated `resources.displayMetrics` instead of API 30+ `windowManager.currentWindowMetrics` (`bounds`, `windowInsets`, `displayCutout`).
   - Neither `IslandService` nor `IslandAccessibilityService` registered a `DisplayManager.DisplayListener` (`onDisplayChanged`) for 0°↔180° / 90°↔270° flips or delayed OEM cutout/inset updates.
   - `IslandAccessibilityService.onServiceConnected()` did not initialize live display geometry, `IslandService` did not forward display changes to `IslandAccessibilityService`, window layout signatures omitted rotation & pixel dimensions, and `isAttachedToWindow` was never checked on recovery.
3. **`hideInLandscape` Default (`IslandState.kt` / `Prefs.kt`)**:
   - Defaulted to `true`, hiding the island in tablet landscape by default even when users expect rotation continuity.

### Implemented Fix (`cc53cad`)
- Added pure JVM-testable [`OverlayRotationCoordinator.kt`](app/src/main/java/com/aether/dynamic/island/OverlayRotationCoordinator.kt) (`OverlayDisplayGeometry`, `OverlaySyncState`, `resolveIsLandscape`, `evaluateSync`, `needsReattach`, rotation-aware window signatures).
- Added atomic `displayGeometry: StateFlow<OverlayDisplayGeometry>` and `updateDisplayGeometry(...)` on `IslandBus` (`IslandState.kt`), plus `quickReplyOpen` on `IslandEngineSnapshot` (`IslandEngine.kt`).
- Changed `IslandSettings.hideInLandscape` and `Prefs.load` default from `true` → `false` (setting remains 100% functional when enabled: hides cleanly in landscape and recovers synchronously on portrait return).
- Refactored `IslandOverlayController.kt` to drive visibility and `WindowManager` layout flags from a **controller-owned `CoroutineScope` observing `IslandBus` outside `ComposeView`**, completely eliminating the `View.GONE` deadlock. Reads live `WindowManager.currentWindowMetrics` (API 30+) / default `Display.getRealMetrics` (API 29), checks `isAttachedToWindow` (reattaches once cleanly if detached by OS), and forces `requestLayout()`/`invalidate()` on rotation or visibility recovery.
- Registered/unregistered `DisplayManager.DisplayListener` + single cancellable 150ms post-rotation settle check (no periodic polling timers) in both `IslandAccessibilityService.kt` and `IslandService.kt`, with cross-service notification and zero leaks.
- Added [`OverlayRotationCoordinatorTest.kt`](app/src/test/java/com/aether/dynamic/OverlayRotationCoordinatorTest.kt) (6 tests including **25 consecutive portrait↔landscape rotations** with expanded, dual-activity, and active timer state preservation).

## 2. P1 — Expanded Dynamic Island Redesign (`a9a5296`)
- Added pure JVM-testable [`ExpandedIslandMetrics.kt`](app/src/main/java/com/aether/dynamic/island/ExpandedIslandMetrics.kt):
  - **Phones (`< 600dp`)**: centered floating capsule with `>= 12dp` side margins, max `404dp`.
  - **Tablets / Landscape (`>= 600dp`)**: floating `336–440dp` capsule (`456dp` max for large `fontScale`) with `>= 24dp` side margins — never stretches into a full-width notification banner.
  - Always preserves smooth rounded floating superellipse corners (`36–38dp`), never flattened to `0dp` even with `fillStatusBarGap = true`.
- Refactored `IslandCapsule` and `CenteredSplitIslandLayout` in `IslandContent.kt` to apply `expandedGeom.targetWidthDp`, `maxHeightDp`, `sideMarginDp`, and live `displayGeometry` dimensions passed from `IslandOverlayController`.
- Built / refined dedicated proportional Expanded layouts for all **11 activity categories** (zero fake buttons):
  - Dual Activity Switcher header (`DualActivityExpandedHeader`) for 1-tap primary↔secondary swap (dots shown for >2 items).
  - Notification (compact avatar/badge, 3-level hierarchy, real `RemoteInput` quick reply, proportional action pills — single action no longer stretches full width).
  - Music (album art fallback, output pill, waveform seekbar with live-stream caption fallback when `durationMs == 0L`, real MediaSession 5-slot transport).
  - Countdown Timer (`CountdownTimerExpanded` w/ progress ring + horizontal bar).
  - Stopwatch (`StopwatchExpanded` w/ high-precision millisecond `StopwatchMillisText` + live dot).
  - Navigation (`NavigationExpanded` turn-by-turn maneuver card replacing generic template).
  - Incoming / Ongoing Call (`CallExpanded`).
  - Charging (progress ring + horizontal charge bar).
  - Bluetooth (device medallion + battery ring when reported).
  - Download (determinate/indeterminate progress bar + `%` badge).
  - Persistent / Live Activity (`PersistentActivityExpanded` + `RecordingExpanded` w/ chronometer when provided).
- Updated `ActionPillButton` (`heightIn(min = 36.dp)`, zero idle `graphicsLayer` at rest).

## 3. P2 — Dynamic Island Motion Engine 2.0 (`a9a5296`)
- Added `IslandPhase.TRANSITIONING` (`IslandEngine.kt`) with bilingual labels (`轉場中` / `Transitioning` in `AppStrings.kt`).
- Added [`IslandMotionEngine.kt`](app/src/main/java/com/aether/dynamic/island/IslandMotionEngine.kt) with asymmetric spring curves (`EXPAND`, `COLLAPSE`, `ACTIVITY_MORPH`, `DUAL_SPLIT`, `DUAL_MERGE`, `PRESS`), refresh-rate stiffness scaling (60/90/120Hz), Reduce Motion `snap()`, and interruptible `PhaseTransitionTracker` (stale completion token rejection + mid-flight retargeting).
- Wired `IslandMotionEngine.animationSpec(...)` into `IslandCapsule` corner morphs, `animateContentSize`, `splitFraction`, drag/offset settle, pop-in, and `ActionPillButton` press feedback.

## 4. P3 & P4 — Liquid Glass Rendering Engine 2.0 & Dashboard Polish (`b118682`)
- **Design System (`AetherDesignSystem.kt`)**: Added `GlassSurfaceTier` (`SUBTLE`, `STANDARD`, `ELEVATED`, `FLOATING`) with monotonic pure-Kotlin opacity, border, and elevation multipliers.
- **Neutral Optical Palettes (`Theme.kt`, `LiquidGlass.kt`)**: De-saturated `LightGlassPalette` to neutral optical alabaster and refined `DarkGlassPalette` to deep smoked obsidian; lowered `LiquidGlassBackdrop` ambient orb alpha to remove baby-blue card washes.
- **Liquid Glass Engine 2.0 (`LiquidGlassEngine.kt`)**: Added `tier` parameter, sharper Fresnel bevel (`pow(rim, 1.75)`), neutral silver-white specular dispersion, press light boost, `uTierAlpha` uniform, `drawWithCache` brush caching, and preserved flattened `FROSTED_STATIC` fast path (zero idle `graphicsLayer` RenderNodes).
- **Cross-App Overlay Glass (`IslandEffects.kt`)**: Tuned `resolveIslandPalette` and `IslandLiquidGlassOverlay` for crisp neutral Fresnel top/bottom rim highlights and restrained bloom. Explicitly documents Android's cross-app pixel isolation (no unauthorized screen capture; no full-window `blurBehindRadius`).
- **Dashboard Polish (`DashboardComponents.kt`, `LiquidGlass.kt`, `MainActivity.kt`)**:
  - Removed full-card green `accentTint` on `DashboardMasterHeader` (uses neutral `GlassSurfaceTier.ELEVATED` + small status dot pill).
  - Removed duplicate `LiquidGlassSwitch` control in `DashboardMasterHeader`, unifying into **one** morphing `LiquidGlassButton` (`Start Dynamic Island` / `啟動動態島` ↔ `Stop` / `停止`) preserving CI Android 15 smoke-test assertions verbatim.
  - Applied `GlassSurfaceTier.FLOATING` to `LiquidGlassBottomBar` and `LiquidGlassNavRail`.
  - Enlarged `InteractiveSandboxCard` preview stage (`heightIn(min = 148.dp)`, collapsed preview `scale >= 1.15f`) and passed real `BoxWithConstraints` `maxWidth` to `IslandCapsule`.

## 5. P5 — Verification Results (Honest Disclosure)

| Check | Status | Notes |
| --- | --- | --- |
| Gradle `:app:testDebugUnitTest` | PASS | **106 tests, 0 failures, 0 errors, 0 skipped** across 18 suites (new: `OverlayRotationCoordinatorTest`: 6, `ExpandedIslandMetricsTest`: 3, `IslandMotionEngineTest`: 3; expanded: `LiquidGlassEngineTest`: 3). |
| Gradle `:app:lintDebug` | PASS | **0 Errors**, 12 baseline warnings (no new Lint warnings). |
| Gradle `:app:assembleDebug` | PASS | `app/build/outputs/apk/debug/app-debug.apk` (`60M`). |
| `aapt2 dump permissions` | PASS | Confirmed `SYSTEM_ALERT_WINDOW`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `INTERNET`, `REQUEST_INSTALL_PACKAGES`. |
| Brand neutrality scan (`app/src/main/`) | PASS | Zero brand references in UI/docs/new comments (only 4 pre-existing legacy pref migration keys `APPLE_OLED` / `IOS_SPRING`). |
| PR GitHub Actions CI (`verify-and-test`) | Pending PR check | Triggered on PR creation (`pull_request` on `main`). |
| **Physical Samsung Galaxy Tab A9+ tests** | **NOT executed in VM** | No `/dev/kvm` or physical hardware in this cloud Linux VM. **No real-device FPS, GPU timing, or hardware screenshot data is fabricated.** |

### Physical Device Regression Checklist (To Run on Galaxy Tab A9+)
- [ ] Portrait → Landscape → Portrait rotation (both `hideInLandscape = false` and `hideInLandscape = true`).
- [ ] 20+ consecutive rotations while collapsed, expanded, playing music, dual-activity, and timer active.
- [ ] Rotation while app is in background; lock & unlock; split-screen / multi-window resize.
- [ ] Rapid consecutive taps on the capsule, burst incoming notifications, notification actions & `RemoteInput` quick reply.
- [ ] Game mode toggle (`HIDE` & `MINIMAL_COMPACT`), dark/light theme switching, font scale `1.3x`.
- [ ] Visual check of floating expanded capsule width (`336–440dp`), side margins, Dashboard header (no green fill, single Start/Stop button), and neutral frosted glass appearance.

## 6. Known Android Platform Limitations
- **Cross-App Overlay Backdrop Pixels**: Android isolates pixels drawn by other applications. Reading another app's live frame for optical background refraction requires privileged `MediaProjection` capture or unsupported hacks, which AetherDynamic intentionally refuses to use. Applying `WindowManager.LayoutParams.blurBehindRadius` to the fixed full-width `MATCH_PARENT` overlay window would blur the entire OS status bar. The overlay therefore uses safe Fresnel-inspired rim lighting, specular sheen, and subtle activity-tinted depth.

## 7. Phased Commits on `feat/liquid-glass-2-and-rotation-fix`
1. `cc53cad` — `fix(overlay): resolve rotation disappearance deadlock and track live WindowMetrics`
2. `a9a5296` — `feat(island): redesign responsive Expanded Dynamic Island and Motion Engine 2.0`
3. `b118682` — `feat(ui): upgrade to Liquid Glass 2.0 optical materials and polish Dashboard`
4. Commit #4 — `docs: update HANDOFF with Liquid Glass 2.0 and rotation fix verification`
