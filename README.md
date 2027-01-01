# Aether Dynamic 🏝️

[Download the latest release](https://github.com/hankyleisplay/AetherDynamic/releases/latest) | [Changelog](CHANGELOG.md) | [English](#english) | [繁體中文](#繁體中文)

---

## English

Aether Dynamic is an Android 10+ Dynamic Island overlay capsule featuring Obsidian OLED / Dynamic Glow / Aether Glass themes, all-app wake, Live Activities, Direct Quick Reply, and model-aware cutout alignment. Built with Kotlin, Jetpack Compose, and Material 3. The app supports both **English** and **Traditional Chinese** (following the system locale by default, with an in-app language switcher).

### Features

- **Unobstructed Status Bar & Control Center**: Uses a zero-resize two-window overlay architecture with a compact touch proxy (`CompactWindowMetrics`) so top-left **Now Bar / notification shade** and top-right **Control Center / Quick Panel** gestures pass straight through to the OS without leftward jitter or post-collapse clipping.
- **Music & Media**: Reads active `MediaSession` playback with album art, track title, animated multicolor waveform seek bar, blurred album art background, shuffle/favorite/repeat custom actions, rating heart toggle, active audio output device pill, and play/pause/previous/next controls.
- **All-App Wake & Quick Reply**: Works with all installed apps by default (with searchable blocklist/allowlist). Supports `MessagingStyle`, `BigText`, `Inbox`, `BigPicture`, real notification action buttons, and inline `RemoteInput` Direct Quick Reply.
- **Timers & Millisecond Stopwatch**: Supports built-in countdown timers (`+1m`, pause/resume, cancel) and system clock apps (Samsung Clock, Google Clock, etc.), displaying live countdown seconds and an expanded vsync-smooth stopwatch ticking to milliseconds (`mm:ss.SSS` / `h:mm:ss.SSS`).
- **Live Activities & System Events**: Incoming/ongoing calls with live timer, turn-by-turn navigation, recording indicator, download progress rings, charging/fast/wireless/low/full alerts, Bluetooth headset popups with battery rings, and silent/vibrate/ring mode indicators.
- **Always-On Pill & Cutout Alignment**: Persistent minimal indicator dot & camera lens idle pill, quick launch shortcuts (up to 5 favorites), hardware-checked flashlight toggle, status bar gap fill, and `DeviceCutoutDetector` combining phone/foldable/tablet profiles with Android 12+ `DisplayCutout.cutoutPath`.
- **Dual Popups & Gestures**: Split satellite bubble for concurrent activities, swipe to cycle or dismiss (optional sync clear), tap notification to open source app directly (long-press to preview), tap outside to collapse, haptic feedback, lock screen privacy redaction, and auto-hide in landscape.
- **Bilingual UI**: Automatic English / Traditional Chinese switching based on device locale, plus manual override under **System → Language / 語言**.
- **Verified Self-Updates**: Checks GitHub Releases, verifies SHA-256 checksum, package name, version code, and signing certificate fingerprint before handing off to the Android system installer (never silent).

### Installation

1. Open [the latest release](https://github.com/hankyleisplay/AetherDynamic/releases/latest).
2. Download `AetherDynamic-vX.Y.Z-release.apk` under **Assets** (`SHA256SUMS.txt` is included for verification).
3. Follow Android's installer prompt.

### Permissions & Privacy

| Permission | Purpose |
| --- | --- |
| Display over other apps | Float the Dynamic Island capsule above other apps |
| Notification access | Read notifications, timers, and active `MediaSession` playback |
| Accessibility service (optional) | Render above status bar and lock screen; never reads screen content |
| Foreground service / notifications | Keep the capsule service running with a persistent status notification & quick Stop button |
| Battery optimization exemption (recommended) | Prevent OEM power managers from stopping the background service |
| Bluetooth connect (optional, Android 12+) | Show Bluetooth headset connection popups and battery level |
| Internet | Used exclusively to check and download updates from GitHub Releases |
| Install unknown apps | Hand off verified update APKs to the Android installer after user confirmation |

Notifications, media, and live activity data are processed and rendered locally on-device and are never uploaded to any server. The overlay hides when the screen is off and skips secret notifications; stopping the service clears cached notifications and media. All features are free with no paywall.

### Building

- **Requirements**: JDK 21, Android SDK 36, Gradle 8.13.
- **CI (GitHub Actions)**: Runs unit tests, uploads a Debug APK artifact (`aetherdynamic-debug-apk`, 7-day retention), builds and formally signs the Release APK, generates `SHA256SUMS.txt`, runs an Android 15 emulator cold-start + start/stop smoke test, and publishes tagged releases automatically.
- **Release Notes Convention**: Starting with `v0.2.6`, every release note under `docs/releases/vX.Y.Z.md` includes both Traditional Chinese and English.

### Formal Signing (Maintainers)

Release APKs are signed exclusively with the maintainer's keystore stored in **GitHub Secrets** (no keys or passwords in the repository; CI fails explicitly if secrets are missing):

1. Generate a PKCS12 keystore locally and keep a secure backup:

   ```powershell
   keytool -genkeypair -v -storetype PKCS12 -keystore aetherdynamic-release.keystore -alias aetherdynamic -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Base64-encode the keystore into a single line:

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("aetherdynamic-release.keystore")) | Set-Clipboard
   ```

3. Add these secrets under **Settings → Secrets and variables → Actions**:
   - `ANDROID_KEYSTORE_BASE64`
   - `ANDROID_KEYSTORE_PASSWORD`
   - `ANDROID_KEY_ALIAS` (defaults to `aetherdynamic` if unset)
   - `ANDROID_KEY_PASSWORD` (defaults to keystore password if unset)

### Known Limitations

- Some OEM ROMs aggressively kill background services; add Aether Dynamic to the battery optimization exemption list if the capsule disappears.
- Without Notification Access, music, notification, and external timer wake features are unavailable (idle pill, charging, and built-in timers still work).
- Distributed via GitHub Releases only (not published on Google Play).

---

## 繁體中文

Android 動態島懸浮膠囊：提供極致純黑 OLED / 動態彩光 / Aether 玻璃三大主題、全 App 喚醒、即時動態（Live Activities）、快速回覆與機型挖孔精準對齊。使用 Kotlin、Jetpack Compose 與 Material 3 開發，支援 **繁體中文** 與 **英文** 雙語介面（預設跟隨系統，亦可於 App 內手動切換）。

### 功能

- **不遮擋狀態列與控制中心**：採用零尺寸切換雙視窗架構搭配緊湊觸控代理（`CompactWindowMetrics`），避免展開／收合向左抖動與回彈裁切，完整放行左上角 **Now Bar / 通知列下拉** 與右上角 **控制中心（Quick Panel）** 觸控手勢。
- **音樂與媒體**：透過 `MediaSession` 讀取播放中媒體，顯示封面、歌名、彩色動態波形進度條、展開保色模糊封面底圖、隨機／最愛／重複自訂動作按鈕、愛心喜歡切換、目前音訊輸出裝置膠囊與播放 / 暫停 / 上一首 / 下一首控制。
- **全 App 喚醒與快速回覆**：預設支援所有已安裝 App（附搜尋式黑名單 / 白名單），支援 `MessagingStyle`、`BigText`、`Inbox`、`BigPicture`、真實通知動作按鈕與內嵌 Direct Quick Reply。
- **倒數計時與毫秒碼錶**：支援內建倒數（`+1 分`、暫停 / 繼續、取消）與系統時鐘 App（三星時鐘、Google 時鐘等），倒數計時穩定顯示秒數，碼錶展開後以原生螢幕更新率流暢跳動至毫秒（`mm:ss.SSS` / `h:mm:ss.SSS`）。
- **即時動態與系統事件**：來電通話秒數與接聽 / 掛斷按鈕、地圖導航、錄音 / 錄影指示、下載進度環、充電 / 快充 / 無線充 / 低電量 / 充飽提醒、藍牙耳機彈窗與電量環、靜音 / 震動 / 響鈴模式提示。
- **常駐動態膠囊與挖孔對齊**：極簡指示燈與前鏡頭質感待機膠囊、最多 5 個最愛 App 快捷啟動、硬體偵測手電筒開關、填滿通知列頂部空缺，以及結合機型資料庫與 Android 12+ `DisplayCutout.cutoutPath` 的 `DeviceCutoutDetector`。
- **雙活動分裂與手勢**：多活動右側衛星圓球、左右滑動切換或清除（可選同步清除系統通知列）、點擊通知直接開啟來源 App（長按預覽）、點擊外部自動收合、觸覺回饋、鎖屏隱私隱藏與橫向全螢幕自動隱藏。
- **中英文雙語介面**：預設跟隨系統語言，亦可於 **互動與系統 → 語言 / Language** 隨時切換繁體中文或 English。
- **安全自動更新**：檢查 GitHub Releases，下載後驗證 SHA-256、套件名稱、版本碼與簽章指紋，交由系統安裝器確認安裝，絕不靜默安裝。

### 需要的權限與隱私

| 權限 | 用途 |
| --- | --- |
| 顯示在其他應用程式上層（懸浮窗） | 膠囊浮在其他 App 上方 |
| 通知存取權 | 讀取通知、計時器與取得 `MediaSession` 播放狀態 |
| 無障礙服務（選配） | 蓋過系統狀態列與鎖定畫面；不讀取任何螢幕內容 |
| 前景服務 / 通知 | 膠囊常駐與常駐通知（含快速「停止動態島」按鈕） |
| 電池最佳化白名單（建議） | 避免系統在背景殺掉動態島服務 |
| 藍牙連線（選配，Android 12+） | 顯示藍牙耳機連線彈窗與電量 |
| 網路 | 只用於檢查 / 下載 GitHub Releases 更新 |
| 安裝未知應用程式 | 使用者確認後由系統安裝器更新 |

通知、媒體與即時動態資訊只在本機處理與渲染，不會上傳任何伺服器。熄屏時隱藏懸浮窗，跳過秘密通知；停止服務會清除暫存通知與媒體。所有功能免費開放，無付費牆。

### 建置與發布

- JDK 21、Android SDK 36、Gradle 8.13。
- CI（GitHub Actions）會跑單元測試、上傳 Debug APK（`aetherdynamic-debug-apk`，保留 7 天），建置正式簽章 Release APK、產出 `SHA256SUMS.txt`，並在 Android 15 模擬器完成冷啟動與啟動／停止煙霧測試。
- 發布說明規範：自 `v0.2.6` 起，所有 `docs/releases/vX.Y.Z.md` 皆同時提供繁體中文與英文雙語版本。

### 正式簽章（維護者）

Release APK 以維護者自己的 keystore 簽章，金鑰與密碼**只放在 GitHub Secrets**，不要 commit 進 repo、不要貼進聊天。缺 secrets 時 Release 建置會明確失敗。

1. 在自己電腦產生 keystore（密碼請自行保管並備份，遺失將無法覆蓋更新 App）：

   ```powershell
   keytool -genkeypair -v -storetype PKCS12 -keystore aetherdynamic-release.keystore -alias aetherdynamic -keyalg RSA -keysize 2048 -validity 10000
   ```

2. 把 keystore 轉成 base64（單行）：

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("aetherdynamic-release.keystore")) | Set-Clipboard
   ```

3. 到 GitHub repo **Settings → Secrets and variables → Actions** 新增：
   `ANDROID_KEYSTORE_BASE64`、`ANDROID_KEYSTORE_PASSWORD`、`ANDROID_KEY_ALIAS`（預設 `aetherdynamic`）、`ANDROID_KEY_PASSWORD`（預設同 keystore 密碼）。

### 已知限制

- 部分手機品牌會殺背景服務，膠囊消失時請把本 App 設為不受電池最佳化限制。
- 沒有通知存取權時，音樂、通知與外部時鐘同步無法運作（待機膠囊、充電與內建計時器仍可用）。
- 本專案透過 GitHub Releases 發布，不上架 Google Play。
