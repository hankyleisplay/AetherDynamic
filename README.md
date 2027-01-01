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

AetherDynamic is a free, open-source Dynamic Island overlay capsule for **Android 10+ (API 29+)** built with native **Kotlin**, **Jetpack Compose**, and **Material 3**. It features a layered **Liquid Glass UI** with Dark, Light, and System themes, an adaptive phone/tablet layout, a unified `IslandEngine` state machine tuned for 60/90/120Hz displays, and strict on-device privacy with zero ads or tracking.

### Highlights & Features

- **Liquid Glass Control Center**: Translucent layered surfaces with top-lit specular rims, calm shadows, and **Dark / Light / System** themes. Switches cleanly between a floating bottom navigation bar on phones and a frosted side navigation rail + two-pane workspace on tablets and landscape screens (`>= 600dp`).
- **Unified `IslandEngine` & Refresh-Rate Tiers**: Consolidates `HIDDEN`, `IDLE`, `COMPACT`, `DUAL_ACTIVITY`, and `EXPANDED` states with spring physics tuned for **60 / 90 / 120 / 144 Hz** displays. `DevicePerformanceProfile` supports **Auto / High / Balanced / Eco** modes, automatically gating blur (API 31+), glow pulse, aura borders, and waveform motion during low-RAM or battery-saver states.
- **Unobstructed Two-Window Overlay**: Zero-resize overlay + compact touch proxy (`CompactWindowMetrics`) prevents leftward jitter, post-collapse clipping, and status-bar gesture blocking so notification shade and quick settings gestures pass straight through.
- **Music & Media Controls**: Reads active `MediaSession` playback with album art, blurred art background, multicolor waveform seek bar, live **shuffle / favorite / repeat** custom action syncing, rating heart toggle, active audio output routing badge, and transport controls.
- **All-App Wake & Direct Quick Reply**: Supports all installed apps by default with searchable blocklist/allowlist pickers, `MessagingStyle` / `BigText` / `Inbox` / `BigPicture` layouts, real action buttons, and inline `RemoteInput` quick replies.
- **Timers & Millisecond Stopwatch**: Built-in countdown presets (`1–30 min`, `+1m`, pause/resume, cancel) and system clock parsing with live seconds and an expanded stopwatch ticking smoothly to milliseconds (`mm:ss.SSS`).
- **Live Activities & System Events**: Calls with live timer, turn-by-turn navigation, recording indicator, download progress rings, charging alerts, Bluetooth headset popups with battery level, and ringer mode indicators.
- **Cutout Alignment & Idle Pill**: Model-aware `DeviceCutoutDetector` combining phone/foldable/tablet profiles with Android 12+ `DisplayCutout.cutoutPath`, status bar gap fill, customizable offsets/scale/height, up to 5 favorite launch shortcuts, and a hardware-checked flashlight toggle.
- **Game Mode**: Automatically hides or simplifies the island to a single compact pill while a game is in the foreground (supports `ApplicationInfo.CATEGORY_GAME`, custom package selection, and manual toggle).
- **Local JSON Settings Backup**: Export and import `IslandSettings` locally via Android's Storage Access Framework (SAF) with schema validation, range clamping, and legacy enum migration. Runtime notifications, media metadata, and active service state (`enabled`) are never exported.
- **Bilingual UI & Verified Self-Updates**: Automatic English / Traditional Chinese switching with manual override. Checks GitHub Releases and verifies SHA-256, package name, version code, and signing certificate fingerprint before handing APKs to the Android system installer (never silent).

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

- **No OS-level system UI replacement**: Third-party apps cannot natively rewrite OEM status bars or lock-screen notification engines without root.
- **Accessibility transparency**: Android flags any `AccessibilityService` as sensitive; AetherDynamic uses it strictly for overlay layering and reading foreground package names (`TYPE_WINDOW_STATE_CHANGED`) for Game Mode.
- **Blur support**: Real-time `RenderEffect` blur is gated to **Android 12+ (API 31+)** and disabled automatically in Eco/Balanced modes.
- **Clock/media parity**: Some OEM clock or audio apps use custom notification layouts or private broadcast intents; AetherDynamic relies on standard Android `MediaSession`, `NotificationListenerService`, and notification extras.
- **OEM background killing**: Aggressive vendor battery managers may still pause background services unless exempted.
- **System-protected surfaces**: Secure windows (e.g. `FLAG_SECURE`, banking keypads, permission dialogs) intentionally block or sit above overlay windows for OS security.

### Roadmap

- [x] Liquid Glass UI (Dark / Light / System) & adaptive tablet/landscape layout
- [x] Unified `IslandEngine` state machine & 60/90/120Hz `DevicePerformanceProfile`
- [x] Game Mode suppression & local SAF JSON settings backup
- [ ] Physical device UI/benchmark capture suite across more OEM skins
- [ ] Per-app custom accent colors and compact notification style rules
- [ ] Optional TileService (Quick Settings tile) for one-tap Game Mode / Pause

### FAQ

<details>
<summary>Does AetherDynamic send my notifications anywhere?</summary>
No. Notification text, media metadata, and timer states stay exclusively in memory on your device.
</details>

<details>
<summary>Why is my phone's notification shade or quick panel blocked?</summary>
AetherDynamic uses a two-window zero-resize touch proxy specifically to let top-left and top-right status bar gestures pass through. Make sure you are on the latest version and try re-running Cutout Auto-Align in Appearance settings.
</details>

<details>
<summary>Does importing a backup start the overlay automatically?</summary>
No. For safety, importing a JSON backup always preserves your current enabled/stopped state.
</details>

<details>
<summary>Why is real-time blur disabled on my device?</summary>
Hardware-accelerated blur requires Android 12+ (API 31+) and the <strong>High</strong> render tier. It pauses automatically in Battery Saver or Eco mode.
</details>

### Build & Test

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Release signing uses environment/GitHub Secrets (never committed to source control).

---

## 繁體中文

AetherDynamic 是專為 **Android 10+（API 29+）** 打造的免費開源動態島懸浮膠囊，採用原生 **Kotlin**、**Jetpack Compose** 與 **Material 3** 開發。全新升級帶來層次分明的 **Liquid Glass 半透明玻璃介面**、深色／淺色／跟隨系統主題、手機與平板適應式版面、統一的 `IslandEngine` 狀態機與 60/90/120Hz 效能分級引擎，並堅持**本機隱私處理、零廣告、零追蹤、零付費牆**。

### 核心亮點與功能

- **Liquid Glass 控制中心**：多層半透明玻璃材質、頂部光學高光邊緣與自然陰影，支援 **深色／淺色／跟隨系統** 主題。手機採用懸浮圓角底部導覽列；平板與橫向畫面（`>= 600dp`）自動切換為側邊磨砂導覽軌與雙欄配置。
- **統一 `IslandEngine` 與高更新率分級**：整合 `HIDDEN`、`IDLE`、`COMPACT`、`DUAL_ACTIVITY`、`EXPANDED` 五大狀態與彈簧物理動畫，依據 **60 / 90 / 120 / 144 Hz** 螢幕自動微調彈性係數。`DevicePerformanceProfile` 提供 **自動／高品質／平衡／省電** 四種渲染品質，低記憶體或省電模式會自動降級模糊（API 31+）、光暈脈衝與波形動畫。
- **不擋系統手勢的雙視窗架構**：透過零重設尺寸的雙視窗觸控代理（`CompactWindowMetrics`），避免膠囊左抖、收合裁切，並讓通知列下拉與控制中心手勢順暢穿透。
- **音樂與媒體控制**：讀取系統 `MediaSession` 播放資訊，支援專輯封面、模糊封面背景、彩色波形進度條、**隨機播放／最愛／重複播放** 連動按鈕、目前音訊輸出裝置標籤與完整播放控制。
- **全 App 相容喚醒與快速回覆**：預設支援所有已安裝 App（可切換黑／白名單與搜尋），完整支援 `MessagingStyle`、`BigText`、`Inbox`、`BigPicture`、真實通知動作按鈕及 `RemoteInput` 原地快速回覆。
- **計時器與毫秒碼表**：內建快速倒數（1–30 分、+1 分、暫停／繼續、取消）並解析系統時鐘通知；展開碼表支援流暢的毫秒顯示（`mm:ss.SSS`）。
- **即時活動與系統事件**：通話計時、導航提示、錄音指示燈、下載進度環、充電提醒、藍牙耳機連線與電量顯示，以及靜音／震動／響鈴模式提示。
- **挖孔自動對齊與待機膠囊**：`DeviceCutoutDetector` 結合機型資料庫與 Android 12+ `DisplayCutout.cutoutPath`，支援填滿狀態列空缺、位置微調、最多 5 個常用捷徑與硬體偵測手電筒切換。
- **遊戲模式**：偵測前景遊戲（`CATEGORY_GAME` 或自訂套件清單）或手動切換時，自動 **完全隱藏膠囊** 或 **精簡為單一最小膠囊**。
- **本機 JSON 設定備份與匯入**：透過 Android SAF（Storage Access Framework）進行本機匯出與匯入，具備結構版本檢查、數值邊界保護與舊版列舉相容遷移；不會匯出通知、媒體內容或服務啟動狀態。
- **中英文雙語與安全自更新**：預設跟隨系統語言，亦可手動切換繁體中文 / English。更新僅從 GitHub Releases 檢查，安裝前強制驗證 SHA-256、套件名稱、版本碼與簽章指紋（絕不靜默安裝）。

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

- **非系統級原生元件**：未取得 Root 權限前，第三方 App 無法直接取代系統狀態列或鎖定畫面通知框架。
- **無障礙權限提示**：Android 系統對所有無障礙服務皆顯示高風險警告；本 App 僅用於置頂圖層與 `TYPE_WINDOW_STATE_CHANGED` 套件名稱讀取，不讀取畫面文字或輸入內容。
- **即時模糊限制**：`RenderEffect` 模糊僅於 **Android 12+（API 31+）** 與高品質渲染模式下啟用。
- **各廠牌時鐘／媒體差異**：部分客製化系統使用私有通知格式，本 App 以標準 Android API 盡力相容解析。
- **系統保護視窗**：受 `FLAG_SECURE` 保護或系統權限對話框會基於安全機制覆蓋或阻擋懸浮視窗。
- **背景管理差異**：部分廠商省電策略仍可能限制常駐服務，需手動將本 App 設為不受限制。

### 開發與測試

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

正式簽章金鑰透過環境變數與 GitHub Secrets 注入，不會提交至版本庫。歡迎閱讀 [CONTRIBUTING.md](CONTRIBUTING.md) 與 [SECURITY.md](SECURITY.md)。
