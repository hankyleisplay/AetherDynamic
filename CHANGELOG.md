# Changelog

## v0.5.0 (Unreleased) — Aether Glass Evolution

- P0 Power Engine 2.0（`PowerScheduleCoordinator.kt` / `IslandLiveClockLeaves.kt` / `IslandService.kt` / `IslandOverlayController.kt` / `IslandState.kt` / `MediaWatcher.kt` / `IslandContent.kt`）：改為事件驅動截止時間排程，熄屏與閒置時零輪詢（僅排程嚴格未來時間戳防止過期通知空轉）；以 `elapsedRealtime()` 單調時鐘管理計時器到期與媒體進度基準，喚醒螢幕（`ACTION_SCREEN_ON` / `USER_PRESENT`）立即同步；移除全域週期性 `nowMillisFlow`，將倒數、碼錶與音樂進度隔離至葉節點 Composable 避免外層 `IslandCapsule` 重組。
- P1 Motion Engine 3.0（`IslandMotionEngine.kt` / `IslandEffects.kt` / `IslandContent.kt` / `IslandOverlayController.kt`）：統一 `islandSpringSpec` / `islandMorphSpringSpec` / `islandTransitionSpec` / 波形滑桿彈簧至 `IslandMotionEngine`，新增 `MotionTuningOverrides` 與 `LocalIslandMotionTuning`；完整接入 `PhaseTransitionTracker` 與 `IslandBus.observedPhase` 管理 `TRANSITIONING` 狀態，支援快速連續點擊／活動切換中斷、速度連續性與過期回呼防護。
- P2 Native Liquid Glass 3.0（`LiquidGlassMaterialConfig.kt` / `LiquidGlassBackdropHost.kt` / `LiquidGlassEngine.kt` / `AetherDesignSystem.kt` / `LiquidGlass.kt` / `MainActivity.kt`）：在 App 內部透過 `rememberGraphicsLayer()`（純 GPU `RenderNode`，零每幀 `Bitmap` 建立與 CPU 回讀）取樣真實背景內容，搭配 `RenderEffect.createChainEffect(refractEffect, blurEffect)` 與 `LIQUID_GLASS_REFRACTION_AGSL`（`uniform shader uBackdrop`）實現真實 SDF 法線 UV 折射、色散、菲涅爾邊緣反射與方向性鏡面高光；維持 API 31–32 `RenderEffect` 模糊、舊版內框與 `FROSTED_STATIC` 四級安全降級，並提供 `GlassPipelineDiagnostics`。
- P3 Island Glass Engine（`IslandGlassRenderer.kt` / `IslandContent.kt`）：主膠囊與衛星氣泡在支援硬體上啟用解析型 AGSL SDF 光學著色器（`ISLAND_CAPSULE_AGSL`），展開專輯封面加入合法自身光學鏡片著色（`ISLAND_ALBUM_ART_AGSL`），雙活動橋梁支援 GPU `smin` 平滑聯集 Metaball（`ISLAND_METABALL_AGSL`）並保留 Canvas Bézier 降級方案；絕不擷取其他 App 畫面像素。
- P4 材質除錯實驗室（`MaterialDebugLabScreen.kt` / `AppStrings.kt` / `MainActivity.kt`）：於外觀分頁新增即時調校實驗室，提供 10 項光學／彈簧滑桿、彩色棋盤格／漸層／可捲動測試舞台、v0.5 真實材質 vs v0.4 模擬材質對照、5 種動態島狀態預覽（含即時 `observedPhase`）、管線與降級診斷、品質切換，以及真實 `withFrameNanos` 滾動 30 幀 FPS／影格時間量測。
- P5–P6 品質保證、SettingsBackup v2 與維護（`SettingsBackup.kt` / `SettingsCards.kt` / `LauncherAppIcon.kt` / `gradlew` / `.github/workflows/ci.yml` / `app/src/androidTest/`）：升級 `SettingsBackup` 至 v2（納入 `NavigationSidebarMode` 並向下相容 v1）；修正 `LauncherAppIcon.kt` 3 項 Lint 建議；補齊 Gradle 8.13 Wrapper；新增 `MainActivityUiTest.kt` 與 `SidebarAndRotationUiTest.kt` 兩組 Compose UI 儀器測試；CI 整合 `./gradlew`、`lintDebug`、Debug/AndroidTest APK 上傳與模擬器 `am instrument` 回歸執行（維持既有正式簽章流程，無 Debug Key 備援）。
- 驗證：本機 134 項單元測試全數通過（20 套件）、Android Lint 0 Error（17 項版本／SDK 建議警告）、Debug APK（61M）與 AndroidTest APK（2.4M）建置成功。

## v0.4.1

- P0 橫向動態島顯示修復（`OverlayRotationCoordinator.kt` / `IslandState.kt` / `ExpandedIslandMetrics.kt` / `IslandOverlayController.kt` / `AppStrings.kt`）：導入 `prefSchemaVersion = 2` 遷移舊版持久化 `hideInLandscape = true` 至 `false`（後續手動切換仍保留），支援 `ROTATION_90` / `ROTATION_270` 並加入 `clampHorizontalOffsetDp` 與 `resolveSafeTopOffsetDp`，新增隱私安全 `Log.d("AetherOverlay", ...)` 診斷；遊戲模式與螢幕方向完全獨立。
- P1 Liquid Glass 2.1 精修（`Theme.kt` / `LiquidGlassEngine.kt` / `AetherDesignSystem.kt` / `DynamicNotificationListener.kt` / `IslandContent.kt`）：降低過強白邊光暈與 AGSL alpha 上限至 `0.30`、細化邊框厚度與底部內陰影、新增 `ensureDarkSurfaceTextArgb` 拉升暗底強調色亮度至 `>= 0.36f`、`MusicExpanded` 改為雙行歌名避免截斷、`DualActivityExpandedHeader` 升級為分段玻璃槽並精修分頁點與 `x/y` 計數。
- P3 可收合導覽列（DataStore）與啟動器圖示同步（`NavigationSidebarState.kt` / `AdaptiveLayout.kt` / `LauncherAppIcon.kt` / `LiquidGlass.kt` / `DashboardComponents.kt` / `MainActivity.kt`）：新增 `androidx.datastore:datastore-preferences:1.1.7` 持久化 `EXPANDED` / `COMPACT` / `COLLAPSED` 三模式、保留分頁與捲動狀態、頂部浮動展開入口；`LauncherAppIcon` 透過 `PackageManager.getApplicationIcon` 即時同步已安裝的 Adaptive Icon。
- 驗證：116 項單元測試全數通過（19 套件）、Android Lint 0 Error（16 警告）、`main` CI（`53282235387`）通過。

## v0.4.0

- P0 旋轉消失 Bug 修復（`OverlayRotationCoordinator.kt` / `IslandOverlayController.kt` / `IslandAccessibilityService.kt` / `IslandService.kt`）：將可見度與視窗 flags 移至 controller 獨立 `CoroutineScope` 消除 `View.GONE` 死鎖，改讀 API 30+ `currentWindowMetrics` 並註冊 `DisplayListener` 與單次 150ms 校正、檢查 `isAttachedToWindow` 單次重掛，預設關閉 `hideInLandscape`。
- P1 浮動展開動態島重構（`ExpandedIslandMetrics.kt` / `IslandContent.kt`）：平板與橫向鎖定 `336–440dp`（大字體上限 `456dp`）並保留安全側邊距維持膠囊比例；建立 11 類活動專用展開排版（雙活動切換列、獨立倒數與毫秒碼錶、導航、持續活動、通知 `RemoteInput` 快速回覆與比例按鈕）。
- P2 Motion Engine 2.0（`IslandMotionEngine.kt` / `IslandEngine.kt` / `AppStrings.kt`）：新增 `IslandPhase.TRANSITIONING`、非對稱彈簧曲線、更新率剛度縮放、減少動態效果 `snap()` 與可中斷 `PhaseTransitionTracker`。
- P3 Liquid Glass 2.0 & P4 Dashboard 精修：新增 `GlassSurfaceTier` 四級材質、中性黑曜石／白霜配色、升級 AGSL 菲涅爾倒角、統一 Dashboard 單一啟停按鈕並放大互動預覽舞台。
- 驗證：106 項單元測試全數通過（18 套件）、Android Lint 0 Error（12 警告）、`main` CI（`53135928315`）通過。

## v0.3.1

- P0 版面與視覺修復（`AdaptiveLayout.kt` / `LiquidGlass.kt` / `MainActivity.kt`）：改以視窗寬度與系統字體縮放綜合判斷雙欄斷點（`windowWidthDp >= 900dp` 且有效內容寬度 `>= 820dp`），修正 Samsung Galaxy Tab A9+ 直向雙欄過窄、消除左側底部留白、將 11 種即時預覽場景改為不裁切的 `FlowRow`、移除側邊導覽軌重複狀態標記、精簡標籤換行並收斂啟動／停止操作。
- P1 全新 Dashboard 與獨立權限頁面（`DashboardComponents.kt` / `PermissionsScreen.kt`）：整合單一主控卡片（品牌標題、狀態膠囊、原生 `LiquidGlassSwitch` 與緊湊啟動／停止按鈕）、服務狀態摘要卡、4 項實作快捷操作（遊戲模式、5 分鐘計時、主題切換、挖孔對齊）及獨立權限與隱私頁面（支援系統返回鍵）。
- P2 Liquid Glass 三級渲染引擎與元件庫（`LiquidGlassEngine.kt` / `LiquidGlass.kt` / `AetherDesignSystem.kt`）：`SHADER_BLUR`（Android 13+ AGSL `RuntimeShader` SDF 邊緣折射與鏡面高光，以 `drawWithCache` 快取 `ShaderBrush` 搭配 `10/14dp` `RenderEffect` 柔焦）、`RENDER_EFFECT_BLUR`、`FROSTED_STATIC` 安全降級（模擬器軟體 GPU 於 `AUTO` 模式自動降級為 `BALANCED`，嚴格僅在 App 內渲染）；新增 `LiquidGlassSurface`、`LiquidGlassCard`、`LiquidGlassButton`、`LiquidGlassSwitch`、`LiquidGlassCapsule`、`LiquidGlassDialog`（並升級 `AppPickerSheet`）。
- P3 動態島物理動畫與效能隔離（`IslandEffects.kt` / `IslandContent.kt` / `IslandOverlayController.kt` / `DevicePerformanceProfile.kt` / `MainActivity.kt`）：可中斷重新定向轉場、膠囊按壓微幅縮放、收合彈簧脈衝、`ANIMATOR_DURATION_SCALE == 0` 系統減少動態偵測，並將即時預覽計時器隔離至 `InteractiveSandboxStage` 避免外層卡片與場景標籤重組。
- P5 統一設計系統與驗證：建立 `AetherSpacing`、`AetherShapes`、`AetherElevation`、`AetherGlassTokens`、`AetherMotionTokens`；93 項單元測試全數通過、Android Lint 0 Error，並附平板直向／橫向與深淺色 UI 預覽圖。

## v0.3.0

- 全新 Liquid Glass 控制中心（`Theme.kt` / `LiquidGlass.kt` / `SettingsCards.kt` / `MainActivity.kt`）：支援深色／淺色／跟隨系統主題與 Edge-to-Edge 反色同步、`< 600dp` 懸浮圓角底欄、`>= 600dp` 磨砂側邊導覽軌與雙欄控制台、統一玻璃膠囊選項與主題預覽舞台。
- 統一 `IslandEngine` 與 `DevicePerformanceProfile`：整合五大動態島狀態機、支援 60/90/120/144Hz 彈性係數適配及 **自動／高畫質／平衡／省電** 四檔渲染品質（低記憶體與省電模式自動降級即時模糊 API 31+、光暈與 `PulsingLiveDot` 脈衝動畫）。
- 新增遊戲模式（自動隱藏或極簡收合，支援 `CATEGORY_GAME`、自訂套件清單與手動開關，並加入透明無障礙隱私說明）與本機 SAF JSON 設定備份／匯入（純 Kotlin 嚴格解析、邊界保護、舊列舉遷移，保留 `enabled` 原狀態）。
- 效能與品質升級：修復 API 29 `MessagingStyle` `NewApi` 問題、重用 `Path` 與 `SimpleDateFormat`、動態輪詢間隔（500/1000/1500ms）、新增單色啟動圖示、84 項單元測試全數通過、Lint 0 Error，並更新中英文 `README.md`、`SECURITY.md`、`CONTRIBUTING.md` 與 Issue Templates。

## v0.2.9

- Spotify 隨機播放／智慧隨機／收藏 1:1 連動（`MediaWatcher` / `AudioOutputResolver` / `IslandContent` / `BitmapUtils`）：修正指令式按鈕反向狀態判斷（含三段式智慧隨機循環）、新增 `extras` / 圖示資源名稱 / 彩色像素優先序、優先繪製播放器原生圖示（彩色保留原色、單色自動著色），並加入 `onExtrasChanged` / `onQueueChanged`、展開即刷新與 `120/350/750ms` 多段同步回查。
- 修復 Wavelet 等第三方常駐前景服務通知無法顯示（`NotificationClassifier` / `DynamicNotificationListener` / `IslandBus` / `IslandAccessibilityService`）：背景執行雜訊過濾限縮僅套用系統套件、`CATEGORY_TRANSPORT` 僅於含 `EXTRA_MEDIA_SESSION` 時歸類為 `MEDIA`、支援極簡／`tickerText`／`FLAG_FOREGROUND_SERVICE` 熄屏常駐通知、提高通知保留上限至 `24` 並優先保護常駐活動避免被大量訊息擠掉，以及無障礙掛載完成後主動同步現有通知。
- 擴充 `AudioOutputResolverTest` 與 `NotificationClassifierTest` 回歸測試，並提供中英文雙語 Release Notes。

## v0.2.8

- 雙視窗零縮放懸浮架構（`IslandOverlayController`）：顯示層永久維持 `MATCH_PARENT` 寬度與固定高度，收合時設為 `FLAG_NOT_TOUCHABLE` 並由透明原生 `CollapsedTouchProxyView`（依 `CompactWindowMetrics` 精算範圍）承接點擊、長按、衛星氣泡與拖曳手勢，徹底消除收合展開向左抖動並完整放行螢幕頂端左右系統手勢。
- 零過衝收合動畫（`IslandEffects` / `IslandContent`）：提高收合 `islandMorphSpringSpec` 阻尼比（`0.90` / `0.84` / `0.96`）、重構外層視覺容器包裹內層 `animateContentSize` 讓寬高平滑變形且回彈不被裁切、收合轉場改為無模糊 `200ms FastOutSlowInEasing` 並統一置中 `CenteredSplitIslandLayout`（衛星氣泡鎖定頂列）。
- 全面原創 **Aether Dynamic** 命名與品牌清理：特效模組更名為 `IslandEffects.kt`，主題與動畫枚舉改為 `OBSIDIAN_OLED` / `FLUID_SPRING`（含 SharedPreferences 自動遷移），移除 UI、資源、程式碼、`README.md` 與新發行說明中的第三方品牌字樣。
- 新增回歸單元測試：`AppStringsTest` 禁用字樣掃描測試與 `CompactWindowMetricsTest` 收合阻尼比測試（`>= 0.80f`），並提供雙語 Release Notes。

## v0.2.7

- One UI 9 風格音樂播放器大改版：新增彩色動態波形進度條（`OneUi9WaveformSeekBar`，播放時隨封面主色流動發光、暫停自動拉直、支援點擊/拖曳且不與切卡手勢衝突）、隨機播放 / 加入最愛 / 重複播放按鈕（支援 `PlaybackState.CustomAction` 與 `ACTION_SET_RATING`）及目前音訊輸出裝置膠囊（`AudioOutputResolver` + `AudioDeviceCallback`，如 `Galaxy Buds3 Pro` / `USB 音訊` / `此手機`，點擊開啟系統音量/輸出面板）。
- 全面視覺升級（液態黑曜石玻璃）：新增 `IslandLiquidGlassOverlay` 方向性主色微光與頂緣鏡面反光、更鮮明的保色柔焦封面背景遮罩，以及具高光邊框的立體玻璃圓形/膠囊按鈕，並升級預覽沙盒互動示範。
- 絲滑 60/120fps 碼錶毫秒：新增 `TimerClockStabilizer` 消除 OEM 每秒整秒更新抖動，並以獨立葉節點 `StopwatchMillisText` 搭配 `SystemClock.elapsedRealtime()` 與 `withFrameMillis` 鎖定 vsync 更新（不再因 `item.remainingMs` 重建狀態）。
- 徹底修正三星系統時鐘倒數計時缺少秒數：跳過 `RemoteViews` 中隱藏的 `"00:00"` 佔位節點、新增 `pickBestChronometer` / `Notification.Builder.recoverBuilder` / clock extras 掃描、強化全形/空白冒號與牆上時間剔除、優先選取正值時間長度與 `channelId` 判斷；收合膠囊改用 `LiveCountdownText` 即時跳動秒數。
- 補齊新功能繁體中文與英文雙語字串、單元測試（`AudioOutputResolverTest`、擴充 `TimerNotificationParserTest` 與 `AppStringsTest`）及雙語 Release Notes。

## v0.2.6

- 修正動態島擋住 Samsung One UI 控制中心（Control Center / Quick Panel）與 Now Bar：新增 `CompactWindowMetrics` 緊湊懸浮視窗引擎，收合靜止時視窗寬度僅包覆膠囊本體（與右側雙活動氣泡）並精準對齊，完整放行螢幕頂部左右觸控。
- 碼錶展開卡片顯示至毫秒（`mm:ss.SSS` / `h:mm:ss.SSS`）：新增 `Format.durationWithMillis`，展開時以 `33ms` 協程平滑跳動，收合零額外耗電；預覽沙盒同步新增「碼錶」場景。
- 修正倒數計時器未顯示秒數：修復 `TimerNotificationParser` 正則並支援解析精度排序、3 位毫秒、`headsUpContentView` 以及未開 `EXTRA_SHOW_CHRONOMETER` 但具未來 `notification.when` 的時鐘倒數通知。
- 新增完整英文語言支援（預設 `values/strings.xml` 英文、`values-zh/` 與 `values-zh-rTW/` 繁體中文）及 App 內「語言 / Language」切換（跟隨系統 / 繁體中文 / English）；CI Android 15 模擬器煙霧測試同步支援中英文。
- `README.md` 補齊完整英文與繁體中文說明，自 `v0.2.6` 起所有 Release Notes 均提供雙語版本。

## v0.2.5

- 動態島中文排版精修：新增統一排版函式 `islandTextStyle`（關閉 `includeFontPadding`、置中裁剪行高、消除 Material3 `bodyLarge` 鬆散字距與偏位），並於 `IslandCapsule` 外層加入 `fontScale` 安全範圍保護（`0.95..1.12`）。
- 收合膠囊全面平衡中文字與數字為 `12.5–13.sp` SemiBold（含 `softWrap = false`），展開卡片重構計時器／碼錶、充電、錄音與待機中樞排版比例，拉升中文說明字級並修正日期格式為 `M月d日 EEEE`。

## v0.2.4

- 徹底避開前鏡頭挖孔遮擋（含 Galaxy S25 FE `SM-S731*` 與 `SM-S94`）：持久化硬體挖孔幾何資訊，收合膠囊改採雙翼對稱避孔排版（`CutoutAwareCompactRow`），展開卡片依挖孔底部精算安全上內距。
- 修正系統碼錶與倒數計時器（Samsung Clock / Google Clock 等）：新增 `TimerNotificationParser` 並支援 `RemoteViews` / `shortCriticalText` 解析、暫停狀態凍結、合成即時跳動基準、正計時碼錶進度環動畫，排除鬧鐘提醒誤判。
- 初始動態島待機展開中樞自動偵測閃光燈硬體（`IslandService.hasFlashlight`），無閃光燈裝置隱藏「手電筒」按鈕。
- 升級 Apple 慢速 Q 彈收回動畫：新增非對稱彈簧（`islandMorphSpringSpec`）、頂端錨定液態回彈，並同步延長懸浮窗縮窗延遲避免截斷彈跳。

## v0.2.3

- 徹底修復「停止不了動態島」：`IslandAccessibilityService` 嚴格連動 `settings.enabled` 立即卸載無障礙懸浮層、`IslandResolver` / `IslandOverlayController` 雙重停用保護與隱藏時 `FLAG_NOT_TOUCHABLE`、展開透明區域點擊自動收合、`IslandService` `ACTION_STOP` 通知快捷按鈕與 `START_NOT_STICKY` 防重啟。
- 新增「偵測通知列並填滿上方空缺」（預設開啟）：透過 `fitInsetsTypes = 0` 與 `y = 0`（API 29 搭配 `FLAG_LAYOUT_NO_LIMITS`）讓懸浮層進入狀態列並於展開時無縫填滿螢幕頂端空缺。
- 新增機型辨識 + 硬體挖孔融合偵測器 `DeviceCutoutDetector`：支援 Samsung / Google Pixel / Xiaomi / Redmi / POCO / OnePlus / OPPO / Realme / vivo / ASUS / Sony / Nothing / Honor / Huawei / Lenovo / Motorola 手機、摺疊機與平板挖孔資料庫，搭配 `DisplayCutout.cutoutPath` 精確對齊。
- 擴充單元測試至 27 項，並升級 Android 15 CI 模擬器煙霧測試涵蓋啟動與停止完整流程。

## v0.2.2

- 消除收合展開後的向左抖動：懸浮視窗固定 `MATCH_PARENT` 寬度並以 `CenteredSplitIslandLayout` 鎖定主膠囊中心，`popScale` 改僅綁定 `primary.id`，收合延遲改為 `560ms` 並略過重複 `updateViewLayout`。
- 展開卡片佔滿螢幕頂部寬度（左右各留 `8dp` 邊距、`38dp` 圓角、移除舊版窄版寬度上限）。
- 點擊通知預設直接開啟來源 App（新增 `tapNotificationOpensApp` 設定，長按通知展開預覽；補齊 Android 14–16 `MODE_BACKGROUND_ACTIVITY_START_ALLOWED` 並支援降級啟動）。
- 重塑「動態彩光」為純黑 OLED 核心搭配柔和 5 色旋轉 `sweepGradient` 細光邊（`AppleAmbientAuraBorder`），並移除中央生硬色塊。
- 1:1 還原 iOS 原生待機膠囊：`5.5dp` 緊緻呼吸綠點（`IosIndicatorDot`）搭配藍寶石鍍膜前鏡頭質感（`IosCameraLens`）。

## v0.2.1

- 修復授權懸浮窗後點擊「啟動動態島」立即閃退（`ViewTreeLifecycleOwner not found from IslandTouchContainer`）：補齊視窗根容器的 `Lifecycle` / `ViewModelStore` / `SavedStateRegistry` Owner 綁定，並在 `detach()` 先 `disposeComposition()` 再移除視圖。
- 強化 `IslandService`、`IslandAccessibilityService` 的 `performAttach()` / `DESTROYED` 保護、個別廣播註冊容錯，以及通知解析異常防護。
- 為液態凹橋、邊緣流光、圓形進度環加上 Canvas 尺寸防呆，並鉗制彈性動畫圓角與圓點寬度避免負值。
- 升級 Android 15 CI 模擬器煙霧測試：自動授權懸浮窗並點擊「啟動動態島」，驗證無 `FATAL EXCEPTION` 且 `IslandService` 穩定運作。

## v0.2.0

- 視覺全面重構：Apple 純黑 OLED / 動態彩光 / Aether 玻璃三大主題、iOS 彈簧/流體果凍物理曲線、API 31+ 柔焦轉場、液態凹橋雙活動分裂、6 柱彩色波形、邊緣 LED 流光與等寬數字（`tnum`）。
- 全 App 喚醒：預設所有 App 皆可喚醒動態島（含搜尋式黑名單 / 白名單），支援 `MessagingStyle`、`BigText`、`Inbox`、`BigPicture`、真實通知動作按鈕與內嵌 Direct Quick Reply 快速回覆。
- 持久顯示與待機中樞：新增常駐 Apple 膠囊待機模式、通知常駐保留、手電筒、快速 5 分倒數與最多 5 個最愛 App 快捷啟動。
- 完整 Live Activities 與系統事件：來電與通話秒數、內建/系統計時器（暫停/繼續/`+1 分`）、導航、錄音/錄影、下載進度環、外送持續動態、快充/無線充/低電量/充飽、藍牙耳機與靜音/震動/響鈴切換。
- dynamicSpot Pro 互動與控制台：點擊/長按互換、雙活動分裂氣泡、左右滑動切換或清除並同步清除系統通知列、點外部自動收合、自動對齊挖孔相機、選配無障礙鎖屏覆蓋與橫向自動隱藏；全新 4 分頁控制中心與即時互動沙盒。
- 補強 R8 Enum 混淆規則與 20 項單元測試（通知分類器、優先序/分裂解析器、主色萃取、時間格式）。

## v0.1.3

- 美化：收合膠囊更小更圓（約 36–40dp 高、全圓圓角、近黑底色），
  展開卡圓角 34dp、封面/歌名/進度條排版精緻化。
- 播放控制改獨立圓鈕（播放鍵青色強調），按下 ripple + 縮放回饋；
  計時器取消鍵改膠囊按鈕。
- 展開卡背景改歌曲封面放大模糊 + 深色遮罩。
- 懸浮窗高度收合 56dp / 展開 216dp；spring 動畫與固定視窗保留，不閃爍。
- App 內更新 release notes 支援 Markdown 渲染（標題/粗體/清單/連結）。
- 正式簽章：只用 GitHub Secrets keystore，移除 fallback 與密碼字面值，
  缺 secrets 時 Release 建置明確失敗。換簽章後舊版需先解除安裝。

## v0.1.2

- 動態島動畫回歸且不閃爍：懸浮窗改固定尺寸（寬 388dp、收合高 72dp /
  展開高 200dp），膠囊在固定視窗內用 animateContentSize spring 動畫
  展開/收合，視窗不每幀 resize。展開先放大視窗、收合等動畫完才縮小。
- 通知/充電/計時結束彈入 spring 彈跳，充電圖示呼吸脈動，
  內容切換淡入，波形播放/暫停平滑收放。

## v0.1.1

- 修復點膠囊展開後一直閃爍：移除 animateContentSize 尺寸動畫（與懸浮窗
  WRAP_CONTENT 互相打架、每幀 resize 視窗），展開/收合改即時切換。
- 懸浮窗改固定寬度（上限 388dp、螢幕較窄自動縮），展開卡不再超出螢幕、
  右緣不再被裁切，圓角完整顯示；平板橫向置中，旋轉自動重套位置。
- 波形動畫改 graphicsLayer scaleY，只重繪不重新 layout。
- 展開/收合點擊加 400ms 防抖；收合時媒體只有進度在變不再每秒推新狀態，
  同一首歌沿用封面 Bitmap，減少重組閃爍。
- 展開態通知改橫排顯示（原本直排）。

## v0.1.0

- 首個版本：頂部膠囊懸浮窗（Compose overlay 前景服務）。
- 音樂：MediaSession 封面 / 歌名 / 波形，展開播放控制與進度。
- 充電：插拔電彈出電量百分比。
- 通知：通知監聽彈出標題，點膠囊開啟來源 App。
- 計時器：1 / 5 / 10 / 15 / 30 分鐘倒數，結束震動提醒。
- 設定：權限引導、功能開關、膠囊大小 / 位置調整與預覽。
- 自動更新：GitHub Releases 檢查，SHA-256 + 簽章驗證，絕不靜默安裝。
- CI：單元測試、簽章 APK + SHA256SUMS、Android 15 模擬器冷啟動煙霧測試。
