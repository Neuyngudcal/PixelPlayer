# Bộ Test Case Kiểm Thử Chi Tiết — Player Sheet, Full Player, Lyrics, Queue & External Player (Phase R1)

> **Phạm vi tài liệu (Milestone M3):** Bao phủ toàn bộ luồng giao diện, tương tác cử chỉ, chuyển động Material 3 Expressive, hiệu năng khung hình và tình huống biên của `UnifiedPlayerSheetV2`, `FullPlayerContent`, `LyricsSheet`, `QueueBottomSheet`, `TimerOptionsBottomSheet` và `ExternalPlayerActivity`.
> **Nguyên tắc thực thi (R1-Only):** Tài liệu chỉ phục vụ thiết kế test case ở Phase R1. Khi thực thi kiểm thử ở Phase R2, mọi ca `PERF` **bắt buộc** chạy trên biến thể build `benchmark` hoặc `release` (R8 + Baseline Profile, `isDebuggable = false`, packageId `com.theveloper.pixelplay`), chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước mỗi phép đo và lưu bằng chứng đúng quy ước `TC-PLY-NNN.*`.

---

## Mục lục & Phân nhóm Test Case

1. **Nhóm 1 — UnifiedPlayerSheetV2, Tablet Side-Docked/Fullscreen, Cử chỉ & Blur (`TC-PLY-001` .. `TC-PLY-010`)**
2. **Nhóm 2 — FullPlayerContent: Carousel, Ambient Backdrop 48-Role Palette, Controls, WavySlider & Artist Picker (`TC-PLY-011` .. `TC-PLY-020`)**
3. **Nhóm 3 — LyricsSheet, Floating Toolbar, Sync Controls, Word-by-Word Motion, Import/Save & Share Card (`TC-PLY-021` .. `TC-PLY-030`)**
4. **Nhóm 4 — QueueBottomSheet, Drag-Reorder, Swipe-Dismiss, Clear/Save Playlist & Sleep Timer (`TC-PLY-031` .. `TC-PLY-036`)**
5. **Nhóm 5 — ExternalPlayerActivity & ExternalPlayerOverlay (`TC-PLY-037` .. `TC-PLY-040`)**
6. **Nhóm 6 — Báo thức SleepTimerReceiver / SleepTimerCoordinator & Thông tin Codec (`TC-PLY-041` .. `TC-PLY-042`)**

---

## Nhóm 1 — UnifiedPlayerSheetV2, Tablet Side-Docked/Fullscreen, Cử chỉ & Blur

### TC-PLY-001: Mở rộng MiniPlayer thành FullPlayerContent bằng chạm và vuốt lên
- **Màn hình / Tính năng:** Trình phát thu gọn & mở rộng (`UnifiedPlayerSheetV2`, `UnifiedPlayerMiniAndFullLayers`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetV2.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetLayers.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetShared.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị điện thoại ở chế độ Portrait, đang có bài hát trong hàng chờ ở trạng thái `PlayerSheetState.COLLAPSED` (`MiniPlayerContentInternal` hiển thị phía trên bottom navigation bar).
  - Bài hát có ảnh bìa hợp lệ và thông tin tiêu đề/nghệ sĩ dài đủ để kích hoạt `AutoScrollingText`.
- **Các bước thực hiện:**
  1. Quan sát `MiniPlayerContentInternal`: kiểm tra ảnh bìa `SmartImage`, tên bài hát/nghệ sĩ, 3 nút `SkipPrevious`, `PlayArrow`/`Pause`, `SkipNext`.
  2. Chạm vào vùng tên bài hát/ảnh bìa trên `MiniPlayerContentInternal` (không chạm trúng 3 nút điều khiển).
  3. Quan sát sheet mở rộng lên `PlayerSheetState.EXPANDED`, sau đó thu gọn lại và lặp lại bằng thao tác vuốt dọc từ dưới lên (`playerSheetVerticalDragGesture`) vượt ngưỡng `5.dp` hoặc vận tốc `> 150f`.
- **Kết quả kỳ vọng:**
  - Khi `playerContentExpansionFraction` vượt `0.22f`, `MiniPlayerContentInternal` mờ dần hoàn toàn (`alpha = 0f`) và dịch lên `-24f` px trước khi `FullPlayerContent` hiển thị rõ nét, không có tình trạng cả MiniPlayer và FullPlayer cùng đè nhau ở độ mờ 50%.
  - Nút Play/Pause, Next, Previous trên `MiniPlayerContentInternal` phản hồi độc lập khi chạm mà không mở nhầm `FullPlayerContent`.
  - Sau khi hoàn tất mở rộng, `FullPlayerContent` hiển thị đầy đủ TopAppBar, `AlbumCarouselSection`, thông tin bài hát, `WavySliderExpressive`, `AnimatedPlaybackControls` và `BottomToggleRow`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay toàn màn hình quá trình tap và vuốt mở sheet; lưu clip `TC-PLY-001.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra trực quan bằng `Layout Inspector` xác nhận `shouldRenderMiniPlayer` tắt khi `fraction >= 0.28f`.

### TC-PLY-002: Thu gọn FullPlayerContent về MiniPlayer qua nút mũi tên xuống, vuốt xuống và Tap Background
- **Màn hình / Tính năng:** Thu gọn Full Player (`UnifiedPlayerSheetV2`, `FullPlayerContent`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetV2.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị đang mở `FullPlayerContent` (`PlayerSheetState.EXPANDED`), không có `QueueBottomSheet`, `LyricsSheet` hay `CastBottomSheet` mở đè (`hasAnyCardOverlayOpen == false`).
  - Có thể bật thử tùy chọn `tapBackgroundClosesPlayer = true` trong Settings → Behavior/Appearance ở bước 3.
- **Các bước thực hiện:**
  1. Chạm nút thu gọn (`R.drawable.rounded_keyboard_arrow_down_24` / `R.string.player_cd_collapse`) ở góc trên trái của `TopAppBar`.
  2. Mở lại `FullPlayerContent`, đặt ngón tay vào vùng trống phía trên/giữa các nút và vuốt thẳng xuống (`SheetVerticalDragGestureHandler`).
  3. Mở lại `FullPlayerContent` khi đã bật `tapBackgroundClosesPlayer = true`, chạm vào vùng nền trống (không phải nút điều khiển hay carousel).
- **Kết quả kỳ vọng:**
  - Cả 3 cách đều chuyển trạng thái về `PlayerSheetState.COLLAPSED`, đưa `MiniPlayerContentInternal` trở lại đúng vị trí phía trên thanh điều hướng (`sheetCollapsedTargetY`) kèm hiệu ứng squash nhẹ chỉ tác động lên MiniPlayer (`effectiveOvershootY` suy giảm theo `1f - expansion`).
  - Khi `tapBackgroundClosesPlayer = false`, chạm vào nền trống không làm thu gọn sheet.
  - Nhạc vẫn phát liên tục, không ngắt quãng âm thanh khi thu gọn.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay liên tiếp 3 thao tác thu gọn; lưu clip `TC-PLY-002.mp4`.
  - **Đo đạc / Công cụ:** Theo dõi log event `player_sheet_state_changed` (`EXPANDED -> COLLAPSED`) khi bật Advanced Diagnostics (`DebugPerformanceReport_TC-PLY-002.json`).

### TC-PLY-003: Vuốt ngang để đóng MiniPlayer và khôi phục bằng DismissUndoBar
- **Màn hình / Tính năng:** Cử chỉ đóng MiniPlayer (`MiniPlayerDismissGestureHandler`, `DismissUndoBar`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/scoped/MiniPlayerDismissGestureHandler.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetV2.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - `UnifiedPlayerSheetV2` đang ở trạng thái `PlayerSheetState.COLLAPSED` và đang phát hoặc tạm dừng một bài hát.
- **Các bước thực hiện:**
  1. Kéo nhẹ `MiniPlayerContentInternal` sang trái dưới `100.dp` (trong vùng pha `MiniDismissDragPhase.TENSION`) rồi thả tay.
  2. Kéo tiếp `MiniPlayerContentInternal` sang trái vượt `100.dp` để cảm nhận phản hồi rung haptic (`SNAPPING` → `FREE_DRAG`), nhưng thả tay trước ngưỡng 40% chiều rộng màn hình (`dismissThresholdPx = screenWidthPx * 0.4f`).
  3. Vuốt dứt khoát sang phải hoặc trái vượt quá 40% chiều rộng màn hình để kích hoạt `onDismissPlaylistAndShowUndo()`.
  4. Bấm nút Undo trên `DismissUndoBar` trước khi thanh hoàn tác biến mất.
- **Kết quả kỳ vọng:**
  - Bước 1: MiniPlayer chỉ dịch tối đa ~`30.dp` và bật đàn hồi về `0f` khi thả.
  - Bước 2: Có rung haptic tại điểm thoát `TENSION`, sau đó trượt trở lại `0f` bằng spring `DampingRatioMediumBouncy`, không tắt nhạc.
  - Bước 3: MiniPlayer trượt hẳn ra khỏi màn hình (`200ms`), dừng phát và ẩn `MiniPlayerContentInternal`, đồng thời `DismissUndoBar` xuất hiện.
  - Bước 4: Bấm Undo khôi phục lại hàng chờ và hiển thị lại `MiniPlayerContentInternal`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay rõ cả 3 mức độ vuốt ngang và thao tác bấm Undo; lưu clip `TC-PLY-003.mp4`.
  - **Đo đạc / Công cụ:** Quan sát `Layout Inspector` xác nhận `offsetAnimatable` trả về `0f` sau khi hủy hoặc undo.

### TC-PLY-004: Chuyển đổi chế độ Tablet SIDE_DOCKED vs FULLSCREEN và Inline Side Panel
- **Màn hình / Tính năng:** Bố cục Tablet Now Playing (`NowPlayingLayoutPolicy`, `TabletNowPlayingSidePanel`, `FullPlayerContent`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/NowPlayingLayoutPolicy.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/TabletNowPlayingSidePanel.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị Tablet hoặc emulator màn hình lớn thỏa `windowInfo.isTabletLayout && widthDp >= 900 && heightDp >= 560` (hỗ trợ cả `supportsSideDockedMode` và `supportsInlineSidePanel`).
  - Đang có danh sách phát nhiều bài hát kèm lyrics.
- **Các bước thực hiện:**
  1. Mở rộng `UnifiedPlayerSheetV2`: kiểm tra mặc định ở chế độ `TabletPlayerDisplayMode.SIDE_DOCKED` (`SIDE_DOCKED_PORTRAIT`) — thẻ player nổi nằm bên phải (`356.dp`–`408.dp`) theo đúng bố cục điện thoại (nút Lyrics cạnh tên bài), trong khi màn hình chính + `PixelPlayNavigationRail` bên trái vẫn hiển thị.
  2. Chạm nút mở rộng toàn màn hình (`Icons.Rounded.OpenInFull` / `R.string.player_mode_expand_fullscreen`) trên `TopAppBar` của thẻ dock.
  3. Trong chế độ `TABLET_LANDSCAPE_FULLSCREEN`, bấm nút toggle `Lyrics` và `Up Next` trong `BottomToggleRow` (`showLyricsAndQueueToggles == true`) để mở `TabletNowPlayingSidePanel`.
  4. Trong `TabletNowPlayingSidePanel`, chuyển qua lại giữa pill tab `Lyrics` và `Up Next`, bấm nút `Icons.Rounded.OpenInFull` trên header panel để mở toàn màn hình `LyricsSheet`/`QueueBottomSheet`, rồi bấm `Icons.Rounded.Close` hoặc `CloseFullscreen` để thu về `SIDE_DOCKED`.
- **Kết quả kỳ vọng:**
  - Ở `SIDE_DOCKED`, TopAppBar có đủ nút Queue, Cast và mở rộng toàn màn hình (nút Queue chỉ ẩn ở `TABLET_LANDSCAPE_FULLSCREEN`), card có bo góc `PaneContainerRadius` và lề an toàn `sideDockedTopMargin`/`sideDockedBottomMargin`.
  - Chuyển sang `TABLET_LANDSCAPE_FULLSCREEN`: bố cục 2 cột dùng chung một `TopAppBar` với thẻ dock (Collapse bên trái; Cast, Dock bên phải, hai nút này không đổi vị trí khi chuyển chế độ), `BottomToggleRow` có đủ 5 nút (Shuffle, Repeat, Favorite, Lyrics, Queue).
  - Mở `TabletNowPlayingSidePanel`: chuyển tab `Lyrics` ↔ `Up Next` mượt bằng `fastEffectsSpec()`, cuộn được danh sách bên trong panel; bấm `OpenInFull` mở đúng `LyricsSheet` hoặc `QueueBottomSheet` đầy đủ và tự đóng `activeSidePanel`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay ngang toàn màn hình tablet trong suốt chu trình `SIDE_DOCKED -> FULLSCREEN -> SidePanel -> SIDE_DOCKED`; lưu clip `TC-PLY-004.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra log `NowPlayingLayoutMode` qua `Layout Inspector`.

### TC-PLY-005: Đo hiệu năng FPS khi kéo mở/đóng UnifiedPlayerSheetV2 và BlurEffectCache (bật/tắt Blur)
- **Màn hình / Tính năng:** Hiệu năng mở/đóng sheet & GPU Blur (`UnifiedPlayerSheetV2`, `MainActivity.BlurEffectCache`, `PlayerSheetAnimationBenchmarks`) — `app/src/main/java/com/theveloper/pixelplay/MainActivity.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetV2.kt`, `baselineprofile/src/main/java/com/theveloper/pixelplay/baselineprofile/PlayerSheetAnimationBenchmarks.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Build variant bắt buộc: **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`), thiết bị Android 12+ (`API >= 31`, kích hoạt `RenderEffect` blur).
  - Thử nghiệm ở cả 2 cấu hình trong Settings → Appearance/Developer: `disableBlurAllOver = false` (bật blur lượng tử hóa bước 4px tối đa 36px) và `disableBlurAllOver = true`.
  - Đang đứng tại `HomeScreen` hoặc `LibraryScreen` có danh sách cuộn phía sau và đang phát nhạc FLAC có ảnh bìa > 2 MB.
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Thực hiện 10 lần liên tiếp kéo từ `MiniPlayerContentInternal` lên `FullPlayerContent` rồi kéo xuống thu gọn (bao gồm giữ chậm ở vùng trung gian `fraction` 0.2..0.8 trong 1 giây và fling nhanh).
  3. Thu `gfxinfo framestats` và trace Perfetto; lặp lại bước 1–2 khi bật `disableBlurAllOver = true`.
  4. Đối chiếu thêm với kết quả chạy `:baselineprofile:connectedBenchmarkAndroidTest` (`PlayerSheetAnimationBenchmarks.playerSheetOpenCloseGestures_FLAC`).
- **Kết quả kỳ vọng:**
  - Trên máy 60Hz: FPS trung bình `>= 58 fps`, P95 frame time `<= 16.6 ms`, `Janky frames < 2%`; trên máy 120Hz: P95 frame time `<= 8.3 ms` (hoặc `< 10 ms` khi bật blur trên máy tầm trung).
  - Khi `fraction >= 0.99f` ở chế độ `FULLSCREEN`, layer nền phía sau tắt hoàn toàn (`alpha = 0f`, `renderEffect = null`), không còn tốn chi phí Gaussian blur GPU.
  - Khi `disableBlurAllOver = true`, `renderEffect` luôn `null` ở mọi `fraction` và mức giảm frame time P90/P95 thể hiện rõ so với lúc bật blur.
  - Không xảy ra recomposition toàn cây `UnifiedPlayerSheetV2` trong khi kéo (chỉ invalidate placement/graphicsLayer).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering → On screen as bars", quay cả 2 lượt bật/tắt blur; lưu clip `TC-PLY-005.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước đo và `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-PLY-005_gfxinfo.txt`; thu `TC-PLY-005.perfetto-trace`; chạy `PlayerSheetAnimationBenchmarks`.

### TC-PLY-006: Hiệu năng chuyển đổi Tablet SIDE_DOCKED ↔ FULLSCREEN với movableContentOf
- **Màn hình / Tính năng:** Morph bố cục Tablet (`UnifiedPlayerSheetV2`, `FullPlayerContent.movableContentOf`, `fullScreenFractionProvider`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetV2.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build variant **`benchmark` hoặc `release`** trên Tablet/Foldable màn hình mở (`widthDp >= 900`).
  - Hàng chờ có >= 20 bài hát, đang mở `UnifiedPlayerSheetV2` ở `SIDE_DOCKED` và đang phát nhạc (wave slider đang chạy).
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Bấm liên tiếp 6 lần nút chuyển đổi `SIDE_DOCKED` ↔ `FULLSCREEN`, chờ mỗi lần morph hoàn tất trước khi bấm lần tiếp theo.
  3. Quan sát vùng `AlbumCarouselSection` và `WavySliderExpressive` tại ngưỡng swap `fullScreenFraction = 0.52f`, đồng thời thu `gfxinfo framestats`.
- **Kết quả kỳ vọng:**
  - FPS đạt `>= 57 fps` (60Hz) / `>= 110 fps` (120Hz), `Janky frames < 3%`, không có frame bị trắng/nháy mất bìa album tại ngưỡng `0.52f` (chỉ có handoff dip alpha mượt `0.15f` trong khoảng `±0.10f`).
  - `AlbumCarouselSection` giữ nguyên trang `HorizontalPager` và ảnh bìa đã giải mã nhờ `movableContentOf`, không tải lại placeholder hay nhảy về trang 0.
  - Ở `SIDE_DOCKED`, `MainActivity` giữ `fraction == 0f` cho blur nên phần giao diện chính bên trái sắc nét hoàn toàn, không áp blur nhầm.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering", quay tablet khi chuyển chế độ 6 lần; lưu clip `TC-PLY-006.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-PLY-006_gfxinfo.txt`, `TC-PLY-006.perfetto-trace`.

### TC-PLY-007: Hủy kéo dọc sheet giữa chừng (onDragCancel) và thả tay gần ngưỡng trên UnifiedPlayerSheetV2
- **Màn hình / Tính năng:** Khôi phục trạng thái kéo dọc (`SheetVerticalDragGestureHandler`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/scoped/SheetVerticalDragGestureHandler.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetV2.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị đang mở `UnifiedPlayerSheetV2` ở `COLLAPSED` hoặc `EXPANDED`.
- **Các bước thực hiện:**
  1. Từ `COLLAPSED`, kéo `MiniPlayerContentInternal` lên khoảng 30% chiều cao màn hình, giữ nguyên ngón tay rồi kích hoạt ngắt cử chỉ hệ thống (vd: kéo thanh thông báo từ cạnh trên bằng tay kia, hoặc có cuộc gọi đến / khóa màn hình làm phát sinh `onDragCancel`).
  2. Từ `EXPANDED`, kéo nhẹ xuống dưới `5.dp` rồi thả tay; tiếp theo kéo xuống ~40% rồi kéo ngược nhẹ lên trên và thả tay (`verticalVelocity < 0`).
  3. Kéo nhanh lên/xuống liên tục 5 lần trong khi animation spring chưa kịp dừng.
- **Kết quả kỳ vọng:**
  - Ở bước 1: `onDragCancel()` gọi `onDragEnd()`, `sheetMotionController` tự động settle dứt khoát về `EXPANDED` hoặc `COLLAPSED` theo vận tốc/tỷ lệ hiện tại, **tuyệt đối không** bị kẹt sheet lơ lửng giữa màn hình và không kẹt cờ `isDragging = true`.
  - Ở bước 2: Kéo `< 5.dp` quay về trạng thái ban đầu; kéo ngược lên giữ lại ở `EXPANDED`.
  - Ở bước 3: `MutatorMutex` hủy animation cũ sạch sẽ trước khi chạy animation mới, không bị rung giật hoặc lệch `playerContentExpansionFraction` với `currentSheetTranslationY`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh kéo nửa chừng rồi kéo notification shade cắt ngang gesture; lưu clip `TC-PLY-007.mp4`.
  - **Đo đạc / Công cụ:** Bật Advanced Diagnostics, xuất `DebugPerformanceReport_TC-PLY-007.json` kiểm tra state cuối cùng của `player_sheet_state_changed`.

### TC-PLY-008: Predictive Back trên UnifiedPlayerSheetV2 (Hủy giữa chừng vs Hoàn tất & Tablet Priority)
- **Màn hình / Tính năng:** Cử chỉ Back dự đoán trên Player Sheet (`PlayerSheetPredictiveBackHandler`, `UnifiedPlayerSheetV2`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/scoped/PlayerSheetPredictiveBackHandler.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetV2.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị chạy Android 14+ (API >= 34) bật điều hướng cử chỉ (Gesture Navigation) để kích hoạt `PredictiveBackHandler`.
  - Kiểm tra trên cả Phone (`EXPANDED`) và Tablet (`FULLSCREEN` vs `SIDE_DOCKED`).
- **Các bước thực hiện:**
  1. Trên Phone đang mở `FullPlayerContent`: vuốt từ cạnh trái hoặc phải vào giữa màn hình đến mức `progress ~ 0.6` (không thả tay), quan sát sheet thu nhỏ/trượt xuống theo `predictiveBackCollapseFraction` và nền sau rõ dần, sau đó trượt ngón tay ngược ra sát mép màn hình để **hủy** cử chỉ Back.
  2. Thực hiện lại cử chỉ Predictive Back và thả tay dứt khoát để **hoàn tất** Back.
  3. Trên Tablet đang ở `TabletPlayerDisplayMode.FULLSCREEN` (không mở overlay con): nhấn Back / vuốt Back.
  4. Trên Tablet đang ở `SIDE_DOCKED` và màn hình bên trái có back stack (vd: đang xem `AlbumDetail`): nhấn Back.
- **Kết quả kỳ vọng:**
  - Bước 1: Khi hủy (`CancellationException`), `predictiveBackCollapseFraction` animate mượt về `0f` trong `ANIMATION_DURATION_MS` (`400ms`), `swipeEdge` reset về `null`, sheet giữ nguyên `EXPANDED` và không bị lệch vị trí hay kẹt tỷ lệ thu phóng.
  - Bước 2: Sheet snap mượt từ vị trí đang kéo về `COLLAPSED` (`MiniPlayerContentInternal`), không nhảy giật về `EXPANDED` rồi mới đóng.
  - Bước 3: `isTabletFullscreenBackActive` chặn `PredictiveBackHandler` collapse để đưa player về `TabletPlayerDisplayMode.SIDE_DOCKED` thay vì đóng hẳn thành MiniPlayer.
  - Bước 4: `canHandlePlayerBack` nhường quyền Back cho `navController` bên trái để thoát `AlbumDetail`, giữ nguyên thẻ `SIDE_DOCKED` bên phải.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cả 4 kịch bản trên điện thoại Android 14+ và tablet; lưu clip `TC-PLY-008.mp4`.
  - **Đo đạc / Công cụ:** Ghi nhận không có state mismatch trong `DebugPerformanceReport_TC-PLY-008.json`.

### TC-PLY-009: Xoay màn hình Portrait ↔ Landscape và Fold/Unfold khi Player Sheet đang mở hoặc đang kéo
- **Màn hình / Tính năng:** Thay đổi cấu hình & kích thước cửa sổ (`UnifiedPlayerSheetV2`, `FullPlayerContent`, `NowPlayingLayoutPolicy`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetV2.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/NowPlayingLayoutPolicy.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị bật tự động xoay màn hình (hoặc thiết bị gập/emulator resizable).
  - Đang phát nhạc, `FullPlayerContent` đang mở (`EXPANDED`) hoặc đang mở `LyricsSheet` / `QueueBottomSheet`.
- **Các bước thực hiện:**
  1. Ở Portrait Phone (`PORTRAIT_COMPACT`), mở `FullPlayerContent`, xoay ngang sang `COMPACT_LANDSCAPE`.
  2. Kiểm tra vị trí nút Collapse, Cast, Queue, Lyrics, `AlbumCarouselSection` (kích thước bound `minOf(maxWidth, maxHeight)`) và các nút điều khiển ở Landscape.
  3. Xoay ngược lại Portrait khi `QueueBottomSheet` đang mở (kiểm tra `configurationResetKey` reset `queueSheetHeightPx`).
  4. Trên thiết bị gập, gập/mở chuyển giữa `PORTRAIT_COMPACT` và `SIDE_DOCKED_PORTRAIT` / `TABLET_LANDSCAPE_FULLSCREEN`.
- **Kết quả kỳ vọng:**
  - Ở `COMPACT_LANDSCAPE` (`showTopUtilityBar == false`), toàn bộ hành động thiết yếu (Collapse, Cast, Queue, Lyrics) vẫn truy cập được ở cột thông tin/tiện ích bên phải (`FullPlayerSongMetadataSection`), không bị mất nút điều hướng.
  - Ảnh bìa `AlbumCarouselSection` luôn vuông 1:1 nằm gọn trong chiều cao màn hình ngang nhờ `minOf(maxWidth, maxHeight)`, không bị cắt mép trên/dưới.
  - `QueueBottomSheet` tự đo lại `queueSheetHeightPx` chính xác sau xoay màn hình, không bị hở đáy hoặc chìm mất thanh toolbar dưới cùng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay toàn quá trình xoay ngang/dọc và gập/mở thiết bị; lưu clip `TC-PLY-009.mp4`.
  - **Đo đạc / Công cụ:** Dùng `Layout Inspector` kiểm tra bounds của `AlbumCarouselSection` và bottom insets sau xoay.

### TC-PLY-010: Tương tác đa vùng khi Tablet ở chế độ SIDE_DOCKED và Overlay Host trong Card
- **Màn hình / Tính năng:** Vùng chạm ngoài thẻ Docked & Containment (`UnifiedPlayerSheetV2`, `UnifiedPlayerOverlaysLayer`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetV2.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerOverlaysLayer.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Tablet ở chế độ `TabletPlayerDisplayMode.SIDE_DOCKED` (`isSideDockedCardOverlayMode == true`), thẻ player hiển thị bên phải màn hình.
- **Các bước thực hiện:**
  1. Khi thẻ `SIDE_DOCKED` đang hiển thị bên phải, cuộn danh sách, bấm tab và điều hướng màn hình bên trái (`HomeScreen`, `LibraryScreen`, `PixelPlayNavigationRail`).
  2. Mở `QueueBottomSheet`, `CastBottomSheet`, `LyricsSheet`, `SongInfoBottomSheet`, `SaveQueueAsPlaylistSheet` ngay từ bên trong thẻ `SIDE_DOCKED` (`isContainedInCard == true`).
  3. Trong khi một overlay con (vd: `QueueBottomSheet`) đang mở trong thẻ `SIDE_DOCKED`, thử vuốt đóng player sheet bên ngoài hoặc bấm nút Back.
- **Kết quả kỳ vọng:**
  - Bước 1: Vùng bên trái thẻ `SIDE_DOCKED` hoàn toàn nhận pointer events bình thường (`Box` ngoài không dùng `Surface` chặn chạm).
  - Bước 2: Mọi overlay con (`QueueBottomSheet`, `CastBottomSheet`, `SaveQueueAsPlaylistSheet`, `LyricsSheet`, `FetchLyricsDialog`, `PlayerArtistPickerBottomSheet`) render gọn trong khung bo góc của thẻ bên phải (`isContainedInCard = true`), không tràn đè sang cột điều hướng bên trái.
  - Bước 3: `hasAnyCardOverlayOpen == true` khóa kéo sập player sheet cha; nút Back đóng overlay con trước khi đụng đến player card.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay thao tác vừa cuộn Library bên trái vừa mở Queue/Lyrics/Cast bên phải; lưu clip `TC-PLY-010.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra bằng `Layout Inspector` xác nhận `isContainedInCard = true` cho tất cả overlay con.

---

## Nhóm 2 — FullPlayerContent: Carousel, Ambient Backdrop 48-Role Palette, Controls, WavySlider & Artist Picker

### TC-PLY-011: AlbumCarouselSection với CarouselStyle NO_PEEK / ONE_PEEK và điều hướng Album
- **Màn hình / Tính năng:** Băng chuyền ảnh bìa album (`AlbumCarouselSection`, `RoundedHorizontalMultiBrowseCarousel`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/AlbumCarouselSelection.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/RoundedParallaxCarousell.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Hàng chờ có >= 5 bài hát thuộc các album khác nhau (có `albumId != -1L`).
  - Lần lượt chọn `CarouselStyle.NO_PEEK` (`settings_carousel_no_peek`) và `CarouselStyle.ONE_PEEK` (`settings_carousel_one_peek`) trong **Settings → Appearance → Now Playing** (`SettingsCategoryScreen.kt`, mục `settings_carousel_style_title`; lưu ý `CarouselStyle.TWO_PEEK` chỉ tồn tại trong `CarouselStyle.kt` và `RoundedParallaxCarousell.kt`, hiện không có tùy chọn trong UI Settings).
- **Các bước thực hiện:**
  1. Mở `FullPlayerContent` với từng kiểu `CarouselStyle` có thể chọn trong Settings (`NO_PEEK` và `ONE_PEEK`), quan sát tỷ lệ chiều cao/chiều rộng (`NO_PEEK`: `1.0x`, `ONE_PEEK`: `0.8x`).
  2. Vuốt ngang sang trái/phải để chuyển sang bài kế tiếp/trước đó (`onSongSelected` kích hoạt sau khi `isScrollInProgress` dừng).
  3. Chạm vào ảnh bìa ở trang chính giữa đang phát (`carouselState.pagerState.currentPage == index`).
  4. Kiểm tra trường hợp hàng chờ chỉ có đúng 1 bài hát khi đang chọn `CarouselStyle.ONE_PEEK`.
- **Kết quả kỳ vọng:**
  - `NO_PEEK` hiển thị 1 bìa vuông trọn vẹn và không bao giờ dừng nửa chừng giữa 2 bìa (`suppressNoPeekSettleCorrection`); `ONE_PEEK` hiển thị bìa chính kích thước `0.8x` và hé lộ 1 bìa kế tiếp bên phải.
  - Vuốt dừng ở trang mới kích hoạt rung haptic (`HapticFeedbackType.LongPress`), chuyển đúng bài hát tương ứng trong queue (`index`) và cập nhật tên bài hát/nghệ sĩ.
  - Chạm vào bìa đang phát điều hướng sang `Screen.AlbumDetail` và tự động thu gọn `FullPlayerContent` (hoặc về `SIDE_DOCKED` trên tablet).
  - Hàng chờ chỉ có 1 bài tự động fallback về `CarouselStyle.NO_PEEK` (`pageCount == 1`).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cả 2 kiểu Carousel (`NO_PEEK`, `ONE_PEEK`) và thao tác bấm bìa mở `AlbumDetail`; lưu clip `TC-PLY-011.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra log/UI khớp đúng `currentMediaItemIndex` khi có bài trùng ID trong queue (`buildQueueOccurrenceKeys`).

### TC-PLY-012: Optimistic pendingCarouselIndex khi bấm Next/Previous và nhấn nhanh liên tiếp
- **Màn hình / Tính năng:** Chuyển bài lạc quan trên Carousel (`FullPlayerContent.requestSkip`, `predictSkipCarouselIndex`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/AlbumCarouselSelection.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đang mở `FullPlayerContent`, hàng chờ có >= 8 bài hát, `repeatMode = REPEAT_MODE_OFF` và `REPEAT_MODE_ALL` (kiểm tra cả 2).
- **Các bước thực hiện:**
  1. Ở vị trí bài hát đã phát `> 10s` (`PREVIOUS_TRACK_RESTART_THRESHOLD_MS = 10_000L`), bấm nút `SkipPrevious`.
  2. Seek về `< 3s` đầu bài hát, bấm `SkipPrevious` một lần nữa.
  3. Bấm liên tiếp nút `SkipNext` 3 lần nhanh (cách nhau ~120ms).
- **Kết quả kỳ vọng:**
  - Bước 1: Vị trí phát quay về `00:00` của bài hiện tại, carousel không lùi sang bài trước (`predictSkipPreviousCarouselIndex`).
  - Bước 2: `pendingCarouselIndex` cập nhật ngay trên Frame 1 trước khi lệnh IPC MediaController chạy, carousel trượt mượt về bài trước đó mà không bị giật lại.
  - Bước 3: Carousel trượt nối tiếp qua 3 bìa album đến bài `currentIndex + 3` mà không bị đóng băng hoặc kẹt ở bài trung gian; sau `750ms`–`950ms` đồng bộ khớp `currentQueueIndex` thì `pendingCarouselIndex` tự xóa sạch.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay rõ nút Next/Prev và bìa album trong 3 bước; lưu clip `TC-PLY-012.mp4`.
  - **Đo đạc / Công cụ:** Đánh dấu bằng **Mark Lag Now** nếu thấy trễ > 100ms khi bắt đầu trượt bìa, xuất `DebugPerformanceReport_TC-PLY-012.json`.

### TC-PLY-013: AnimatedPlaybackControls — Morph hình dạng Squircle ↔ Pill và truyền trọng số khi bấm
- **Màn hình / Tính năng:** Cụm nút điều khiển phát nhạc (`AnimatedPlaybackControls`, `MorphingPlayPauseIcon`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/AnimatedPlaybackControls.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đang mở `FullPlayerContent`, `releaseDelay = 220L`.
- **Các bước thực hiện:**
  1. Quan sát nút Play/Pause khi đang tạm dừng (`isPlaying = false`): kiểm tra góc bo tròn dạng Pill (`playPauseCornerPlaying = 60.dp`) và icon `Icons.Rounded.PlayArrow`.
  2. Bấm nút Play/Pause để phát nhạc (`isPlaying = true`), quan sát hình dạng, kích thước ngang và `MorphingPlayPauseIcon`.
  3. Bấm nút `SkipPrevious` và `SkipNext`, quan sát hiệu ứng dãn/nén độ rộng của cả 3 nút (`expansionWeight = 1.1f`, `compressionWeight = 0.65f`) và khóa chuyển hình Play/Pause tạm thời (`isPlayPauseLocked`).
- **Kết quả kỳ vọng:**
  - Khi đang phát (`isPlaying = true`), nút giữa morph mượt sang hình Squircle bo góc `playPauseCornerPaused = 26.dp` dùng `AbsoluteSmoothCornerShape` (smoothness 60%, cached trong `ShapeCache` / `playShapeCache`), icon đổi sang `Pause` với `scaleIn(0.68f)` + `fadeIn`.
  - Khi bấm bất kỳ nút nào, nút được bấm dãn rộng sang hai bên (`1.1f`) trong khi 2 nút còn lại thu gọn nhẹ (`0.65f`), rồi bật đàn hồi về `1f` sau `220ms` (`300ms` cho Next/Prev) với rung haptic `TextHandleMove`.
  - Bấm `SkipNext`/`SkipPrevious` không làm nháy sai icon Play/Pause trong lúc chuyển bài.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cận cảnh cụm 3 nút ở 60fps; lưu clip `TC-PLY-013.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra bằng `Layout Inspector` xác nhận góc bo đổi giữa `60.dp` và `26.dp`.

### TC-PLY-014: WavySliderExpressive — Hiển thị sóng, biến đổi Thumb và tua chính xác
- **Màn hình / Tính năng:** Thanh tiến độ dạng sóng (`WavySliderExpressive`, `FullPlayerProgressSection`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/WavySliderExpressive.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đang mở `FullPlayerContent`, phát bài hát có thời lượng >= 2 phút (`totalDuration > 0L`).
- **Các bước thực hiện:**
  1. Khi nhạc đang phát, quan sát `LinearWavyProgressIndicator` chạy sóng đều đặn và đầu nút tròn (`thumbRadius = 8.dp`) nằm ngay điểm kết thúc đường sóng.
  2. Chạm và giữ ngón tay trên thanh trượt (`isPointerSeeking = true`), kéo từ 20% đến 75% rồi thả tay (`onValueCommit`).
  3. Bấm Pause để dừng nhạc và quan sát biên độ sóng (`animatedAmplitude`).
  4. Chạm trực tiếp (tap không kéo) vào vị trí ~50% của thanh trượt.
- **Kết quả kỳ vọng:**
  - Bước 1: Đường sóng dao động đều, không đè lên thumb nhờ `dynamicGapSize`.
  - Bước 2: Ngay khi chạm giữ, sóng phẳng lại (`animatedAmplitude -> 0f`) và thumb biến hình mượt từ hình tròn sang vạch dọc (`thumbLineHeightWhenInteracting = 24.dp`) dùng `fastSpatialSpec()`; nhãn thời gian hiện tại cập nhật theo thời gian thực khi kéo; khi thả tay, audio seek đúng vị trí mới và sóng nổi trở lại.
  - Bước 3: Khi tạm dừng, đường sóng phẳng hoàn toàn (`amplitude = 0f`, `waveSpeed = 0.dp`).
  - Bước 4: Tap trực tiếp cập nhật tiến độ phát tới đúng mốc ~50% thời lượng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay rõ thanh tiến độ và đồng hồ thời gian khi kéo/tap/pause; lưu clip `TC-PLY-014.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra độ chính xác giá trị seek qua timestamp hiển thị trước và sau thả tay.

### TC-PLY-015: BottomToggleRow — Trạng thái Shuffle, Repeat (3 chế độ), Favorite & Toggles trên Tablet
- **Màn hình / Tính năng:** Thanh nút chuyển trạng thái (`BottomToggleRow`, `ToggleSegmentButton`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/BottomToggleRow.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/ToggleSegmentButton.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đang mở `FullPlayerContent` (kiểm tra trên Phone và trên Tablet `TABLET_LANDSCAPE_FULLSCREEN`).
- **Các bước thực hiện:**
  1. Bấm nút **Shuffle** trên `BottomToggleRow`; khi `isShuffleTransitionInProgress == true`, thử bấm liên tiếp lần nữa.
  2. Bấm nút **Repeat** 3 lần để xoay vòng `REPEAT_MODE_OFF` → `REPEAT_MODE_ONE` → `REPEAT_MODE_ALL` → `REPEAT_MODE_OFF` (cùng thứ tự với `TC-AUD-030`).
  3. Bấm nút **Favorite** (trái tim), sau đó chuyển sang tab Library → `LIKED` để đối chiếu.
  4. Trên `TABLET_LANDSCAPE_FULLSCREEN` (`showLyricsAndQueueToggles == true`), bấm nút **Lyrics** và **Up Next** trên `BottomToggleRow`.
- **Kết quả kỳ vọng:**
  - Mỗi nút khi Active chuyển sang màu Fixed accent (`primaryFixed`/`secondaryFixed`/`tertiaryFixed`) và morph hình dạng từ hình chữ nhật bo góc (`14.dp`) sang hình viên thuốc đầy (`60.dp`).
  - Trong khi `isShuffleTransitionInProgress == true`, nút Shuffle bị khóa (`enabled = false`) để tránh race condition.
  - Icon Repeat đổi đúng `rounded_repeat_24` (OFF/ALL) và `rounded_repeat_one_24` (ONE).
  - Trạng thái Favorite đồng bộ 2 chiều ngay lập tức với database Room / tab `LIKED`.
  - Trên Tablet Landscape, nút Lyrics/Up Next mở/đóng tương ứng `TabletNowPlayingSidePanel`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay thanh `BottomToggleRow` trên Phone và Tablet; lưu clip `TC-PLY-015.mp4`.
  - **Đo đạc / Công cụ:** Xác nhận màu sắc dùng semantic roles `primaryFixed`/`secondaryFixed`/`tertiaryFixed` bằng `Layout Inspector`.

### TC-PLY-016: PlayerArtistPickerBottomSheet — Chọn nghệ sĩ trên bài hát hợp tác nhiều nghệ sĩ
- **Màn hình / Tính năng:** Bảng chọn nghệ sĩ từ Player (`PlayerArtistPickerBottomSheet`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/PlayerArtistPickerBottomSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt` (Route: `Modal / Overlay Host` → `Screen.ArtistDetail`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang phát một bài hát có >= 2 nghệ sĩ (`currentSongArtists.size > 1`, ví dụ phân tách bởi dấu phẩy hoặc delimiter đã cấu hình).
- **Các bước thực hiện:**
  1. Trên `FullPlayerContent`, chạm vào dòng tên nghệ sĩ.
  2. Kiểm tra `PlayerArtistPickerBottomSheet` hiển thị: nghệ sĩ chính (`isPrimary == true`) nằm trên cùng với badge `artist_picker_primary_label` và nền `secondaryContainer`; các nghệ sĩ còn lại dùng `surfaceContainerLow` và badge `artist_picker_shortcut_label`.
  3. Chạm vào một nghệ sĩ phụ (hoặc nghệ sĩ chính).
  4. Lặp lại bước 1–3 khi đang ở chế độ Tablet `SIDE_DOCKED`.
- **Kết quả kỳ vọng:**
  - Nếu bài hát chỉ có 1 nghệ sĩ, chạm tên nghệ sĩ đi thẳng tới `Screen.ArtistDetail`; nếu có >= 2 nghệ sĩ, mở `PlayerArtistPickerBottomSheet`.
  - Chạm chọn một nghệ sĩ trong sheet sẽ đóng `PlayerArtistPickerBottomSheet`, thu gọn `FullPlayerContent` (hoặc giữ `SIDE_DOCKED` trên tablet) và điều hướng chính xác đến `Screen.ArtistDetail` của nghệ sĩ đã chọn.
  - Ở `SIDE_DOCKED`, sheet hiển thị bằng `PlayerCardOverlaySheet` nằm gọn trong card phải.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay luồng chạm tên nghệ sĩ → chọn nghệ sĩ thứ 2 → trang `ArtistDetail`; lưu clip `TC-PLY-016.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra avatar `SmartImage` tải đúng hình nghệ sĩ, không bị tràn chữ khi tên dài.

### TC-PLY-017: Hiệu năng NowPlayingAmbientBackdrop & nội suy 48 Color Roles khi vuốt Carousel
- **Màn hình / Tính năng:** Trích xuất & nội suy bảng màu động 48 vai trò (`NowPlayingAmbientBackdrop`, `SheetThemeState.rememberBatchAnimatedColorScheme`, `lerpColorScheme`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/NowPlayingAmbientBackdrop.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/scoped/SheetThemeState.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Build variant **`benchmark` hoặc `release`**.
  - Bật `playerThemePreference == ThemePreference.ALBUM_ART`.
  - Hàng chờ gồm >= 10 bài hát có ảnh bìa độ phân giải cao (> 2000x2000px hoặc nhúng trong FLAC > 5 MB) với tông màu tương phản mạnh (đỏ, xanh dương, vàng, tối, xen kẽ 1 bài không có ảnh bìa).
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Mở `FullPlayerContent`, kéo chậm `AlbumCarouselSection` từ bìa 1 sang bìa 2 (giữ ở khoảng 50% để quan sát `swipeProgressProvider` pha trộn màu nền trực tiếp), rồi thả tay để hoàn tất chuyển bài.
  3. Lặp lại thao tác vuốt chuyển qua 8 bài liên tiếp (kể cả qua bài không có ảnh bìa).
  4. Thu `gfxinfo framestats` và trace Perfetto.
- **Kết quả kỳ vọng:**
  - Toàn bộ 48 trường `ColorScheme` (bao gồm 12 role `*Fixed*`) chuyển màu đồng bộ mượt mà trong 1 `Animatable<Float>` dùng `slowEffectsSpec()` (`dampingRatio = 1.0f`), không có hiện tượng nháy màu về màu hệ thống ở bài có ảnh bìa đang tải (`lastAlbumScheme` fallback), và bài không có ảnh bìa giải quyết trực tiếp về `systemColorScheme`.
  - `nowPlayingAmbientBackdrop` chỉ đọc `ColorScheme` trong `drawWithCache` (draw-phase), **không** gây recompose cây `FullPlayerContent` ở từng frame.
  - FPS đạt `>= 58 fps` (60Hz) / `>= 112 fps` (120Hz), P95 frame time `<= 16.6 ms` (60Hz) / `<= 8.3 ms` (120Hz), `Janky frames < 2%`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering", quay quá trình kéo và thả carousel qua nhiều ảnh bìa rực màu; lưu clip `TC-PLY-017.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-PLY-017_gfxinfo.txt`, `TC-PLY-017.perfetto-trace` kiểm tra không có `Compose:recompose` spike trên từng frame nội suy màu.

### TC-PLY-018: Hiệu năng 60/120fps của WavySliderExpressive, AnimatedPlaybackControls & tiết kiệm pin ở MiniPlayer
- **Màn hình / Tính năng:** Cô lập pha vẽ thanh tiến độ & kiểm soát nhịp tick (`WavySliderExpressive`, `AnimatedPlaybackControls`, `UnifiedPlayerSheetV2.isSliderUiVisiblyMounted`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/WavySliderExpressive.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetV2.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build variant **`benchmark` hoặc `release`**, màn hình 60Hz hoặc 120Hz.
  - Đang phát bài hát có `WavySliderExpressive` chạy sóng liên tục.
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`, để `FullPlayerContent` hiển thị tĩnh trong 10 giây khi sóng đang chạy (`withFrameNanos` trong `WavySliderExpressive`) và bấm Play/Pause 5 lần.
  2. Thu `gfxinfo framestats` cho giai đoạn `FullPlayerContent`.
  3. Mở `QueueBottomSheet` che phủ hoàn toàn `FullPlayerContent` (`bottomSheetOpenFractionProvider() >= 0.92f`) hoặc thu gọn về `MiniPlayerContentInternal`.
  4. Theo dõi `Layout Inspector` (Recomposition Counts) và log/Perfetto CPU wakeups trong 10 giây tiếp theo.
- **Kết quả kỳ vọng:**
  - Trong lúc sóng chạy trên `FullPlayerContent`, chỉ hardware `RenderNode` của `WavySliderExpressive` vẽ lại (`renderedNormalizedProgress`), số lần recompose của `FullPlayerContent` và `BottomToggleRow` bằng `0`; P95 frame time `<= 16.6 ms` (60Hz) / `<= 8.3 ms` (120Hz), `Janky frames < 1.5%`.
  - Khi bị `QueueBottomSheet` che (`>= 0.92f`) hoặc khi ở `MiniPlayerContentInternal`, `isSliderUiVisiblyMounted` trở về `false`, nhịp polling playback position hạ từ `250ms` về `MINIPLAYER_TICK_MS` (`1000ms`), giảm CPU wakeup.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering", quay 10s FullPlayer đang chạy sóng rồi kéo Queue che phủ; lưu clip `TC-PLY-018.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-PLY-018_gfxinfo.txt`, `TC-PLY-018.perfetto-trace`, `Layout Inspector`.

### TC-PLY-019: Đồng bộ Carousel khi nhấn Next/Prev chạm biên queue hoặc queue thay đổi giữa chừng
- **Màn hình / Tính năng:** Bảo vệ đồng bộ trạng thái Carousel (`FullPlayerContent`, `AlbumCarouselSection`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/AlbumCarouselSelection.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang mở `FullPlayerContent`, hàng chờ có 4 bài hát, `repeatMode = REPEAT_MODE_OFF`.
- **Các bước thực hiện:**
  1. Đang ở bài cuối cùng (`index == 3`), bấm `SkipNext` 2 lần liên tiếp (khi `repeatMode == OFF`).
  2. Chuyển sang `repeatMode = REPEAT_MODE_ALL`, đang ở bài cuối (`index == 3`), bấm `SkipNext` để vòng về bài `index == 0`.
  3. Vừa bấm `SkipNext` vừa chạm giữ tay kéo nhẹ `AlbumCarouselSection` ngược lại (`isUserDragging = true`) rồi thả ra.
  4. Mở hàng chờ và bật Shuffle (`isShuffleEnabled`) hoặc xóa bài kế tiếp khi `pendingCarouselIndex` chưa kịp clear.
- **Kết quả kỳ vọng:**
  - Bước 1: Không crash (`coerceIn`), carousel không bị nhảy sang trang không tồn tại hoặc kẹt `pendingCarouselIndex` (tự reset sau `950ms` nếu không đổi bài).
  - Bước 2: Carousel cuộn chính xác về trang `0` và khớp bài đang phát.
  - Bước 3: `AlbumCarouselSection` chờ `!isUserDragging` trước khi chạy `animateScrollToItem` (`LaunchedEffect(effectiveTargetIndex, queue)`), không tranh chấp vị trí ngón tay người dùng.
  - Bước 4: `resolveCurrentQueueIndex` và `isShiftOnly` cập nhật đúng vị trí mới của bài đang phát (`scrollToPage`), không phát nhầm bài khác.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay 4 tình huống biên trên; lưu clip `TC-PLY-019.mp4`.
  - **Đo đạc / Công cụ:** Đối chiếu tên bài hát ở metadata với bìa album ở giữa carousel sau mỗi thao tác.

### TC-PLY-020: WavySliderExpressive ở biên 0% / 100%, bài hát duration = 0 và ngắt chạm ngang
- **Màn hình / Tính năng:** Cử chỉ & biên tọa độ `WavySliderExpressive` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/WavySliderExpressive.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang mở `FullPlayerContent`, có bài hát bình thường và 1 bài/stream chưa xác định thời lượng (`totalDuration == 0L`).
- **Các bước thực hiện:**
  1. Kéo thumb của `WavySliderExpressive` vượt quá mép trái màn hình (`x < 0`) rồi thả tay; tiếp tục kéo vượt quá mép phải màn hình (`x > width`) và kéo trượt ngón tay ra ngoài vùng dọc của slider rồi nhả tay.
  2. Kiểm tra vị trí tâm thumb ở `0%` (`00:00`) và `100%` (`totalDuration`).
  3. Phát bài hát có `totalDuration == 0L` và thử chạm/kéo `WavySliderExpressive`.
- **Kết quả kỳ vọng:**
  - Bước 1: Giá trị luôn được `coerceIn(0f, 1f)`, vẫn commit seek về `00:00` hoặc cuối bài ngay cả khi nhả tay ngoài vùng dọc của slider (`finally` đảm bảo reset `isPointerSeeking = false` và không kẹt thumb ở hình vạch dọc `24.dp`).
  - Bước 2: Tâm thumb tại 0% và 100% khớp chính xác với hai đầu track (`effectiveTrackEdgePadding = max(trackEdgePadding, thumbRadius)`), không bị cắt nửa hình tròn ở mép.
  - Bước 3: Khi `totalDuration == 0L`, slider bị vô hiệu hóa (`enabled = false`), không crash chia cho 0 (`NaN`) và không phát sóng lỗi.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cận cảnh 2 đầu slider khi kéo vượt mép và khi `totalDuration == 0L`; lưu clip `TC-PLY-020.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra bằng `Layout Inspector` xác nhận `renderedNormalizedProgress` không phải `NaN` và `thumb` trở lại hình tròn sau khi thả tay ngoài vùng.

---

## Nhóm 3 — LyricsSheet, Floating Toolbar, Sync Controls, Word-by-Word Motion, Import/Save & Share Card

### TC-PLY-021: Hiển thị Synced line-by-line, Word-by-word (MornyeLyricsMotion) & Plain lyrics trên LyricsSheet
- **Màn hình / Tính năng:** Màn hình lời bài hát (`LyricsSheet`, `SyncedLyricsList`, `MornyeLyricsMotion`, `LyricsFloatingToolbar`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/LyricsSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/lyrics/MornyeLyricsMotion.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/LyricsFloatingToolbar.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Có ít nhất: (a) 1 bài có word-by-word synced lyrics (`SyncedLine.words` từ Apple Music/Zarz-LRC/TTML), (b) 1 bài chỉ có line-by-line LRC kèm bản dịch/romanization, (c) 1 bài chỉ có plain lyrics.
  - Bật `useAnimatedLyrics = true` trong `LyricsUiPreferences`.
- **Các bước thực hiện:**
  1. Mở `LyricsSheet` trên bài (a), quan sát dòng đang hát: kiểm tra hiệu ứng quét ngang từng từ (`MornyeSweepingWordSpan`), nhấc chữ mượt (`syncedLyricSegmentLift` bắt đầu trước `180ms`), phát sáng nốt ngân dài `> 900ms` (`syncedLyricSegmentGlow`) và sóng trễ 32ms/dòng ở các dòng phía dưới (`rememberTrailingCascadeWaveOffsetState`).
  2. Chạm nút `Plain` (`R.string.lyrics_mode_static`) trên `LyricsFloatingToolbar`, rồi chạm lại `Synced` (`R.string.lyrics_mode_synced`).
  3. Mở bài (b) có bản dịch/romanization, mở `LyricsMoreBottomSheet` bật/tắt `showTranslation`, `showRomanization` và đổi `lyricsAlignment` (`left` / `center` / `right`).
  4. Mở bài (c) chỉ có plain lyrics: kiểm tra trạng thái nút `Synced` trên `LyricsFloatingToolbar`.
- **Kết quả kỳ vọng:**
  - Bài (a): Từng từ sáng lên chính xác theo nhịp hát, các dòng chưa hát/đã hát hiển thị mờ dần đúng vùng focus (`highlightOffsetDp`), dòng dưới lướt sóng nhẹ khi sang câu mới.
  - Chuyển `Synced` ↔ `Plain` hiển thị danh sách tương ứng mượt mà, không mất vị trí bài đang phát; ở bài (c) không có synced lyrics, nút `Synced` bị vô hiệu (`enabled = hasSyncedLyrics == false`).
  - Bật/tắt translation, romanization và đổi căn lề trái/giữa/phải cập nhật tức thì cả danh sách lyrics.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay trực tiếp lời word-by-word đang chạy, chuyển `Synced/Plain` và đổi căn lề; lưu clip `TC-PLY-021.mp4`.
  - **Đo đạc / Công cụ:** Đối chiếu độ khớp thời gian giữa audio và hiệu ứng quét từ trên clip quay.

### TC-PLY-022: Chạm dòng lyric để tua nhạc & Immersive Mode tự ẩn toolbar
- **Màn hình / Tính năng:** Seek theo dòng lyric & Chế độ tập trung (`LyricsSheet`, `resetImmersiveTimer`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/LyricsSheet.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Bật `immersiveLyricsEnabled = true` (với `immersiveLyricsTimeout`, mặc định theo cài đặt), `isImmersiveTemporarilyDisabled = false`, đang phát bài hát có synced lyrics.
- **Các bước thực hiện:**
  1. Trong `LyricsSheet`, chạm vào một dòng lyric ở phía dưới (cách vị trí hiện tại >= 30 giây).
  2. Không chạm vào màn hình trong thời gian chờ `immersiveLyricsTimeout` để kích hoạt `immersiveMode = true`.
  3. Quan sát UI khi đã vào `immersiveMode`: khu vực `LyricsSyncControls`, `LyricsPlaybackSeekBar` và `LyricsFloatingToolbar` ẩn đi (`shrinkVertically + fadeOut`), nút `FilledIconButton` (`Icons.Rounded.KeyboardArrowUp`, "Show Controls") xuất hiện ở đáy màn hình.
  4. Bấm nút `KeyboardArrowUp` (hoặc chạm vào vùng danh sách lyric) để thoát `immersiveMode`.
  5. Mở `LyricsMoreBottomSheet`, bật tùy chọn tạm tắt Immersive Mode (`isImmersiveTemporarilyDisabled = true`) và chờ quá thời gian timeout.
- **Kết quả kỳ vọng:**
  - Bước 1: Audio seek chính xác đến `resolveSeekPositionMs(lineTime, lyricsSyncOffset)`, danh sách auto-scroll đưa dòng vừa chạm vào vùng highlight và reset bộ đếm immersive.
  - Bước 2–3: Cụm điều khiển dưới đáy thu gọn mượt, nút `KeyboardArrowUp` hiển thị rõ phía trên `navigationBarsPadding` (`padding(bottom = 24.dp)`), không bị thanh điều hướng hệ thống che khuất.
  - Bước 4: Toàn bộ thanh SeekBar và `LyricsFloatingToolbar` hiện lại tức thì.
  - Bước 5: Thanh điều khiển giữ hiển thị liên tục, không tự ẩn khi `isImmersiveTemporarilyDisabled == true`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay từ lúc chạm dòng tua nhạc đến lúc tự ẩn và bấm nút khôi phục; lưu clip `TC-PLY-022.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra vị trí nút `KeyboardArrowUp` so với gesture bar bằng `Layout Inspector`.

### TC-PLY-023: LyricsSyncControls — Điều chỉnh bù trễ thời gian (+/- ms) và lưu bền vững theo bài hát
- **Màn hình / Tính năng:** Điều chỉnh đồng bộ lời bài hát (`LyricsSyncControls`, `LyricsMoreBottomSheet`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/LyricsSyncControls.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/LyricsSheet.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đang mở `LyricsSheet` ở chế độ `Synced` (`showSyncedLyrics == true`).
- **Các bước thực hiện:**
  1. Bấm nút `MoreVert` trên `LyricsFloatingToolbar` để mở `LyricsMoreBottomSheet` → bật hiển thị thanh điều chỉnh Sync (`onToggleSyncControls`).
  2. Trên `LyricsSyncControls`, bấm `-0.5s` 2 lần, `+0.1s` 3 lần; quan sát nút ở giữa hiển thị giá trị offset (`-0.7s`) và đổi màu nhấn (`accentColor`), đồng thời kiểm tra thời điểm highlight dòng lyric dịch chuyển tương ứng.
  3. Thoát `LyricsSheet` rồi mở lại (hoặc chuyển sang bài khác rồi quay lại bài này) để kiểm tra lưu trữ offset theo `song.id`.
  4. Bấm nút giá trị ở giữa (`-0.7s`) để reset về `0.0s`.
- **Kết quả kỳ vọng:**
  - Mỗi lần bấm `-0.5s` / `-0.1s` / `+0.1s` / `+0.5s` thay đổi `lyricsSyncOffset` đúng `-500` / `-100` / `+100` / `+500` ms và cập nhật ngay lập tức highlight dòng hiện tại trên `SyncedLyricsList`.
  - Giá trị `lyricsSyncOffset` được lưu bền vững theo `song.id` (quay lại bài hát vẫn giữ `-0.7s`, bài khác vẫn `0.0s`).
  - Khi `offsetMillis == 0`, nút giữa hiển thị `0.0s` và `enabled = false` (`backgroundColor`). Bấm nút giữa khi khác 0 đặt lại về `0` ngay.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay thao tác bật `LyricsSyncControls`, chỉnh offset, thoát ra vào lại và reset; lưu clip `TC-PLY-023.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra Room/DataStore lưu offset khớp theo `songId`.

### TC-PLY-024: Trạng thái trống/đang tải, FetchLyricsDialog và LyricsProviderPrioritySheet
- **Màn hình / Tính năng:** Tìm lời bài hát trực tuyến & chuỗi ưu tiên nguồn (`FetchLyricsDialog`, `LyricsProviderPrioritySheet`, `LyricsSheet`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/subcomps/FetchLyricsDialog.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/lyrics/LyricsProviderPrioritySheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/LyricsSheet.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị có kết nối mạng.
  - Chọn 1 bài hát chưa có lyrics trong database/file (`lyrics == null`).
- **Các bước thực hiện:**
  1. Từ `FullPlayerContent`, bấm nút Lyrics: kiểm tra `FetchLyricsDialog` tự động mở ở trạng thái `Idle` (trong phone fullscreen) với tên bài hát, nghệ sĩ, switch chọn danh sách kết quả (`forcePickResults`), nút Auto Search, Manual Search, Provider button và Import.
  2. Trên Tablet `SIDE_DOCKED` (`isContainedInCard == true`), bấm vào thẻ lyrics để mở `LyricsSheet` trực tiếp với thẻ inline empty-state (`lyrics_inline_empty_title`), rồi bấm mở `LyricsProviderPrioritySheet`.
  3. Trong `LyricsProviderPrioritySheet`, tắt 1 provider bằng `Switch`, bấm mũi tên `ArrowUpward`/`ArrowDownward` đổi thứ tự ưu tiên giữa `Zarz-LRC`, `Apple Music`, `LRCLIB`..., kiểm tra badge `Word Sync` (`lyrics_badge_word_sync`), bấm nút kính lúp tìm riêng 1 provider, và thử nút `Reset default`.
  4. Kiểm tra các trạng thái của `FetchLyricsDialog`: `Loading` (`CircularWavyProgressIndicator`), `PickResult` (chọn 1 kết quả trong list), `NotFound` (sửa tên bài hát/nghệ sĩ và tìm thủ công `onManualSearch`), và `Error` (tắt mạng rồi tìm thử).
- **Kết quả kỳ vọng:**
  - Ở `Idle` -> `Loading` -> `PickResult` -> `Success`: chọn kết quả xong dialog tự đóng và `LyricsSheet` hiển thị ngay lời bài hát mới kèm `ProviderText` ở cuối danh sách.
  - Khi tắt mạng, `FetchLyricsDialog` chuyển sang `ErrorContent` hiển thị thông báo lỗi rõ ràng và nút đóng, không treo vô hạn ở `Loading`.
  - Thay đổi thứ tự và trạng thái bật/tắt trong `LyricsProviderPrioritySheet` được lưu bền vững; nút `Reset` khôi phục đúng chuỗi mặc định.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cả luồng thành công, luồng `PickResult`, luồng `NotFound` tìm tay và luồng tắt mạng `Error`; lưu clip `TC-PLY-024.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra log `MornyeLyricsProviderChain` gọi đúng thứ tự provider đã cấu hình.

### TC-PLY-025: Import file .lrc / .ttml (LyricsImportSecurity), SaveLyrics AlertDialog & LyricsMoreBottomSheet
- **Màn hình / Tính năng:** Nhập/xuất file lời & menu tùy chọn mở rộng (`LyricsSheet`, `LyricsImportSecurity`, `LyricsMoreBottomSheet`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/LyricsSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/utils/LyricsImportSecurity.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/subcomps/LyricsMoreBottomSheet.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Chuẩn bị trên bộ nhớ thiết bị: (1) file `.lrc` hợp lệ (`<= 256 KB`), (2) file `.ttml` hợp lệ có word timings (`<= 1 MB`), (3) file `.lrc` quá dung lượng (`> 256 KB`) hoặc `.txt`/rỗng/mã hóa lỗi.
- **Các bước thực hiện:**
  1. Từ `FetchLyricsDialog` hoặc thẻ inline empty-state trên `LyricsSheet`, bấm `Import` (`ActivityResultContracts.OpenDocument`) và lần lượt chọn file (3) rồi file (1) và file (2).
  2. Sau khi có cả synced và plain lyrics, mở `LyricsMoreBottomSheet` → chọn `Save lyrics` để mở `SaveLyrics` dialog (`AlertDialog` trên phone hoặc `PlayerCardOverlayDialog` trên `SIDE_DOCKED`).
  3. Lần lượt thử lưu ở chế độ `Synced` và `Plain`.
  4. Kiểm tra các mục còn lại trong `LyricsMoreBottomSheet`: `Translate via AI`, `Keep screen on` (kiểm tra `view.keepScreenOn`), và `Reset imported lyrics` (xác nhận trong dialog Reset).
- **Kết quả kỳ vọng:**
  - File (3) không hợp lệ bị `LyricsImportSecurity.validateImportedLyricsFile` từ chối và hiển thị Toast đúng lý do (`FILE_TOO_LARGE`, `UNSUPPORTED_EXTENSION`, `EMPTY_CONTENT`...), không crash app.
  - File `.lrc` (1) và `.ttml` (2) nhập thành công, đóng dialog tìm kiếm và mở `LyricsSheet` hiển thị đúng nội dung đã phân tích.
  - `SaveLyrics` dialog hiển thị đúng 2 nút `Synced` / `Plain` (ẩn nút nào nếu thiếu dữ liệu tương ứng) và xuất file thành công.
  - `Reset imported lyrics` hiển thị hộp thoại xác nhận, khi đồng ý xóa lời đã nhập/cache của bài hát hiện tại mà không làm dialog tìm kiếm tự bung lên bất ngờ (`wasResetTriggered = true`).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay thao tác import file lỗi, file `.ttml` hợp lệ, Save Synced và Reset; lưu clip `TC-PLY-025.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra quyền/nội dung file xuất trên thiết bị.

### TC-PLY-026: LyricsShareCardSheet — Chọn tối đa 5 dòng, 4 Template & Xuất ảnh PNG 1080x1920
- **Màn hình / Tính năng:** Chia sẻ thẻ lời bài hát (`LyricsShareCardSheet`, `renderLyricsShareCardBitmap`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/lyrics/LyricsShareCardSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/LyricsSheet.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang mở `LyricsSheet` với bài hát có ảnh bìa và >= 8 dòng lời (có dòng kèm translation/romanization).
- **Các bước thực hiện:**
  1. Nhấn giữ (long-click) trực tiếp vào một dòng lyric (hoặc mở `LyricsMoreBottomSheet` → chọn mục Share Card max 5 lines) để mở `LyricsShareCardSheet`.
  2. Kiểm tra dòng vừa nhấn giữ đã được chọn sẵn (`1/5`); chọn thêm 4 dòng nữa rồi chạm tiếp vào dòng thứ 6.
  3. Bấm `Clear selection` rồi chọn lại 2 dòng; bật/tắt chip `Include sublines` (nếu `hasAnySublines == true`).
  4. Chuyển qua lại cả 4 template: `ARTWORK` (nền mờ `blur(20.dp)`), `COLOR`, `DARK`, `LIGHT` và quan sát `LyricsCardLivePreview` (tỷ lệ `9:16`).
  5. Bấm nút `Share`: kiểm tra spinner loading trong nút, sau đó Android Share Sheet (`Intent.createChooser`, `image/png`, `FileProvider`) mở ra với file `pixelplay_lyrics_card.png`.
- **Kết quả kỳ vọng:**
  - Khi chọn đến dòng thứ 6, app không cho chọn thêm và hiện Toast `lyrics_share_max_lines_toast` (`5` dòng).
  - Nút `Share` tự vô hiệu hóa (`enabled = selectedLines.isNotEmpty() && !isSharing`) khi chưa chọn dòng nào (`0/5`) hoặc đang xuất ảnh.
  - Ảnh xuất ra có đúng độ phân giải `1080x1920`, hiển thị đầy đủ bìa album, tên bài hát/nghệ sĩ (có ellipsize nếu dài), các dòng lyric đã chọn (cỡ chữ tự co theo `totalChars`), hiệu ứng blur nền ở template `ARTWORK` và brand pill dưới cùng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay từ long-click dòng lyric → chọn 5 dòng → đổi 4 template → bấm Share và mở ảnh xem trước; lưu clip `TC-PLY-026.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra kích thước thực tế file `cacheDir/pixelplay_lyrics_card.png` là `1080x1920`.

### TC-PLY-027: Hiệu năng 60/120fps của SyncedLyricsList (Word-by-Word + Cascade Wave + Blur)
- **Màn hình / Tính năng:** Hiệu năng render & cuộn lời bài hát đồng bộ (`SyncedLyricsList`, `MornyeLyricsMotion`, `animatedLyricsBlurEnabled`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/LyricsSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/lyrics/MornyeLyricsMotion.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Build variant **`benchmark` hoặc `release`**.
  - Bài hát có >= 60 dòng word-by-word synced lyrics (từ TTML/Zarz-LRC) với tốc độ hát nhanh (nhiều từ/giây).
  - Thử 2 chế độ: `useAnimatedLyrics = true` + `animatedLyricsBlurEnabled = true` (`disableBlurAllOver = false`), và khi bật `disableBlurAllOver = true`.
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Mở `LyricsSheet` trên bài hát word-by-word, để nhạc phát qua ít nhất 10 câu hát liên tiếp (kích hoạt `rememberInterpolatedLyricsPosition` ở 60/120fps, `animateToSnapIndex`, `rememberTrailingCascadeWaveOffsetState` và blur dòng phụ).
  3. Trong khi nhạc đang hát nhanh, thực hiện vuốt cuộn tay lên/xuống 5 lần trong `SyncedLyricsList`.
  4. Thu `gfxinfo framestats` và trace Perfetto; lặp lại khi bật `disableBlurAllOver = true`.
- **Kết quả kỳ vọng:**
  - FPS đạt `>= 58 fps` (60Hz) / `>= 114 fps` (120Hz), P95 frame time `<= 16.6 ms` (60Hz) / `<= 8.3 ms` (120Hz), `Janky frames < 2%`.
  - `rememberTrailingCascadeWaveOffsetState` được đọc trong `graphicsLayer` (draw-phase), không gây recompose cả hàng `LazyColumn` mỗi frame.
  - Khi `disableBlurAllOver = true`, blur trên các dòng lyric không active bị tắt hoàn toàn (`animatedLyricsBlurEnabled && !disableBlurAllOver`).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering", quay 20s đoạn điệp khúc hát nhanh kèm thao tác vuốt danh sách; lưu clip `TC-PLY-027.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-PLY-027_gfxinfo.txt`, `TC-PLY-027.perfetto-trace`.

### TC-PLY-028: Hiệu năng & bộ nhớ khi render Bitmap LyricsShareCardSheet trên ảnh bìa lớn
- **Màn hình / Tính năng:** Giải mã ảnh & Blur offscreen trên `LyricsShareCardSheet` (`renderLyricsShareCardBitmap`, `fastBlurBitmap`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/lyrics/LyricsShareCardSheet.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build variant **`benchmark` hoặc `release`** trên thiết bị tầm trung (4 GB RAM).
  - Bài hát có ảnh bìa độ phân giải rất lớn (> 3000x3000px hoặc > 5 MB) và lời có ký tự đa ngôn ngữ/dịch dài (`5` dòng).
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Mở `LyricsShareCardSheet`, chọn 5 dòng dài, chọn template `ARTWORK` (kích hoạt `fastBlurBitmap` + `StaticLayout`).
  3. Bấm `Share` 3 lần liên tiếp (hủy share sheet rồi bấm lại) để đo thời gian từ lúc bấm đến khi hệ thống bật `Intent.createChooser` và mức độ ổn định UI.
- **Kết quả kỳ vọng:**
  - Thời gian render `renderLyricsShareCardBitmap` trên `Dispatchers.IO` và xuất PNG hoàn tất trong `<= 800 ms` (không vượt `1200 ms`), spinner loading quay mượt mà trên main thread (`Janky frames < 2%`, không skip frame hoặc ANR).
  - Coil tải trước ảnh bìa giới hạn kích thước `.size(600)` và `allowHardware(false)` an toàn, không xảy ra `OutOfMemoryError` hoặc crash `Software rendering doesn't support hardware bitmaps`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps" + "Profile HWUI rendering", quay từ lúc bấm `Share` tới lúc mở chooser; lưu clip `TC-PLY-028.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-PLY-028_gfxinfo.txt`, `TC-PLY-028.perfetto-trace` (kiểm tra `Dispatchers.IO` không chặn Main Thread).

### TC-PLY-029: Nút Back/More luôn hiển thị ở trạng thái trống/đang tải & Predictive Back trên LyricsSheet
- **Màn hình / Tính năng:** Điều hướng thoát `LyricsSheet` & Predictive Back (`LyricsSheet`, `LyricsFloatingToolbar`, `LyricsPredictiveBackHandler`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/LyricsSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/LyricsFloatingToolbar.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/scoped/LyricsPredictiveBackHandler.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị Android 14+ bật Gesture Navigation.
  - Thử ở cả 3 trạng thái của `showSyncedLyrics`: `null` (đang tải `isLoadingLyrics = true` và trạng thái rỗng inline card), `true` (`Synced`), và `false` (`Plain`).
- **Các bước thực hiện:**
  1. Mở `LyricsSheet` khi `showSyncedLyrics == null` (đang tải hoặc chưa có lời trong thẻ `SIDE_DOCKED`): kiểm tra `LyricsFloatingToolbar`.
  2. Thử bấm nút `ArrowBack` và nút `MoreVert` trên `LyricsFloatingToolbar` ở trạng thái `showSyncedLyrics == null`.
  3. Mở `LyricsSheet` có nội dung, thực hiện kéo cử chỉ Back từ cạnh màn hình đến `progress ~ 0.5` rồi kéo ngược ra mép để **hủy** (`CancellationException`), kiểm tra biến dạng UI và nút `ArrowBack`.
  4. Thực hiện lại Predictive Back và thả tay để **hoàn tất** thoát `LyricsSheet`.
- **Kết quả kỳ vọng:**
  - Ở `showSyncedLyrics == null`, `LyricsFloatingToolbar` vẫn hiển thị đầy đủ nút `ArrowBack` ở bên trái và `MoreVert` ở bên phải (chỉ ẩn cặp toggle `Synced`/`Plain` ở giữa bằng `Spacer(Modifier.weight(1f))`), người dùng không bao giờ bị kẹt trong màn hình trống/đang tải.
  - Khi kéo Predictive Back: toàn bộ `Scaffold` của `LyricsSheet` thu nhỏ dần (`scale = 1f -> 0.92f`), trượt xuống (`0f -> 8%` chiều cao), mờ xuống (`1f -> 0.72f`) và nút `ArrowBack` thu nhỏ theo (`1f -> 0.7f`) hoàn toàn ở draw-phase.
  - Khi hủy giữa chừng: `progressAnim` trả mượt về `0f` trong `350ms`, không trắng màn hình và không thoát nhầm `LyricsSheet`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay trạng thái loading/empty với nút Back/More và cảnh hủy Predictive Back; lưu clip `TC-PLY-029.mp4`.
  - **Đo đạc / Công cụ:** Ghi `DebugPerformanceReport_TC-PLY-029.json` nếu có giật khi `progressAnim` hồi phục.

### TC-PLY-030: Xung đột cuộn tay vs Auto-scroll, SeekBar preview & Vuốt ngang đổi bài trên LyricsSheet
- **Màn hình / Tính năng:** Cử chỉ đa hướng trên `LyricsSheet` (`SyncedLyricsList`, `LyricsPlaybackSeekBar`, `detectDragGestures`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/LyricsSheet.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang phát bài hát dài có >= 40 dòng synced lyrics, hiển thị `LyricsSheet` ở chế độ `Synced`.
- **Các bước thực hiện:**
  1. Trong khi nhạc đang phát, vuốt cuộn danh sách `SyncedLyricsList` lên/xuống xem đoạn khác và giữ/cuộn nhẹ trong lúc chuyển sang câu hát mới (`isUserDragging`).
  2. Kéo con trỏ `LyricsPlaybackSeekBar` (`previewSeekPositionMs != null`) qua lại nhanh qua nhiều đoạn lời bài hát rồi thả tay.
  3. Vuốt ngang sang trái trên vùng nội dung `LyricsSheet` nhưng dừng dưới ngưỡng `swipeThreshold = 100.dp` và kích hoạt ngắt gesture (`onDragCancel`) hoặc kéo ngược về giữa.
  4. Vuốt ngang dứt khoát vượt quá `100.dp` sang trái (`onNext`) và sang phải (`onPrev`).
- **Kết quả kỳ vọng:**
  - Bước 1: Khi `isUserDragging == true`, `LaunchedEffect` tạm dừng `animateToSnapIndex`, không kéo giật màn hình khỏi tay người dùng.
  - Bước 2: Trong khi kéo SeekBar (`isPreviewSeeking == true`), danh sách lyric nhảy theo vị trí preview nhanh (`scrollToItem` nếu cách `> 2` dòng, `tween(110ms)` nếu `<= 2` dòng) và không bật/tắt giật cục.
  - Bước 3: Overlay mũi tên `SkipNext`/`SkipPrevious` trượt vào theo `swipeProgress`; khi hủy (`onDragCancel`) hoặc dưới ngưỡng `100.dp`, `swipeProgress` trả về `0f` trong `200ms` và **không** nhảy bài, **không** bị kẹt `isSwipeActive = true`.
  - Bước 4: Vượt `100.dp` rung haptic và chuyển đúng bài tiếp theo/trước đó.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay 4 thao tác cuộn tay, seek preview và vuốt ngang hủy/chốt; lưu clip `TC-PLY-030.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `dragOffset` và overlay biến mất hoàn toàn sau `onDragCancel`.

---

## Nhóm 4 — QueueBottomSheet, Drag-Reorder, Swipe-Dismiss, Clear/Save Playlist & Sleep Timer

### TC-PLY-031: QueueBottomSheet — Kéo sắp xếp lại bài hát (ReorderableItem) và morph hình dạng bài đang phát
- **Màn hình / Tính năng:** Danh sách hàng chờ & Sắp xếp lại (`QueueBottomSheet`, `QueuePlaylistSongItem`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/QueueBottomSheet.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Hàng chờ có >= 8 bài hát, bài đang phát nằm ở vị trí đầu hoặc giữa (với `showQueueHistory = true` và `false` trong Settings → Playback).
- **Các bước thực hiện:**
  1. Từ `FullPlayerContent`, bấm nút Queue (`R.drawable.rounded_queue_music_24`) để mở `QueueBottomSheet`.
  2. Quan sát bài đang phát (`isCurrentSong == true`): kiểm tra hình dạng Pill (`60.dp`), icon sóng nhạc `PlayingEqIcon`, nút More (`tertiaryContainer`) và xem biểu tượng kéo `DragIndicator` (`isDragHandleVisible == canReorder`).
  3. Nhấn giữ `DragIndicator` (`draggableHandle`) của bài hát phía dưới bài đang phát (`index > currentSongDisplayIndex`) và kéo lên/xuống đổi chỗ qua 3 vị trí, rồi thả tay.
  4. Chạm trực tiếp vào một bài khác trong danh sách hàng chờ (`onPlaySong`), và kiểm tra nút `MoreVert` trên item (`onSongInfoClick`).
- **Kết quả kỳ vọng:**
  - Chỉ các bài phía sau bài đang phát (`index > currentSongDisplayIndex`) mới có tay cầm `DragIndicator` và cho phép kéo sắp xếp; bài đang phát và các bài lịch sử phía trên không có `DragIndicator`.
  - Khi kéo, item phóng nhẹ `scale = 1.015f` kèm haptic `GESTURE_START` / `GESTURE_END`; khi thả tay, thứ tự trong `reorderPreviewOrder` khớp với thứ tự mới từ `onReorderQueue` mà **không** bị giật nháy về vị trí cũ (`pendingReorderGraceUpdates`).
  - Chạm vào bài khác phát ngay bài đó, đồng thời bài cũ morph bo góc từ `60.dp` về `22.dp` và bài mới morph từ `22.dp` thành `60.dp` bằng `fastSpatialSpec()`.
  - Bấm `MoreVert` trên dòng bài hát mở đúng `SongInfoBottomSheet` ngay phía trên `QueueBottomSheet`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay thao tác mở Queue, kéo sắp xếp 2 lần và chạm đổi bài; lưu clip `TC-PLY-031.mp4`.
  - **Đo đạc / Công cụ:** Đối chiếu thứ tự phát thực tế khi bấm `SkipNext` sau khi reorder.

### TC-PLY-032: Vuốt sang trái xóa bài khỏi Queue (QueueItemDismissGestureHandler) & hoàn tác bằng QueueUndoBar
- **Màn hình / Tính năng:** Vuốt xóa & Hoàn tác hàng chờ (`QueueItemDismissGestureHandler`, `QueueBottomSheet`, `QueueUndoBarState`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/scoped/QueueItemDismissGestureHandler.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/QueueBottomSheet.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - `QueueBottomSheet` đang mở với >= 5 bài hát tiếp theo (`index > currentSongDisplayIndex`).
- **Các bước thực hiện:**
  1. Thử vuốt sang phải (từ trái sang phải) trên một bài hát kế tiếp trong Queue.
  2. Vuốt sang trái nhẹ `< 60.dp` (vùng `TENSION`, tối đa dịch `20.dp`) rồi thả tay.
  3. Vuốt sang trái vượt `60.dp` (`SNAPPING` → `FREE_DRAG`), vượt 40% chiều rộng item (`isInDismissZone = true`, nền `errorContainer` + icon `rounded_close_24` phóng `1.08f`), rồi kéo ngược lại dưới 40% và thả tay.
  4. Vuốt sang trái dứt khoát vượt 40% chiều rộng item và thả tay để xóa bài.
  5. Khi `QueueUndoBar` hiện lên với tên bài hát vừa xóa, bấm nút `Undo` (`R.string.common_undo`).
- **Kết quả kỳ vọng:**
  - Bước 1: Vuốt sang phải bị bỏ qua (`accumulatedDragX` giữ ở `0f`), không di chuyển item.
  - Bước 2 & 3: Thả tay trước ngưỡng 40% thì item đàn hồi mượt về `0f`, không xóa bài.
  - Bước 4: Item trượt hết sang trái (`180ms`), bài bị xóa khỏi queue, `QueueUndoBar` hiện phía trên `QueueControlsToolbar` (`navigationBarHeight + 96.dp`) không che mất nút điều khiển.
  - Bước 5: Bấm `Undo` khôi phục bài hát trở lại đúng vị trí cũ trong hàng chờ và ẩn `QueueUndoBar`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay tất cả 5 bước và kiểm tra vị trí `QueueUndoBar`; lưu clip `TC-PLY-032.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra hàng chờ sau Undo không bị trùng hoặc sai `currentMediaItemIndex`.

### TC-PLY-033: Menu FAB MoreHoriz trên QueueBottomSheet — Locate Current Song, ClearQueue & SaveQueueAsPlaylistSheet
- **Màn hình / Tính năng:** Thanh công cụ nổi & Lưu/Xóa hàng chờ (`QueueBottomSheet`, `SaveQueueAsPlaylistSheet`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/QueueBottomSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerOverlaysLayer.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - `QueueBottomSheet` đang mở với >= 30 bài hát (`showQueueHistory = true`), đang phát bài ở giữa danh sách.
- **Các bước thực hiện:**
  1. Cuộn `LazyColumn` xuống cuối danh sách để bài đang phát khuất khỏi màn hình; bấm nút `MoreHoriz` FAB ở góc dưới phải → chọn `Locate current song` (hoặc chạm vào tiêu đề `QueueHeader`).
  2. Bấm `MoreHoriz` FAB → chọn `Save as playlist` để mở `SaveQueueAsPlaylistSheet`.
  3. Trong `SaveQueueAsPlaylistSheet`: kiểm tra tên mặc định và focus tự động (`FocusRequester`), thử tìm kiếm bài hát trong `searchQuery`, bấm nút `Deselect all` → `Select all` trên TopAppBar (quan sát nút bottom `Save` đổi trạng thái enabled/disabled), bỏ tick 1 bài rồi bấm `Save`.
  4. Mở lại menu `MoreHoriz` FAB → chọn `Clear queue`, kiểm tra dialog xác nhận (bấm `Cancel` trước, sau đó mở lại bấm `Clear`).
  5. Thử nhấn nút `Back` hệ thống khi menu FAB đang mở (`isFabExpanded == true`).
- **Kết quả kỳ vọng:**
  - Bước 1: Danh sách cuộn chính xác tới `currentSongDisplayIndex` (`animateScrollToItem` nếu `<= 20` item, `scrollToItem` nếu `> 20` item).
  - Bước 3: `Deselect all` vô hiệu hóa nút `Save`; chọn ít nhất 1 bài và bấm `Save` tạo playlist mới trong Library với đúng tên và các bài hát đã chọn theo đúng thứ tự queue (`isQueueGenerated = true`).
  - Bước 4: `Clear` giữ lại bài đang phát (`clearQueueExceptCurrent()`) và xóa các bài còn lại khỏi queue.
  - Bước 5: Nhấn Back chỉ đóng menu FAB (`isFabExpanded = false`), không đóng nhầm `QueueBottomSheet`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay Locate, SaveQueueAsPlaylistSheet và ClearQueue; lưu clip `TC-PLY-033.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra playlist vừa tạo trong Library → tab `PLAYLISTS` chứa đúng số bài đã chọn.

### TC-PLY-034: TimerOptionsBottomSheet — Predefined Timer, Custom TimePicker, End of Track & Play Count
- **Màn hình / Tính năng:** Hẹn giờ tắt nhạc (`TimerOptionsBottomSheet`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/TimerOptionsBottomSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/QueueBottomSheet.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đang phát nhạc, `QueueBottomSheet` đang mở (thử trên cả Phone và Tablet `SIDE_DOCKED` với `isContainedInCard = true`).
- **Các bước thực hiện:**
  1. Bấm biểu tượng `Icons.Rounded.Timer` trên `QueueControlsToolbar` để mở `TimerOptionsBottomSheet`.
  2. Kéo slider thời gian định sẵn (`predefinedTimes`: `0, 5, 10, 15, 20, 30, 45, 60` phút) sang mức `15` phút và thả tay (`onValueChangeFinished`). Kiểm tra icon Timer trên `QueueControlsToolbar` sáng màu `primary`.
  3. Mở lại `TimerOptionsBottomSheet`, kéo slider `Play count` (`1..10` bài) sang `3` bài: quan sát slider phút và switch End of Track chuyển trạng thái tương hỗ, rồi bấm nút `Cancel timer`.
  4. Mở lại, bật `Switch` **End of current track** (`isSwitchEnabled = true`): quan sát hộp đổi màu nền sang `tertiary` và bo góc morph từ `50.dp` về `18.dp`.
  5. Mở lại, bấm nút `Custom time`, chọn `00:01` (hoặc giờ/phút bất kỳ) trên `TimePicker` và bấm `OK`.
- **Kết quả kỳ vọng:**
  - Chọn `15` phút kích hoạt đếm ngược hẹn giờ; chọn `0` (Off) khi đang chạy sẽ hủy hẹn giờ (`onCancelTimer()`).
  - Chọn `Play count = 3` tự động hủy timer thời gian/End-of-track và bật đếm số bài (`onPlayCounter(3)`); nút `Cancel timer` hủy sạch cả timer lẫn play count.
  - Bật `End of current track` morph góc bo mượt `50.dp -> 18.dp`; khi bài hiện tại kết thúc sẽ dừng phát thay vì chuyển sang bài kế tiếp.
  - `Custom time` với `totalMinutes > 0` đặt hẹn giờ đúng tổng số phút và đóng sheet; khi `totalMinutes == 0` không kích hoạt hẹn giờ.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cả 4 chế độ hẹn giờ và trên Tablet `SIDE_DOCKED` (`PlayerCardOverlayDialog`); lưu clip `TC-PLY-034.mp4`.
  - **Đo đạc / Công cụ:** Theo dõi `activeTimerValueDisplay` trên `QueueControlsToolbar`.

### TC-PLY-035: Hiệu năng cuộn & kéo sắp xếp trên QueueBottomSheet với danh sách lớn (1.000+ bài)
- **Màn hình / Tính năng:** Hiệu năng danh sách hàng chờ lớn (`QueueBottomSheet`, `CommittedKeyTracker`, `ReorderableItem`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/QueueBottomSheet.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build variant **`benchmark` hoặc `release`**.
  - Hàng chờ chứa >= 1.000 bài hát (kể cả có bài trùng ID xuất hiện nhiều lần trong queue).
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Mở `QueueBottomSheet`, thực hiện fling cuộn nhanh lên/xuống xuyên suốt danh sách, sau đó bấm `Locate current song`.
  3. Nhấn giữ `DragIndicator` kéo đổi chỗ một bài hát qua vùng cuộn của danh sách (`auto-scroll` khi kéo lên/xuống mép).
  4. Thu `gfxinfo framestats` và trace Perfetto.
- **Kết quả kỳ vọng:**
  - Mở `QueueBottomSheet` không bị khựng khởi tạo nhờ cơ chế pre-warm (`isQueuePrewarmedAfterSettle` sau `150L` ms khi player đã dừng mở) và scoped `queueFlow` chỉ trong host Queue.
  - Cuộn nhanh đạt FPS `>= 58 fps` (60Hz) / `>= 112 fps` (120Hz), P95 frame time `<= 16.6 ms` (60Hz) / `<= 8.3 ms` (120Hz), `Janky frames < 2%`.
  - `CommittedKeyTracker` cấp key duy nhất ổn định cho các bài trùng ID, không phát sinh crash `IllegalArgumentException: Key was already used` và không nhảy vị trí sau khi thả tay reorder.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering", quay quá trình mở Queue 1.000+ bài, fling cuộn và kéo reorder; lưu clip `TC-PLY-035.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-PLY-035_gfxinfo.txt`, `TC-PLY-035.perfetto-trace`.

### TC-PLY-036: Xung đột NestedScrollConnection, kéo reorder sát bài đang phát & Predictive Back trên QueueBottomSheet
- **Màn hình / Tính năng:** Cử chỉ lồng nhau & Back dự đoán trên Queue (`QueueBottomSheet.listDragConnection`, `UnifiedPlayerSheetV2` `PredictiveBackHandler`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/QueueBottomSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetV2.kt` (Route: `Modal / Overlay Host`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - `QueueBottomSheet` đang mở với >= 20 bài hát (`showQueueHistory = true`), bài đang phát ở `index = 5`.
  - Thiết bị Android 14+ bật Gesture Navigation.
- **Các bước thực hiện:**
  1. Cuộn danh sách xuống giữa (`firstVisibleItemIndex > 0`), sau đó vuốt xuống để cuộn ngược lên đầu danh sách — rồi giữ tiếp lực vuốt xuống khi đã chạm đỉnh (`canDragSheetFromList == true`).
  2. Từ đỉnh danh sách (`firstVisibleItemIndex == 0`), kéo nhẹ `LazyColumn` xuống khoảng 25% để bắt đầu kéo sheet đóng (`draggingSheetFromList = true`), **không thả tay** mà đẩy ngược lên trên vượt lại vị trí đỉnh (`queueSheetOffset <= 0.5f`) và tiếp tục đẩy lên để cuộn list.
  3. Kéo bài hát từ `index = 8` lên sát biên trên của `index = 5` (bài đang phát, `canReorder == false`) và thả tay.
  4. Kích hoạt Predictive Back từ cạnh màn hình khi `QueueBottomSheet` đang mở: kéo đến `progress = 0.5` (quan sát sheet thu nhỏ `1f - 0.1f*p`, bo góc `28.dp -> 48.dp`, `translationY` xuống), rồi hủy cử chỉ.
- **Kết quả kỳ vọng:**
  - Bước 1–2: Đang ở giữa danh sách thì vuốt xuống chỉ cuộn list chứ không đóng nhầm sheet; khi đã kéo sheet xuống rồi đẩy ngược lên đỉnh (`<= 0.5f`), `finalizeListDrag()` trả quyền điều khiển lại cho `LazyColumn` mượt mà để cuộn tiếp danh sách mà không bị kẹt offset.
  - Bước 3: Không thể kéo bài hát lên đè hoặc thay đổi vị trí lên trước bài đang phát / lịch sử; bài hát dừng hợp lệ tại `index = 6` (ngay sau bài đang phát) hoặc hoàn tác về vị trí cũ nếu không hợp lệ.
  - Bước 4: Hủy Predictive Back đưa `queuePredictiveBackProgress` mượt về `0f`, không đóng `QueueBottomSheet` và không kích hoạt nhầm Back của `FullPlayerContent` phía dưới.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cả 4 kịch bản xung đột cuộn, reorder sát active item và hủy Predictive Back; lưu clip `TC-PLY-036.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra bằng `Layout Inspector` xác nhận `queueSheetOffset == 0f` và `queuePredictiveBackProgress == 0f` sau khi hủy.

---

## Nhóm 5 — ExternalPlayerActivity & ExternalPlayerOverlay

### TC-PLY-037: Mở file âm thanh từ bên ngoài qua ACTION_VIEW và ACTION_SEND
- **Màn hình / Tính năng:** Trình phát tệp ngoài (`ExternalPlayerActivity`, `ExternalPlayerOverlay`) — `app/src/main/java/com/theveloper/pixelplay/ExternalPlayerActivity.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/external/ExternalPlayerOverlay.kt` (Route: `Activity / External Intent`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Ứng dụng có quyền đọc media/URI được cấp tạm qua intent.
  - Chuẩn bị 1 file âm thanh (`.mp3` hoặc `.flac`) trong ứng dụng Files/Telegram/Zalo/Email bên ngoài PixelPlayer.
- **Các bước thực hiện:**
  1. Từ trình quản lý file bên ngoài, chạm vào file âm thanh và chọn mở bằng **PixelPlayer** (`Intent.ACTION_VIEW` với `content://...` URI).
  2. Kiểm tra `ExternalPlayerActivity` mở overlay dạng bottom card nổi trên nền scrim mờ (`backgroundScrim`), hiển thị ảnh bìa `96.dp`, tiêu đề, nghệ sĩ, album, `ExternalPlayerProgressSection` và `AnimatedPlaybackControls`.
  3. Đóng overlay, vào trình quản lý file/app khác chọn **Chia sẻ (Share)** file âm thanh tới PixelPlayer (`Intent.ACTION_SEND`, `type = "audio/*"`, `EXTRA_STREAM` hoặc `clipData`).
- **Kết quả kỳ vọng:**
  - Cả `ACTION_VIEW` và `ACTION_SEND` (`audio/*`) đều giải quyết đúng URI (`resolveStreamUri`), lưu persistable URI permission nếu intent có flag tương ứng, khởi chạy phát nhạc ngay lập tức và xóa payload intent sau khi xử lý (`clearExternalIntentPayload`).
  - Trong lúc đang tải metadata ban đầu (`currentSong == null`), `ExternalPlayerOverlay` hiển thị `CircularProgressIndicator`, sau đó hiện đầy đủ thông tin bài hát và khớp Dark/Light theme theo `themePreferencesRepository.appThemeModeFlow`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh mở file từ ứng dụng Files bằng `ACTION_VIEW` và chia sẻ bằng `ACTION_SEND`; lưu clip `TC-PLY-037.mp4`.
  - **Đo đạc / Công cụ:** Có thể kích hoạt bằng `adb shell am start -a android.intent.action.VIEW -d <content_uri> -t audio/* com.theveloper.pixelplay/.ExternalPlayerActivity`.

### TC-PLY-038: Điều khiển phát/tạm dừng, tua tiến độ và "Mở trong trình phát đầy đủ" (ACTION_SHOW_PLAYER)
- **Màn hình / Tính năng:** Tương tác trong External Player (`ExternalPlayerOverlay`, `ExternalPlayerActivity.openFullPlayer`) — `app/src/main/java/com/theveloper/pixelplay/ExternalPlayerActivity.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/external/ExternalPlayerOverlay.kt` (Route: `Activity / External Intent` → `MainActivity` `ACTION_SHOW_PLAYER`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - `ExternalPlayerOverlay` đang mở và phát một file âm thanh từ bên ngoài.
- **Các bước thực hiện:**
  1. Bấm nút Play/Pause giữa trong `AnimatedPlaybackControls` để tạm dừng và phát lại.
  2. Kéo `WavySliderExpressive` trong `ExternalPlayerProgressSection` đến mốc ~60% rồi thả tay (`onValueCommit`).
  3. Bấm nút `FilledTonalButton` **"Open in full player"** (`R.string.external_action_open_full_player`).
- **Kết quả kỳ vọng:**
  - Nút Play/Pause morph góc bo và icon tương ứng, dừng/tiếp tục âm thanh tức thì.
  - Kéo thanh tiến độ hiển thị thumb vạch dọc, mốc thời gian cập nhật mượt mà và audio tua đúng tới ~60% khi thả tay.
  - Bấm "Open in full player" gửi Intent chứa extra `ACTION_SHOW_PLAYER = true` mở `MainActivity` trực tiếp ở `FullPlayerContent` (`EXPANDED`), đóng `ExternalPlayerActivity` (`finish()`), nhạc tiếp tục phát liền mạch từ vị trí hiện tại mà không phát lại từ đầu.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay thao tác pause/seek trên ExternalPlayerOverlay rồi bấm "Open in full player"; lưu clip `TC-PLY-038.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra thanh tiến độ trong `FullPlayerContent` tiếp nối đúng mốc thời gian từ `ExternalPlayerOverlay`.

### TC-PLY-039: Hiệu năng mở ExternalPlayerOverlay và độ mượt WavySliderExpressive với file FLAC hi-res ngoài app
- **Màn hình / Tính năng:** Hiệu năng `ExternalPlayerActivity` & `ExternalPlayerOverlay` — `app/src/main/java/com/theveloper/pixelplay/ExternalPlayerActivity.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/external/ExternalPlayerOverlay.kt` (Route: `Activity / External Intent`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Build variant **`benchmark` hoặc `release`**.
  - PixelPlayer đang ở trạng thái cold (chưa chạy nền) hoặc warm; mở file FLAC 24-bit/96kHz+ có ảnh bìa lớn từ app Files.
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Kích hoạt mở file FLAC ngoài app vào `ExternalPlayerActivity`.
  3. Chờ overlay hiện đủ metadata và sóng `WavySliderExpressive` chạy 5 giây, đồng thời kéo tua và bấm Play/Pause 3 lần.
  4. Thu `gfxinfo framestats`.
- **Kết quả kỳ vọng:**
  - Animation trượt vào (`slideInVertically + fadeIn`) và sóng `WavySliderExpressive` đạt FPS `>= 58 fps` (60Hz) / `>= 114 fps` (120Hz), `Janky frames < 2%`.
  - Thời gian từ khi chạm mở file đến khi `ExternalPlayerOverlay` hiển thị xong thông tin bài hát và bắt đầu phát tiếng `<= 600 ms` (warm) / `<= 1200 ms` (cold).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering", quay từ lúc chạm file ngoài app tới khi chạy sóng 5 giây; lưu clip `TC-PLY-039.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-PLY-039_gfxinfo.txt`, `TC-PLY-039.perfetto-trace`.

### TC-PLY-040: ExternalPlayerActivity nhận onNewIntent liên tiếp, URI lỗi và Back/Scrim dismiss
- **Màn hình / Tính năng:** Tình huống biên vòng đời `ExternalPlayerActivity` & `ExternalPlayerOverlay` — `app/src/main/java/com/theveloper/pixelplay/ExternalPlayerActivity.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/external/ExternalPlayerOverlay.kt` (Route: `Activity / External Intent`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang mở `ExternalPlayerOverlay` phát file A.
- **Các bước thực hiện:**
  1. Khi `ExternalPlayerOverlay` đang hiển thị (chưa đóng), quay ra mở tiếp file âm thanh B từ app Files (`onNewIntent` trên `ExternalPlayerActivity`).
  2. Thử gửi Intent `ACTION_VIEW` với URI không tồn tại hoặc file âm thanh bị hỏng.
  3. Mở file hợp lệ, sau đó nhấn nút `Back` hệ thống (`BackHandler`) hoặc chạm vào vùng nền tối phía trên card (`backgroundScrim`).
  4. Kiểm tra trường hợp `currentSong` trở thành `null` sau khi đã từng khác `null` (`!awaitingSong`).
- **Kết quả kỳ vọng:**
  - Bước 1: `onNewIntent` cập nhật phát ngay file B và đổi ảnh bìa/tên bài hát trên `ExternalPlayerOverlay`, không chồng 2 `ExternalPlayerActivity` lên nhau và không phát lại file A khi xoay màn hình (vì đã `clearExternalIntentPayload`).
  - Bước 2: App không crash (`SecurityException` / `IOException`), xử lý an toàn và cho phép đóng overlay.
  - Bước 3–4: Nhấn Back, chạm scrim hoặc khi `currentSong` bị clear sau khi phát đều gọi `onDismiss()` kết thúc `ExternalPlayerActivity` sạch sẽ, trả người dùng về đúng app Files trước đó mà không bị đen màn hình.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh mở file A → mở đè file B → chạm scrim đóng về app Files; lưu clip `TC-PLY-040.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra logcat không có `UnhandledException` và `adb shell dumpsys activity activities` xác nhận không có activity leak.

---

## Nhóm 6 — Báo thức SleepTimerReceiver / SleepTimerCoordinator & Thông tin Codec

### TC-PLY-041: SleepTimerReceiver & SleepTimerCoordinator kích hoạt qua AlarmManager khi tắt màn hình / nền (SCHEDULE_EXACT_ALARM granted vs denied)
- **Màn hình / Tính năng:** Báo thức hẹn giờ tắt nhạc ở nền (`SleepTimerReceiver`, `SleepTimerCoordinator`, `SleepTimerStateHolder`, `MusicService`) — `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/theveloper/pixelplay/data/service/SleepTimerReceiver.kt`, `app/src/main/java/com/theveloper/pixelplay/data/service/SleepTimerCoordinator.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/SleepTimerStateHolder.kt`, `app/src/main/java/com/theveloper/pixelplay/data/service/MusicService.kt` (Route: `BroadcastReceiver / AlarmManager`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị Android 12+ (API >= 31) chạy thực tế để kiểm tra nhánh `alarmManager.canScheduleExactAlarms()`.
  - Kịch bản A: Cấp quyền **Alarms & reminders** (`SCHEDULE_EXACT_ALARM` granted).
  - Kịch bản B: Thu hồi quyền **Alarms & reminders** trong System Settings → Apps → PixelPlayer (`canScheduleExactAlarms() == false`) hoặc giả lập `SecurityException`.
  - Đang phát nhạc qua `MusicService` (`SleepTimerCoordinator.isServiceActive() == true`).
- **Các bước thực hiện:**
  1. Ở Kịch bản A (`SCHEDULE_EXACT_ALARM` granted): mở `QueueBottomSheet` → `TimerOptionsBottomSheet`, đặt hẹn giờ `Custom time` = `00:01` (1 phút).
  2. Nhấn nút Home đưa app xuống nền và khóa tắt màn hình thiết bị (`Doze` / idle nhẹ), chờ đủ 60 giây.
  3. Mở lại màn hình, kiểm tra trạng thái phát nhạc và mở lại `QueueBottomSheet` → `TimerOptionsBottomSheet`.
  4. Chuyển sang Kịch bản B (từ chối quyền `SCHEDULE_EXACT_ALARM`): đặt lại hẹn giờ `00:01`, đưa app xuống nền và tắt màn hình, theo dõi `adb shell dumpsys alarm` và logcat của `SleepTimerReceiver` / `SleepTimerCoordinator` khi báo thức nổ (kèm trường hợp mở app dừng `MusicService` trước khi báo thức nổ để kiểm tra nhánh `serviceHandler == null`).
- **Kết quả kỳ vọng:**
  - Kịch bản A: `SleepTimerStateHolder.setSleepTimer` dùng `alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ...)`; đúng ~60 giây sau dù màn hình tắt và app ở nền, `SleepTimerReceiver.onReceive` nhận broadcast và gọi `SleepTimerCoordinator.onTimerExpired(context)` in-process (không gọi `startForegroundService()` gây crash Android 12+), tạm dừng `MusicService` và xóa sạch `activeTimerValueDisplay`.
  - Kịch bản B: Khi `canScheduleExactAlarms() == false`, app **không** crash `SecurityException` mà fallback sang `alarmManager.setAndAllowWhileIdle(...)` (hoặc `alarmManager.set(...)` trong khối `catch (SecurityException)`), vẫn dừng phát nhạc và dọn state khi báo thức kích hoạt.
  - Nếu `MusicService` đã dừng trước khi báo thức nổ (`serviceHandler == null`), `SleepTimerCoordinator.onTimerExpired` trả về `false`, hủy pending alarms và chỉ chạy `stateCleanup` dọn state cũ sạch sẽ.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay bước đặt hẹn giờ 1 phút, bấm Home khóa màn hình (hoặc quay đồng hồ đếm đến khi âm thanh dừng hẳn) và kiểm tra UI khi mở lại; lưu clip `TC-PLY-041.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb shell dumpsys alarm | findstr pixelplay` để xác minh chế độ `RTC_WAKEUP` (`EXACT` vs `INEXACT`) và `adb logcat -s SleepTimerReceiver SleepTimerCoordinator MusicService`.

### TC-PLY-042: Bật/tắt tùy chọn Show player file info (showPlayerFileInfo) hiển thị chip Codec / Sample Rate / Bitrate trên FullPlayerContent
- **Màn hình / Tính năng:** Tùy chọn hiển thị thông tin tệp âm thanh (`SettingsCategoryScreen`, `FullPlayerContent.showPlayerFileInfo`, `PlayerProgressBarSection.formatAudioMetaLabel`) — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt` (Route: `Screen.SettingsCategory` (`APPEARANCE`) → `Modal / Overlay Host`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Có ít nhất 2 bài hát với thông số âm thanh khác nhau rõ rệt (ví dụ: 1 file FLAC `44.1 kHz` / `96.0 kHz` và 1 file MP3 `320 kbps` hoặc Opus).
  - Công tắc `settings_show_player_file_info_title` mặc định là **Bật** (`showPlayerFileInfoFlow` trả `true` khi chưa lưu giá trị). Trước khi bắt đầu, vào **Settings → Appearance → Now Playing** và chuyển sang **Tắt** (`showPlayerFileInfo == false`).
- **Các bước thực hiện:**
  1. Phát bài FLAC, mở `FullPlayerContent` và quan sát khu vực nhãn thời gian phía dưới `WavySliderExpressive` (`EfficientTimeLabels`).
  2. Thu gọn player, vào **Settings → Appearance → Now Playing** (`SettingsCategoryScreen.kt`), bật công tắc `SwitchSettingItem` **"Show player file info"** (tiếng Việt: **"Hiện thông số tệp âm thanh"**, `R.string.settings_show_player_file_info_title`).
  3. Quay lại `FullPlayerContent`, kiểm tra chip thông tin codec/sample-rate/bitrate ở giữa hai nhãn thời gian, sau đó bấm `SkipNext` sang bài MP3 `320 kbps`.
  4. Quay lại **Settings → Appearance → Now Playing**, tắt lại công tắc và kiểm tra lại `FullPlayerContent`.
- **Kết quả kỳ vọng:**
  - Khi `showPlayerFileInfo == false`: `audioMetaLabel` trả `null`, chỉ hiển thị thời gian hiện tại và tổng thời lượng hai đầu, không hiện chip định dạng.
  - Khi `showPlayerFileInfo == true`: `PlayerProgressBarSection` hiển thị chip thông tin được định dạng bởi `formatAudioMetaLabel` (ví dụ `44.1 kHz • 950 kbps • FLAC` hoặc `44.1 kHz • 320 kbps • MP3`) nằm gọn giữa hai mốc thời gian mà không che chữ khi đổi bài.
  - Tắt công tắc trong `SettingsCategoryScreen` ẩn ngay `displayAudioMetaLabel` trên `FullPlayerContent` và lưu trạng thái vào DataStore bền vững qua lần khởi động lại app.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay trước khi bật → bật toggle ở Settings → mở `FullPlayerContent` đổi qua bài FLAC/MP3 → tắt toggle; lưu clip `TC-PLY-042.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra bằng `Layout Inspector` xác nhận chip trong `EfficientTimeLabels` hiển thị đúng chuỗi từ `formatAudioMetaLabel` và không bị cắt chữ.
