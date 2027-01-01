# AetherDynamic — Development Progress / 開發進度紀錄

- **Branch**: `feat/production-quality-upgrade` (branched from `main` at `76864c7`, `v0.2.9` / `versionCode = 14`)
- **Status**: Local commits complete; **not pushed or merged to `main`**.
- **Version Policy**: `versionCode`, `versionName`, signing scripts, `AndroidManifest.xml`, and Gradle dependencies were **not** modified. No `LICENSE` file was added.

## Phase Summary / 各階段成果

| Phase | Scope | Status | Notes |
| --- | --- | --- | --- |
| Phase 1 | Codebase Audit | Done | Identified `NewApi` lint error, recomposition/allocation hotspots, and monolithic `MainActivity.kt` UI |
| Phase 2 | Liquid Glass UI | Done | Added `AetherGlassPalette` (Dark / Light / System), `LiquidGlass.kt`, `SettingsCards.kt`, edge-to-edge bar contrast sync, floating bottom bar (`< 600dp`), frosted nav rail + 2-pane Home & centered `820dp` tabs (`>= 600dp`), unified chips and preview stages |
| Phase 3 | Dynamic Island Engine | Done | Added `IslandEngine` (`HIDDEN`, `IDLE`, `COMPACT`, `DUAL_ACTIVITY`, `EXPANDED`), `DevicePerformanceProfile` (60/90/120/144Hz spring stiffness scaling, Auto/High/Balanced/Eco tiers, API 31+ blur gating), and gated `IslandContent` + all 7 `PulsingLiveDot` sites |
| Phase 4 | Feature Completeness | Done | Added Game Mode (`HIDE` / `MINIMAL_COMPACT`, foreground `CATEGORY_GAME` + custom packages + manual toggle) and local SAF JSON `SettingsBackup` (strict pure-Kotlin parser, range clamping, legacy enum migration, preserves `enabled`) |
| Phase 5 | Performance & Privacy | Done | Reused `Path` and remembered `SimpleDateFormat` instances; adaptive ticker intervals (500/1000/1500ms); on-device processing only; transparent accessibility privacy banner; KTX `edit {}` / `toUri()` / `createBitmap` / `scale` cleanup |
| Phase 6 | Build & Verification | Done (JVM/Lint/APK) | 84 unit tests pass, 0 Lint errors, Debug APK built, permissions & CI YAML verified. Instrumentation/emulator tests **skipped** (no `/dev/kvm` in cloud container) |
| Phase 7 | GitHub Growth Assets & Docs | Done | Added `banner.svg`, UI preview renders (`preview-dark.png`, `preview-light.png`, `preview-tablet.png`, `showcase.gif`), rewritten bilingual `README.md`, cleaned `CONTRIBUTING.md`, added `SECURITY.md` and `.github/ISSUE_TEMPLATE/` |

## Phased Commits on `feat/production-quality-upgrade`

1. `be3550b` — `feat(engine): add unified IslandEngine, DevicePerformanceProfile, Game Mode, and SettingsBackup`
2. `cc56b7e` — `feat(ui): redesign control center with Liquid Glass theme, adaptive layouts, and backup/game-mode controls`
3. `c3abc26` — `test: expand unit test coverage for IslandEngine, DevicePerformanceProfile, SettingsBackup, and AppStrings`
4. Docs & assets commit (this commit) — `docs: add GitHub growth assets, bilingual README, SECURITY, CONTRIBUTING, templates, and progress log`

## Verification Results / 驗證結果

- **Gradle command**:
  `/home/antigravity/.cache/gradle-8.13/bin/gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug -I /home/antigravity/.cache/gmaven-mirror.init.gradle --no-daemon`
- **Build result**: `BUILD SUCCESSFUL in 26s` (`GRADLE_EXIT=0`, 55 actionable tasks)
- **Unit tests** (`app/build/test-results/testDebugUnitTest/TEST-*.xml`): **84 tests, 0 failures, 0 errors, 0 skipped**
  - `AppStringsTest`: 3 passed (extended with new enums, helper formatters, and brand-neutrality check)
  - `AudioOutputResolverTest`: 6 passed
  - `ChargingTransitionTest`: 2 passed
  - `ColorExtractorTest`: 2 passed
  - `CompactWindowMetricsTest`: 5 passed
  - `DeviceCutoutDetectorTest`: 7 passed
  - `DevicePerformanceProfileTest`: 6 passed
  - `FormatTest`: 9 passed
  - `IslandEngineTest`: 9 passed
  - `IslandResolverTest`: 6 passed
  - `NotificationClassifierTest`: 7 passed
  - `SettingsBackupTest`: 5 passed (round-trip, `enabled` preservation, malformed/future schema rejection, legacy enum migration, clamping & warnings)
  - `TimerNotificationParserTest`: 17 passed
- **Android Lint** (`app/build/reports/lint-results-debug.xml`): **0 Errors**, 12 Warnings:
  - `AndroidGradlePluginVersion`: 2 (advisory; kept untouched per policy)
  - `GradleDependency`: 6 (advisory; zero dependency upgrades performed)
  - `NewerVersionAvailable`: 3 (advisory)
  - `ObsoleteSdkInt`: 1 (`app/src/main/res/mipmap-anydpi-v26` — intentionally kept because moving to `mipmap-anydpi` caused AAPT2 resource linking failure)
- **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk` (60 MB)
- **CI Permission check** (`aapt2 dump permissions`): confirmed all 5 required permissions:
  - `android.permission.SYSTEM_ALERT_WINDOW`
  - `android.permission.FOREGROUND_SERVICE`
  - `android.permission.INTERNET`
  - `android.permission.REQUEST_INSTALL_PACKAGES`
  - `android.permission.POST_NOTIFICATIONS`
- **YAML validation** (`ruby -ryaml`): `.github/workflows/ci.yml`, `.github/ISSUE_TEMPLATE/bug_report.yml`, `feature_request.yml`, and `config.yml` all valid.
- **Brand neutrality check** (`rg -i`): 0 forbidden matches across `README.md`, `CONTRIBUTING.md`, `SECURITY.md`, `.github/ISSUE_TEMPLATE/`, and `docs/assets/banner.svg`.

## Skipped Tests & Known Limitations / 未執行測試與已知限制

- **Instrumentation / Emulator UI Tests**: Skipped locally because this remote Linux VM has no `/dev/kvm` or attached Android device. GitHub Actions CI (`ci.yml`) runs emulator smoke checks once pushed to a PR.
- **Preview Renders**: `docs/assets/preview-*.png` and `docs/assets/showcase.gif` are headless browser UI preview renders built from the theme tokens and layout structure, **not** physical device screenshots.
- **Android Platform Limits**:
  - `RenderEffect` blur requires Android 12+ (API 31+) and `High` render tier.
  - Third-party apps cannot replace system status bar / lock-screen notification engines without root.
  - `FLAG_SECURE` windows and system permission dialogs sit above overlay layers by design.
  - Game Mode relies on optional `AccessibilityService` (`TYPE_WINDOW_STATE_CHANGED` package name only; never captures screen content) or manual toggle.
  - OEM clock/media apps with private notification layouts may vary in compatibility.
