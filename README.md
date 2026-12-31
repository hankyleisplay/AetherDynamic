# Aether Dynamic 🏝️

[Download the latest release](https://github.com/hankyleisplay/AetherDynamic/releases/latest) | [Changelog](CHANGELOG.md)

## English overview
Aether Dynamic is an Android 10+ capsule overlay for music, notifications, charging and countdown timers. Built with Kotlin, Jetpack Compose and Material 3. The app interface is in Traditional Chinese.

For installation, open the latest release above, select the release APK under Assets and follow Android's installer. A SHA256SUMS.txt file is supplied alongside the APK.

Setup uses overlay and notification access; without notification access, music and notifications are unavailable. Some devices may require a battery-optimization exception. Build requirements: JDK 21, Android SDK 36 and Gradle 8.13.

## Traditional Chinese details

Android 動態島：螢幕頂部的膠囊懸浮窗，顯示音樂播放、通知、充電狀態與倒數計時器。
Kotlin + Jetpack Compose Material 3，原創冰藍玻璃 Aether 風格，繁體中文介面，Android 10 以上。

## 功能

- **音樂**：透過 MediaSession 讀取播放中媒體，膠囊顯示專輯封面、歌名與波形動畫；
  點膠囊展開可播放 / 暫停 / 上一首 / 下一首並看進度。
- **充電**：插電 / 拔電時膠囊彈出電量百分比，幾秒後自動收回。
- **通知**：通知監聽器收到通知時膠囊彈出 App 名稱、標題與內容，點膠囊開啟來源 App。
- **計時器**：App 內設定 1 / 5 / 10 / 15 / 30 分鐘倒數，膠囊顯示剩餘時間，結束震動提醒。
- **設定**：權限引導（懸浮窗、通知存取逐步授權）、各功能開關、
  膠囊大小 / 距頂端距離 / 對齊位置調整與即時預覽。
- **自動更新**：檢查 GitHub Releases，下載後驗證 SHA-256、套件名稱、版本與簽章指紋，
  交給系統安裝器，絕不靜默安裝。

## 需要的權限

| 權限 | 用途 |
| --- | --- |
| 顯示在其他應用程式上層（懸浮窗） | 膠囊浮在其他 App 上方 |
| 通知存取權 | 讀取通知、取得 MediaSession 播放狀態 |
| 前景服務 / 通知 | 膠囊常駐與常駐通知 |
| 網路 | 只用於檢查 / 下載 GitHub Releases 更新 |
| 安裝未知應用程式 | 使用者確認後由系統安裝器更新 |

通知與媒體資訊只在本機顯示，不會上傳任何伺服器。鎖定或熄屏時隱藏懸浮窗，跳過秘密通知；停止服務會清除暫存通知與媒體。所有動態島功能不需付費。玻璃效果使用半透明漸層、光邊與封面模糊，不截取其他 App 畫面。

## 建置

- JDK 21、Android SDK 36、Gradle 8.13
- CI（GitHub Actions）會跑單元測試、上傳 Debug APK（`aetherdynamic-debug-apk`，保留 7 天），並建置簽章 Release APK、
  產出 `SHA256SUMS.txt`，並在 Android 15 模擬器做冷啟動煙霧測試。
- 簽章只用正式金鑰（GitHub Secrets 注入），repo 內不放金鑰與密碼；
  缺 secrets 時 Release 建置會明確失敗；簽章預檢在編譯前驗證 keystore、alias、私鑰密碼並自動辨識 JKS / PKCS12。設定步驟見下方「正式簽章」。

## 正式簽章（維護者）

Release APK 以維護者自己的 keystore 簽章，金鑰與密碼**只放在 GitHub Secrets**，
不要 commit 進 repo、不要貼進聊天。舊版曾用 repo 內的 fallback 金鑰，
該金鑰已公開、視同外洩，永不重用；換正式簽章後舊版無法覆蓋升級，
使用者需先解除安裝舊版再裝新版（設定會重置）。

1. 在自己電腦產生 keystore（密碼自己保管並備份，遺失就無法再更新 App）：

   ```powershell
   keytool -genkeypair -v -storetype PKCS12 -keystore aetherdynamic-release.keystore -alias aetherdynamic -keyalg RSA -keysize 2048 -validity 10000
   ```

2. 把 keystore 轉成 base64（單行）：

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("aetherdynamic-release.keystore")) | Set-Clipboard
   ```

3. 到 GitHub repo **Settings → Secrets and variables → Actions** 新增：
   `ANDROID_KEYSTORE_BASE64`（上一步內容）、`ANDROID_KEYSTORE_PASSWORD`、
   `ANDROID_KEY_ALIAS`（`aetherdynamic`）、`ANDROID_KEY_PASSWORD`。
4. CI 會先驗證金鑰，再建置正式簽章 APK；缺少 keystore 或密碼會明確中止。未設定 alias 時使用 `aetherdynamic`，未設定私鑰密碼時使用 keystore 密碼。正式金鑰請自行備份，勿重新產生以免破壞已安裝版本的更新相容性。

## 已知限制

- 部分手機品牌會殺背景服務，膠囊消失時請把本 App 設為不受電池最佳化限制。
- 沒有通知存取權時，音樂與通知功能無法運作（膠囊仍可顯示時間 / 電量 / 計時器）。
- 本專案透過 GitHub Releases 發布，不上架 Google Play。
