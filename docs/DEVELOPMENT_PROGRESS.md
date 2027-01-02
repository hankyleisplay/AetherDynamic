# AetherDynamic — Development Progress / 開發進度紀錄

- **Branch**: `feat/v0-5-0-aether-glass-evolution` (branched from `main` at `5e566d1`, `v0.4.1` / `versionCode = 18`)
- **Target Version**: `v0.5.0` (`versionCode = 19`, `versionName = "0.5.0"`) — **Aether Glass Evolution**
- **Status**: All 6 phased commits ready locally; opening Pull Request against `main`. **Do NOT merge or publish Release without owner approval.**
- **License Policy**: Repository currently has **no `LICENSE` file**. Per project policy, no license was chosen or created automatically — pending owner confirmation.
- **Signing & Privacy Policy**: Formal signing setup (`SigningPreflight.java`, GitHub Secrets, `apksigner verify`, `SHA256SUMS.txt`, zero debug-key fallback), `AndroidManifest.xml` permissions, and zero-ads/zero-trackers/zero-cross-app-capture guarantees remain intact.

## Phase Summary / 各階段成果

| Phase | Scope | Status | Commit |
| --- | --- | --- | --- |
| P0 | Power Engine 2.0 (`PowerScheduleCoordinator`, `IslandLiveClockLeaves`, event-driven `IslandService`, screen-off zero polling, monotonic clocks) | Done | `8cbc5a7` |
| P1 | Motion Engine 3.0 (unified `IslandMotionEngine`, `MotionTuningOverrides`, wired `PhaseTransitionTracker` + `observedPhase`) | Done | `2a56c6b` |
| P2 | Native Liquid Glass 3.0 (`LiquidGlassBackdropHost` pure-GPU `GraphicsLayer`, AGSL `uniform shader uBackdrop` chained refraction + blur, `GlassPipelineDiagnostics`) | Done | `56018b6` |
| P3 | Island Glass Engine (`IslandGlassRenderer` analytical AGSL capsule SDF, legal album-art optical lens, GPU `smin` metaball bridge + Canvas fallback) | Done | `d467741` |
| P4 | Material Debug Lab (`MaterialDebugLabScreen`: 10 optical/spring sliders, Checkerboard/Gradient/Scrollable stages, v0.5 vs v0.4 comparison, 5 island presets, real `withFrameNanos` FPS) | Done | `8102056` |
| P5–P6 | `SettingsBackup` v2, `LauncherAppIcon` Lint cleanup, `versionCode = 19` / `0.5.0`, Gradle 8.13 Wrapper, Compose UI tests, CI Lint + instrumentation wiring, bilingual docs | Done | Commit #6 |

## Verification Results / 驗證結果

- **Gradle command**:
  `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest -I /home/antigravity/.cache/gmaven-mirror.init.gradle --no-daemon`
- **Build result**: `BUILD SUCCESSFUL in 3m 50s` (84 actionable tasks: 76 executed, 8 from cache)
- **Kotlin compiler warnings**: 0 new warnings (only 5 pre-existing Android framework deprecation warnings in `IslandOverlayController.kt`, `MediaWatcher.kt`, and `DynamicNotificationListener.kt`).
- **Unit tests** (`app/build/test-results/testDebugUnitTest/TEST-*.xml`): **134 tests, 0 failures, 0 errors, 0 skipped** across **20 suites** (`+18` over `v0.4.1`'s 116):
  - `AdaptiveLayoutTest`: 5
  - `AppStringsTest`: 3
  - `AudioOutputResolverTest`: 6
  - `ChargingTransitionTest`: 2
  - `ColorExtractorTest`: 2
  - `CompactWindowMetricsTest`: 5
  - `DeviceCutoutDetectorTest`: 7
  - `DevicePerformanceProfileTest`: 8
  - `ExpandedIslandMetricsTest`: 4
  - `FormatTest`: 9
  - `IslandEngineTest`: 9
  - `IslandMotionEngineTest`: 6
  - `IslandResolverTest`: 6
  - `LiquidGlassEngineTest`: 7
  - `NavigationSidebarTest`: 3
  - `NotificationClassifierTest`: 7
  - `OverlayRotationCoordinatorTest`: 11
  - `PowerScheduleCoordinatorTest`: 10 (new)
  - `SettingsBackupTest`: 7 (+2 for v2 `sidebarMode` round-trip, v1 migration, invalid warning, v3 rejection)
  - `TimerNotificationParserTest`: 17
- **Android Lint** (`app/build/reports/lint-results-debug.xml`): **0 Errors, 17 Warnings** (all advisory version/SDK hints; previous 3 hints in `LauncherAppIcon.kt` and `UseKtx` resolved):
  - `AndroidGradlePluginVersion`: 2
  - `GradleDependency`: 9
  - `NewerVersionAvailable`: 3
  - `ObsoleteSdkInt`: 3
- **APK outputs**:
  - `app/build/outputs/apk/debug/app-debug.apk`: `61M`
  - `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`: `2.4M`
- **Permission check** (`aapt2 dump permissions`): Zero unauthorized screen-capture permissions added (`MediaProjection`, `READ_FRAME_BUFFER`, etc. absent); only manifest permissions plus standard AndroidX `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`.
- **CI YAML validation** (`ruby -ryaml`): `.github/workflows/ci.yml` valid (`YAML OK`).
- **Brand neutrality scan** (`rg -i`): 0 matches across `app/src/main/`, `app/src/androidTest/`, and `README.md`.

## Skipped / CI-Gated / Unverified Items / 未執行與受限項目

- **Release APK signing (`release-build`)**: NOT run locally and gated on `push` / `workflow_dispatch` in CI so GitHub signing secrets are never exposed on PRs.
- **Emulator smoke & Compose UI instrumentation run (`emulator-smoke-test`)**: Cannot execute in this cloud VM (no `/dev/kvm`). Compiled cleanly into `app-debug-androidTest.apk` and wired into CI on `push` / `workflow_dispatch` after the signed Release smoke test.
- **Physical device verification**: Hardware FPS/frame-time measurements, AGSL GPU rendering aesthetics, 20+ rotation cycles, and screenshots on Samsung Galaxy Tab A9+ / phones have **NOT** been executed in this VM. No hardware metrics are fabricated.
