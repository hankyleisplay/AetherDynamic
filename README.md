<div align="center">

<img src="docs/assets/banner.svg" alt="AetherDynamic banner" width="100%" />

**AetherDynamic — The Free & Open-Source Dynamic Island for Android**

[![Platform](https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-34D399?style=flat-square&logo=android&logoColor=white)](https://github.com/hankyleisplay/AetherDynamic/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-4C8DFF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![UI](https://img.shields.io/badge/Design-Liquid%20Glass-7AE7C7?style=flat-square)](#screenshots--ui-preview-renders)
[![Ads](https://img.shields.io/badge/Ads%20%26%20Tracking-None-0EA5E9?style=flat-square)](#permissions--privacy)
[![Release](https://img.shields.io/github/v/release/hankyleisplay/AetherDynamic?style=flat-square&label=Latest%20APK)](https://github.com/hankyleisplay/AetherDynamic/releases/latest)

[Download Latest APK](https://github.com/hankyleisplay/AetherDynamic/releases/latest) · [Changelog](CHANGELOG.md) · [English](#english) · [繁體中文](#繁體中文) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md)

</div>

---

## Visual Preview / 視覺預覽

> **Note / 說明**：The images and GIF below are **UI preview renders / UI 預覽示意圖** generated via headless browser layout rendering from the production theme tokens and control center layouts — **not** physical device captures.

<div align="center">
  <img src="docs/assets/showcase.gif" alt="AetherDynamic island phases UI preview render" width="88%" />
</div>

<p align="center">
  <img src="docs/assets/preview-dark.png" alt="Dark Liquid Glass mobile preview render" width="32%" />
  <img src="docs/assets/preview-light.png" alt="Light Liquid Glass mobile preview render" width="32%" />
  <img src="docs/assets/preview-tablet.png" alt="Adaptive tablet layout preview render" width="34%" />
</p>

---

## English

AetherDynamic is a free, open-source Dynamic Island overlay capsule for **Android 10+ (API 29+)** built with native **Kotlin**, **Jetpack Compose**, and **Material 3**. The **v0.5.0 Aether Glass Evolution** release brings an event-driven **Power Engine 2.0**, unified **Motion Engine 3.0**, **Native Liquid Glass 3.0** with real in-app GPU backdrop sampling and AGSL refraction, an **Island Glass Engine** with SDF smooth-union metaball fusion, a live **Material Debug Lab**, **SettingsBackup v2**, and strict on-device privacy with zero ads or tracking.

### Highlights & Features

- **Native Liquid Glass 3.0 Control Center**: Real in-app GPU `GraphicsLayer` (`RenderNode`) backdrop sampling chained with Gaussian blur and an **AGSL `RuntimeShader`** SDF refraction shader (Android 13+, zero Bitmap creation or CPU readback). Falls back cleanly to `RenderEffect` blur (Android 12+), legacy optical well, or `FROSTED_STATIC` (Android 10–11, Eco, Battery Saver, or software renderers). Includes **Dark / Light / System** themes, a floating bottom navigation bar on phones, and a **DataStore-persisted 3-mode collapsible sidebar** (`Expanded` / `Compact` / `Collapsed`) synced to the real installed Launcher App Icon on tablets and landscape screens (`>= 600dp`).
- **Island Glass Engine & GPU Metaball Fusion**: Renders the floating capsule, secondary satellite bubble, and expanded album art with analytical AGSL SDF optical shaders (capsule rim lighting, directional specular highlight, lens sheen on album art) and a GPU `smin` smooth-union metaball bridge between dual activities on supported hardware, with automatic Canvas Bézier fallback.
- **Material Debug Lab (Appearance Tab)**: Live interactive tuning lab with **10 optical & spring controls** (Refraction Strength, Optical Thickness, Blur Radius, Fresnel Intensity, Specular Intensity, Chromatic Dispersion, Tint Opacity, Edge Softness, Spring Damping, Spring Stiffness), Checkerboard / Gradient / Scrollable Content stages, v0.5 Real vs v0.4 Simulated comparison, all 5 island phase previews, pipeline fallback diagnostics, quality tier switching, and **real `withFrameNanos` measured FPS / frame time**.
- **Power Engine 2.0 (Event-Driven)**: Zero polling when the screen is off or idle. `PowerScheduleCoordinator` schedules only strictly future deadlines with monotonic `elapsedRealtime()` timers, syncs immediately on screen wake, and isolates live countdown/stopwatch/music clocks inside leaf Composables so the outer `IslandCapsule` never recomposes per tick.
- **Unified Motion Engine 3.0 & Two-Window Overlay**: Consolidates `HIDDEN`, `IDLE`, `COMPACT`, `DUAL_ACTIVITY`, `EXPANDED`, and `TRANSITIONING` phases with interruptible, velocity-preserving spring curves tuned for **60 / 90 / 120 / 144 Hz** displays, wired `PhaseTransitionTracker`, Reduce Motion support, and a zero-resize two-window touch proxy (`CompactWindowMetrics`) that supports portrait and both landscape orientations without leftward jitter or blocking system shade gestures.
- **Music, Notifications, Timers & Live Activities**: Active `MediaSession` controls with album art, waveform seek bar, live shuffle/favorite/repeat syncing, and audio output routing pill; all-app wake with `MessagingStyle` / `BigText` / `Inbox` / `BigPicture` and inline `RemoteInput` quick replies; built-in & system countdown timers, millisecond stopwatch (`mm:ss.SSS`), calls, navigation, recording, download progress rings, charging alerts, Bluetooth headset battery popups, and ringer indicators.
- **Cutout Alignment, Idle Pill & Game Mode**: Model-aware `DeviceCutoutDetector` + Android 12+ `DisplayCutout.cutoutPath`, status bar gap fill, up to 5 favorite launch shortcuts, hardware-checked flashlight toggle, and orientation-independent Game Mode (`CATEGORY_GAME`, custom packages, or manual toggle).
- **Local JSON SettingsBackup v2**: Export and import `IslandSettings` plus collapsible `NavigationSidebarMode` locally via Android SAF with schema v2 validation, backward-compatible v1 upgrades, range clamping, and legacy enum migration. Runtime notifications, media metadata, and `enabled` state are never exported.
- **Bilingual UI & Verified Self-Updates**: Automatic English / Traditional Chinese switching with manual override. Checks GitHub Releases and verifies SHA-256, package name, version code, and signing certificate fingerprint before opening the Android system installer (never silent).

### Installation

1. Open [Releases → Latest](https://github.com/hankyleisplay/AetherDynamic/releases/latest).
2. Download `AetherDynamic-vX.Y.Z-release.apk` (verify against `SHA256SUMS.txt` if desired).
3. Install using the Android system installer and grant only the permissions you choose to enable.

### Permissions & Privacy

All notification, media, and timer data are processed **strictly on-device**. There are **no ads, no analytics, no trackers, and no paywalls**.

| Permission | Purpose | Required? |
| --- | --- | --- |
| Display over other apps | Render the floating island capsule above apps | Yes (or Accessibility) |
| Notification access | Read notifications, timers, and active `MediaSession` state locally | Recommended |
| Accessibility service | Render above status bar/lock screen and read only the foreground **package name** for Game Mode; **never captures screen content** | Optional |
| Foreground service / Notifications | Keep the island service alive with a persistent control notification and Stop button | Yes |
| Battery optimization exemption | Prevent OEM power managers from killing the overlay service | Recommended |
| Bluetooth connect (Android 12+) | Show Bluetooth headset connection alerts and battery level | Optional |
| Internet | Exclusively for checking/downloading updates from GitHub Releases | Optional |
| Install unknown apps | Open the verified update APK in the Android installer after user confirmation | Optional |

### Android System Limitations

- **Real backdrop refraction vs. cross-app overlay optics**: Inside AetherDynamic, `LiquidGlassBackdropSource` samples the app's own `GraphicsLayer` (`RenderNode`) for genuine GPU refraction. **Cross-app floating overlays cannot legally sample pixels belonging to other apps** — AetherDynamic strictly never uses `MediaProjection`, Accessibility screenshots, root, or hidden APIs. The cross-app capsule therefore uses analytical AGSL SDF optical shaders, Fresnel rim lighting, directional specular highlights, and legal optical lensing solely on its own album art.
- **No OS-level system UI replacement**: Third-party apps cannot natively rewrite OEM status bars or lock-screen notification engines without root.
- **Accessibility transparency**: Android flags any `AccessibilityService` as sensitive; AetherDynamic uses it strictly for overlay layering and reading foreground package names (`TYPE_WINDOW_STATE_CHANGED`) for Game Mode.
- **Shader & blur support**: AGSL `RuntimeShader` requires **Android 13+ (API 33+)** on hardware-accelerated GPUs; `RenderEffect` blur requires **Android 12+ (API 31+)**. Eco mode, Battery Saver, low-RAM devices, and software renderers automatically downgrade to `FROSTED_STATIC`.
- **Clock/media parity**: Some OEM clock or audio apps use custom notification layouts or private broadcast intents; AetherDynamic relies on standard Android `MediaSession`, `NotificationListenerService`, and notification extras.
- **OEM background killing & protected windows**: Aggressive vendor battery managers may pause background services unless exempted, and secure windows (`FLAG_SECURE`, banking keypads, permission dialogs) intentionally sit above overlays.

### Roadmap

- [x] Liquid Glass UI (Dark / Light / System), adaptive tablet/landscape layout & collapsible DataStore sidebar
- [x] Power Engine 2.0, Motion Engine 3.0 & Native Liquid Glass 3.0 (in-app GPU backdrop refraction + AGSL island)
- [x] Material Debug Lab, SettingsBackup v2, Gradle Wrapper, Lint CI & Compose UI instrumentation tests
- [x] Orientation-independent Game Mode & legacy `hideInLandscape` migration
- [ ] Physical device benchmark & screenshot suite across Galaxy Tab A9+ and additional OEM skins
- [ ] Per-app custom accent colors and compact notification style rules
- [ ] Optional TileService (Quick Settings tile) for one-tap Game Mode / Pause

### FAQ

<details>
<summary>Does AetherDynamic send my notifications or screen pixels anywhere?</summary>
No. Notification text, media metadata, and timer states stay exclusively in memory on your device, and AetherDynamic never captures other apps' screen content.
</details>

<details>
<summary>Does the floating capsule refract other apps behind it?</summary>
No — Android isolates pixels between apps for security. Real GPU backdrop refraction operates strictly inside AetherDynamic's own screens (and Material Debug Lab). The cross-app overlay uses safe analytical AGSL SDF lighting plus optical lensing on its own album art.
</details>

<details>
<summary>Why is my phone's notification shade or quick panel blocked?</summary>
AetherDynamic uses a two-window zero-resize touch proxy specifically to let top-left and top-right status bar gestures pass through. Make sure you are on the latest version and try re-running Cutout Auto-Align in Style settings.
</details>

<details>
<summary>Does importing a backup start the overlay automatically?</summary>
No. For safety, importing a JSON backup (v1 or v2) always preserves your current enabled/stopped state.
</details>

<details>
<summary>Why is AGSL refraction or real-time blur disabled on my device?</summary>
AGSL refraction requires Android 13+ (API 33+) and hardware rendering; <code>RenderEffect</code> blur requires Android 12+ (API 31+). Both downgrade gracefully in Eco/Balanced modes, Battery Saver, or software renderers — check Style → Material Debug Lab for live diagnostics.
</details>

### Build & Test

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest
```

Release signing uses environment/GitHub Secrets only (never committed to source control, no debug-key fallback).

---

## 繁體中文

AetherDynamic 是專為 **Android 10+（API 29+）** 打造的免費開源動態島懸浮膠囊，採用原生 **Kotlin**、**Jetpack Compose** 與 **Material 3** 開發。**v0.5.0 Aether Glass Evolution** 帶來事件驅動 **Power Engine 2.0**、統一物理 **Motion Engine 3.0**、具備 App 內真實 GPU 背景取樣與 AGSL 折射的 **Native Liquid Glass 3.0**、結合 SDF 平滑融合的 **Island Glass Engine**、即時 **材質除錯實驗室** 與 **SettingsBackup v2**，並堅持**本機隱私處理、零廣告、零追蹤、零付費牆**。

### 核心亮點與功能

- **Native Liquid Glass 3.0 控制中心**：在 App 內部透過 `GraphicsLayer`（`RenderNode`）即時取樣真實背景內容，串接高斯模糊與 **AGSL `RuntimeShader`** SDF 折射著色器（Android 13+，零每幀 `Bitmap` 建立與 CPU 回讀）；不支援環境自動優雅降級為 `RenderEffect` 模糊（Android 12+）、舊版光學內框或 `FROSTED_STATIC`（Android 10–11／省電模式／軟體渲染器）。支援 **深色／淺色／跟隨系統** 主題；手機採懸浮底部導覽列，平板與橫向（`>= 600dp`）搭載 **DataStore 持久化三模式可收合側邊欄**（展開／精簡／收合）並即時同步已安裝的啟動器圖示。
- **Island Glass Engine 與 GPU 流體融合**：動態島主膠囊、衛星氣泡與展開專輯封面於支援硬體上啟用解析型 AGSL SDF 光學著色器（邊緣反射、方向性鏡面高光、封面鏡片光澤），雙活動橋梁支援 GPU `smin` 平滑聯集（Metaball），低階裝置自動保留 Canvas Bézier 降級方案。
- **材質除錯實驗室（外觀分頁）**：內建 **10 項光學與彈簧參數即時調整**（折射強度、光學厚度、模糊半徑、菲涅爾強度、鏡面高光、色散、底色不透明度、邊緣柔化、彈簧阻尼、彈簧剛度），提供彩色棋盤格／漸層／可捲動測試內容、v0.5 真實材質 vs v0.4 模擬材質對照、5 種動態島狀態預覽、管線與降級診斷、品質切換，以及**真實 `withFrameNanos` 量測 FPS 與影格時間**。
- **Power Engine 2.0（事件驅動低耗電）**：螢幕關閉或閒置時停止所有無意義輪詢。`PowerScheduleCoordinator` 僅排程嚴格未來的截止時間並採用單調時鐘 `elapsedRealtime()` 計時，喚醒時立即同步；倒數、碼錶與音樂進度均隔離於葉節點 Composable，避免外層 `IslandCapsule` 每幀重組。
- **統一 Motion Engine 3.0 與雙視窗架構**：整合 `HIDDEN`、`IDLE`、`COMPACT`、`DUAL_ACTIVITY`、`EXPANDED`、`TRANSITIONING` 六大狀態與可中斷、保留速度的物理彈簧曲線（適配 **60 / 90 / 120 / 144 Hz** 並接入 `PhaseTransitionTracker` 與系統減少動畫設定）；零重設尺寸雙視窗觸控代理（`CompactWindowMetrics`）完整支援直向與雙向橫向，不左抖且不擋系統下拉手勢。
- **音樂、通知、計時器與即時活動**：讀取 `MediaSession` 播放資訊（專輯封面、波形進度條、隨機／最愛／重複連動、音訊輸出裝置膠囊）；全 App 相容喚醒（`MessagingStyle`、`BigText`、`Inbox`、`BigPicture`、真實動作按鈕與 `RemoteInput` 原地快速回覆）；內建與系統倒數計時器、毫秒碼錶（`mm:ss.SSS`）、通話、導航、錄音、下載進度環、充電提醒、藍牙耳機電量與鈴聲模式提示。
- **挖孔自動對齊、待機膠囊與遊戲模式**：`DeviceCutoutDetector` 結合 Android 12+ `DisplayCutout.cutoutPath`，支援填滿狀態列空缺、最多 5 個常用捷徑、硬體偵測手電筒切換，以及與螢幕方向完全獨立的遊戲模式（`CATEGORY_GAME`、自訂清單與手動切換）。
- **本機 JSON SettingsBackup v2**：透過 Android SAF 匯出／匯入 `IslandSettings` 與側邊導覽列模式 `NavigationSidebarMode`，支援 v2 結構驗證、v1 舊檔向下相容升級、數值鉗制與舊列舉遷移，且永不匯出通知、媒體內容或服務啟動狀態（`enabled`）。
- **中英文雙語與安全自更新**：預設跟隨系統語言，亦可手動切換繁體中文 / English。更新僅檢查 GitHub Releases，安裝前強制驗證 SHA-256、套件名稱、版本碼與簽章指紋（絕不靜默安裝）。

### 安裝方式

1. 前往 [最新 Release 頁面](https://github.com/hankyleisplay/AetherDynamic/releases/latest)。
2. 下載 `AetherDynamic-vX.Y.Z-release.apk`（可搭配 `SHA256SUMS.txt` 校驗完整性）。
3. 透過 Android 系統安裝程式完成安裝，並依需求開啟權限。

### 權限與隱私說明

所有通知、媒體與計時資料**僅於裝置本機即時處理**，**不加入任何廣告、分析 SDK、追蹤器或付費機制**。

| 權限 | 用途 | 必要性 |
| --- | --- | --- |
| 顯示在其他應用程式上層 | 繪製懸浮動態島膠囊 | 必要（或改用無障礙置頂） |
| 通知存取權 | 本機讀取通知、計時器與 `MediaSession` 媒體資訊 | 建議開啟 |
| 無障礙服務 | 於狀態列與鎖定畫面上層顯示，並僅讀取前景 **套件名稱** 供遊戲模式判斷；**絕不擷取螢幕內容** | 選用 |
| 前景服務／通知權限 | 維持服務穩定並提供常駐控制與快速停止按鈕 | 必要 |
| 忽略電池最佳化 | 避免系統省電機制中斷背景服務 | 建議開啟 |
| 藍牙連線（Android 12+） | 顯示耳機連線彈窗與電量 | 選用 |
| 網際網路 | 僅用於檢查並下載 GitHub Releases 更新 | 選用 |
| 安裝未知應用程式 | 在使用者確認後交由系統安裝程式更新已驗證 APK | 選用 |

### Android 系統限制

- **真實背景折射與跨 App 覆蓋層區隔**：App 內部透過 `LiquidGlassBackdropSource` 取樣自身 `GraphicsLayer`（`RenderNode`）實現真實 GPU 折射；**跨 App 懸浮視窗受 Android 安全隔離限制，無法合法讀取其他 App 畫面像素**。本專案絕不使用 `MediaProjection`、無障礙截圖、Root 或隱藏 API，跨 App 動態島採解析型 AGSL SDF 光學著色、邊緣反射與僅作用於自身專輯封面的光學鏡片效果。
- **非系統級原生元件**：未取得 Root 權限前，第三方 App 無法直接取代系統狀態列或鎖定畫面通知框架。
- **無障礙權限提示**：Android 系統對所有無障礙服務皆顯示高風險警告；本 App 僅用於置頂圖層與 `TYPE_WINDOW_STATE_CHANGED` 套件名稱讀取，不讀取畫面文字或輸入內容。
- **著色器與模糊限制**：AGSL `RuntimeShader` 需 **Android 13+（API 33+）** 與硬體加速渲染；`RenderEffect` 模糊需 **Android 12+（API 31+）**。省電模式、平衡模式、低記憶體裝置或軟體渲染器會自動降級至 `FROSTED_STATIC`。
- **各廠牌時鐘／媒體差異**：部分客製化系統使用私有通知格式，本 App 以標準 Android API 盡力相容解析。
- **系統保護視窗與背景管理**：`FLAG_SECURE` 保護視窗與權限對話框會依法置頂阻擋懸浮視窗；部分廠商省電策略需手動設為不受限制。

### 開發與測試

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest
```

正式簽章金鑰僅透過環境變數與 GitHub Secrets 注入，不會提交至版本庫且不使用 Debug Key 作為備援。歡迎閱讀 [CONTRIBUTING.md](CONTRIBUTING.md) 與 [SECURITY.md](SECURITY.md)。
