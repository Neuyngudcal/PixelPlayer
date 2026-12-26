# 06. Kiểm thử Chuyên sâu Hiệu năng (`PERF`), Độ mượt FPS & Bất thường Trải nghiệm (`UX-EDGE`) — Phase R1

> **Phạm vi:** Milestone **M6** (`TC-PRF-001` .. `TC-PRF-034`, tổng **34 test cases**: **18 `PERF`** + **16 `UX-EDGE`**) — tài liệu kiểm thử cross-cutting cho **Phase R1 ONLY**. Không chạy build/cài app, không chỉnh sửa mã nguồn và không quay video trong đợt R1.
> **Yêu cầu Build bắt buộc cho R2 (`PERF`):** Mọi phép đo hiệu năng, FPS, frame time, startup và scroll jank **BẮT BUỘC** chạy trên build variant **`benchmark` hoặc `release`** (bật R8 + Baseline Profile, `isDebuggable = false`, `applicationId = "com.theveloper.pixelplay"`). Tuyệt đối không dùng bản `debug` (`com.theveloper.pixelplay.debug`).
> **Quy ước thiết bị tham chiếu (Mid-range & High-refresh):**
> - Máy tầm trung chuẩn: Snapdragon 680 / Helio G99 hoặc tương đương, **4 GB RAM**, Android 11–16 (minSdk 30), màn hình 60Hz/90Hz, thư viện tối thiểu **5.000+ bài hát / 500+ album**.
> - Máy high-refresh / foldable / tablet: 120Hz (`<= 8.3ms` frame budget), Android 14+ (Predictive Back API 34+), Tablet/Foldable kiểm tra `SIDE_DOCKED` & two-pane `SettingsAdaptiveScreen`.
> **Quy ước thu thập bằng chứng R2:** Trước mỗi ca `PERF`, chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`; bật **Advanced Diagnostics** (`MainThreadStallMonitor`) và bấm **Mark Lag Now** tại **Settings → Device capabilities** (`DeviceCapabilitiesScreen.kt`) khi thấy giật, sau đó xuất `DebugPerformanceReport_TC-PRF-NNN.json` cùng `TC-PRF-NNN.mp4`, `TC-PRF-NNN_gfxinfo.txt`, `TC-PRF-NNN.perfetto-trace`.

---

## Tổng quan Phân nhóm

| Nhóm | Dải `TC-ID` | Số lượng | Trọng tâm mã nguồn & Rủi ro (`SPEC.md` §3) |
| :--- | :--- | :---: | :--- |
| **A1. Cold-Start, Splash Gate & Deferred Sync** | `TC-PRF-001` .. `TC-PRF-003` | 3 | `MainActivity.kt` (`400L` ms Splash gate, `1_800L` ms deferred sync, `LoadingOverlay`), `StartupBenchmarks.kt` |
| **A2. `UnifiedPlayerSheetV2`, `BlurEffectCache` & Prewarm** | `TC-PRF-004` .. `TC-PRF-006` | 3 | `UnifiedPlayerSheetV2.kt`, `UnifiedPlayerSheetLayers.kt`, `BlurEffectCache`, `PrewarmFullPlayerState.kt`, `PlayerSheetAnimationBenchmarks.kt` |
| **A3. Thư viện 5.000+ bài / 500+ album & Tìm kiếm FTS4** | `TC-PRF-007` .. `TC-PRF-009` | 3 | `LibrarySongsTab.kt`, `LibraryGridPerformanceEffects.kt` (`90L` ms), `ExpressiveScrollBar.kt`, `SearchScreen.kt`, `SongSearchFtsEntity.kt` |
| **A4. Carousel, 48-Role Palette, Artwork Decode & Widgets** | `TC-PRF-010` .. `TC-PRF-012` | 3 | `FullPlayerContent.kt`, `SheetThemeState.kt`, `ColorSchemeProcessor.kt`, `CoilBitmapLoader.kt`, `WidgetUpdateManager.kt` |
| **A5. Metadata Scan, Hi-Res/Crossfade/EQ & `LyricsSheet`** | `TC-PRF-013` .. `TC-PRF-015` | 3 | `AudioMetadataReader.kt`, `DualPlayerEngine.kt`, `TransitionController.kt`, `LyricsSheet.kt`, `MornyeLyricsMotion.kt`, `LyricsShareCardSheet.kt` |
| **A6. M3E Motion Physics Audit, Phase Isolation & Long-Session Leak** | `TC-PRF-016` .. `TC-PRF-018` | 3 | `AGENTS.md` Step 4–5, `WavySliderExpressive.kt`, `MainThreadStallMonitor.kt`, `PerformanceMetrics.kt`, `DeviceCapabilitiesScreen.kt` |
| **B1. Xung đột cử chỉ đa tầng & Predictive Back Races** | `TC-PRF-019` .. `TC-PRF-024` | 6 | `UnifiedPlayerSheetV2.kt`, `QueueBottomSheet.kt`, `LyricsSheet.kt`, `PlayerSheetPredictiveBackHandler.kt`, `LyricsPredictiveBackHandler.kt`, `onDragCancel` |
| **B2. Adaptive Two-Pane, Orientation & Foldable (`Fold/Unfold`)** | `TC-PRF-025` .. `TC-PRF-027` | 3 | `SettingsAdaptiveScreen.kt` (`VerticalDragHandle`), `NowPlayingLayoutPolicy.kt`, `MainActivity.kt` (`SIDE_DOCKED`) |
| **B3. Bundle Size (`rememberSaveable`), Process Death & Low-RAM** | `TC-PRF-028` .. `TC-PRF-029` | 2 | `HomeScreen.kt` (`recentlyPlayedSongs` 64 items), `WidgetUpdateManager.clearCachedState()`, `EditSongSheet.kt` |
| **B4. Accessibility & Localization Extremes** | `TC-PRF-030` .. `TC-PRF-032` | 3 | Font scale 200%, Display Largest, RTL `values-ar`, TalkBack qua `UnifiedPlayerSheetV2` & `WavySliderExpressive` |
| **B5. Thu hồi quyền runtime & Mất mạng/Bluetooth giữa chừng** | `TC-PRF-033` .. `TC-PRF-034` | 2 | `READ_MEDIA_AUDIO`/`BLUETOOTH_CONNECT`/`WRITE_SETTINGS`, `MediaFileHttpServerService.kt`, `MornyeLyricsProviderChain.kt`, `GoogleSettingsSyncRepository.kt`, `OfflineModelHubViewModel.kt`, `WatchTransferForegroundService.kt` |

---

## Phần A: Kịch bản Hiệu năng & Độ mượt FPS (`PERF`)

### TC-PRF-001: Cold-Start Splash Gate (400ms max) & `StartupBenchmarks` Parity (Baseline Profile vs None)
- **Màn hình / Tính năng:** Khởi động lạnh & Cổng Splash (`installSplashScreen` + `SetupGateLoadingScreen` + `HomeScreen` `ReportDrawnWhen`) — `MainActivity.kt`, `HomeScreen.kt`, `StartupBenchmarks.kt` (Route: `MainActivity` → `Screen.Home`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị đã cài build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`, R8 + Baseline Profile, `isDebuggable = false`).
  - Đã hoàn tất `SetupScreen` (`isSetupComplete = true`), cấp đầy đủ quyền media, thư viện có **>= 5.000 bài hát** trong Room DB.
  - Quyền truy cập ADB để chạy `StartupBenchmarks` và force-stop app trước khi đo.
- **Các bước thực hiện:**
  1. Force-stop ứng dụng (`adb shell am force-stop com.theveloper.pixelplay`) và xóa cache biên dịch nếu đo so sánh `CompilationMode.None` vs `CompilationMode.Partial(BaselineProfileMode.UseIfAvailable)`.
  2. Khởi chạy lạnh ứng dụng bằng launcher icon (hoặc chạy `./gradlew :baselineprofile:connectedBenchmarkAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.theveloper.pixelplay.baselineprofile.StartupBenchmarks`).
  3. Quan sát quá trình `installSplashScreen().setKeepOnScreenCondition` (ngưỡng timeout `400L` ms khi chờ `mainViewModel.isSetupComplete` & `launchTab`), chuyển tiếp vào `MainAppContent` → `HomeScreen` cho tới khi `ReportDrawnWhen` (`yourMixSongs.isNotEmpty() || hasHomeLoadingMinimumElapsed || isBenchmarkMode`) hoàn tất.
  4. Lặp lại tối thiểu 7 lần cold start liên tiếp.
- **Kết quả kỳ vọng:**
  - Không xảy ra hiện tượng chớp trung gian màn hình `SetupGateLoadingScreen` ("Preparing setup…") hoặc nháy từ `SetupScreen` sang `HomeScreen`.
  - Thời gian `Time To Initial Display (TTID)` ở chế độ Baseline Profile (`CompilationMode.Partial`) đạt `<= 650 ms` trên máy flagship và `<= 1.100 ms` trên máy tầm trung (4 GB RAM), cải thiện rõ rệt so với `CompilationMode.None`.
  - Không có ANR hay main-thread stall `>= 100 ms` trong quá trình render khung hình đầu tiên của `HomeScreen`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay toàn màn hình từ lúc chạm icon launcher tới khi `HomeScreen` hiển thị đầy đủ `YourMixHeader` và `RecentlyPlayedSection` (bật "Show taps"), lưu `TC-PRF-001.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước lần mở app đo thủ công, thu `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-PRF-001_gfxinfo.txt`; chạy `StartupBenchmarks` thu báo cáo `StartupTimingMetric` và trace `TC-PRF-001.perfetto-trace`.

---

### TC-PRF-002: Trì hoãn đồng bộ nền 1.800ms (`delay(1_800L)`) & Tránh tranh chấp Room/Disk I/O trên `HomeScreen`
- **Màn hình / Tính năng:** Khởi động sau lần sync đầu (`MainActivity.kt` `LaunchedEffect(showSetupScreen)`) & Tải `HomeScreen` — `MainActivity.kt`, `SyncManager.kt`, `HomeScreen.kt` (Route: `Screen.Home`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`).
  - `hasCompletedInitialSync == true`, thư viện **>= 5.000 bài hát** và đã có lịch sử phát (`playbackHistory` >= 30 bài) để `HomeScreen` query Room (`observeSongs`, `yourMixSongs`, `dailyMixSongs`).
  - Bật **Advanced Diagnostics** (`MainThreadStallMonitor`) tại **Settings → Device capabilities**.
- **Các bước thực hiện:**
  1. Force-stop ứng dụng rồi mở lại ở trạng thái cold start.
  2. Ngay khi `HomeScreen` xuất hiện (trong khoảng `0 ms .. 1.800 ms`), cuộn dọc `HomeScreen` lên/xuống qua `DailyMixSection`, `RecentlyPlayedSection` và `StatsOverviewCard`.
  3. Quan sát dấu mốc `t >= 1.800 ms` khi `mainViewModel.startSync()` (`SyncWorker`) chính thức khởi chạy ở background.
  4. Tiếp tục cuộn `HomeScreen` và chuyển tab `Home` ↔ `Library` trong lúc `SyncWorker` đang đồng bộ tăng dần.
- **Kết quả kỳ vọng:**
  - Trong `1.800 ms` đầu tiên, `HomeScreen` tải dữ liệu từ Room mượt mà, không bị tranh chấp I/O từ `SyncWorker` (`delay(1_800L)` được tôn trọng).
  - Sau mốc `1.800 ms` khi `startSync()` bắt đầu, cuộn `HomeScreen` duy trì `>= 58 fps` (60Hz) hoặc `>= 112 fps` (120Hz), `Janky frames < 2%`, độ trễ phản hồi chạm `<= 100 ms`.
  - `MainThreadStallMonitor` không ghi nhận sự kiện `frame_stall` (`gapMs >= 100L`) nào do Room transaction khóa Main Thread.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering" (On screen as bars) và "Show taps", quay từ cold start đến hết 5 giây đầu thao tác cuộn `HomeScreen`, lưu `TC-PRF-002.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`, thu `framestats` -> `TC-PRF-002_gfxinfo.txt`; ghi `Perfetto` (bật `sched`, `disk`, `binder_driver`) để kiểm chứng mốc `1.800 ms` giữa `HomeScreen` load và `SyncWorker` -> `TC-PRF-002.perfetto-trace`; nếu có khựng bấm **Mark Lag Now** và xuất `DebugPerformanceReport_TC-PRF-002.json`.

---

### TC-PRF-003: `LoadingOverlay` Pointer-Blocking & Ngưỡng hiển thị tối thiểu `1500L` ms khi quét lần đầu
- **Màn hình / Tính năng:** Lớp phủ quét thư viện lần đầu (`LoadingOverlay` + `LinearWavyProgressIndicator`) — `MainActivity.kt`, `SyncWorker.kt` (Route: `MainAppContent`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`).
  - Trạng thái mới hoàn tất `SetupScreen` (`hasCompletedInitialSync == false`, `isLibraryEmpty == true`, `isSyncing == true`), bộ nhớ thiết bị có **>= 5.000 file nhạc** để quá trình sync kéo dài > 2 giây.
- **Các bước thực hiện:**
  1. Hoàn tất bước `Finish` trên `SetupScreen` để kích hoạt `MainAppContent` và `mainViewModel.startSync()`.
  2. Chờ `300L` ms debounce để `LoadingOverlay` xuất hiện kèm `CircularWavyProgressIndicator` và `LinearWavyProgressIndicator`.
  3. Trong khi `LoadingOverlay` đang hiển thị, chạm liên tục vào vị trí thanh điều hướng dưới đáy (`BottomNav`), nút Sidebar và kéo vuốt màn hình nền.
  4. Theo dõi quá trình cập nhật `syncProgress.currentCount / totalCount` cho đến khi sync xong và `LoadingOverlay` ẩn đi (tôn trọng `minimumDisplayDuration = 1500L` ms).
- **Kết quả kỳ vọng:**
  - `LoadingOverlay` tiêu thụ toàn bộ pointer input (`awaitPointerEvent().changes.forEach { it.consume() }`), không lọt thao tác bấm xuống `HomeScreen` hay thanh điều hướng phía dưới.
  - Không bị kẹt vĩnh viễn ở `LoadingOverlay` sau khi `isSyncing` chuyển thành `false`; nếu sync xong nhanh hơn `1.500 ms`, overlay giữ ổn định đủ `1.500 ms` rồi biến mất sạch sẽ không nháy.
  - Animation sóng của `CircularWavyProgressIndicator` và `LinearWavyProgressIndicator` giữ `P95 frame time <= 16.6 ms` (60Hz) / `<= 8.3 ms` (120Hz).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps" và "Profile HWUI rendering", quay từ bước `Finish` của `SetupScreen` tới khi `LoadingOverlay` ẩn và `HomeScreen` hiện ra, lưu `TC-PRF-003.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` ngay khi `LoadingOverlay` hiện, thu `framestats` -> `TC-PRF-003_gfxinfo.txt`; kiểm tra `full_scan` trong `DebugPerformanceReport_TC-PRF-003.json`.

---

### TC-PRF-004: `UnifiedPlayerSheetV2` Expand/Collapse & `PlayerSheetAnimationBenchmarks` Parity (60Hz/120Hz)
- **Màn hình / Tính năng:** Trình phát mở rộng/thu gọn (`UnifiedPlayerSheetV2` ↔ `MiniPlayerContentInternal` ↔ `FullPlayerContent`) — `UnifiedPlayerSheetV2.kt`, `UnifiedPlayerSheetLayers.kt`, `PlayerSheetAnimationBenchmarks.kt` (Modal Overlay trên `MainUI`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`).
  - Đã phát một bài hát từ các playlist định dạng `FLAC`, `MP3`, `M4A`, `OPUS` (ảnh bìa độ phân giải cao), `UnifiedPlayerSheetV2` đang ở trạng thái `COLLAPSED` (`MiniPlayer`) trên màn hình `Home`.
- **Các bước thực hiện:**
  1. Chạy `./gradlew :baselineprofile:connectedBenchmarkAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.theveloper.pixelplay.baselineprofile.PlayerSheetAnimationBenchmarks` (hoặc tái hiện thủ công chuỗi cử chỉ tương ứng trên máy).
  2. Thực hiện lần lượt: (a) chạm `MiniPlayer` mở `FullPlayerContent` rồi bấm Collapse; (b) vuốt nhanh (`steps = 12` mở, `steps = 8` đóng); (c) vuốt chậm (`steps = 55` mở và đóng); (d) kéo lửng tới giữa màn hình (`0.48 * displayHeight`) rồi thả tay; (e) kéo chạm mở rộng và lặp lại tap mở/đóng 3 chu kỳ liên tiếp.
  3. Lặp lại kiểm tra cho từng định dạng nhạc (`FLAC`, `MP3`, `M4A`, `OPUS`).
- **Kết quả kỳ vọng:**
  - `FrameTimingMetric` / `gfxinfo framestats` đạt: `P95 frame time <= 16.6 ms` trên màn 60Hz (hoặc `<= 8.3 ms` trên màn 120Hz), `Janky frames < 2%`, không drop khung hình ở Frame 1 khi chuyển từ `MiniPlayer` sang `FullPlayerContent`.
  - Phase chuyển tiếp tuân thủ `UnifiedPlayerMiniAndFullLayers`: `MiniPlayer` mờ dần trong đoạn `0.00 -> 0.22` (`alpha = 1f - f / 0.22f`), không xuất hiện chồng mờ 50%/50% kéo dài giữa MiniPlayer và FullPlayer.
  - Chuỗi cử chỉ đóng/mở lặp lại không gây tăng `frameTimeCpuMs` P99 theo thời gian.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering" (On screen as bars) + "Show taps", quay đủ 5 kiểu tương tác đóng/mở sheet, lưu `TC-PRF-004.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước chuỗi gesture rồi thu `framestats` -> `TC-PRF-004_gfxinfo.txt`; thu `PlayerSheetAnimationBenchmarks` report + `TC-PRF-004.perfetto-trace`.

---

### TC-PRF-005: `BlurEffectCache` (Quantized 4px, Max 36px) & GPU Overdraw khi kéo nửa chừng trên máy tầm trung
- **Màn hình / Tính năng:** Hiệu ứng làm mờ nền khi kéo `UnifiedPlayerSheetV2` (`BlurEffectCache`, `disableBlurAllOver`) — `MainActivity.kt`, `SettingsCategoryScreen.kt` (Modal Overlay trên `MainUI`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị tầm trung (Android 12+ hỗ trợ `RenderEffect.createBlurEffect`, 4 GB RAM, GPU tầm trung như Adreno 610), cài build **`benchmark` hoặc `release`**.
  - Thư viện có bài hát đang phát, `HomeScreen` hoặc `LibraryScreen` (nhiều ảnh bìa hiển thị phía sau).
- **Các bước thực hiện:**
  1. Đảm bảo tùy chọn **Disable blur effects** (`disableBlurAllOver`) đang **TẮT**. Bật **Debug GPU Overdraw** trong Developer Options.
  2. Chạm giữ `MiniPlayer` và kéo chậm qua dải `expansionFraction = 0.05 .. 0.95` trong 3 giây (vùng `BlurEffectCache` tạo tối đa 9 mức blur lượng tử hóa theo bước 4px, tối đa 36px).
  3. Kéo lên chạm đỉnh (`fraction >= 0.99f`) để xác nhận nền phía sau được ẩn (`alpha = 0f`, `renderEffect = null`).
  4. Vào **Settings → Appearance** (`SettingsCategoryScreen.kt`), bật **Disable blur effects** (`disableBlurAllOver = true`), quay lại kéo chậm `MiniPlayer` tương tự bước 2 và so sánh frame time.
- **Kết quả kỳ vọng:**
  - Khi `fraction >= 0.99f`, layer nền ẩn hoàn toàn (`alpha = 0f`, `renderEffect = null`), loại bỏ hoàn toàn GPU overdraw và offscreen render target phía sau `FullPlayerContent`.
  - Khi kéo chậm trong dải `0.05 .. 0.95` với blur bật: `P95 frame time <= 16.6 ms` (60Hz), không xảy ra spike tạo `AndroidRenderEffect` mới mỗi frame (tối đa ~9 mức lượng tử hóa), `Janky frames < 3%` trên máy Adreno 610.
  - Khi `disableBlurAllOver == true`, `renderEffect == null` suốt quá trình kéo và GPU frame time giảm rõ rệt so với khi bật blur.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering" + "Debug GPU Overdraw", quay 2 lượt kéo chậm (Bật blur vs `disableBlurAllOver = true`), lưu `TC-PRF-005.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` cho từng lượt, thu `TC-PRF-005_gfxinfo.txt`; bật **Advanced Diagnostics** (`MainThreadStallMonitor`), bấm **Mark Lag Now** nếu khung hình vượt 16.6ms và xuất `DebugPerformanceReport_TC-PRF-005.json`.

---

### TC-PRF-006: `FullPlayerContent` Pre-warming & Zero Re-measurement ở Frame 1 (`UnifiedPlayerMiniAndFullLayers`)
- **Màn hình / Tính năng:** Pre-warm `FullPlayerContent` khi sheet đang thu gọn — `UnifiedPlayerSheetLayers.kt`, `PrewarmFullPlayerState.kt` (Modal Overlay trên `MainUI`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`).
  - Vừa mở app hoặc vừa chuyển bài mới từ danh sách bài hát, `UnifiedPlayerSheetV2` đang ở trạng thái `COLLAPSED` (`MiniPlayer`).
- **Các bước thực hiện:**
  1. Từ `LibrarySongsTab`, bấm phát một bài hát mới (có lyrics và ảnh bìa mới), giữ `UnifiedPlayerSheetV2` ở trạng thái `COLLAPSED` trong ~1 giây để `rememberPrewarmFullPlayer` hoàn tất pre-warm ở bounds đích (`targetContentHeightPx`, `measureWidth`).
  2. Thực hiện 1 cú chạm nhanh hoặc vuốt ngắn mở rộng `FullPlayerContent` lần đầu tiên.
  3. Chuyển sang bài hát khác khi `FullPlayerContent` đang thu gọn rồi mở rộng lại ngay lập tức (trong 200ms).
- **Kết quả kỳ vọng:**
  - Frame đầu tiên (`Frame 1`) của animation mở rộng **không** có xung đo lại (`re-measurement`) toàn cây `FullPlayerContent` (đã đo sẵn trong `.layout { ... }` và ẩn ngoài viewport ở `IntOffset(0, 10000)` khi `fraction <= 0.01f`).
  - Thời gian Frame 1 (`totalDuration` trong `framestats` / `Perfetto` `Choreographer#doFrame`) đạt `<= 16.6 ms` (60Hz) / `<= 10 ms` (120Hz), không có khựng frame đầu khi tap mở `MiniPlayer`.
  - Khi ở trạng thái `COLLAPSED`, `isSliderUiVisiblyMounted == false`, bộ đếm vị trí phát giảm về nhịp MiniPlayer (`MINIPLAYER_TICK_MS` 1s) thay vì ticker 250ms, không gây wake-up/recomposition thừa.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering", quay khoảnh khắc chuyển bài ở MiniPlayer rồi chạm mở `FullPlayerContent`, lưu `TC-PRF-006.mp4`.
  - **Đo đạc / Công cụ:** Thu `TC-PRF-006.perfetto-trace` qua `Perfetto` để kiểm tra trace `Choreographer#doFrame` tại Frame 1 của expand; kết hợp `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `TC-PRF-006_gfxinfo.txt`.

---

### TC-PRF-007: Fast Fling 5.000+ bài hát trong `LibrarySongsTab` & `ExpressiveScrollBar`
- **Màn hình / Tính năng:** Cuộn nhanh danh sách bài hát lớn & Thanh cuộn nhanh biểu cảm (`ExpressiveScrollBar`) — `LibraryScreen.kt`, `LibrarySongsTab.kt`, `ExpressiveScrollBar.kt` (Route: `Screen.Library` → `LibraryTabId.SONGS`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`), thực hiện trên máy tầm trung (4 GB RAM).
  - Thư viện đã sync **>= 5.000 bài hát** với ảnh bìa đa dạng.
  - Bật hiển thị thanh cuộn (`showScrollbar = true`, `LocalShowScrollbar = true`).
- **Các bước thực hiện:**
  1. Mở tab **Library → Songs** (`LibraryTabId.SONGS`).
  2. Thực hiện 5 cú vuốt fling tốc độ cao liên tiếp từ trên xuống dưới qua toàn bộ danh sách 5.000+ bài hát.
  3. Chạm giữ tay nắm của `ExpressiveScrollBar` ở mép phải màn hình, kéo nhanh từ đầu (0%) xuống cuối (100%) rồi kéo ngược lên đầu trong 4 giây.
  4. Đổi `SortOption` (từ `Title A-Z` sang `Artist` hoặc `Date Added`) qua `LibrarySortBottomSheet` và lặp lại thao tác kéo `ExpressiveScrollBar`.
- **Kết quả kỳ vọng:**
  - Trong suốt quá trình fling nhanh và kéo `ExpressiveScrollBar`: FPS duy trì `>= 57 fps` (60Hz) hoặc `>= 110 fps` (120Hz), `Janky frames < 2%`, `P95 frame time <= 16.6 ms`.
  - Nhãn chữ cái / thông tin trên `ExpressiveScrollBar` cập nhật khớp với `SortOption` hiện hành, không nhảy sai nhãn, không lag khi `AxisObservationTracker` tính bước nhảy item.
  - Thumb `ExpressiveScrollBar` không che khuất nút `More` (`3 chấm`) hoặc chạm nhầm item khi đang kéo sát mép.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering" + "Show taps", quay cả pha fling danh sách và pha kéo `ExpressiveScrollBar` sau khi đổi `SortOption`, lưu `TC-PRF-007.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước khi cuộn, thu `framestats` -> `TC-PRF-007_gfxinfo.txt`; thu `TC-PRF-007.perfetto-trace`; bấm **Mark Lag Now** nếu có frame stall -> `DebugPerformanceReport_TC-PRF-007.json`.

---

### TC-PRF-008: Cuộn nhanh lưới 500+ Album & `LibraryGridScrollIdleEffects` (`SCROLL_IDLE_SETTLE_DELAY_MS = 90L`)
- **Màn hình / Tính năng:** Lưới Album/Artist lớn & Trì hoãn nạp ảnh/palette khi dừng cuộn — `LibraryMediaTabs.kt`, `LibraryGridPerformanceEffects.kt`, `SmartImage.kt` (Route: `Screen.Library` → `LibraryTabId.ALBUMS`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`) trên máy tầm trung (4 GB RAM).
  - Thư viện có **>= 500 album** (ảnh bìa khác nhau).
- **Các bước thực hiện:**
  1. Mở **Library → Albums** (`LibraryTabId.ALBUMS`).
  2. Vuốt fling tốc độ cao qua 300+ ô lưới album liên tục trong 3 giây (không dừng lại quá 90ms).
  3. Dừng tay đột ngột để kích hoạt `LibraryGridScrollIdleEffects` (`delay(90L)` → `imageLoader.enqueue` cho `PREFETCH_AHEAD_COUNT = 6` + `themeStateHolder.hydrateAlbumColorSchemes` cho `HYDRATE_AHEAD_COUNT = 4`).
  4. Ngay sau khi vừa dừng ~100ms, vuốt tiếp ngay để kiểm tra khả năng hủy `collectLatest` hợp tác.
- **Kết quả kỳ vọng:**
  - Trong khi đang fling (`gridState.isScrollInProgress == true`), không phát sinh giải mã bitmap lớn hay trích xuất palette MCU trên đường dẫn nóng; FPS duy trì `>= 57 fps` (60Hz) / `>= 110 fps` (120Hz), `Janky frames < 2.5%`.
  - Sau khi dừng cuộn `~90 ms`, ảnh bìa `256x256` (`LibraryGridArtworkTargetSize`) hiển thị đầy đủ trong `<= 250 ms` mà không bị nháy placeholder lặp đi lặp lại.
  - Khi người dùng cuộn tiếp ngay sau `~100 ms`, coroutine `collectLatest` trước đó hủy gọn, không gây giật khựng do tranh chấp CPU/IO.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering", quay rõ quá trình fling lưới album, dừng lại thấy ảnh nạp và tiếp tục fling, lưu `TC-PRF-008.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `TC-PRF-008_gfxinfo.txt`; thu `Perfetto` (theo dõi `ColorSchemeProcessor.getOrExtractSeed`) -> `TC-PRF-008.perfetto-trace`.

---

### TC-PRF-009: Tìm kiếm tức thời FTS4 (`SongSearchFtsEntity`) khi gõ nhanh liên tục trên 5.000+ bài hát
- **Màn hình / Tính năng:** Thanh tìm kiếm & Chỉ mục FTS4 (`@Fts4(tokenizer = "unicode61")` bảng `songs_fts`) — `SearchScreen.kt`, `SongSearchFtsEntity.kt` (Route: `Screen.Search`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`).
  - Thư viện có **>= 5.000 bài hát** gồm cả ký tự Unicode có dấu tiếng Việt, tiếng Nhật/Hàn/Ả Rập.
- **Các bước thực hiện:**
  1. Mở màn hình **Search** (`Screen.Search`), chạm vào `DockedSearchBar` để bật bàn phím.
  2. Gõ nhanh liên tục chuỗi ký tự thay đổi liên hoàn (ví dụ: `"a"`, `"al"`, `"alb"`, `"albu"`, `"album"`, xóa lùi nhanh từng ký tự, rồi gõ chuỗi Unicode `"thư"` / `"夜の"`) ở tốc độ ~6–8 ký tự/giây.
  3. Chuyển đổi nhanh các `FilterChip` (`All`, `Songs`, `Albums`, `Artists`, `Playlists`) ngay sau khi kết quả vừa trả về.
  4. Cuộn nhanh danh sách kết quả tìm kiếm trả về khi bàn phím IME đang mở.
- **Kết quả kỳ vọng:**
  - Bàn phím không bị trễ ký tự (input lag `<= 50 ms`), khung hình không bị đơ khi Room truy vấn `songs_fts`.
  - Kết quả tìm kiếm cập nhật đúng theo truy vấn cuối cùng (không xảy ra race condition hiển thị kết quả cũ của từ khóa ngắn đè lên từ khóa dài vừa gõ).
  - `P95 frame time <= 16.6 ms` (60Hz) trong khi gõ và cuộn kết quả; không có `MainThreadStallMonitor` `frame_stall >= 100 ms`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps" + "Profile HWUI rendering", quay thao tác gõ nhanh và đổi filter chip trên `SearchScreen`, lưu `TC-PRF-009.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `TC-PRF-009_gfxinfo.txt`; xuất `DebugPerformanceReport_TC-PRF-009.json` nếu xuất hiện trễ khung hình.

---

### TC-PRF-010: `AlbumCarouselSection` Skip Liên Tục & Nội suy đồng thời 48-Role `ColorScheme`
- **Màn hình / Tính năng:** Chuyển bài nhanh (`SKIP_COMMAND_GUARD_MS = 96L`, `defaultSpatialSpec()`) & `rememberBatchAnimatedColorScheme` (`slowEffectsSpec()`, 48-role `lerpColorScheme`) — `FullPlayerContent.kt`, `RoundedParallaxCarousell.kt`, `AlbumCarouselSelection.kt`, `SheetThemeState.kt`, `ColorSchemeProcessor.kt` (Modal `FullPlayerContent`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`).
  - `playerThemePreference == ALBUM_ART`, queue hiện tại có **>= 20 bài hát** với ảnh bìa màu sắc tương phản mạnh và độ phân giải cao (chưa nằm trong `seedMemoryCache` ở lượt đầu).
- **Các bước thực hiện:**
  1. Mở `FullPlayerContent` (trạng thái `EXPANDED`).
  2. Bấm nút **Next** liên tục 10 lần với nhịp ~150ms/lần trên `AnimatedPlaybackControls`, sau đó bấm **Previous** 5 lần liên tiếp.
  3. Thực hiện vuốt ngang trực tiếp trên `AlbumCarouselSection` (`ONE_PEEK` hoặc `NO_PEEK`) kéo nửa chừng qua trang kế tiếp để quan sát `swipeTargetScheme` blend màu nền theo thời gian thực (`lerpColorScheme`), rồi thả tay cho chuyển bài.
  4. Lặp lại ở chế độ `NO_PEEK` và kiểm tra sau khi dừng cuộn (`settleEpsilon = 0.001f`).
- **Kết quả kỳ vọng:**
  - Carousel skip (`defaultSpatialSpec()`) và nội suy 48 color role (`slowEffectsSpec()`, `dampingRatio = 1.0f`) khởi phát **đồng thời**, không có độ trễ nhân tạo hay nháy về màu hệ thống ở giữa hai bài (`lastAlbumScheme` fallback hoạt động đúng).
  - Không lệch `pendingCarouselIndex` so với bài hát thực tế đang phát trên `DualPlayerEngine` và mini-player sau chuỗi bấm nhanh 10 lần.
  - Ở `NO_PEEK`, ảnh bìa không bao giờ bị kẹt nửa chừng giữa 2 trang sau khi thả tay; `P95 frame time <= 16.6 ms` (60Hz) / `<= 8.3 ms` (120Hz), `Janky frames < 3%`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering" + "Show taps", quay chuỗi bấm Next/Previous liên hoàn và vuốt lửng `AlbumCarouselSection`, lưu `TC-PRF-010.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `TC-PRF-010_gfxinfo.txt`; thu `Perfetto` (theo dõi `ColorSchemeProcessor.getOrGenerate`) -> `TC-PRF-010.perfetto-trace`.

---

### TC-PRF-011: `CoilBitmapLoader` giải mã ảnh bìa nhúng 10–30 MB cho Notification / Lockscreen / MediaSession
- **Màn hình / Tính năng:** Giải mã bitmap IPC cho Notification / Lockscreen / External Controllers — `CoilBitmapLoader.kt`, `AlbumArtUtils.kt`, `PerformanceMetrics.kt` (Service `MusicService`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`) trên máy 4 GB RAM.
  - Playlist test gồm ít nhất 10 file FLAC/MP3 chứa ảnh bìa nhúng kích thước lớn **10 MB – 30 MB** (ví dụ ảnh PNG/JPG 4000×4000px trở lên).
  - Bật **Advanced Diagnostics** trong **Settings → Device capabilities**.
- **Các bước thực hiện:**
  1. Phát bài đầu tiên có ảnh bìa nhúng ~20 MB, sau đó bấm Next qua 8 bài liên tiếp mỗi bài cách nhau ~1 giây (kích hoạt `CoilBitmapLoader.loadBitmap` với `MAX_NOTIFICATION_ARTWORK_SIZE_PX = 1024`, `allowHardware(false)`).
  2. Kéo thanh Notification Shade xuống để xem Media Notification cập nhật ảnh bìa và khóa/mở khóa màn hình để kiểm tra Lockscreen artwork.
  3. Chuyển qua lại giữa 3 bài gần nhất để xác nhận `recentBitmapCache` (`RECENT_BITMAP_CACHE_ENTRIES = 3`) trả về kết quả cache tức thì.
  4. Mở **Settings → Device capabilities → Generate report** để kiểm tra số liệu `Artwork` và `Timings`.
- **Kết quả kỳ vọng:**
  - `PerformanceMetrics.Maxes.DECODED_ARTWORK_WIDTH` và `DECODED_ARTWORK_HEIGHT` được chặn trần ở `<= 1024 px`, không cấp phát bitmap gốc 4000×4000+ gây OOM hoặc crash TransactionTooLarge trên SystemUI IPC.
  - Thời gian `artwork_decode` (`CoilBitmapLoader`) trung bình `<= 180 ms` trên máy tầm trung (tối đa `<= 450 ms` với ảnh 20–30 MB), `artwork_large` counter tăng đúng và `recentBitmapCache` đạt cache hit khi quay lại 2 bài vừa phát.
  - Không xảy ra giật/rớt khung hình âm thanh hay stall Main Thread (`gapMs >= 100L`) trong lúc giải mã trên `Dispatchers.IO`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác chuyển bài liên tiếp kèm kéo Notification Shade kiểm tra ảnh bìa lockscreen/notification, lưu `TC-PRF-011.mp4`.
  - **Đo đạc / Công cụ:** Xuất `DebugPerformanceReport_TC-PRF-011.json` (đối chiếu `artwork_bytes`, `decoded_artwork_width/height`, `artwork_decode`, `artwork_extract`, `artwork_cache_hit/miss`) và `TC-PRF-011.perfetto-trace`.

---

### TC-PRF-012: `WidgetUpdateManager` (`widget_update`) khi chuyển bài liên tục với ảnh bìa lớn
- **Màn hình / Tính năng:** Cập nhật Glance Widgets (`BarWidget4x1`, `ControlWidget4x2`, `GridWidget2x2`, `PixelPlayGlanceWidget`) — `WidgetUpdateManager.kt`, `BarWidget4x1.kt`, `ControlWidget4x2.kt`, `PerformanceMetrics.kt`
- **Loại:** `PERF`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`).
  - Đã ghim ít nhất 2 Glance Widgets (`BarWidget4x1` và `ControlWidget4x2`) lên màn hình chính (Home Launcher).
  - Bật **Advanced Diagnostics** trong **Settings → Device capabilities**.
- **Các bước thực hiện:**
  1. Từ thanh notification hoặc Quick Settings / Media control, bấm **Next** liên tiếp 6 lần trong vòng 2 giây qua các bài hát có ảnh bìa lớn (> 5 MB) để kiểm tra cơ chế gom xung (`FORCED_DEBOUNCE_MS = 250L`, `NORMAL_DEBOUNCE_MS = 300L`, `FOLLOW_UP_DELAY_MS = 250L`).
  2. Về Home Launcher để quan sát widget hiển thị ảnh bìa, tên bài hát và trạng thái Play/Pause mới nhất.
  3. Quay lại app, vào **Settings → Device capabilities → Generate report** xem `widget_update` và `widgetActive`.
- **Kết quả kỳ vọng:**
  - Nhờ cơ chế debounce, 6 lần chuyển bài dồn dập được gom gọn, không chạy 6 lần render Glance tuần tự gây nghẽn launcher/IPC.
  - `PerformanceMetrics.widgetActive == true`; `widget_update` avg `<= 120 ms` (max `<= 300 ms`), không gây trễ điều khiển playback.
  - Thông tin trên các Glance Widget khớp 100% với bài hát hiện tại sau khi debounce kết thúc.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác chuyển bài liên tiếp rồi quay ra Home Launcher xem trạng thái đồng bộ trên `ControlWidget4x2` & `BarWidget4x1`, lưu `TC-PRF-012.mp4`.
  - **Đo đạc / Công cụ:** Xuất `DebugPerformanceReport_TC-PRF-012.json` (kiểm tra `timings.widget_update` và `widgetActive: true`); thu `TC-PRF-012.perfetto-trace` nếu có trễ widget.

---

### TC-PRF-013: `AudioMetadataReader` (`full_scan` & `metadata_fallback_jaudiotagger`) trên 5.000+ file hỗn hợp
- **Màn hình / Tính năng:** Quét thư viện đầy đủ & đọc metadata TagLib + fallback JAudioTagger — `SyncWorker.kt`, `AudioMetadataReader.kt`, `PerformanceMetrics.kt` (Worker nền)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`).
  - Thư viện có **>= 5.000 file** hỗn hợp: FLAC 24-bit, MP3 ID3v2.3/2.4 (có file thiếu frame chuẩn để kích hoạt `readWithJAudioTagger`), WAV/DSD/OPUS/M4A.
  - Bật **Advanced Diagnostics** tại **Settings → Device capabilities**.
- **Các bước thực hiện:**
  1. Vào **Settings → Library** (`SettingsCategoryScreen.kt`), kích hoạt **Force full rescan / Rebuild database** (`SyncWorker.doWork`).
  2. Trong lúc `SyncWorker` chạy ngầm, mở **Home**, **Library → Songs**, phát thử một bài hát và kéo thanh `WavySliderExpressive`.
  3. Chờ `full_scan` hoàn tất, mở **Settings → Device capabilities → Generate report**.
- **Kết quả kỳ vọng:**
  - `SyncWorker` hoàn tất 5.000+ file mà không xảy ra OOM (`OutOfMemoryError`), không crash và `songs_scanned >= 5000`.
  - Trong lúc `SyncWorker` chạy nền, UI chính (phát nhạc, cuộn danh sách, kéo seekbar) vẫn phản hồi `<= 100 ms`, không bị `MainThreadStallMonitor` cảnh báo `frame_stall >= 100 ms`.
  - Báo cáo `DebugPerformanceReport` ghi nhận đầy đủ `full_scan`, `metadata_read`, `metadata_fallback_jaudiotagger`, `artwork_extract` (`VERBOSE = false` không làm phình chi phí log); tỷ lệ fallback JAudioTagger phản ánh đúng nhóm MP3/file lỗi tag.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác bấm rescan, tương tác UI trong lúc sync chạy ở thanh trạng thái/thông báo cho tới khi hoàn tất và mở báo cáo hiệu năng, lưu `TC-PRF-013.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước khi thao tác UI trong lúc scan rồi thu `framestats` -> `TC-PRF-013_gfxinfo.txt`; xuất `DebugPerformanceReport_TC-PRF-013.json` (ghi nhận `full_scan`, `metadata_read`, `metadata_fallback_jaudiotagger`); thu `TC-PRF-013.perfetto-trace` để kiểm tra áp lực RAM/IO.

---

### TC-PRF-014: Phát Hi-Res 192kHz / DSD / Multichannel kèm Crossfade & Equalizer (`DualPlayerEngine`)
- **Màn hình / Tính năng:** Động cơ phát kép Crossfade/Gapless, Audio Offload fallback, Hi-Res & Equalizer — `DualPlayerEngine.kt`, `TransitionController.kt`, `HiResSampleRateCapAudioProcessor.kt`, `SurroundDownmixProcessor.kt`, `EqualizerScreen.kt` (Service `MusicService` + `Screen.Equalizer`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`).
  - Queue chứa xen kẽ: FLAC 24-bit/192kHz, file DSD (`.dsf`/`.dff`) hoặc FLAC 5.1 multichannel, và MP3 44.1kHz.
  - Bật **Crossfade** (ví dụ `4.000 ms` trong `EditTransitionScreen` hoặc Playback settings), bật **ReplayGain**, và bật **Equalizer** (`EqualizerScreen` chế độ `HYBRID` kèm Bass Boost + Virtualizer + Loudness Enhancer).
  - Bật **Advanced Diagnostics** trong **Settings → Device capabilities**.
- **Các bước thực hiện:**
  1. Phát bài FLAC 24-bit/192kHz và tua tới mốc còn 8 giây cuối để quan sát quá trình `TransitionController` / `DualPlayerEngine` chuẩn bị player phụ và thực hiện **Crossfade** sang file tiếp theo (DSD hoặc FLAC 5.1 multichannel).
  2. Trong lúc đang crossfade giữa 2 player, mở **Equalizer** (`Screen.Equalizer`), kéo nhanh các band EQ từ `-12dB` lên `+12dB`, chuyển qua lại `SLIDERS` / `GRAPH` / `HYBRID`, và điều chỉnh thanh `systemVolume`.
  3. Kiểm tra tiếp khi chuyển từ bài multichannel sang MP3 44.1kHz (có bật/tắt Audio Offload).
  4. Mở **Settings → Device capabilities → Generate report**.
- **Kết quả kỳ vọng:**
  - Quá trình crossfade giữa các sample rate khác nhau (192kHz ↔ 44.1kHz / DSD / Multichannel) không gây tiếng nổ lụp bụp (pop/click), không rớt tiếng giữa bài rồi phát lại, không deadlock `DualPlayerEngine`.
  - Giao diện `EqualizerScreen` vẽ đồ thị (`GRAPH`/`HYBRID`) và kéo thanh trượt mượt ở `>= 58 fps` (60Hz) / `>= 112 fps` (120Hz), phản hồi chạm `<= 100 ms`.
  - Báo cáo `DebugPerformanceReport` ghi nhận chính xác `playback_prepare`, `audio_decoder_init`, `transition` (thời gian chuyển tiếp), `multichannel_playbacks`, và nếu HAL reset offload thì `offload_fallbacks` ghi nhận lý do rõ ràng mà nhạc vẫn tiếp tục phát ổn định.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình thao tác tua cuối bài, chuyển sang `EqualizerScreen` kéo band EQ trong lúc crossfade diễn ra (bật ghi âm hệ thống/mic nếu cần bắt glitch âm thanh), lưu `TC-PRF-014.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước khi mở `EqualizerScreen` -> `TC-PRF-014_gfxinfo.txt`; xuất `DebugPerformanceReport_TC-PRF-014.json` kiểm tra `transition`, `playback_prepare`, `audio_decoder_init`, `offloadEvents`.

---

### TC-PRF-015: `LyricsSheet` Synced Word-by-Word (`MornyeSweepingWordSpan`), `animateToSnapIndex` & `LyricsShareCardSheet`
- **Màn hình / Tính năng:** Cuộn lời bài hát đồng bộ theo từ & Tạo thẻ chia sẻ lời bài hát — `LyricsSheet.kt`, `MornyeLyricsMotion.kt`, `LyricsShareCardSheet.kt` (Modal `LyricsSheet` trong `FullPlayerContent`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`).
  - Bài hát đang phát có lời đồng bộ theo từ (`SyncedWord` / word-by-word lyrics, tối thiểu 60 dòng) hoặc lời LRC dài (> 80 dòng) và có ảnh bìa độ phân giải cao.
- **Các bước thực hiện:**
  1. Mở `FullPlayerContent` → bấm nút mở `LyricsSheet`.
  2. Để bài hát phát liên tục qua ít nhất 3 đoạn điệp khúc có nhịp nhanh (nhiều `MornyeSweepingWordSpan` chuyển đổi liên hoàn) để quan sát auto-scroll `animateToSnapIndex` và hiệu ứng làm mờ các dòng không active (`animatedLyricsBlurEnabled`).
  3. Chọn chế độ **Share Lyrics** (chọn 4–5 dòng lời bài hát) → mở `LyricsShareCardSheet`, chuyển đổi qua lại các kiểu nền card (Blur ảnh bìa, màu Gradient, Font/Style) và bấm Export / Share ảnh.
- **Kết quả kỳ vọng:**
  - Hiệu ứng quét từng từ (`MornyeSweepingWordSpan`) và `animateToSnapIndex` khớp nhịp nhạc (độ trễ thị giác `<= 1 frame`), không giật khựng khi nhảy dòng nhanh (`Janky frames < 2%`, `P95 frame time <= 16.6 ms` / `8.3 ms`).
  - Khi render bitmap + blur trong `LyricsShareCardSheet` ở background thread, UI preview không bị đơ (> 100ms stall) và không xảy ra `OutOfMemoryError` trên máy 4 GB RAM.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering", quay quá trình phát word-by-word lyrics và thao tác chọn/export trong `LyricsShareCardSheet`, lưu `TC-PRF-015.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `TC-PRF-015_gfxinfo.txt`; thu `TC-PRF-015.perfetto-trace` kiểm tra luồng render Bitmap trong `LyricsShareCardSheet`.

---

### TC-PRF-016: Kiểm định Vật lý Motion M3 Expressive (`*SpatialSpec` vs `*EffectsSpec`, Giảm chấn `scaleY`, Không Popping Corner)
- **Màn hình / Tính năng:** Tuân thủ hệ thống vật lý M3E (`AGENTS.md` Step 3 & 4) trên `UnifiedPlayerSheetV2`, `AnimatedPlaybackControls`, `BottomToggleRow`, `NavBarShapeCache` — `UnifiedPlayerSheetV2.kt`, `AnimatedPlaybackControls.kt`, `BottomToggleRow.kt`, `ToggleSegmentButton.kt`, `MainActivity.kt`
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`).
  - Quay ở tốc độ cao (60fps/120fps screen record hoặc slow-motion camera nếu cần kiểm tra micro-morph).
- **Các bước thực hiện:**
  1. Trên `FullPlayerContent`, bấm luân phiên Play ↔ Pause nhanh 6 lần trên `AnimatedPlaybackControls` để quan sát morph hình dáng nút chính (Pill/Circle `50–60dp` khi Pause ↔ Expressive Squircle `18–26dp` khi Play) và hiệu ứng truyền lực sang nút Prev/Next.
  2. Bấm luân phiên các nút trên `BottomToggleRow`: `Shuffle`, `Repeat`, `Favorite` (và thêm `Lyrics`, `Queue` khi `showLyricsAndQueueToggles == true` trên tablet landscape fullscreen — không có `Cast`) qua `ToggleSegmentButton`: `14.dp` khi Inactive ↔ `60.dp` (`rowCorners = 60.dp`) khi Active (`ToggleSegmentButtonContainer` dùng `RoundedCornerShape` lượng tử hóa `0.5.dp` trong `shapeCache`, nằm trong container ngoài `ShapeCache.smooth60`).
  3. Vuốt kéo quá đà (overshoot) nhẹ ở `MiniPlayer` rồi mở lên `FullPlayerContent` để kiểm tra biến `visualOvershootScaleY` được giảm chấn bằng `(1f - expansion)` (`effectiveOvershootY = 1f + (visualOvershootScaleY.value - 1f) * (1f - expansion)`).
  4. Theo dõi góc bo của `UnifiedPlayerSheetV2` và thanh điều hướng (`NavBarShapeCache`) trong suốt quá trình mở rộng từ `0f -> 1f`.
- **Kết quả kỳ vọng:**
  - Toàn bộ chuyển động không gian (morph bo góc nút, mở rộng sheet, trọng lượng nút) sử dụng spring có độ nảy chuẩn (`fastSpatialSpec` / `defaultSpatialSpec` / `slowSpatialSpec`); toàn bộ chuyển đổi màu sắc và alpha/tint (chuyển màu nút active, fade `MiniPlayer`, đổi màu nền `AlbumArt`) sử dụng đường cong tắt dần tới hạn (`*EffectsSpec()`, `dampingRatio = 1.0f`), **tuyệt đối không có hiện tượng nhấp nháy nảy ngược màu/độ mờ**.
  - Khi mở rộng lên `FullPlayerContent`, ảnh bìa vuông trong `AlbumCarouselSection` và các nút tròn không bị méo tỷ lệ `scaleY != scaleX` (`effectiveOvershootY` tiến về `1.0f` khi `expansion -> 1f`).
  - Không xảy ra hiện tượng "corner popping" (nhảy đột ngột hình dạng góc) do chuyển đổi qua lại giữa `AbsoluteSmoothCornerShape` và `RoundedCornerShape` giữa chừng animation trên cùng một thành phần (`ToggleSegmentButtonContainer` giữ nhất quán `RoundedCornerShape` trong `shapeCache`; `UnifiedPlayerSheetV2` và `NavBarShapeCache` giữ nhất quán đường bo `AbsoluteSmoothCornerShape` / `NavBarShapeCache`).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay khung hình cận các nút `AnimatedPlaybackControls`, `BottomToggleRow` và góc bo của `UnifiedPlayerSheetV2` ở 60fps/120fps, lưu `TC-PRF-016.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước khi bấm morph nút, thu `framestats` -> `TC-PRF-016_gfxinfo.txt`; kiểm tra từng frame video trong trình phát từng khung (frame-by-frame scrub) để xác nhận không có overshooting ở alpha/color và không có corner-popping.

---

### TC-PRF-017: Kiểm tra Cô lập Pha Compose (Draw/Layout Phase Isolation) trên `WavySliderExpressive` & `UnifiedPlayerSheetV2`
- **Màn hình / Tính năng:** Cô lập recomposition trong draw/layout phase — `WavySliderExpressive.kt`, `UnifiedPlayerSheetV2.kt`, `UnifiedPlayerSheetLayers.kt` (Modal `FullPlayerContent`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Dùng Android Studio Layout Inspector (kèm "Show Recomposition Counts" trên build tương thích kiểm tra recomposition, và kiểm chứng lại frame time trên build `benchmark`/`release`).
  - Nhạc đang phát trên `FullPlayerContent` với `WavySliderExpressive` đang chạy sóng liên tục (`isPlaying = true`, `isVisible = true`).
- **Các bước thực hiện:**
  1. Giữ nguyên `FullPlayerContent` trong 10 giây khi nhạc đang phát (không chạm màn hình) để đo số lần recompose của `FullPlayerContent`, `AlbumCarouselSection`, `AnimatedPlaybackControls` và `WavySliderExpressive`.
  2. Chạm kéo `WavySliderExpressive` qua lại liên tục trong 5 giây.
  3. Kéo `UnifiedPlayerSheetV2` lên/xuống chậm trong 5 giây rồi kiểm tra số lần remeasure/recompose ở nút gốc `UnifiedPlayerSheetV2` và `FullPlayerContent`.
- **Kết quả kỳ vọng:**
  - Trong 10 giây phát nhạc đứng yên: hiệu ứng sóng và tiến trình slider (`() -> Float` đọc trong `Canvas` / `derivedStateOf`) **không** làm recompose `FullPlayerContent`, `AlbumCarouselSection` hay `AnimatedPlaybackControls` (recomposition count = 0 hoặc chỉ ở composable text thời gian nhỏ nhất).
  - Trong khi kéo dọc `UnifiedPlayerSheetV2`: đọc `visualSheetTranslationYProvider()` trong placement block `.layout { ... }` và `graphicsLayer { ... }`, không làm recompose hay re-measure toàn cây `FullPlayerContent`.
  - Trên bản `benchmark`/`release`, `P95 frame time` khi kéo slider và kéo sheet duy trì `<= 16.6 ms` (60Hz) / `<= 8.3 ms` (120Hz).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình Layout Inspector hiển thị bộ đếm recomposition song song với thao tác phát nhạc / kéo slider / kéo sheet, lưu `TC-PRF-017.mp4`.
  - **Đo đạc / Công cụ:** Export ảnh chụp Layout Inspector Recomposition Counts + đo `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trên bản `benchmark`/`release` -> `TC-PRF-017_gfxinfo.txt`.

---

### TC-PRF-018: Soak Test Phiên Dài (45–60 phút) — Thermal Throttling, Memory Leak & GC Churn
- **Màn hình / Tính năng:** Phát nhạc liên tục phiên dài, chuyển màn hình & chẩn đoán nội bộ — `MainActivity.kt`, `DualPlayerEngine.kt`, `MainThreadStallMonitor.kt`, `PerformanceMetrics.kt`, `DeviceCapabilitiesScreen.kt`
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị tầm trung (4 GB RAM), cài build **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`).
  - Bật **Advanced Diagnostics** (`MainThreadStallMonitor`) tại **Settings → Device capabilities**.
  - Thư viện >= 5.000 bài (bao gồm Hi-Res FLAC + ảnh bìa lớn), bật Crossfade + EQ + Glance Widget.
- **Các bước thực hiện:**
  1. Ghi nhận baseline RAM trước khi test bằng `adb shell dumpsys meminfo com.theveloper.pixelplay`.
  2. Cho phát nhạc liên tục trong **45–60 phút**, cứ mỗi 5 phút thực hiện 1 vòng thao tác: mở `FullPlayerContent` → mở `LyricsSheet` → mở `QueueBottomSheet` (kéo reorder 2 bài) → đóng sheet → duyệt `Home` → `Search` (gõ 2 từ khóa) → `Library` (cuộn 500 bài) → `Equalizer` → về `Home`.
  3. Nếu thấy hiện tượng khựng nhẹ ở cuối phiên, vào **Settings → Device capabilities** bấm **Mark Lag Now**.
  4. Tại phút thứ 60, thu `dumpsys meminfo`, `gfxinfo`, và xuất **Performance report → Generate report / Share**.
- **Kết quả kỳ vọng:**
  - Ứng dụng không crash (`OutOfMemoryError`, `DeadObjectException`), không bị hệ thống kill ngầm khi đang phát nhạc.
  - Mức tiêu thụ Java Heap / Native Heap / Graphics memory (`dumpsys meminfo`) ổn định, không tăng tuyến tính liên tục sau mỗi vòng thao tác (`ColorSchemeProcessor` LRU 512/256, `CoilBitmapLoader` LRU 3 entries, `PerformanceMetrics` ring buffer 20 offload events và `AdvancedPerformanceDiagnostics` `MAX_EVENTS = 120` giữ bộ nhớ phẳng).
  - Ở phút thứ 60, tốc độ cuộn `Library` và mở `UnifiedPlayerSheetV2` vẫn đạt `>= 55 fps` (60Hz), `Janky frames < 3%`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay 2 clip ngắn đối chứng (phút thứ 1 và phút thứ 60 với cùng thao tác mở sheet + cuộn Library bật "Profile HWUI rendering"), lưu `TC-PRF-018.mp4`.
  - **Đo đạc / Công cụ:** Ghi `dumpsys meminfo com.theveloper.pixelplay` tại t=0, 15, 30, 45, 60 phút; chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước vòng thao tác phút thứ 60 rồi thu `framestats` -> `TC-PRF-018_gfxinfo.txt`; bấm **Mark Lag Now** và xuất `DebugPerformanceReport_TC-PRF-018.json` (có `USER_MARK` `lag_mark` & `FRAME_STALL` timeline nếu có).

---

## Phần B: Kịch bản Bất thường Trải nghiệm & Biên tương tác (`UX-EDGE`)

### TC-PRF-019: Xung đột cử chỉ đa tầng trên `FullPlayerContent` (Carousel Ngang vs Collapse Sheet Dọc vs `WavySliderExpressive`)
- **Màn hình / Tính năng:** Phân giải cử chỉ trên `FullPlayerContent` — `UnifiedPlayerSheetV2.kt`, `RoundedParallaxCarousell.kt`, `WavySliderExpressive.kt`, `SheetVerticalDragGestureHandler.kt` (Modal `FullPlayerContent`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - `UnifiedPlayerSheetV2` đang ở trạng thái `EXPANDED` (`FullPlayerContent`), queue có >= 5 bài hát.
- **Các bước thực hiện:**
  1. Đặt ngón tay lên giữa ảnh bìa trong `AlbumCarouselSection` và vuốt **chéo 45 độ** xuống-trái (vừa có thành phần ngang chuyển bài, vừa có thành phần dọc thu gọn sheet).
  2. Thực hiện thao tác kéo ngang `AlbumCarouselSection` đi ~30%, giữ ngón tay rồi kéo ngược xuống dưới để xem sheet dọc có cướp cử chỉ giữa chừng không.
  3. Đặt ngón tay đúng vào nút thumb của `WavySliderExpressive` và kéo ngang nhanh rồi trượt ngón tay xuống dưới 40dp trong khi vẫn giữ tay.
  4. Thử kéo dọc từ vùng trống header / tên bài hát phía dưới ảnh bìa để thu gọn sheet.
- **Kết quả kỳ vọng:**
  - Cử chỉ khóa trục (axis lock) dứt khoát: nếu bắt đầu bằng vuốt ngang `AlbumCarouselSection` hoặc kéo `WavySliderExpressive`, `UnifiedPlayerSheetV2` **không** bị kéo tuột xuống nửa chừng cùng lúc.
  - Khi đang kéo `WavySliderExpressive` và ngón tay trượt hơi lệch dọc khỏi đường track, vị trí tua vẫn theo sát ngón tay đến khi nhấc tay (`onValueChangeFinished` / `onValueCommit`), không bị biến thành thao tác đóng player.
  - Sau mọi tổ hợp kéo chéo, sheet không bao giờ bị kẹt ở vị trí lửng giữa `COLLAPSED` và `EXPANDED`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps" + "Pointer location" (nếu cần thấy quỹ đạo ngón tay chéo 45°), quay đủ 4 bước trên `FullPlayerContent`, lưu `TC-PRF-019.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra log `PlayerSheetState` / quan sát trực quan không có trạng thái kẹt; ghi `TC-PRF-019_gfxinfo.txt` nếu có giật khi khóa trục.

---

### TC-PRF-020: Xung đột `NestedScrollConnection` trong `QueueBottomSheet` (Scroll vs Sheet Dismiss vs Drag-Reorder vs Swipe-Dismiss)
- **Màn hình / Tính năng:** Danh sách hàng chờ đa cử chỉ (`QueueBottomSheet`) — `QueueBottomSheet.kt`, `QueueItemDismissGestureHandler.kt`, `UnifiedPlayerSheetV2.kt` (Overlay `QueueBottomSheet`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - `FullPlayerContent` đang mở, queue có >= 30 bài hát, mở `QueueBottomSheet`.
- **Các bước thực hiện:**
  1. Cuộn `LazyColumn` trong `QueueBottomSheet` xuống giữa danh sách (item #15), sau đó vuốt kéo nhanh lên trên để danh sách chạm đỉnh (`firstVisibleItemIndex == 0 && scrollOffset == 0`) trong cùng 1 cú kéo liên tục xem `NestedScrollConnection` (`onPreScroll` / `onPostScroll`) bàn giao sang kéo đóng sheet như thế nào.
  2. Kéo xuống làm `QueueBottomSheet` tụt xuống ~25% rồi đẩy ngược lên lại và thả tay.
  3. Tại item #1 (ngay dưới bài đang phát), nhấn giữ tay nắm `DragIndicator` để kéo sắp xếp lại (`ReorderableItem`) vượt qua bài đang phát (`isCurrentSong`), rồi thả xuống.
  4. Vuốt ngang một item trong hàng chờ để xóa bài (`QueueItemDismissGestureHandler`), ngay khi `QueueUndoBar` hiện ra ở đáy, lập tức vuốt tiếp xuống để đóng `QueueBottomSheet`.
- **Kết quả kỳ vọng:**
  - Khi danh sách đang ở item #15 và kéo xuống, danh sách cuộn về đỉnh mượt mà trước khi chuyển sang đóng sheet (hoặc đóng có kiểm soát khi chạm biên trên theo `onPostScroll`), không có hiện tượng giật nảy hai lần.
  - Kéo sắp xếp lại (`ReorderableItem`) hoạt động đúng, không bị `NestedScrollConnection` hoặc swipe-dismiss ngang cướp cử chỉ; item `isCurrentSong` morph shape đúng (`22dp` ↔ `60dp` pill).
  - Vuốt xóa bài hiển thị `QueueUndoBar` với đúng tên bài vừa xóa; đóng `QueueBottomSheet` không làm kẹt overlay hay mất khả năng chạm vào `FullPlayerContent` phía dưới.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay toàn bộ 4 bước tương tác trên `QueueBottomSheet`, lưu `TC-PRF-020.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `TC-PRF-020_gfxinfo.txt` (kiểm tra khi drag-reorder & nested scroll).

---

### TC-PRF-021: Xung đột cử chỉ trong `LyricsSheet` (User Scroll vs Auto-Scroll, `resetImmersiveTimer`, `LyricsSyncControls` & `onDragCancel`)
- **Màn hình / Tính năng:** Cử chỉ đọc & chỉnh đồng bộ lời bài hát (`LyricsSheet`) — `LyricsSheet.kt`, `LyricsSyncControls.kt` (Modal `LyricsSheet`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Bài hát đang phát có synced lyrics (>= 50 dòng), mở `LyricsSheet` từ `FullPlayerContent`.
- **Các bước thực hiện:**
  1. Đợi ~5 giây để `LyricsSheet` vào chế độ Immersive (ẩn bớt toolbar) và đang tự cuộn theo nhạc (`animateToSnapIndex`).
  2. Chạm cuộn thủ công danh sách lời bài hát xuống đoạn cuối khi nhạc vẫn ở đoạn đầu, xác nhận `resetImmersiveTimer()` đánh thức toolbar và xuất hiện nút/cơ chế nhảy về dòng hiện tại (hoặc resume auto-scroll) mà không bị giật giành lại scroll ngay lập tức.
  3. Tách biệt hai loại tương tác trên toolbar & cử chỉ chuyển bài: (a) mở `LyricsSyncControls` và bấm liên tiếp 5 nút `FilledTonalButton` (`-0.5s`, `-0.1s`, reset ở giữa, `+0.1s`, `+0.5s` — không có thanh kéo); (b) thực hiện vuốt ngang chuyển bài trên vùng thân `LyricsSheet` (`detectDragGestures`) rồi ngắt giữa chừng (kéo Notification Shade xuống hoặc gửi `ACTION_CANCEL`) để kích hoạt `onDragCancel` trong `LyricsSheet.kt`.
  4. Chạm trực tiếp vào 1 dòng lời bài hát bất kỳ ở giữa danh sách để seek bài hát tới dòng đó.
- **Kết quả kỳ vọng:**
  - Khi người dùng tự cuộn, `animateToSnapIndex` nhường quyền điều khiển cho người dùng, không giằng co kéo ngược danh sách ngay khi ngón tay vừa nhấc lên.
  - Mọi tương tác cuộn, bấm 5 nút offset trên `LyricsSyncControls` hay kéo ngang trên `LyricsSheet` đều gọi `resetImmersiveTimer()`, hiển thị đầy đủ toolbar và cập nhật chính xác `offsetMillis`; khi `onDragCancel` kích hoạt ở cử chỉ vuốt ngang chuyển bài, `isSwipeActive` đặt về `false`, `dragOffset` đặt về `0f` và `swipeProgress` thu hồi về `0f` mượt mà, không kích hoạt chuyển bài ngoài ý muốn.
  - Chạm vào một dòng synced lyric đưa playback đến đúng timestamp của dòng đó và đồng bộ lại highlight chính xác.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay đủ quá trình chờ Immersive, tự cuộn, mở `LyricsSyncControls` và tap seek dòng lyric, lưu `TC-PRF-021.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `TC-PRF-021_gfxinfo.txt`.

---

### TC-PRF-022: Predictive Back Race Condition trên `UnifiedPlayerSheetV2` (`PlayerSheetPredictiveBackHandler`)
- **Màn hình / Tính năng:** Cử chỉ Predictive Back API 34+ & Hủy Back giữa chừng trên Player Sheet — `PlayerSheetPredictiveBackHandler.kt`, `UnifiedPlayerSheetV2.kt` (Android 14+ Gesture Navigation)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị chạy Android 14+ (API 34+), bật **Gesture Navigation** (Predictive Back được bật).
  - `UnifiedPlayerSheetV2` đang ở trạng thái `EXPANDED` (`FullPlayerContent`), không có sub-overlay (`Queue`/`Cast`) mở.
- **Các bước thực hiện:**
  1. Vuốt từ cạnh trái hoặc phải vào giữa màn hình để kích hoạt `PlayerSheetPredictiveBackHandler` (`backEvent.progress` lên khoảng `0.45`), giữ 0.5 giây rồi kéo ngược trở lại mép màn hình để **hủy** thao tác Back (`CancellationException`).
  2. Lặp lại thao tác vuốt Back tới `progress ~0.6` rồi thả tay để **hoàn tất** Back (thu gọn về `MiniPlayer`).
  3. Ngay khi đang trong animation mở `MiniPlayer` → `FullPlayerContent` (khoảng 150ms đầu), thực hiện ngay một cú vuốt Back nhanh từ mép màn hình.
  4. Kiểm tra trường hợp đặt một ngón tay kéo dọc `UnifiedPlayerSheetV2` xuống ~30% đồng thời dùng ngón khác vuốt cạnh Back.
- **Kết quả kỳ vọng:**
  - Khi hủy Predictive Back ở bước 1: `predictiveBackCollapseFraction` animate mượt về `0f`, `playerViewModel.sheetState` vẫn là `EXPANDED`, sheet không bị kẹt nửa chừng hay nhảy chớp vị trí, nền phía sau trở lại `alpha = 0f` (`BlurEffectCache` không kẹt blur).
  - Khi hoàn tất Back ở bước 2: `sheetMotionController.snapTo(...)` bàn giao liền mạch từ `progressAtRelease` về vị trí `sheetCollapsedTargetY`, không nảy ngược lên trên rồi mới tụt xuống.
  - Ở bước 3 & 4 (race condition): không xảy ra crash, không treo cảm ứng và sheet kết thúc ở một trong hai trạng thái hợp lệ (`COLLAPSED` hoặc `EXPANDED`).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay rõ các thao tác vuốt Back từ cạnh màn hình (cả hủy và hoàn tất + race condition lúc đang drag/animate), lưu `TC-PRF-022.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `TC-PRF-022_gfxinfo.txt` (kiểm tra tính mượt của transition bàn giao).

---

### TC-PRF-023: Predictive Back trên `LyricsSheet` & `QueueBottomSheet` + Toolbar ở Empty State (`showSyncedLyrics == null`)
- **Màn hình / Tính năng:** Predictive Back cho sub-sheets & hiển thị nút điều hướng ở mọi trạng thái lời — `LyricsPredictiveBackHandler.kt`, `LyricsSheet.kt`, `UnifiedPlayerSheetV2.kt` (`queuePredictiveBackProgress`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị chạy Android 14+ (API 34+) bật Gesture Navigation.
  - Chuẩn bị 2 bài hát: (A) bài có synced lyrics, (B) bài hoàn toàn **không có lời** (`showSyncedLyrics == null` / empty state).
- **Các bước thực hiện:**
  1. Phát bài (A), mở `FullPlayerContent` → mở `LyricsSheet`. Vuốt Back cạnh màn hình tới `progress ~0.5` để xem hiệu ứng thu phóng/mờ của `LyricsPredictiveBackHandler`, rồi kéo ngược lại mép để hủy Back.
  2. Vuốt Back hoàn tất để đóng `LyricsSheet` về `FullPlayerContent`, sau đó bấm nút Back lần nữa để kiểm tra sheet chính thu gọn đúng thứ tự (không đóng cả `FullPlayerContent` cùng lúc với `LyricsSheet`).
  3. Mở `QueueBottomSheet` trên `FullPlayerContent`, thực hiện vuốt Back tới `progress ~0.4` rồi hủy (`queuePredictiveBackProgress.animateTo(0f)`), rồi vuốt Back hoàn tất để đóng `QueueBottomSheet`.
  4. Phát bài (B) (không có lời, đang ở trạng thái loading/empty `showSyncedLyrics == null`), mở `LyricsSheet` và kiểm tra sự hiện diện của nút **Back** và **More** trên thanh điều hướng / toolbar.
- **Kết quả kỳ vọng:**
  - Hủy Predictive Back trên cả `LyricsSheet` và `QueueBottomSheet` đều phục hồi `alpha = 1f`, `scale = 1f`, `translationY = 0f` mượt mà, không bị kẹt nửa thu phóng hoặc tối scrim vĩnh viễn.
  - Thứ tự ưu tiên Back chính xác: đóng overlay trên cùng (`LyricsSheet` / `QueueBottomSheet`) trước, không xuyên qua đóng luôn `FullPlayerContent`.
  - Ngay cả khi `showSyncedLyrics == null` (đang tải hoặc không có lời bài hát), các nút điều hướng **Back** và **More** luôn hiển thị rõ ràng và bấm được.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay đủ cả 4 bước (Predictive Back trên Lyrics, Queue, và Empty State của LyricsSheet), lưu `TC-PRF-023.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra trực quan clip video + `TC-PRF-023_gfxinfo.txt` nếu có giật lúc đóng `LyricsSheet` / `QueueBottomSheet`.

---

### TC-PRF-024: Hủy kéo (`onDragCancel`) trên `MiniPlayer` Dismiss Ngang & `ExpressiveScrollBar`
- **Màn hình / Tính năng:** Phục hồi trạng thái khi cử chỉ bị hệ thống ngắt (`MotionEvent.ACTION_CANCEL`) — `UnifiedPlayerSheetV2.kt`, `MiniPlayerDismissGestureHandler.kt`, `ExpressiveScrollBar.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Nhạc đang phát, `UnifiedPlayerSheetV2` ở trạng thái `COLLAPSED` (`MiniPlayer`) ở đáy màn hình.
  - Trên `LibrarySongsTab` có >= 5.000 bài hát và `ExpressiveScrollBar` đang hiển thị.
- **Các bước thực hiện:**
  1. Kéo ngang `MiniPlayerContentInternal` sang phải khoảng `30%` chiều rộng màn hình (chưa vượt ngưỡng `dismissThresholdPx = screenWidthPx * 0.4f`), sau đó mô phỏng gián đoạn hệ thống (`ACTION_CANCEL` qua ADB `input motionevent CANCEL`, hoặc nhận cuộc gọi/kéo Notification Shade xuống trong khi vẫn giữ tay).
  2. Thả tay / đóng Notification Shade để kiểm tra trạng thái `MiniPlayer`.
  3. Tại `LibrarySongsTab`, chạm giữ kéo `ExpressiveScrollBar` tới vị trí 50%, tiếp tục gửi `ACTION_CANCEL` (hoặc kéo Notification Shade xuống trong lúc giữ scrollbar).
- **Kết quả kỳ vọng:**
  - `miniPlayerDismissHorizontalGesture` xử lý `onDragCancel` đưa `offsetAnimatable` hồi về `0f` mượt mà, `MiniPlayer` không bị kẹt lệch ngang 30% hay kích hoạt nhầm `dismissPlaylistAndShowUndo()`.
  - `ExpressiveScrollBar` (`onDragCancel`) hủy trạng thái `isDragging`, thu gọn bong bóng nhãn xem trước, không kẹt chế độ fast-scroll hay chặn chạm lên danh sách bài hát.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cả thao tác kéo Notification Shade ngắt cử chỉ và lệnh `input motionevent CANCEL` nếu dùng ADB, lưu `TC-PRF-024.mp4`.
  - **Đo đạc / Công cụ:** Xác nhận qua video & Layout Inspector không còn offset lệch trên `MiniPlayer` hay `ExpressiveScrollBar`.

---

### TC-PRF-025: `SettingsAdaptiveScreen` Resize Two-Pane (`VerticalDragHandle` & `onToggleExpand`) đồng thời với `SIDE_DOCKED` & `PixelPlayNavigationRail`
> **Đã đổi (đã thử ở `TC-NEW-014`):** thanh bên trái không còn nút kéo ra, luôn rộng `80.dp`. Bỏ qua bước 2 (phần mở rộng thanh) và bước 5 (phần thu/mở thanh).
- **Màn hình / Tính năng:** Bố cục thích ứng 2 cột trên Tablet (`NavigableListDetailPaneScaffold` + `VerticalDragHandle` + `SIDE_DOCKED` Player + `PixelPlayNavigationRail`) — `SettingsAdaptiveScreen.kt`, `MainActivity.kt`, `PixelPlayNavigationRail.kt` (Route: `Screen.Settings`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị Tablet hoặc Foldable đang mở rộng (chiều rộng màn hình >= 840dp, `useTwoPaneSettings = true`, `supportsSideDockedMode = true`).
  - Có bài hát đang phát hoặc `UnifiedPlayerSheetV2` đang mở ở chế độ `SIDE_DOCKED` bên phải.
- **Các bước thực hiện:**
  1. Mở **Settings** (`Screen.Settings` → `SettingsAdaptiveScreen`), chọn mục **Playback** hoặc **Device capabilities** hiển thị ở Detail pane.
  2. Mở rộng `PixelPlayNavigationRail` ở cạnh trái (`isRailExpanded = true`), đồng thời đảm bảo `SIDE_DOCKED` player đang hiển thị ở cạnh phải (`sideDockedReservedDp`).
  3. Chạm giữ `VerticalDragHandle` giữa List pane và Detail pane của `SettingsAdaptiveScreen`, kéo qua lại giữa các `PaneExpansionAnchor` (`defaultAnchor`, `balancedAnchor` 0.45f, `fullscreenDetailAnchor` 0.dp).
  4. Bấm nút `OpenInFull` / `CloseFullscreen` (`onToggleExpand`) để bung Detail pane toàn màn hình rồi thu lại.
  5. Thu gọn/mở rộng lại `PixelPlayNavigationRail` trong khi Detail pane đang bung hoặc đang có `SIDE_DOCKED` player.
- **Kết quả kỳ vọng:**
  - Phần không gian còn lại cho `SettingsAdaptiveScreen` (`constraints.maxWidth - reservedEndPx`) co giãn đúng, không bị tràn đè lên `SIDE_DOCKED` player hay bị `PixelPlayNavigationRail` ép kẹt chiều rộng đến mức cắt mất tiêu đề hoặc thanh tìm kiếm `FloatingSettingsSearchBar`.
  - Kéo `VerticalDragHandle` và chuyển anchor diễn ra mượt mà (`P95 frame time <= 16.6 ms`), không kẹt độ rộng bất thường sau khi bung/thu `onToggleExpand`.
  - Khi Detail pane ở `fullscreenDetailAnchor`, thanh tìm kiếm/danh sách bên trái ẩn đúng và `onToggleExpand` đưa về 2-pane chính xác.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps" + "Profile HWUI rendering", quay toàn bộ quá trình kéo `VerticalDragHandle`, bấm `onToggleExpand`, và đóng mở `PixelPlayNavigationRail` cùng `SIDE_DOCKED` player, lưu `TC-PRF-025.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `TC-PRF-025_gfxinfo.txt` (đo frame time khi kéo `VerticalDragHandle`).

---

### TC-PRF-026: Xoay màn hình (`Portrait ↔ Landscape`) ngay giữa Animation / Drag trên Player, `WavySliderExpressive` & `LyricsSheet`
- **Màn hình / Tính năng:** Thay đổi cấu hình xoay màn hình đột ngột khi đang tương tác — `MainActivity.kt`, `UnifiedPlayerSheetV2.kt`, `FullPlayerContent.kt`, `NowPlayingLayoutPolicy.kt`, `LyricsSheet.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị hỗ trợ xoay màn hình tự động (Auto-rotate ON) hoặc kiểm soát qua `adb shell settings put system user_rotation`.
  - Nhạc đang phát, mở `FullPlayerContent`.
- **Các bước thực hiện:**
  1. Kéo `UnifiedPlayerSheetV2` từ `MiniPlayer` lên mức ~50% màn hình, và **trong lúc tay vẫn đang kéo** (hoặc ngay trong 200ms sau khi thả tay), xoay thiết bị từ **Portrait → Landscape**.
  2. Ở chế độ **Landscape** trên `FullPlayerContent`, kiểm tra kích thước `AlbumCarouselSection` (`minOf(maxWidth, maxHeight)`) và sự hiện diện của toàn bộ nút thao tác (Collapse, Cast, Queue, Lyrics) khi `TopAppBar` thu gọn.
  3. Mở `LyricsSheet` ở Landscape, cuộn đến giữa danh sách lời bài hát, rồi xoay **Landscape → Portrait**.
  4. Chạm giữ và kéo `WavySliderExpressive` rồi xoay màn hình trong lúc đang giữ thanh trượt.
- **Kết quả kỳ vọng:**
  - Không xảy ra crash (`IllegalStateException`, `NullPointerException`), không kẹt `UnifiedPlayerSheetV2` ở giữa màn hình hay sai `sheetCollapsedTargetY` sau khi xoay.
  - Ở **Landscape**, `AlbumCarouselSection` co vừa vặn theo `minOf(maxWidth, maxHeight)`, không bị tràn khỏi màn hình hay che khuất `AnimatedPlaybackControls` / `BottomToggleRow`; mọi nút điều hướng/Queue/Lyrics/Cast vẫn tiếp cận được đầy đủ.
  - `WavySliderExpressive` có `trackEdgePadding` và `thumbRadius` căn khớp hai đầu track 0% và 100% ở cả Portrait lẫn Landscape.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay trực tiếp các pha xoay Portrait ↔ Landscape trong lúc kéo sheet, kéo slider và mở `LyricsSheet`, lưu `TC-PRF-026.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra logcat không có exception cấu hình; chụp layout kiểm chứng bounds ở Landscape.

---

### TC-PRF-027: Gập/Mở thiết bị màn hình gập (`Fold ↔ Unfold`) làm đổi `WindowWidthTier` khi đang mở Overlay (`Queue` / `Cast` / `SongInfo`)
- **Màn hình / Tính năng:** Chuyển đổi liên tục giữa chế độ Phone (`FULLSCREEN`) và Tablet (`SIDE_DOCKED`) / Two-Pane khi gập-mở — `UnifiedPlayerSheetV2.kt`, `NowPlayingLayoutPolicy.kt`, `SettingsAdaptiveScreen.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị Foldable (hoặc Android Studio Resizable Emulator ở chế độ Foldable chuyển `Folded` ↔ `Unfolded`).
  - Nhạc đang phát.
- **Các bước thực hiện:**
  1. Ở trạng thái **Folded** (màn ngoài hẹp), mở `FullPlayerContent` rồi mở `CastBottomSheet` (hoặc `QueueBottomSheet`), sau đó **Mở thiết bị (Unfold)** sang màn hình lớn (`supportsSideDockedMode == true`, `SIDE_DOCKED`).
  2. Tiếp tục mở `SongInfoBottomSheet` trên card player bên phải, sau đó bấm chuyển `TabletPlayerDisplayMode` sang `FULLSCREEN`, rồi **Gập thiết bị (Fold)** trở lại màn hình ngoài.
  3. Mở `SettingsAdaptiveScreen` ở trạng thái **Unfolded** (2-pane, đang mở `DeviceCapabilitiesScreen` ở pane phải), **Gập (Fold)** về 1-pane rồi **Mở (Unfold)** lại.
- **Kết quả kỳ vọng:**
  - Theo thiết kế của `UnifiedPlayerSheetV2.kt` (Child 2 host keyed trên `supportsSideDockedMode` chứ không unmount khi đổi `tabletDisplayMode`): các overlay đang mở (`CastBottomSheet`, `QueueBottomSheet`, `SongInfoBottomSheet`) giữ nguyên trạng thái mở/nội dung và co dãn khung chứa hợp lý, không bị mất hoặc kẹt click ở vùng trống bên trái card `SIDE_DOCKED`.
  - Ở `SIDE_DOCKED`, vùng trống bên trái card player vẫn chạm được bình thường vào `MainUI` (`Home` / `Library` / `Settings`).
  - `SettingsAdaptiveScreen` chuyển 2-pane ↔ 1-pane bảo toàn `currentDestination` (`DeviceCapabilitiesScreen`), không quay về trang gốc trắng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình thiết bị foldable / Resizable Emulator qua các pha Fold ↔ Unfold khi mở overlay và Settings 2-pane, lưu `TC-PRF-027.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra logcat không có `BadParcelableException` / `IllegalArgumentException` từ `NavigableListDetailPaneScaffold`.

---

### TC-PRF-028: `HomeScreen` `rememberSaveable` `recentlyPlayedSongs` (64 `Song` Objects) — Bundle Size & Process Death
- **Màn hình / Tính năng:** Ranh giới kích thước Bundle `rememberSaveable` trên `HomeScreen` (tối đa 64 `Song` `Parcelable`) & Khôi phục sau Process Death — `HomeScreen.kt` (Route: `Screen.Home`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thư viện đã có lịch sử phát >= 64 bài hát khác nhau (`playbackHistory` đủ 64 IDs), với tên bài hát, nghệ sĩ, album, URI dài (nhằm kiểm tra kích thước `Bundle` gần giới hạn).
  - Bật **Don't keep activities** trong Developer Options (hoặc dùng `adb shell am kill` ở background).
- **Các bước thực hiện:**
  1. Mở `HomeScreen` và xác nhận `RecentlyPlayedSection` hiển thị đủ danh sách gần đây (tối đa 64 item).
  2. Điều hướng sang `PlaylistDetailScreen` / `Settings`, rồi nhấn nút Home đưa ứng dụng xuống nền.
  3. Kích hoạt tiêu hủy tiến trình nền (`adb shell am kill com.theveloper.pixelplay` — lưu ý kiểm tra trạng thái khi Activity bị recreate với savedInstanceState) hoặc xoay màn hình liên tiếp khi `HomeScreen` đang giữ 64 `Song` trong `rememberSaveable`.
  4. Mở lại ứng dụng từ Recents (Recent Apps) và kiểm tra `HomeScreen` + `RecentlyPlayedSection`.
  5. Phát thêm 1 bài mới trong `Library`, điều hướng ra `HomeScreen` và xác nhận snapshot `recentlyPlayedSongs` được làm mới đúng khi `ON_STOP` / quay lại màn hình.
- **Kết quả kỳ vọng:**
  - Không xảy ra `TransactionTooLargeException` hay `RuntimeException: android.os.TransactionTooLargeException: data parcel size ... bytes` khi hệ thống lưu `savedInstanceState` của `HomeScreen` ở `ON_STOP`.
  - Sau khi khôi phục Activity/Process Death, `HomeScreen` hiển thị đầy đủ `RecentlyPlayedSection` đúng thứ tự lịch sử phát, không bị trống trắng hay trùng lặp item.
  - Bài hát mới phát được cập nhật lên đầu `RecentlyPlayedSection` sau khi rời `HomeScreen` và quay lại.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác có đủ 64 bài lịch sử phát, đưa app vào nền, kill process qua ADB, mở lại từ Recents và kiểm tra `RecentlyPlayedSection`, lưu `TC-PRF-028.mp4`.
  - **Đo đạc / Công cụ:** Theo dõi `adb logcat -s AndroidRuntime TransactionTooLargeException Binder` (xác nhận không có cảnh báo vượt ngưỡng Binder 1MB / `TransactionTooLargeException`).

---

### TC-PRF-029: Process Death & Low-RAM (`onTrimMemory`, `WidgetUpdateManager.clearCachedState()`) khi đang mở Sheet/Editor & Phát nền
- **Màn hình / Tính năng:** Phục hồi trạng thái sau Low-Memory Trim & Process Death — `MainActivity.kt`, `WidgetUpdateManager.kt`, `EditSongSheet.kt`, `MusicService.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị RAM 4 GB (hoặc dùng `adb shell am send-trim-memory com.theveloper.pixelplay RUNNING_CRITICAL` / `MODERATE` và mở 3–4 app nặng khác như camera/trình duyệt để tạo áp lực RAM thật).
  - Đang phát nhạc, đồng thời mở `SongInfoBottomSheet` → `EditSongSheet` và chỉnh sửa dở trường `Title` (chưa bấm Save).
- **Các bước thực hiện:**
  1. Khi `EditSongSheet` đang mở với dữ liệu chưa lưu, chuyển sang 3 ứng dụng nặng khác ở foreground để hệ thống bắn `onTrimMemory` và thu hồi Activity (`Activity` bị hủy hoặc kill).
  2. Trong lúc app chính ở nền, kiểm tra `MusicService` vẫn giữ playback ổn định và gửi `adb shell am send-trim-memory com.theveloper.pixelplay COMPLETE` (nếu service chạy tách hoặc mô phỏng áp lực RAM).
  3. Quay lại PixelPlayer từ Recents.
  4. Chuyển sang bài hát khác để kiểm tra `WidgetUpdateManager` / `CoilBitmapLoader` có tái tạo cache bitmap sạch sẽ sau `clearCachedState()`.
- **Kết quả kỳ vọng:**
  - Không xảy ra crash `NullPointerException` hay `UninitializedPropertyAccessException` khi recreate `MainActivity` hoặc tái kết nối `MediaController`.
  - Nhạc nền (`MusicService`) không bị dừng oan khi chỉ gửi `RUNNING_CRITICAL`; nếu process bị kill hẳn và mở lại, `UnifiedPlayerSheetV2` khôi phục trạng thái UI hợp lệ không kẹt `LoadingOverlay` hay kẹt sheet đen.
  - Sau `clearCachedState()`, lần chuyển bài kế tiếp vẫn xây dựng lại `PlayerInfo` và cập nhật Glance Widget / Notification đầy đủ ảnh bìa.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay quá trình mở `EditSongSheet`, chuyển app nặng / bắn `send-trim-memory`, quay lại app và chuyển bài kiểm tra widget/notification, lưu `TC-PRF-029.mp4`.
  - **Đo đạc / Công cụ:** Ghi `adb logcat` kiểm tra không có `Fatal Exception`; đối chiếu `dumpsys meminfo com.theveloper.pixelplay` trước và sau `send-trim-memory`.

---

### TC-PRF-030: Cỡ chữ 200% (`Font Scale = 2.0`) + Display Size Largest (Effective Width 320dp)
- **Màn hình / Tính năng:** Khả năng đọc & bảo toàn layout ở ngưỡng phóng đại tối đa — `FullPlayerContent.kt`, `HomeScreen.kt`, `SettingsAdaptiveScreen.kt`, `LyricsFloatingToolbar.kt`, `WavySliderExpressive.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Trong Cài đặt hệ thống (Accessibility / Display): đặt **Font size = Largest (200% / 2.0x)** và **Display size = Largest** (hoặc dùng `adb shell settings put system font_scale 2.0`).
  - Có bài hát tên dài + nhiều nghệ sĩ đang phát và có synced lyrics.
- **Các bước thực hiện:**
  1. Kiểm tra `HomeScreen`: tiêu đề `YourMixHeader`, `DailyMixSection`, `RecentlyPlayedSection`, `StatsOverviewCard` và thanh điều hướng đáy + `MiniPlayer`.
  2. Mở `FullPlayerContent`: kiểm tra vùng tên bài hát/nghệ sĩ, thời gian hai đầu `WavySliderExpressive`, các nút `AnimatedPlaybackControls`, và `BottomToggleRow`.
  3. Mở `LyricsSheet`: kiểm tra `LyricsFloatingToolbar` và lời bài hát hiển thị khi chữ phóng 200%.
  4. Mở `Settings` (`SettingsAdaptiveScreen` / `SettingsCategoryScreen`) và cuộn tới `DeviceCapabilitiesScreen` (thẻ Performance report + nút **Generate report** / **Mark Lag Now**).
- **Kết quả kỳ vọng:**
  - Không có nút bấm chính (`Play/Pause`, `Next`, `Previous`, `Generate report`, `Mark Lag Now`) bị đẩy ra ngoài màn hình hoặc bị `MiniPlayer` / `WindowInsets.navigationBars` che khuất.
  - Văn bản dài sử dụng `maxLines` + `TextOverflow.Ellipsis` hoặc cuộn/ngắt dòng hợp lý, không chồng đè chữ lên nhau (nhất là nhãn thời gian `00:00` / `04:32` dưới `WavySliderExpressive` và tiêu đề trong `Settings`).
  - Mọi vùng chạm tương tác vẫn đạt tối thiểu `48 × 48 dp` và thao tác được.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay toàn bộ 4 màn hình/sheet khi đã bật `font_scale = 2.0` + Display Largest, lưu `TC-PRF-030.mp4`.
  - **Đo đạc / Công cụ:** Dùng Layout Inspector / chụp màn hình kiểm tra không có `clip`/overlap tại các nút và nhãn thời gian.

---

### TC-PRF-031: Giao diện RTL (`values-ar` / Tiếng Ả Rập) — Phản chiếu hướng & Cử chỉ
- **Màn hình / Tính năng:** Hỗ trợ hướng viết Phải-sang-Trái (`LayoutDirection.Rtl`) — `ExpressiveScrollBar.kt`, `RoundedParallaxCarousell.kt`, `WavySliderExpressive.kt`, `PlayerSheetPredictiveBackHandler.kt`, `PixelPlayNavigationRail.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Đặt ngôn ngữ hệ thống hoặc ngôn ngữ riêng của PixelPlayer sang **Tiếng Ả Rập (`ar`)** (hoặc bật **Force RTL layout direction** trong Developer Options).
  - Queue có >= 5 bài hát, thư viện có >= 500 bài hát.
- **Các bước thực hiện:**
  1. Mở `Library → Songs`: kiểm tra vị trí thanh `ExpressiveScrollBar` (nằm ở cạnh **trái** theo RTL hay chồng đè vào ảnh bìa bài hát ở bên phải) và bong bóng chữ cái.
  2. Mở `FullPlayerContent`: kiểm tra hướng căn lề tên bài hát, hướng dịch chuyển của `WavySliderExpressive` (từ phải sang trái hoặc chuẩn media seekbar), và kiểm tra nút `Previous` / `Next` cùng hướng vuốt `AlbumCarouselSection`.
  3. Kiểm tra các icon có hướng (`Icons.AutoMirrored.Rounded.ArrowBack`, `QueueMusic`, `PlaylistPlay`) trên `TopAppBar` của `SettingsCategoryScreen`, `DeviceCapabilitiesScreen`, `SearchScreen`.
  4. Mở `PixelPlayNavigationRail` (trên Tablet/Landscape) kiểm tra rail nằm bên phải và nội dung mở rộng sang trái không bị cắt.
- **Kết quả kỳ vọng:**
  - `ExpressiveScrollBar` đặt ở cạnh kết thúc (`End` = bên trái trong RTL), bong bóng nhãn popup bung vào trong màn hình (sang phải), không bị cắt mép trái và không đè lên thumbnail bài hát.
  - Mọi `Icons.AutoMirrored.Rounded.*` phản chiếu hướng chính xác; văn bản tiếng Ả Rập từ `values-ar` căn lề phải gọn gàng, không lẫn lộn lề trái-phải.
  - Vuốt chuyển bài trên `AlbumCarouselSection` và kéo `WavySliderExpressive` hoạt động nhất quán, không bị đảo ngược logic làm kẹt index.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay thao tác kéo `ExpressiveScrollBar`, điều hướng `FullPlayerContent` (Carousel + Slider) và các màn hình con ở ngôn ngữ `ar`, lưu `TC-PRF-031.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra trực quan clip video + chụp ảnh màn hình đối chiếu `LayoutDirection.Rtl`.

---

### TC-PRF-032: Điều hướng TalkBack qua `UnifiedPlayerSheetV2`, `WavySliderExpressive`, `LoadingOverlay` & Queue Items
- **Màn hình / Tính năng:** Trợ năng TalkBack & Semantics — `UnifiedPlayerSheetV2.kt`, `WavySliderExpressive.kt`, `MainActivity.kt`, `QueueBottomSheet.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Bật dịch vụ **TalkBack** trong Accessibility settings.
  - Nhạc đang phát, queue có >= 5 bài hát.
- **Các bước thực hiện:**
  1. Trên `HomeScreen` khi `MiniPlayer` hiển thị: vuốt phải liên tục để duyệt TalkBack focus qua `HomeScreen` → thanh điều hướng đáy → `MiniPlayer` (`player_sheet_semantics_description`, nút Play/Pause, Next, Previous).
  2. Double-tap mở rộng `UnifiedPlayerSheetV2`, điều hướng TalkBack vào `WavySliderExpressive` và dùng cử chỉ tăng/giảm của TalkBack (vuốt lên/xuống hoặc Volume key) để kiểm tra `setProgress` (`semanticsProgressStep = 0.01f`).
  3. Mở `QueueBottomSheet` và vuốt duyệt từng hàng bài hát để kiểm tra gộp semantics (`mergeDescendants`) và khả năng phân biệt bài đang phát (`isCurrentSong`).
  4. Kiểm tra trong trạng thái `LoadingOverlay` đang hiện (`MainActivity.kt`): vuốt duyệt TalkBack xem focus có bị lọt xuống `HomeScreen` hay thanh điều hướng ẩn bên dưới không.
- **Kết quả kỳ vọng:**
  - Mọi nút điều khiển đều có `contentDescription` rõ nghĩa (không đọc "Unlabelled button"), trạng thái sheet đọc rõ tên bài hát và trạng thái `collapsed`/`expanded`.
  - `WavySliderExpressive` đọc được phần trăm/tiến trình chính xác (`ProgressBarRangeInfo`) và thay đổi được vị trí phát mỗi bước 1% khi dùng cử chỉ TalkBack.
  - Hàng chờ gộp thông tin tên bài + nghệ sĩ thành một điểm focus hợp lý và đọc rõ bài đang phát không chỉ dựa vào màu sắc.
  - Khi `LoadingOverlay` hiển thị, focus TalkBack bị giữ trong overlay, không đọc nhầm các phần tử bị che bên dưới.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình kèm ghi âm giọng đọc TalkBack (hoặc bật "Display speech output" trong Developer Settings của TalkBack), lưu `TC-PRF-032.mp4`.
  - **Đo đạc / Công cụ:** Bật "Display speech output" trong TalkBack để xuất chữ đọc trực tiếp lên khung hình video; dùng Accessibility Scanner / Layout Inspector kiểm tra `SemanticsNode`.

---

### TC-PRF-033: Thu hồi quyền Runtime (`READ_MEDIA_AUDIO` / `BLUETOOTH_CONNECT` / `WRITE_SETTINGS`) khi App chạy nền và quay lại
- **Màn hình / Tính năng:** Xử lý mất quyền đột ngột giữa phiên — `MainActivity.kt`, `SetupScreen.kt`, `CastBottomSheet.kt`, `SongInfoBottomSheet.kt`, `EditSongSheet.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Ứng dụng đang chạy, đã từng cấp đủ quyền `READ_MEDIA_AUDIO` (hoặc `READ_EXTERNAL_STORAGE`), `BLUETOOTH_CONNECT`, và `WRITE_SETTINGS`.
- **Các bước thực hiện:**
  1. Đang mở `FullPlayerContent` hoặc `LibrarySongsTab`, bấm nút Home chuyển sang **Android System Settings → Apps → PixelPlayer → Permissions**, **thu hồi quyền Audio/Music (`READ_MEDIA_AUDIO`)**, rồi quay lại PixelPlayer từ Recents.
  2. Cấp lại `READ_MEDIA_AUDIO`, mở `CastBottomSheet` (tab Devices), chuyển ra System Settings **thu hồi `BLUETOOTH_CONNECT`** (Android 12+), rồi quay lại `CastBottomSheet`.
  3. Mở `SongInfoBottomSheet` → chọn **Set as Ringtone**, khi app điều hướng sang màn hình hệ thống cấp `WRITE_SETTINGS`, tắt quyền `Modify system settings` (không cấp) rồi bấm Back quay lại app.
- **Kết quả kỳ vọng:**
  - Khi `READ_MEDIA_AUDIO` bị thu hồi và quay lại app: `MainActivity` (`permissionsValid == false`) chuyển về cổng `SetupScreen` đúng bước `MediaPermission` (không crash `SecurityException` khi `SyncManager`/`MediaStore` truy vấn lại).
  - Khi `BLUETOOTH_CONNECT` bị thu hồi lúc đang mở `CastBottomSheet`: app hiển thị nhắc cấp quyền Bluetooth hợp lý, không crash `SecurityException` khi quét thiết bị Bluetooth.
  - Khi từ chối `WRITE_SETTINGS` quay lại `SongInfoBottomSheet`: hộp thoại/thông báo xử lý êm ái, không tự ý đặt nhạc chuông lỗi và không treo sheet.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cả 3 luồng đi ra System Settings thu hồi quyền và quay lại app, lưu `TC-PRF-033.mp4`.
  - **Đo đạc / Công cụ:** Theo dõi `adb logcat` xác nhận 0 `Unhandled SecurityException` / crash.

---

### TC-PRF-034: Mất Wi-Fi / Ngắt mạng đột ngột giữa các tác vụ I/O kéo dài (HTTP Cast, Cloud Lyrics, Drive Sync, GGUF, Watch Transfer)
- **Màn hình / Tính năng:** Phục hồi lỗi & Cleanup tài nguyên khi mất mạng/kết nối giữa chừng — `MediaFileHttpServerService.kt`, `MornyeLyricsProviderChain.kt`, `GoogleSettingsSyncRepository.kt`, `OfflineModelHubViewModel.kt`, `WatchTransferForegroundService.kt`, `WearNavigation.kt`, `SongListScreen.kt`, `DownloadsScreen.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị đang kết nối Wi-Fi ổn định, có sẵn thiết bị Cast / tài khoản Google Drive / kết nối đồng hồ Wear OS (nếu test phần Watch).
- **Các bước thực hiện:**
  1. **HTTP Cast Streaming:** Kết nối Google Cast và phát 1 bài FLAC qua `MediaFileHttpServerService`; giữa bài hát, tắt Wi-Fi trên điện thoại trong 10 giây rồi bật Wi-Fi lại.
  2. **Cloud Lyrics Fetch:** Mở `FetchLyricsDialog` trên `LyricsSheet` tìm kiếm lời bài hát qua `MornyeLyricsProviderChain`, tắt mạng ngay khoảnh khắc vừa bấm Search/Fetch.
  3. **Google Drive Sync:** Vào **Accounts / Google Sync** (`Screen.GoogleSync`), bấm Sync/Backup hoặc Restore lên Google Drive AppData (`GoogleSettingsSyncRepository`), tắt mạng ngay khi đang truyền tải.
  4. **Offline AI GGUF Download:** Vào `Screen.OfflineModelHub`, bấm tải một model GGUF lớn (> 500 MB), ngắt Wi-Fi giữa chừng ở mức ~20%, kiểm tra thông báo lỗi rồi bật lại mạng bấm Retry/Resume.
  5. **Phone → Watch Transfer (luồng `:wear`):** Trên đồng hồ Wear OS, mở `WearScreens.BROWSE` → `WearScreens.SONG_LIST` (`SongListScreen.kt`, hoặc từ `MoreScreen`) → chọn một bài hát và xác nhận tải qua `ConfirmSaveToWatchScreen` (`requestDownload`) để kích hoạt `WatchTransferForegroundService` trên điện thoại đẩy file sang `WearScreens.DOWNLOADS` (`DownloadsScreen.kt`). Khi tiến trình truyền đang ở ~30%, tắt Bluetooth / ngắt kết nối đồng hồ đột ngột (và kiểm tra cả thao tác hủy qua `ConfirmCancelTransferScreen` trên `DownloadsScreen`).
- **Kết quả kỳ vọng:**
  - **HTTP Cast:** `MediaFileHttpServerService` xử lý `SocketException` / `ClosedChannelException` / `IOException` sạch sẽ mà không crash service; UI hiển thị `ExpressiveOfflineDialog` hoặc trạng thái ngắt kết nối Cast và cho phép `refreshLocalConnectionInfo()` khi bật lại Wi-Fi.
  - **Cloud Lyrics & Drive Sync:** Hiển thị trạng thái lỗi mạng rõ ràng có hành động thử lại (`ExpressiveOfflineState` / thông báo lỗi), không quay vòng loading vô tận (`infinite spinner`).
  - **OfflineModelHub:** Trạng thái `ModelDownloadState` chuyển về lỗi có thể khôi phục (không để file GGUF hỏng kích thước một nửa được đánh dấu là `Completed` hoặc làm crash `LlamaEngine` khi nạp).
  - **Watch Transfer:** `WatchTransferForegroundService` dừng foreground notification sạch sẽ khi mất kết nối hoặc khi hủy từ `ConfirmCancelTransferScreen` (`cancelTransfer`); `WearScreens.DOWNLOADS` cập nhật trạng thái lỗi/hủy hợp lệ, không treo tiến trình ở 30% vĩnh viễn và không lưu file lỗi nửa chừng vào thư viện cục bộ đồng hồ.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay từng tiểu mục (ngắt Wi-Fi/BT từ Quick Settings trong lúc tác vụ đang chạy và khôi phục lại), lưu `TC-PRF-034.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat` xác nhận mọi `IOException` / `SocketException` được bắt có kiểm soát, không rò rỉ Foreground Service Notification kẹt trên status bar.
