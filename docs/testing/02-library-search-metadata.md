# Bộ Test Case Kiểm Thử — Thư Viện, Tìm Kiếm & Metadata (M2)

> **Phạm vi tài liệu:** Bao phủ toàn bộ luồng Thư viện (`LibraryScreen.kt` với 6 `LibraryTabId`, `TAB_ROW` / `COMPACT_PILL`, `ReorderTabsSheet.kt`, `LibrarySortBottomSheet.kt`, `ExpressiveScrollBar.kt`, `PullToRefreshBox`, M3U Import via `M3uManager.kt`), Multi-Selection Sheets (`MultiSelectionBottomSheet.kt` + `ZipShareHelper.kt`, `AlbumMultiSelectionOptionSheet.kt`, `PlaylistMultiSelectionBottomSheet.kt`, `GenreMultiSelectionOptionSheet.kt`), các màn hình chi tiết (`AlbumDetailScreen.kt` + `SharedHeroTransitions.kt`, `ArtistDetailScreen.kt`, `GenreDetailScreen.kt` + `QuickFillScreen.kt`, `PlaylistDetailScreen.kt` + `EditTransitionScreen.kt`), tạo/sửa Playlist (`CreatePlaylistScreen.kt`, `PlaylistCreationDialogs.kt`, `PlaylistBottomSheet.kt`, `SongPickerBottomSheet.kt`), Tìm kiếm (`SearchScreen.kt` + `SearchStateHolder.kt` + Room FTS), Chi tiết bài hát (`SongInfoBottomSheet.kt`) và Chỉnh sửa Metadata (`EditSongSheet.kt`, `EditMultipleSongsSheet.kt`, `ImageCropView.kt`).
> **Lưu ý R1-Only & Truy vết mã nguồn:** Tài liệu này chỉ phục vụ thiết kế test case cho Phase R1 (không sửa mã nguồn, không chạy build/app trong đợt này). Mọi ký hiệu lớp/hàm/route/đường dẫn file đều tham chiếu trực tiếp từ mã nguồn thực tế trong repo. Các thành phần chưa nối vào UI tree hoặc đã bị comment out (`FolderExplorerScreen.kt`, `LibraryActionRow` `showStorageFilterButton = false`, `Row4Actions` "Send to Watch" trong `SongInfoBottomSheet.kt`, `SearchHistoryList` trong `SearchScreen.kt`) được ghi chú minh bạch đúng hiện trạng.

---

## Mục Lục Nhanh Theo Phân Nhóm

1. **Thư viện, Điều hướng Tab, Sắp xếp, Scrollbar, Thư mục & M3U Import:** `TC-LIB-001` .. `TC-LIB-009`
2. **Multi-Selection Sheets & ZIP Share:** `TC-LIB-010` .. `TC-LIB-014`
3. **Detail Screens (`AlbumDetail`, `ArtistDetail`, `GenreDetail` + `QuickFill`, `PlaylistDetail` + `EditTransition`):** `TC-LIB-015` .. `TC-LIB-024`
4. **Playlist Creation / Edit Modals & `SongPickerBottomSheet`:** `TC-LIB-025` .. `TC-LIB-028`
5. **`SearchScreen` (Room FTS, Filter, `GenreCategoriesGrid`, Multi-Select & IME):** `TC-LIB-029` .. `TC-LIB-033`
6. **`SongInfoBottomSheet` (Options / Info, Tone Picker / `WRITE_SETTINGS`, Watch UI Scope):** `TC-LIB-034` .. `TC-LIB-036`
7. **`EditSongSheet` & `EditMultipleSongsSheet` (`ImageCropView`, ReplayGain, MediaStore Consent):** `TC-LIB-037` .. `TC-LIB-041`

---

## 1. Thư viện, Điều hướng Tab, Sắp xếp, Scrollbar, Thư mục & M3U Import

### TC-LIB-001: Điều hướng 6 `LibraryTabId` ở hai chế độ `TAB_ROW` và `COMPACT_PILL`
- **Màn hình / Tính năng:** `LibraryScreen` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/data/model/LibraryTabId.kt`, `app/src/main/java/com/theveloper/pixelplay/data/preferences/LibraryNavigationMode.kt` (Route: `Screen.Library`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị cài bản `debug` hoặc `release`, thư viện có đủ dữ liệu mẫu: bài hát, album, nghệ sĩ, playlist, thư mục và ít nhất 1 bài được yêu thích.
  - `libraryNavigationMode` ban đầu là `LibraryNavigationMode.TAB_ROW`.
- **Các bước thực hiện:**
  1. Mở `Screen.Library` từ thanh điều hướng chính.
  2. Quan sát `PrimaryScrollableTabRow` ở phần đầu màn hình, chạm lần lượt từng tab theo `LibraryTabId`: `SONGS`, `ALBUMS`, `ARTISTS` (storageKey `"ARTIST"`), `PLAYLISTS`, `FOLDERS`, `LIKED` và vuốt ngang qua lại trên `HorizontalPager`.
  3. Mở `Settings` → chuyển cài đặt chế độ điều hướng thư viện sang `LibraryNavigationMode.COMPACT_PILL`, quay lại `Screen.Library`.
  4. Quan sát `LibraryNavigationPill` và `CompactLibraryPagerIndicator` ở header; chạm vào `LibraryNavigationPill` (hoặc mũi tên mở rộng) để mở `LibraryTabSwitcherSheet`.
  5. Chọn tab `ALBUMS` trong lưới `LazyVerticalGrid` của `LibraryTabSwitcherSheet`, sau đó thoát app và mở lại `Screen.Library`.
- **Kết quả kỳ vọng:**
  - Ở chế độ `TAB_ROW`: hiển thị đủ 6 tab chữ in hoa (`SONGS`, `ALBUMS`, `ARTIST`/`ARTISTS`, `PLAYLISTS`, `FOLDERS`, `LIKED`) kèm nút icon `Edit` ở cuối dải tab; chạm hoặc vuốt đổi đúng nội dung tab tương ứng.
  - Ở chế độ `COMPACT_PILL`: `PrimaryScrollableTabRow` biến mất, thay bằng `LibraryNavigationPill` (hiển thị icon + tên tab hiện tại) và `CompactLibraryPagerIndicator`; `HorizontalPager` hỗ trợ cuộn vòng lặp (`Int.MAX_VALUE` pages) qua `infinitePagerInitialPage`.
  - Chạm `LibraryNavigationPill` mở `LibraryTabSwitcherSheet` gồm 6 `LibraryTabGridItem` và nút `Reorder tabs`; chọn tab nào thì pill xoay icon và trượt chữ sang tab đó.
  - `playerViewModel.onLibraryTabSelected(settledTabIndex)` chỉ lưu DataStore sau khi pager ổn định (`settledTabIndex`), giữ đúng tab cuối cùng khi mở lại app.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay toàn bộ thao tác chuyển 6 tab ở cả `TAB_ROW` và `COMPACT_PILL` cùng `LibraryTabSwitcherSheet`, lưu clip `TC-LIB-001.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra DataStore / logcat `LibraryScreen.PageChangeTabLoad` trace section khi vuốt pager.

### TC-LIB-002: Kéo thả sắp xếp lại thứ tự tab và đặt lại mặc định trong `ReorderTabsSheet`
- **Màn hình / Tính năng:** `ReorderTabsSheet` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/ReorderTabsSheet.kt` (Modal gọi từ `LibraryScreen.kt` & `LibraryTabSwitcherSheet`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang ở `Screen.Library` (`TAB_ROW` hoặc `COMPACT_PILL`).
- **Các bước thực hiện:**
  1. Ở chế độ `TAB_ROW`, bấm nút `Edit` (`Icons.Default.Edit`) ở cuối `PrimaryScrollableTabRow` (hoặc bấm nút `Reorder tabs` trong `LibraryTabSwitcherSheet`) để mở `ReorderTabsSheet`.
  2. Giữ vào tay nắm kéo `Icons.Rounded.DragIndicator` (`.draggableHandle()`) của tab `LIKED` và kéo lên vị trí đầu tiên trên `LazyColumn`.
  3. Bấm nút `Done` (`MediumExtendedFloatingActionButton`) trên `FloatingToolBar`.
  4. Kiểm tra thứ tự tab mới trên `LibraryScreen`, sau đó tắt hẳn ứng dụng (`Force stop` / vuốt khỏi Recents) và mở lại.
  5. Mở lại `ReorderTabsSheet`, bấm nút Reset (`R.drawable.outline_restart_alt_24`) trên `FloatingToolBar`, xác nhận trên `AlertDialog`, rồi bấm `Done`.
- **Kết quả kỳ vọng:**
  - Khi kéo, phần tử đang kéo nổi lên (`shadowElevation = 4.dp`) và phát haptic `CLOCK_TICK` / `GESTURE_START` qua `performAppCompatHapticFeedback`.
  - Sau khi bấm `Done`, `playerViewModel.saveLibraryTabsOrder(newOrder)` lưu thứ tự mới vào DataStore (`decodeLibraryTabOrder`), `PrimaryScrollableTabRow` / `LibraryTabSwitcherSheet` cập nhật ngay tab `LIKED` ở vị trí đầu và duy trì sau khi khởi động lại app.
  - Bấm Reset mở `AlertDialog` xác nhận; chọn Reset gọi `playerViewModel.resetLibraryTabsOrder()`, khôi phục thứ tự mặc định `LibraryTabId.defaultOrder` (`SONGS`, `ALBUMS`, `ARTISTS`, `PLAYLISTS`, `FOLDERS`, `LIKED`).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh mở `ReorderTabsSheet`, kéo thả tab, bấm `Done`, kiểm tra sau relaunch và thực hiện Reset, lưu clip `TC-LIB-002.mp4`.
  - **Đo đạc / Công cụ:** Quan sát không có hiện tượng giật hoặc nhầm `key` trong `ReorderableItem`; kiểm tra Preferences DataStore `library_tabs_order` trước/sau reset.

### TC-LIB-003: Sắp xếp (`LibrarySortBottomSheet`), đảo chiều, chuyển View Mode và xác minh trạng thái `StorageFilter`
- **Màn hình / Tính năng:** `LibrarySortBottomSheet`, `LibraryActionRow`, `StorageFilter` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/LibrarySortBottomSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/subcomps/LibraryActionRow.kt`, `app/src/main/java/com/theveloper/pixelplay/data/model/SortOption.kt`, `app/src/main/java/com/theveloper/pixelplay/data/model/StorageFilter.kt` (Route: `Screen.Library`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thư viện có ít nhất 20 bài hát, 5 album, 5 nghệ sĩ, 3 playlist và 2 thư mục có bài hát.
- **Các bước thực hiện:**
  1. Tại tab `SONGS`, kiểm tra thanh `LibraryActionRow`: xác nhận nút Shuffle, nút View Mode (`ViewModule` / `ViewList`) và nút Sort (`Icons.AutoMirrored.Rounded.Sort`) hiển thị, đồng thời xác nhận nút `StorageFilter` trên `LibraryActionRow` đang ẩn (`showStorageFilterButton = false` trong `LibraryScreen.kt`).
  2. Bấm nút View Mode 1 chạm trên `LibraryActionRow` để chuyển tab `SONGS` giữa chế độ danh sách (`EnhancedSongListItem`) và `Album View` (`SongAlbumGridItem`).
  3. Bấm nút Sort để mở `LibrarySortBottomSheet`: chọn phương thức `Artist`, mở lại bấm `LibrarySheetSortDirectionCard` để đảo `Ascending` ↔ `Descending`, rồi thử chọn `Default Order` (`SongDefaultOrder`).
  4. Chuyển qua tab `ALBUMS`, mở `LibrarySortBottomSheet`, chuyển `ToggleSegmentButton` giữa `Grid` (`AlbumGridItemRedesigned`) và `List` (`AlbumListItem`), kiểm tra các tùy chọn sort (`Title`, `Artist`, `Release Year`, `Date Added`, `Song Count`).
  5. Chuyển qua tab `FOLDERS`, mở `LibrarySortBottomSheet`, bật/tắt `LibrarySheetToggleCard` ("Playlist View") và kiểm tra các tùy chọn sort (`Name`, `Song Count`, `Subfolder Count`).
- **Kết quả kỳ vọng:**
  - `LibrarySortBottomSheet` hiển thị đầy đủ `SortOption` hợp lệ cho từng `LibraryTabId`; khi chọn `Default Order` (`direction == null`), `LibrarySheetSortDirectionCard` hiển thị trạng thái không thể đảo chiều (`alpha = 0.72f`, không click được).
  - Đảo chiều trên `LibrarySheetSortDirectionCard` kích hoạt `onDirectionToggle`, xoay icon mũi tên `0f <-> 180f`, đổi màu container `primaryContainer <-> tertiaryContainer` và cập nhật ngay danh sách Paging (cuộn về đầu sau khi reload).
  - Chuyển đổi View Mode trên `SONGS` (`isSongsGridView`), `ALBUMS` (`isAlbumsListView`) và `FOLDERS` (`isFoldersPlaylistView`) phản hồi ngay và lưu bền vững.
  - Ghi nhận đúng theo mã nguồn: `StorageFilter` (`ALL`, `OFFLINE`, `ONLINE`) được sử dụng ở tầng repository/`LibraryStateHolder` và `SongPickerSelectionPane` (`OFFLINE`), còn nút chuyển `StorageFilter` trên `LibraryActionRow` hiện đang đặt `showStorageFilterButton = false` tại `LibraryScreen.kt`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay từng tab `SONGS`, `ALBUMS`, `FOLDERS` khi mở `LibrarySortBottomSheet`, đổi sort/hướng và chuyển view mode, lưu clip `TC-LIB-003.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra lại thứ tự thực tế của 10 item đầu tiên sau mỗi lần đổi `SortOption` và sau khi đóng/mở lại app.

### TC-LIB-004: Duyệt thư mục phân cấp, `Breadcrumbs`, nút `Locate`, `BackHandler` và nguồn lưu trữ trong `LibraryFoldersTab`
- **Màn hình / Tính năng:** `LibraryFoldersTab` & `Breadcrumbs` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/subcomps/LibraryActionRow.kt` (Route: `Screen.Library` tab `FOLDERS`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị có cấu trúc thư mục nhạc tối thiểu 3 cấp (ví dụ: `/Music/Rock/Live/`) và thiết bị đang phát một bài hát nằm trong một thư mục con khác với thư mục đang xem.
  - (Nếu kiểm tra SD Card: thiết bị có thẻ nhớ ngoài chứa file nhạc; nếu không, kiểm tra thông báo không khả dụng).
- **Các bước thực hiện:**
  1. Chuyển sang tab `FOLDERS` ở chế độ cây thư mục mặc định (`isFoldersPlaylistView == false`).
  2. Chạm lần lượt vào thư mục cha → thư mục con cấp 2 → thư mục con cấp 3; quan sát thanh `Breadcrumbs` trên `LibraryActionRow`.
  3. Chạm vào một phân đoạn thư mục cha trên `Breadcrumbs`, rồi thử bấm nút Back hệ thống (`BackHandler` với `canHandleFolderBack`) khi `folderBackGestureNavigationEnabled` bật.
  4. Khi đang phát một bài hát thuộc thư mục `/Music/Pop/` nhưng đang đứng ở root hoặc `/Music/Rock/`, quan sát và bấm nút `Locate` (`Icons.Rounded.MyLocation`) trên `LibraryActionRow`.
  5. Mở `LibrarySortBottomSheet` tại tab `FOLDERS`, kiểm tra mục `Source` (`FolderSource.INTERNAL` vs `FolderSource.SD_CARD`).
  6. Bật `Playlist View` và chạm vào một `FolderPlaylistItem`.
- **Kết quả kỳ vọng:**
  - `AnimatedContent` chuyển cấp thư mục trượt trái/phải theo đúng hướng `resolveFolderNavigationDirection` (`FOLDER_NAVIGATION_FORWARD` / `BACKWARD`); `Breadcrumbs` tự cuộn ngang tới phân đoạn cuối và highlight phân đoạn hiện tại.
  - Bấm phân đoạn trên `Breadcrumbs` hoặc Back hệ thống (khi `canHandleFolderBack == true`) quay đúng về thư mục cha hoặc root (`currentFolder == null`); tại root, icon nút Back chuyển thành `Icons.Rounded.Home` và ở trạng thái disabled.
  - Bấm `Locate` khi bài hát ở thư mục khác kích hoạt `onRequestCrossFolderLocate(currentSongParentPath)`, nhảy thẳng vào thư mục đích và tự cuộn (`animateScrollToItem`) tới bài đang phát.
  - Nếu không có thẻ SD (`!isSdCardAvailable`), nút `SD Card` mờ đi (`alpha = 0.5f`) và hiển thị dòng chú thích `library_storage_sd_card_unavailable`.
  - Ở `Playlist View`, chạm `FolderPlaylistItem` điều hướng sang `Screen.PlaylistDetail` với prefix `FOLDER_PLAYLIST_PREFIX` (`folder_playlist:...`). *(Lưu ý mã nguồn: `FolderExplorerScreen.kt` hiện đã bị comment out toàn bộ và không dùng cho flow này).*
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác đi sâu 3 cấp thư mục, bấm `Breadcrumbs`, Back hệ thống, bấm `Locate` nhảy xuyên thư mục và mở `FolderPlaylistItem`, lưu clip `TC-LIB-004.mp4`.
  - **Đo đạc / Công cụ:** Xác nhận `Breadcrumbs` mask gradient hai đầu hiển thị mượt và không cắt mất tên thư mục đang chọn.

### TC-LIB-005: `PullToRefreshBox`, `LibraryInlineSyncIndicator` và nhập playlist M3U cấp Thư viện (`M3uManager`)
- **Màn hình / Tính năng:** `LibraryScreen`, `LibraryInlineSyncIndicator`, `M3uManager` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/data/playlist/M3uManager.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/PlaylistViewModel.kt` (Route: `Screen.Library`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Có sẵn 1 file `.m3u` / `.m3u8` hợp lệ trong bộ nhớ máy chứa hỗn hợp đường dẫn tuyệt đối khớp bài hát trong Room và đường dẫn chỉ khớp tên file (`substringAfterLast("/")`), cùng 1 dòng `#EXTINF` và 1 đường dẫn không tồn tại.
  - Vừa chép thêm 1 file MP3 mới vào thư mục nhạc trên thiết bị.
- **Các bước thực hiện:**
  1. Tại tab `SONGS`, kéo danh sách từ trên xuống để kích hoạt `PullToRefreshBox` (`onRefresh` -> `syncManager.incrementalSync()`).
  2. Quan sát spinner `PullToRefreshDefaults.LoadingIndicator` và thanh `LibraryInlineSyncIndicator` (nếu sync kéo dài quá `PULL_REFRESH_MAX_VISIBLE_MS = 1_500L`), sau đó kiểm tra bài MP3 mới xuất hiện.
  3. Chuyển sang tab `PLAYLISTS`, bấm nút `Import` (`R.drawable.rounded_upload_file_24`) kế bên nút `New` trên `LibraryActionRow`.
  4. Chọn file `.m3u` mẫu từ System Document Picker (`ActivityResultContracts.GetContent("audio/x-mpegurl")`).
  5. Mở playlist vừa được tạo trong danh sách tab `PLAYLISTS`.
- **Kết quả kỳ vọng:**
  - Spinner `PullToRefreshBox` hiển thị tối thiểu `900ms` (`PULL_REFRESH_MIN_VISIBLE_MS`) để xác nhận xúc giác và tối đa `1500ms` (`PULL_REFRESH_MAX_VISIBLE_MS`); nếu `incrementalSync` vẫn chạy sau đó, spinner tắt và nhường sang `LibraryInlineSyncIndicator` (`LinearWavyProgressIndicator` + nhãn giai đoạn `SyncProgress.SyncPhase`) mà không che hay đẩy toàn bộ danh sách xuống.
  - Bài MP3 mới xuất hiện trong danh sách sau khi sync hoàn tất.
  - Khi chọn file `.m3u`, `M3uManager.parseM3u(uri)` đối chiếu được cả bài khớp `song.path` lẫn bài khớp `fileName`, bỏ qua dòng `#` và đường dẫn không tồn tại, lấy tên file (bỏ đuôi `.m3u`/`.m3u8`) làm tên playlist mới và lưu vào danh sách `PLAYLISTS` với đúng số lượng bài khớp.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác kéo refresh và luồng bấm `Import` → chọn file `.m3u` → mở playlist vừa import, lưu clip `TC-LIB-005.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra logcat tag `PlaylistViewModel` / `SyncManager` nếu file `.m3u` trống hoặc sai định dạng.

### TC-LIB-006: Hiệu năng cuộn danh sách/lưới lớn (`5.000+` bài hát & `500+` album) và `LibraryGridScrollIdleEffects`
- **Màn hình / Tính năng:** `LibrarySongsTab`, `LibraryAlbumsTab`, `LibraryGridPerformanceEffects` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/LibrarySongsTab.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryMediaTabs.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryGridPerformanceEffects.kt` (Route: `Screen.Library`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Cài đặt bản **`benchmark` hoặc `release`** (R8 + Baseline Profile, `packageId = com.theveloper.pixelplay`, không chạy trên bản `debug`).
  - Thiết bị tầm trung (4–6 GB RAM) chứa thư viện **>= 5.000 bài hát** và **>= 500 album** có ảnh bìa nhúng.
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Mở `Screen.Library` → tab `SONGS` ở chế độ List, thực hiện 5 cú vuốt fling mạnh liên tiếp từ đầu xuống cuối và ngược lại.
  3. Lặp lại bước reset `gfxinfo`, chuyển tab `SONGS` sang `Album View` (`isSongsGridView = true`) và thực hiện 5 cú vuốt fling nhanh rồi dừng đột ngột để quan sát ảnh bìa và màu card hydrate sau `90ms` (`SCROLL_IDLE_SETTLE_DELAY_MS = 90L`).
  4. Lặp lại reset `gfxinfo`, chuyển sang tab `ALBUMS` chế độ Grid (`AlbumGridItemRedesigned`), thực hiện 5 cú vuốt fling nhanh và dừng ở các vị trí khác nhau.
  5. Thu thập `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats` và trace Perfetto cho từng phiên đo.
- **Kết quả kỳ vọng:**
  - Trong khi đang fling trên Grid (`snapshot.isScrolling == true`), `LibraryGridScrollIdleEffects` KHÔNG giải mã bitmap prefetch hay trích xuất palette màu, giữ FPS **>= 58 fps** (màn 60Hz) hoặc **>= 115 fps** (màn 120Hz), `Janky frames < 2%`, `P95 frame time <= 16.6ms` (60Hz) / `<= 8.3ms` (120Hz).
  - Sau khi ngừng cuộn khoảng `90ms`, ảnh bìa và `hydrateAlbumColorSchemes` cập nhật mượt bằng `defaultEffectsSpec()` mà không gây khựng frame `> 32ms` hoặc chớp placeholder liên tục.
  - Không xảy ra OOM hay tăng bộ nhớ không kiểm soát khi lướt qua 500+ album.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering" (On screen as bars) + "Show taps", quay 3 kịch bản fling trên `SONGS` List, `SONGS` Album View và `ALBUMS` Grid, lưu clip `TC-LIB-006.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước mỗi lượt rồi xuất `framestats` -> `TC-LIB-006_gfxinfo.txt`, ghi trace `Perfetto` -> `TC-LIB-006.perfetto-trace`; bật Advanced Diagnostics + **Mark Lag Now** nếu thấy tụt FPS và xuất `DebugPerformanceReport_TC-LIB-006.json`.

### TC-LIB-007: Hiệu năng cuộn nhanh và đồng bộ nhãn chữ cái của `ExpressiveScrollBar` trên 5.000+ bài
- **Màn hình / Tính năng:** `ExpressiveScrollBar` & `ExpressiveScrollBarLabelResolvers` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/ExpressiveScrollBar.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/ExpressiveScrollBarLabelResolvers.kt` (Route: `Screen.Library`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Bản **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`), bật `LocalShowScrollbar = true` trong Settings, thư viện **>= 5.000 bài hát**.
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Tại tab `SONGS` (sắp xếp `Title (A-Z)`), chạm giữ vào tay cầm `ExpressiveScrollBar` ở cạnh phải và kéo liên tục từ 0% xuống 100% rồi kéo lên lại 0% trong ~3 giây.
  3. Đổi `SortOption` sang `Artist`, rồi `Date Added`, và lặp lại thao tác kéo `ExpressiveScrollBar`.
  4. Chuyển sang tab `ALBUMS` (Grid mode) sắp xếp `AlbumTitleAZ` và kéo `ExpressiveScrollBar`.
  5. Thu `framestats` và kiểm tra độ trễ nhãn bong bóng `dragLabelProvider`.
- **Kết quả kỳ vọng:**
  - Tay cầm mở rộng mượt từ `8.dp` (`thickness`) lên `28.dp` (`indicatorExpandedWidth + indicatorExpandedWidthBoost`), icon `UnfoldMore` và bong bóng chữ cái (`Surface` tròn `dragLabelSize = 40.dp`) xuất hiện tức thì (`<= 100ms`) không khựng khung hình.
  - Khi sắp xếp theo `Title (A-Z)` / `Artist`, bong bóng hiển thị đúng ký tự đầu (`songFastScrollLabel` / `albumFastScrollLabel`); khi sắp xếp theo `Date Added` (không hỗ trợ glyph), bong bóng không hiển thị ký tự sai lệch.
  - Quá trình kéo liên tục qua 5.000 item đạt **>= 58/115 fps**, `P95 frame time <= 16.6ms` (60Hz) / `<= 8.3ms` (120Hz), `Janky frames < 3%`, không nhảy giật vị trí tay cầm khi danh sách dừng kéo (`displayedProgress`).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps" + "Profile HWUI rendering", quay cận cảnh cạnh phải `ExpressiveScrollBar` và bong bóng ký tự khi kéo nhanh, lưu clip `TC-LIB-007.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `framestats` -> `TC-LIB-007_gfxinfo.txt`, `Perfetto` -> `TC-LIB-007.perfetto-trace`.

### TC-LIB-008: Cử chỉ hủy kéo (`onDragCancel`), bố cục RTL và khoảng hở đáy của `ExpressiveScrollBar`
- **Màn hình / Tính năng:** `ExpressiveScrollBar` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/ExpressiveScrollBar.kt` (Route: `Screen.Library`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Có bài hát đang phát (hiển thị `MiniPlayer` ở đáy màn hình) và bật `LocalShowScrollbar = true`.
  - Thư viện đủ dài để có thể cuộn (`canScrollForward == true`).
- **Các bước thực hiện:**
  1. Tại tab `SONGS`, chạm giữ và kéo `ExpressiveScrollBar` đến giữa danh sách; trong lúc ngón tay chưa nhấc lên, dùng một ngón khác kéo thanh Notification Shade từ cạnh trên xuống (hoặc kích hoạt cuộc gọi/overlay hệ thống làm Android gửi sự kiện `CANCEL` cho `pointerInput`).
  2. Đóng Notification Shade và kiểm tra lại trạng thái `ExpressiveScrollBar`.
  3. Kéo tay cầm `ExpressiveScrollBar` xuống kịch đáy (100%).
  4. Bật tùy chọn **Force RTL layout direction** trong Developer Options của Android, quay lại `LibraryScreen` và kéo thử `ExpressiveScrollBar`.
- **Kết quả kỳ vọng:**
  - Khi sự kiện kéo bị cắt ngang (`onDragCancel`), `isDragging` được reset về `false`, `dragProgress = -1f`, `pendingScrollIndex = -1`, bong bóng `dragLabel` biến mất và tay cầm thu nhỏ lại `8.dp` — KHÔNG bị kẹt ở trạng thái đang kéo hoặc treo bong bóng trên màn hình.
  - Ở vị trí 100% đáy, tay cầm nằm gọn phía trên `bottomBarHeight + MiniPlayerHeight + 16.dp`, không đè lên `MiniPlayer` hoặc thanh điều hướng đáy; `LazyColumn` chừa khoảng padding phải (`22.dp` / `24.dp`) để scrollbar không che nút `MoreVert` của bài hát.
  - Ở chế độ RTL, `ExpressiveScrollBar` neo sang cạnh trái (`isRtl == true`), bong bóng chữ cái bung về bên phải tay cầm (`indicatorEndX + dragLabelGapPx`) và không bị cắt mép màn hình.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay rõ cảnh kéo scrollbar rồi vuốt Notification Shade để test `onDragCancel`, và cảnh kéo ở chế độ Force RTL, lưu clip `TC-LIB-008.mp4`.
  - **Đo đạc / Công cụ:** `Layout Inspector` kiểm tra tọa độ `IntOffset` và `bottomPadding` của `ExpressiveScrollBar` so với `MiniPlayer`.

### TC-LIB-009: Giữ vị trí cuộn Paging giữa các tab và cô lập trạng thái chọn (`BackHandler`) trên `LibraryScreen`
- **Màn hình / Tính năng:** `LibraryScreen` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryScreen.kt` (Route: `Screen.Library`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thư viện có ít nhất 200 bài hát và 30 album.
- **Các bước thực hiện:**
  1. Ở tab `SONGS`, cuộn xuống tới khoảng bài thứ 100.
  2. Vuốt sang tab `ALBUMS`, cuộn xuống khoảng dòng thứ 10; nhấn giữ để chọn 2 album (vào chế độ Multi-Selection, hiện `SelectionCountPill` và `SelectionActionRow`).
  3. Vuốt sang tab `ARTISTS` (hoặc chạm tab `SONGS` trên `PrimaryScrollableTabRow`), sau đó quay lại tab `SONGS` và tab `ALBUMS`.
  4. Nhấn giữ 2 bài hát ở tab `SONGS`, rồi bấm nút Back hệ thống (`BackHandler`).
  5. Mở `LibrarySyncOverlay` hoặc `PullToRefreshBox` trong khi chuyển tab nhanh qua lại.
- **Kết quả kỳ vọng:**
  - Vị trí cuộn của `songsListState` (bài ~100) và `albumsGridState` (dòng ~10) được bảo toàn nguyên vẹn khi chuyển tab qua lại vì `LazyPagingItems` và các `ScrollState` được hoist bên ngoài `HorizontalPager`.
  - Ngay khi `currentTabIndex` thay đổi (`LaunchedEffect(currentTabIndex)`), mọi chế độ chọn đang hoạt động (`multiSelectionState`, `playlistMultiSelectionState`, `selectedAlbums`) và các multi-selection sheet tự động được dọn sạch — không để lại `SelectionActionRow` sai ngữ cảnh trên tab khác.
  - Bấm Back hệ thống khi đang ở chế độ chọn (`hasSelectionInCurrentTab == true`) thoát chế độ chọn thay vì thoát khỏi `LibraryScreen`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay thao tác cuộn sâu → chọn item → đổi tab → quay lại kiểm tra vị trí cuộn và `SelectionActionRow`, lưu clip `TC-LIB-009.mp4`.
  - **Đo đạc / Công cụ:** Quan sát không có tái tạo/reset Paging placeholder làm danh sách nhảy về vị trí 0.

---

## 2. Multi-Selection Sheets & ZIP Share

### TC-LIB-010: Chọn nhiều bài hát & thao tác hàng loạt trên `MultiSelectionBottomSheet`
- **Màn hình / Tính năng:** `MultiSelectionBottomSheet` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/MultiSelectionBottomSheet.kt` (Modal gọi từ `LibraryScreen.kt`, `GenreDetailScreen.kt`, `SearchScreen.kt`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Ở tab `SONGS` (hoặc `LIKED` / `FOLDERS`) có ít nhất 5 bài hát; trong đó có ít nhất 1 bài chưa thích và 1 bài đã thích.
- **Các bước thực hiện:**
  1. Nhấn giữ 1 bài hát để vào chế độ Multi-Selection, sau đó chạm chọn thêm 2 bài nữa (tổng 3 bài).
  2. Kiểm tra `SelectionCountPill` và `SelectionActionRow` (`Select All`, `Deselect`, `Options`), chạm nút `Options` để mở `MultiSelectionBottomSheet`.
  3. Quan sát header `StackedAlbumArts` (tối đa 4 ảnh xếp chồng), tiêu đề đếm số bài (`3`), nút `Edit` (batch edit) và nút Toggle Like (khi chưa phải tất cả đều thích, icon là `FavoriteBorder`).
  4. Bấm nút Toggle Like → kiểm tra cả 3 bài được thêm vào `LIKED`, rồi mở lại sheet với 3 bài đã thích để kiểm tra icon đổi thành `HeartBroken` và hình dạng bo góc chuyển từ `60.dp` sang `26.dp`.
  5. Thử lần lượt `Play All`, `Add to Queue`, `Queue Next`, `Playlist` (mở `PlaylistBottomSheet` chế độ batch) và `Delete All` (trên bài test dùng bản sao).
- **Kết quả kỳ vọng:**
  - `SelectionCountPill` hiển thị đúng số lượng và `EnhancedSongListItem` hiển thị số thứ tự chọn (`selectionIndex`).
  - `MultiSelectionBottomSheet` cập nhật chính xác trạng thái `allAreLiked`: nếu còn bài chưa thích -> nhấn sẽ like tất cả; nếu tất cả đã thích -> nhấn sẽ unlike tất cả và đổi màu/shape (`AbsoluteSmoothCornerShape` `60.dp <-> 26.dp`).
  - `Play All` phát 3 bài theo đúng thứ tự đã chọn; `Add to Queue` nối cuối hàng chờ; `Queue Next` chèn ngay sau bài đang phát; `Playlist` mở `PlaylistBottomSheet` hiển thị tiêu đề thêm 3 bài; `Delete All` kích hoạt xác nhận MediaStore trên Android 11+ và xóa đúng 3 bài khi đồng ý.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay từ lúc nhấn giữ chọn 3 bài đến mở `MultiSelectionBottomSheet`, toggle Like, Add to Queue và Playlist, lưu clip `TC-LIB-010.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra hàng chờ (`QueueBottomSheet`) và tab `LIKED` sau mỗi thao tác để xác nhận đúng thứ tự bài.

### TC-LIB-011: Chia sẻ nhiều bài hát dưới dạng tệp ZIP qua `ZipShareHelper`
- **Màn hình / Tính năng:** `MultiSelectionBottomSheet` & `ZipShareHelper` — `app/src/main/java/com/theveloper/pixelplay/utils/ZipShareHelper.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/MultiSelectionBottomSheet.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Có ít nhất 3 bài hát nội bộ, trong đó 2 bài có `title` trùng nhau hoặc chứa ký tự đặc biệt (`/ : * ? " < > |`) để kiểm tra `sanitizeFileName`.
- **Các bước thực hiện:**
  1. Vào chế độ Multi-Selection ở tab `SONGS`, chọn 3 bài hát mẫu (gồm 2 bài trùng tên / có ký tự đặc biệt).
  2. Mở `MultiSelectionBottomSheet` và chạm nút Share (`Icons.Rounded.Share` - "Share all as ZIP").
  3. Quan sát Android System Share Sheet (`Intent.createChooser` với `type = "application/zip"`, `EXTRA_SUBJECT = "PixelPlay: 3 Songs"`).
  4. Chọn lưu file vào Files / gửi sang ứng dụng kiểm tra tệp và giải nén tệp `PixelPlay_Songs_yyyyMMdd_HHmmss.zip`.
- **Kết quả kỳ vọng:**
  - `ZipShareHelper.createAndShareZip` tạo tệp `.zip` trong `cacheDir/shared_zips/`, dọn các ZIP cũ hơn 1 giờ (`cleanupOldZips`), cấp URI an toàn qua `FileProvider` (`${packageName}.provider`) kèm `FLAG_GRANT_READ_URI_PERMISSION`.
  - Tên entry trong ZIP được làm sạch ký tự không hợp lệ thành `_` (`sanitizeFileName`) và tự động thêm hậu tố `_1`, `_2` nếu trùng tên, giữ nguyên phần mở rộng gốc (`mp3`, `flac`, ...).
  - Giải nén thành công đủ 3 file âm thanh phát được bình thường.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác bấm nút Share trong `MultiSelectionBottomSheet`, hộp thoại Share hệ thống và giải nén kiểm tra nội dung file ZIP, lưu clip `TC-LIB-011.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra thư mục `cache/shared_zips` qua `adb shell run-as` hoặc logcat `ZipShareHelper` (không ném `FileUriExposedException` hoặc ghi đè entry trùng tên).

### TC-LIB-012: Chọn nhiều Album & thao tác trên `AlbumMultiSelectionOptionSheet`
- **Màn hình / Tính năng:** `AlbumMultiSelectionOptionSheet` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/AlbumMultiSelectionOptionSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryScreen.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Tab `ALBUMS` (hoặc kết quả tìm kiếm Album trên `SearchScreen`) có ít nhất 4 album.
- **Các bước thực hiện:**
  1. Ở tab `ALBUMS` (thử ở cả chế độ Grid `AlbumGridItemRedesigned` và List `AlbumListItem`), nhấn giữ 1 album rồi chạm chọn thêm 2 album khác.
  2. Chạm nút `Options` trên `SelectionActionRow` để mở `AlbumMultiSelectionOptionSheet`.
  3. Kiểm tra header `StackedAlbumCovers`, số lượng album đã chọn và dòng ghi chú giới hạn tối đa (`maxSelection = 6`).
  4. Thực hiện lần lượt `Play`, `Queue Next`, `Add to Queue` và `Playlist` (tổng hợp toàn bộ bài hát của 3 album thông qua `playerViewModel.getSongsForAlbums(selectedAlbums)`).
- **Kết quả kỳ vọng:**
  - Card/item được chọn thu nhỏ nhẹ (`0.985f` / `0.98f` bằng `fastSpatialSpec()`), viền `primary` `2.dp`–`2.5.dp` và badge số thứ tự `1`, `2`, `3` ở góc.
  - `AlbumMultiSelectionOptionSheet` hiển thị tối đa 4 ảnh bìa xếp chồng; các thao tác `Play`, `Queue Next`, `Add to Queue` đưa toàn bộ bài hát của các album vào hàng chờ theo đúng thứ tự chọn; `Playlist` mở `PlaylistBottomSheet` chứa danh sách bài từ các album đó và xóa sạch lựa chọn album sau khi thực thi.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác chọn 3 album ở cả Grid và List view, mở `AlbumMultiSelectionOptionSheet` và thêm vào playlist/hàng chờ, lưu clip `TC-LIB-012.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `QueueBottomSheet` xác nhận đủ số bài của cả 3 album.

### TC-LIB-013: Chọn nhiều Playlist — Xóa, Export M3U hàng loạt, Merge & Share ZIP trên `PlaylistMultiSelectionBottomSheet`
- **Màn hình / Tính năng:** `PlaylistMultiSelectionBottomSheet` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/PlaylistMultiSelectionBottomSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/PlaylistViewModel.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Có ít nhất 3 playlist người dùng tự tạo (không rỗng, có ít nhất 1 bài trùng giữa 2 playlist để kiểm tra khử trùng lặp khi Merge).
- **Các bước thực hiện:**
  1. Tại tab `PLAYLISTS`, nhấn giữ chọn 2 playlist rồi mở `PlaylistMultiSelectionBottomSheet`.
  2. Bấm `Export` (`exportPlaylistsAsM3u`): kiểm tra thư mục `Music/PixelPlayer Exports/` trên bộ nhớ máy.
  3. Mở lại `PlaylistMultiSelectionBottomSheet` với 2 playlist đang chọn, bấm `Share` (`shareSelectedPlaylistsAsZip`): kiểm tra file đính kèm trên Share Sheet là `.zip` (`Playlists_<first>_and_1_more.zip`); lặp lại với chỉ 1 playlist được chọn để xác nhận share trực tiếp 1 file `.m3u`.
  4. Mở lại sheet với 2 playlist đang chọn, bấm `Merge`: nhập tên playlist mới vào `AlertDialog` (`merge_playlists_dialog_title`) rồi bấm `Merge`.
  5. Chọn 1 playlist nháp khác và bấm `Delete` trên `PlaylistMultiSelectionBottomSheet`.
- **Kết quả kỳ vọng:**
  - `Export`: tạo đủ 2 file `.m3u` hợp lệ (`#EXTM3U` + `#EXTINF`) tại `Music/PixelPlayer Exports/` (tự thêm `_1` nếu trùng tên).
  - `Share`: >= 2 playlist tạo file `.zip` chứa các file `.m3u` bên trong; 1 playlist chia sẻ thẳng 1 file `.m3u` (`type = "audio/mpegurl"`).
  - `Merge`: tạo playlist mới với tổng các bài hát đã gộp và khử trùng lặp (`mutableSetOf`), xóa selection sau khi xác nhận; nếu để trống tên playlist thì bấm `Merge` không thực thi.
  - `Delete`: xóa đúng playlist đã chọn và cập nhật danh sách tab `PLAYLISTS`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay đủ 4 thao tác Export, Share (1 vs 2 playlist), Merge dialog và Delete trên `PlaylistMultiSelectionBottomSheet`, lưu clip `TC-LIB-013.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra file đầu ra trong `/sdcard/Music/PixelPlayer Exports/` bằng `adb shell ls`.

### TC-LIB-014: Trường hợp biên Multi-Selection — Giới hạn 6 album, `BackHandler` và ZIP Share lớn / lỗi file
- **Màn hình / Tính năng:** `LibraryScreen`, `MultiSelectionBottomSheet`, `ZipShareHelper` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/utils/ZipShareHelper.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Tab `ALBUMS` có >= 8 album; Tab `SONGS` có các file dung lượng lớn (tổng > 100 MB, ví dụ 4–5 file FLAC Hi-Res) hoặc có 1 file không đọc được stream.
- **Các bước thực hiện:**
  1. Tại tab `ALBUMS`, chọn 6 album, sau đó chạm vào album thứ 7.
  2. Chạm nút `Select All` trên `SelectionActionRow` khi đã chọn 6 album (và khi mới chọn 2 album).
  3. Tại tab `SONGS`, chọn nhiều bài hát sao cho tổng dung lượng > 100 MB, mở `MultiSelectionBottomSheet`, bấm Share (`ZipShareHelper.createAndShareZip`), đồng thời thử bấm Back hệ thống hoặc chuyển app ngay khi đang nén.
  4. Kiểm tra trường hợp hủy chọn bằng `BackHandler` khi `PlaylistMultiSelectionBottomSheet` hoặc `Merge Playlists Dialog` đang mở.
- **Kết quả kỳ vọng:**
  - Khi chọn quá 6 album (`MAX_ALBUM_MULTI_SELECTION = 6`), ứng dụng không crash/không vượt giới hạn, hiển thị Toast thông báo giới hạn tối đa 6 album; `Select All` khi đang chọn 2 album chỉ chọn thêm tối đa 4 album (`remaining = 4`).
  - Trong `ZipShareHelper`, nếu có 1 bài lỗi mở stream thì vẫn tiếp tục đóng gói các bài hợp lệ (`addedEntries++`) thay vì crash; nếu `addedEntries == 0`, file ZIP rỗng bị xóa sạch và trả về `Result.failure`.
  - Bấm Back hệ thống khi đang ở chế độ Multi-Selection đóng cả sheet/dialog merge lẫn chế độ chọn một cách sạch sẽ, không kẹt `isSelectionMode == true`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác chọn đến album thứ 7, bấm `Select All`, và bấm Back thoát chế độ chọn/dialog merge, lưu clip `TC-LIB-014.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra logcat tag `ZipShareHelper` và thư mục `cache/shared_zips` không để lại file `.zip` 0 byte khi thất bại.

---

## 3. Detail Screens (`AlbumDetail`, `ArtistDetail`, `GenreDetail` + `QuickFill`, `PlaylistDetail` + `EditTransition`)

### TC-LIB-015: `AlbumDetailScreen` — Chi tiết album, nhóm đa đĩa (`disc_header_*`), phát/xáo trộn và `SongInfoBottomSheet`
- **Màn hình / Tính năng:** `AlbumDetailScreen` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/AlbumDetailScreen.kt` (Route: `Screen.AlbumDetail`, `"album_detail/{albumId}"`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thư viện có ít nhất 1 album đa đĩa (`discNumber = 1` và `discNumber = 2`) và 1 album đơn đĩa có ảnh bìa.
- **Các bước thực hiện:**
  1. Từ tab `ALBUMS`, chạm mở album đa đĩa để vào `Screen.AlbumDetail`.
  2. Quan sát palette màu động (`albumColorScheme` áp lên `MaterialTheme`), header ảnh bìa (`SharedAlbumTopBarProbe`), nút Back và nút Shuffle/Play.
  3. Cuộn danh sách bài hát theo từng đĩa (`Disc 1`, `Disc 2`), chạm một bài hát để phát, và chạm nút `MoreVert` trên một bài hát để mở `SongInfoBottomSheet`.
  4. Chạm nút Play/Shuffle trên header (hoặc trên `AdaptiveMediaDetailSplitLayout` nếu ở tablet).
  5. Từ `SongInfoBottomSheet`, thử xóa bài hát (`removeFromListTrigger`) hoặc thêm vào playlist (`PlaylistBottomSheet`).
- **Kết quả kỳ vọng:**
  - Toàn bộ màn hình thừa hưởng `albumColorScheme` trích từ ảnh bìa (tương phản sáng/tối đúng theme hiện tại).
  - Album đa đĩa (`songsByDisc.size > 1`) hiển thị header `Disc 1`, `Disc 2` rõ ràng; album 1 đĩa không hiện header đĩa thừa.
  - Chạm bài hát phát đúng danh sách bài của album; bấm nút Play trên header phát danh sách bài hát (ngẫu nhiên trên mobile `SharedAlbumTopBarProbe`, hoặc tuần tự/shuffle rõ ràng trên `AdaptiveMediaDetailSplitLayout` tablet).
  - Xóa bài hát trong album cập nhật lại `uiState.songs` qua `viewModel.update(...)` mà không cần thoát màn hình.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác mở album đa đĩa, cuộn qua `Disc 1`/`Disc 2`, phát bài và mở `SongInfoBottomSheet`, lưu clip `TC-LIB-015.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra màu chữ trên nền `albumColorScheme` đạt độ tương phản dễ đọc.

### TC-LIB-016: Hiệu năng M3 Container Transform (`Modifier.albumHeroBounds`) và co giãn header trên `AlbumDetailScreen`
- **Màn hình / Tính năng:** `AlbumDetailScreen` & `SharedHeroTransitions` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/AlbumDetailScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/navigation/SharedHeroTransitions.kt` (Route: `Screen.Library` ↔ `Screen.AlbumDetail`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Bản **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`) trên Phone (single-pane, `useNavigationRail == false` & `useTwoPaneDetail == false`).
  - Tab `ALBUMS` đang ở chế độ **Grid** (`isAlbumsListView == false`), `EnableAlbumHeroTransition == true`.
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Từ `LibraryAlbumsTab` Grid, chạm vào card một album có ảnh bìa độ phân giải cao để kích hoạt M3 Container Transform (`AlbumHeroRole.GridCard` -> `AlbumHeroRole.DetailHeader` via `AlbumHeroHandoff.offer(album)`).
  3. Sau khi mở xong, vuốt lên/xuống để thu gọn (`minTopBarHeight`) và mở rộng (`maxTopBarHeight = 300.dp`) header `SharedAlbumTopBarProbe` (kiểm tra `NestedScrollConnection` + spring snap).
  4. Bấm Back (`popBackStackSafely`) để quay lại Grid bằng hero pop transition (`isHeroPop`).
  5. Lặp lại chuỗi mở → thu gọn → mở rộng → đóng 3 lần và thu `framestats` + Perfetto trace.
- **Kết quả kỳ vọng:**
  - Không có frame trắng (blank frame) hay chớp mất ảnh bìa ở frame đầu tiên nhờ `heroSeedAlbum` (`AlbumHeroHandoff.seedFor(albumId)`) và `rememberGridThumbnailPlaceholder`.
  - Chuyển tiếp Container Transform (`CONTAINER_TRANSFORM_DURATION`, `M3EmphasizedEasing`) và kéo co giãn header đạt **>= 58 fps** (60Hz) / **>= 115 fps** (120Hz), `P95 frame time <= 16.6ms` / `<= 8.3ms`, `Janky frames < 2%`.
  - Nút FAB Play/Shuffle bám sát góc phải dưới header chuyển mượt theo `BiasAlignment` từ `verticalBias = 1f -> -1f` không bị rung giật chữ hay reflow trong quá trình scale (`ResizeMode.scaleToBounds`).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps" + "Profile HWUI rendering", quay 3 lần mở/đóng hero transition từ Grid và kéo co giãn header, lưu clip `TC-LIB-016.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `framestats` -> `TC-LIB-016_gfxinfo.txt`, `Perfetto` -> `TC-LIB-016.perfetto-trace`.

### TC-LIB-017: Trường hợp biên `AlbumDetailScreen` — Predictive Back giữa chừng, Tablet Two-Pane và dọn `AlbumHeroHandoff`
- **Màn hình / Tính năng:** `AlbumDetailScreen` & `SharedHeroTransitions` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/AlbumDetailScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/navigation/SharedHeroTransitions.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị Android 13+ bật điều hướng cử chỉ (Predictive Back) và có thiết bị/màn hình Tablet (hoặc gập/xoay ngang kích hoạt `useNavigationRail` / `useTwoPaneDetail`).
- **Các bước thực hiện:**
  1. Trên Phone, mở `AlbumDetailScreen` từ Grid (`isHeroForward`), ngay sau đó thực hiện cử chỉ vuốt Back từ mép màn hình tới 40% rồi **thả ngược lại để hủy Back** (stay on screen), sau đó vuốt Back dứt khoát để quay về `LibraryScreen`.
  2. Ngay khi vừa về `LibraryScreen`, bấm mở một album **khác** ở chế độ List View (hoặc từ `SearchScreen` / `SongInfoBottomSheet`).
  3. Chuyển sang Tablet / màn hình lớn kích hoạt `useTwoPaneDetail == true` (hoặc `useNavigationRail == true`), mở lại `AlbumDetailScreen` từ Grid.
  4. Xoay màn hình Portrait ↔ Landscape khi đang mở `AlbumDetailScreen` và header đang thu gọn một nửa.
- **Kết quả kỳ vọng:**
  - Hủy Predictive Back giữa chừng không làm mất header, không kẹt overlay `SharedTransitionLayout` hay đứng hình chạm.
  - Khi `LibraryScreen` RESUMED trở lại, `LifecycleResumeEffect` gọi `albumHeroHandoff?.clear()` — do đó lần mở album tiếp theo từ List View / Search dùng slide transition bình thường, không kích hoạt nhầm hero transition từ album cũ.
  - Khi `useNavigationRail || useTwoPaneDetail == true`, `Modifier.albumHeroBounds` trả về no-op, render `AdaptiveMediaDetailSplitLayout` hai cột ổn định không lỗi layout hoặc crash `SharedTransitionLayout`.
  - Xoay màn hình không làm `topBarHeight` kẹt ở trạng thái lơ lửng giữa `minTopBarHeightPx` và `maxTopBarHeightPx`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác hủy Predictive Back giữa chừng, mở album tiếp từ Search, và hiển thị trên Tablet/Landscape, lưu clip `TC-LIB-017.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `Layout Inspector` xác nhận không còn `SharedContentState` treo sau khi hủy Back.

### TC-LIB-018: `ArtistDetailScreen` — Thu/mở nhóm album (`CollapsibleAlbumSectionHeader`), đổi/xóa ảnh nghệ sĩ tùy chỉnh và phát nhạc
- **Màn hình / Tính năng:** `ArtistDetailScreen` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/ArtistDetailScreen.kt` (Route: `Screen.ArtistDetail`, `"artist_detail/{artistId}"`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Có ít nhất 1 nghệ sĩ sở hữu >= 2 album (`albumSections.size >= 2`) và >= 8 bài hát.
- **Các bước thực hiện:**
  1. Từ tab `ARTISTS`, mở `Screen.ArtistDetail` của nghệ sĩ mẫu.
  2. Quan sát palette màu động (`artistColorScheme`) và danh sách các nhóm album (`CollapsibleAlbumSectionHeader`).
  3. Chạm vào tiêu đề một `CollapsibleAlbumSectionHeader` để thu gọn danh sách bài hát trong album đó, rồi chạm lại để mở rộng; kiểm tra icon mũi tên xoay `180f <-> 0f` và animation `animateItem`.
  4. Chạm nút Play trên `CollapsibleAlbumSectionHeader` để phát riêng album đó, rồi chạm nút Shuffle/Play trên header chính của nghệ sĩ.
  5. Chạm nút đổi ảnh nghệ sĩ (`Icons.Rounded.AddAPhoto` / `imagePickerLauncher.launch("image/*")`), chọn một ảnh từ thư viện máy; sau khi ảnh cập nhật, bấm nút xóa ảnh tùy chỉnh (`Icons.Rounded.Delete` -> `viewModel.clearCustomImage()`).
- **Kết quả kỳ vọng:**
  - Thu/mở từng `CollapsibleAlbumSectionHeader` chỉ ảnh hưởng đúng nhóm `sectionKey` đó, shape header chuyển mượt giữa `smoothTop24` (mở) và `smooth24` (đóng), các bài hát có bo góc phân tầng theo vị trí đầu/giữa/cuối (`ArtistAlbumSectionSongItem`).
  - Chọn ảnh tùy chỉnh cập nhật ảnh nghệ sĩ ngay trên header và hiển thị nút xóa ảnh tùy chỉnh; bấm xóa khôi phục ảnh mặc định (Deezer/fallback) và ẩn nút xóa.
  - Chạm nút Play trên từng nhóm album phát đúng `section.songs`; bấm nút chính phát toàn bộ bài của nghệ sĩ.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác thu/mở 2 nhóm album, đổi ảnh nghệ sĩ và xóa ảnh tùy chỉnh, lưu clip `TC-LIB-018.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra lại `LibraryArtistsTab` xác nhận ảnh nghệ sĩ tùy chỉnh (`effectiveImageUrl`) đồng bộ và giữ nguyên sau khi thoát màn hình.

### TC-LIB-019: Hiệu năng `ArtistDetailScreen` — Co giãn header, deferred discography (`isTransitionFinished`) và `ExpressiveScrollBar`
- **Màn hình / Tính năng:** `ArtistDetailScreen` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/ArtistDetailScreen.kt` (Route: `Screen.ArtistDetail`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Bản **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`).
  - Nghệ sĩ có >= 8 album và >= 80 bài hát.
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Từ `LibraryArtistsTab`, chạm mở nghệ sĩ lớn để quan sát transition mở màn hình và ngưỡng `delay(300)` (`isTransitionFinished`) khi mở rộng từ 5 bài đầu mỗi album lên đầy đủ.
  3. Cuộn nhanh xuống hết danh sách 80+ bài để thu gọn `SharedArtistTopBarProbe`, dùng `ExpressiveScrollBar` (xuất hiện khi `collapseFractionState.value > 0.95f`) kéo lên lại đầu trang.
  4. Thu `framestats` và trace Perfetto.
- **Kết quả kỳ vọng:**
  - Chuyển tiếp vào màn hình và nạp phần bài hát còn lại sau `300ms` không gây giật frame nặng (không có frame `> 32ms` làm đứt animation chuyển màn hình).
  - Cuộn danh sách 80+ bài và kéo `ExpressiveScrollBar` đạt **>= 58/115 fps**, `Janky frames < 3%`.
  - `ExpressiveScrollBar` chỉ xuất hiện khi header đã thu gọn (`collapseFraction > 0.95f`) và tự ẩn khi header mở lại, không che nội dung bên dưới `MiniPlayerHeight`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering", quay từ lúc chạm nghệ sĩ ở danh sách → bung đủ danh sách → cuộn nhanh & kéo scrollbar, lưu clip `TC-LIB-019.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `framestats` -> `TC-LIB-019_gfxinfo.txt`, `Perfetto` -> `TC-LIB-019.perfetto-trace`.

### TC-LIB-020: `GenreDetailScreen` & `QuickFillDialog` — Sắp xếp thể loại, gán thể loại nhanh và tạo Custom Genre
- **Màn hình / Tính năng:** `GenreDetailScreen` & `QuickFillDialog` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/GenreDetailScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/QuickFillScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/GenreSortBottomSheet.kt` (Route: `Screen.GenreDetail`, `"genre_detail/{genreId}"`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Trong thư viện có các bài hát không có tag thể loại (nằm trong thể loại `Unknown` / `Unknown Genre`) và các thể loại chuẩn như `Rock`, `Pop`.
  - Android 11+ sẵn sàng cấp quyền ghi MediaStore (`MediaStore.createWriteRequest`).
- **Các bước thực hiện:**
  1. Từ `SearchScreen` (`GenreCategoriesGrid`), mở một thể loại thông thường (ví dụ `Rock`): bấm FAB `MoreVert` để mở `GenreSortBottomSheet`, kiểm tra tùy chọn sắp xếp và Shuffle, xác nhận nút `Quick Fill` KHÔNG xuất hiện.
  2. Quay lại `SearchScreen`, mở thể loại `Unknown` (`isUnknownGenre == true`), bấm FAB `MoreVert` và chọn nút `Quick Fill` (`Icons.Rounded.AutoFixHigh`).
  3. Tại Bước 0 của `QuickFillDialog` ("Select Songs"): thử gõ từ khóa vào ô tìm kiếm, thử bấm segmented buttons `Select All` / `Clear`, rồi chọn 2 bài hát và bấm `Next`.
  4. Tại Bước 1 ("Choose Genre"): bấm card `New Genre` (`Icons.Rounded.Add`), nhập tên thể loại mới, chọn 1 icon trong `GenreIconProvider.SELECTABLE_ICONS`, bấm `Add`, rồi bấm nút `Apply` (`quick_fill_action_title`) và đồng ý hộp thoại quyền MediaStore hệ thống.
- **Kết quả kỳ vọng:**
  - Nút `Quick Fill` chỉ hiển thị khi `isUnknownGenre == true`.
  - Bước 0 `QuickFillDialog`: lọc bài theo tiêu đề/nghệ sĩ tức thời, `Select All` chọn toàn bộ `songs`, `Clear` bỏ chọn tất cả; nút `Next` chỉ enable khi có ít nhất 1 bài được chọn.
  - Bước 1: tạo được Custom Genre mới kèm icon, tự chọn thể loại vừa tạo (`onGenreSelected(newGenreName)`), bấm Apply gọi `playerViewModel.batchEditGenre(songs, genre)` và xin quyền MediaStore nếu cần.
  - Sau khi hoàn tất, 2 bài hát được cập nhật tag `genre` mới và biến mất khỏi `Unknown` để chuyển sang danh mục thể loại tương ứng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay từ `GenreDetailScreen` (`Unknown`) → mở `QuickFillDialog` → tìm/chọn bài → tạo Custom Genre → Apply và xác nhận bài chuyển thể loại, lưu clip `TC-LIB-020.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra lại `EditSongSheet` của 1 trong 2 bài để xác nhận tag `Genre` đã được ghi xuống file/MediaStore/Room.

### TC-LIB-021: Trường hợp biên `GenreDetailScreen` & `QuickFillDialog` — `BackHandler` 2 bước, theme độc lập và Multi-Select FAB
- **Màn hình / Tính năng:** `GenreDetailScreen` & `QuickFillDialog` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/GenreDetailScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/QuickFillScreen.kt` (Route: `Screen.GenreDetail`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang mở `Screen.GenreDetail` của thể loại `Unknown` có >= 5 bài hát.
- **Các bước thực hiện:**
  1. Mở `QuickFillDialog`, chọn 2 bài hát, bấm `Next` sang Bước 1. Quan sát màu sắc dialog (phải dùng `baseColorScheme` độc lập với `genreColorScheme`).
  2. Bấm nút Back hệ thống (`BackHandler`) ở Bước 1, rồi bấm Back hệ thống một lần nữa ở Bước 0.
  3. Mở lại `QuickFillDialog`, chạm vào ô tìm kiếm để bật bàn phím IME ở Bước 0 và quan sát thanh Docked Toolbar (`navigationBarsPadding().imePadding()`).
  4. Đóng `QuickFillDialog`; trên `GenreDetailScreen`, nhấn giữ 2 bài hát để chuyển sang chế độ Multi-Selection: quan sát FAB `MoreVert` chuyển thành `Card(SelectionActionRow)` ở đáy và `SelectionCountPill` xuất hiện dưới top bar.
  5. Bấm Back hệ thống để thoát Multi-Selection trên `GenreDetailScreen`.
- **Kết quả kỳ vọng:**
  - `BackHandler` ở Bước 1 lùi về Bước 0 (`step--`, giữ nguyên các bài đã chọn trong `selectedSongIds`), không đóng ngang dialog; Back ở Bước 0 mới đóng `QuickFillDialog`.
  - Docked Toolbar đẩy lên mượt phía trên bàn phím IME nhờ `.imePadding()`, không che ô tìm kiếm hoặc đè lên kết quả cuối (`contentPadding = PaddingValues(bottom = 100.dp)`).
  - Trên `GenreDetailScreen`, `SelectionCountPill` không đè lên `GenreCollapsibleTopBar` (`padding(top = minTopBarHeight + 24.dp)`); `SelectionActionRow` có `onSelectAll`, `onDeselect`, `onOptionsClick` mở `MultiSelectionBottomSheet`.
  - Bấm Back hệ thống thoát Multi-Selection sạch sẽ trước khi thoát `GenreDetailScreen`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác Back 2 bước trong `QuickFillDialog`, bật IME, và chuyển FAB <-> `SelectionActionRow` trên `GenreDetailScreen`, lưu clip `TC-LIB-021.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra không có text bị cắt hoặc chồng lấn giữa `SelectionCountPill` và `GenreCollapsibleTopBar` khi header đang thu gọn/mở rộng.

### TC-LIB-022: `PlaylistDetailScreen` — Phát/Shuffle, Thêm/Xóa bài, Kéo thả sắp xếp, Sắp xếp & Xuất M3U
- **Màn hình / Tính năng:** `PlaylistDetailScreen` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/PlaylistDetailScreen.kt` (Route: `Screen.PlaylistDetail`, `"playlist_detail/{playlistId}"`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Có 1 playlist tự tạo chứa ít nhất 6 bài hát.
- **Các bước thực hiện:**
  1. Mở playlist từ tab `PLAYLISTS` để vào `Screen.PlaylistDetail`.
  2. Chạm nút `Add` (`showAddSongsSheet = true`) để mở `SongPickerBottomSheet`, chọn thêm 2 bài mới và bấm Add (`playlistViewModel.addSongsToPlaylist`).
  3. Bật nút `Reorder` (`isReorderModeEnabled`), dùng tay nắm `Icons.Rounded.DragIndicator` kéo bài ở vị trí 1 xuống vị trí 4 và thả tay; tắt `Reorder`.
  4. Bật nút `Remove` (`isRemoveModeEnabled`), bấm nút xóa trên 1 bài vừa thêm; tắt `Remove`.
  5. Bấm icon `Sort` trên TopAppBar để mở `LibrarySortBottomSheet`: chọn `Title (A-Z)`, rồi mở lại chọn `Default Order` (`SongDefaultOrder`) để kiểm tra chế độ `PlaylistSongsOrderMode.Manual`.
  6. Bấm nút `MoreVert` để mở `showPlaylistOptionsSheet`, chọn `Export playlist` (`m3uExportLauncher.launch("$sanitizedName.m3u")`) và lưu file `.m3u`.
  7. Bấm nút `Play it` và nút `Shuffle` trên header.
- **Kết quả kỳ vọng:**
  - `SongPickerBottomSheet` khởi tạo sẵn trạng thái chọn (`initiallySelectedSongIds`) và thêm đúng 2 bài mới; header cập nhật lại tổng số bài và tổng thời lượng (`formatSongCount`, `formatTotalDuration`).
  - Kéo thả ở chế độ `Reorder` phóng đại nhẹ item (`1.05f`), phát haptic `GESTURE_START` / `GESTURE_END` và gọi `playlistViewModel.reorderSongsInPlaylist` khi thả tay (`!isAnyItemDragging`), thứ tự mới giữ nguyên sau khi thoát và vào lại playlist.
  - `Remove` xóa đúng bài tại `removalIndex` (an toàn kể cả khi playlist có bài trùng lặp).
  - `Sort` theo thuộc tính sắp xếp lại danh sách và tự cuộn lên đầu; chọn `SongDefaultOrder` khôi phục thứ tự thủ công.
  - `Export playlist` xuất thành công file `.m3u` hợp lệ qua `CreateDocument("audio/x-mpegurl")`. *(Lưu ý mã nguồn: menu 3 chấm của `PlaylistDetailScreen` gồm 4 mục: Edit, Delete, Set default transition, Export M3U; chia sẻ ZIP playlist nằm ở `PlaylistMultiSelectionBottomSheet`).*
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay đầy đủ các bước Thêm bài → Kéo sắp xếp → Xóa bài → Sort → Export M3U trong `PlaylistDetailScreen`, lưu clip `TC-LIB-022.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra nội dung file `.m3u` vừa xuất bằng trình đọc văn bản và xác nhận thứ tự bài trong DataStore/Room sau khi thoát app.

### TC-LIB-023: Cấu hình Crossfade riêng cho Playlist trên `EditTransitionScreen`
- **Màn hình / Tính năng:** `EditTransitionScreen` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/EditTransitionScreen.kt` (Route: `Screen.EditTransition`, `"edit_transition?playlistId={playlistId}"`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Mở từ `PlaylistDetailScreen` → menu `MoreVert` → `Set default transition` (`Screen.EditTransition.createRoute(playlistId)`).
- **Các bước thực hiện:**
  1. Quan sát thẻ `TransitionSummaryCard`: khi mới mở, trạng thái đang theo cấu hình toàn cục (`followingGlobal == true`, Switch tắt).
  2. Bật `Switch` "Custom override" (`onEnableOverride`).
  3. Trên `ExpressiveMorphingToggle`, chuyển từ `None` (`TransitionMode.NONE`) sang `Crossfade` (`TransitionMode.OVERLAP`).
  4. Kéo `Slider` thời lượng chuyển tiếp (`0f..12000f`, 11 steps) tới 6 giây và quan sát `CrossfadeVisualizer` cập nhật độ rộng vùng chồng lấn và câu giải thích động.
  5. Chọn đường cong `Fade Out` và `Fade In` khác nhau (ví dụ `Curve` trong `CurveSelectionColumn`), sau đó bấm nút Save (`Icons.Rounded.Save`) trên TopAppBar.
  6. Thoát màn hình, mở lại `EditTransitionScreen` của playlist đó kiểm tra, rồi thử tắt `Switch` về Global và bấm Save lần nữa.
- **Kết quả kỳ vọng:**
  - Khi chọn `TransitionMode.NONE`, khối `TransitionDurationSection` và `TransitionCurvesSection` thu gọn biến mất mượt (`AnimatedVisibility` + `expandVertically`/`shrinkVertically`); khi chọn `OVERLAP`, các khối này bung ra đầy đủ.
  - `ExpressiveMorphingToggle` trượt indicator dạng pill mượt (`300ms`) và đổi màu chữ.
  - Bấm Save hiện `Snackbar` (`R.string.transition_snackbar_saved` khi có custom override, hoặc `R.string.transition_snackbar_using_global` khi về global) và giá trị lưu bền vững khi mở lại màn hình.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay toàn bộ thao tác bật custom override, chuyển `None` ↔ `Crossfade`, kéo slider quan sát `CrossfadeVisualizer`, chọn curve và Save, lưu clip `TC-LIB-023.mp4`.
  - **Đo đạc / Công cụ:** Xác nhận khi mở `Screen.EditTransition` không có `playlistId` (từ Settings) thì `TransitionSummaryCard` ẩn switch override (`isPlaylistScope == false`).

### TC-LIB-024: Trường hợp biên `PlaylistDetailScreen` — Folder-as-Playlist chỉ đọc, bài hát trùng lặp & hủy kéo
- **Màn hình / Tính năng:** `PlaylistDetailScreen` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/PlaylistDetailScreen.kt` (Route: `Screen.PlaylistDetail`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Một playlist thông thường có **cùng 1 bài hát xuất hiện 2 lần** (ví dụ ở vị trí 0 và vị trí 3).
  - Tab `FOLDERS` ở `Playlist View` có ít nhất 1 thư mục (`FOLDER_PLAYLIST_PREFIX`).
- **Các bước thực hiện:**
  1. Từ tab `FOLDERS` (`Playlist View`), mở một `FolderPlaylistItem` sang `PlaylistDetailScreen`. Kiểm tra TopAppBar và phần header điều khiển.
  2. Quay lại, mở playlist thông thường có bài hát trùng lặp 2 lần.
  3. Bật `Reorder`, kéo bài trùng lặp ở vị trí 3 lên vị trí 1 nhưng giữa chừng hủy thao tác/thả ngay tại chỗ, sau đó kéo lại chính xác lên vị trí 1 và thả.
  4. Bật `Remove`, bấm xóa đúng bản sao ở vị trí 1 (hoặc vị trí 3) và quan sát bản sao còn lại.
- **Kết quả kỳ vọng:**
  - Với Folder Playlist (`isFolderPlaylist == true`), nút `MoreVert` trên TopAppBar và toàn bộ hàng nút `Add / Remove / Reorder` bị ẩn hoàn toàn; nếu thư mục rỗng, hiển thị thông báo `playlist_empty_folder_label` thay vì gợi ý thêm bài.
  - Danh sách sử dụng `buildReorderablePlaylistEntries` với `stableKey = "${song.id}#$occurrence"` nên không bị crash `IllegalArgumentException: Key was already used` của `LazyColumn` khi có bài trùng lặp.
  - Xóa đúng 1 bản sao tại `removalIndex` mà không xóa nhầm cả 2 bản sao; hủy kéo hoặc thả tại chỗ không làm lệch `lastMovedFrom`/`lastMovedTo` ở các lần kéo tiếp theo.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay Folder Playlist ở chế độ chỉ đọc và cảnh kéo/xóa bài hát trùng lặp trong playlist thường, lưu clip `TC-LIB-024.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra logcat không có exception trùng key Compose hoặc `IndexOutOfBoundsException`.

---

## 4. Playlist Creation / Edit Modals & `SongPickerBottomSheet`

### TC-LIB-025: Tạo Playlist mới (Manual 2 bước & Smart Playlist 1 bước) với `CreatePlaylistDialog` và `ImageCropView`
- **Màn hình / Tính năng:** `PlaylistCreationTypeDialog` & `CreatePlaylistDialog` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/PlaylistCreationDialogs.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/CreatePlaylistScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/ImageCropView.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đang ở `Screen.Library` tab `PLAYLISTS` và có ảnh mẫu trong bộ nhớ máy.
- **Các bước thực hiện:**
  1. Bấm nút `New` trên `LibraryActionRow` để mở `PlaylistCreationTypeDialog`, chọn `Manual` -> mở `CreatePlaylistDialog`.
  2. Kiểm tra nút FAB `Next`: khi tên playlist còn trống thì nút bị làm mờ và không chuyển bước. Nhập tên playlist.
  3. Thử đủ 3 tab ảnh bìa: `Default`, `Image` (chọn ảnh qua `imagePickerLauncher` -> thao tác zoom/pan trên `ImageCropView`), và `Icon` (chọn màu, icon, thử đổi `PlaylistShapeType`: `Circle`, `SmoothRect` với slider corner/smoothness, `Star` với slider curve/rotation/scale/sides).
  4. Bấm `Next` sang Bước 1 (`SongPickerSelectionPane`), chọn 3 bài hát rồi bấm `Create`; kiểm tra Toast `library_toast_playlist_created` và playlist mới hiển thị đúng hình dạng/bìa/số bài.
  5. Mở lại `CreatePlaylistDialog`, chuyển `PlaylistCreationMode` sang `SMART`, chọn 1 quy tắc `SmartPlaylistRule` (ví dụ `TOP_PLAYED`, `RECENTLY_PLAYED`, `FORGOTTEN_FAVORITES`, `NEW_GEMS`), nhập tên và bấm `Create` ngay ở Bước 0.
- **Kết quả kỳ vọng:**
  - `MANUAL`: `Next` chuyển mượt sang `SongPickerSelectionPane` (`slideInHorizontally` + `fadeIn`), nút `Close` trên TopAppBar đổi thành `ArrowBack`, bấm `BackHandler` quay lại Bước 0 giữ nguyên dữ liệu đã nhập.
  - Bìa `Image`: `ImageCropView` giới hạn zoom `1f..5f` và kẹp `pan` trong vùng nhìn thấy (`coerceIn(-maxPan, maxPan)`), lưu đúng `cropScale`, `cropPanX`, `cropPanY`.
  - Bìa `Icon`: lưu đúng `coverColor`, `coverIcon`, `coverShapeType` và `coverShapeDetail1..4` (`PlaylistShapeType.SmoothRect` / `Star`), hiển thị khớp trong danh sách tab `PLAYLISTS`.
  - `SMART`: nút chính ở Bước 0 hiển thị `Create` thay vì `Next` và tạo playlist thông minh 1 bước với `smartRuleKey` tương ứng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay cả luồng `MANUAL` (bao gồm crop ảnh `ImageCropView` & chỉnh shape `Star`/`SmoothRect`) và luồng `SMART`, lưu clip `TC-LIB-025.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra hình dạng cover của playlist mới tạo trên `LibraryPlaylistsTab` khớp với cấu hình đã chọn.

### TC-LIB-026: Luồng `PlaylistCreationTypeDialog` & `CreateAiPlaylistDialog` (trạng thái chưa có API Key vs tạo bằng AI)
- **Màn hình / Tính năng:** `PlaylistCreationTypeDialog` & `CreateAiPlaylistDialog` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/PlaylistCreationDialogs.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryScreen.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Trường hợp A: Chưa cấu hình AI provider API key (`hasActiveAiProviderApiKey == false`).
  - Trường hợp B: Đã cấu hình API key hợp lệ (`hasActiveAiProviderApiKey == true`) và có mạng.
- **Các bước thực hiện:**
  1. *(Trường hợp A)* Ở tab `PLAYLISTS`, bấm `New` mở `PlaylistCreationTypeDialog`. Quan sát card `AI Playlist` và nút `Setup API Key`.
  2. Bấm nút `Setup API Key` để kiểm tra điều hướng sang `Screen.SettingsCategory.createRoute("ai")`.
  3. *(Trường hợp B)* Thiết lập API key xong, quay lại `PLAYLISTS` → `New` → chọn `AI Playlist` để mở `CreateAiPlaylistDialog`.
  4. Nhập tên playlist tùy chọn, prompt mô tả, chọn chip `Mood`, `Activity`, `Era`, kéo `Energy` / `Discovery` level (1–5), đặt `Min songs = 8`, `Max songs = 15`, bật `Prioritize favorites` / `Avoid explicit`, quan sát thẻ `Prompt preview` cập nhật theo thời gian thực.
  5. Bấm nút `Reset` để kiểm tra khôi phục mặc định (`12..24`, xóa prompt), sau đó nhập lại prompt hợp lệ và bấm `Generate`.
- **Kết quả kỳ vọng:**
  - Khi chưa có API key: card `AI Playlist` ở trạng thái disabled (`isAiEnabled == false`, icon `Key`) và hiển thị nút `Setup API Key` điều hướng đúng tới cài đặt AI.
  - Khi đã có API key: `CreateAiPlaylistDialog` cập nhật `generatedPromptPreview` theo từng lựa chọn; nút `Reset` đưa toàn bộ trường về mặc định (`minSongsInput = "12"`, `maxSongsInput = "24"`, `energyLevel = 3`, `discoveryLevel = 3`, `prioritizeFavorites = true`, `avoidExplicit = false`).
  - Bấm `Generate` chuyển nút sang trạng thái `LoadingIndicator` + chữ đang tạo (`isGenerating == true`), khóa mọi control (`controlsEnabled = false`), và tự đóng dialog khi `isGenerating` kết thúc với `aiError == null`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay cả trạng thái thiếu API key lẫn luồng nhập đầy đủ thông số, Reset và Generate trong `CreateAiPlaylistDialog`, lưu clip `TC-LIB-026.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra playlist AI vừa tạo xuất hiện trong tab `PLAYLISTS` với cờ `isAiGenerated = true`.

### TC-LIB-027: Thêm bài vào Playlist (`PlaylistBottomSheet`), tạo nhanh (`CreatePlaylistDialogRedesigned`) & sửa Playlist (`EditPlaylistDialog`)
- **Màn hình / Tính năng:** `PlaylistBottomSheet`, `CreatePlaylistDialogRedesigned`, `EditPlaylistDialog` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/PlaylistBottomSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/PlaylistContainer.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/CreatePlaylistScreen.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Có sẵn >= 3 playlist; bài hát A hiện đã nằm trong Playlist 1 nhưng chưa nằm trong Playlist 2.
- **Các bước thực hiện:**
  1. Mở `SongInfoBottomSheet` của bài hát A → bấm `Playlist` để mở `PlaylistBottomSheet` (chế độ 1 bài).
  2. Quan sát trạng thái checkbox ban đầu, thử gõ vào ô tìm kiếm playlist, bỏ tick Playlist 1, tick Playlist 2 và bấm FAB `Save`.
  3. Mở `PlaylistBottomSheet` từ `MultiSelectionBottomSheet` với 3 bài hát (chế độ nhiều bài): quan sát tiêu đề `Add 3 songs` và các checkbox khởi tạo không chọn sẵn; bấm nút `New` để mở `CreatePlaylistDialogRedesigned`, nhập tên mới và bấm `Create`.
  4. Mở `PlaylistDetailScreen` của một playlist → menu `MoreVert` → `Edit playlist` (`EditPlaylistDialog`): sửa tên, đổi ảnh bìa/shape và bấm `Save`.
- **Kết quả kỳ vọng:**
  - Chế độ 1 bài: `PlaylistBottomSheet` tự pre-select các playlist đã chứa bài hát A; khi bỏ tick Playlist 1 và tick Playlist 2 rồi bấm `Save`, bài A bị gỡ khỏi Playlist 1 và thêm vào Playlist 2.
  - Chế độ nhiều bài: mọi checkbox bắt đầu ở `false` (additive only); khi chưa có playlist nào tick, FAB Save mờ (`alpha = 0.4f`) và không thực thi khi bấm.
  - `CreatePlaylistDialogRedesigned` tạo playlist mới kèm cả 3 bài hát đang chọn, đóng dialog & sheet và hiển thị Toast `playlist_sheet_created_and_songs_added`.
  - `EditPlaylistDialog` nạp đúng tên/ảnh/màu/icon/shape hiện tại của playlist và lưu thành công các thay đổi qua `playlistViewModel.updatePlaylistParameters`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay luồng pre-select 1 bài, luồng batch add + `CreatePlaylistDialogRedesigned`, và luồng `EditPlaylistDialog`, lưu clip `TC-LIB-027.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra nội dung Playlist 1, Playlist 2 và playlist vừa tạo/sửa sau khi thao tác.

### TC-LIB-028: Trường hợp biên `SongPickerBottomSheet` & `CreateAiPlaylistDialog` — Lọc yêu thích, `StorageFilter.OFFLINE`, chặn đóng khi đang tạo & validation Min/Max
- **Màn hình / Tính năng:** `SongPickerBottomSheet`, `SongPickerSelectionPane`, `CreateAiPlaylistDialog` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/SongPickerBottomSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/PlaylistCreationDialogs.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thư viện có bài hát yêu thích, bài hát thường và (nếu có) bài hát cloud cũ (`telegramFileId` / `neteaseId` / `gdriveFileId` / `navidromeId` / `jellyfinId`).
  - *Lưu ý dữ liệu cloud:* Nguồn cloud đã bị gỡ khỏi app (commit `6dda67d`), nên bản cài mới không thể tạo bài cloud. Chỉ kiểm được trên máy nâng cấp từ bản cũ còn dòng `songs.source_type != 0`, hoặc DB test được chèn sẵn một dòng như vậy. Nếu không có dữ liệu này, ghi `Blocked` cho riêng phần bài cloud và vẫn chạy các bước còn lại.
- **Các bước thực hiện:**
  1. Mở `SongPickerBottomSheet` (từ `PlaylistDetailScreen` → `Add`): bật chip `Favorites` (`favoritesOnly = true`), sau đó gõ từ khóa tìm kiếm; quan sát kết quả và thử kéo `ExpressiveScrollBar`.
  2. Tắt chip `Favorites`, tìm kiếm tên một bài hát cloud (nếu có) để kiểm tra bộ lọc `StorageFilter.OFFLINE` mặc định trong `SongPickerSelectionPane`.
  3. Mở `CreateAiPlaylistDialog`: để trống toàn bộ prompt và chips, bấm `Generate`; sau đó nhập prompt, để trống ô `Min songs` hoặc nhập `min = 300`, `max = 2` và bấm `Generate`.
  4. Nhập dữ liệu hợp lệ và bấm `Generate`: trong lúc `isGenerating == true`, thử bấm nút Close `X` ở góc trên trái và bấm nút Back hệ thống.
- **Kết quả kỳ vọng:**
  - `SongPickerSelectionPane`: khi bật `Favorites` + tìm kiếm, danh sách chỉ hiển thị bài khớp từ khóa VÀ nằm trong `favoriteIds`; khi `searchQuery` trống và không có bài yêu thích, hiển thị `SongPickerEmptyState` đúng thông điệp `StorageFilter.OFFLINE` mà không bị cắt ở đáy.
  - `SongPickerSelectionPane` tự động ép `StorageFilter.OFFLINE` nên không cho phép chọn nhầm bài cloud thuần túy vào playlist nội bộ.
  - `CreateAiPlaylistDialog`: prompt rỗng hiện thẻ lỗi `playlist_creation_ai_error_add_instruction`; Min/Max rỗng hiện `playlist_creation_ai_error_song_range`; giá trị ngoài khoảng tự chuẩn hóa vào `5..150` và hoán đổi `min <= max`.
  - Khi `isGenerating == true`, nút Close bị vô hiệu (`enabled = !isGenerating`) và `onDismissRequest` bị chặn (`if (!isGenerating) onDismiss()`), ngăn việc hủy ngang UI làm kẹt trạng thái.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay kiểm tra filter `Favorites` + search trên `SongPickerBottomSheet` và các case validation/chặn đóng trên `CreateAiPlaylistDialog`, lưu clip `TC-LIB-028.mp4`.
  - **Đo đạc / Công cụ:** Xác nhận thẻ lỗi `errorContainer` hiển thị rõ ràng và không bị che bởi `BottomAppBar`.

---

## 5. `SearchScreen` (Room FTS, Filter, `GenreCategoriesGrid`, Multi-Select & IME)

### TC-LIB-029: Tìm kiếm toàn văn Room FTS (`songs_fts`), 5 `SearchFilterChip`, phát/mở kết quả và double-tap tab Search
- **Màn hình / Tính năng:** `SearchScreen`, `SearchStateHolder`, `MusicDao.searchSongsLimited` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/SearchStateHolder.kt`, `app/src/main/java/com/theveloper/pixelplay/data/database/MusicDao.kt` (Route: `Screen.Search`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thư viện có đủ bài hát, album, nghệ sĩ, playlist có tên/từ khóa chung (ví dụ `"Love"` hoặc tên nghệ sĩ).
- **Các bước thực hiện:**
  1. Từ màn hình khác (như `HomeScreen`), chuyển sang `Screen.Search`, sau đó bấm lần thứ hai vào icon `Search` trên thanh điều hướng đáy (kiểm tra `searchNavDoubleTapEvents`).
  2. Nhập một từ khóa chung vào `DockedSearchBar`, đợi qua ngưỡng debounce `300ms` (`SEARCH_DEBOUNCE_MS`).
  3. Quan sát nhóm kết quả ở `SearchFilterType.ALL` (theo thứ tự section: Songs, Albums, Artists, Playlists).
  4. Chạm lần lượt các `SearchFilterChip`: `SONGS` (lưu ý `titleOnly = true` ở `MusicRepositoryImpl.searchAll`), `ALBUMS`, `ARTISTS`, `PLAYLISTS`, rồi quay lại `ALL`.
  5. Chạm vào 1 bài hát để phát (`playbackQueue = songResultsQueue`), chạm vào thân card Album/Artist/Playlist để mở màn hình Detail tương ứng, và chạm nút Play tròn bên phải card Album/Artist/Playlist để phát trực tiếp.
- **Kết quả kỳ vọng:**
  - Double-tap tab Search trên navigation bar tự focus vào `SearchBarDefaults.InputField` (`searchInputFocusRequester`) và bật bàn phím mềm.
  - Chip `ALL` trả về kết quả đa loại đúng từ khóa (FTS `songs_fts MATCH` trên `title` và `artist_name`, cộng tìm album/artist/playlist); chip `SONGS` chỉ khớp theo `title` (`titleOnly = true`); các chip còn lại lọc đúng loại tương ứng.
  - Chạm bài hát phát ngay bài đó với queue `Search: <query>`; chạm thân card điều hướng đúng `AlbumDetail` / `ArtistDetail` / `PlaylistDetail`; chạm nút Play tròn phát ngay mà không điều hướng màn hình.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác double-tap mở bàn phím, gõ từ khóa, đổi qua lại 5 `SearchFilterChip`, bấm mở detail và phát trực tiếp từ kết quả, lưu clip `TC-LIB-029.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra logcat hoặc Database Inspector xác nhận truy vấn dùng `songs_fts MATCH` và playlist rỗng báo Toast `search_toast_empty_playlist` khi bấm Play.

### TC-LIB-030: Duyệt `GenreCategoriesGrid` ở trạng thái trống từ khóa và `GenreMultiSelectionOptionSheet`
- **Màn hình / Tính năng:** `SearchScreen`, `GenreCategoriesGrid`, `GenreMultiSelectionOptionSheet` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreCategoriesGrid.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/GenreMultiSelectionOptionSheet.kt` (Route: `Screen.Search`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thư viện có ít nhất 4 thể loại (`genres.size >= 4`).
- **Các bước thực hiện:**
  1. Mở `Screen.Search` với ô tìm kiếm trống (`searchQuery.isBlank()` -> `showGenreBrowse == true`).
  2. Chạm nút chuyển đổi Grid/List (`onToggleViewMode`) ở bên phải tiêu đề `Browse by genre`: kiểm tra nút bo góc thay đổi mượt (`12.dp <-> 50.dp` bằng `fastSpatialSpec()`) và trạng thái lưu bền vững sau khi tắt/mở app.
  3. Nhấn giữ vào 1 `GenreCard` để kích hoạt Multi-Selection thể loại, chạm chọn thêm 1 thể loại nữa.
  4. Kiểm tra `SelectionActionRow` và `SelectionCountPill` xuất hiện trên `GenreCategoriesGrid`, chạm `Options` để mở `GenreMultiSelectionOptionSheet`.
  5. Kiểm tra `StackedGenrePreviews` (màu theo `GenreThemeUtils`) và thử `Play`, `Queue Next`, `Add to Queue`, `Playlist`.
- **Kết quả kỳ vọng:**
  - Ở trạng thái trống từ khóa, `SearchScreen` hiển thị `GenreCategoriesGrid` (Grid `minSize = 180.dp` hoặc List 1 cột).
  - Nhấn giữ `GenreCard` kích hoạt haptic `LongPress`, hiện badge thứ tự và `SelectionActionRow`; `GenreMultiSelectionOptionSheet` thực thi chính xác tổng hợp bài hát từ các thể loại đã chọn (`getSongsForGenres(selectedGenres)`) để phát, xếp hàng chờ hoặc mở `PlaylistBottomSheet`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác đổi Grid/List `GenreCategoriesGrid` và chọn nhiều thể loại mở `GenreMultiSelectionOptionSheet`, lưu clip `TC-LIB-030.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra DataStore `isGenreGridView` giữ đúng chế độ hiển thị sau khi khởi động lại app.

### TC-LIB-031: Hiệu năng tìm kiếm tức thời Room FTS khi gõ liên tục trên thư viện 5.000+ bài
- **Màn hình / Tính năng:** `SearchScreen`, `SearchStateHolder`, `MusicDao` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/SearchStateHolder.kt` (Route: `Screen.Search`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Bản **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`), thư viện **>= 5.000 bài hát** đã lập chỉ mục `songs_fts`.
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Mở `Screen.Search`, chạm vào `DockedSearchBar` và gõ liên tục một chuỗi 8–10 ký tự (ví dụ `"symphony"` hoặc `"remix"`), dừng khoảng `400ms` ở giữa và cuối từ để quan sát kết quả cập nhật sau debounce `300ms`.
  3. Cuộn nhanh danh sách `SearchResultsList` lên/xuống khi `SearchFilterType.ALL` đang trả về nhiều loại item cùng lúc.
  4. Bấm nút `Close` (`X`) xóa từ khóa để kích hoạt `AnimatedContent` chuyển mượt từ `SearchResultsList` về `GenreCategoriesGrid`.
  5. Thu `framestats` và trace Perfetto.
- **Kết quả kỳ vọng:**
  - Thời gian từ lúc hết debounce `300ms` đến khi kết quả FTS hiển thị trên UI **<= 150ms** (tổng từ lúc ngừng gõ đến khi hiện kết quả **<= 450ms**).
  - Trong lúc gõ phím và cuộn danh sách kết quả không có hiện tượng treo bàn phím hay bỏ sót ký tự; FPS đạt **>= 58/115 fps**, `P95 frame time <= 16.6ms` (60Hz) / `<= 8.3ms` (120Hz), `Janky frames < 2%`.
  - Xóa từ khóa chuyển mượt sang `GenreCategoriesGrid` không khựng khung hình.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps" + "Profile HWUI rendering", quay quá trình gõ liên tục, cuộn kết quả và bấm xóa từ khóa, lưu clip `TC-LIB-031.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `framestats` -> `TC-LIB-031_gfxinfo.txt`, `Perfetto` -> `TC-LIB-031.perfetto-trace` (quan sát query thread `Dispatchers.IO` không chặn Main thread).

### TC-LIB-032: Trường hợp biên `SearchScreen` — Race condition khi gõ/xóa nhanh, `EmptySearchResults` & hiện trạng `SearchHistoryList`
- **Màn hình / Tính năng:** `SearchScreen` & `SearchStateHolder` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/SearchStateHolder.kt` (Route: `Screen.Search`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thư viện có ít nhất 1.000 bài hát.
- **Các bước thực hiện:**
  1. Trên `SearchScreen`, gõ thật nhanh từ khóa có rất nhiều kết quả (ví dụ `"a"`) rồi ngay lập tức (trong `< 150ms`) đổi sang từ khóa cực hẹp hoặc không tồn tại (`"zzzzqqqq"`).
  2. Quan sát màn hình `EmptySearchResults` (thông điệp `No results for "zzzzqqqq"`).
  3. Gõ `"a"` rồi bấm ngay nút xóa `X` (`searchQuery = ""`) trước khi query kịp chạy xong.
  4. Xoay màn hình Portrait ↔ Landscape khi đang giữ một từ khóa tìm kiếm và một chip filter (ví dụ `ALBUMS`).
  5. Kiểm tra màn hình khi ô tìm kiếm trống: xác minh hiện trạng UI đang hiển thị `GenreCategoriesGrid` thay vì `SearchHistoryList` (dù `SearchHistoryList` và `SearchHistoryDao` có tồn tại trong `SearchScreen.kt` & `SearchStateHolder.kt`, nhánh `isGenreMode` chưa gắn `SearchHistoryList`).
- **Kết quả kỳ vọng:**
  - Cơ chế `latestSearchRequestId` + `collectLatest` hủy bỏ kết quả cũ: khi đã đổi sang `"zzzzqqqq"` hoặc đã xóa trắng ô tìm kiếm, danh sách kết quả của `"a"` KHÔNG bao giờ nhảy đè ngược lên UI.
  - `EmptySearchResults` hiển thị đúng query hiện tại và không crash với ký tự đặc biệt FTS (ví dụ `"a*b\"c()"`, dấu nháy, dấu gạch nối).
  - Xoay màn hình giữ nguyên `searchQuery` (`rememberSaveable`) và `selectedSearchFilter`.
  - Xác nhận minh bạch: khi `searchQuery.isBlank()`, app chỉ hiển thị `GenreCategoriesGrid`, không hiển thị danh sách lịch sử tìm kiếm cũ trên UI hiện tại.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác gõ nhanh từ khóa rộng -> hẹp -> xóa nhanh, nhập ký tự đặc biệt FTS và xoay màn hình, lưu clip `TC-LIB-032.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra logcat không có `SQLiteException: fts5: syntax error` khi nhập ký tự đặc biệt.

### TC-LIB-033: Trường hợp biên `SearchScreen` — Đệm IME/Navigation Rail và thứ tự `BackHandler` khi đang chọn nhiều kết quả
- **Màn hình / Tính năng:** `SearchScreen` — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt` (Route: `Screen.Search`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Có kết quả tìm kiếm dài (hiển thị nhiều section Songs/Albums/Playlists) trên Phone và trên Tablet (`useNavigationRail == true`).
- **Các bước thực hiện:**
  1. Tìm từ khóa trả về >= 15 kết quả, giữ bàn phím IME mở và cuộn `SearchResultsList` tới dòng cuối cùng.
  2. Thu gọn bàn phím IME (khi đang phát nhạc hiển thị `MiniPlayer`) và cuộn tới dòng cuối cùng.
  3. Nhấn giữ chọn 2 bài hát (hoặc 2 album / 2 playlist) ngay trong `SearchResultsList` để bật `SelectionActionRow`, rồi bấm nút Back hệ thống (`BackHandler(enabled = anySelectionMode)`).
  4. Lặp lại thao tác kiểm tra `DockedSearchBar` và khoảng cách đáy trên Tablet `useNavigationRail == true` (`TabletPaneTokens`).
- **Kết quả kỳ vọng:**
  - Khi IME mở (`imePadding > 8.dp`), `contentPadding.bottom` bằng đúng `imePadding`, item cuối cùng cuộn lên trên bàn phím hoàn toàn không bị che; khi IME đóng, item cuối cuộn cao hơn `MiniPlayerHeight + systemBarPaddingBottom`.
  - Bấm Back hệ thống khi `anySelectionMode == true` chỉ thoát chế độ chọn (`multiSelectionState`, `playlistSelectionState`, `selectedAlbums`, `selectedGenres`), không thoát `Screen.Search` và không hiện lại `SearchFilterChip` bị chồng lấn.
  - Trên Tablet, thanh tìm kiếm giới hạn độ rộng `widthIn(max = 720.dp)` căn giữa đẹp mắt phía trên `Surface` bo góc `TabletPaneTokens.CornerRadius`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác cuộn tới item cuối khi bật/tắt IME và bấm Back thoát multi-selection trong kết quả tìm kiếm, lưu clip `TC-LIB-033.mp4`.
  - **Đo đạc / Công cụ:** Dùng `Layout Inspector` kiểm tra `contentPadding` đáy trên Phone và Tablet.

---

## 6. `SongInfoBottomSheet` (Options / Info, Tone Picker / `WRITE_SETTINGS`, Watch UI Scope)

### TC-LIB-034: `SongInfoBottomSheet` — Chuyển 2 tab `Options` ↔ `Info`, các nút hành động và điều hướng Album/Artist/Genre
- **Màn hình / Tính năng:** `SongInfoBottomSheet` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/SongInfoBottomSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/SongInfoBottomSheetViewModel.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Có ít nhất 1 bài hát hợp lệ có nhiều nghệ sĩ (`song.artists.size > 1`), có Album, Genre và thông số âm thanh đầy đủ (`sampleRate`, `bitrate`, `mimeType`).
- **Các bước thực hiện:**
  1. Từ `LibrarySongsTab` (hoặc `AlbumDetail` / `SearchScreen`), bấm icon `MoreVert` trên bài hát mẫu để mở `SongInfoBottomSheet`.
  2. Trên trang `Options` (page 0): bấm giữ nhẹ quan sát hiệu ứng chuyển trọng số (`weightPlay`, `weightFavorite`, `weightShare`, `weightQueue`, `weightNext`), sau đó thử lần lượt `Play`, `Favorite` (kiểm tra hình dạng `AbsoluteSmoothCornerShape` chuyển `60.dp <-> 26.dp`), `Share` (`Intent.ACTION_SEND`), `Add to Queue`, `Queue Next`, `Playlist` (`PlaylistBottomSheet`), và `Delete`.
  3. Vuốt ngang sang trang `Info` (page 1) hoặc bấm tab `Info` trên `PrimaryTabRow` ở đáy sheet: quan sát chiều cao sheet chuyển mượt bằng `animateContentSize`.
  4. Kiểm tra các dòng `SongInfoSegmentedListItem`: `Duration`, `Genre`, `Album`, `Artist`, `Audio Format` (`kHz · kbps · FORMAT`), và `Path`/`Provider` (`SongLocationInfo`).
  5. Chạm lần lượt dòng `Genre`, dòng `Album`, và dòng `Artist` (với bài có >= 2 nghệ sĩ để mở `PlayerArtistPickerBottomSheet`, chọn 1 nghệ sĩ).
- **Kết quả kỳ vọng:**
  - `HorizontalPager` 2 trang và `PrimaryTabRow` ở đáy đồng bộ 2 chiều; khi đổi trang, `animateContentSize` co giãn mượt mà không nhảy khựng.
  - `Options`: tất cả action Row 1–3 thực thi đúng nghiệp vụ; `Share` mở Share Sheet đúng URI bài hát.
  - `Info`: hiển thị chính xác thời lượng, định dạng âm thanh (từ `onLoadAudioMeta`) và đường dẫn file (`SongLocationInfo`); chạm `Genre` mở `Screen.GenreDetail`, chạm `Album` mở `Screen.AlbumDetail`, chạm `Artist` khi có `> 1` nghệ sĩ mở `PlayerArtistPickerBottomSheet` và điều hướng đúng `Screen.ArtistDetail` của nghệ sĩ được chọn.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác mở `SongInfoBottomSheet`, test các nút ở `Options`, vuốt sang `Info` kiểm tra metadata và chạm vào `Artist` nhiều nghệ sĩ, lưu clip `TC-LIB-034.mp4`.
  - **Đo đạc / Công cụ:** Xác nhận `animateContentSize` không làm rung nút `PrimaryTabRow` cố định ở đáy sheet.

### TC-LIB-035: Đặt nhạc chuông / thông báo / báo thức trên `SongInfoBottomSheet` (`ToneTargetPickerDialog` & `WRITE_SETTINGS`)
- **Màn hình / Tính năng:** `SongInfoBottomSheet` (`RingtoneActionButton`, `ToneTargetPickerDialog`, `ToneConfirmationDialog`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/SongInfoBottomSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/SongInfoBottomSheetViewModel.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Quyền `Modify system settings` (`Settings.System.canWrite`) của PixelPlayer ban đầu đang **Tắt**.
  - Có 1 bài hát MP3/FLAC nội bộ làm nhạc chuông mẫu.
- **Các bước thực hiện:**
  1. Mở `SongInfoBottomSheet` của bài hát nội bộ, bấm nút `RingtoneActionButton` ("Set sound as...").
  2. Trong `ToneTargetPickerDialog`, kiểm tra đủ 3 lựa chọn (`ToneTarget.Ringtone`, `ToneTarget.Notification`, `ToneTarget.Alarm`), chọn `Ringtone`.
  3. Trong `ToneConfirmationDialog`, kiểm tra tên bài hát và loại âm thanh hiển thị đúng, bấm Confirm (`song_info_tone_confirm_action`).
  4. Khi hệ thống chuyển sang màn hình `Settings.ACTION_MANAGE_WRITE_SETTINGS` (do chưa có quyền `WRITE_SETTINGS`), bật công tắc `Allow modify system settings` rồi bấm Back quay lại app.
  5. Kiểm tra Toast kết quả và vào Settings → Sound & vibration của hệ thống kiểm tra nhạc chuông hiện tại.
- **Kết quả kỳ vọng:**
  - `ToneTargetPickerDialog` hiển thị đủ 3 tùy chọn kèm icon riêng (`MusicNote`, `notifications_active`, `alarm`); chọn mục nào thì `ToneConfirmationDialog` hiển thị đúng `confirmLabelResId`.
  - Khi thiếu quyền, `ringtonePermissionLauncher` mở đúng `Settings.ACTION_MANAGE_WRITE_SETTINGS` cho gói app; ngay sau khi cấp quyền và quay về app, launcher tự động tiếp tục gọi `onSetSongAsTone(pendingSong, pendingTarget)` mà không bắt người dùng thao tác lại từ đầu, hiển thị Toast thành công và cập nhật nhạc chuông hệ thống.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay toàn bộ chuỗi: `RingtoneActionButton` -> `ToneTargetPickerDialog` -> `ToneConfirmationDialog` -> cấp quyền System Settings -> quay về nhận Toast thành công, lưu clip `TC-LIB-035.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra lại bằng cách lặp lại với `Notification` và `Alarm` khi đã có quyền (không mở lại Settings nữa).

### TC-LIB-036: Trường hợp biên `SongInfoBottomSheet` — Bài Cloud (`!isSongEditable`), từ chối `WRITE_SETTINGS` và ranh giới hiển thị "Send to Watch"
- **Màn hình / Tính năng:** `SongInfoBottomSheet` (`Row4Actions` vs `RingtoneActionButton`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/SongInfoBottomSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/SongInfoBottomSheetViewModel.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Có 1 bài hát nội bộ (`isSongEditable == true`) và 1 bài hát cloud cũ (`contentUriString` dạng `telegram://`, `netease://`, `navidrome://`, `jellyfin://`…, `isSongEditable == false`).
  - *Lưu ý dữ liệu cloud:* Nguồn cloud đã bị gỡ khỏi app (commit `6dda67d`), nên bản cài mới không thể tạo bài cloud. Chỉ kiểm được trên máy nâng cấp từ bản cũ còn dòng `songs.source_type != 0`, hoặc DB test được chèn sẵn một dòng như vậy. Nếu không có dữ liệu này, ghi `Blocked` cho riêng phần bài cloud và vẫn chạy các bước còn lại.
  - Quyền `WRITE_SETTINGS` đang tắt.
- **Các bước thực hiện:**
  1. Mở `SongInfoBottomSheet` trên bài hát cloud (`isSongEditable == false`): quan sát header (nút Edit `Icons.Rounded.Edit` có xuất hiện không) và trang `Info` (`SongLocationInfo` với icon `Cloud` và tên Provider).
  2. Mở `SongInfoBottomSheet` trên bài hát nội bộ: thực hiện flow `RingtoneActionButton` -> xác nhận -> sang màn hình System `WRITE_SETTINGS` nhưng **KHÔNG bật quyền** và bấm Back quay lại app.
  3. Quan sát hàng hành động thứ 4 ở cuối trang `Options` (phía dưới `Row3Actions`): kiểm tra nút đang hiển thị thực tế là `RingtoneActionButton` hay `Row4Actions` ("Send to Watch").
  4. Kiểm tra trạng thái khi `SongInfoBottomSheet` được mở ở chế độ `isContainedInCard = true` (trên tablet/player card overlay).
- **Kết quả kỳ vọng:**
  - Với bài hát cloud (`!isSongEditable`), nút `Edit` ở góc phải header bị ẩn (`if (isSongEditable)`), không cho phép mở `EditSongSheet`; tab `Info` hiển thị đúng tên nhà cung cấp cloud kèm icon `Icons.Rounded.Cloud`.
  - Khi từ chối cấp quyền `WRITE_SETTINGS` và quay lại app, không bị crash; `ringtonePermissionLauncher` nhận `hasSystemWritePermission() == false`, xóa `pendingTonePermissionSong`/`Target` và hiển thị Toast `song_info_ringtone_permission_missing`.
  - Xác nhận minh bạch trạng thái mã nguồn cho phạm vi Watch UI: mặc dù `Row4Actions` (nút "Send to Watch" với các trạng thái unavailable / checking / transferring %) và `SongInfoBottomSheetViewModel.sendSongToWatch` đã được định nghĩa, `SongInfoBottomSheet` hiện tại render trực tiếp `RingtoneActionButton` ở dưới `Row3Actions` và chưa gắn `Row4Actions` vào cây giao diện. *(Luồng Watch transfer E2E thuộc phạm vi Milestone M5).*
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay `SongInfoBottomSheet` trên bài cloud, quay cảnh từ chối `WRITE_SETTINGS`, và quay cuối danh sách `Options` tab, lưu clip `TC-LIB-036.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `Layout Inspector` xác nhận chiều cao `maxPagerHeight` ở `isContainedInCard = true` không bị tràn khung overlay.

---

## 7. `EditSongSheet` & `EditMultipleSongsSheet` (`ImageCropView`, ReplayGain, MediaStore Consent)

### TC-LIB-037: Chỉnh sửa metadata đơn lẻ (`EditSongSheet`), ReplayGain, tìm lời `lrclib.net` và xác nhận ghi MediaStore (Android 11+)
- **Màn hình / Tính năng:** `EditSongSheet`, `MetadataEditStateHolder`, `SongMetadataEditor` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/EditSongSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/MetadataEditStateHolder.kt`, `app/src/main/java/com/theveloper/pixelplay/data/media/SongMetadataEditor.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị chạy Android 11+ (API 30+), có 1 bài hát MP3/FLAC nội bộ mẫu có tag Composer / ReplayGain / Lyrics nhúng hoặc trống.
- **Các bước thực hiện:**
  1. Mở `SongInfoBottomSheet` của bài hát nội bộ → bấm nút `Edit` (`Icons.Rounded.Edit`) để mở `EditSongSheet`.
  2. Kiểm tra dữ liệu khởi tạo được đọc từ DB và `AudioMetadataReader.read(file)` (Title, Artist, Album, AlbumArtist, Composer, Genre, Track, Disc, ReplayGain Track/Album dB, Lyrics).
  3. Chỉnh sửa toàn bộ các trường (bao gồm nhập ReplayGain Track `-4.50`, ReplayGain Album `-5.10`, sửa Lyrics) và bấm nút kính lúp cạnh ô Lyrics để kiểm tra mở trình duyệt tới `https://lrclib.net/search/...`.
  4. Quay lại `EditSongSheet`, bấm `Save` trên `HorizontalFloatingToolbar`.
  5. Khi hộp thoại xin quyền ghi của hệ thống (`MediaStore.createWriteRequest()`) xuất hiện, bấm **Allow**.
  6. Đóng và mở lại `EditSongSheet`, `AlbumDetail`, `SearchScreen` và khởi động lại app để kiểm tra dữ liệu lưu bền vững.
- **Kết quả kỳ vọng:**
  - `EditSongSheet` nạp đúng tag nhúng (`composer`, `replayGainTrackGainDb`, `replayGainAlbumGainDb`, `lyrics`).
  - Nút tìm lời mở đúng URL `lrclib.net` đã encode Title & Artist.
  - Trên Android 11+, `MetadataEditStateHolder.editSongMetadata` phát `IntentSender` từ `MediaStorePermissionHelper.createWriteRequestForSong`; sau khi người dùng nhấn **Allow**, `SongMetadataEditor` ghi tag xuống file vật lý, cập nhật `MusicDao` (gồm cả liên kết `ArtistEntity` / `SongArtistCrossRef` và chỉ mục FTS) và `MediaScanner`.
  - Mở lại `EditSongSheet` và `SearchScreen` hiển thị ngay metadata mới (kể cả ReplayGain dạng `%.2f` và tìm kiếm được theo Title/Artist mới).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay từ lúc mở `EditSongSheet`, sửa các trường + ReplayGain, bấm nút `lrclib.net`, bấm `Save`, đồng ý hộp thoại `MediaStore` và kiểm tra kết quả sau khi mở lại, lưu clip `TC-LIB-037.mp4`.
  - **Đo đạc / Công cụ:** Dùng Database Inspector / kiểm tra file tag thực tế xác nhận ID3/Vorbis/MP4 tags đã ghi xuống file thành công.

### TC-LIB-038: Chọn, crop (`CoverArtCropperDialog`), xóa và reset ảnh bìa trong `EditSongSheet`
- **Màn hình / Tính năng:** `EditSongSheet` (`CoverArtEditorCard`, `CoverArtCropperDialog`) — `app/src/main/java/com/theveloper/pixelplay/presentation/components/EditSongSheet.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị có ảnh JPG/PNG trong thư viện ảnh; bài hát mẫu đang có sẵn ảnh bìa nhúng.
- **Các bước thực hiện:**
  1. Mở `EditSongSheet` của bài hát mẫu, bấm `Change cover` trên `CoverArtEditorCard` để mở Photo Picker (`ActivityResultContracts.PickVisualMedia(ImageOnly)`).
  2. Chọn 1 ảnh chữ nhật từ thư viện để mở `CoverArtCropperDialog`.
  3. Dùng cử chỉ 2 ngón phóng to (`scale` trong khoảng `1f..4f`) và 1 ngón kéo dịch chuyển ảnh trong khung lưới 3x3 (`clampOffset`), rồi bấm `Apply` (`edit_song_action_apply_cover`).
  4. Quan sát ảnh preview mới trên `CoverArtEditorCard`; thử bấm `Reset` (`Icons.Rounded.Restore`) để khôi phục ảnh bìa cũ, sau đó chọn/crop lại 1 ảnh mới khác và bấm `Save` -> Allow `MediaStore`.
  5. Mở lại `EditSongSheet` của bài đó, bấm `Delete cover` (`CoverArtUpdate(isDeletion = true)`), bấm `Save` -> Allow `MediaStore`.
- **Kết quả kỳ vọng:**
  - `CoverArtCropperDialog` khóa pan không cho kéo lòi nền ra ngoài khung vuông (`clampOffset`), lưới 3x3 hiển thị sắc nét, bấm `Apply` xuất `ImageBitmap` qua `Capturable` -> JPEG (`quality = 95`) và cập nhật preview ngay.
  - Bấm `Reset` hủy bỏ `editedCoverArt` / `isCoverArtDeleted` và khôi phục ảnh gốc của bài hát.
  - Sau khi `Save` với ảnh mới: ảnh bìa mới hiển thị đồng bộ trên `LibrarySongsTab`, `SongInfoBottomSheet` và `AlbumCarouselSection`.
  - Sau khi `Save` với `Delete cover`: ảnh bìa nhúng bị xóa và UI hiển thị icon nốt nhạc mặc định.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác chọn ảnh -> zoom/pan trong `CoverArtCropperDialog` -> Reset -> chọn lại & Save -> kiểm tra trên Library, lưu clip `TC-LIB-038.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra kích thước ảnh đầu vào lớn (vd 4000x3000) được `decodeBitmapFromUri` downscale tối đa `2048px` không crash OOM.

### TC-LIB-039: Chỉnh sửa hàng loạt (`EditMultipleSongsSheet`) với giá trị hỗn hợp (`<Mixed values>`) và MediaStore batch consent
- **Màn hình / Tính năng:** `EditMultipleSongsSheet`, `MetadataEditStateHolder` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/EditMultipleSongsSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/MetadataEditStateHolder.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Có ít nhất 3 bài hát nội bộ: bài 1 & 2 khác `Artist` và `Genre`, nhưng cả 3 bài cùng `Album` (ví dụ `"Greatest Hits"`).
- **Các bước thực hiện:**
  1. Từ tab `SONGS`, chọn cả 3 bài hát → mở `MultiSelectionBottomSheet` → chạm icon `Edit` (`onBatchEdit`) ở góc phải trên để mở `EditMultipleSongsSheet`.
  2. Quan sát placeholder của các trường: trường `Artist` & `Genre` (khác nhau) phải hiển thị `"<Mixed values>"`, còn trường `Album` (giống nhau) hiển thị `"Greatest Hits"`.
  3. Chỉ nhập giá trị mới cho trường `Genre` (ví dụ `"Synthwave"`) và `ReplayGain Album` (`"-6.00"`), giữ nguyên các trường còn lại ở trạng thái rỗng/chưa sửa (`null`).
  4. Thử chọn hoặc xóa ảnh bìa hàng loạt trên `BatchCoverArtEditorCard`.
  5. Bấm `Save` trên `HorizontalFloatingToolbar` và đồng ý hộp thoại `MediaStore.createWriteRequest()` gộp cho cả 3 URI.
  6. Kiểm tra từng bài trong 3 bài hát qua `EditSongSheet`.
- **Kết quả kỳ vọng:**
  - `toMixedValueField()` phân biệt chính xác trường có giá trị đồng nhất vs hỗn hợp (`isMixed == true`).
  - Các trường không sửa (`null`) KHÔNG bị ghi đè thành rỗng lên bài hát (giữ nguyên `Artist` riêng của từng bài và `Album` `"Greatest Hits"`).
  - Cả 3 bài đều được cập nhật `Genre = "Synthwave"`, `ReplayGain Album = -6.00 dB` và ảnh bìa mới (nếu có) chỉ bằng **một** hộp thoại xác nhận `MediaStore.createWriteRequest` gộp nhiều URI.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay từ lúc mở `EditMultipleSongsSheet`, kiểm tra placeholder `<Mixed values>`, sửa mỗi `Genre` + `ReplayGain Album`, bấm Save + Allow MediaStore, rồi mở kiểm tra 2 bài riêng lẻ, lưu clip `TC-LIB-039.mp4`.
  - **Đo đạc / Công cụ:** Xác nhận bảng `Genre` trong `SearchScreen` xuất hiện thể loại `"Synthwave"` chứa đủ 3 bài.

### TC-LIB-040: Trường hợp biên `EditSongSheet` & `EditMultipleSongsSheet` — Từ chối quyền MediaStore, dữ liệu sai định dạng & bàn phím IME
- **Màn hình / Tính năng:** `EditSongSheet`, `EditMultipleSongsSheet`, `SongMetadataEditor`, `MetadataEditStateHolder` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/EditSongSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/EditMultipleSongsSheet.kt`, `app/src/main/java/com/theveloper/pixelplay/data/media/SongMetadataEditor.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/MetadataEditStateHolder.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị Android 11+, chọn bài hát chưa từng được cấp quyền ghi MediaStore.
- **Các bước thực hiện:**
  1. Mở `EditSongSheet`, sửa Title và bấm `Save`; khi hộp thoại hệ thống `MediaStore.createWriteRequest()` hiện lên, bấm **Deny** (Từ chối).
  2. Lặp lại thao tác bấm **Deny** đối với `EditMultipleSongsSheet`.
  3. Mở lại `EditSongSheet`: xóa trắng trường `Title` (`""`) rồi bấm `Save` (và cho phép quyền nếu đã cấp).
  4. Nhập chuỗi không phải số vào `ReplayGain Track` (ví dụ `"abc"`) và nhập ký tự chữ/trống vào `Track Number`, bấm `Save`.
  5. Chạm vào ô `Lyrics` ở cuối `LazyColumn` để bật bàn phím IME: quan sát `HorizontalFloatingToolbar` ở đáy (`visible = !isKeyboardVisible`) và khả năng cuộn tới cuối form.
- **Kết quả kỳ vọng:**
  - Khi bấm **Deny** ở hộp thoại `MediaStore.createWriteRequest()`: `onWritePermissionResult(granted = false)` dọn sạch `pendingMetadataEdit` / `pendingBatchMetadataEdit`, hiển thị Toast `metadata_edit_permission_denied_edit_files`, không crash và không làm lệch giữa DB Room và file gốc.
  - Khi `Title` rỗng hoặc `ReplayGain` không hợp lệ (`"abc"`), `SongMetadataEditor` chặn ghi file (`validateMetadataInput` / `parseReplayGainUpdate` trả lỗi) mà không làm hỏng tag file âm thanh.
  - Khi bàn phím IME mở (`isKeyboardVisible == true`), `HorizontalFloatingToolbar` ẩn mượt (`slideOutVertically` + `fadeOut`) để không chắn ô nhập liệu `Lyrics`, và hiện lại ngay khi đóng bàn phím.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác bấm Deny trên MediaStore dialog, nhập Title rỗng / ReplayGain lỗi, và bật/tắt IME tại ô Lyrics, lưu clip `TC-LIB-040.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra logcat tag `SongMetadataEditor` / `MetadataEditStateHolder` xác nhận bắt lỗi validation sạch sẽ.

### TC-LIB-041: Hiệu năng đóng gói ZIP dung lượng lớn (`ZipShareHelper`) & crop ảnh bìa hi-res (`CoverArtCropperDialog`) không tụt FPS / OOM
- **Màn hình / Tính năng:** `ZipShareHelper`, `CoverArtCropperDialog`, `EditSongSheet`, `EditMultipleSongsSheet` — `app/src/main/java/com/theveloper/pixelplay/utils/ZipShareHelper.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/components/EditSongSheet.kt`
- **Loại:** `PERF`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Bản **`benchmark` hoặc `release`** (`com.theveloper.pixelplay`) trên thiết bị RAM 4 GB.
  - Có ít nhất 10 bài FLAC/Hi-Res (tổng > 120 MB) và 1 ảnh PNG/JPG độ phân giải rất lớn (> 12 MP / > 8 MB).
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Chọn 10 bài FLAC trong tab `SONGS`, mở `MultiSelectionBottomSheet` -> bấm Share (`ZipShareHelper.createAndShareZip`), theo dõi độ mượt UI trong khi I/O đang nén trên `Dispatchers.IO`.
  3. Sau khi đóng Share Sheet, mở `EditSongSheet` của 1 bài -> `Change cover` -> chọn ảnh > 12 MP mở `CoverArtCropperDialog`.
  4. Zoom tối đa `4f` và kéo pan liên tục trong 3 giây, sau đó bấm `Apply` (`capturable` + `imageBitmapToJpeg` trên `Dispatchers.IO`) và quan sát spinner `isSaving`.
  5. Thu `framestats`, memory heap (Android Studio Profiler / `dumpsys meminfo com.theveloper.pixelplay`) và Perfetto trace.
- **Kết quả kỳ vọng:**
  - `ZipShareHelper` chạy toàn bộ I/O đọc/nén trên `Dispatchers.IO` (`BUFFER_SIZE = 8192`), không gây ANR hay Main Thread stall `> 100ms`; `Share Sheet` bật lên ngay sau khi nén xong.
  - `CoverArtCropperDialog` giải mã ảnh trên `Dispatchers.IO` giới hạn `maxDimension = 2048px`; thao tác zoom/pan đọc `graphicsLayer` đạt **>= 58/115 fps**, `P95 frame time <= 16.6ms` (60Hz) / `<= 8.3ms` (120Hz), `Janky frames < 2%`.
  - Bấm `Apply` nén JPEG trên `Dispatchers.IO` hoàn tất trong **<= 800ms**, không xảy ra `OutOfMemoryError` và giải phóng bộ nhớ sau khi đóng dialog.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Profile HWUI rendering", quay thao tác nén ZIP 10 bài FLAC và zoom/pan/apply ảnh > 12 MP trong `CoverArtCropperDialog`, lưu clip `TC-LIB-041.mp4`.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` -> `framestats` -> `TC-LIB-041_gfxinfo.txt`, `adb shell dumpsys meminfo com.theveloper.pixelplay` trước/sau crop ảnh, và `Perfetto` -> `TC-LIB-041.perfetto-trace`.
