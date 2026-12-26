# 01 — Onboarding, Quyền, Điều hướng Thích ứng & Màn hình Chính (`TC-NAV-001` .. `TC-NAV-036`)

> **Phạm vi tài liệu (Milestone M1 — Phase R1):**
> - **Cold start & Gate khởi động:** `MainActivity.kt` (`installSplashScreen()` `400L` ms gate, `SetupGateLoadingScreen`, deferred sync `1_800L` ms, pointer-blocking `LoadingOverlay` với `minimumDisplayDuration = 1500L`, `CrashReportDialog`).
> - **Onboarding (`SetupScreen.kt`):** Đủ 11 `SetupPage` steps theo đúng thứ tự trong `buildSetupPages(Build.VERSION.SDK_INT)`: `Welcome`, `MediaPermission`, `NotificationsPermission` (API 33+), `BackupRestore` (`BackupModuleSelectionDialog`), `DirectorySelection` (`FileExplorerDialog`), `ThemeSelection`, `LibraryLayout`, `NavBarLayout` (`NavBarCornerRadiusContent`), `AlarmsPermission` (API 31+), `BatteryOptimization`, `Finish`.
> - **Điều hướng Thích ứng (`MainActivity.kt`, `AppNavigation.kt`, `Transitions.kt`):** Floating/Full-Width Bottom Navigation Bar (`PlayerInternalNavigationBar.kt`), Tablet/Landscape `PixelPlayNavigationRail.kt` (`80.dp` ↔ `220.dp`), `AppSidebarDrawer.kt`, `NavBarCornerRadiusScreen.kt`, `DismissUndoBar.kt`, chuyển cảnh `topLevelFadeThrough*` vs `aospSharedAxis*`.
> - **Màn hình Chính & Khám phá:** `HomeScreen.kt` (`YourMixHeader`, `AlbumArtCollage`, `DailyMixSection`, `RecentlyPlayedSection`, `StatsOverviewCard`, `HomeGradientTopBar`, `recentlyPlayedSongs` `rememberSaveable`), `DailyMixScreen.kt`, `RecentlyPlayedScreen.kt`, `StatsScreen.kt`.
> - **App Shortcuts & Intent Contract:** `shortcuts.xml` (`shuffle_all`), `AppShortcutManager.kt` (`last_playlist`), `MainActivityIntentContract.kt` (`ACTION_SHUFFLE_ALL`, `ACTION_OPEN_PLAYLIST`, `ACTION_PLAY_SONG`, `ACTION_SHOW_PLAYER`).
>
> **Ghi chú xác minh từ mã nguồn (Source-Verified Scope Notes):**
> 1. **Không có bước chọn ngôn ngữ trong `SetupScreen.kt`:** `SetupPage` chỉ gồm 11 bước nêu trên; việc đổi ngôn ngữ thuộc `AppLocaleManager` / Settings chứ không xuất hiện trong luồng Onboarding.
> 2. **`AllFilesAccessDialog.kt` & `MANAGE_EXTERNAL_STORAGE`:** `AllFilesAccessDialog` hiện được import trong `MainActivity.kt` cùng `requestAllFilesAccessLauncher`, nhưng không có caller hiển thị trong UI tree vì `AndroidManifest.xml` đã gỡ `MANAGE_EXTERNAL_STORAGE` để tuân thủ Google Play (quyền ghi/xóa file dùng `MediaStore.createWriteRequest()` / `createDeleteRequest()`).
> 3. **`SetupRestoreDialog` vs `BackupModuleSelectionDialog`:** Ở bước `BackupRestore` trong `SetupScreen.kt`, UI hiện gọi shared dialog `BackupModuleSelectionDialog` (`BackupModuleSelectionDialog.kt`); `SetupRestoreDialog` là `@Composable` `private` trong `SetupScreen.kt` không được gọi trực tiếp.
> 4. **`AppSidebarDrawer.kt` trên Phone:** `MainActivity.kt` bọc `Scaffold` trong `AppSidebarDrawer` với `gesturesEnabled = false` và truyền `onOpenSidebar` xuống `HomeScreen.kt`, nhưng `HomeScreen.kt` hiện gắn nút Settings trên `HomeGradientTopBar` đi thẳng tới `Screen.Settings.route` và không gọi `onOpenSidebar()`. Vì vậy trên Phone, `AppSidebarDrawer` không có trigger mở từ `HomeScreen` (mục `Equalizer` mở từ `Settings` hoặc `PixelPlayNavigationRail` trên Tablet).

---

## Quy ước thực thi R2 (Tham chiếu cho nhóm PERF & Quay video)

- Mọi ca **`PERF`** bắt buộc chạy trên build **`benchmark` hoặc `release`** (`applicationId = "com.theveloper.pixelplay"`, bật R8 + Baseline Profile, `isDebuggable = false`), **không** đo trên bản `debug`.
- Trước mỗi lượt đo `PERF`, chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`; sau khi kết thúc thao tác, thu `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-NAV-NNN_gfxinfo.txt`.
- Với các ca có kiểm tra stall trên Main Thread, bật **Advanced Diagnostics** (`MainThreadStallMonitor`) và nhấn **Mark Lag Now** trong **Settings → Device capabilities**, sau đó xuất `DebugPerformanceReport_TC-NAV-NNN.json`.
- Quy ước đặt tên file bằng chứng 1:1 theo `TC-ID`: `TC-NAV-NNN.mp4`, `TC-NAV-NNN.perfetto-trace`, `TC-NAV-NNN_gfxinfo.txt`, `DebugPerformanceReport_TC-NAV-NNN.json`.

---

## 1. Cold Start, Splash Gate, Deferred Sync, LoadingOverlay & CrashReport

### TC-NAV-001: Cold Start qua Splash 400ms Gate cho người dùng đã hoàn tất Setup
- **Màn hình / Tính năng:** Khởi động nguội & Splash Gate — `MainActivity.kt` (`onCreate`, `installSplashScreen`, `MainAppContent`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị Android 12+ (API 31+) đã cài PixelPlayer, `initialSetupDone = true` trong DataStore, đã cấp đủ `READ_MEDIA_AUDIO` và `POST_NOTIFICATIONS` (hoặc `READ_EXTERNAL_STORAGE` trên API < 33).
  - Thư viện nhạc có >= 100 bài đã sync trước đó (`hasCompletedInitialSync == true`, `isLibraryEmpty == false`).
  - App đã bị force-stop hoàn toàn (`adb shell am force-stop com.theveloper.pixelplay`).
- **Các bước thực hiện:**
  1. Khởi chạy PixelPlayer từ Launcher hoặc `adb shell am start -W -n com.theveloper.pixelplay/.MainActivity`.
  2. Quan sát quá trình chuyển từ System Splash Screen sang nội dung chính.
  3. Xác nhận tab khởi đầu khớp `launchTabFlow` (`Home`, `Search` hoặc `Library`).
- **Kết quả kỳ vọng:**
  - `splashScreen.setKeepOnScreenCondition` giữ màn hình Splash đến khi `isSetupComplete != null && launchTab != null` (tối đa `400L` ms), không nháy qua `SetupGateLoadingScreen` (`"Preparing setup…"`).
  - `showSetupScreen` đánh giá `false` và hiển thị thẳng `MainAppContent` ở đúng `initialLaunchTab` đã cấu hình.
  - `LoadingOverlay` không xuất hiện vì `isLibraryEmpty == false` và `hasCompletedInitialSync == true`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay toàn màn hình từ lúc chạm icon Launcher đến khi `HomeScreen` dựng xong nội dung (`TC-NAV-001.mp4`).
  - **Đo đạc / Công cụ:** Kiểm tra `logcat` tag `MainActivity` / `ActivityTaskManager` (`Displayed com.theveloper.pixelplay/.MainActivity`) và dùng `Layout Inspector` xác nhận không còn `SetupGateLoadingScreen` trong tree.

### TC-NAV-002: Đo thời gian Cold Start & độ mượt giao diện trong giai đoạn Deferred Sync 1800ms
- **Màn hình / Tính năng:** Cold Start & Trì hoãn đồng bộ nền 1800ms — `MainActivity.kt` (`LaunchedEffect(showSetupScreen)` `delay(1_800L)`), `StartupBenchmarks.kt`
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Bắt buộc dùng bản build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`, R8 + Baseline Profile, `isDebuggable = false`).
  - Thiết bị tầm trung (ví dụ RAM 4 GB), đã hoàn tất Setup, thư viện >= 5.000 bài hát trong Room.
  - Thực hiện `adb shell am force-stop com.theveloper.pixelplay` và chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước mỗi lượt đo.
- **Các bước thực hiện:**
  1. Chạy Macrobenchmark `./gradlew :baselineprofile:connectedBenchmarkAndroidTest` (class `StartupBenchmarks`: `startupCompilationNone` và `startupCompilationBaselineProfiles`) hoặc khởi động app nguội từ Launcher.
  2. Ngay khi `HomeScreen` hiển thị (trong khoảng `0..1800ms` đầu trước khi `mainViewModel.startSync()` chạy và sau mốc `1800ms` khi `SyncWorker` bắt đầu), thực hiện cuộn dọc `HomeScreen` lên/xuống 2 nhịp.
  3. Mở **Settings → Device capabilities** (nếu kiểm tra thủ công với Advanced Diagnostics bật sẵn), bấm **Mark Lag Now** nếu thấy giật tại mốc ~1800ms.
- **Kết quả kỳ vọng:**
  - Với `CompilationMode.Partial` (Baseline Profile): `timeToInitialDisplayMs` P50 <= `650ms`, P95 <= `900ms` (trên thiết bị tầm trung 4 GB RAM).
  - Trong `0..1800ms` đầu, `HomeScreen` tải dữ liệu Room mượt mà không bị `SyncWorker` tranh chấp I/O; tại mốc `1800ms` khi `startSync()` kích hoạt, UI không bị drop frame vượt ngưỡng: `Janky frames < 3%`, P95 frame time <= `16.6ms` (60Hz) hoặc <= `8.3ms` (120Hz).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Profile HWUI rendering` (`On screen as bars`) và quay 5 giây đầu kể từ lúc tap mở app (`TC-NAV-002.mp4`).
  - **Đo đạc / Công cụ:** Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước đo, thu `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-NAV-002_gfxinfo.txt`, thu trace `Perfetto` (`TC-NAV-002.perfetto-trace`) chú ý thread `SyncWorker` tại `t ≈ 1800ms`, kèm output `StartupBenchmarks` và `DebugPerformanceReport_TC-NAV-002.json`.

### TC-NAV-003: `LoadingOverlay` hiển thị tối thiểu 1500ms và chặn toàn bộ tương tác chạm khi Sync lần đầu
- **Màn hình / Tính năng:** Lớp phủ đồng bộ thư viện lần đầu — `MainActivity.kt` (`LoadingOverlay`, `shouldPotentiallyShowLoading`, `minimumDisplayDuration = 1500L`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Người dùng vừa hoàn tất `SetupScreen` (`setSetupComplete()` gọi `syncManager.fullSync()`) với bộ nhớ có >= 500 file nhạc nhưng Room DB hiện còn trống (`isLibraryEmpty == true`, `hasCompletedInitialSync == false`).
- **Các bước thực hiện:**
  1. Ở trang `Finish` của `SetupScreen`, bấm nút FAB Check để hoàn tất Setup và chuyển sang `MainAppContent`.
  2. Khi `LoadingOverlay` xuất hiện sau debounce `300L` ms, thử chạm liên tục vào các vị trí phía sau overlay (vùng Bottom Navigation Bar `Home`/`Search`/`Library`, vùng `HomeScreen`).
  3. Quan sát `CircularWavyProgressIndicator`, `LinearWavyProgressIndicator`, chuỗi `R.string.loading_scanned_songs_progress` (`currentCount` / `totalCount`) cho đến khi sync xong.
- **Kết quả kỳ vọng:**
  - Nếu sync kéo dài > 300ms khi thư viện đang trống, `LoadingOverlay` hiện nền mờ `background.copy(alpha = 0.9f)` kèm `CircularWavyProgressIndicator` và `R.string.loading_preparing_library`.
  - Khi `syncProgress.hasProgress == true`, thanh `LinearWavyProgressIndicator` tăng mượt theo `animatedProgress` và hiển thị đúng bộ đếm `currentCount / totalCount`.
  - Toàn bộ thao tác chạm trong lúc overlay hiển thị bị tiêu thụ (`awaitPointerEvent().changes.forEach { it.consume() }`), **không** làm chuyển tab hay mở màn hình phía dưới.
  - `LoadingOverlay` giữ hiển thị tối thiểu `1500L` ms trước khi biến mất (không nháy tắt ngay trong < 0.5s).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps` để chứng minh các cú tap lên `BottomBar` bị chặn hoàn toàn khi `LoadingOverlay` đang hiện (`TC-NAV-003.mp4`).
  - **Đo đạc / Công cụ:** Theo dõi `logcat` tag `SyncWorker` / `MainActivity` và dùng đồng hồ bấm giờ trên khung hình video để kiểm tra thời lượng tối thiểu `>= 1500ms`.

### TC-NAV-004: Hiển thị và thao tác trên `CrashReportDialog` (Copy / Share / Dismiss)
- **Màn hình / Tính năng:** Hộp thoại báo lỗi phiên trước — `MainActivity.kt` (`CrashHandler`), `CrashReportDialog.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Phiên chạy trước ghi nhận file crash log hợp lệ qua `CrashHandler` (`CrashHandler.hasCrashLog() == true`) và không chạy ở chế độ `is_benchmark = true`.
- **Các bước thực hiện:**
  1. Khởi chạy `MainActivity` bình thường.
  2. Khi `CrashReportDialog` mở lên trên `Dispatchers.IO`, kiểm tra các trường thông tin: ngày xảy ra (`crashLog.formattedDate`), thông điệp lỗi (`crashLog.exceptionMessage`), preview stack trace (tối đa 500 ký tự).
  3. Nhấn nút **Copy** (`Icons.Outlined.ContentCopy`), kiểm tra clipboard hệ thống.
  4. Nhấn nút **Share** (`Icons.Outlined.Share`), kiểm tra Android Share Chooser mở với `text/plain`.
  5. Quay lại dialog, nhấn **Dismiss** (`R.string.common_dismiss`), sau đó force-stop và mở lại app.
- **Kết quả kỳ vọng:**
  - `CrashReportDialog` hiển thị đúng thông tin crash với card cuộn dọc (`verticalScroll`), không tràn dialog.
  - Nhấn **Copy** sao chép toàn bộ `crashLog.getFullLog()` vào Clipboard và hiện `Toast` `R.string.crash_report_toast_log_copied`.
  - Nhấn **Share** mở `Intent.createChooser` chứa `EXTRA_SUBJECT` và `EXTRA_TEXT` đầy đủ.
  - Nhấn **Dismiss** (hoặc chạm ra ngoài) gọi `CrashHandler.clearCrashLog()`; lần mở app tiếp theo dialog không xuất hiện lại.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay lại toàn bộ luồng mở app → Copy → Share chooser → Dismiss → relaunch app (`TC-NAV-004.mp4`).
  - **Đo đạc / Công cụ:** Kiểm tra `StrictMode` / `Perfetto` xác nhận `CrashHandler.getCrashLog()` chạy trên `Dispatchers.IO` không block Main Thread khi khởi động.

### TC-NAV-005: Cold Start khi DataStore trễ > 400ms (`SetupGateLoadingScreen`) và chuyển tiếp vào `SetupScreen`
- **Màn hình / Tính năng:** Fallback chờ DataStore & Animation chuyển vào Onboarding — `MainActivity.kt` (`SetupGateLoadingScreen`, `AnimatedContent` `"SetupTransition"`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị vừa cài app lần đầu (`initialSetupDone = false`) hoặc đã Clear App Data, thiết bị đang chịu tải I/O nền nặng khiến DataStore chưa emit trước ngưỡng timeout `400L` ms của Splash Screen.
- **Các bước thực hiện:**
  1. Mở app ngay sau khi clear data hoặc khi bộ nhớ đang bận.
  2. Quan sát màn hình trong giai đoạn `showSetupScreen == null` (`SetupGateLoadingScreen`) rồi chuyển sang `showSetupScreen == true` (`SetupScreen`).
  3. Trong khi `SetupGateLoadingScreen` đang hiển thị, thử nhấn nút Back hệ thống hoặc xoay màn hình.
- **Kết quả kỳ vọng:**
  - Nếu quá `400L` ms mà DataStore chưa xong, Splash thả quyền hiển thị `SetupGateLoadingScreen` với `CircularWavyProgressIndicator` căn giữa và text `R.string.loading_preparing_setup` (không treo màn hình trắng/đen).
  - Khi `isSetupComplete` emit `false`, `AnimatedContent("SetupTransition")` chuyển mượt (`fadeIn(400) togetherWith fadeOut(400)`) sang `SetupScreen` trang `Welcome` mà không nháy kép hai lần hay crash.
  - Xoay màn hình hoặc nhấn Back lúc chờ không gây `IllegalStateException` hay kẹt ở màn hình chờ.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay ở tốc độ 60fps để soi từng frame chuyển tiếp `Splash → SetupGateLoadingScreen → SetupScreen` (`TC-NAV-005.mp4`).
  - **Đo đạc / Công cụ:** `Layout Inspector` và `logcat` tag `MainActivity` kiểm tra không có recomposition loop trong `SetupGateLoadingScreen`.

---

## 2. `SetupScreen` (11 `SetupPage` Steps & Permission Gates)

### TC-NAV-006: Onboarding Bước 1–3 (`Welcome`, `MediaPermission`, `NotificationsPermission`) & Gate chặn tiến tiếp
- **Màn hình / Tính năng:** `SetupScreen` các bước 1–3 — `SetupScreen.kt` (`WelcomePage`, `MediaPermissionPage`, `NotificationsPermissionPage`, `SetupBottomBar`, `isPermissionGateSatisfied`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị Android 13+ (API 33+) cài mới hoàn toàn, chưa cấp `READ_MEDIA_AUDIO` và `POST_NOTIFICATIONS`.
- **Các bước thực hiện:**
  1. Ở bước `Welcome` (trang 0), kiểm tra hiển thị tiêu đề `ExpTitleTypography`, huy hiệu Beta, `SineWaveLine` chuyển động và text `R.string.setup_lets_go` ở `SetupBottomBar`. Nhấn FAB Next.
  2. Tại bước `MediaPermission` (`"1 / 10"` trên API 33+), khi chưa cấp quyền, thử nhấn FAB Next ở `SetupBottomBar` hoặc vuốt ngang `HorizontalPager`.
  3. Nhấn nút cấp quyền `R.string.setup_grant_media_permission` và chọn **Allow** trong hộp thoại hệ thống, sau đó nhấn FAB Next.
  4. Tại bước `NotificationsPermission` (`"2 / 10"` trên API 33+), thử nhấn FAB Next khi chưa cấp quyền, sau đó nhấn `R.string.setup_enable_notifications` và chọn **Allow**, rồi nhấn FAB Next.
  *(Ghi chú API 30–32: `buildSetupPages` bỏ qua `NotificationsPermission`, nên chỉ còn 10 trang `0..9` và yêu cầu `READ_EXTERNAL_STORAGE` ở bước `MediaPermission`).*
- **Kết quả kỳ vọng:**
  - `HorizontalPager` có `userScrollEnabled = false`, người dùng không thể vuốt ngang bỏ qua các bước quyền.
  - Khi chưa cấp quyền ở `MediaPermission` hoặc `NotificationsPermission`, nút FAB ở `SetupBottomBar` ở trạng thái disabled (`surfaceContainerHighest`), nhấn vào hiện `Toast` `R.string.setup_toast_grant_permission_first` và không sang trang tiếp.
  - Sau khi cấp quyền, nút trong `PermissionPageLayout` đổi sang icon `Icons.Rounded.Check` + `R.string.setup_permission_granted` (disabled), và FAB Next chuyển sang `primaryContainer` cho phép đi tiếp.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay đầy đủ thao tác vuốt ngang bị chặn, bấm FAB bị chặn khi thiếu quyền, và cấp quyền thành công qua từng bước 1–3 (`TC-NAV-006.mp4`).
  - **Đo đạc / Công cụ:** Kiểm tra `adb shell dumpsys package com.theveloper.pixelplay | Select-String permission` sau mỗi bước cấp quyền.

### TC-NAV-007: Onboarding Bước 4 (`BackupRestore`) — Chọn file `.pxpl` & khôi phục qua `BackupModuleSelectionDialog`
- **Màn hình / Tính năng:** `SetupScreen` bước 4 (`BackupRestore`) — `SetupScreen.kt` (`BackupRestorePage`), `BackupModuleSelectionDialog.kt`, `SetupViewModel.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đã đi qua bước 1–3 đến bước `BackupRestore` (`"3 / 10"` trên API 33+).
  - Trên bộ nhớ máy có sẵn 1 file backup `.pxpl` hợp lệ (chứa Playlists, Preferences, Playback History...) và 1 file không hợp lệ (ví dụ `.txt` đổi đuôi).
- **Các bước thực hiện:**
  1. Thử chọn file không hợp lệ qua nút `R.string.setup_import_backup` (`backupPickerLauncher.launch("*/*")`) để kiểm tra thông báo lỗi.
  2. Chọn lại file `.pxpl` hợp lệ. Quan sát card trạng thái `R.string.setup_checking_backup` (`LoadingIndicator`).
  3. Khi `BackupModuleSelectionDialog` mở lên, thử dùng nút **Select All** (`round_select_all_24`), **Deselect All** (`baseline_deselect_24`), bật/tắt từng `Switch` module, kiểm tra metadata (ngày tạo, app version, schema version, số entry).
  4. Bỏ chọn 1 module hoặc giữ tất cả, nhấn `ExtendedFloatingActionButton` (`R.string.settings_action_restore_selected`).
- **Kết quả kỳ vọng:**
  - File sai định dạng trả về `SetupEvent.Message` hiển thị `Toast` `R.string.settings_backup_invalid_format` và không mở dialog, nút Skip/Import hoạt động lại bình thường.
  - File `.pxpl` hợp lệ mở `BackupModuleSelectionDialog` đầy đủ danh sách module; trong lúc `isRestoringBackup == true`, tiến trình hiển thị `BackupTransferProgressUpdate` và vô hiệu hóa Skip.
  - Khi hoàn tất `SetupEvent.RestoreCompleted`, app tự điều hướng thẳng tới `BatteryOptimization` (nếu chưa tắt tối ưu pin) hoặc `Finish` (nếu đã tắt), và các dữ liệu/setting đã chọn (theme, playlists, v.v.) được áp dụng ngay.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay quá trình chọn file sai định dạng → chọn file `.pxpl` đúng → toggle module trong `BackupModuleSelectionDialog` → Restore xong tự nhảy bước (`TC-NAV-007.mp4`).
  - **Đo đạc / Công cụ:** Theo dõi `logcat` tag `BackupManager` / `SetupViewModel` và kiểm tra dữ liệu trong Room/DataStore sau restore.

### TC-NAV-008: Onboarding Bước 5 (`DirectorySelection`) — Loại trừ thư mục nhạc qua `FileExplorerDialog`
- **Màn hình / Tính năng:** `SetupScreen` bước 5 (`DirectorySelection`) — `SetupScreen.kt` (`DirectorySelectionPage`), `FileExplorerBottomSheet.kt` (`FileExplorerDialog`), `SetupViewModel.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đã cấp quyền Media và đang ở trang `DirectorySelection` (`"4 / 10"`). Thiết bị có ít nhất 2 thư mục chứa audio (hoặc thêm thẻ nhớ ngoài / dual storage nếu có).
- **Các bước thực hiện:**
  1. Nhấn nút `R.string.setup_choose_folders_ignore` để mở `FileExplorerDialog`.
  2. Chuyển đổi giữa các bộ nhớ trong tab Storage (nếu có > 1 storage), điều hướng vào thư mục con, nhấn icon Back/Up hoặc Home (`onNavigateHome`), nhấn Refresh (`onRefresh`).
  3. Tích/bỏ tích checkbox loại trừ một thư mục (ví dụ `Alarms` hoặc `Recordings`).
  4. Nhấn nút **Done** (`onDone`) để đóng `FileExplorerDialog`, sau đó bấm nút Next (hoặc **Skip for now** nếu kiểm tra nhánh bỏ qua).
- **Kết quả kỳ vọng:**
  - `FileExplorerDialog` mở mượt toàn màn hình với animation trượt dọc + fade (`220ms`), hiển thị danh sách thư mục mà không treo trạng thái loading vĩnh viễn (`isExplorerReady` / `isCurrentDirectoryResolved`).
  - Thao tác `onToggleAllowed` cập nhật ngay trạng thái checkbox của thư mục.
  - Khi bấm **Done**, `applyPendingDirectoryRuleChanges()` lưu `blockedDirectoriesFlow` vào DataStore và gọi `syncManager.forceRefresh()`. Thư mục đã loại trừ sẽ không xuất hiện bài hát sau khi sync xong.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác mở `FileExplorerDialog`, đi sâu vào 2–3 cấp thư mục, tích loại trừ thư mục và bấm Done (`TC-NAV-008.mp4`).
  - **Đo đạc / Công cụ:** `logcat` tag `FileExplorer` / `SyncManager` kiểm tra `blockedDirectories` được ghi chính xác vào DataStore.

### TC-NAV-009: Onboarding Bước 6–7 (`ThemeSelection` & `LibraryLayout`) — Chọn Theme và Chế độ Tab Thư viện
- **Màn hình / Tính năng:** `SetupScreen` bước 6–7 — `SetupScreen.kt` (`ThemeSelectionPage`, `LibraryLayoutPage`, `LibraryHeaderPreview`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang ở bước `ThemeSelection` (`"5 / 10"`). Theme hệ thống đang ở chế độ bất kỳ (Light hoặc Dark).
- **Các bước thực hiện:**
  1. Tại `ThemeSelectionPage`, lần lượt chọn cả 3 card: `Dark` (`AppThemeMode.DARK`, có badge `Recommended`), `Light` (`AppThemeMode.LIGHT`), và `Follow System` (`AppThemeMode.FOLLOW_SYSTEM`). Quan sát theme toàn màn hình Setup thay đổi theo thời gian thực.
  2. Chọn lại chế độ mong muốn rồi nhấn FAB Next sang `LibraryLayoutPage` (`"6 / 10"`).
  3. Tại `LibraryLayoutPage`, chạm vào Card hoặc `Switch` `R.string.setup_compact_mode` để bật/tắt giữa `tab_row` (Standard Tabs: Songs, Albums, Artists) và `compact_pill` (`LibraryNavigationPillSetupShow`).
  4. Nhấn FAB Next sang bước 8.
- **Kết quả kỳ vọng:**
  - Chọn card trên `ThemeSelectionPage` đổi ngay `PixelPlayTheme(darkTheme = useDarkTheme)` trong `MainActivity`, cập nhật check icon tròn trên card đang chọn.
  - Bật/tắt `Switch` trên `LibraryLayoutPage` kích hoạt `AnimatedContent("HeaderPreviewAnim")` chuyển mượt giữa preview dạng Pill thu gọn và dạng Tab Row truyền thống; giá trị `libraryNavigationMode` được lưu bền vững vào `UserPreferencesRepository` và phản ánh đúng khi vào `LibraryScreen` sau này.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay quá trình đổi Dark/Light/Follow System ngay trên `SetupScreen` và toggle `LibraryHeaderPreview` (`TC-NAV-009.mp4`).
  - **Đo đạc / Công cụ:** `Layout Inspector` xác nhận `LibraryLayoutPage` không bị cắt chữ ở `LibraryHeaderPreview` trên màn hình hẹp.

### TC-NAV-010: Onboarding Bước 8 (`NavBarLayout`) — Kiểu Bottom Bar & Overlay `NavBarCornerRadiusContent`
- **Màn hình / Tính năng:** `SetupScreen` bước 8 — `SetupScreen.kt` (`NavBarLayoutPage`, `NavBarPreview`), `NavBarCornerRadiusScreen.kt` (`NavBarCornerRadiusContent`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang ở bước `NavBarLayout` (`"7 / 10"`).
- **Các bước thực hiện:**
  1. Bật/tắt `Switch` `R.string.setup_navbar_default_style` để chuyển qua lại giữa `default` (Floating Pill) và `full_width` (Full Width) và quan sát `NavBarPreview`.
  2. Nhấn nút `R.string.setup_customize_corner_radius` (`FilledTonalButton`) để mở overlay `NavBarCornerRadiusContent`.
  3. Trong overlay, kéo `Slider` thay đổi bán kính bo góc từ mức thấp nhất lên cao nhất (`MIN_NAV_BAR_CORNER_RADIUS..MAX_NAV_BAR_CORNER_RADIUS`), kiểm tra live preview bên dưới và nút **Reset** xuất hiện khi giá trị khác `DEFAULT_NAV_BAR_CORNER_RADIUS`.
  4. Nhấn **Reset**, sau đó kéo lại một giá trị tùy chọn (ví dụ `20 dp`) rồi nhấn **Done** (`Icons.Rounded.Check`).
- **Kết quả kỳ vọng:**
  - `NavBarPreview` phản ánh chính xác dạng bo góc Floating Pill vs Full Width (cạnh dưới `0.dp` khi `isFullWidth == true`).
  - Overlay `NavBarCornerRadiusContent` trượt từ dưới lên (`slideInVertically + fadeIn`); live preview ở đáy overlay cập nhật theo `sliderValue` và rung haptic nhẹ mỗi khi qua nấc số nguyên (`TextHandleMove`).
  - Nhấn **Done** gọi `setupViewModel.setNavBarCornerRadius(...)`, đóng overlay và lưu đúng giá trị mới để áp dụng cho `MainActivity` sau khi hoàn tất Setup.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay thao tác toggle `default`/`full_width`, mở overlay kéo slider, nhấn Reset, rồi bấm Done (`TC-NAV-010.mp4`).
  - **Đo đạc / Công cụ:** Kiểm tra giá trị `navBarStyle` và `navBarCornerRadius` áp dụng đúng khi vào `MainAppContent`.

### TC-NAV-011: Onboarding Bước 9–11 (`AlarmsPermission`, `BatteryOptimization`, `Finish`) & Hoàn tất Setup
- **Màn hình / Tính năng:** `SetupScreen` bước 9–11 — `SetupScreen.kt` (`AlarmsPermissionPage`, `BatteryOptimizationPage`, `FinishPage`, `onFinishClicked`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị Android 12+ (API 31+, nên có đủ `AlarmsPermission` bước `"8 / 10"`, `BatteryOptimization` bước `"9 / 10"`, `Finish` bước `"10 / 10"`).
- **Các bước thực hiện:**
  1. Tại `AlarmsPermissionPage`, nhấn `R.string.setup_grant_permission_generic` để mở màn hình hệ thống `ACTION_REQUEST_SCHEDULE_EXACT_ALARM`, bật quyền rồi quay lại (hoặc kiểm tra nút `Skip for now` nếu không cấp).
  2. Tại `BatteryOptimizationPage`, nhấn `R.string.setup_disable_battery_optimization` (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`), chọn Allow rồi quay lại (hoặc kiểm tra `Skip for now`).
  3. Tại `FinishPage`, kiểm tra `PermissionIconCollage` và nút FAB có icon `Icons.Rounded.Check`. Nhấn nút FAB Check để kết thúc Setup.
- **Kết quả kỳ vọng:**
  - Sau khi cấp quyền Exact Alarm / Ignore Battery Optimization và quay lại app, nút trang đổi sang `Permission Granted` và ẩn nút `Skip for now`.
  - Tại `FinishPage`, nhấn FAB Check thỏa mãn `allRequiredPermissionsGrantedNow(context)` → gọi `setupViewModel.setSetupComplete()` (`initialSetupDone = true` + `syncManager.fullSync()`), đồng thời `MainActivity` chạy transition `"SetupTransition"` (`scaleIn(0.95f) + fadeIn` cùng `slideOutHorizontally` của Setup) sang `MainAppContent`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay luồng qua bước 9 → 10 → 11 và transition từ `SetupScreen` vào `HomeScreen` (`TC-NAV-011.mp4`).
  - **Đo đạc / Công cụ:** Kiểm tra `logcat` tag `SyncManager` xác nhận `fullSync()` được enqueue sau khi `setSetupComplete()` chạy.

### TC-NAV-012: Hiệu năng Morph hình dạng & xoay 360° của `SetupBottomBar` FAB qua 11 bước
- **Màn hình / Tính năng:** Animation nút điều hướng Onboarding — `SetupScreen.kt` (`SetupBottomBar`, `AbsoluteSmoothCornerShape`, `animateFloatAsState` `600ms`/`900ms`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Bắt buộc chạy trên build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`), đã Clear Data để mở `SetupScreen` (cấp sẵn quyền Media/Notification để bấm Next liên tục).
  - Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước khi bấm Next.
- **Các bước thực hiện:**
  1. Từ bước `Welcome` (trang 0), nhấn liên tiếp nút FAB Next ở `SetupBottomBar` (nhịp ~0.8s/lần) đi qua các trang `Welcome` → `Media` → `Notifications` → `Backup` → `Directory` → `Theme` → `LibraryLayout` → `NavBarLayout` → `Alarms` → `Battery` → `Finish`.
  2. Lặp lại thao tác lùi bằng Back hệ thống 3 bước để kiểm tra chuyển động đảo chiều của `StepTextAnimation`, `animatedRotation` (`-360°`) và morph hình dạng `50% ↔ 26% ↔ Leaf (18%,50%)`.
- **Kết quả kỳ vọng:**
  - Morph giữa hình tròn (`50f`), squircle (`26f`) và hình lá (`18f, 50f`) bằng `AbsoluteSmoothCornerShape(smoothnessAsPercent = 60)` không xảy ra giật góc, không bị méo icon mũi tên bên trong (counter-rotate `-animatedRotation`).
  - FPS duy trì >= `58fps` (60Hz) / `115fps` (120Hz), P95 frame time <= `16.6ms` / `8.3ms`, janky frames < `2%`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Profile HWUI rendering` (`On screen as bars`) và quay cận cảnh phần đáy màn hình `SetupBottomBar` (`TC-NAV-012.mp4`).
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-NAV-012_gfxinfo.txt`, `Perfetto` (`TC-NAV-012.perfetto-trace`).

### TC-NAV-013: Thu hồi quyền `READ_MEDIA_AUDIO` hoặc `POST_NOTIFICATIONS` trong Cài đặt hệ thống khi app đã Setup xong
- **Màn hình / Tính năng:** Permission Gate động trong `MainActivity` — `MainActivity.kt` (`permissionState`, `permissionsValid`, `showSetupScreen`), `SetupScreen.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - App đã hoàn tất Setup (`initialSetupDone = true`), đang mở ở `HomeScreen` hoặc `LibraryScreen` (và có thể đang phát nhạc).
- **Các bước thực hiện:**
  1. Đưa app vào nền hoặc mở **App Info → Permissions** của PixelPlayer trong Cài đặt Android.
  2. Thu hồi quyền **Music and audio** (`READ_MEDIA_AUDIO` hoặc `READ_EXTERNAL_STORAGE` trên API < 33).
  3. Quay lại PixelPlayer (qua Recents hoặc Launcher).
  4. Kiểm tra lại tương tự với kịch bản thu hồi riêng **Notifications** (`POST_NOTIFICATIONS` trên API 33+).
- **Kết quả kỳ vọng:**
  - Khi quay lại `MainActivity`, `permissionState.allPermissionsGranted` chuyển `false` → `showSetupScreen` chuyển `true`, điều hướng về `SetupScreen` (không crash `SecurityException` khi `HomeScreen`/`LibraryScreen` đọc MediaStore).
  - Nếu người dùng cấp lại quyền trong `SetupScreen` và bấm Next đến `Finish`, nút Finish được kích hoạt trở lại (`allRequiredPermissionsGrantedNow(context) == true`) và quay về `MainAppContent` nguyên vẹn dữ liệu thư viện.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay chia màn hình hoặc liên tục: mở App Info thu hồi quyền → chuyển về PixelPlayer → cấp lại quyền (`TC-NAV-013.mp4`).
  - **Đo đạc / Công cụ:** Kiểm tra `logcat` xác nhận không có `SecurityException` hay `UncaughtException`.

### TC-NAV-014: Xung đột Back hệ thống trên `SetupScreen`, trong `NavBarCornerRadiusContent` overlay và khi đang Restore backup
- **Màn hình / Tính năng:** Xử lý `BackHandler` & khóa Back khi đang Restore — `SetupScreen.kt` (`BackHandler`, `showCornerRadiusOverlay`), `BackupModuleSelectionDialog.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang ở trong `SetupScreen` (từ bước 1 trở đi, ví dụ bước 8 `NavBarLayout` và bước 4 `BackupRestore`).
- **Các bước thực hiện:**
  1. Tại bước 8 (`NavBarLayout`), mở overlay `NavBarCornerRadiusContent`, kéo slider rồi thực hiện cử chỉ Back hệ thống (vuốt cạnh màn hình).
  2. Sau khi overlay đóng, tiếp tục nhấn Back ở bước 8 để lùi về bước 7; nhấn Back liên tiếp cho đến bước 0 (`Welcome`), sau đó nhấn Back thêm 1 lần nữa tại bước 0.
  3. Tiến tới bước 4 (`BackupRestore`), chọn file `.pxpl` lớn (có nhiều playlist/lịch sử), bấm Restore trong `BackupModuleSelectionDialog` và thử nhấn Back hoặc chạm vùng ngoài khi `inProgress == true`.
- **Kết quả kỳ vọng:**
  - Khi `showCornerRadiusOverlay == true`, `BackHandler` nội bộ đóng overlay chứ **không** làm lùi trang `HorizontalPager` bên dưới.
  - Ở bước 0 (`pagerState.currentPage == 0`), nhấn Back không crash hoặc đóng mất app bất thường ngoài dự kiến (hoặc giữ nguyên bước 0 theo `BackHandler` `if (pagerState.currentPage > 0)`).
  - Trong `BackupModuleSelectionDialog` khi `inProgress == true`, các nút Select All / Deselect All bị vô hiệu hóa (`enabled = !inProgress`) và `BackupRestorePage` khóa nút Skip (`enabled = !uiState.isRestoringBackup`), không gây hỏng DB do hủy giữa chừng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay rõ cử chỉ vuốt Back cạnh màn hình trong overlay và trong dialog restore (`TC-NAV-014.mp4`).
  - **Đo đạc / Công cụ:** `logcat` tag `SetupViewModel` / `BackupManager` kiểm tra không có `CancellationException` bất thường làm corrupt state.

### TC-NAV-015: Cập nhật trạng thái quyền qua `ON_RESUME` ở `AlarmsPermissionPage` & `BatteryOptimizationPage` (Cấp hoặc Từ chối từ System Settings)
- **Màn hình / Tính năng:** Lifecycle Observer `ON_RESUME` — `SetupScreen.kt` (`DisposableEffect(lifecycleOwner)`, `AlarmsPermissionPage`, `BatteryOptimizationPage`, `SetupViewModel.checkPermissions`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị API 31+, đang ở bước `AlarmsPermission` hoặc `BatteryOptimization` trong `SetupScreen`.
- **Các bước thực hiện:**
  1. Trên `AlarmsPermissionPage`, bấm cấp quyền để mở System Settings (`ACTION_REQUEST_SCHEDULE_EXACT_ALARM`).
  2. Lần 1: **Không bật** quyền mà nhấn Back quay lại app → quan sát UI.
  3. Lần 2: Bấm lại nút cấp quyền, **bật** quyền rồi nhấn Back quay lại app → quan sát UI.
  4. Thực hiện tương tự trên `BatteryOptimizationPage` với hộp thoại/cài đặt `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (từ chối rồi cấp lại), đồng thời thử xoay màn hình ngay sau khi quay về.
- **Kết quả kỳ vọng:**
  - Lần 1 (từ chối): khi quay lại `ON_RESUME`, nút cấp quyền vẫn giữ nguyên trạng thái cho phép bấm lại và nút `Skip for now` vẫn hiển thị.
  - Lần 2 (đã cấp): ngay khi `ON_RESUME` chạy, không cần thoát/mở lại trang, nút lập tức chuyển sang `Permission Granted` (`buttonEnabled = false`) và nút `Skip for now` biến mất.
  - Xoay màn hình không làm reset nhầm trạng thái quyền vừa nhận.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay luồng chuyển qua System Settings (từ chối → quay lại → cấp → quay lại) trên `TC-NAV-015.mp4`.
  - **Đo đạc / Công cụ:** `Layout Inspector` xác nhận `uiState.alarmsPermissionGranted` và `isIgnoringBatteryOptimizations` đồng bộ tức thì sau `ON_RESUME`.

---

## 3. Adaptive Navigation Shell (`MainActivity`, Bottom Bar, Navigation Rail, Drawer, `NavBarCornerRadius`, `DismissUndoBar`, `Transitions`)

### TC-NAV-016: Điều hướng Bottom Navigation Bar (`Home`, `Search`, `Library`), Double-tap `Search` & Ẩn Bar trên Sub-route
- **Màn hình / Tính năng:** Floating / Full-Width Bottom Navigation Bar — `MainActivity.kt` (`MainUI`, `routesWithHiddenNavigationBar`), `PlayerInternalNavigationBar.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị Phone chế độ Portrait (`widthTier == COMPACT`, `< 600dp`), `useNavigationRail == false`.
- **Các bước thực hiện:**
  1. Từ `Screen.Home`, nhấn tab `Search` trên `PlayerInternalNavigationBar` rồi nhấn lại `Library` và `Home`.
  2. Nhấn đúp nhanh (`<= 350ms`) vào tab `Search` khi đang ở `Home` (hoặc khi đã ở `Search`).
  3. Tại `SearchScreen`, kích hoạt ô tìm kiếm (`isSearchBarActive = true`) rồi hủy kích hoạt (`false`).
  4. Từ `HomeScreen`, bấm vào `DailyMixSection` để đi tới `Screen.DailyMixScreen` (một route thuộc `routesWithHiddenNavigationBar`).
- **Kết quả kỳ vọng:**
  - Chuyển giữa `Home`, `Search`, `Library` giữ nguyên trạng thái scroll/tab của từng root route (`navigateToTopLevelSafely`), icon và `secondaryContainer` indicator cập nhật chính xác.
  - Nhấn đúp icon `Search` kích hoạt `onSearchNavIconDoubleTapped()` mở/focus thanh tìm kiếm trong `SearchScreen` (sau delay `160L` ms nếu chuyển từ tab khác).
  - Khi `isSearchBarActive == true` hoặc đi vào `DailyMixScreen`, thanh `PlayerInternalNavigationBar` trượt xuống ẩn mượt bằng `translationY` trong `graphicsLayer` và gắn `hideFromAccessibility()` (`navigationEnabled = false`) để không bấm nhầm.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay thao tác chuyển 3 tab, double-tap `Search`, mở bàn phím search và vào sub-route (`TC-NAV-016.mp4`).
  - **Đo đạc / Công cụ:** `Layout Inspector` xác nhận `clearAndSetSemantics { hideFromAccessibility() }` được áp dụng khi bar bị ẩn/che bởi player.

### TC-NAV-017: Tablet/Landscape `PixelPlayNavigationRail` — 5 Root Destinations & Mở rộng/Thu gọn (`80dp ↔ 220dp`)
> **Đã đổi (đã thử ở `TC-NEW-014`):** thanh bên trái không còn nút kéo ra, luôn rộng `80.dp`. Bỏ qua bước 4 và các kết quả về chế độ `220.dp`; cũng không còn đường chia giữa các mục.
- **Màn hình / Tính năng:** Thanh điều hướng bên Tablet — `MainActivity.kt` (`MainUI`), `PixelPlayNavigationRail.kt`, `AdaptiveLayout.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Tablet hoặc màn hình Landscape rộng (`widthTier >= MEDIUM`, tức `widthDp >= 600`; để kiểm tra nút toggle mở rộng Wide Rail cần `hostWidthTier >= LARGE`, tức `widthDp >= 1200`, ví dụ Tab S10 Ultra landscape hoặc cửa sổ DeX/Emulator >= 1200dp).
- **Các bước thực hiện:**
  1. Xác nhận Bottom Bar biến mất và `PixelPlayNavigationRail` xuất hiện bên cạnh trái với 3 mục chính (`Home`, `Search`, `Library`) + đường chia + 2 mục tiện ích (`Equalizer`, `Settings`).
  2. Chạm lần lượt cả 5 đích (`Home` → `Search` → `Library` → `Equalizer` → `Settings`), xác nhận highlight `secondaryContainer` chuyển đúng theo `resolveSelectedRailDestination`.
  3. Từ `Library`, mở 1 `AlbumDetail`, sau đó chạm lại icon `Library` trên Rail.
  4. Trên màn hình `LARGE` (`>= 1200dp`), chạm nút `Icons.Rounded.Menu` (`R.string.nav_rail_expand`) để mở rộng Rail lên `220.dp` (`NavigationRailExpandedWidth`), sau đó chạm `Icons.AutoMirrored.Rounded.MenuOpen` để thu gọn về `80.dp` (`NavigationRailCollapsedWidth`).
- **Kết quả kỳ vọng:**
  - Trên `MEDIUM`/`EXPANDED` (`600..1199dp`), nút expand bị ẩn (`supportsExpandableWideRail == false`), Rail cố định `80.dp`. Trên `EXTRA_LARGE` (`>= 1600dp`), Rail mặc định mở rộng (`startWithExpandedWideRail == true`).
  - Khi đang ở `AlbumDetail` và bấm `Library` trên Rail, Rail pop sạch về `Screen.Library` (`popBackStackSafely(targetRoute, inclusive = false)`).
  - Khi mở rộng lên `220.dp`, chữ `app_name` và nhãn từng mục hiện mượt cạnh icon (`Row` chiều cao `52.dp`, `CircleShape`), không bị mất/cắt chữ thô.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay trên Tablet Landscape hoặc Emulator >= 1200dp từ lúc chuyển 5 root destination đến lúc toggle expand/collapse (`TC-NAV-017.mp4`).
  - **Đo đạc / Công cụ:** `Layout Inspector` đo chính xác width của Rail (`80.dp` vs `220.dp`) và kiểm tra `supportsExpandToggle`.

### TC-NAV-018: Xác minh hành vi `AppSidebarDrawer` & Điều hướng `Settings` / `Equalizer` trên Phone (`COMPACT`)
- **Màn hình / Tính năng:** Root Drawer Wrapper & Điều hướng tiện ích trên Phone — `MainActivity.kt` (`AppSidebarDrawer`), `AppSidebarDrawer.kt`, `HomeScreen.kt` (`HomeGradientTopBar`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị Phone (`widthTier == COMPACT`, `useNavigationRail == false`), đang ở `Screen.Home`.
- **Các bước thực hiện:**
  1. Thử vuốt từ cạnh trái màn hình `HomeScreen` sang phải để kiểm tra `ModalNavigationDrawer(gesturesEnabled = false)`.
  2. Kiểm tra `HomeGradientTopBar` ở góc trên bên phải: nhấn icon bánh răng Settings (`R.drawable.rounded_settings_24`).
  3. Từ `Screen.Settings`, điều hướng sang mục **Equalizer** (`Screen.Equalizer.route`), sau đó nhấn Back hệ thống 2 lần.
  *(Lưu ý theo mã nguồn: `HomeScreen.kt` không gọi `onOpenSidebar()`, nên `AppSidebarDrawer` với 3 mục `DrawerDestination.Home/Equalizer/Settings` hiện không có nút mở trực tiếp trên UI Phone).*
- **Kết quả kỳ vọng:**
  - Vuốt cạnh trái trên `HomeScreen` **không** kéo mở `AppSidebarDrawer` ngoài ý muốn (`gesturesEnabled = false`), tránh xung đột với cử chỉ Predictive Back của Android.
  - Nhấn nút Settings trên `HomeGradientTopBar` mở `Screen.Settings` (ẩn Bottom Navigation Bar theo `routesWithHiddenNavigationBar`).
  - Back từ `Equalizer` → `Settings` → `Home` trở về đúng trạng thái `HomeScreen` cũ, không bị xếp chồng trùng lặp các instance `Home`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay thao tác vuốt cạnh trái trên `HomeScreen` và đi `Home → Settings → Equalizer → Back → Back` (`TC-NAV-018.mp4`).
  - **Đo đạc / Công cụ:** `Layout Inspector` xác nhận `ModalNavigationDrawer` có `gesturesEnabled = false` và backstack không tạo 2 entry `Screen.Home`.

### TC-NAV-019: `NavBarCornerRadiusScreen` — Tùy chỉnh bo góc Bottom Bar, Reset & Ẩn MiniPlayer
- **Màn hình / Tính năng:** Tùy chỉnh bo góc thanh điều hướng — `NavBarCornerRadiusScreen.kt` (`Screen.NavBarCrRad`), `MainActivity.kt` (`routesWithHiddenMiniPlayer`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang phát 1 bài hát (MiniPlayer đang hiển thị ở đáy màn hình).
  - Vào **Settings → Appearance → Navigation bar corner radius** (hoặc nút tương ứng trong `SettingsCategoryScreen(APPEARANCE)`).
- **Các bước thực hiện:**
  1. Quan sát khi mở `Screen.NavBarCrRad`: kiểm tra trạng thái MiniPlayer và Bottom Navigation Bar.
  2. Kéo `Slider` bo góc qua nhiều nấc (ví dụ `0dp` → `16dp` → `28dp` → `MAX_NAV_BAR_CORNER_RADIUS`), quan sát live preview phía dưới thay đổi hình dạng (`AbsoluteSmoothCornerShape` / `RoundedCornerShape` tùy `useSmoothCorners`).
  3. Kiểm tra nút **Reset** (`Icons.Rounded.Refresh`) xuất hiện khi giá trị khác `DEFAULT_NAV_BAR_CORNER_RADIUS`; nhấn **Reset**.
  4. Kéo slider tới một giá trị khác mặc định (ví dụ `8dp`), nhấn nút **Done** (`R.string.common_done`) và quay về `Screen.Home`.
  5. Kiểm tra thêm trường hợp bấm nút **Back** (`R.drawable.rounded_arrow_back_24`) thay vì **Done** sau khi kéo slider.
- **Kết quả kỳ vọng:**
  - Khi ở `Screen.NavBarCrRad`, `MiniPlayer` bị ẩn hoàn toàn (`routesWithHiddenMiniPlayer`) để nhường chỗ cho bản xem trước trực tiếp của Bottom Bar.
  - Nhấn **Reset** đưa slider và preview về `DEFAULT_NAV_BAR_CORNER_RADIUS` kèm haptic `LongPress`, và nút Reset tự ẩn đi.
  - Nhấn **Done** lưu giá trị mới vào Settings và Bottom Bar thật ngoài `HomeScreen` cập nhật bo góc khớp preview; nhấn **Back** không lưu thay đổi chưa xác nhận.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay cảnh MiniPlayer ẩn đi khi vào `NavBarCornerRadiusScreen`, kéo slider, bấm Reset, bấm Done và kiểm tra góc Bottom Bar tại `HomeScreen` (`TC-NAV-019.mp4`).
  - **Đo đạc / Công cụ:** `Layout Inspector` kiểm tra `NavBarCornerRadius` dp của `Surface` Bottom Bar tại `MainActivity`.

### TC-NAV-020: `DismissUndoBar` — Thanh đếm ngược hoàn tác khi dismiss danh sách phát
- **Màn hình / Tính năng:** Thanh hoàn tác dismiss playlist/MiniPlayer — `MainActivity.kt` (`dismissUndoBarSlice`), `DismissUndoBar.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang có nhạc trong queue (`MiniPlayer` hiển thị ở đáy màn hình trên `Screen.Home`), bật tùy chọn cho phép vuốt đóng MiniPlayer (hoặc thực hiện hành động kích hoạt `showDismissUndoBar = true`).
- **Các bước thực hiện:**
  1. Vuốt/dismiss MiniPlayer để kích hoạt `DismissUndoBar` (`R.string.playlist_dismissed_message`).
  2. Quan sát vị trí của `DismissUndoBar` so với `BottomBar` / `NavigationRail` và thanh tiến trình `Animatable(1f -> 0f)` chạy trong `durationMillis` (`4000L` ms).
  3. Lần 1: Nhấn nút **Undo** (`R.string.common_undo`) trước khi thanh tiến trình chạy hết.
  4. Lần 2: Kích hoạt lại rồi nhấn nút **Close** (`Icons.Rounded.Close`).
  5. Lần 3: Kích hoạt lại và chờ hết `4000L` ms không bấm gì.
- **Kết quả kỳ vọng:**
  - `DismissUndoBar` trồi lên ở đáy màn hình (`slideInVertically + fadeIn`), nằm phía trên `navBarOccupiedHeight + MiniPlayerBottomSpacer` không đè lên Bottom Navigation Bar.
  - Thanh màu nền `primary.copy(alpha = 0.22f)` co đều từ 100% về 0% theo `LinearEasing`.
  - Lần 1: Bấm **Undo** khôi phục ngay queue và `MiniPlayer`, đồng thời ẩn `DismissUndoBar`.
  - Lần 2 & 3: Bấm **Close** ẩn ngay lập tức; chờ hết `durationMillis` tự động ẩn `DismissUndoBar` bằng `slideOutVertically + fadeOut`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay cả 3 kịch bản (Undo, Close, Timeout) trong 1 hoặc 3 clip ngắn (`TC-NAV-020.mp4`).
  - **Đo đạc / Công cụ:** Kiểm tra độ trễ khôi phục MiniPlayer và xác nhận không bị kẹt hiển thị sau `4000L` ms.

### TC-NAV-021: Xác minh hiệu năng & chuẩn chuyển cảnh M3 (`topLevelFadeThrough*` vs `aospSharedAxis*`)
- **Màn hình / Tính năng:** Hệ thống Transition NavHost — `Transitions.kt`, `AppNavigation.kt`
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`), thư viện có >= 2.000 bài hát, `DailyMixSection` và `StatsOverviewCard` có dữ liệu.
  - Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước mỗi lượt chuyển cảnh.
- **Các bước thực hiện:**
  1. Chuyển đổi nhanh qua lại giữa 3 top-level route (`Home` → `Search` → `Library` → `Home`) 5 lần.
  2. Từ `Home`, nhấn vào `StatsOverviewCard` để push `Screen.Stats` (sử dụng `aospSharedAxisEnter/Exit`), sau đó thực hiện Predictive Back hoặc Back để pop (`aospSharedAxisPopEnter/PopExit`), lặp lại 3 lần.
  3. Từ `Screen.Stats` (hoặc `Screen.Settings` trên Tablet), chạm vào top-level route khác trên Rail (`isJumpToTopLevel`).
- **Kết quả kỳ vọng:**
  - Giữa các top-level route: sử dụng `topLevelFadeThrough` (`300ms`, màn hình cũ fade out hoàn toàn trong 35% đầu = `105ms` rồi màn hình mới mới fade in + scale từ `0.92f -> 1f`), **không** trượt ngang và **không** có hiện tượng bóng mờ chồng chéo (clean fade).
  - Push/pop detail route (`Stats`, `DailyMix`): trượt ngang `1/3` màn hình + scale `0.92f`/`0.85f` theo `M3EmphasizedEasing` (`350ms`), không bị spring bounce.
  - Trên bản `benchmark`/`release`: P95 frame time <= `16.6ms` (60Hz) / <= `8.3ms` (120Hz), `Janky frames < 2%`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Profile HWUI rendering` (`On screen as bars`) và `Animator duration scale = 1x` (hoặc quay chậm kiểm tra clean fade ở `0.5x`) (`TC-NAV-021.mp4`).
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-NAV-021_gfxinfo.txt`, `Perfetto` (`TC-NAV-021.perfetto-trace`).

### TC-NAV-022: Hiệu năng morph mở/thu `PixelPlayNavigationRail` (`80dp ↔ 220dp`) khi đang phát nhạc với `SIDE_DOCKED` Player
> **Đã đổi (đã thử ở `TC-NEW-014`):** thanh bên trái không còn nút kéo ra, luôn rộng `80.dp`. Case này không còn áp dụng.
- **Màn hình / Tính năng:** Animation đồng thời Rail Width & Left Pane — `MainActivity.kt` (`animatedRailWidth`, `sideDockedFractionProvider`), `PixelPlayNavigationRail.kt`
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** trên Tablet `LARGE` (`>= 1200dp`, ví dụ Tab S10 Ultra Landscape `~1480dp`), có ít nhất `widthDp >= 1340dp` để `canKeepExpandedWideRail == true` ngay cả khi `SIDE_DOCKED` panel đang mở.
  - Đang phát nhạc với `UnifiedPlayerSheetV2` ở chế độ `SIDE_DOCKED` (đã mở rộng bên phải) và đang hiển thị `HomeScreen` 2 cột ở pane giữa.
  - Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
- **Các bước thực hiện:**
  1. Nhấn nút `Menu` trên `PixelPlayNavigationRail` để mở rộng Rail từ `80.dp` → `220.dp` (`defaultSpatialSpec()`).
  2. Chờ animation kết thúc rồi nhấn `MenuOpen` để thu gọn từ `220.dp` → `80.dp`.
  3. Lặp lại chu kỳ mở/thu 5 lần liên tiếp trong khi nhạc đang phát (waveform/seekbar đang cập nhật).
- **Kết quả kỳ vọng:**
  - Chiều rộng Rail (`animatedRailWidth`) và nội dung `HomeScreen` 2 cột ở giữa co giãn mượt theo `defaultSpatialSpec()`, `SIDE_DOCKED` player bên phải không nháy hay bị cắt.
  - `LocalPixelPlayWindowInfo` (`computeEffectiveContentWindowInfo`) không làm teardown hoặc reset scroll `HomeScreen`.
  - P95 frame time <= `16.6ms` (60Hz) / <= `8.3ms` (120Hz), `Janky frames < 3%`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Profile HWUI rendering` (`On screen as bars`), quay toàn màn hình Tablet Landscape trong 5 chu kỳ mở/thu Rail (`TC-NAV-022.mp4`).
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-NAV-022_gfxinfo.txt`, `Perfetto` (`TC-NAV-022.perfetto-trace`), kèm `DebugPerformanceReport_TC-NAV-022.json`.

### TC-NAV-023: Ràng buộc `canKeepExpandedWideRail` trên Tablet hẹp / Split-screen & Xoay màn hình khi chuyển Shell
> **Đã đổi (đã thử ở `TC-NEW-014`):** thanh bên trái không còn nút kéo ra, luôn rộng `80.dp`. Bỏ qua bước 1 và kết quả về `canKeepExpandedWideRail`; bước 2 và 3 vẫn áp dụng.
- **Màn hình / Tính năng:** Chuyển đổi Shell động theo kích thước cửa sổ — `MainActivity.kt` (`canKeepExpandedWideRail`, `useNavigationRail`), `AdaptiveLayout.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị Foldable (Unfold/Fold) hoặc Tablet hỗ trợ Split-Screen / Multi-Window (`1200dp+` → `600..839dp` → `< 600dp`), đang ở `HomeScreen` hoặc `LibraryScreen`.
- **Các bước thực hiện:**
  1. Ở cửa sổ rộng (`>= 1200dp`), mở rộng `PixelPlayNavigationRail` (`isRailExpanded = true`), sau đó mở `SIDE_DOCKED` Now Playing nếu chiều rộng còn lại `< 760dp` (ví dụ cửa sổ `~1220dp` trừ `220dp` Rail trừ `sideDockedReservedDp` < `760dp`).
  2. Thu hẹp cửa sổ Split-screen xuống `< 600dp` (chuyển từ `PixelPlayNavigationRail` sang `PlayerInternalNavigationBar` ở đáy) rồi kéo rộng lại `>= 840dp`.
  3. Thực hiện xoay màn hình Portrait ↔ Landscape trên Phone (~411x915dp ↔ ~915x411dp) khi đang ở `HomeScreen`.
- **Kết quả kỳ vọng:**
  - Khi `windowInfo.widthDp - 220 - sideDockedReservedDp < 760`, `canKeepExpandedWideRail` trở thành `false` và Rail tự thu về `80.dp` để bảo toàn không gian tối thiểu cho nội dung chính, không gây bóp nghẹt chữ hoặc tràn layout.
  - Khi qua ngưỡng `600dp`, chuyển đổi giữa Bottom Bar và Navigation Rail diễn ra sạch sẽ, không trùng lặp cả hai thanh điều hướng cùng lúc, không mất route hiện tại trong `NavHost`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác kéo thanh chia Split-screen qua mốc `600dp` và xoay Portrait ↔ Landscape (`TC-NAV-023.mp4`).
  - **Đo đạc / Công cụ:** `Layout Inspector` kiểm tra `LocalPixelPlayWindowInfo.widthTier` và xác nhận chỉ có Bottom Bar hoặc Rail được mount tại mỗi thời điểm.

### TC-NAV-024: Chống bấm đúp (Rapid Tap) khi điều hướng & Bảo toàn vị trí cuộn `HomeScreen`
- **Màn hình / Tính năng:** Bảo vệ điều hướng & Khôi phục Scroll — `MainActivity.kt`, `HomeScreen.kt` (`savedScrollIndex`, `savedScrollOffset`, `needsScrollRestore`), `AppNavigation.kt` (`dropUnlessResumed`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang ở `HomeScreen` với đầy đủ các section (`YourMixHeader`, `AlbumArtCollage`, `DailyMixSection`, `RecentlyPlayedSection`, `StatsOverviewCard`).
- **Các bước thực hiện:**
  1. Cuộn `HomeScreen` xuống giữa danh sách (sao cho `StatsOverviewCard` và `RecentlyPlayedSection` nằm trong khung nhìn).
  2. Chạm liên tiếp rất nhanh (2–3 lần trong < 300ms) vào `StatsOverviewCard` hoặc nút Settings trên `HomeGradientTopBar`.
  3. Nhấn Back để quay về `HomeScreen`.
  4. Chạm nhanh qua lại giữa tab `Home` và `Library` khi đang ở giữa danh sách `HomeScreen`.
- **Kết quả kỳ vọng:**
  - Nhờ `navigateSafely` / `dropUnlessResumed`, chỉ duy nhất **1** màn hình `Screen.Stats` (hoặc `Screen.Settings`) được push vào backstack; chỉ cần bấm Back **1 lần** để về `HomeScreen`.
  - Khi quay lại `HomeScreen`, cơ chế `savedScrollIndex` / `savedScrollOffset` (`ON_PAUSE` → `LaunchedEffect` `scrollToItem`) giữ đúng vị trí cuộn trước đó, không bị nhảy vọt lên đầu trang do `StatsOverviewCard` hoặc `DailyMixSection` re-emit dữ liệu.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay rõ cú bấm đúp nhanh lên `StatsOverviewCard`, bấm Back 1 lần và kiểm tra vị trí cuộn của `HomeScreen` (`TC-NAV-024.mp4`).
  - **Đo đạc / Công cụ:** Kiểm tra `navController.currentBackStack.value.size` qua log/debugger hoặc số lần Back cần thiết.

---

## 4. `HomeScreen`, `DailyMixScreen`, `RecentlyPlayedScreen` & `StatsScreen`

### TC-NAV-025: `HomeScreen` — Luồng chính `YourMixHeader`, `AlbumArtCollage`, `DailyMixSection`, `RecentlyPlayedSection` & `StatsOverviewCard`
- **Màn hình / Tính năng:** Màn hình Chính (Phone Portrait) — `HomeScreen.kt`, `DailyMixSection.kt`, `RecentlyPlayedSection.kt`, `StatsOverviewCard.kt`, `GradientTopBar.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thư viện có >= 20 bài hát (có album art), đã có lịch sử phát >= 4 bài (`RecentlyPlayedSectionMinSongsToShow = 4`) và dữ liệu thống kê (`homeStatsOverview != null`).
- **Các bước thực hiện:**
  1. Tại `YourMixHeader`, bấm nút `LargeExtendedFloatingActionButton` (icon `rounded_shuffle_24`), sau đó chạm vào 1 ô ảnh bìa bất kỳ trong `AlbumArtCollage`.
  2. Cuộn xuống `DailyMixSection`, kiểm tra tối đa 4 bài hiển thị trong card, bấm phát 1 bài, bấm icon More (`...`) để mở `SongInfoBottomSheet`, và bấm nút `R.string.home_daily_mix_action_see_all`. Quay lại `HomeScreen`.
  3. Cuộn tới `RecentlyPlayedSection`: vuốt ngang 3 hàng pill biến thiên độ rộng, chạm 1 pill để phát, chạm nút mũi tên `ArrowForward` để mở `Screen.RecentlyPlayed`. Quay lại `HomeScreen`.
  4. Cuộn tới `StatsOverviewCard`: kiểm tra tổng thời lượng, số lượt phát, trung bình/ngày, top track, biểu đồ mini `MiniListeningTimeline`, rồi chạm card để mở `Screen.Stats`.
  5. Cuộn quá `180.dp` để xác nhận `HomeGradientTopBar` chuyển nền mờ/đậm mượt (`animatedAlphaState`).
- **Kết quả kỳ vọng:**
  - Bấm Shuffle FAB phát ngẫu nhiên `yourMixSongs` (hoặc `shuffleAllSongs` nếu `usesFallbackHomeMix == true`) và cập nhật màu FAB sang `colors.primary` khi `isShuffleEnabled == true`.
  - `DailyMixSection` hiển thị tối đa 4 bài trên Home, highlight bài đang phát, mở được `SongInfoBottomSheet` (và `PlaylistBottomSheet` từ đó), nút See All mở `Screen.DailyMixScreen`.
  - `RecentlyPlayedSection` hiển thị khi có `>= 4` bài (tối đa 10 pill chia 3 hàng cuộn ngang đồng bộ), pill đang phát morph bo góc từ `29.dp` về `14.dp` (`fastSpatialSpec()`).
  - `StatsOverviewCard` hiển thị đầy đủ số liệu và mở `Screen.Stats`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay thao tác lần lượt qua từng section trên `HomeScreen` (`TC-NAV-025.mp4`).
  - **Đo đạc / Công cụ:** `Layout Inspector` xác nhận đủ 5 section hiển thị đúng thứ tự và không bị thanh Bottom Bar hay gradient đáy che mất nút bấm ở cuối `HomeScreen`.

### TC-NAV-026: `HomeScreen` — Tablet 2-Column Hero Dashboard (`useTwoColumnHome`) & Empty/Loading Placeholder
- **Màn hình / Tính năng:** Bố cục Home 2 cột trên Tablet & Trạng thái rỗng — `HomeScreen.kt` (`tablet_hero_two_column`, `YourMixLoadingPlaceholder`, `YourMixEmptyPlaceholder`), `AdaptiveLayout.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - **Kịch bản A (Tablet 2 cột):** Tablet/Landscape có `useNavigationRail == true && widthDp >= 580` (hoặc `widthTier >= EXPANDED`), có dữ liệu nhạc.
  - **Kịch bản B (Empty/Loading):** Thư viện chưa có bài hát nào (`yourMixSongs.isEmpty()`, ví dụ bộ nhớ chỉ có thư mục bị loại trừ hoặc chưa có file audio).
- **Các bước thực hiện:**
  1. *(Kịch bản A)* Mở `HomeScreen` trên Tablet Landscape: kiểm tra pane bên trong `AdaptiveFloatingPane` có chiều rộng tối đa `1280.dp`, phần hero chia 2 cột (trái `0.45f`: `YourMixHeader` + `AlbumArtCollage(height = 360.dp)`; phải `0.55f`: `DailyMixSection` + `StatsOverviewCard`) và bên dưới là `RecentlyPlayedSection` full-width.
  2. *(Kịch bản B)* Mở `HomeScreen` khi `yourMixSongs.isEmpty()`: quan sát `YourMixLoadingPlaceholder` trong `1200L` ms đầu, sau đó chuyển sang `YourMixEmptyPlaceholder`, rồi bấm nút **Refresh** (`R.string.home_empty_placeholder_refresh`).
- **Kết quả kỳ vọng:**
  - *(Kịch bản A)* Hai cột cân đối, không bị tràn hoặc chồng chéo `AlbumArtCollage` sang cột `DailyMixSection`; nếu `collageAutoRotate == true`, pattern collage xoay vòng sau mỗi lần tạo mới composition mà không làm vỡ bố cục.
  - *(Kịch bản B)* `YourMixLoadingPlaceholder` (`LoadingIndicator` `128.dp`) hiển thị tối thiểu `1200L` ms rồi nhường chỗ cho `YourMixEmptyPlaceholder` (icon nốt nhạc trong `ShapeCache.smooth28` + tiêu đề + nút Refresh). Bấm Refresh tăng `homePlaceholderRefreshGeneration`, chạy `refreshLibrary()` và `forceUpdateDailyMix()`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay 1 clip trên Tablet Landscape cho kịch bản A và 1 clip thư viện rỗng cho kịch bản B (`TC-NAV-026.mp4`).
  - **Đo đạc / Công cụ:** `Layout Inspector` kiểm tra tỷ lệ `weight(0.45f)` / `weight(0.55f)` trên `Row` `"tablet_hero_two_column"`.

### TC-NAV-027: `DailyMixScreen` — Parallax Header, `Play It` / `Shuffle`, AI FAB & Menu Bài hát
- **Màn hình / Tính năng:** Màn hình Daily Mix — `DailyMixScreen.kt` (Route: `Screen.DailyMixScreen`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - `dailyMixSongs` có >= 10 bài hát; có ít nhất 1 AI Provider hoặc kiểm tra trạng thái mở sheet AI.
- **Các bước thực hiện:**
  1. Từ `HomeScreen` mở `DailyMixScreen`. Kiểm tra `ExpressiveDailyMixHeader` (tối đa 3 ảnh bìa xoay góc `-15° / 0° / 15°` với `threeShapeSwitch`, tổng số bài & tổng thời lượng).
  2. Cuộn danh sách xuống để quan sát hiệu ứng parallax (`translationY = 0.5f * offset`, `alpha` mờ dần) và nút Back tròn nổi cố định góc trên trái.
  3. Bấm nút **Play It** (`Button` bo góc trái `60.dp` - phải `14.dp`) khi `isShuffleEnabled` đang bật để kiểm tra hành vi tắt shuffle và phát từ bài đầu tiên.
  4. Bấm nút **Shuffle** (`FilledTonalButton` bo góc trái `14.dp` - phải `60.dp`).
  5. Bấm nút AI FAB hình sao 8 cánh (`RoundedStarShape`, icon `gemini_ai`) để mở `AiPlaylistSheet`, sau đó đóng lại.
  6. Bấm icon More (`...`) trên 1 bài hát để mở `SongInfoBottomSheet`, thử chọn xóa khỏi Daily Mix (`removeFromDailyMix`) hoặc thêm vào Playlist.
- **Kết quả kỳ vọng:**
  - `Play It` phát từ `dailyMixSongs.first()` và tự tắt chế độ Shuffle nếu trước đó đang bật; `Shuffle` phát xáo trộn `dailyMixSongs`.
  - Bấm AI FAB mở `AiPlaylistSheet` (cho phép tạo playlist AI từ đây); `EnhancedSongListItem` highlight đúng bài đang phát (`isCurrentSong && isPlaying`).
  - Xóa 1 bài khỏi Daily Mix cập nhật danh sách ngay lập tức; nút Back quay về `HomeScreen` ổn định.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay thao tác cuộn parallax, bấm `Play It`, `Shuffle`, mở `AiPlaylistSheet` và `SongInfoBottomSheet` (`TC-NAV-027.mp4`).
  - **Đo đạc / Công cụ:** `Layout Inspector` kiểm tra padding đáy danh sách cộng `MiniPlayerHeight + navigationBars + 16.dp` không bị MiniPlayer che item cuối.

### TC-NAV-028: `RecentlyPlayedScreen` — Bộ lọc `StatsTimeRange`, Phân nhóm Thời gian & Empty State
- **Màn hình / Tính năng:** Màn hình Nghe gần đây — `RecentlyPlayedScreen.kt` (Route: `Screen.RecentlyPlayed`), `RecentlyPlayedRangeSelector.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Có lịch sử phát trải rộng nhiều ngày/giờ khác nhau (ít nhất có bài phát hôm nay và tuần/tháng trước; nếu cần, có 1 khoảng thời gian không có lượt phát để kiểm tra Empty State, ví dụ `DAY` khi hôm nay chưa phát gì hoặc sau khi lọc).
- **Các bước thực hiện:**
  1. Từ `RecentlyPlayedSection` trên Home bấm nút mũi tên để mở `Screen.RecentlyPlayed`.
  2. Mặc định `selectedRange == StatsTimeRange.WEEK`: kiểm tra các mốc phân nhóm `RecentlyPlayedTimestampDivider` (theo ngày) và danh sách bài bên dưới.
  3. Chạm lần lượt các chip trên `RecentlyPlayedRangeSelector` (`DAY`, `WEEK`, `MONTH`, `YEAR`, `ALL` theo `StatsTimeRange.entries`).
  4. Tại `StatsTimeRange.DAY`, kiểm tra nhãn phân nhóm đổi sang theo giờ (`HH:mm` hoặc `h a` khớp cài đặt 24h của hệ thống, `isHourBucket = true`).
  5. Chạm nút **Play Latest** và **Shuffle**, chạm 1 bài cụ thể và mở `SongInfoBottomSheet` từ icon More. Nếu chọn khoảng không có bài nào, kiểm tra `RecentlyPlayedEmptyState`.
- **Kết quả kỳ vọng:**
  - Chip trên `RecentlyPlayedRangeSelector` morph màu (`tertiary` ↔ `Transparent`) và mở rộng slot icon `Icons.Outlined.History` bằng `MotionScheme.expressive().defaultSpatialSpec()`.
  - `DAY` nhóm đúng theo từng giờ (`isHourBucket = true`, màu chip `primaryContainer`), các range khác nhóm theo ngày (`secondaryContainer`), sắp xếp mới nhất trước.
  - Khi danh sách rỗng theo range, nút action `Play Latest / Shuffle` ẩn đi và `RecentlyPlayedEmptyState` hiển thị đúng tên range.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay quá trình chuyển từng chip trên `RecentlyPlayedRangeSelector` và phát bài từ danh sách (`TC-NAV-028.mp4`).
  - **Đo đạc / Công cụ:** Kiểm tra xoay màn hình trên `RecentlyPlayedScreen`: `rememberSaveable` giữ nguyên `selectedRange` đã chọn.

### TC-NAV-029: `StatsScreen` — `CollapsibleCommonTopBar`, `RangeTabsHeader`, `PullToRefreshBox` & Bento 2 cột trên Tablet
- **Màn hình / Tính năng:** Màn hình Thống kê Nghe nhạc — `StatsScreen.kt` (Route: `Screen.Stats`), `AdaptiveLayout.kt` (`useTwoColumnStats`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Có dữ liệu `PlaybackStatsRepository` trải rộng nhiều ngày/tuần; kiểm tra trên cả Phone (`COMPACT`) và Tablet (`useTwoColumnStats == true`).
- **Các bước thực hiện:**
  1. Mở `Screen.Stats` từ `StatsOverviewCard` trên Home.
  2. Chuyển đổi các tab thời gian trên `RangeTabsHeader` (`PrimaryScrollableTabRow`) và quan sát `StatsHeroSection` (Listening / Plays), `ListeningTimelineSection` (chuyển metric `selectedTimelineMetric`), `CategoryMetricsSection` (chuyển `selectedCategoryDimension`: Song/Album/Artist...), `ListeningHabitsCard`, `TrackConcentrationCard`, `TopArtistsCard`, `TopAlbumsCard`, `SongStatsCard`.
  3. Cuộn lên xuống để kiểm tra `CollapsibleCommonTopBar` thu gọn từ `176.dp` về `62.dp + statusBarHeight` và tự snap lại khi thả tay.
  4. Kéo từ đỉnh xuống để kích hoạt `PullToRefreshBox` (tối thiểu `600L` ms animation) và thử bấm nút Refresh (`Icons.Rounded.Refresh`) ở TopBar.
  5. Kiểm tra trên Tablet (`widthDp >= 580` với Rail): xác nhận các card sắp xếp dạng Bento 2 cột (`stats_bento_row_1..3`) với độ rộng tối đa `1280.dp`.
- **Kết quả kỳ vọng:**
  - Các tab range và metric chuyển đổi chính xác số liệu, biểu đồ và trạng thái rỗng `StatsEmptyState` (khi range không có dữ liệu).
  - `PullToRefreshBox` chạy indicator ngay dưới vùng TopBar/Tabs, không bị thanh TopBar che khuất, và vô hiệu hóa nút Refresh trên TopBar trong lúc đang tải (`enabled = !uiState.isLoading && !uiState.isRefreshing && !isPullRefreshAnimating`).
  - Các giá trị `selectedTimelineMetric` và `selectedCategoryDimension` giữ nguyên sau khi xoay màn hình (`rememberSaveable`).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay tương tác chuyển tab, kéo Pull-to-Refresh, chuyển đổi metric và cuộn hết trang trên cả Phone và Tablet (`TC-NAV-029.mp4`).
  - **Đo đạc / Công cụ:** `Layout Inspector` xác nhận bố cục 1 cột trên Phone vs Bento 2 cột trên Tablet (`useTwoColumnStats`).

### TC-NAV-030: Hiệu năng cuộn `HomeScreen` với thư viện >= 5.000 bài (`AlbumArtCollage` + `RecentlyPlayedSection` 3 hàng)
- **Màn hình / Tính năng:** Hiệu năng `HomeScreen` — `HomeScreen.kt`, `RecentlyPlayedSection.kt` (`SmartImage`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Bắt buộc chạy trên build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`), thiết bị tầm trung (4 GB RAM).
  - Thư viện >= 5.000 bài hát có embedded/MediaStore album art, `recentlyPlayedSongs` >= 10 bài (đủ 3 hàng pill cuộn ngang), `dailyMixSongs` >= 10 bài.
  - Bật Advanced Diagnostics (`MainThreadStallMonitor`) trong Settings → Device capabilities, chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
- **Các bước thực hiện:**
  1. Tại `HomeScreen`, vuốt fling dọc xuống đáy tới `StatsOverviewCard` rồi fling ngược lên đỉnh `YourMixHeader`, lặp lại 4 lần.
  2. Tại `RecentlyPlayedSection`, vuốt fling ngang qua lại 3 hàng pill (`horizontalScroll`) 4 lần liên tiếp.
  3. Chạm 1 pill trong `RecentlyPlayedSection` để kích hoạt animation đổi `animatedCorner` (`29.dp -> 14.dp`) và màu album động trên pill đang phát.
  4. Mở Settings → Device capabilities bấm **Mark Lag Now** nếu thấy frame drop và xuất Debug Performance Report.
- **Kết quả kỳ vọng:**
  - Cuộn dọc `HomeScreen` và cuộn ngang `RecentlyPlayedSection` đạt FPS >= `58fps` (60Hz) / `115fps` (120Hz), P95 frame time <= `16.6ms` (60Hz) / <= `8.3ms` (120Hz), `Janky frames < 2%`.
  - Không có `MainThreadStall` > `100ms` khi `SmartImage` giải mã thumbnail `SmartImageCompactListTargetSize` (`38.dp`) trên các pill.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Profile HWUI rendering` (`On screen as bars`) và `Show taps`, quay quá trình fling dọc + fling ngang `RecentlyPlayedSection` (`TC-NAV-030.mp4`).
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-NAV-030_gfxinfo.txt`, `Perfetto` (`TC-NAV-030.perfetto-trace`), `DebugPerformanceReport_TC-NAV-030.json`.

### TC-NAV-031: Hiệu năng `StatsScreen` (`CollapsibleCommonTopBar` Nested Scroll + Biểu đồ) & `DailyMixScreen` Parallax
- **Màn hình / Tính năng:** Hiệu năng cuộn Header co giãn & Biểu đồ — `StatsScreen.kt` (`NestedScrollConnection`, `topBarHeight` `Animatable`), `DailyMixScreen.kt` (`ExpressiveDailyMixHeader`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Bắt buộc chạy trên build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`), có đầy đủ dữ liệu thống kê (30+ ngày, nhiều top artists/albums/songs) và `dailyMixSongs` >= 30 bài.
  - Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước mỗi màn hình.
- **Các bước thực hiện:**
  1. Trên `StatsScreen`, kéo chậm và fling nhanh lên/xuống qua vùng chuyển tiếp `maxTopBarHeight` (`176.dp`) ↔ `minTopBarHeight` (`62.dp + statusBar`) nhiều lần liên tiếp; sau đó chuyển nhanh giữa các tab `RangeTabsHeader` (`DAY`, `WEEK`, `MONTH`, `YEAR`, `ALL`).
  2. Chuyển sang `DailyMixScreen`, thực hiện fling lên/xuống qua vùng `ExpressiveDailyMixHeader` (`340.dp` với 3 ảnh bìa xoay góc và parallax `graphicsLayer`).
- **Kết quả kỳ vọng:**
  - `NestedScrollConnection` trên `StatsScreen` co giãn `topBarHeight` mượt mà không bị giật cục hay khựng khi snap (`Spring.StiffnessMedium`); `LazyColumn` cuộn qua các card biểu đồ Canvas duy trì P95 frame time <= `16.6ms` (60Hz) / <= `8.3ms` (120Hz), `Janky frames < 3%`.
  - Parallax trên `DailyMixScreen` chỉ chạy ở draw/layer phase (`graphicsLayer`), không trigger recomposition hàng loạt cho `EnhancedSongListItem`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Profile HWUI rendering` (`On screen as bars`) quay thao tác cuộn `StatsScreen` và `DailyMixScreen` (`TC-NAV-031.mp4`).
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-NAV-031_gfxinfo.txt`, `Perfetto` (`TC-NAV-031.perfetto-trace`), kiểm tra Recomposition Counts bằng `Layout Inspector`.

### TC-NAV-032: `HomeScreen` `rememberSaveable` `recentlyPlayedSongs` (64 `Song` `Parcelable`) & Cơ chế Defer Update khi `ON_STOP`
- **Màn hình / Tính năng:** Trạng thái lưu trữ `recentlyPlayedSongs` & Vòng đời hiển thị Home — `HomeScreen.kt` (`rememberSaveable { mutableStateOf(latestRecentlyPlayedSongs) }`, `Lifecycle.Event.ON_STOP`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Có >= 64 bài hát trong lịch sử phát (kịch bản tải tối đa `maxItems = 64` đối tượng `Song` `Parcelable`, mỗi bài có đầy đủ metadata dài title/artist/album/URI).
  - Đang đứng tại `HomeScreen` và có bài hát khác đang phát (hoặc chạm phát 1 bài mới từ `RecentlyPlayedSection`).
- **Các bước thực hiện:**
  1. Đang ở `HomeScreen`, chạm phát 1 bài hát từ `DailyMixSection` hoặc `MiniPlayer` chuyển sang bài mới (`playbackHistory` cập nhật). Quan sát danh sách pill trong `RecentlyPlayedSection` trên Home khi `HomeScreen` vẫn đang `STARTED` (đang nhìn thấy).
  2. Chuyển sang tab `Library` hoặc mở `Screen.RecentlyPlayed` (khiến `HomeScreen` rơi vào `ON_STOP` / `!isHomeVisible`), rồi quay lại `HomeScreen`.
  3. Với 64 bài đã nạp vào `recentlyPlayedSongs`, thực hiện xoay màn hình Portrait ↔ Landscape và nhấn nút Home hệ thống để kích hoạt `onSaveInstanceState` (kiểm tra nguy cơ `TransactionTooLargeException` trên Binder `Bundle`).
  4. Mở **Developer Options → Don't keep activities** (hoặc kill process ở nền bằng `adb shell am kill com.theveloper.pixelplay`) rồi mở lại app từ Recents.
- **Kết quả kỳ vọng:**
  - Khi người dùng đang nhìn `HomeScreen`, `recentlyPlayedSongs` không nhảy đảo thứ tự pill ngay trước mắt gây bấm nhầm; chỉ sau khi rời khỏi `HomeScreen` (`ON_STOP`) và quay lại, danh sách pill mới cập nhật bài vừa nghe lên đầu.
  - Không xảy ra `TransactionTooLargeException` / crash khi lưu `Bundle` lúc background/xoay màn hình hoặc process restoration với 64 `RecentlyPlayedSongUiModel` (`Song` `Parcelable`).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác phát bài ngay trên Home (pill không nhảy) → chuyển tab Library → quay lại Home (pill cập nhật) → gửi app ra nền & mở lại (`TC-NAV-032.mp4`).
  - **Đo đạc / Công cụ:** Theo dõi `logcat` (`TransactionTooLargeException`, `Binder`, `AndroidRuntime`) và dùng `adb shell dumpsys activity activities` khi lưu instance state.

---

## 5. App Shortcuts & `MainActivityIntentContract`

### TC-NAV-033: Static App Shortcut `shuffle_all` (`shortcuts.xml`) — Cold Start & Warm Start (`ACTION_SHUFFLE_ALL`)
- **Màn hình / Tính năng:** Static Launcher Shortcut — `shortcuts.xml` (`shuffle_all`), `MainActivityIntentContract.kt` (`ACTION_SHUFFLE_ALL`), `MainActivity.kt` (`handleIntent`, `onNewIntent`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - **Bắt buộc chạy trên build `release` hoặc `benchmark` (`applicationId = "com.theveloper.pixelplay"`):** Do `app/src/main/res/xml/shortcuts.xml` (dòng 12) hardcode `android:targetPackage="com.theveloper.pixelplay"`, static shortcut `shuffle_all` chỉ resolve trên bản `release` / `benchmark` và **không** resolve trên bản `debug` (`com.theveloper.pixelplay.debug`).
  - Đã hoàn tất Setup, thư viện có >= 20 bài hát.
- **Các bước thực hiện:**
  1. *(Cold Start)* Force-stop app. Nhấn giữ icon PixelPlayer trên Launcher để hiện menu App Shortcuts.
  2. Chạm shortcut **Shuffle All** (`R.string.shortcut_shuffle_short`).
  3. *(Warm Start / Background)* Khi app đang ở nền và đang ở màn hình `Library`, nhấn giữ icon Launcher và chạm lại shortcut **Shuffle All**.
  4. Sau khi `ACTION_SHUFFLE_ALL` kích hoạt phát nhạc, xoay màn hình (hoặc gửi cấu hình thay đổi) để kiểm tra `intent.action = null` có ngăn kích hoạt lặp lại không.
- **Kết quả kỳ vọng:**
  - Cả Cold Start và Warm Start (`onNewIntent`) đều nhận `MainActivityIntentContract.ACTION_SHUFFLE_ALL`, gọi `playerViewModel.triggerShuffleAllFromTile()` và bắt đầu phát nhạc ngẫu nhiên toàn thư viện.
  - Sau khi xử lý, `intent.action` bị xóa (`null`), nên xoay màn hình hoặc recreate Activity **không** làm trộn lại queue mới ngoài ý muốn.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay menu shortcut trên Launcher → chạm `Shuffle All` → nhạc phát + xoay màn hình kiểm tra không re-trigger (`TC-NAV-033.mp4`).
  - **Đo đạc / Công cụ:** `logcat` tag `TileDebug` (`"handleIntent: ACTION_SHUFFLE_ALL received"`).

### TC-NAV-034: Dynamic App Shortcut `last_playlist` (`AppShortcutManager`) — Cập nhật tên & Điều hướng `ACTION_OPEN_PLAYLIST`
- **Màn hình / Tính năng:** Dynamic Launcher Shortcut — `AppShortcutManager.kt` (`updateLastPlaylistShortcut`, `removeLastPlaylistShortcut`), `MainActivityIntentContract.kt` (`ACTION_OPEN_PLAYLIST`, `EXTRA_PLAYLIST_ID`), `MainActivity.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị Android 7.1+ (API 25+), đã hoàn tất Setup, có ít nhất 2 playlist trong thư viện (ví dụ `"Chill Vibes"` và `"Workout Mix"`).
- **Các bước thực hiện:**
  1. Mở playlist `"Chill Vibes"` và phát 1 bài từ playlist đó. Ra màn hình chính Launcher, nhấn giữ icon PixelPlayer kiểm tra Dynamic Shortcut `last_playlist`.
  2. Vào lại app, mở playlist `"Workout Mix"` và phát 1 bài. Kiểm tra lại nhãn Dynamic Shortcut trên Launcher.
  3. Force-stop app, sau đó nhấn Dynamic Shortcut `"Workout Mix"` trên Launcher để mở app qua `ACTION_OPEN_PLAYLIST` + `EXTRA_PLAYLIST_ID`.
- **Kết quả kỳ vọng:**
  - `AppShortcutManager.updateLastPlaylistShortcut` cập nhật đúng `shortLabel` và `longLabel` theo tên playlist phát gần nhất (`"Chill Vibes"` → `"Workout Mix"`), sử dụng icon `R.drawable.shortcut_playlist_purple` và lưu vào DataStore cho QS Tile.
  - Khi bấm shortcut ở trạng thái app tắt hoặc đang chạy, `MainActivity` set `_pendingPlaylistNavigation`, chờ `isMediaControllerReady` rồi gọi `navController.navigateSafely(Screen.PlaylistDetail.createRoute(playlistId))` mở đúng chi tiết `"Workout Mix"`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay thao tác phát playlist → kiểm tra nhãn shortcut trên Launcher → bấm shortcut mở thẳng `PlaylistDetailScreen` (`TC-NAV-034.mp4`).
  - **Đo đạc / Công cụ:** `adb shell dumpsys shortcut` kiểm tra id `last_playlist` có `shortLabel` và `Intent` extras khớp `playlistId`.

### TC-NAV-035: `MainActivity.handleIntent` với `ACTION_PLAY_SONG` & `ACTION_SHOW_PLAYER` khi `singleTop` (`onNewIntent`)
- **Màn hình / Tính năng:** Xử lý Intent mở bài / mở Player — `MainActivity.kt` (`handleIntent`, `onNewIntent`, `ACTION_PLAY_SONG`, `ACTION_SHOW_PLAYER`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - App đang chạy ở foreground hoặc nền (`launchMode="singleTop"`), có sẵn `Song` ID hợp lệ trong thư viện (hoặc mở từ `ExternalPlayerActivity` / notification / widget với `ACTION_SHOW_PLAYER = true`).
- **Các bước thực hiện:**
  1. Gửi Intent có `putExtra("ACTION_SHOW_PLAYER", true)` tới `MainActivity` (ví dụ thông qua nút mở Full Player trên `ExternalPlayerOverlay` hoặc `adb shell am start -n com.theveloper.pixelplay/.MainActivity --ez ACTION_SHOW_PLAYER true`).
  2. Khi player đang thu gọn hoặc ở `SettingsScreen`, gửi tiếp Intent hoặc kích hoạt luồng `com.theveloper.pixelplay.ACTION_PLAY_SONG` kèm `Parcelable` `"song"` (kiểm tra cả API 33+ `getParcelableExtra(..., Song::class.java)` và API 30–32).
  3. Xoay màn hình sau khi intent đã xử lý.
- **Kết quả kỳ vọng:**
  - `ACTION_SHOW_PLAYER = true` gọi `playerViewModel.showPlayer()` bung `UnifiedPlayerSheetV2` lên trạng thái mở rộng, sau đó gọi `intent.removeExtra("ACTION_SHOW_PLAYER")` để tránh bung lại khi configuration change.
  - `ACTION_PLAY_SONG` trích đúng đối tượng `Song` và gọi `playerViewModel.playSong(song)`, xóa `intent.action = null`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay quá trình chạy lệnh/thao tác gửi `ACTION_SHOW_PLAYER` → Player bung lên → xoay màn hình xác nhận không re-trigger (`TC-NAV-035.mp4`).
  - **Đo đạc / Công cụ:** `logcat` tag `MainActivity` và kiểm tra không có `BadParcelableException` trên cả API 30–32 lẫn API 33+.

### TC-NAV-036: Nhấn Dynamic Shortcut `last_playlist` khi `MediaController` khởi tạo chậm hoặc Playlist đã bị xóa
- **Màn hình / Tính năng:** Edge-case `ACTION_OPEN_PLAYLIST` retry & fallback — `MainActivity.kt` (`_pendingPlaylistNavigation`, vòng retry `50` lần x `100ms`), `PlaylistDetailScreen.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đã có Dynamic Shortcut `last_playlist` trỏ tới playlist X.
  - **Trường hợp 1:** Force-stop app (lạnh hoàn toàn để `isMediaControllerReady` mất vài trăm ms mới sẵn sàng).
  - **Trường hợp 2:** Vào app xóa playlist X khỏi thư viện (hoặc ghim shortcut `last_playlist` ra màn hình chính Launcher rồi xóa playlist X trong app), rồi force-stop app.
- **Các bước thực hiện:**
  1. *(Trường hợp 1)* Từ màn hình Launcher, nhấn vào shortcut `last_playlist` khi app đang tắt hoàn toàn.
  2. *(Trường hợp 2)* Xóa playlist X trong app, kiểm tra lại danh sách Dynamic Shortcut trên Launcher; nếu shortcut đã ghim còn tồn tại, bấm vào shortcut đó ở trạng thái app tắt.
  3. Sau khi mở xong (hoặc hủy), quay lại `HomeScreen` và thử mở lại cùng một `playlistId` lần nữa từ shortcut/tile để kiểm tra cơ chế reset `processedPlaylistId = null`.
- **Kết quả kỳ vọng:**
  - *(Trường hợp 1)* `LaunchedEffect(pendingPlaylistNav, isMediaControllerReady)` chờ `isMediaControllerReady == true` rồi retry `navigateSafely` (tối đa 50 lần / 5 giây) cho đến khi `NavHost` sẵn sàng và điều hướng thành công vào `PlaylistDetailScreen` (không crash `IllegalArgumentException: navigation destination not found`).
  - *(Trường hợp 2)* Không xảy ra crash / treo vòng lặp vô hạn khi playlist không còn tồn tại; `_pendingPlaylistNavigation` được dọn sạch hoặc `PlaylistDetailScreen` hiển thị trạng thái rỗng/quay lại an toàn.
  - Lần nhấn tiếp theo vào cùng dynamic shortcut với cùng `playlistId` vẫn mở thẳng màn hình `PlaylistDetailScreen` (và cập nhật `processedPlaylistId` mới) nhờ nhánh `else if (playlistId == null) { processedPlaylistId = null }`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật `Show taps`, quay cả 2 trường hợp (cold start từ shortcut + playlist đã xóa + mở lại cùng playlist lần 2) (`TC-NAV-036.mp4`).
  - **Đo đạc / Công cụ:** `logcat` kiểm tra không có `IllegalStateException` từ `NavController` hoặc `UninitializedPropertyAccessException`.
