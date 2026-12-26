# 05. Kiểm thử Cài đặt, Tích hợp AI, Sao lưu / Google Drive Sync, Chẩn đoán thiết bị & Wear OS (`TC-SET-001` .. `TC-SET-040`)

> **Phạm vi (Phase R1):** Bao phủ toàn bộ phân hệ Cài đặt (`SettingsScreen.kt`, `SettingsAdaptiveScreen.kt`, `SettingsCategoryScreen.kt` với 7 category có nội dung cùng các màn hình/dialog con), Tích hợp AI (`AiProvider`, `AiPlaylistSheet.kt`, `OfflineModelHubScreen.kt`), Sao lưu & Khôi phục `.pxpl` (`BackupManager.kt`, `BackupFileValidator.kt`, các dialog chọn module/tệp/tiến trình), Google Drive AppData Sync (`AccountsScreen.kt`, `GoogleSettingsSyncRepository.kt`, `GoogleSettingsAutoSyncWorker.kt`), Chẩn đoán thiết bị & Thông tin (`DeviceCapabilitiesScreen.kt`, `AboutScreen.kt`, `OpenSourceLicensesScreen.kt`), và hệ sinh thái Phone ↔ Watch (`WatchTransferForegroundService.kt`, `PhoneDirectWatchTransferCoordinator.kt`, `SharedArtworkContentProvider.kt`, 10 route `WearScreens` trong `:wear` và hợp đồng `:shared`).
>
> **Ghi chú đối chiếu mã nguồn thực tế:**
> - `SettingsCategory` (`SettingsCategory.kt`) gồm 10 giá trị; trong đó 7 category (`LIBRARY`, `APPEARANCE`, `PLAYBACK`, `BEHAVIOR`, `AI_INTEGRATION`, `BACKUP_RESTORE`, `DEVELOPER`) có nội dung render trong `SettingsCategoryScreen.kt`, còn `EQUALIZER`, `DEVICE_CAPABILITIES` và `ABOUT` được điều hướng sang màn hình riêng (`SettingsDetailDestination.Equalizer`, `SettingsDetailDestination.DeviceCapabilities`, `SettingsDetailDestination.About`). Riêng `DeviceCapabilitiesScreen` **không** đăng ký route trực tiếp trong `AppNavigation.kt` mà chỉ host qua `SettingsAdaptiveScreen.kt`.
> - `FolderExplorerScreen.kt` hiện đã bị comment out toàn bộ; luồng chọn thư mục loại trừ đang hoạt động là `FileExplorerDialog` (`FileExplorerBottomSheet.kt`).
> - `AiProvider.kt` không có enum tên `OPENAI_COMPATIBLE`; nhóm nhà cung cấp tương thích OpenAI được biểu diễn qua `OPENAI`, `OPENROUTER`, `OLLAMA` và `CUSTOM` (dùng `GenericOpenAiClient.kt`).
> - Trên `:wear`, nút **Settings** (`onSettingsClick`) trong `MoreScreen.kt` điều hướng sang `WearScreens.OUTPUT` (`WearNavigation.kt`).
> - Trên `:app`, hai composable `Row4Actions` ("Send to Watch" trong `SongInfoBottomSheet.kt`) và `WatchTransferProgressDialog` (`LibraryScreen.kt`) hiện là **`private fun` chưa được gọi** trong UI tree (`SongInfoBottomSheet` gọi thẳng `RingtoneActionButton` sau `Row3Actions`). Luồng truyền nhạc Phone→Watch đang nối dây hoạt động thực tế được **khởi phát từ Watch** (`SongListScreen` / `MoreScreen` → `WearTransferRepository.requestTransfer` → `WearCommandReceiver.handleTransferRequest` → `PhoneDirectWatchTransferCoordinator` → `WatchTransferForegroundService` → `WearDataListenerService` → `DownloadsScreen`).

---

## Mục lục phân nhóm

| Nhóm | Phạm vi | Dải `TC-ID` |
| :--- | :--- | :--- |
| **1. Settings Shell, Two-Pane Adaptive & Search** | `SettingsScreen.kt`, `SettingsAdaptiveScreen.kt`, `SettingsSearchIndex.kt` | `TC-SET-001` .. `TC-SET-005` |
| **2. Settings Categories & Sub-Screens** | `SettingsCategoryScreen.kt` (7 active categories), `FileExplorerBottomSheet.kt`, `ArtistSettingsScreen.kt`, `DelimiterConfigScreen.kt`, `WordDelimiterConfigScreen.kt`, `PaletteStyleSettingsScreen.kt`, `ExperimentalSettingsScreen.kt` | `TC-SET-006` .. `TC-SET-016` |
| **3. AI Integration & Offline Model Hub** | `AiProvider.kt`, `AiPlaylistSheet.kt`, `OfflineModelHubScreen.kt`, `HardwareCheckDialog.kt`, `AndroidAiCoreEngine.kt`, `LlamaEngine.kt`, `ModelDownloadService.kt`, `CustomModelImporter.kt`, `ModelBenchmarkRunner.kt` | `TC-SET-017` .. `TC-SET-022` |
| **4. Backup / Restore (`.pxpl`) & Google Drive Sync** | `BackupManager.kt`, `BackupFileValidator.kt`, `BackupModuleSelectionDialog.kt`, `AccountsScreen.kt`, `GoogleAccountAuthManager.kt`, `GoogleDriveAppDataClient.kt`, `GoogleSettingsSyncRepository.kt`, `GoogleSettingsAutoSyncWorker.kt` | `TC-SET-023` .. `TC-SET-028` |
| **5. Device Capabilities, Diagnostics, About & Licenses** | `DeviceCapabilitiesScreen.kt`, `DebugPerformanceReportCollector.kt`, `MainThreadStallMonitor.kt`, `AboutScreen.kt`, `OpenSourceLicensesScreen.kt` | `TC-SET-029` .. `TC-SET-032` |
| **6. Phone→Watch Transfer E2E, Provider & Wear OS** | `WearCommandReceiver.kt`, `PhoneDirectWatchTransferCoordinator.kt`, `WatchTransferForegroundService.kt`, `PhoneWatchTransferCancellationStore.kt`, `SharedArtworkContentProvider.kt`, `:wear` (`WearNavigation.kt`, 10 `WearScreens`, `SongListScreen.kt`, `DownloadsScreen.kt`, `WearTransferRepository.kt`, `WearDataListenerService.kt`, `WearPlaybackService.kt`, `WearFavoriteSyncRepository.kt`) *(kèm ghi chú `Row4Actions` / `WatchTransferProgressDialog` hiện unwired)* | `TC-SET-033` .. `TC-SET-040` |

---

## 1. Settings Shell, Two-Pane Adaptive & Search

### TC-SET-001: Kiểm tra bố cục `SettingsAdaptiveScreen` ở chế độ Single-Pane (Phone) và Two-Pane (Tablet)
- **Màn hình / Tính năng:** Cài đặt thích ứng (Adaptive Settings) — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/settings/SettingsAdaptiveScreen.kt` (Route: `Screen.Settings`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị Phone (màn hình hẹp, `useTwoPaneSettings == false`) và thiết bị Tablet hoặc Foldable mở rộng (`useTwoPaneSettings == true`).
  - Đã hoàn tất `SetupScreen` và vào được màn hình chính.
- **Các bước thực hiện:**
  1. Trên Phone, mở `Screen.Settings` từ `AppSidebarDrawer` hoặc thanh điều hướng.
  2. Quan sát 4 nhóm menu của `SamsungGroupedSettingsMenu` (`music_appearance`, `audio_interaction`, `intelligence_data`, `system_info`) chứa đủ 10 `SettingsCategory`.
  3. Chạm lần lượt vào một category chuẩn (ví dụ `LIBRARY`) và một category có đích riêng (`EQUALIZER`, `DEVICE_CAPABILITIES`, `ABOUT`).
  4. Thực hiện tương tự trên Tablet ở chế độ Two-Pane (`NavigableListDetailPaneScaffold`).
- **Kết quả kỳ vọng:**
  - Trên Phone: Chỉ hiển thị `SettingsListPane` (1 pane), bấm vào từng mục mở `SettingsDetailPane` dạng full-screen với nút `ArrowBack`; bấm Back quay lại danh sách.
  - Trên Tablet Two-Pane: Khi vừa vào `Screen.Settings`, `LaunchedEffect(isTwoPane)` tự chọn `SettingsDetailDestination.Category(SettingsCategory.LIBRARY.id)` ở khung phải (`Surface` bo góc `TabletPaneTokens.CornerRadius`), mục `LIBRARY` bên trái có nền `secondaryContainer` và `semantics { selected = true }`.
  - Bấm lần lượt `EQUALIZER`, `DEVICE_CAPABILITIES`, `ABOUT` chuyển mượt sang `EqualizerScreen`, `DeviceCapabilitiesScreen`, `AboutScreen` trong detail pane với hiệu ứng `topLevelFadeThroughEnter` / `topLevelFadeThroughExit`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay 1 clip trên Phone và 1 clip trên Tablet chuyển qua lại các category; lưu clip tên `TC-SET-001.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra bằng `Layout Inspector` cây `NavigableListDetailPaneScaffold` và trạng thái `PaneAdaptedValue.Expanded` ở chế độ 2 pane.

---

### TC-SET-002: Đo độ mượt khi kéo `VerticalDragHandle` và bấm `onToggleExpand` trên Two-Pane Tablet
- **Màn hình / Tính năng:** Thay đổi tỷ lệ 2 khung Cài đặt (`VerticalDragHandle` & `onToggleExpand`) — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/settings/SettingsAdaptiveScreen.kt` (Route: `Screen.Settings`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Bản build **`benchmark` hoặc `release`** (`isDebuggable = false`, `com.theveloper.pixelplay`), tuyệt đối không dùng bản `debug`.
  - Thiết bị Tablet / Foldable 120Hz (hoặc 60Hz) ở chế độ `isTwoPane == true`, đang mở `SettingsDetailDestination.Category("appearance")` hoặc `"ai"` nhiều item cuộn.
  - Đã bật `MiniPlayer` (có bài hát đang tạm dừng) để kiểm tra tương tác với `resolveTabletPaneBottomMargin`.
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Giữ `VerticalDragHandle` (`paneExpansionDraggable`) kéo ngang qua lại giữa các mốc `defaultAnchor`, `balancedAnchor` (`Proportion(0.45f)`), `fullscreenDetailAnchor` trong 5 giây rồi thả tay.
  3. Bấm nút `OpenInFull` (`onToggleExpand`) ở góc phải header `SettingsDetailPane` để phóng to toàn khung chi tiết, đợi animation kết thúc rồi bấm `CloseFullscreen` thu về `defaultAnchor`.
  4. Thu thập `framestats` ngay sau bước 3.
- **Kết quả kỳ vọng:**
  - FPS đạt `>= 58fps` (màn hình 60Hz) hoặc `>= 115fps` (màn hình 120Hz); P95 frame time `<= 16.6ms` (60Hz) hoặc `<= 8.3ms` (120Hz); tỷ lệ `Janky frames < 2%`.
  - Không xảy ra xung đột `LookaheadScope` / `animateBounds` giữa `listPane` và `detailPane`; đường viền bo góc `TabletPaneTokens.CornerRadius` cập nhật liền mạch, không giật nhảy vị trí.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering" (On screen as bars) và "Show taps", quay toàn bộ thao tác kéo `VerticalDragHandle` + bấm `onToggleExpand`; lưu `TC-SET-002.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước đo, rồi `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-SET-002_gfxinfo.txt`; ghi thêm `Perfetto` trace lưu `TC-SET-002.perfetto-trace`.

---

### TC-SET-003: Tìm kiếm Cài đặt qua `FloatingSettingsSearchBar` và `SettingsSearchIndex` (hỗ trợ tiếng Việt không dấu)
- **Màn hình / Tính năng:** Thanh tìm kiếm cài đặt — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/settings/SettingsAdaptiveScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/settings/SettingsSearchIndex.kt` (Route: `Screen.Settings`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đang mở `Screen.Settings`, giao diện đặt ngôn ngữ tiếng Việt hoặc tiếng Anh.
- **Các bước thực hiện:**
  1. Chạm vào `FloatingSettingsSearchBar` ở cạnh dưới `SettingsListPane`.
  2. Lần lượt nhập các từ khóa: `"bang mau"`, `"nghe si"`, `"đồng bộ"`, `"mo hinh offline"`, `"thiet bi"`, `"giay phep"`, `"zzzz_khong_ton_tai"`.
  3. Chạm vào từng kết quả tương ứng trong `SettingsSearchResultRow` (`PaletteStyle`, `ArtistSettings`, `GoogleSync`, `OfflineModelHub`, `DeviceCapabilities`, `OpenSourceLicenses`).
  4. Bấm nút `Close` (`common_clear_search`) trên thanh tìm kiếm.
- **Kết quả kỳ vọng:**
  - `SettingsSearchIndex.normalizeForSearch` xử lý chính xác cả `'đ'`/`'Đ'` và ký tự có dấu (`Normalizer.Form.NFD`), trả về đúng entry theo thứ tự ưu tiên điểm khớp (`startsWith` -> `contains` -> `keywords`).
  - Khi nhập `"zzzz_khong_ton_tai"`, vùng trung tâm hiển thị icon `Icons.Rounded.SearchOff` + chuỗi `settings_search_no_results` và `settings_search_no_results_hint`.
  - Chạm vào kết quả điều hướng thẳng đến đúng `SettingsDetailDestination` (bao gồm các sub-destination như `OfflineModelHub`, `GoogleSync`, `OpenSourceLicenses` và đích đặc biệt `DeviceCapabilities`).
  - Bấm `Close` xóa sạch `searchQuery` và khôi phục danh sách 4 nhóm menu ban đầu.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay luồng gõ từng từ khóa, chạm vào kết quả và xóa tìm kiếm; lưu `TC-SET-003.mp4`.
  - **Đo đạc / Công cụ:** Đối chiếu unit test `SettingsSearchIndexTest.kt` và xác nhận bằng log/UI trên thiết bị.

---

### TC-SET-004: Kiểm tra IME, `MiniPlayer` clearance và xoay màn hình / gập-mở khi đang tìm kiếm trong `SettingsListPane`
- **Màn hình / Tính năng:** `FloatingSettingsSearchBar` & insets bàn phím/MiniPlayer — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/settings/SettingsAdaptiveScreen.kt` (Route: `Screen.Settings`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Có bài hát đang tạm dừng để `isMiniPlayerVisible == true`.
  - Chạy trên Phone và thiết bị gập/Tablet có xoay màn hình tự do.
- **Các bước thực hiện:**
  1. Mở `Screen.Settings`, nhập `"playback"` vào `FloatingSettingsSearchBar` để mở bàn phím ảo (IME).
  2. Cuộn danh sách kết quả xuống item cuối cùng.
  3. Xoay thiết bị từ Portrait sang Landscape (hoặc gập/mở Foldable) khi bàn phím đang mở và `searchQuery` khác rỗng.
  4. Ẩn bàn phím và kiểm tra khoảng cách giữa thanh tìm kiếm nổi với `MiniPlayer` và `navigationBars`.
- **Kết quả kỳ vọng:**
  - `resolveFloatingBarBottomOffset` đặt thanh tìm kiếm nổi ngay trên IME khi mở phím. Khi đóng phím, thanh chỉ nhích lên trên `MiniPlayer` nếu hai thanh thật sự chồng nhau (`miniPlayerOverlapsListPane`), không bị đè hoặc cắt góc.
  - Danh sách `LazyColumn` có `bottom` padding đủ lớn (`floatingSearchBottomOffset + searchBarHeight + spacing.lg`) nên item cuối vẫn đọc/chạm được, không bị `bottomFadeBrush` che khuất thao tác.
  - Sau khi xoay màn hình / thay đổi cấu hình, `searchQuery` (`rememberSaveable`) được giữ nguyên, không văng về danh sách trống hay mất kết quả.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh mở phím, cuộn tới đáy, xoay ngang/dọc và gập/mở máy; lưu `TC-SET-004.mp4`.
  - **Đo đạc / Công cụ:** Dùng `Layout Inspector` kiểm tra `WindowInsets.ime` + `navigationBars` + `MiniPlayerHeight` không chồng lấn bounding box của `FloatingSettingsSearchBar`.

---

### TC-SET-005: Xử lý nút Back khi Detail Pane đang phóng to toàn màn hình (`isDetailExpanded`) trên Tablet
- **Màn hình / Tính năng:** Điều hướng lùi từ Detail Pane mở rộng — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/settings/SettingsAdaptiveScreen.kt` (Route: `Screen.Settings`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Tablet ở chế độ Two-Pane (`isTwoPane == true`).
- **Các bước thực hiện:**
  1. Chọn category `APPEARANCE`, bấm `OpenInFull` để đưa detail pane sang `fullscreenDetailAnchor` (`isDetailExpanded == true`).
  2. Bấm nút Back trên header detail pane (`onBackClick`).
  3. Từ `APPEARANCE`, mở sub-destination `PaletteStyle`, bấm `OpenInFull`, rồi bấm Back trên header.
- **Kết quả kỳ vọng:**
  - Ở bước 2 (`isDetailExpanded && !currentDestination.isSubDestination`): Detail pane thu về chế độ chia đôi (`paneExpansionState.animateTo(defaultAnchor)`), không thoát khỏi `Screen.Settings`.
  - Ở bước 3 (`currentDestination.isSubDestination == true`): `navigator.navigateBack(BackNavigationBehavior.PopUntilContentChange)` đưa user lùi từ `PaletteStyle` về lại `APPEARANCE` đúng lịch sử pane, không bỏ qua cấp trung gian.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay lần lượt 2 kịch bản Back trên Tablet; lưu `TC-SET-005.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra Logcat không có ngoại lệ navigation và `paneExpansionState.currentAnchor` trở về `defaultAnchor`.

---

## 2. Settings Categories & Sub-Screens

### TC-SET-006: `LIBRARY` — Loại trừ thư mục bằng `FileExplorerDialog` và đồng bộ lại thư viện
- **Màn hình / Tính năng:** Quản lý thư mục loại trừ (`FileExplorerDialog`) — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/FileExplorerBottomSheet.kt` (Route: `Screen.SettingsCategory("library")` / `Modal`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị có ít nhất 2 thư mục chứa nhạc (và nếu có thẻ nhớ ngoài để kiểm tra `availableStorages.size > 1`).
  - Đã cấp quyền đọc bộ nhớ / `READ_MEDIA_AUDIO`.
- **Các bước thực hiện:**
  1. Vào **Settings → Library → Excluded Directories** để mở `FileExplorerDialog`.
  2. Nếu có nhiều ổ lưu trữ, chuyển qua lại các tab trong `PrimaryTabRow` (`onStorageSelected`).
  3. Đi vào một thư mục chứa nhạc thử nghiệm (ví dụ `/Music/TestExclude`), gạt/chạm toggle loại trừ (`onToggleAllowed`) để chuyển trạng thái `isBlocked = true`.
  4. Bấm nút `Done` (`MediumExtendedFloatingActionButton`).
  5. Quay ra `LibraryScreen` (tab `SONGS` và `FOLDERS`) kiểm tra danh sách bài hát.
- **Kết quả kỳ vọng:**
  - `FileExplorerDialog` hiển thị đúng số lượng bài hát đệ quy (`directoryEntry.totalAudioCount`), phân biệt rõ thư mục đang bật/đang loại trừ (`isBlocked`).
  - Khi bấm `Done`, `settingsViewModel.applyPendingDirectoryRuleChanges()` được gọi, dialog đóng mượt bằng `slideOutVertically + fadeOut`.
  - Các bài hát nằm trong thư mục bị loại trừ không còn xuất hiện trong thư viện sau khi sync hoàn tất; bỏ loại trừ và bấm `Done` thì bài hát xuất hiện trở lại.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay thao tác mở `FileExplorerDialog`, đánh dấu loại trừ 1 thư mục, bấm Done và kiểm tra lại trong `LibraryScreen`; lưu `TC-SET-006.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra Room/DataStore qua log hoặc Database Inspector để xác nhận danh sách `blockedDirectories` được cập nhật nhất quán.

---

### TC-SET-007: `FileExplorerDialog` — Back hệ thống ở thư mục con, trạng thái Priming và Refresh liên tục
- **Màn hình / Tính năng:** Điều hướng nội bộ và trạng thái tải trong `FileExplorerDialog` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/FileExplorerBottomSheet.kt` (Modal)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thư viện có cấu trúc thư mục sâu >= 3 cấp; đang mở `FileExplorerDialog`.
- **Các bước thực hiện:**
  1. Bấm liên tiếp vào thư mục con đến độ sâu 3 cấp (`!isAtRoot`).
  2. Nhấn nút Back hệ thống (hoặc cử chỉ Back cạnh màn hình) 1 lần (`onDismissRequest` khi `!isAtRoot`).
  3. Bấm nút `Refresh` (`onRefresh`) ở góc phải `CenterAlignedTopAppBar` hai lần liên tiếp, đồng thời thử bấm nút `Close` (`onDismiss`) ở góc trái.
- **Kết quả kỳ vọng:**
  - Nhấn Back hệ thống khi `!isAtRoot` gọi `onNavigateUp()` lùi lên thư mục cha 1 cấp thay vì đóng dialog; chỉ khi đang ở `isAtRoot` mới đóng dialog.
  - Khi danh sách trống và `isLoading || isPriming || !isReady || !isCurrentDirectoryResolved`, UI hiển thị `ExplorerLoadingState` (`ContainedLoadingIndicator` + chuỗi `file_explorer_preparing_folders` / `file_explorer_loading_folders`), không nháy nhầm sang `ExplorerEmptyState`.
  - Nút `Close` ở TopAppBar luôn thoát dialog an toàn bất kể đang ở độ sâu nào và vẫn gọi `applyPendingDirectoryRuleChanges()` mà không crash/treo coroutine.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh đi sâu 3 cấp, dùng Back hệ thống lùi từng cấp, bấm Refresh và Close; lưu `TC-SET-007.mp4`.
  - **Đo đạc / Công cụ:** Theo dõi Logcat không có `IllegalStateException` hay trùng lặp job quét thư mục.

---

### TC-SET-008: `ArtistSettingsScreen`, `DelimiterConfigScreen` & `WordDelimiterConfigScreen` — Tách đa nghệ sĩ và Rescan
- **Màn hình / Tính năng:** Cài đặt Nghệ sĩ & Ký tự/Từ phân cách — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/ArtistSettingsScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/DelimiterConfigScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/WordDelimiterConfigScreen.kt` (Routes: `Screen.ArtistSettings`, `Screen.DelimiterConfig`, `Screen.WordDelimiterConfig`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Trong thư viện có bài hát mang tag nghệ sĩ kết hợp (ví dụ `"Artist A feat. Artist B & Artist C"`).
- **Các bước thực hiện:**
  1. Vào **Settings → Library → Artists** (`Screen.ArtistSettings`).
  2. Bật/tắt `Extract Artists from Title` và `Group by Album Artist`.
  3. Mở `DelimiterConfigScreen` (`Screen.DelimiterConfig`), thêm một delimiter mới (ví dụ `";"`), sau đó thử xóa hết tất cả các `DelimiterChip` cho đến khi chỉ còn 1 chip cuối cùng và chạm vào chip cuối cùng đó.
  4. Mở `WordDelimiterConfigScreen` (`Screen.WordDelimiterConfig`), thêm từ phân cách (ví dụ `"vs."`), sau đó bấm nút `RestartAlt` (Reset defaults) và xác nhận trên `AlertDialog`.
  5. Quay lại `ArtistSettingsScreen`, quan sát `RescanRequiredBanner` và bấm nút `Rescan`.
- **Kết quả kỳ vọng:**
  - Khi chỉ còn 1 delimiter ký tự (`uiState.artistDelimiters.size <= 1`), chip cuối ẩn nút `Close` (`canRemove = false`) và hiện Toast `delimiter_toast_at_least_one`, không cho phép danh sách delimiter ký tự rỗng.
  - Reset trên `DelimiterConfigScreen` / `WordDelimiterConfigScreen` khôi phục đúng bộ mặc định (ví dụ `UserPreferencesRepository.DEFAULT_ARTIST_DELIMITERS`) và hiện Toast xác nhận.
  - Mọi thay đổi quy tắc tách nghệ sĩ làm hiện `RescanRequiredBanner` (`AnimatedVisibility`); bấm `Rescan` chuyển nút sang trạng thái `CircularProgressIndicator` (`isResyncing = true`) và cập nhật lại danh sách nghệ sĩ sau khi hoàn tất.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay toàn bộ luồng chỉnh delimiter, reset default và bấm Rescan; lưu `TC-SET-008.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra Database Inspector bảng `artists` và `SongArtistCrossRef` phản ánh đúng tách nghệ sĩ mới.

---

### TC-SET-009: `LIBRARY` — Bộ lọc thời lượng/album, Giới hạn cache ảnh bìa, Rebuild Database & Quản lý Lyrics
- **Màn hình / Tính năng:** Lọc thư viện, Quét lại & Dữ liệu lời bài hát — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt` (Route: `Screen.SettingsCategory("library")`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thư viện có cả file âm thanh ngắn (`< 15s`), file `.lrc` đi kèm file nhạc, và ít nhất 1 bài đã từng import/lưu lyrics trong DB.
- **Các bước thực hiện:**
  1. Trong mục `LIBRARY`, kéo `SliderSettingsItem` **Min Song Duration** lên `30s`, **Min Tracks per Album** lên `2`, **Album Art Cache Limit** lên `500 MB` và thả tay (`onValueChangeFinished`).
  2. Bật `Auto Scan .lrc Files` và đổi `Lyrics Source Priority` qua `EMBEDDED_FIRST` / `API_FIRST` / `LOCAL_FIRST`.
  3. Chạm **Refresh Library** → chọn **Full Rescan** (`fullSyncLibrary()`), chờ hoàn tất và kiểm tra Toast `settings_toast_library_sync_finished`.
  4. Chạm **Rebuild Database** (`showRebuildDatabaseWarning`), xác nhận AlertDialog màu `error` (`settings_action_rebuild`).
  5. Chạm **Reset Imported Lyrics** (`showClearLyricsDialog`) và xác nhận.
- **Kết quả kỳ vọng:**
  - Các giá trị slider chỉ ghi xuống repository tại `onValueChangeFinished` (không ghi dồn khi đang kéo); sau sync, bài `< 30s` bị lọc khỏi thư viện và album có 1 bài bị ẩn khỏi danh sách album.
  - Khi đang sync (`isSyncing == true`), bấm lặp lại vào Full Sync / Rebuild bị bỏ qua an toàn (`if (isSyncing) return`), nhãn tiến trình hiển thị `settings_label_sync_full_rescan` hoặc `settings_label_sync_rebuilding` và tự ẩn kèm Toast khi kết thúc.
  - `Reset Imported Lyrics` gọi `playerViewModel.resetAllLyrics()` xóa sạch lyrics đã import trong `LyricsDao`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay thao tác chỉnh slider, chạy Full Rescan, Rebuild Database và Reset Lyrics; lưu `TC-SET-009.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `DebugPerformanceReport` mục `library` và `timings["full_scan"]` sau khi quét lại.

---

### TC-SET-010: `APPEARANCE` — Ngôn ngữ, Chủ đề Sáng/Tối, Smooth Corners, Blur, NavBar & Launch Tab
- **Màn hình / Tính năng:** Cài đặt Giao diện — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt` (Route: `Screen.SettingsCategory("appearance")`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Có ít nhất 1 bài hát đang phát hoặc tạm dừng có ảnh bìa màu sắc rõ rệt để quan sát `ThemePreference` và `CarouselStyle`.
- **Các bước thực hiện:**
  1. Vào **Settings → Appearance**.
  2. Đổi **App Language** (`AppLanguage`) sang tiếng Việt (hoặc tiếng Anh) và quan sát màn hình khởi tạo lại (`(context as? Activity)?.recreate()`).
  3. Đổi **App Theme** giữa `LIGHT`, `DARK`, `FOLLOW_SYSTEM`.
  4. Bật/tắt **Smooth Corners** (`useSmoothCorners`), **Disable Blur All Over** (`disableBlurAllOver`), **Show Scrollbar** (`showScrollbar`).
  5. Chuyển **Player Theme** giữa `ALBUM_ART` và `DYNAMIC`; đổi **Carousel Style** giữa `NO_PEEK` và `ONE_PEEK`; đổi **Collage Pattern** & **Auto Rotate Patterns**.
  6. Chuyển **Nav Bar Style** (`DEFAULT` / `FULL_WIDTH`), **Compact Mode**, **Default Launch Tab** (`HOME` / `SEARCH` / `LIBRARY`), **Library Navigation Mode** (`TAB_ROW` / `COMPACT_PILL`), và bật **Immersive Lyrics** kèm chọn **Auto-Hide Delay** (`3000`..`6000`).
- **Kết quả kỳ vọng:**
  - Đổi ngôn ngữ gọi `recreate()` và toàn bộ chuỗi UI cập nhật sang ngôn ngữ mới ngay lập tức mà không mất trang Settings hiện tại hoặc làm gián đoạn nhạc đang phát.
  - Bật `Disable Blur All Over` tắt hiệu ứng blur nền ở `UnifiedPlayerSheetV2` và các overlay liên quan.
  - Chuyển `NavBarStyle`, `LaunchTab`, `LibraryNavigationMode` và `CarouselStyle` phản ánh chính xác khi quay ra màn hình chính / mở `FullPlayerContent` / khởi động lại app.
  - Khi bật `useNavigationRail` trên Tablet, ghi chú `settings_navbar_tablet_note` hiển thị rõ ràng trong mục `appearance_navigation_bar`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay chuyển đổi theme/ngôn ngữ/NavBar/Carousel và mở FullPlayer kiểm chứng; lưu `TC-SET-010.mp4`.
  - **Đo đạc / Công cụ:** Xác nhận giá trị lưu bền vững trong `ThemePreferencesRepository` / `UserPreferencesRepository` sau khi force-stop và mở lại app.

---

### TC-SET-011: `PaletteStyleSettingsScreen` — Xem trước 8 kiểu `AlbumArtPaletteStyle` và 4 mức `ThemeContrastLevel` kèm nút `Apply`
- **Màn hình / Tính năng:** Cài đặt Bảng màu & Độ tương phản — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/PaletteStyleSettingsScreen.kt` (Route: `Screen.PaletteStyle` / `SettingsDetailDestination.PaletteStyle`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đang có bài hát hiện hành (`currentSong != null`) có ảnh bìa màu bão hòa cao; **Player Theme** đặt ở `ALBUM_ART`.
- **Các bước thực hiện:**
  1. Vào **Settings → Appearance → Album Art Palette Style** (`Screen.PaletteStyle`).
  2. Quan sát trạng thái ban đầu của nút `Apply` (`applyEnabled = hasPendingChanges`).
  3. Chạm lần lượt qua cả 8 ô màu trong lưới 4x2 (`CONTENT`, `FIDELITY`, `TONAL_SPOT`, `VIBRANT`, `EXPRESSIVE`, `FRUIT_SALAD`, `MONOCHROME`, `NEUTRAL`).
  4. Chạm lần lượt qua 4 mức độ tương phản `ThemeContrastLevel`: `SYSTEM`, `STANDARD`, `MEDIUM`, `HIGH` trong `PaletteContrastSelector`.
  5. Thử thoát bằng Back (`onBackClick`) khi **chưa** bấm `Apply` để kiểm tra tính chất pending preview, sau đó vào lại, chọn `EXPRESSIVE` + `HIGH` và bấm `Apply`.
- **Kết quả kỳ vọng:**
  - Khi chưa thay đổi so với DataStore, nút `Apply` ở trạng thái disabled; ngay khi chọn style hoặc contrast mới, nút `Apply` bật sáng và `MiniFullPlayerSkeletonPreview` + thẻ mô tả cập nhật màu tức thì theo `styleSchemes[pendingStyle]`.
  - Badge pill cạnh `PaletteContrastSelector` hiển thị đúng tóm tắt từ `contrastSummaryText(selectedLevel, systemContrastLevel)`.
  - Nếu thoát khi chưa bấm `Apply`, cài đặt thật trong `ThemePreferencesRepository` không bị ghi đè; khi bấm `Apply`, `setAlbumArtPaletteSettings` lưu cả style và contrast, cập nhật màu `FullPlayerContent` ngay lập tức.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cả 2 màn hình Phone (1 cột) và Tablet (2 cột: `MiniFullPlayerSkeletonPreview` bên trái, `controlsCard` bên phải); lưu `TC-SET-011.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra tỷ lệ tương phản trên mức `HIGH` bằng Accessibility Scanner hoặc công cụ đo contrast.

---

### TC-SET-012: Đo hiệu năng chuyển nhanh 8 biến thể `PaletteSwatchSquare` và morph hình dạng `PaletteContrastSelector`
- **Màn hình / Tính năng:** Hiệu năng tổng hợp bảng màu & motion M3E — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/PaletteStyleSettingsScreen.kt` (Route: `Screen.PaletteStyle`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Bản build **`benchmark` hoặc `release`** (`isDebuggable = false`, `com.theveloper.pixelplay`).
  - Có bài hát hiện hành với ảnh bìa độ phân giải >= 1500x1500 px.
- **Các bước thực hiện:**
  1. Mở `PaletteStyleSettingsScreen` và chờ `extractedSeedColor` hoàn tất.
  2. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  3. Chạm nhanh liên tiếp qua 8 ô `PaletteSwatchSquare` (mỗi ô cách ~250ms) để kích hoạt `fastSpatialSpec()` morph góc từ hình tròn sang `16.dp`/`12.dp` và biên `2.dp`.
  4. Chạm nhanh qua 4 nút `ThemeContrastLevel` (`50.dp` ↔ `14.dp`, `defaultEffectsSpec()` cho màu).
  5. Thu thập `framestats`.
- **Kết quả kỳ vọng:**
  - Tất cả 8 `styleSchemes` được tổng hợp từ `resolvedSeed` trong `remember(...)` mà không giải mã lại ảnh bìa trên Main Thread; FPS đạt `>= 58fps` (60Hz) hoặc `>= 115fps` (120Hz), P95 frame time `<= 16.6ms`/`8.3ms`, `Janky frames < 2%`.
  - Độ trễ phản hồi thị giác khi chạm ô màu `<= 100ms`, không có khung hình đứng khi chuyển đổi từ `MONOCHROME` sang `EXPRESSIVE` hay `HIGH` contrast.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering" (On screen as bars) và "Show taps"; lưu `TC-SET-012.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> thực hiện thao tác -> `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-SET-012_gfxinfo.txt`; xuất thêm `TC-SET-012.perfetto-trace`.

---

### TC-SET-013: `PLAYBACK` & `BEHAVIOR` — ReplayGain, Crossfade, Hi-Fi Mode, Pin & Cử chỉ tương tác
- **Màn hình / Tính năng:** Cài đặt Phát nhạc & Hành vi — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt` (Routes: `Screen.SettingsCategory("playback")`, `Screen.SettingsCategory("behavior")`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Kiểm tra trên thiết bị hỗ trợ Hi-Fi (`hiFiModeDeviceSupported == true`) và ghi nhận hành vi nếu thử thêm máy không hỗ trợ (`hiFiModeDeviceSupported == false`).
- **Các bước thực hiện:**
  1. Vào **Settings → Playback**.
  2. Thử bật/tắt `Keep Playing in Background`, chạm mục `Battery Optimization` (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` / Toast nếu đã tắt tối ưu pin).
  3. Bật `ReplayGain`, quan sát mục con `Gain Mode` (`Track` / `Album`) trượt mở bằng `AnimatedVisibility`, chọn `Album`, sau đó tắt `ReplayGain`.
  4. Chỉnh `Cast Autoplay`, `Pause on Volume Zero`, `Resume on Headset Reconnect`, bật `Crossfade` và kéo slider `Crossfade Duration` (`1s`..`12s`), bật `Hi-Fi Mode` (nếu thiết bị hỗ trợ), `Persistent Shuffle`, `Show Queue History`.
  5. Vào **Settings → Behavior**, bật/tắt `Folder Back Gesture Navigation`, `Tap Background Closes Player`, `Haptic Feedback`.
- **Kết quả kỳ vọng:**
  - Khi tắt `ReplayGain` hoặc tắt `Crossfade`, các tùy chọn phụ thuộc (`Gain Mode`, `Crossfade Duration`) ẩn gọn gàng; trên thiết bị `hiFiModeDeviceSupported == false`, switch `Hi-Fi Mode` bị disable và hiển thị subtitle `settings_hifi_mode_unsupported_subtitle`.
  - Tắt `Haptic Feedback` làm ngừng rung phản hồi ở các thao tác UI sử dụng `LocalAppHapticsConfig`.
  - Tất cả cấu hình được giữ nguyên sau khi thoát app và mở lại.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay màn hình thao tác qua `PLAYBACK` và `BEHAVIOR`; lưu `TC-SET-013.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra giá trị lưu trong `UserPreferencesRepository` và đối chiếu `DebugPerformanceReport` mục `playback` (`hiFiEnabled`, `crossfadeEnabled`, `replayGainEnabled`).

---

### TC-SET-014: `DEVELOPER` & `ExperimentalSettingsScreen` — Chuỗi phụ thuộc FullPlayer Tweaks, Album Art Quality & Test Crash
- **Màn hình / Tính năng:** Cài đặt Nhà phát triển & Thử nghiệm — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/ExperimentalSettingsScreen.kt` (Routes: `Screen.SettingsCategory("developer")`, `Screen.Experimental`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang ở `Screen.SettingsCategory("developer")`.
- **Các bước thực hiện:**
  1. Mở **Experimental Settings** (`Screen.Experimental`).
  2. Bật `Use Animated Lyrics`, bật tiếp `Lyrics Blur` và kéo slider `Lyrics Blur Strength` (`0.1f..2.0f`).
  3. Trong Step 1: Tắt `Delay Everything`, bật riêng `Delay Album Carousel`, bật Step 2 `Use Placeholders`, kiểm tra Step 3 chuyển sang trạng thái mở khóa (`canUseTriggerMode == true`).
  4. Chuyển qua lại `Threshold` (`appearThresholdPercent`, `Apply Placeholders on Close`, `closeThresholdPercent`) và `Drag Release` (`switchOnDragRelease`), bật `Transparent Placeholders`.
  5. Cuộn xuống mục `Album Art Resolution` và chọn qua `LOW`, `MEDIUM`, `HIGH`, `ORIGINAL`.
  6. Quay lại `DEVELOPER`, kiểm tra mục `Reset Setup Flow` (chỉ kiểm tra điều hướng về `SetupScreen`, không làm mất nhạc) và trên bản test kiểm tra `Trigger Test Crash` kích hoạt `CrashReportDialog` ở lần mở lại.
- **Kết quả kỳ vọng:**
  - Các mục con chỉ mở khóa/hiển thị đúng logic điều kiện (`useAnimatedLyrics -> animatedLyricsBlurEnabled -> animatedLyricsBlurStrength`; `isAnyDelayEnabled && placeholdersEnabled -> canUseTriggerMode`; `!switchOnDragRelease -> sliders ngưỡng %`).
  - Chọn `AlbumArtQuality` cập nhật highlight `primaryContainer` và icon `Check` đúng dòng được chọn; độ phân giải ảnh bìa trong `FullPlayerContent` thay đổi tương ứng.
  - Bấm `Reset Setup Flow` đưa ứng dụng về cổng `SetupScreen`; bấm `Trigger Test Crash` ghi nhận log crash để `CrashReportDialog` hiển thị khi khởi động lại.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay từ `DEVELOPER` vào `ExperimentalSettingsScreen` thao tác các bước 1–3; lưu `TC-SET-014.mp4`.
  - **Đo đạc / Công cụ:** Ghi log/verify DataStore key cho `FullPlayerLoadingTweaks` và `AlbumArtQuality`.

---

### TC-SET-015: `DEVELOPER` — Tái tạo bảng màu hàng loạt (`Regenerate All Palettes`) & theo từng bài trên thư viện lớn
- **Màn hình / Tính năng:** Tái tạo bảng màu ảnh bìa hàng loạt & đơn lẻ — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt` (Route: `Screen.SettingsCategory("developer")`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Bản build **`benchmark` hoặc `release`** (`isDebuggable = false`, `com.theveloper.pixelplay`).
  - Thư viện có tối thiểu >= 500 bài hát / >= 100 album có ảnh bìa (trong đó có ảnh bìa độ phân giải cao).
- **Các bước thực hiện:**
  1. Vào **Settings → Developer → Maintenance**.
  2. Chạm **Choose Song** (`PaletteRegenerateSongSheetContent`), gõ từ khóa tìm kiếm vào `OutlinedTextField`, chạm chọn 1 bài để tái tạo đơn lẻ.
  3. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  4. Chạm **Regenerate All** (`showRegenerateAllPalettesDialog`), bấm **Regenerate** trên `AlertDialog`.
  5. Quan sát `LinearWavyProgressIndicator` và bộ đếm `paletteBulkCompletedCount / paletteBulkTotalCount` chạy hết toàn bộ danh sách, đồng thời thử xoay nhẹ danh sách nền hoặc quan sát animation sóng.
- **Kết quả kỳ vọng:**
  - Tiến trình bulk palette cập nhật liên tục (`0 -> N`), dialog khóa dismiss (`!isPaletteBulkRegenerateRunning`) để tránh hủy ngang không đồng bộ, `LinearWavyProgressIndicator` chuyển động mượt mà (`FPS >= 55fps` trên 60Hz, không khựng Main Thread / không ANR).
  - `MainThreadStallMonitor` (nếu bật) không ghi nhận frame stall vượt ngưỡng nghiêm trọng (> 200ms) trong lúc extract màu hàng loạt.
  - Hoàn tất hiển thị đúng Toast `settings_toast_regenerated_palettes_all` (hoặc `partial` nếu có ảnh lỗi).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering", quay từ lúc bấm `Regenerate All` đến khi hiện Toast hoàn tất; lưu `TC-SET-015.mp4`.
  - **Đo đạc / Công cụ:** Thu `TC-SET-015_gfxinfo.txt` và bật Advanced Diagnostics (`MainThreadStallMonitor`) trong `Device capabilities` để xuất `DebugPerformanceReport_TC-SET-015.json`.

---

### TC-SET-016: `SettingsCategoryScreen` — Bộ chặn chạm khi chuyển trang (`isTransitioning`) và đồng bộ `CollapsibleCommonTopBar`
- **Màn hình / Tính năng:** Cử chỉ cuộn & TopBar thu gọn — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt` (Route: `Screen.SettingsCategory/{categoryId}`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Mở `SettingsCategoryScreen` trên Phone (`embeddedInPane == false`).
- **Các bước thực hiện:**
  1. Từ `SettingsScreen`, chạm nhanh vào `APPEARANCE` và ngay lập tức (< 150ms) chạm liên tiếp vào vị trí công tắc đầu tiên khi màn hình vẫn đang chạy transition `AOSP_TRANSITION_DURATION`.
  2. Sau khi mở hoàn toàn, vuốt lên nhanh vừa đủ để `topBarHeight` dừng ở khoảng giữa `minTopBarHeightPx` và `maxTopBarHeightPx` rồi thả tay ngay.
  3. Vuốt xuống hết cỡ để mở rộng TopBar, sau đó xoay màn hình (hoặc thay đổi kích thước cửa sổ).
- **Kết quả kỳ vọng:**
  - Trong khoảng `AOSP_TRANSITION_DURATION`, overlay `pointerInput` chặn chạm nhầm lên công tắc, sau khi hết delay `isTransitioning = false` thì thao tác chạm hoạt động ngay lập tức, không bị khóa chết màn hình.
  - Khi thả tay ở trạng thái cuộn lửng, `LaunchedEffect(lazyListState.isScrollInProgress)` tự động snap/animate `topBarHeight` về `maxTopBarHeightPx` (nếu đang ở đầu list và quá nửa) hoặc `minTopBarHeightPx`, không bao giờ kẹt nửa chừng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh bấm nhanh lúc transition và thả tay nửa chừng khi cuộn TopBar; lưu `TC-SET-016.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra bằng mắt thường và `Layout Inspector` xem `CollapsibleCommonTopBar` về đúng height min/max.

---

## 3. AI Integration & Offline Model Hub

### TC-SET-017: `AI_INTEGRATION` — Chuyển đổi các `AiProvider`, API Key, Base URL, Tham số sinh & Nhật ký AI
- **Màn hình / Tính năng:** Cài đặt tích hợp AI — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/data/ai/provider/AiProvider.kt`, `app/src/main/java/com/theveloper/pixelplay/data/ai/provider/GenericOpenAiClient.kt` (Route: `Screen.SettingsCategory("ai")`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Có ít nhất 1 API key hợp lệ (hoặc key giả để kiểm thử báo lỗi fetch model) cho Gemini / Groq / DeepSeek / OpenAI / Custom.
- **Các bước thực hiện:**
  1. Vào **Settings → AI Integration**.
  2. Chọn lần lượt `AiProvider`: `ANDROID_AICORE`, `OFFLINE_GGUF`, `GEMINI`, `DEEPSEEK`, `GROQ`, `MISTRAL`, `OPENAI`, `CUSTOM`.
  3. Với `CUSTOM` (`hasConfigurableUrl == true`), nhập `Custom Base URL` và API key; với `GEMINI`/`GROQ`/`DEEPSEEK`/`MISTRAL`/`OPENAI`, nhập API key và quan sát quá trình load danh sách model qua `SearchableModelSelector`.
  4. Chỉnh `Safe Token Limit`, `AiSystemPromptItem` (sửa prompt và bấm `Reset` về `DEFAULT_SYSTEM_PROMPT`), các thanh trượt `Temperature` (`0.0..2.0`), `Top-P`, `Top-K`, `Max Tokens`, `Presence/Frequency Penalty`, `Sample Size` (`10..120` bài), `Digest Detail` (`safe`/`full`), `Include Extended Fields`.
  5. Mở rộng mục `AI Activity Log`, xem các log theo ngày (`AiUsageDateHeader`) và bấm `Clear Logs`.
- **Kết quả kỳ vọng:**
  - Khi chọn `ANDROID_AICORE` hoặc `OFFLINE_GGUF` (`requiresApiKey == false`), mục `Credentials` và `Model Selection` tự động ẩn; chỉ `CUSTOM` mới hiển thị thêm mục `Base URL`.
  - Nhập API key hợp lệ hiển thị `CircularProgressIndicator` rồi danh sách model trong `SearchableModelSelector`; nhập key sai hiển thị hộp lỗi `errorContainer` (`modelsFetchError`) mà không crash.
  - Bấm `Clear Logs` xóa sạch lịch sử trong `AiUsageDao` và đặt lại tổng token prompt/output/thought về `0`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay quá trình chuyển giữa các `AiProvider`, nhập URL/Key, mở rộng `AI Activity Log` và xóa log; lưu `TC-SET-017.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `KeystoreSecretStore` / `AiPreferencesRepository` lưu trữ an toàn và bảo toàn từng API key riêng theo từng provider.

---

### TC-SET-018: `AiPlaylistSheet` — Tạo Playlist bằng AI, kiểm tra nút Generate & xử lý lỗi Retry
- **Màn hình / Tính năng:** Tạo Playlist AI (`AiPlaylistSheet`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/AiPlaylistSheet.kt` (Modal từ `HomeScreen` / `CreatePlaylistScreen` / `PlaylistCreationDialogs.kt`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thư viện có >= 20 bài hát với metadata thể loại/nghệ sĩ đa dạng.
  - Đã cấu hình 1 nhà cung cấp AI (ví dụ `GEMINI` hoặc `ANDROID_AICORE` / `OFFLINE_GGUF`).
- **Các bước thực hiện:**
  1. Mở `AiPlaylistSheet`.
  2. Để trống ô `prompt`, kiểm tra trạng thái nút `Generate`.
  3. Nhập `minLength = "5"`, `maxLength = "12"`, nhập prompt (ví dụ `"Nhạc chill nhẹ nhàng buổi tối"`), bấm giữ và thả nút `Generate` (`buttonScale` / `buttonCornerRadius`).
  4. Kiểm thử thêm 1 lượt khi tắt mạng (với Cloud AI) để kích hoạt trạng thái `error != null`, sau đó bật mạng lại và chạm vào thẻ lỗi (`onRetry`).
- **Kết quả kỳ vọng:**
  - Khi `prompt.isBlank()`, nút `Generate` ở trạng thái disabled (`surfaceContainerHighest`).
  - Khi bấm `Generate`, nút co nhẹ (`scale = 0.92f`, bo góc `24.dp`), icon `AutoAwesome` xoay và phóng nhẹ trong khi hiển thị `CircularProgressIndicator` + `status`.
  - Khi thành công (`isSuccess == true`), tiêu đề đổi sang `ai_playlist_headline_perfect`, thẻ `tertiaryContainer` hiện thông báo kết quả, nút chuyển thành `Ready to Play` và playlist được tạo trong thư viện.
  - Khi lỗi mạng/API, thẻ `errorContainer` hiển thị nội dung lỗi kèm dòng `Tap to retry`; chạm vào gọi `onRetry` chạy lại đúng yêu cầu.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cả luồng thành công và luồng lỗi → chạm retry; lưu `TC-SET-018.mp4`.
  - **Đo đạc / Công cụ:** Theo dõi `AiHandler` / `AiPlaylistGenerator` trong Logcat và bảng `ai_usage` cập nhật token sau khi sinh playlist.

---

### TC-SET-019: `OfflineModelHubScreen` — Kiểm tra Android AICore (NPU) & Tải mô hình GGUF đề xuất (Pause/Resume/Delete)
- **Màn hình / Tính năng:** Trung tâm Mô hình AI Offline (`OfflineModelHubScreen`) — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/OfflineModelHubScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/data/ai/offline/AndroidAiCoreEngine.kt`, `app/src/main/java/com/theveloper/pixelplay/data/ai/offline/ModelDownloadService.kt` (Route: `Screen.OfflineModelHub` / `SettingsDetailDestination.OfflineModelHub`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Kết nối Wi-Fi ổn định và còn đủ dung lượng trống theo yêu cầu của một mô hình trong `OfflineModelCatalog.recommendedModels`.
  - Chạy trên thiết bị có hoặc không có Android AICore để đối chiếu nhánh hiển thị.
- **Các bước thực hiện:**
  1. Mở **Settings → AI Integration → On-Device AI Hub** (`Screen.OfflineModelHub`).
  2. Trên `AndroidAiCoreStatusCard`, bấm **Check NPU** (`checkAiCoreSupport`); nếu trạng thái là `DOWNLOADABLE` bấm **Download System Model**, nếu `AVAILABLE` bấm **Warmup & Inspect** rồi bấm **Activate AICore**.
  3. Trên card một mô hình trong `recommendedModels`, bấm **Download** (`startOrResumeDownload`).
  4. Khi `ModelDownloadState.Downloading` đạt khoảng 15–30%, bấm **Pause** (`pauseDownload`), đợi 3 giây rồi bấm **Resume** (`startOrResumeDownload`) cho đến khi `Completed`.
  5. Kiểm tra `ModelStatusBadge` chuyển sang `Downloaded`, sau đó thử xóa một mô hình chưa cần dùng bằng nút **Delete**.
- **Kết quả kỳ vọng:**
  - `AndroidAiCoreStatusCard` cập nhật chính xác trạng thái (`AVAILABLE` / `DOWNLOADABLE` / `UNAVAILABLE` / `ERROR`), thông số `baseModelName`, `aicorePackageVersion`, `tokenLimit`, `lastInferenceDurationMs` và `deviceModel • socHardware • androidVersion`.
  - Quá trình tải `ModelDownloadService` hiển thị `%`, dung lượng MB đã tải/tổng MB, tốc độ `MB/s`, thanh `LinearProgressIndicator`; bấm `Pause` chuyển sang `ModelDownloadState.Paused` và bấm `Resume` tải tiếp từ phần đã tải thay vì tải lại từ 0%.
  - Khi xóa mô hình đang là `activeOfflineModelId`, `OfflineModelHubViewModel.deleteModel` tự unload khỏi RAM và gọi `clearActiveOfflineModel()`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay tương tác với card AICore và chu trình Download → Pause → Resume → Complete của mô hình GGUF; lưu `TC-SET-019.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra thông báo foreground của `ModelDownloadService` trong thanh notification và file lưu tại thư mục model offline.

---

### TC-SET-020: `CustomModelImporter` & `HardwareCheckDialog` — Import tệp `.gguf` tùy chọn và chạy 4 bước Dry-Run Benchmark
- **Màn hình / Tính năng:** Import mô hình GGUF ngoài & Cổng kiểm tra phần cứng (`HardwareCheckDialog`) — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/OfflineModelHubScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/HardwareCheckDialog.kt`, `app/src/main/java/com/theveloper/pixelplay/data/ai/offline/CustomModelImporter.kt`, `app/src/main/java/com/theveloper/pixelplay/data/ai/offline/ModelBenchmarkRunner.kt` (Route: `Screen.OfflineModelHub`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Chuẩn bị sẵn trên bộ nhớ máy một tệp `.gguf` nhỏ hợp lệ (ví dụ Qwen/Llama <= 1 GB) trên thiết bị ARM64 (`is64Bit == true`) còn đủ dung lượng trống (`FileSize + 1.5 GB`).
- **Các bước thực hiện:**
  1. Trong `OfflineModelHubScreen`, cuộn xuống `CustomModelPickerCard` và bấm nút chọn tệp `.gguf` (`OpenDocument`).
  2. Chọn tệp `.gguf` hợp lệ, quan sát trạng thái `Validating` → `Copying` (`progressPercent`, MB đã chép) → tự động mở `HardwareCheckDialog`.
  3. Nếu thiết bị rơi vào `StaticHardwareEvalResult.Warning` (`RequireUserRiskConfirmation`), đọc cảnh báo và bấm `Accept Risk & Run` (`confirmRiskAndRunDryRun`).
  4. Chờ `ModelBenchmarkRunner` hoàn thành 4 bước (kiểm tra phần cứng, kiểm tra GGUF header, tải mô hình với context 512 tokens, sinh 16 tokens từ prompt `"Hello"`).
  5. Khi hiện `BenchmarkStepState.Completed`, bấm **Activate Model** (`activateVerifiedModel`).
- **Kết quả kỳ vọng:**
  - Tệp được xác thực magic header GGUF trước khi copy vào `filesDir/ai_models/custom/`.
  - Sau khi copy xong, `HardwareCheckDialog` mở tự động (`openHardwareCheckDialog(state.model)`), hiển thị `Step 1/4`..`4/4` qua `LinearProgressIndicator`.
  - Trạng thái `Completed` hiển thị tốc độ (`tokensPerSecond` tok/s), `ramDeltaMb`, `ggufVersion`, `tensorCount`.
  - Bấm `Activate Model` gán `AiProvider.OFFLINE_GGUF`, lưu tốc độ benchmark, đánh dấu `hardwarePassed = true` và badge trên card chuyển thành `Active` (`primary`).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay từ lúc bấm chọn tệp `.gguf` qua SAF đến hết `HardwareCheckDialog` và bấm `Activate Model`; lưu `TC-SET-020.mp4`.
  - **Đo đạc / Công cụ:** Ghi lại log `ModelBenchmarkRunner` / `LlamaEngine` và giá trị `offlineLastBenchmarkSpeed` trong `AiPreferencesRepository`.

---

### TC-SET-021: Đo tiêu hao RAM & hiệu năng `LlamaEngine` khi benchmark 16 tokens, chỉnh `threadsCount`/`useGpu` và Unload RAM
- **Màn hình / Tính năng:** Runtime LLM Offline (`LlamaEngine` & `OfflineRuntimeConfigCard`) — `app/src/main/java/com/theveloper/pixelplay/data/ai/offline/LlamaEngine.kt`, `app/src/main/java/com/theveloper/pixelplay/data/ai/offline/ModelBenchmarkRunner.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/OfflineModelHubScreen.kt` (Route: `Screen.OfflineModelHub`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Bản build **`benchmark` hoặc `release`** (`isDebuggable = false`, `com.theveloper.pixelplay`).
  - Thiết bị tầm trung 4–6 GB RAM (ARM64), đã tải hoặc import sẵn 1 mô hình GGUF phù hợp.
- **Các bước thực hiện:**
  1. Trong `OfflineRuntimeConfigCard`, thử đặt `Threads` = `4` (và đối chiếu ở lần chạy 2 với `useGpu = true` nếu hỗ trợ).
  2. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` ngay trước khi mở `HardwareCheckDialog`.
  3. Chạy `HardwareCheckDialog` trên mô hình GGUF, quan sát chuyển động của `CircularProgressIndicator` / `LinearProgressIndicator` qua 4 bước benchmark, ghi nhận giá trị `tokensPerSecond`, `ramDeltaMb`, và trạng thái `triggeredCriticalTrim`, rồi thu `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-SET-021_gfxinfo.txt`.
  4. Mở `AiPlaylistSheet` tạo 1 playlist bằng mô hình offline vừa kích hoạt để nạp mô hình vào RAM (`isModelLoadedInRam == true`).
  5. Quay lại `OfflineModelHubScreen`, bấm nút **Unload RAM** (`unloadModelFromRamNow`) trên `DeviceHardwareSummaryCard`.
- **Kết quả kỳ vọng:**
  - Trong lúc `ModelBenchmarkRunner` và `LlamaEngine` chạy trên background dispatcher, UI `HardwareCheckDialog` vẫn mượt (`>= 55fps` trên 60Hz, P95 frame time `<= 16.6ms`, `Janky frames < 2%`, thanh tiến trình không đứng khung, không ANR).
  - Sau khi hoàn tất dry-run benchmark, test context được giải phóng sạch sẽ; khi bấm **Unload RAM**, `isModelLoadedInRam` trở về `false` và `availableRamGb` trên `DeviceHardwareSummaryCard` phục hồi rõ rệt.
  - Không xảy ra OOM crash (`OutOfMemoryError`); nếu gặp `TRIM_MEMORY_RUNNING_CRITICAL`, `ModelBenchmarkRunner` báo `BlockedOrFailed` hoặc cảnh báo thay vì để hệ điều hành kill app đột ngột.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps" + "Profile HWUI rendering", quay từ lúc chạy benchmark đến khi tạo playlist offline và bấm Unload RAM; lưu `TC-SET-021.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước khi mở `HardwareCheckDialog` và thu `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-SET-021_gfxinfo.txt`; đồng thời theo dõi `adb shell dumpsys meminfo com.theveloper.pixelplay` trước load, khi đang load trong RAM, và sau khi bấm `Unload RAM`; xuất `TC-SET-021.perfetto-trace`.

---

### TC-SET-022: Edge case trong `OfflineModelHubScreen` — Tệp không phải `.gguf` / hỏng header, thiếu bộ nhớ trống, hủy `HardwareCheckDialog` giữa chừng
- **Màn hình / Tính năng:** Xử lý ngoại lệ Import & Benchmark AI Offline — `app/src/main/java/com/theveloper/pixelplay/data/ai/offline/CustomModelImporter.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/HardwareCheckDialog.kt` (Route: `Screen.OfflineModelHub`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Chuẩn bị 1 tệp `.txt` hoặc `.mp3` đổi tên giả thành `fake_model.gguf` (không có GGUF magic header), và 1 tệp `.gguf` hợp lệ.
- **Các bước thực hiện:**
  1. Chọn tệp `.mp3` nguyên bản (không phải đuôi `.gguf`) qua `CustomModelPickerCard`.
  2. Chọn tệp `fake_model.gguf` (đúng đuôi nhưng sai magic header).
  3. Kiểm tra tình huống `freeStorageBytes < FileSize + 1.5 GB` (nếu có thể tạo file lớn hơn dung lượng trống).
  4. Chạy `HardwareCheckDialog` với tệp `.gguf` thật, ngay khi đang ở bước `RunningStep` (tải/sinh token), bấm nút `Close` (`onDismiss`) hoặc chạm ra ngoài dialog.
- **Kết quả kỳ vọng:**
  - Trường hợp 1 & 2 bị chặn ngay ở bước `Validating` với thẻ lỗi `CustomImportState.Failed` (`errorContainer`) giải thích rõ lý do, không chép tệp rác vào `filesDir/ai_models/custom/`.
  - Nếu copy dở hoặc thiếu dung lượng, không để sót file `.tmp` mồ côi chiếm bộ nhớ.
  - Khi đóng `HardwareCheckDialog` giữa chừng, `dismissHardwareDialog()` hủy `benchmarkJob` ngay lập tức, đặt lại `_benchmarkState = Idle`, không bị rò rỉ tiến trình native hoặc bật lại dialog sau khi đã đóng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cả 3 kịch bản từ chối file và hủy benchmark giữa chừng; lưu `TC-SET-022.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra thư mục `filesDir/ai_models/custom/` không còn tệp `.tmp` sau các lần lỗi/hủy.

---

## 4. Backup / Restore (`.pxpl`) & Google Drive Sync

### TC-SET-023: Export tệp `.pxpl` có chọn lọc từ 12 `BackupSection` qua `BackupSectionSelectionDialog`
- **Màn hình / Tính năng:** Sao lưu dữ liệu `.pxpl` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/data/backup/BackupManager.kt`, `app/src/main/java/com/theveloper/pixelplay/data/backup/model/BackupSection.kt` (Route: `Screen.SettingsCategory("backup_restore")`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Ứng dụng có sẵn dữ liệu ở nhiều module: playlist, favorites, lyrics đã lưu, search history, transition rules, equalizer preset, engagement stats, AI usage logs.
- **Các bước thực hiện:**
  1. Vào **Settings → Backup & Restore**.
  2. Đọc và thử bấm nút `Close` trên `BackupInfoNoticeCard` (nếu đang hiện) để xác minh ẩn thẻ thông báo.
  3. Bấm **Select & Export** (`showExportDataDialog = true`) để mở `BackupSectionSelectionDialog`.
  4. Thử bấm **Deselect All**, sau đó **Select All**, rồi bỏ chọn 2 module (ví dụ `SEARCH_HISTORY`, `AI_USAGE_LOGS`) để còn 10/12 section được chọn.
  5. Bấm nút **Export** (`ExtendedFloatingActionButton`) → chọn thư mục lưu tệp `.pxpl` qua `CreateDocument`.
  6. Quan sát `BackupTransferProgressDialog` cho tới khi kết thúc.
- **Kết quả kỳ vọng:**
  - `BackupSectionSelectionDialog` liệt kê đầy đủ 12 `BackupSection` (`PLAYLISTS`, `GLOBAL_SETTINGS`, `FAVORITES`, `LYRICS`, `SEARCH_HISTORY`, `TRANSITIONS`, `ENGAGEMENT_STATS`, `PLAYBACK_HISTORY`, `QUICK_FILL`, `ARTIST_IMAGES`, `EQUALIZER`, `AI_USAGE_LOGS`), bộ đếm `X / 12` cập nhật chính xác.
  - `BackupTransferProgressDialog` không cho dismiss khi đang chạy (`dismissOnBackPress = false`, `dismissOnClickOutside = false`), hiển thị `LoadingIndicator`, `%`, `LinearWavyProgressIndicator`, tên bước và tên section đang đóng gói, duy trì tối thiểu `1500ms` (`BackupTransferDialogMinimumVisibilityMs`) tránh chớp tắt.
  - Tệp `.pxpl` được tạo hoàn chỉnh tại URI đã chọn, có header PXPL v3 ZIP hợp lệ kèm `manifest.json` và 10 tệp JSON module tương ứng; `BackupHistoryRepository` ghi nhận bản sao lưu mới.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay từ lúc mở `BackupSectionSelectionDialog`, chọn module, lưu tệp SAF đến khi `BackupTransferProgressDialog` đóng; lưu `TC-SET-023.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra cấu trúc tệp `.pxpl` vừa xuất (manifest `schemaVersion`, `appVersion`, các entry `.json`).

---

### TC-SET-024: Import tệp `.pxpl` qua `ImportFileSelectionDialog` & `BackupModuleSelectionDialog` (`RestorePlan`)
- **Màn hình / Tính năng:** Khôi phục dữ liệu từ `.pxpl` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/BackupModuleSelectionDialog.kt`, `app/src/main/java/com/theveloper/pixelplay/data/backup/BackupManager.kt` (Route: `Screen.SettingsCategory("backup_restore")`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Có sẵn tệp `.pxpl` hợp lệ từ `TC-SET-023` (và một danh sách backup gần đây trong `backupHistory`).
  - Đã thay đổi hoặc xóa một phần dữ liệu trên app (ví dụ xóa 1 playlist, đổi 1 theme setting, xóa 1 preset EQ) để đối chứng khôi phục.
- **Các bước thực hiện:**
  1. Vào **Settings → Backup & Restore**, bấm **Select & Restore** (`showImportFlow = true`) để mở `ImportFileSelectionDialog`.
  2. Kiểm tra danh sách `BackupHistoryCard` (hoặc bấm **Browse File** chọn tệp `.pxpl` qua `GetContent`).
  3. Chờ `inspectBackupFile` hoàn tất chuyển sang `BackupModuleSelectionDialog` (`ImportModuleSelectionDialog`).
  4. Kiểm tra metadata trên header card: `Created`, `App Version`, `Schema vX`, `Device`, và `entryCount` trên từng module.
  5. Chọn riêng các module cần khôi phục (ví dụ `PLAYLISTS`, `GLOBAL_SETTINGS`, `EQUALIZER`), bỏ chọn các module khác, rồi bấm **Restore Selected**.
- **Kết quả kỳ vọng:**
  - `BackupModuleSelectionDialog` hiển thị đúng các module có trong tệp `.pxpl` kèm số lượng entry (`settings_import_backup_entries`).
  - Bấm `Back` trên `BackupModuleSelectionDialog` quay lại bước chọn file (`ImportFileSelectionDialog`) mà không làm hỏng dữ liệu hiện tại.
  - Sau khi chạy xong `BackupTransferProgressDialog`, dữ liệu của các module được chọn (playlist, settings, equalizer preset) được khôi phục chính xác; các module không được tick giữ nguyên trạng thái trước đó.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay toàn bộ 2 bước chọn tệp → chọn module → chạy khôi phục → kiểm tra lại playlist/settings; lưu `TC-SET-024.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra Logcat kết quả `RestoreResult` và Database Inspector xác nhận dữ liệu đã khôi phục.

---

### TC-SET-025: `BackupFileValidator` — Từ chối tệp `.pxpl` rỗng, sai định dạng, vượt quá 50 MB, zip-bomb & path traversal
- **Màn hình / Tính năng:** Bảo mật và xác thực tệp sao lưu (`BackupFileValidator`) — `app/src/main/java/com/theveloper/pixelplay/data/backup/validation/BackupFileValidator.kt`, `app/src/main/java/com/theveloper/pixelplay/data/backup/validation/ValidationPipeline.kt` (Route: `Screen.SettingsCategory("backup_restore")`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Chuẩn bị các tệp kiểm thử giả lập trong bộ nhớ máy: (a) tệp 0 byte `empty.pxpl`, (b) tệp `.mp3`/`.txt` đổi tên thành `fake.pxpl`, (c) tệp `.pxpl` có kích thước > 50 MB (`MAX_BACKUP_SIZE_BYTES`), (d) tệp PXPL v3 ZIP chứa entry `../../evil.json` (path traversal) hoặc tỷ lệ nén > 100x (`MAX_ZIP_RATIO`).
- **Các bước thực hiện:**
  1. Mở **Import Backup → Browse File** (`ImportFileSelectionDialog`).
  2. Lần lượt chọn từng tệp (a), (b), (c), (d) để chạy qua `inspectBackupFile(uri)`.
  3. Quan sát thông báo Toast (`dataTransferEvents`) và trạng thái của `ImportFileSelectionDialog`.
- **Kết quả kỳ vọng:**
  - Cả 4 trường hợp đều bị `BackupFileValidator` / `ValidationPipeline` chặn với mã lỗi tương ứng (`FILE_EMPTY`, `FORMAT_UNKNOWN`, `FILE_TOO_LARGE`, `ZIP_PATH_TRAVERSAL`, `ZIP_ENTRY_TOO_LARGE` / `ZIP_TOO_LARGE` / tỷ lệ nén).
  - Ứng dụng không bị crash, không OOM, không ghi tệp ra ngoài thư mục đích; giao diện trở về `ImportFileSelectionDialog` ở trạng thái `isInspecting = false` cùng thông báo lỗi rõ ràng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay thử nghiệm lần lượt các tệp không hợp lệ trên `ImportFileSelectionDialog`; lưu `TC-SET-025.mp4`.
  - **Đo đạc / Công cụ:** Chạy kèm unit test `BackupReaderTest.kt` / `ContentSanitizerTest.kt` / `ManifestValidatorTest.kt` và đối chiếu log `ValidationError` trên thiết bị.

---

### TC-SET-026: `AccountsScreen` (`Screen.GoogleSync`) — Đăng nhập Google, cấp quyền Drive AppData, `Sync Now` & `Restore from Google`
- **Màn hình / Tính năng:** Đồng bộ tài khoản Google & Google Drive AppData — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/AccountsScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/data/sync/google/GoogleAccountAuthManager.kt`, `app/src/main/java/com/theveloper/pixelplay/data/sync/google/GoogleDriveAppDataClient.kt`, `app/src/main/java/com/theveloper/pixelplay/data/sync/google/GoogleSettingsSyncRepository.kt` (Route: `Screen.GoogleSync` / `SettingsDetailDestination.GoogleSync`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Build bản đã cấu hình OAuth Google Client ID (`uiState.isConfigured == true`), thiết bị có tài khoản Google và kết nối Internet.
- **Các bước thực hiện:**
  1. Vào **Settings → Backup & Restore → Google Drive Sync** (`AccountsScreen`).
  2. Bấm **Sign in with Google**, chọn tài khoản Google và hoàn tất hộp thoại cấp quyền Drive AppData (`consentLauncher`).
  3. Kiểm tra thẻ tài khoản đã đăng nhập (avatar `SmartImage`, tên, email, badge `Drive authorized`).
  4. Bật/tắt tùy chọn `Include Playlists & Favorites`, sau đó bấm **Sync Now**.
  5. Thay đổi một thiết lập cục bộ (ví dụ `NavBarStyle`), sau đó bấm **Restore from Google**, kiểm tra `RestorePreviewDialog` (Device, App Version, Date, Size, Sections) và bấm xác nhận khôi phục.
- **Kết quả kỳ vọng:**
  - Sau khi đăng nhập và cấp quyền, `SettingsSyncActionsCard` xuất hiện với đầy đủ nút `Sync Now`, `Restore`, switch `Include Playlists & Favorites` và `Auto Sync`.
  - Khi đang đồng bộ/khôi phục, `PhaseProgressRow` hiển thị tiến trình tương ứng (`state.isBusy == true`) và các nút thao tác bị khóa để tránh bấm trùng.
  - Sau `Sync Now`, `remoteBackupInfo` cập nhật thời gian và dung lượng mới nhất; sau `Restore` từ `RestorePreviewDialog`, thiết lập cục bộ quay lại đúng snapshot trên Google Drive AppData và hiện `SyncFeedbackBanner` thành công.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay từ bước chưa đăng nhập → Sign In → Sync Now → đổi setting → Restore Preview → xác nhận Restore; lưu `TC-SET-026.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra Logcat tag `GoogleDriveAppDataClient` / `GoogleSettingsSyncRepository` xác nhận HTTP 200 ở các API AppData.

---

### TC-SET-027: `GoogleSettingsSyncRepository.syncToGoogleIfChanged` & `GoogleSettingsAutoSyncWorker` — SHA-256 Deduplication & Auto-Sync
- **Màn hình / Tính năng:** Đồng bộ tự động nền & chống upload trùng lặp — `app/src/main/java/com/theveloper/pixelplay/data/sync/google/GoogleSettingsSyncRepository.kt`, `app/src/main/java/com/theveloper/pixelplay/data/sync/google/GoogleSettingsAutoSyncWorker.kt` (Route: `Screen.GoogleSync` / WorkManager)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đã đăng nhập Google Drive AppData và đã thực hiện `Sync Now` thành công ít nhất 1 lần (`lastSyncedPayloadSha256` đã có giá trị).
- **Các bước thực hiện:**
  1. Trên `AccountsScreen`, bật switch `Auto Sync` (`setAutoSyncEnabled(true)`).
  2. Không thay đổi bất kỳ cài đặt nào, kích hoạt chạy `GoogleSettingsAutoSyncWorker` (qua WorkManager `adb shell cmd jobscheduler` hoặc chờ lịch scheduler trong môi trường test).
  3. Sau đó vào `SettingsCategoryScreen("appearance")` đổi 1 cài đặt (ví dụ bật `showScrollbar`), rồi kích hoạt lại `GoogleSettingsAutoSyncWorker`.
  4. Kiểm tra thời gian cập nhật `remoteBackupInfo` trên `AccountsScreen`.
- **Kết quả kỳ vọng:**
  - Ở lần chạy 1 (không có thay đổi), `computeContentFingerprint(payloadBytes) == authManager.lastSyncedPayloadSha256()` nên `syncToGoogleIfChanged` trả về `Result.success(false)` và **không** upload file thừa lên Google Drive.
  - Ở lần chạy 2 (có thay đổi cài đặt), `syncToGoogleIfChanged` phát hiện fingerprint mới, upload snapshot cập nhật (`Result.success(true)`) và cập nhật `lastSyncedPayloadSha256`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay lại trạng thái `Auto Sync` trước và sau khi worker chạy; lưu `TC-SET-027.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb shell dumpsys jobscheduler` / WorkManager inspector + đối chiếu unit test `GoogleSettingsSyncRepositoryTest.kt` và `GoogleSettingsAutoSyncWorkerTest.kt`.

---

### TC-SET-028: `AccountsScreen` & `GoogleSettingsAutoSyncWorker` — Xử lý thiếu OAuth Config, lỗi `401 Unauthorized` & mất mạng khi đồng bộ
- **Màn hình / Tính năng:** Xử lý ngoại lệ Google Drive Sync — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/AccountsScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/data/sync/google/GoogleSettingsSyncRepository.kt`, `app/src/main/java/com/theveloper/pixelplay/data/sync/google/GoogleSettingsAutoSyncWorker.kt` (Route: `Screen.GoogleSync`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Tài khoản đang đăng nhập Google Sync (kịch bản B/C), hoặc bản build chưa cấu hình Google OAuth (`!uiState.isConfigured` cho kịch bản A).
- **Các bước thực hiện:**
  1. (Kịch bản A - `!uiState.isConfigured`): Mở `AccountsScreen` và kiểm tra nút `Sign in with Google` và thẻ `GoogleConfigNoticeCard`.
  2. (Kịch bản B - Mất mạng): Tắt Wi-Fi/4G, bấm `Sync Now` và `Restore from Google`, sau đó kiểm tra banner lỗi và bấm nút `Close` trên `SyncFeedbackBanner`.
  3. (Kịch bản C - Thu hồi quyền / `401`): Thu hồi quyền truy cập ứng dụng trên tài khoản Google (hoặc kích hoạt `GoogleDriveHttpException(401)`), rồi bấm `Sync Now` hoặc chạy `GoogleSettingsAutoSyncWorker`.
- **Kết quả kỳ vọng:**
  - Kịch bản A: Hiển thị rõ `GoogleConfigNoticeCard` (`google_sync_config_missing_title`), nút `Sign in` bị disable (`enabled = state.isConfigured && !state.isBusy`).
  - Kịch bản B: Hiển thị `SyncFeedbackBanner` màu `errorContainer`, không crash, `isBusy` trở về `false`, nút `Close` đóng banner sạch sẽ; `GoogleSettingsAutoSyncWorker` với `IOException` thử retry tối đa `MAX_RETRY_ATTEMPTS = 3` rồi dừng.
  - Kịch bản C: `invalidateTokenIfUnauthorized` xóa token cũ khi gặp 401; `GoogleSettingsAutoSyncWorker` trả `Result.success()` để dừng vòng lặp retry vô tận, UI yêu cầu cấp lại quyền qua `consentLauncher`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh bấm Sync/Restore khi offline và khi mất quyền 401; lưu `TC-SET-028.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra Logcat kết quả `GoogleSettingsAutoSyncWorker` và `AccountsViewModelTest.kt`.

---

## 5. Device Capabilities, Diagnostics, About & Licenses

### TC-SET-029: `DeviceCapabilitiesScreen` — Hiển thị thông số phần cứng, Audio Path, Format & Playback Findings qua `SettingsAdaptiveScreen`
- **Màn hình / Tính năng:** Khả năng thiết bị (`DeviceCapabilitiesScreen`) — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/DeviceCapabilitiesScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/settings/SettingsAdaptiveScreen.kt` (Route: `SettingsDetailDestination.DeviceCapabilities` — *lưu ý: không có route `composable` riêng trong `AppNavigation.kt`*)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thư viện có đa dạng định dạng nhạc (MP3, AAC, FLAC, OPUS, WAV/ALAC hi-res 24-bit/96kHz+) và có bài đang phát để kiểm tra `exoPlayerInfo`.
- **Các bước thực hiện:**
  1. Mở **Settings → Device capabilities** (hoặc tìm `"device"` trên `FloatingSettingsSearchBar` rồi chọn).
  2. Kiểm tra lần lượt tất cả các card: `PlaybackReadinessCard` (3 ô `HeroMetricTile`: Formats, HW Decoders, Local Music), `LocalMusicStorageCard`, `PlaybackPathCard`, `FormatCompatibilityCard`, `PlaybackFindingsCard`, `DeviceInfoPanel`.
  3. Kiểm tra thêm trường hợp cắm tai nghe USB DAC / Bluetooth để đối chiếu thay đổi ở `PlaybackPathCard`.
- **Kết quả kỳ vọng:**
  - `DeviceCapabilitiesScreen` mở thành công bên trong `SettingsAdaptiveScreen` ở cả Phone (1 pane) và Tablet (2 pane).
  - Nếu thư viện có file không hỗ trợ hoặc cần resample (`unsupportedLibrarySongCount > 0 || resampledLocalSongCount > 0`), `PlaybackReadinessCard` đổi màu nền sang `errorContainer` với tiêu đề `settings_devcaps_review_title`; ngược lại dùng `primaryContainer` (`settings_devcaps_ready_title`).
  - Các card `FormatCompatibilityCard`, `PlaybackFindingsCard` và `DeviceInfoPanel` khớp thực tế số lượng bài hát, codec thiết bị (`MediaCodecList`) và thông số phần cứng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay toàn bộ danh sách các card trên `DeviceCapabilitiesScreen`; lưu `TC-SET-029.mp4`.
  - **Đo đạc / Công cụ:** Đối chiếu số liệu `LocalMusicStorageCard` với truy vấn trực tiếp trên DB/MediaStore.

---

### TC-SET-030: `DeviceCapabilitiesScreen` — Bật `Advanced Diagnostics` (`MainThreadStallMonitor`), **Mark Lag Now** & xuất/Copy/Share `DebugPerformanceReport`
- **Màn hình / Tính năng:** Báo cáo hiệu năng & Chẩn đoán nâng cao — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/DeviceCapabilitiesScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/data/diagnostics/DebugPerformanceReportCollector.kt`, `app/src/main/java/com/theveloper/pixelplay/data/diagnostics/MainThreadStallMonitor.kt` (Route: `SettingsDetailDestination.DeviceCapabilities`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đã phát ít nhất 1–2 bài hát và thực hiện vài thao tác chuyển màn hình để `PerformanceMetrics` có dữ liệu `timings`.
- **Các bước thực hiện:**
  1. Cuộn xuống `PerformanceReportCard` trên `DeviceCapabilitiesScreen`.
  2. Bật switch **Advanced Diagnostics** (`onAdvancedDiagnosticsChange(true)`).
  3. Quan sát dòng mô tả thời hạn hết hạn (`expiresAtEpochMs`) và sự xuất hiện của nút **Mark Lag Now**.
  4. Thực hiện một thao tác cuộn/chuyển trang nhanh rồi quay lại bấm **Mark Lag Now** (`onMarkLagNow`).
  5. Bấm **Generate report** (`onGenerate`), chờ báo cáo (phần chữ, rồi khối `--- JSON ---`) xuất hiện trong `SelectionContainer`.
  6. Bấm **Copy** (`clipboardManager.setText`) và **Share** (`Intent.ACTION_SEND`, `text/plain`).
- **Kết quả kỳ vọng:**
  - Khi bật `Advanced Diagnostics`, `MainThreadStallMonitor.start()` bắt đầu theo dõi khoảng trễ khung hình (`Choreographer.FrameCallback`) trên Main Thread và hiển thị nút **Mark Lag Now**.
  - Bấm **Mark Lag Now** hiển thị Toast `settings_devcaps_advanced_diagnostics_marked` và ghi sự kiện marker vào `AdvancedPerformanceDiagnostics`.
  - Bấm **Generate report** sinh báo cáo gồm phần chữ dễ đọc và một khối JSON hợp lệ chứa đầy đủ mục `generatedAtIso`, `device`, `app`, `library`, `hiRes`, `artwork`, `playback`, `controllers`, `timings`, `offloadEvents`, `advancedDiagnostics`, `notes`; nút đổi thành **Regenerate**.
  - Bấm **Copy** sao chép toàn bộ báo cáo vào clipboard kèm Toast; bấm **Share** mở system chooser chứa toàn văn báo cáo.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay bật Advanced Diagnostics, bấm Mark Lag Now, Generate, Copy và mở Share sheet; lưu `TC-SET-030.mp4`.
  - **Đo đạc / Công cụ:** Lưu nội dung báo cáo JSON đã copy thành `DebugPerformanceReport_TC-SET-030.json` và kiểm tra cấu trúc qua `DebugPerformanceReportTest.kt`.

---

### TC-SET-031: Đo thời gian tạo `DebugPerformanceReport` và ảnh hưởng lên khung hình UI trên thư viện 5.000+ bài
- **Màn hình / Tính năng:** Hiệu năng tổng hợp `DebugPerformanceReportCollector` — `app/src/main/java/com/theveloper/pixelplay/data/diagnostics/DebugPerformanceReportCollector.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/DeviceCapabilitiesScreen.kt` (Route: `SettingsDetailDestination.DeviceCapabilities`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Bản build **`benchmark` hoặc `release`** (`isDebuggable = false`, `com.theveloper.pixelplay`).
  - Thư viện trên máy có `>= 5.000` bài hát (kèm các bản ghi FLAC/Hi-Res và `Advanced Diagnostics` đang bật).
- **Các bước thực hiện:**
  1. Mở `DeviceCapabilitiesScreen` và cuộn tới `PerformanceReportCard`.
  2. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  3. Bấm **Generate report** và ngay trong lúc spinner `CircularProgressIndicator` đang quay, vuốt nhẹ lên/xuống `LazyColumn` để kiểm tra khả năng phản hồi của UI thread.
  4. Thu thập `framestats` và `Perfetto` trace khi báo cáo vừa hiển thị xong.
- **Kết quả kỳ vọng:**
  - `DebugPerformanceReportCollector.generate()` chỉ đọc O(1) trạng thái `DualPlayerEngine` trên `Dispatchers.Main` và thực thi toàn bộ tổng hợp SQL (`getLibraryAudioStats`, `getMimeTypeCounts`) + lắp ráp JSON trên `Dispatchers.IO`; thời gian sinh báo cáo `<= 500ms`.
  - Không gây treo khung hình khi cuộn lúc đang generate (`FPS >= 58fps` trên 60Hz hoặc `>= 115fps` trên 120Hz, P95 frame time `<= 16.6ms`/`8.3ms`, `Janky frames < 2%`).
  - Không đọc trực tiếp từng file audio trên disk (`no per-file metadata reads`) khi tạo report.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering" (On screen as bars) và "Show taps", quay lúc bấm Generate và cuộn thử; lưu `TC-SET-031.mp4`.
  - **Đo đạc / Công cụ:** Thu `TC-SET-031_gfxinfo.txt`, `TC-SET-031.perfetto-trace` và `DebugPerformanceReport_TC-SET-031.json`.

---

### TC-SET-032: `AboutScreen` & `OpenSourceLicensesScreen` — Thông tin ứng dụng, Người duy trì & Giấy phép thư viện
- **Màn hình / Tính năng:** Giới thiệu & Giấy phép mã nguồn mở — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/AboutScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/OpenSourceLicensesScreen.kt` (Routes: `Screen.About` / `SettingsDetailDestination.About`, `Screen.OpenSourceLicenses` / `SettingsDetailDestination.OpenSourceLicenses`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Thiết bị có trình duyệt web (hoặc kiểm tra Intent chooser khi bấm link ngoài).
- **Các bước thực hiện:**
  1. Vào **Settings → About** (`AboutScreen`).
  2. Kiểm tra `AboutHeroCard` (tên app, tagline, badge `versionName`) và bấm `GitHub` (`SocialChip`).
  3. Kiểm tra thẻ `CoreMaintainer` (`Neuyngudcal`, vai trò và mô tả), rồi bấm thẻ hoặc nút GitHub trên thẻ.
  4. Bấm **Open Source Licenses** (`OpenSourceLicensesCard`).
  5. Trên `OpenSourceLicensesScreen`, cuộn danh sách thư viện (`LibrariesContainer`) và bấm vào một thư viện để xem chi tiết license.
- **Kết quả kỳ vọng:**
  - `AboutScreen` hiển thị đúng `versionName` của gói cài đặt; `SocialChip` mở kho `github.com/Neuyngudcal/PixelPlayer`, thẻ người duy trì mở `github.com/Neuyngudcal` qua `Intent.ACTION_VIEW` (bắt `ActivityNotFoundException` an toàn nếu không có app xử lý).
  - Không còn danh sách cộng tác viên, nút Telegram và nút **Third-party notices** (đã gỡ ở commit `d760bc7` và `b34385a`).
  - `OpenSourceLicensesScreen` load đầy đủ dữ liệu từ `R.raw.aboutlibraries`.
  - Hoạt động đồng nhất cả khi mở standalone (`AppNavigation`) lẫn `embeddedInPane = true` trong `SettingsAdaptiveScreen`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay từ `AboutScreen` → `OpenSourceLicensesScreen` → chi tiết một thư viện; lưu `TC-SET-032.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra Logcat không có lỗi khi đọc `R.raw.aboutlibraries`.
- **Ghi chú:** Kết quả R2 trong `R2-results.csv` được ghi trên bản trước khi gộp hai commit nói trên, nên vẫn nhắc tới cộng tác viên, Telegram và thông báo bản quyền MIT.

---

## 6. Phone→Watch Transfer E2E, `SharedArtworkContentProvider` & Wear OS (`:wear` + `:shared`)

### TC-SET-033: Luồng Phone→Watch Transfer E2E — Khởi phát từ Watch (`SongListScreen` / `ConfirmSaveToWatchScreen`) qua `WearCommandReceiver` & `WatchTransferForegroundService` tới `DownloadsScreen`
- **Màn hình / Tính năng:** Tải / Gửi nhạc từ Điện thoại sang Đồng hồ (Watch-initiated E2E) — `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/SongListScreen.kt` (`SongActionScreen`, `ConfirmSaveToWatchScreen`), `wear/src/main/java/com/theveloper/pixelplay/data/WearTransferRepository.kt`, `app/src/main/java/com/theveloper/pixelplay/data/service/wear/WearCommandReceiver.kt`, `app/src/main/java/com/theveloper/pixelplay/data/service/wear/PhoneDirectWatchTransferCoordinator.kt`, `app/src/main/java/com/theveloper/pixelplay/data/service/wear/WatchTransferForegroundService.kt`, `wear/src/main/java/com/theveloper/pixelplay/data/WearDataListenerService.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/DownloadsScreen.kt` (Routes: `WearScreens.BROWSE` → `WearScreens.SONG_LIST` → `WearScreens.DOWNLOADS`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Điện thoại và đồng hồ Wear OS đã ghép nối và cài đặt PixelPlayer (cùng chữ ký / Data Layer hoạt động, đồng hồ hiển thị kết nối với phone).
  - Chọn 1 bài hát lưu cục bộ trên Phone (file >= 5 MB để quan sát tiến trình chuyển) chưa có trên Watch và có `canSaveToWatch == true`.
  - *Lưu ý phạm vi UI Phone:* Không tìm nút "Send to Watch" trên `SongInfoBottomSheet.kt` (`Row4Actions`) hay `WatchTransferProgressDialog` (`LibraryScreen.kt`) vì 2 `private fun` composable này hiện chưa được gọi trong `:app`; mọi thao tác khởi phát và theo dõi UI nằm trên `:wear` và notification hệ thống của Phone.
- **Các bước thực hiện:**
  1. Trên Wear OS, mở `WearScreens.BROWSE` (`BrowseScreen`) → chọn `All Songs` (hoặc `Albums` / `Playlists`) để vào `WearScreens.SONG_LIST` (`SongListScreen.kt`).
  2. Chạm nút menu (`Icons.Rounded.MoreVert`) trên `SongChip` của bài hát đích để mở `SongActionScreen`, chọn **Save to watch** (khi `canSaveToWatch && !isDownloaded && !isTransferring`), rồi xác nhận trên `ConfirmSaveToWatchScreen` (hoặc từ `MoreScreen` bấm chip **Transfer to watch** khi bài đang phát trên Phone).
  3. Quan sát trên Phone thanh thông báo hệ thống (`WatchTransferForegroundService`, notification channel `pixelplay_watch_transfers`) hiển thị tiến trình `%` và `bytesTransferred / totalBytes`.
  4. Đồng thời trên Wear OS, kiểm tra tiến trình `%` trên `SongChip` tại `SongListScreen` hoặc mở `WearScreens.DOWNLOADS` (`BrowseScreen → On Watch`) xem mục `Transferring from phone`.
  5. Chờ tiến trình đạt 100% (`STATUS_COMPLETED`), sau đó bấm phát bài hát vừa nhận ngay trong mục `Saved from phone` trên `DownloadsScreen`.
- **Kết quả kỳ vọng:**
  - `WearTransferRepository.requestTransfer` gửi `WearDataPaths.TRANSFER_REQUEST`; Phone `WearCommandReceiver.handleTransferRequest` chuyển cho `PhoneDirectWatchTransferCoordinator.startTransferToWatch` gửi `WearDataPaths.TRANSFER_METADATA` (kèm `paletteSeedArgb`, `themePalette`), stream ảnh bìa qua `TRANSFER_ARTWORK_CHANNEL`, và stream audio qua `TRANSFER_CHANNEL` (chunk `8192` bytes).
  - Trên Phone: `WatchTransferForegroundService` chạy notification foreground `FOREGROUND_SERVICE_TYPE_DATA_SYNC` cập nhật `%` và `bytesTransferred / totalBytes`, tự tắt foreground (`stopForegroundCompat`) khi hoàn tất.
  - Trên Watch: `WearDataListenerService.onChannelOpened` nhận cả audio và artwork, lưu vào `WearMusicDatabase` (`LocalSongDao`), đổi icon bài hát ở `SongListScreen` thành `CheckCircle` (`isDownloaded`), hiển thị dưới mục `Saved from phone` trên `DownloadsScreen` và phát được độc lập trên đồng hồ kèm đúng màu theme/ảnh bìa.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay song song màn hình Watch (từ `SongListScreen` → `ConfirmSaveToWatchScreen` → `DownloadsScreen` phát bài) và thanh notification trên Phone; lưu `TC-SET-033.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra Logcat trên cả Phone (`WearCommandReceiver`, `PhoneDirectWatchTransferCoordinator`, `WatchTransferFgSvc`) và Watch (`WearDataListener`, `WearTransferRepo`).

---

### TC-SET-034: Hủy truyền nhạc qua `ConfirmCancelTransferScreen` (`DownloadsScreen`), chặn gửi trùng (`ERROR_ALREADY_ON_WATCH`) & bài Cloud-Only (`canSaveToWatch == false`)
- **Màn hình / Tính năng:** Hủy và ràng buộc nghiệp vụ truyền nhạc Watch — `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/DownloadsScreen.kt` (`ConfirmCancelTransferScreen`), `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/SongListScreen.kt`, `wear/src/main/java/com/theveloper/pixelplay/data/WearTransferRepository.kt`, `app/src/main/java/com/theveloper/pixelplay/data/service/wear/WearCommandReceiver.kt`, `app/src/main/java/com/theveloper/pixelplay/data/service/wear/PhoneWatchTransferCancellationStore.kt`, `app/src/main/java/com/theveloper/pixelplay/data/service/wear/PhoneDirectWatchTransferCoordinator.kt` (Routes: `WearScreens.SONG_LIST`, `WearScreens.DOWNLOADS`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị Phone ↔ Watch đang kết nối.
  - Có ít nhất: (a) 1 bài cục bộ dung lượng lớn (> 20 MB FLAC) chưa gửi (`canSaveToWatch == true`), (b) 1 bài đã hoàn tất gửi từ `TC-SET-033`, (c) 1 bài cloud-only (scheme `telegram://`, `gdrive://`, `netease://`, `navidrome://` hoặc `jellyfin://`).
  - *Lưu ý dữ liệu cloud:* Nguồn cloud đã bị gỡ khỏi app (commit `6dda67d`), nên bản cài mới không thể tạo bài cloud. Chỉ kiểm được trên máy nâng cấp từ bản cũ còn dòng `songs.source_type != 0`, hoặc DB test được chèn sẵn một dòng như vậy. Nếu không có dữ liệu này, ghi `Blocked` cho riêng phần bài cloud và vẫn chạy các bước còn lại.
  - *Lưu ý:* `WatchTransferProgressDialog` (`LibraryScreen.kt`) hiện là `private fun` chưa được gọi nên thao tác hủy trên UI được kiểm thử qua `ConfirmCancelTransferScreen` của `DownloadsScreen` (và cơ chế `PhoneWatchTransferCancellationStore` ở phía Phone).
- **Các bước thực hiện:**
  1. Từ `SongListScreen` → `SongActionScreen` → `ConfirmSaveToWatchScreen`, khởi phát tải bài (a) về Watch.
  2. Mở `WearScreens.DOWNLOADS` (`DownloadsScreen`); khi chip của bài (a) trong mục `Transferring from phone` đang ở khoảng 20–50%, chạm vào chip để mở `ConfirmCancelTransferScreen` và bấm xác nhận hủy (`viewModel.cancelTransfer(requestId)`).
  3. Kiểm tra `SongActionScreen` trên `SongListScreen` và chip bài (b) (đã có trên Watch), đồng thời xác minh trường hợp Phone nhận yêu cầu trùng từ Watch (hoặc test coordinator với `MODE_SAVE_TO_LIBRARY`) trả mã `ERROR_ALREADY_ON_WATCH`.
  4. Mở `SongActionScreen` trên `SongListScreen` của bài (c) (cloud-only) và đối chiếu kiểm tra `isSongTransferEligible` / `isSongEligibleForWatchSave` trên Phone.
- **Kết quả kỳ vọng:**
  - Hủy trên `ConfirmCancelTransferScreen` gửi `WearDataPaths.TRANSFER_CANCEL`; `WearCommandReceiver.handleTransferCancel` ghi vào `PhoneWatchTransferCancellationStore`, vòng stream trong `PhoneDirectWatchTransferCoordinator` dừng lại, đóng `ChannelClient`, đặt trạng thái `STATUS_CANCELLED`, dừng `WatchTransferForegroundService` và Watch không lưu file dở dang vào `Saved from phone` (chuyển sang mục `Transfer issues` hiển thị `wear_transfer_cancelled`).
  - Bài (b) đã tồn tại trên Watch hiển thị `Saved on watch` (`enabled = false`) trên `SongActionScreen`; nếu có request trùng gửi xuống Phone, `METADATA_GUARD_DELAY_MS` phát hiện từ chối (`ERROR_ALREADY_ON_WATCH`) trước khi mở audio channel.
  - Bài (c) cloud-only có `canSaveToWatch == false` nên mục `Save to watch` bị ẩn/disable trên `SongActionScreen`; nếu gửi qua `MODE_SAVE_TO_LIBRARY`, `isSongTransferEligible` trả `false` và gửi metadata lỗi `"Song must be downloaded locally on phone before saving to watch"`, không crash.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh khởi phát tải bài lớn → mở `DownloadsScreen` → `ConfirmCancelTransferScreen` hủy giữa chừng → kiểm tra `SongActionScreen` với bài đã lưu & bài cloud; lưu `TC-SET-034.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra thư mục lưu nhạc trên Watch không còn file rác tạm sau khi cancel; đối chiếu `WearTransferRepositoryTest.kt` và `WearCommandReceiverTest.kt`.

---

### TC-SET-035: `SharedArtworkContentProvider` — Kiểm tra cấp phát Artwork URI, giới hạn quyền đọc (`FLAG_GRANT_READ_URI_PERMISSION`) & gộp request trùng
- **Màn hình / Tính năng:** `SharedArtworkContentProvider` (`${applicationId}.artwork`) — `app/src/main/java/com/theveloper/pixelplay/data/provider/SharedArtworkContentProvider.kt` (Service/Provider)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thư viện có bài hát có ảnh bìa (`songId > 0`) và bài hát không có ảnh bìa.
  - Kết nối ADB để truy vấn/kiểm tra `content://${applicationId}.artwork/song/<songId>` từ shell hoặc qua consumer thực tế (Media Notification / Android Auto / `ExternalPlayerActivity`).
- **Các bước thực hiện:**
  1. Kiểm tra `getType(uri)` cho URI hợp lệ `content://com.theveloper.pixelplay.artwork/song/<songId>` và URI sai cấu trúc (ví dụ `song/abc` hoặc `song/-1` hoặc có dấu `/` phụ).
  2. Thử mở provider với mode ghi (`"w"` / `"rw"`) hoặc từ caller bên ngoài **không** có `FLAG_GRANT_READ_URI_PERMISSION`.
  3. Phát bài hát có ảnh bìa và kích hoạt đồng thời Media Notification + Widget + `ExternalPlayerActivity` / Android Auto yêu cầu `openFile` cho cùng một `songId`.
  4. Thử gọi `openFile` cho `songId` không có ảnh bìa.
- **Kết quả kỳ vọng:**
  - `getType` trả về `"image/jpeg"` cho URI hợp lệ và `null` cho URI sai định dạng; `query`/`insert`/`delete`/`update` đều vô hiệu an toàn (`null`/`0`).
  - `validateOpenRequest` ném `FileNotFoundException` nếu `mode != "r"` và ném `SecurityException` nếu `isCallerAuthorized` trả `false`.
  - Nhiều request song song cho cùng 1 `songId` được gộp qua `inFlightResolves` (`ConcurrentHashMap<Long, Deferred<File?>>`), stream dữ liệu qua `ParcelFileDescriptor.createReliablePipe()` với tối đa `MAX_CONCURRENT_IO_WORKERS = 4` và timeout `8_000ms`.
  - Bài không có ảnh bìa đóng pipe sạch bằng `closePipeWithError`, không làm treo caller hoặc crash process.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay cảnh Media Notification + Widget hiển thị ảnh bìa khi đổi bài nhanh; lưu `TC-SET-035.mp4`.
  - **Đo đạc / Công cụ:** Chạy unit test `SharedArtworkContentProviderTest.kt` và kiểm tra Logcat không có `DeadObjectException` / rò rỉ file descriptor trên `SharedArtworkContentProvider`.

---

### TC-SET-036: Wear OS Navigation (`WearNavigation.kt`) — Kiểm chứng đủ 10 routes `WearScreens`, 3 trang `PlayerScreen`, `AlbumArtPage` & `MoreScreen → OUTPUT`
- **Màn hình / Tính năng:** Điều hướng toàn bộ Wear OS app (`WearScreens`) — `wear/src/main/java/com/theveloper/pixelplay/presentation/WearNavigation.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/PlayerScreen.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/MoreScreen.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/BrowseScreen.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryListScreen.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/SongListScreen.kt` (Routes: tất cả 10 `WearScreens`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đồng hồ Wear OS kết nối với Phone đang có danh sách Favorites, Playlists, Albums, Artists, Songs và ít nhất 1 bài đang phát có lyrics synced.
- **Các bước thực hiện:**
  1. Mở app PixelPlayer trên Wear OS (`WearScreens.PLAYER`, trang giữa `MainPlayerPage`).
  2. Vuốt sang phải (trang `0` của `HorizontalPager`) mở `WearLyricsPage`, kiểm tra lời bài hát; vuốt về trang `1`, kéo dọc từ mép trên xuống (`albumArtRevealDragGesture`) hoặc chạm đỉnh màn hình để mở `AlbumArtPage`, chạm để đóng.
  3. Vuốt sang trái (trang `2`) mở `BrowseScreen` (`WearScreens.BROWSE`), đi vào `Favorites` → `SongListScreen` (`WearScreens.SONG_LIST`), rồi vào `Albums` → `LibraryListScreen` (`WearScreens.LIBRARY_LIST`) → `SongListScreen`, và vào `On watch` → `DownloadsScreen` (`WearScreens.DOWNLOADS`).
  4. Từ `MainPlayerPage`, lần lượt bấm nút Volume → `VolumeScreen` (`WearScreens.VOLUME`), nút Output → `OutputScreen` (`WearScreens.OUTPUT`), nút More → `MoreScreen` (`WearScreens.MORE`), và vuốt xuống đáy `MainPlayerPage` mở `BottomQueueShortcut` → `QueueScreen` (`WearScreens.QUEUE`).
  5. Trong `QueueScreen`, bấm icon đồng hồ cát mở `TimerScreen` (`WearScreens.TIMER`); trong `MoreScreen`, bấm chip **Settings** (`onSettingsClick`).
- **Kết quả kỳ vọng:**
  - Toàn bộ 10 route trong `WearScreens` (`PLAYER`, `VOLUME`, `OUTPUT`, `MORE`, `QUEUE`, `TIMER`, `BROWSE`, `DOWNLOADS`, `LIBRARY_LIST`, `SONG_LIST`) điều hướng thông suốt và hỗ trợ swipe-to-dismiss (`SwipeDismissableNavHost`).
  - Trong `MoreScreen`, bấm chip **Settings** điều hướng chính xác đến `WearScreens.OUTPUT` (khớp `WearNavigation.kt`).
  - `AlbumArtPage` hiển thị đồng hồ lớn `LargeAlbumClockText` và tự tính màu tương phản `deriveAlbumOverlayTextColors` + scrim gradient đọc rõ chữ trên mọi nền ảnh bìa.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps" trên Wear OS, quay một vòng đầy đủ qua cả 10 `WearScreens`, `WearLyricsPage` và `AlbumArtPage`; lưu `TC-SET-036.mp4`.
  - **Đo đạc / Công cụ:** Đối chiếu unit test `WearNavigationTest.kt` và xác nhận không có route nào trả về màn hình trắng/crash.

---

### TC-SET-037: Wear OS Remote Control ↔ Standalone Playback (`WearPlaybackService`, `OutputScreen`, `VolumeScreen`, `QueueScreen`, `TimerScreen`)
- **Màn hình / Tính năng:** Chuyển đổi phát nhạc Phone (Remote) vs Watch (Standalone) & Dịch vụ nền Watch — `wear/src/main/java/com/theveloper/pixelplay/data/WearPlaybackService.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/WearPlayerViewModel.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/OutputScreen.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/VolumeScreen.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/QueueScreen.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/TimerScreen.kt` (Routes: `WearScreens.OUTPUT`, `WearScreens.VOLUME`, `WearScreens.QUEUE`, `WearScreens.TIMER`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Có ít nhất 2 bài đã tải về Watch (`DownloadsScreen`) và Phone đang phát 1 trong 2 bài đó ở vị trí ~00:30.
  - Có tai nghe Bluetooth ghép nối với đồng hồ (hoặc dùng loa đồng hồ).
- **Các bước thực hiện:**
  1. Ở chế độ `WearOutputTarget.PHONE`, thử nút Play/Pause, Next/Previous, chỉnh âm lượng trên `VolumeScreen` (nút `+`/`-` và xoay núm vặn `volumeRotaryBehavior`), chọn bài trong `QueueScreen` và đặt hẹn giờ 5 phút trên `TimerScreen`.
  2. Vào `OutputScreen`, chọn đầu ra là **Watch** (`WearOutputTarget.WATCH`, hoặc chọn tai nghe Bluetooth kết nối với Watch).
  3. Tắt màn hình đồng hồ hoặc nhấn nút Home thoát `WearMainActivity` xuống nền trong 2–3 phút khi đang phát nhạc cục bộ trên Watch.
  4. Mở lại app, vào `QueueScreen` kiểm tra `localQueueState`, bật Shuffle/Repeat cục bộ, sau đó chuyển đầu ra lại **Phone** trên `OutputScreen`.
- **Kết quả kỳ vọng:**
  - Khi chuyển sang `WearOutputTarget.WATCH`: `WearPlayerViewModel.selectOutput` tự động định vị bài tương ứng trong `localSongs`, seek tới `currentPositionMs` (~00:30), phát qua `WearPlaybackService` (`MediaSessionService` với `WAKE_MODE_LOCAL`), và gửi lệnh pause sang Phone (`playbackController.pause()`) để không phát chồng 2 thiết bị.
  - Khi đưa app xuống nền/tắt màn hình, `WearPlaybackService` chạy foreground media playback nên âm thanh tiếp tục phát liên tục, không bị OS kill.
  - Ở chế độ `WATCH`, `QueueScreen` hiển thị `localQueueState`, `TimerScreen` hiển thị thông báo chuyển về Phone (`wear_switch_output_to_phone`) và `MoreScreen` ẩn/disable nút Queue của Phone; chuyển lại `PHONE` thì `localPlayerRepository` tự pause và điều khiển lại Phone bình thường.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay quá trình điều khiển Remote, chuyển Output sang Watch (nghe kiểm âm thanh tiếp tục tại vị trí đang phát), tắt/mở màn hình kiểm tra `WearPlaybackService` và chuyển lại Phone; lưu `TC-SET-037.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb -s <wear_serial> shell dumpsys activity services com.theveloper.pixelplay` kiểm tra `WearPlaybackService` giữ foreground state khi đang phát.

---

### TC-SET-038: Đồng bộ Yêu thích hai chiều Phone ↔ Watch (`WearFavoriteSyncRepository` ↔ `WearCommandReceiver`) kể cả khi mất kết nối tạm thời
- **Màn hình / Tính năng:** Đồng bộ trạng thái Favorite (`TOGGLE_FAVORITE` & `FAVORITES_SYNC_REQUEST`) — `wear/src/main/java/com/theveloper/pixelplay/data/WearFavoriteSyncRepository.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/MoreScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/data/service/wear/WearCommandReceiver.kt` (Route: `WearScreens.MORE`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Một bài hát đã được lưu trên Watch (`Saved from phone`) và có mặt trong thư viện Phone.
- **Các bước thực hiện:**
  1. Ở chế độ Remote (`WearOutputTarget.PHONE`), vào `MoreScreen` bấm nút tim (`MoreQuickActionsRow`), kiểm tra biểu tượng tim trên Phone (`UnifiedPlayerSheetV2` / `LibraryScreen` tab `LIKED`).
  2. Chuyển sang chế độ Standalone (`WearOutputTarget.WATCH`) phát bài đã lưu trên Watch.
  3. Tạm ngắt kết nối Bluetooth / Wearable giữa Phone và Watch (`isPhoneConnected == false`).
  4. Trên `MoreScreen`, bấm nút tim (`setFavorite`) để đánh dấu yêu thích offline (`favoriteSyncPending = true`).
  5. Bật kết nối Bluetooth lại giữa Phone và Watch, đợi `RECONNECT_POLL_INTERVAL_MS` (`2500ms`) và kiểm tra lại trạng thái tim của bài đó trên Phone.
- **Kết quả kỳ vọng:**
  - Bước 1: `WearCommandReceiver` xử lý `WearPlaybackCommand.TOGGLE_FAVORITE` trên Phone và trả về `PLAYBACK_RESULT`; trạng thái tim đồng bộ tức thì hai chiều.
  - Bước 4: Khi mất kết nối, `LocalSongDao.updateFavoriteState(..., favoriteSyncPending = true)` vẫn lưu trạng thái tim cục bộ trên Watch ngay lập tức, đồng thời `ensureReconnectWatcher()` bắt đầu vòng kiểm tra mỗi `2.5s`.
  - Bước 5: Ngay khi node Phone kết nối lại, `flushPendingFavoriteChanges()` tự động đẩy thay đổi tồn đọng sang Phone, `WearCommandReceiver` cập nhật `FavoritesDao` trên Phone và xóa cờ `favoriteSyncPending = false` trên Watch.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác thả tim trên `MoreScreen` khi ngắt kết nối rồi kết nối lại và mở tab `LIKED` trên Phone kiểm chứng; lưu `TC-SET-038.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra Logcat tag `WearFavoriteSync` và `WearCommandReceiver` + đối chiếu `WearPlayerViewModelTest.kt`.

---

### TC-SET-039: Đo độ mượt `PlayerScreen` trên Wear OS (nút Play quay 8-cánh `RoundedStarShape`, `WearLyricsPage`, `albumArtRevealDragGesture`) & `WearStatePublisher`
- **Màn hình / Tính năng:** Hiệu năng UI Wear OS & Đồng bộ ảnh bìa Data Layer — `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/PlayerScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/data/service/wear/WearStatePublisher.kt`, `wear/src/main/java/com/theveloper/pixelplay/data/WearDataListenerService.kt` (Route: `WearScreens.PLAYER`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Bắt buộc dùng bản **`release` cho `:wear` ghép cặp với bản `release` cho `:app`** (cả hai đều có `isDebuggable = false`, cùng package ID `com.theveloper.pixelplay` và ký bằng cùng `release` signing key). *Lưu ý:* `wear/build.gradle.kts` chỉ khai báo `debug` (`.debug`) và `release` (không có buildType `benchmark`), còn Data Layer của Wear OS yêu cầu trùng khớp package ID và chữ ký nên bản `debug` không thể ghép cặp với `benchmark`/`release`.
  - Phone đang phát liên tiếp 5 bài hát có ảnh bìa nhúng dung lượng lớn (5–15 MB) và synced lyrics dài (`>= 80` dòng).
- **Các bước thực hiện:**
  1. Reset gfxinfo trên Wear OS: `adb -s <wear_serial> shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Trên Phone, bấm Next liên tục 5 bài trong khi Watch đang mở `PlayerScreen` (trang `MainPlayerPage`, nút Play quay 8-cánh đang chạy).
  3. Trên Watch, kéo dọc mở/đóng `AlbumArtPage` 3 lần, sau đó vuốt ngang sang `WearLyricsPage` để theo dõi auto-scroll theo nhạc.
  4. Thu thập `framestats` trên Watch và kiểm tra bộ nhớ/độ trễ cập nhật ảnh bìa trên `WearDataListenerService`.
- **Kết quả kỳ vọng:**
  - `MainPlayerPage` tách pha vẽ (`graphicsLayer { rotationZ = -rotation.value }`, cache `Path` và `PathMeasure` trong `CenterPlayButton`) giúp FPS trên đồng hồ ổn định (đạt tần số quét mục tiêu của Watch, `Janky frames < 3%`), không churn GC khi vòng progress chạy.
  - `WearStatePublisher` nén/sanitizes ảnh bìa (`ArtworkTransportSanitizer`) và `WearDataListenerService.decodeBoundedArtworkBytes` giới hạn kích thước tối đa `1024px` / `4 MB`, hiển thị ảnh bìa trên `AlbumArtPage` không bị OOM và không khựng `WearMainActivity`.
  - `WearLyricsPage` tự động cuộn (`animateScrollToItem`) mượt mà tới dòng đang hát, chỉ recompose khi chuyển dòng (`rememberActiveLyricLineIndex`).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering" trên Wear OS, quay cảnh chuyển bài, kéo `AlbumArtPage` và cuộn `WearLyricsPage`; lưu `TC-SET-039.mp4`.
  - **Đo đạc / Công cụ:** `adb -s <wear_serial> shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-SET-039_gfxinfo.txt`; kèm `adb -s <wear_serial> shell dumpsys meminfo com.theveloper.pixelplay`.

---

### TC-SET-040: Wear OS Edge Cases — Hủy kéo `albumArtRevealDragGesture`, Chế độ Ambient (`isAmbient`) & Mất kết nối Phone khi đang duyệt thư viện
- **Màn hình / Tính năng:** Tình huống biên & chế độ tiết kiệm pin trên Wear OS — `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/PlayerScreen.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryListScreen.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/SongListScreen.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/QueueScreen.kt`, `wear/src/main/java/com/theveloper/pixelplay/presentation/screens/TimerScreen.kt` (Routes: `WearScreens.PLAYER`, `LIBRARY_LIST`, `SONG_LIST`, `QUEUE`, `TIMER`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đồng hồ Wear OS có bật Always-On Display (Ambient mode) và đang kết nối Phone.
- **Các bước thực hiện:**
  1. Trên `MainPlayerPage`, kéo dọc từ trên xuống để mở `AlbumArtPage` đến khoảng 25% rồi buông tay hoặc vuốt ngang chạm vào `HorizontalPager` gây gián đoạn gesture (`onDragCancel`).
  2. Mở `AlbumArtPage` hoàn toàn (`1.0f`) rồi thực hiện cử chỉ Back hệ thống (`BackHandler`).
  3. Để đồng hồ chuyển sang chế độ Ambient (`WearLifecycleState.isAmbient == true`) khi đang ở `MainPlayerPage` và `WearLyricsPage`, sau đó đánh thức lại màn hình.
  4. Tắt Bluetooth trên Phone khi Watch đang mở `LibraryListScreen` / `SongListScreen` / `QueueScreen` / `TimerScreen`, rồi bật lại Bluetooth và bấm `Retry`.
- **Kết quả kỳ vọng:**
  - Kéo dở (`< 0.34f` và vận tốc không đủ `-900f`) hoặc bị `onDragCancel` tự động thu `albumRevealProgress` về `0f`, không bao giờ kẹt `AlbumArtPage` nửa màn hình; `BackHandler` khi `albumRevealProgress > 0.01f` đóng lớp phủ thay vì thoát app.
  - Ở chế độ Ambient (`isAmbient == true`): nền chuyển sang `Color.Black`, ảnh bìa mờ tắt đi, nút điều khiển chuyển sang dạng viền (`outlined = true`), vòng quay `CenterPlayButton` dừng lại (`!isInteractive`) và `WearLyricsPage` dùng `scrollToItem` tức thì không animation, tiết kiệm pin tối đa; khi đánh thức lại mọi animation chạy lại bình thường.
  - Khi mất kết nối Phone, `LibraryListScreen`/`SongListScreen` hiện `BrowseUiState.Error` kèm nút `Retry`; `QueueScreen` và `TimerScreen` hiển thị thông báo `wear_connect_your_phone` / `wear_connect_phone_for_timer` rõ ràng và disable các nút gửi lệnh sang Phone mà không crash.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác kéo dở/hủy `AlbumArtPage`, Back, chuyển Ambient mode → Wake, và mất kết nối → Retry trên Watch; lưu `TC-SET-040.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra Logcat trên Watch không có `UncaughtException` hoặc leak listener khi chuyển `isAmbient` nhiều lần.
