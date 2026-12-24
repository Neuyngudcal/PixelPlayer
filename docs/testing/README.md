# PixelPlayer — Bộ Test Case Kiểm Thử Toàn Diện (Phase R1)

Tài liệu này là **điểm điều phối trung tâm** cho bộ kiểm thử toàn diện của **PixelPlayer** (bao gồm 3 module `:app`, `:wear`, `:shared` và module đo kiểm `:baselineprofile`). Toàn bộ bộ test case được biên soạn **100% bám sát mã nguồn thực tế** nhằm chuẩn bị cho việc kiểm thử tính đúng đắn chức năng (`FUNC`), đánh giá hiệu năng/độ mượt (`PERF`) và phát hiện các lỗi trải nghiệm bất thường (`UX-EDGE`).

---

## 1. Tổng quan Phạm vi (Phase R1 Only)

### 1.1 Phân tách giai đoạn R1 — R2 — R3

| Giai đoạn | Trạng thái | Phạm vi công việc | Sản phẩm đầu ra |
| :--- | :--- | :--- | :--- |
| **Phase R1** *(Đợt này)* | **Hoàn tất** | Khảo sát toàn bộ mã nguồn (`:app`, `:wear`, `:shared`, `:baselineprofile`), thiết kế và chuẩn hóa bộ test case chi tiết theo 3 trục `FUNC` / `PERF` / `UX-EDGE` kèm hướng dẫn profiling/quay video và ma trận truy vết 100%. **Không** chỉnh sửa mã nguồn, **không** chạy build/cài app lên thiết bị, **không** thực thi test hay quay video trong R1. | `docs/testing/README.md` và 6 bộ test chuyên biệt `01`..`06` |
| **Phase R2** *(Đang chạy)* | **Đủ 229 case trên máy tính bảng**: 125 đạt, 80 không đạt, 24 Blocked. Chưa có điện thoại, Wear OS, Cast, Android Auto, máy 4 GB RAM. Kết quả: [`R2-results.csv`](./R2-results.csv) | Chuẩn bị bộ dữ liệu nhạc chuẩn (5.000+ bài, Hi-Res/DSD, ảnh bìa lớn), cài đặt bản `benchmark`/`release` lên thiết bị thật, chạy Macrobenchmark, `gfxinfo`, `Perfetto`, xuất `DebugPerformanceReport`, thực thi 229 TC và quay video ngắn minh chứng cho từng TC. | Bộ bằng chứng 1:1 (`TC-XXX-NNN.mp4`, `TC-XXX-NNN.perfetto-trace`, `TC-XXX-NNN_gfxinfo.txt`, `DebugPerformanceReport_TC-XXX-NNN.json`) |
| **Phase R3** *(Đợt máy tính bảng)* | **Một phần**: báo cáo đợt máy tính bảng đã gồm P0, P1 và P2: [`R3-report.md`](./R3-report.md) | Tổng hợp kết quả Pass/Fail/Blocked, phân loại nguyên nhân gốc rễ (jank, OOM, race condition, layout overflow, offload fallback), lập danh sách bug ưu tiên kèm bằng chứng video & trace. | Báo cáo tổng hợp kết quả kiểm thử R3 |

### 1.2 Cấu trúc Bộ Tài liệu & Thống kê Tổng hợp

Mỗi file test suite sử dụng một tiền tố `TC-ID` độc lập và phủ đủ cả 3 trục đánh giá (`FUNC`, `PERF`, `UX-EDGE`) với 3 mức độ ưu tiên (`P0` = chặn phát hành / luồng lõi, `P1` = quan trọng / phổ biến, `P2` = bổ trợ / biên ít gặp).

| STT | Tài liệu | Miền bao phủ | Tiền tố `TC-ID` | Tổng TC | `FUNC` | `PERF` | `UX-EDGE` | `P0` | `P1` | `P2` |
| :---: | :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| 1 | [`01-onboarding-home-navigation.md`](./01-onboarding-home-navigation.md) | Cold Start, Splash 400ms, Deferred Sync 1800ms, `SetupScreen` (11 bước), Permissions, Shell thích ứng, `HomeScreen`, `DailyMixScreen`, `RecentlyPlayedScreen`, `StatsScreen`, Shortcuts & Intents | `TC-NAV-001` .. `TC-NAV-036` | **36** | 22 | 6 | 8 | 14 | 21 | 1 |
| 2 | [`02-library-search-metadata.md`](./02-library-search-metadata.md) | `LibraryScreen` (6 tab), Sắp xếp/Lọc, `ExpressiveScrollBar`, Multi-Select & ZIP Share, Detail screens (`Album`/`Artist`/`Genre`/`Playlist`/`EditTransition`), Tạo Playlist, `SearchScreen` (FTS4), `SongInfoBottomSheet`, `EditSongSheet` & `EditMultipleSongsSheet` | `TC-LIB-001` .. `TC-LIB-041` | **41** | 24 | 6 | 11 | 15 | 20 | 6 |
| 3 | [`03-player-sheet-lyrics-queue.md`](./03-player-sheet-lyrics-queue.md) | `UnifiedPlayerSheetV2` (`MiniPlayer` ↔ `FullPlayerContent`, Tablet `SIDE_DOCKED`/`FULLSCREEN`), `AlbumCarouselSection`, 48-role `ColorScheme`, `AnimatedPlaybackControls`, `WavySliderExpressive`, `BottomToggleRow`, `LyricsSheet` (Word-by-word, Sync, Share Card), `QueueBottomSheet`, `TimerOptionsBottomSheet`, `ExternalPlayerActivity`, `SleepTimerReceiver` & `SleepTimerCoordinator`, chip Codec/Bitrate (`showPlayerFileInfo`) | `TC-PLY-001` .. `TC-PLY-042` | **42** | 24 | 8 | 10 | 25 | 15 | 2 |
| 4 | [`04-playback-audio-eq-casting-widgets.md`](./04-playback-audio-eq-casting-widgets.md) | `MusicService` & `DualPlayerEngine` (Gapless, Crossfade, Hi-Res/Offload fallback, ReplayGain, Media Button), `EqualizerScreen`, Media Notification & `SharedArtworkContentProvider`, `CastBottomSheet` & `MediaFileHttpServerService`, Android Auto (`AutoMediaBrowseTree`), 4 Glance Widgets & 2 QS Tiles | `TC-AUD-001` .. `TC-AUD-036` | **36** | 18 | 7 | 11 | 12 | 22 | 2 |
| 5 | [`05-integrations-settings-wear.md`](./05-integrations-settings-wear.md) | `SettingsAdaptiveScreen`, 7 `SettingsCategory` active, `PaletteStyleSettingsScreen`, `ExperimentalSettingsScreen`, `ArtistSettingsScreen` & Delimiters, AI Cloud & `OfflineModelHubScreen` (`LlamaEngine`/GGUF), Backup/Restore `.pxpl`, `AccountsScreen` (Google Drive Sync), `DeviceCapabilitiesScreen` (`DebugPerformanceReport`), `AboutScreen`/`OpenSourceLicensesScreen`, Phone↔Watch Transfer E2E & `:wear` (10 `WearScreens`) | `TC-SET-001` .. `TC-SET-040` | **40** | 25 | 6 | 9 | 16 | 21 | 3 |
| 6 | [`06-performance-fps-ux-anomalies.md`](./06-performance-fps-ux-anomalies.md) | Chuyên sâu cross-cutting: Cold start/Deferred sync, 5.000+ bài scroll/search/palette, Macrobenchmark parity, `CoilBitmapLoader` 10–30 MB artwork, `AudioMetadataReader` JAudioTagger fallback, Hi-Res 192kHz/DSD, M3E Motion Physics & Phase Isolation, Thermal/Memory soak, Xung đột cử chỉ, Predictive Back, Fold/Rotate, `rememberSaveable` Bundle, Font 200%, RTL, TalkBack, Mất quyền/mạng giữa chừng | `TC-PRF-001` .. `TC-PRF-034` | **34** | 0 | 18 | 16 | 18 | 13 | 3 |
| **TỔNG** | **Toàn bộ Bộ Test Suite (`01`..`06`)** | **Bao phủ 100% entrypoint hoạt động của PixelPlayer** | `TC-NAV/LIB/PLY/AUD/SET/PRF` | **229** | **113** | **51** | **65** | **100** | **112** | **17** |

> **Kiểm tra chéo số liệu:**
> - Theo Loại: `113 FUNC + 51 PERF + 65 UX-EDGE = 229` (100% khớp).
> - Theo Độ ưu tiên: `100 P0 + 112 P1 + 17 P2 = 229` (100% khớp).

---

## 2. Quy trình Chuẩn bị Môi trường, Đo Hiệu năng & Quay Video cho Đợt R2

### 2.1 Bộ dữ liệu & Thiết bị kiểm thử bắt buộc cho R2

Để tái hiện đầy đủ các rủi ro thực tế đã phân tích trong mã nguồn, tester ở đợt R2 cần chuẩn bị:

1. **Thư viện nhạc nội bộ quy mô lớn:**
   - **>= 5.000 bài hát** thuộc **>= 500 album** (hỗn hợp `MP3`, `M4A/AAC`, `OPUS`, `OGG`, `FLAC`, `ALAC`), đặt trong nhiều thư mục lồng nhau (có thư mục chứa file rác/thư mục loại trừ để test `FileExplorerDialog` và `LibraryFoldersTab`).
   - **Track Hi-Res & Đa kênh:** Ít nhất 10 track `FLAC` 24-bit/192kHz, track Ultra-Hi-Res (`> 192 kHz` để kiểm chứng `HiResSampleRateCapAudioProcessor`), track `DSD` (`.dsf`/`.dff`), track đa kênh `5.1/7.1` (`SurroundDownmixProcessor`), và cặp track nối âm liên tiếp cùng album (`Gapless`).
   - **Track có ảnh bìa nhúng dung lượng cực lớn (10–30 MB):** Ít nhất 5 file `.flac`/`.mp3` có embedded cover `>= 4000x4000 px` (10–30 MB) để đo `CoilBitmapLoader`, `AlbumArtUtils`, `WidgetUpdateManager` (`widget_update`) và `SharedArtworkContentProvider`.
   - **Track đa nghệ sĩ & tag phức tạp:** Bài hát có nhiều nghệ sĩ phân tách bằng `/`, `;`, `&`, `feat.`, tag `ReplayGain` Track/Album và các file thiếu tag buộc `AudioMetadataReader` rơi vào nhánh `metadata_fallback_jaudiotagger`.
2. **Dữ liệu Lời bài hát, Playlist & Sao lưu:**
   - Tệp lời bài hát `.lrc` (cả line-by-line và enhanced word-by-word `<mm:ss.xx>`) và `.ttml` đồng bộ, kèm 1 tệp `.lrc` giả định/vượt ngưỡng dung lượng hoặc lỗi định dạng để test `LyricsImportSecurity`.
   - Tệp sao lưu `.pxpl` hợp lệ (tạo từ phiên bản cũ/khác) và tệp `.pxpl` hỏng/vượt `50 MB` để kiểm thử `BackupFileValidator`.
   - Tệp playlist `.m3u` / `.m3u8` hợp lệ để test `M3uManager`.
3. **Phần cứng & Thiết bị đồng hành:**
   - **Điện thoại tầm trung (4 GB RAM, 60Hz, Android 11–15):** Bắt buộc dùng để đo các ca tụt FPS, OOM, low-RAM trim (`onTrimMemory`) và thư viện 5.000+ bài.
   - **Điện thoại màn hình 120Hz (Android 14/15/16):** Bắt buộc dùng để kiểm thử `Predictive Back` API 34+, `MotionScheme.expressive()` 120fps và `PlayerSheetAnimationBenchmarks`.
   - **Tablet / Thiết bị gập (Foldable) hoặc Emulator Resizable:** Kiểm thử `PixelPlayNavigationRail`, `SettingsAdaptiveScreen` Two-Pane (`VerticalDragHandle`), `SIDE_DOCKED` vs `FULLSCREEN` và `Fold ↔ Unfold`.
   - **Đồng hồ Wear OS đã ghép nối** (cài `:wear` cùng signing key với `:app`), **Google Cast Receiver** (cùng mạng LAN Wi-Fi), **Android Auto Desktop Head Unit (DHU)**, **Tai nghe Bluetooth / có dây**.

---

### 2.2 Quy tắc Build Variant Bắt buộc cho `PERF`

Theo `app/build.gradle.kts`, PixelPlayer có 3 `buildTypes`:
- `debug`: `applicationIdSuffix = ".debug"` (`com.theveloper.pixelplay.debug`), **không** bật R8 (`isMinifyEnabled = false`), **không** có Baseline Profile AOT.
- `release`: `isMinifyEnabled = true`, `isShrinkResources = true`, áp dụng R8 + Baseline Profile, `applicationId = "com.theveloper.pixelplay"`.
- `benchmark`: kế thừa `release` (`initWith(getByName("release"))`), `isDebuggable = false`, `applicationId = "com.theveloper.pixelplay"`.

> **QUY TẮC BẮT BUỘC:** Mọi test case `PERF` (đo FPS, frame time P95/P99, Janky frames %, thời gian khởi động, độ mượt scroll/animation) **BẮT BUỘC** thực thi trên bản **`benchmark` hoặc `release`** (packageId **`com.theveloper.pixelplay`**). **TUYỆT ĐỐI KHÔNG** dùng bản `debug` để kết luận hiệu năng vì compose debug runtime và thiếu R8/AOT làm sai lệch hoàn toàn chỉ số khung hình.

```bash
# Cài bản benchmark (khuyên dùng cho đo kiểm hiệu năng & Macrobenchmark)
./gradlew :app:installBenchmark

# Hoặc cài bản release (nếu đã cấu hình release signing)
./gradlew :app:installRelease

# Kiểm tra sanity unit tests trước đợt R2 (tham khảo)
./gradlew :app:testDebugUnitTest :wear:testDebugUnitTest :shared:test
```

---

### 2.3 Quy trình Đo Hiệu năng Từng Bước trong R2

#### Bước A — Reset & Thu thập `dumpsys gfxinfo` (Cho mọi ca `PERF` đo khung hình UI)

Trước mỗi lần thực hiện một test case `PERF`, tester bắt buộc xóa bộ đếm khung hình cũ để số liệu không bị nhiễm từ thao tác trước đó:

```bash
# 1. Reset bộ đếm frame trước khi bắt đầu thao tác của TC
adb shell dumpsys gfxinfo com.theveloper.pixelplay reset

# 2. Thực hiện đúng các bước của TC (ví dụ: cuộn nhanh 5.000 bài hoặc kéo UnifiedPlayerSheetV2)

# 3. Xuất framestats ngay sau khi kết thúc thao tác và lưu theo quy ước 1:1
adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-XXX-NNN_gfxinfo.txt
```

> **Ngoại lệ không dùng `gfxinfo`:** `TC-AUD-019`, `TC-AUD-028`, `TC-AUD-032`, `TC-PRF-011`, `TC-PRF-012` đo tác vụ nền (giải mã ảnh bìa, Android Auto, Glance Widget), không đo khung hình của app. Bằng chứng của các ca này là `DebugPerformanceReport_TC-XXX-NNN.json` (Bước D), kèm Perfetto hoặc `logcat` như ghi trong từng TC.

Tiêu chí đọc nhanh từ phần tổng hợp đầu file `TC-XXX-NNN_gfxinfo.txt`:
- `Janky frames`: mục tiêu `< 2%` (hoặc `< 5%` ở kịch bản cực nặng như tải 500 album trên máy 4 GB RAM — xem ngưỡng riêng của từng TC).
- `95th percentile` / `99th percentile`: `<= 16.6ms` trên màn hình 60Hz, `<= 8.3ms` trên màn hình 120Hz.

#### Bước B — Chạy `Macrobenchmark` (`:baselineprofile`)

Cho các ca kiểm tra parity hiệu năng tự động (`TC-NAV-002`, `TC-PLY-005`, `TC-PRF-001`, `TC-PRF-004`):

```bash
# Chạy toàn bộ benchmark trên thiết bị thật (cắm USB, màn hình mở, đã có nhạc trong MediaStore)
./gradlew :baselineprofile:connectedBenchmarkAndroidTest

# Hoặc lọc riêng class StartupBenchmarks / PlayerSheetAnimationBenchmarks:
./gradlew :baselineprofile:connectedBenchmarkAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.theveloper.pixelplay.baselineprofile.StartupBenchmarks

./gradlew :baselineprofile:connectedBenchmarkAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.theveloper.pixelplay.baselineprofile.PlayerSheetAnimationBenchmarks
```

#### Bước C — Ghi `Perfetto` System Trace (`TC-XXX-NNN.perfetto-trace`)

Dùng cho các ca `PERF` phức tạp có tranh chấp thread, Binder IPC, Audio Offload, hoặc GPU Blur (`BlurEffectCache`, `CoilBitmapLoader`, `DualPlayerEngine`, `full_scan`):
1. Mở [ui.perfetto.dev](https://ui.perfetto.dev) (hoặc chạy `record_android_trace` từ Android SDK Platform-Tools).
2. Bật các data source tối thiểu: `sched/sched_switch`, `gfx` (`SurfaceFlinger`, `View`), `am`/`wm`, `atrace` categories (`view`, `gfx`, `audio`, `binder_driver`, `dalvik`, `memory`), và `com.theveloper.pixelplay`.
3. Thực hiện thao tác theo đúng `TC-ID`, dừng trace và lưu file tên **`TC-XXX-NNN.perfetto-trace`**.

#### Bước D — Chẩn đoán Tích hợp Trong App (`DeviceCapabilitiesScreen` + `DebugPerformanceReport`)

PixelPlayer tích hợp sẵn bộ thu thập hiệu năng không gây nặng máy (`PerformanceMetrics.kt`, `MainThreadStallMonitor.kt`, `DebugPerformanceReportCollector.kt` — tham khảo [`docs/performance-report.md`](../performance-report.md)):
1. Mở **Settings → Device capabilities** (`DeviceCapabilitiesScreen` qua `SettingsAdaptiveScreen`).
2. Trước khi tái hiện lỗi lag/stutter (ví dụ `TC-PRF-011`, `TC-PRF-013`, `TC-PRF-014`, `TC-PRF-018`), bật công tắc **Advanced Diagnostics** (`MainThreadStallMonitor`).
3. Thực hiện thao tác gây giật/khựng; ngay khi thấy khựng khung hình hoặc rớt tiếng, bấm nút **Mark Lag Now** (hoặc dùng mốc timestamp gần nhất).
4. Cuộn xuống thẻ **Performance report**, bấm **Generate report**, rồi chọn **Copy** hoặc **Share**.
5. Lưu nội dung xuất ra (bao gồm phần `--- JSON ---`) thành tệp **`DebugPerformanceReport_TC-XXX-NNN.json`** để đối chiếu các timing (`full_scan`, `metadata_read`, `metadata_fallback_jaudiotagger`, `artwork_extract`, `artwork_decode`, `audio_decoder_init`, `playback_prepare`, `transition`, `widget_update`) và `offloadFallbackCount`.

#### Bước E — Hướng dẫn Quay Video Minh chứng (`TC-XXX-NNN.mp4`)

1. Trên thiết bị test, vào **Developer options**:
   - Bật **Show taps** (bắt buộc cho mọi video để người xem R3 thấy rõ thời điểm chạm, kéo, thả tay, `onDragCancel`, double-tap).
   - Đối với các ca `PERF`, bật thêm **Profile HWUI rendering → On screen as bars** để hiển thị biểu đồ cột thời gian vẽ từng frame trực tiếp trên video (vạch xanh ngang = ngưỡng 16ms/8ms). *(Với các ca `UX-EDGE` kiểm tra thẩm mỹ/overlap chữ/TalkBack, có thể tắt thanh HWUI để không che khuất phần dưới màn hình).*
2. Quay màn hình (dùng `adb shell screenrecord /sdcard/TC-XXX-NNN.mp4` hoặc bộ quay tích hợp Android Studio, giữ độ phân giải gốc & FPS tối đa của thiết bị):
   ```bash
   adb shell screenrecord --time-limit 120 /sdcard/TC-XXX-NNN.mp4
   # Sau khi xong:
   adb pull /sdcard/TC-XXX-NNN.mp4 ./evidence/
   ```
3. Giữ clip ngắn gọn, tập trung vào đúng 1 test case (15–60 giây). Nếu lỗi xảy ra ở một cử chỉ cụ thể (ví dụ Predictive Back nửa chừng hoặc xoay màn hình giữa drag), thực hiện lặp lại 2–3 lần trong cùng clip để dễ phân tích.

#### Quy ước Đặt tên Bằng chứng 1:1 (R2 → R3)

| Loại bằng chứng | Quy ước tên tệp | Công cụ tạo |
| :--- | :--- | :--- |
| Video thao tác / lỗi / HWUI bars | `TC-XXX-NNN.mp4` | `screenrecord` / Android Studio |
| System Trace phân tích CPU/GPU/Binder | `TC-XXX-NNN.perfetto-trace` | Perfetto UI / `record_android_trace` |
| Dữ liệu frame & jank từ SurfaceFlinger/HWUI | `TC-XXX-NNN_gfxinfo.txt` | `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats` |
| Báo cáo hiệu năng & chẩn đoán nội bộ app | `DebugPerformanceReport_TC-XXX-NNN.json` | Settings → Device capabilities → Performance report |

---

## 3. Ma trận Truy vết Toàn diện (Full Traceability Matrix)

Mọi entrypoint đang hoạt động trong codebase (`Screen.kt`, `AppNavigation.kt`, `SetupScreen`, `SettingsAdaptiveScreen`, `ExternalPlayerActivity`, `LibraryTabId`, `SettingsCategory`, Player Host & Overlays, Services, Providers, Widgets, Tiles, Shortcuts, Wear OS 10 routes, và 11 vùng rủi ro `PERF`/`UX-EDGE`) đều được ánh xạ trực tiếp tới các `TC-ID` thực tế trong `01` đến `06`.

### 3.1 `:app` Navigation Routes (`Screen.kt` & `AppNavigation.kt`), Onboarding, External Activity & App Shell

| Entrypoint / Symbol | Đường dẫn mã nguồn | `TC-ID` bao phủ (`FUNC` / `PERF` / `UX-EDGE`) |
| :--- | :--- | :--- |
| `Screen.Home` (`"home"`) | `app/.../presentation/screens/HomeScreen.kt` | `TC-NAV-001`, `TC-NAV-002`, `TC-NAV-016`, `TC-NAV-024`, `TC-NAV-025`, `TC-NAV-026`, `TC-NAV-030`, `TC-NAV-032`, `TC-PRF-001`, `TC-PRF-002`, `TC-PRF-028`, `TC-PRF-030` |
| `Screen.Search` (`"search"`) | `app/.../presentation/screens/SearchScreen.kt` | `TC-NAV-016`, `TC-LIB-029`, `TC-LIB-030`, `TC-LIB-031`, `TC-LIB-032`, `TC-LIB-033`, `TC-PRF-009` |
| `Screen.Library` (`"library"`) | `app/.../presentation/screens/LibraryScreen.kt` | `TC-NAV-016`, `TC-LIB-001`, `TC-LIB-002`, `TC-LIB-003`, `TC-LIB-004`, `TC-LIB-005`, `TC-LIB-006`, `TC-LIB-007`, `TC-LIB-008`, `TC-LIB-009`, `TC-LIB-010`, `TC-LIB-011`, `TC-LIB-012`, `TC-LIB-013`, `TC-LIB-014`, `TC-LIB-026`, `TC-PRF-007`, `TC-PRF-008` |
| `Screen.Equalizer` (`"equalizer"`) | `app/.../presentation/screens/EqualizerScreen.kt` | `TC-NAV-017`, `TC-NAV-018`, `TC-AUD-011`, `TC-AUD-012`, `TC-AUD-013`, `TC-AUD-014`, `TC-AUD-015`, `TC-AUD-016`, `TC-PRF-014` |
| `Screen.Settings` (`"settings"`) | `app/.../presentation/screens/SettingsScreen.kt`, `SettingsAdaptiveScreen.kt` | `TC-NAV-017`, `TC-NAV-018`, `TC-SET-001`, `TC-SET-002`, `TC-SET-003`, `TC-SET-004`, `TC-SET-005`, `TC-PRF-025`, `TC-PRF-027`, `TC-PRF-030` |
| `Screen.SettingsCategory` (`"settings_category/{categoryId}"`) | `app/.../presentation/screens/SettingsCategoryScreen.kt` | `TC-SET-006`, `TC-SET-009`, `TC-SET-010`, `TC-SET-013`, `TC-SET-014`, `TC-SET-015`, `TC-SET-016`, `TC-SET-017`, `TC-SET-023`, `TC-SET-024`, `TC-SET-025`, `TC-AUD-008`, `TC-AUD-025`, `TC-PLY-042`, `TC-PRF-005` |
| `Screen.PaletteStyle` (`"palette_style_settings"`) | `app/.../presentation/screens/PaletteStyleSettingsScreen.kt` | `TC-SET-011`, `TC-SET-012` |
| `Screen.Experimental` (`"experimental_settings"`) | `app/.../presentation/screens/ExperimentalSettingsScreen.kt` | `TC-SET-014` |
| `Screen.NavBarCrRad` (`"nav_bar_corner_radius"`) | `app/.../presentation/screens/NavBarCornerRadiusScreen.kt` | `TC-NAV-010`, `TC-NAV-014`, `TC-NAV-019` |
| `Screen.PlaylistDetail` (`"playlist_detail/{playlistId}"`) | `app/.../presentation/screens/PlaylistDetailScreen.kt` | `TC-NAV-034`, `TC-NAV-036`, `TC-LIB-022`, `TC-LIB-024` |
| `Screen.DailyMixScreen` (`"daily_mix"`) | `app/.../presentation/screens/DailyMixScreen.kt` | `TC-NAV-027`, `TC-NAV-031` |
| `Screen.RecentlyPlayed` (`"recently_played"`) | `app/.../presentation/screens/RecentlyPlayedScreen.kt` | `TC-NAV-028` |
| `Screen.Stats` (`"stats"`) | `app/.../presentation/screens/StatsScreen.kt` | `TC-NAV-029`, `TC-NAV-031` |
| `Screen.GenreDetail` (`"genre_detail/{genreId}"`) | `app/.../presentation/screens/GenreDetailScreen.kt` | `TC-LIB-010`, `TC-LIB-020`, `TC-LIB-021` |
| `Screen.AlbumDetail` (`"album_detail/{albumId}"`) | `app/.../presentation/screens/AlbumDetailScreen.kt`, `SharedHeroTransitions.kt` | `TC-LIB-015`, `TC-LIB-016`, `TC-LIB-017` |
| `Screen.ArtistDetail` (`"artist_detail/{artistId}"`) | `app/.../presentation/screens/ArtistDetailScreen.kt` | `TC-LIB-018`, `TC-LIB-019`, `TC-PLY-016` |
| `Screen.EditTransition` (`"edit_transition?playlistId={playlistId}"`) | `app/.../presentation/screens/EditTransitionScreen.kt` | `TC-LIB-023` |
| `Screen.About` (`"about"`) | `app/.../presentation/screens/AboutScreen.kt` | `TC-SET-032` |
| `Screen.OpenSourceLicenses` (`"open_source_licenses"`) | `app/.../presentation/screens/OpenSourceLicensesScreen.kt` | `TC-SET-032` |
| `Screen.ArtistSettings` (`"artist_settings"`) | `app/.../presentation/screens/ArtistSettingsScreen.kt` | `TC-SET-008` |
| `Screen.DelimiterConfig` (`"delimiter_config"`) | `app/.../presentation/screens/DelimiterConfigScreen.kt` | `TC-SET-008` |
| `Screen.WordDelimiterConfig` (`"word_delimiter_config"`) | `app/.../presentation/screens/WordDelimiterConfigScreen.kt` | `TC-SET-008` |
| `Screen.OfflineModelHub` (`"offline_model_hub"`) | `app/.../presentation/screens/OfflineModelHubScreen.kt` | `TC-SET-019`, `TC-SET-020`, `TC-SET-021`, `TC-SET-022`, `TC-PRF-034` |
| `Screen.GoogleSync` (`"google_sync"`) | `app/.../presentation/screens/AccountsScreen.kt` | `TC-SET-026`, `TC-SET-027`, `TC-SET-028`, `TC-PRF-034` |
| `SettingsDetailDestination.DeviceCapabilities` (`DeviceCapabilitiesScreen`) | `app/.../presentation/screens/DeviceCapabilitiesScreen.kt`, `SettingsAdaptiveScreen.kt` | `TC-SET-029`, `TC-SET-030`, `TC-SET-031`, `TC-PRF-018` |
| `SetupScreen` (11 `SetupPage` steps: `Welcome`, `MediaPermission`, `NotificationsPermission`, `BackupRestore`, `DirectorySelection`, `ThemeSelection`, `LibraryLayout`, `NavBarLayout`, `AlarmsPermission`, `BatteryOptimization`, `Finish`) | `app/.../presentation/screens/SetupScreen.kt` | `TC-NAV-005`, `TC-NAV-006`, `TC-NAV-007`, `TC-NAV-008`, `TC-NAV-009`, `TC-NAV-010`, `TC-NAV-011`, `TC-NAV-012`, `TC-NAV-013`, `TC-NAV-014`, `TC-NAV-015`, `TC-PRF-033` |
| `ExternalPlayerActivity` & `ExternalPlayerOverlay` (`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SHOW_PLAYER`) | `app/.../ExternalPlayerActivity.kt`, `presentation/components/external/ExternalPlayerOverlay.kt` | `TC-PLY-037`, `TC-PLY-038`, `TC-PLY-039`, `TC-PLY-040` |
| `MainActivityIntentContract` & `AppShortcutManager` (`ACTION_SHUFFLE_ALL`, `ACTION_OPEN_PLAYLIST`, `ACTION_PLAY_SONG`, `ACTION_SHOW_PLAYER`, `shuffle_all`, `last_playlist`) | `app/.../MainActivityIntentContract.kt`, `app/.../utils/AppShortcutManager.kt`, `app/src/main/res/xml/shortcuts.xml`, `MainActivity.kt` | `TC-NAV-033`, `TC-NAV-034`, `TC-NAV-035`, `TC-NAV-036`, `TC-AUD-035`, `TC-AUD-036` |
| Shell, Splash, Transitions, Drawer, Rail, UndoBar & Crash Dialog (`MainActivity`, `Transitions.kt`, `PixelPlayNavigationRail`, `AppSidebarDrawer`, `PlayerInternalNavigationBar`, `DismissUndoBar`, `CrashReportDialog`, `ExpressiveOfflineDialog`) | `MainActivity.kt`, `Transitions.kt`, `PixelPlayNavigationRail.kt`, `AppSidebarDrawer.kt`, `PlayerInternalNavigationBar.kt`, `DismissUndoBar.kt`, `CrashReportDialog.kt`, `ExpressiveOfflineState.kt` | `TC-NAV-001`, `TC-NAV-002`, `TC-NAV-003`, `TC-NAV-004`, `TC-NAV-005`, `TC-NAV-016`, `TC-NAV-017`, `TC-NAV-018`, `TC-NAV-019`, `TC-NAV-020`, `TC-NAV-021`, `TC-NAV-022`, `TC-NAV-023`, `TC-NAV-024`, `TC-PLY-003`, `TC-PRF-001`, `TC-PRF-002`, `TC-PRF-003`, `TC-PRF-025`, `TC-PRF-031`, `TC-PRF-032` |

### 3.2 Library Tabs (`LibraryTabId`), Library Modes/Sheets, Playlist & Metadata Modals

| Thành phần / Tính năng | Đường dẫn mã nguồn | `TC-ID` bao phủ |
| :--- | :--- | :--- |
| `LibraryTabId.SONGS` | `LibrarySongsTab.kt`, `LibraryScreen.kt` | `TC-LIB-001`, `TC-LIB-006`, `TC-LIB-007`, `TC-LIB-009`, `TC-PRF-007` |
| `LibraryTabId.ALBUMS` | `LibraryMediaTabs.kt`, `LibraryGridPerformanceEffects.kt` | `TC-LIB-001`, `TC-LIB-006`, `TC-LIB-012`, `TC-LIB-016`, `TC-PRF-008` |
| `LibraryTabId.ARTISTS` | `LibraryMediaTabs.kt`, `LibraryScreen.kt` | `TC-LIB-001`, `TC-LIB-018` |
| `LibraryTabId.PLAYLISTS` | `LibraryMediaTabs.kt`, `LibraryScreen.kt` | `TC-LIB-001`, `TC-LIB-005`, `TC-LIB-013`, `TC-LIB-025`, `TC-LIB-026` |
| `LibraryTabId.FOLDERS` (`LibraryFoldersTab` + `Breadcrumbs`) | `LibraryScreen.kt`, `LibraryActionRow.kt` | `TC-LIB-001`, `TC-LIB-004` |
| `LibraryTabId.LIKED` (`Favorites`) | `LibrarySongsAndFavoritesTabs.kt`, `LibraryScreen.kt` | `TC-LIB-001`, `TC-LIB-009` |
| `LibraryNavigationMode` (`TAB_ROW` vs `COMPACT_PILL`), `ReorderTabsSheet`, `StorageFilter`, `LibrarySortBottomSheet`, `ExpressiveScrollBar`, `PullToRefreshBox`, `M3uManager` M3U Import | `LibraryNavigationMode.kt`, `ReorderTabsSheet.kt`, `StorageFilter.kt`, `LibrarySortBottomSheet.kt`, `ExpressiveScrollBar.kt`, `M3uManager.kt` | `TC-LIB-001`, `TC-LIB-002`, `TC-LIB-003`, `TC-LIB-005`, `TC-LIB-007`, `TC-LIB-008`, `TC-PRF-007`, `TC-PRF-024`, `TC-PRF-031` |
| Multi-Selection & ZIP Share (`MultiSelectionBottomSheet`, `ZipShareHelper`, `AlbumMultiSelectionOptionSheet`, `PlaylistMultiSelectionBottomSheet`, `GenreMultiSelectionOptionSheet`) | `MultiSelectionBottomSheet.kt`, `ZipShareHelper.kt`, `AlbumMultiSelectionOptionSheet.kt`, `PlaylistMultiSelectionBottomSheet.kt`, `GenreMultiSelectionOptionSheet.kt` | `TC-LIB-010`, `TC-LIB-011`, `TC-LIB-012`, `TC-LIB-013`, `TC-LIB-014`, `TC-LIB-030`, `TC-LIB-041` |
| `SongInfoBottomSheet` (Options/Info, `ToneTargetPickerDialog`, `ToneConfirmationDialog`, `WRITE_SETTINGS`, Share, Navigate, Delete) | `SongInfoBottomSheet.kt`, `SongInfoBottomSheetViewModel.kt` | `TC-LIB-015`, `TC-LIB-034`, `TC-LIB-035`, `TC-LIB-036`, `TC-PRF-033` |
| `EditSongSheet`, `EditMultipleSongsSheet`, `ImageCropView`, `CoverArtCropperDialog`, `SongMetadataEditor` | `EditSongSheet.kt`, `EditMultipleSongsSheet.kt`, `ImageCropView.kt`, `SongMetadataEditor.kt`, `MetadataEditStateHolder.kt` | `TC-LIB-037`, `TC-LIB-038`, `TC-LIB-039`, `TC-LIB-040`, `TC-LIB-041`, `TC-PRF-029`, `TC-PRF-033` |
| Playlist Creation & Pickers (`PlaylistBottomSheet`, `CreatePlaylistDialogRedesigned`, `CreatePlaylistDialog`, `EditPlaylistDialog`, `PlaylistCreationTypeDialog`, `CreateAiPlaylistDialog`, `AiPlaylistSheet`, `QuickFillDialog`, `SongPickerBottomSheet`) | `PlaylistBottomSheet.kt`, `CreatePlaylistScreen.kt`, `PlaylistCreationDialogs.kt`, `AiPlaylistSheet.kt`, `QuickFillScreen.kt`, `SongPickerBottomSheet.kt` | `TC-LIB-020`, `TC-LIB-021`, `TC-LIB-025`, `TC-LIB-026`, `TC-LIB-027`, `TC-LIB-028`, `TC-SET-018` |

### 3.3 Settings Categories (`SettingsCategory`) & Adaptive Settings

| `SettingsCategory` / Destination | Đường dẫn mã nguồn | `TC-ID` bao phủ |
| :--- | :--- | :--- |
| `SettingsAdaptiveScreen` (`NavigableListDetailPaneScaffold`, `VerticalDragHandle`, `onToggleExpand`, `FloatingSettingsSearchBar`, `SettingsSearchIndex`) | `SettingsAdaptiveScreen.kt`, `SettingsSearchIndex.kt` | `TC-SET-001`, `TC-SET-002`, `TC-SET-003`, `TC-SET-004`, `TC-SET-005`, `TC-PRF-025`, `TC-PRF-027`, `TC-PRF-030` |
| `SettingsCategory.LIBRARY` (+ `FileExplorerDialog`) | `SettingsCategoryScreen.kt`, `FileExplorerBottomSheet.kt` | `TC-SET-006`, `TC-SET-007`, `TC-SET-009` |
| `SettingsCategory.APPEARANCE` | `SettingsCategoryScreen.kt` | `TC-SET-010`, `TC-PLY-042`, `TC-PRF-005` |
| `SettingsCategory.PLAYBACK` | `SettingsCategoryScreen.kt` | `TC-SET-013`, `TC-AUD-008`, `TC-AUD-025` |
| `SettingsCategory.BEHAVIOR` | `SettingsCategoryScreen.kt` | `TC-SET-013` |
| `SettingsCategory.AI_INTEGRATION` | `SettingsCategoryScreen.kt`, `AiProvider.kt`, `GenericOpenAiClient.kt` | `TC-SET-017` |
| `SettingsCategory.BACKUP_RESTORE` (`.pxpl`, `BackupSectionSelectionDialog`, `ImportFileSelectionDialog`, `BackupModuleSelectionDialog`, `BackupTransferProgressDialog`) | `SettingsCategoryScreen.kt`, `BackupManager.kt`, `BackupFileValidator.kt`, `BackupModuleSelectionDialog.kt` | `TC-SET-023`, `TC-SET-024`, `TC-SET-025` |
| `SettingsCategory.DEVELOPER` | `SettingsCategoryScreen.kt` | `TC-SET-014`, `TC-SET-015`, `TC-SET-016` |
| `SettingsCategory.ABOUT` / `EQUALIZER` / `DEVICE_CAPABILITIES` *(Stub no-op trong `SettingsCategoryScreen.kt`)* | `SettingsCategoryScreen.kt`, `AboutScreen.kt`, `EqualizerScreen.kt`, `DeviceCapabilitiesScreen.kt` | Hosted tách biệt tại `Screen.About` (`TC-SET-032`), `Screen.Equalizer` (`TC-AUD-011`, `TC-AUD-012`, `TC-AUD-013`, `TC-AUD-014`, `TC-AUD-015`, `TC-AUD-016`), và `SettingsDetailDestination.DeviceCapabilities` (`TC-SET-029`, `TC-SET-030`, `TC-SET-031`) |

### 3.4 Player Host, Carousel, Lyrics, Queue & Cast

| Thành phần / Tính năng | Đường dẫn mã nguồn | `TC-ID` bao phủ |
| :--- | :--- | :--- |
| `UnifiedPlayerSheetV2`, `UnifiedPlayerSheetLayers`, `UnifiedPlayerOverlaysLayer`, `MiniPlayerDismissGestureHandler`, `SheetVerticalDragGestureHandler`, `PlayerSheetPredictiveBackHandler`, `PrewarmFullPlayerState` | `UnifiedPlayerSheetV2.kt`, `UnifiedPlayerSheetLayers.kt`, `UnifiedPlayerOverlaysLayer.kt`, `MiniPlayerDismissGestureHandler.kt`, `SheetVerticalDragGestureHandler.kt`, `PlayerSheetPredictiveBackHandler.kt`, `PrewarmFullPlayerState.kt` | `TC-PLY-001`, `TC-PLY-002`, `TC-PLY-003`, `TC-PLY-004`, `TC-PLY-005`, `TC-PLY-006`, `TC-PLY-007`, `TC-PLY-008`, `TC-PLY-009`, `TC-PLY-010`, `TC-PLY-018`, `TC-PRF-004`, `TC-PRF-005`, `TC-PRF-006`, `TC-PRF-016`, `TC-PRF-017`, `TC-PRF-019`, `TC-PRF-022`, `TC-PRF-024`, `TC-PRF-026`, `TC-PRF-027`, `TC-PRF-032` |
| `FullPlayerContent`, `NowPlayingLayoutPolicy`, `TabletNowPlayingSidePanel`, `AlbumCarouselSection` (`NO_PEEK`/`ONE_PEEK`/`TWO_PEEK`), `NowPlayingAmbientBackdrop`, `SheetThemeState`, `AnimatedPlaybackControls`, `WavySliderExpressive`, `BottomToggleRow`, `PlayerArtistPickerBottomSheet` | `FullPlayerContent.kt`, `NowPlayingLayoutPolicy.kt`, `TabletNowPlayingSidePanel.kt`, `AlbumCarouselSelection.kt`, `RoundedParallaxCarousell.kt`, `NowPlayingAmbientBackdrop.kt`, `SheetThemeState.kt`, `AnimatedPlaybackControls.kt`, `WavySliderExpressive.kt`, `BottomToggleRow.kt`, `PlayerArtistPickerBottomSheet.kt` | `TC-PLY-004`, `TC-PLY-006`, `TC-PLY-011`, `TC-PLY-012`, `TC-PLY-013`, `TC-PLY-014`, `TC-PLY-015`, `TC-PLY-016`, `TC-PLY-017`, `TC-PLY-018`, `TC-PLY-019`, `TC-PLY-020`, `TC-PLY-042`, `TC-PRF-010`, `TC-PRF-016`, `TC-PRF-017`, `TC-PRF-019`, `TC-PRF-026`, `TC-PRF-030`, `TC-PRF-031`, `TC-PRF-032` |
| `LyricsSheet`, `LyricsFloatingToolbar`, `LyricsSyncControls`, `MornyeLyricsMotion`, `FetchLyricsDialog`, `LyricsProviderPrioritySheet`, `LyricsShareCardSheet`, `LyricsMoreBottomSheet`, `LyricsPredictiveBackHandler`, `LyricsImportSecurity`, `SaveLyrics` dialog | `LyricsSheet.kt`, `LyricsFloatingToolbar.kt`, `LyricsSyncControls.kt`, `MornyeLyricsMotion.kt`, `FetchLyricsDialog.kt`, `LyricsProviderPrioritySheet.kt`, `LyricsShareCardSheet.kt`, `LyricsMoreBottomSheet.kt`, `LyricsPredictiveBackHandler.kt`, `LyricsImportSecurity.kt` | `TC-PLY-021`, `TC-PLY-022`, `TC-PLY-023`, `TC-PLY-024`, `TC-PLY-025`, `TC-PLY-026`, `TC-PLY-027`, `TC-PLY-028`, `TC-PLY-029`, `TC-PLY-030`, `TC-PRF-015`, `TC-PRF-021`, `TC-PRF-023`, `TC-PRF-026`, `TC-PRF-030`, `TC-PRF-034` |
| `QueueBottomSheet`, `QueueItemDismissGestureHandler`, `SaveQueueAsPlaylistSheet`, `ClearQueue` dialog, `TimerOptionsBottomSheet` | `QueueBottomSheet.kt`, `QueueItemDismissGestureHandler.kt`, `UnifiedPlayerOverlaysLayer.kt`, `TimerOptionsBottomSheet.kt` | `TC-PLY-031`, `TC-PLY-032`, `TC-PLY-033`, `TC-PLY-034`, `TC-PLY-035`, `TC-PLY-036`, `TC-PLY-041`, `TC-PRF-020`, `TC-PRF-023`, `TC-PRF-027`, `TC-PRF-032` |
| `CastBottomSheet`, `CastSecurityWarningDialog`, `CastRouteStateHolder`, `CastTransferStateHolder`, `CastPlayer`, `CastSyncCoordinator`, `MediaFileHttpServerService`, `CastSessionSecurity` | `CastBottomSheet.kt`, `CastRouteStateHolder.kt`, `CastTransferStateHolder.kt`, `CastPlayer.kt`, `CastSyncCoordinator.kt`, `MediaFileHttpServerService.kt`, `CastSessionSecurity.kt` | `TC-AUD-021`, `TC-AUD-022`, `TC-AUD-023`, `TC-AUD-024`, `TC-AUD-025`, `TC-AUD-026`, `TC-PRF-027`, `TC-PRF-033`, `TC-PRF-034` |

### 3.5 Audio Engine, Equalizer, Services, Providers, Android Auto, Widgets, QS Tiles, AI & Sync

| Thành phần / Dịch vụ | Đường dẫn mã nguồn | `TC-ID` bao phủ |
| :--- | :--- | :--- |
| `MusicService`, `DualPlayerEngine`, `TransitionController`, `AudioDecoderPolicy`, `HiFiCapabilityChecker`, `HiResOutputPolicy`, `HiResSampleRateCapAudioProcessor`, `SurroundDownmixProcessor`, `ReplayGainManager`, `ReplayGainProcessor` | `data/service/MusicService.kt`, `data/service/player/*.kt`, `data/media/ReplayGainManager.kt`, `data/service/ReplayGainProcessor.kt` | `TC-AUD-001`, `TC-AUD-002`, `TC-AUD-003`, `TC-AUD-004`, `TC-AUD-005`, `TC-AUD-006`, `TC-AUD-007`, `TC-AUD-008`, `TC-AUD-009`, `TC-AUD-010`, `TC-AUD-015`, `TC-AUD-029`, `TC-AUD-033`, `TC-AUD-034`, `TC-PRF-014`, `TC-PRF-018`, `TC-PRF-029` |
| `EqualizerScreen`, `EqualizerManager`, `EqualizerViewModel`, `CustomPresetsSheet`, `SavePresetDialog`, `ReorderPresetsSheet` | `EqualizerScreen.kt`, `EqualizerManager.kt`, `EqualizerViewModel.kt`, `CustomPresetsSheet.kt`, `SavePresetDialog.kt`, `ReorderPresetsSheet.kt` | `TC-AUD-011`, `TC-AUD-012`, `TC-AUD-013`, `TC-AUD-014`, `TC-AUD-015`, `TC-AUD-016`, `TC-PRF-014` |
| `MusicNotificationProvider`, `LocalOnlyMediaNotificationProvider`, `CoilBitmapLoader`, `SharedArtworkContentProvider`, `PixelPlayMediaButtonReceiver`, `SleepTimerReceiver`, `SleepTimerCoordinator`, `SyncWorker`, `SyncManager` | `data/service/MusicNotificationProvider.kt`, `LocalOnlyMediaNotificationProvider.kt`, `CoilBitmapLoader.kt`, `data/provider/SharedArtworkContentProvider.kt`, `PixelPlayMediaButtonReceiver.kt`, `SleepTimerReceiver.kt`, `SleepTimerCoordinator.kt`, `SyncWorker.kt`, `SyncManager.kt` | `TC-AUD-010`, `TC-AUD-017`, `TC-AUD-018`, `TC-AUD-019`, `TC-AUD-020`, `TC-PLY-034`, `TC-PLY-041`, `TC-SET-035`, `TC-PRF-002`, `TC-PRF-003`, `TC-PRF-011`, `TC-PRF-013` |
| Android Auto (`AutoMediaBrowseTree`: `ROOT`, `RECENT`, `FAVORITES`, `PLAYLISTS`, `ALBUMS`, `ARTISTS`, `SONGS`, Search & Context Queue) | `data/service/auto/AutoMediaBrowseTree.kt`, `MusicService.kt` | `TC-AUD-027`, `TC-AUD-028`, `TC-AUD-029` |
| Glance Widgets (`BarWidget4x1`, `ControlWidget4x2`, `GridWidget2x2`, `PixelPlayGlanceWidget`, `PlayerControlActionCallback`, `WidgetUpdateManager`, `WidgetUpdateReceiver`, `WidgetArtworkDecoder`; receiver khai báo trong manifest: `BarWidget4x1Receiver`, `ControlWidget4x2Receiver`, `GridWidget2x2Receiver`, `PixelPlayGlanceWidgetReceiver`) | `ui/glancewidget/*.kt`, `data/service/WidgetUpdateManager.kt` | `TC-AUD-030`, `TC-AUD-031`, `TC-AUD-032`, `TC-AUD-033`, `TC-AUD-034`, `TC-PRF-012`, `TC-PRF-029` |
| Quick Settings Tiles (`ShuffleAllTileService`, `LastPlaylistTileService`) & App Shortcuts (`shuffle_all`, `last_playlist`) | `data/service/tile/*.kt`, `utils/AppShortcutManager.kt`, `res/xml/shortcuts.xml` | `TC-AUD-035`, `TC-AUD-036`, `TC-NAV-033`, `TC-NAV-034`, `TC-NAV-036` |
| AI Integration & On-Device LLM (`AiProvider`, `AiPlaylistGenerator`, `AiWorker`, `OfflineModelHubScreen`, `AndroidAiCoreEngine`, `LlamaEngine`, `ModelDownloadService`, `CustomModelImporter`, `ModelBenchmarkRunner`, `HardwareCheckDialog`) | `data/ai/provider/*.kt`, `data/ai/offline/*.kt`, `OfflineModelHubScreen.kt`, `HardwareCheckDialog.kt` | `TC-SET-017`, `TC-SET-018`, `TC-SET-019`, `TC-SET-020`, `TC-SET-021`, `TC-SET-022`, `TC-LIB-026`, `TC-LIB-028`, `TC-PRF-034` |
| Backup & Google Drive Sync (`BackupManager`, `AppDataBackupManager`, `BackupFileValidator`, `GoogleAccountAuthManager`, `GoogleDriveAppDataClient`, `GoogleSettingsSyncRepository`, `GoogleSettingsAutoSyncWorker`) | `data/backup/*.kt`, `data/sync/google/*.kt`, `AccountsScreen.kt` | `TC-NAV-007`, `TC-SET-023`, `TC-SET-024`, `TC-SET-025`, `TC-SET-026`, `TC-SET-027`, `TC-SET-028`, `TC-PRF-034` |

### 3.6 Wear OS Module (`:wear` & `:shared`)

| Route / Service `:wear` & `:shared` | Đường dẫn mã nguồn | `TC-ID` bao phủ |
| :--- | :--- | :--- |
| `WearScreens.PLAYER` (`MainPlayerPage`, `AlbumArtPage`, `WearLyricsPage`; mở từ `WearMainActivity`) | `wear/.../presentation/WearMainActivity.kt`, `wear/.../presentation/WearNavigation.kt`, `wear/.../screens/PlayerScreen.kt` | `TC-SET-036`, `TC-SET-039`, `TC-SET-040` |
| `WearScreens.VOLUME` | `wear/.../presentation/screens/VolumeScreen.kt` | `TC-SET-036`, `TC-SET-037` |
| `WearScreens.OUTPUT` (chuyển Remote Phone ↔ Standalone Watch) | `wear/.../presentation/screens/OutputScreen.kt` | `TC-SET-036`, `TC-SET-037` |
| `WearScreens.MORE` (bao gồm `onSettingsClick` → `WearScreens.OUTPUT` & Favorite toggle) | `wear/.../presentation/screens/MoreScreen.kt` | `TC-SET-036`, `TC-SET-038` |
| `WearScreens.QUEUE` | `wear/.../presentation/screens/QueueScreen.kt` | `TC-SET-036`, `TC-SET-037`, `TC-SET-040` |
| `WearScreens.TIMER` | `wear/.../presentation/screens/TimerScreen.kt` | `TC-SET-036`, `TC-SET-037`, `TC-SET-040` |
| `WearScreens.BROWSE` | `wear/.../presentation/screens/BrowseScreen.kt` | `TC-SET-033`, `TC-SET-036` |
| `WearScreens.DOWNLOADS` (`DownloadsScreen` + `ConfirmCancelTransferScreen`) | `wear/.../presentation/screens/DownloadsScreen.kt` | `TC-SET-033`, `TC-SET-034`, `TC-SET-036` |
| `WearScreens.LIBRARY_LIST` | `wear/.../presentation/screens/LibraryListScreen.kt` | `TC-SET-036`, `TC-SET-040` |
| `WearScreens.SONG_LIST` (`SongActionScreen`, `ConfirmSaveToWatchScreen`) | `wear/.../presentation/screens/SongListScreen.kt` | `TC-SET-033`, `TC-SET-034`, `TC-SET-036`, `TC-SET-040` |
| `:wear` & `:app` Data Layer / Standalone Engine (`WearDataListenerService`, `WearPlaybackService`, `WearLocalPlayerRepository`, `WearMusicDatabase`, `WearFavoriteSyncRepository`, `WearCommandReceiver`, `WearStatePublisher`, `WatchTransferForegroundService`, `PhoneDirectWatchTransferCoordinator`, `:shared` DTOs) | `wear/.../data/*.kt`, `app/.../data/service/wear/*.kt`, `shared/.../shared/*.kt` | `TC-SET-033`, `TC-SET-034`, `TC-SET-037`, `TC-SET-038`, `TC-SET-039`, `TC-SET-040`, `TC-PRF-034` |

### 3.7 Các Vùng Rủi ro Hiệu năng & UX-Edge Xuyên suốt (`SPEC.md` §3 #1–#11)

| # | Vùng rủi ro kiến trúc (`SPEC.md` §3) | `TC-ID` chuyên sâu (`06`) & Domain liên quan |
| :---: | :--- | :--- |
| 1 | Cold-Start Splash Gate 400ms, Deferred Sync 1.800ms & Pointer-Blocking `LoadingOverlay` | `TC-PRF-001`, `TC-PRF-002`, `TC-PRF-003`, `TC-NAV-001`, `TC-NAV-002`, `TC-NAV-003`, `TC-NAV-005` |
| 2 | `UnifiedPlayerSheetV2` Expand/Collapse, `BlurEffectCache` (bước 4px, max 36px) & `PrewarmFullPlayerState` | `TC-PRF-004`, `TC-PRF-005`, `TC-PRF-006`, `TC-PRF-016`, `TC-PRF-017`, `TC-PLY-005`, `TC-PLY-006` |
| 3 | `AlbumCarouselSection` Optimistic Skip & Nội suy đồng thời 48-Role `ColorScheme` | `TC-PRF-010`, `TC-PLY-012`, `TC-PLY-017`, `TC-PLY-019` |
| 4 | `LyricsSheet` Synced Scrolling, Word-by-Word (`MornyeLyricsMotion`), Immersive Timer & Share Card Bitmap | `TC-PRF-015`, `TC-PRF-021`, `TC-PRF-023`, `TC-PLY-027`, `TC-PLY-028`, `TC-PLY-029`, `TC-PLY-030` |
| 5 | Thư viện 5.000+ bài / 500+ album (`LibraryGridScrollIdleEffects`, `SmartImage`, `ExpressiveScrollBar`, FTS4 Search) | `TC-PRF-007`, `TC-PRF-008`, `TC-PRF-009`, `TC-NAV-030`, `TC-LIB-006`, `TC-LIB-007`, `TC-LIB-031` |
| 6 | `HomeScreen` `rememberSaveable` (64 `Song` `Parcelable`) & `SettingsAdaptiveScreen` Two-Pane Resize vs `SIDE_DOCKED`/Rail | `TC-PRF-025`, `TC-PRF-027`, `TC-PRF-028`, `TC-PRF-029`, `TC-NAV-032`, `TC-SET-002`, `TC-SET-004` |
| 7 | `QueueBottomSheet` `NestedScrollConnection`, Drag-Reorder, Swipe-Dismiss & Predictive Back | `TC-PRF-020`, `TC-PRF-023`, `TC-PLY-035`, `TC-PLY-036` |
| 8 | Metadata Tag Editing, MediaStore Write, `AudioMetadataReader` (`metadata_fallback_jaudiotagger`) & `CoilBitmapLoader` (10–30 MB artwork) | `TC-PRF-011`, `TC-PRF-013`, `TC-LIB-037`, `TC-LIB-038`, `TC-LIB-039`, `TC-LIB-040`, `TC-LIB-041`, `TC-AUD-019` |
| 9 | `DualPlayerEngine`, Crossfade, Audio Offload Fallback, Hi-Res 192kHz/DSD, Surround Downmix & Equalizer | `TC-PRF-014`, `TC-PRF-018`, `TC-AUD-001`, `TC-AUD-002`, `TC-AUD-003`, `TC-AUD-004`, `TC-AUD-005`, `TC-AUD-006`, `TC-AUD-007`, `TC-AUD-008`, `TC-AUD-009`, `TC-AUD-014`, `TC-AUD-015` |
| 10 | HTTP Cast Server (`MediaFileHttpServerService`), Glance Widgets (`widget_update`), `SharedArtworkContentProvider` & Wear Data Layer | `TC-PRF-012`, `TC-PRF-029`, `TC-PRF-034`, `TC-AUD-019`, `TC-AUD-020`, `TC-AUD-021`, `TC-AUD-022`, `TC-AUD-023`, `TC-AUD-024`, `TC-AUD-025`, `TC-AUD-026`, `TC-AUD-032`, `TC-AUD-033`, `TC-AUD-034`, `TC-SET-033`, `TC-SET-034`, `TC-SET-035`, `TC-SET-036`, `TC-SET-037`, `TC-SET-038`, `TC-SET-039`, `TC-SET-040` |
| 11 | On-Device AI (`OfflineModelHubScreen`, `LlamaEngine`, GGUF), `.pxpl` Backup/Restore & Google Drive Sync + Quyền/Mạng/Trợ năng (200% Font, RTL, TalkBack) | `TC-PRF-030`, `TC-PRF-031`, `TC-PRF-032`, `TC-PRF-033`, `TC-PRF-034`, `TC-SET-019`, `TC-SET-020`, `TC-SET-021`, `TC-SET-022`, `TC-SET-023`, `TC-SET-024`, `TC-SET-025`, `TC-SET-026`, `TC-SET-027`, `TC-SET-028` |

---

## 4. Danh mục Thành phần Chưa gắn Route / Unwired / Commented-Out (Source-Verified)

Trong quá trình khảo sát toàn bộ codebase để lập bộ test R1, các symbol và file dưới đây được xác nhận **tồn tại trong repo nhưng chưa gắn vào luồng điều hướng hoạt động hoặc chưa có caller UI đang chạy**. Bảng này được ghi nhận minh bạch để tester ở đợt R2 **không mất thời gian tìm đường mở trên UI** và không ghi nhầm test case giả:

| Thành phần / Symbol | Đường dẫn mã nguồn | Trạng thái xác minh từ mã nguồn | Đường dẫn thay thế đang hoạt động (nếu có) |
| :--- | :--- | :--- | :--- |
| `FolderExplorerScreen` | `app/.../presentation/screens/FolderExplorerScreen.kt` | `[Chưa gắn route / Unwired]` — Toàn bộ `@Composable fun FolderExplorerScreen(...)` đang bị comment out (`//`). | Chọn thư mục loại trừ thực tế dùng `FileExplorerDialog` (`FileExplorerBottomSheet.kt`) — xem `TC-NAV-008`, `TC-SET-006`, `TC-SET-007`. |
| `Screen.DJSpace` (`MashupScreen`) | `Screen.kt`, `app/.../presentation/screens/MashupScreen.kt` | `[Chưa gắn route / Unwired]` — Khai báo trong `Screen.kt` (và danh sách ẩn bar/rail ở `MainActivity.kt` / `PixelPlayNavigationRail.kt`), nhưng **không** đăng ký `composable(...)` trong `AppNavigation.kt` và không có caller hoạt động. | Không có luồng UI hoạt động ở phiên bản hiện tại. |
| `Screen.EasterEgg` (`EasterEggScreen` + `BrickBreakerOverlay`) | `Screen.kt`, `app/.../presentation/screens/EasterEggScreen.kt`, `app/.../presentation/components/brickbreaker/BrickBreakerOverlay.kt` | `[Chưa gắn route / Unwired]` — Khai báo trong `Screen.kt`, nhưng **không** đăng ký `composable(...)` trong `AppNavigation.kt`; caller duy nhất từng tham chiếu là `HomeOptionsBottomSheet.kt` (cũng chưa được gọi). | Không có luồng UI hoạt động ở phiên bản hiện tại. |
| `Screen.DeviceCapabilities` | `Screen.kt`, `AppNavigation.kt`, `SettingsCategoryScreen.kt` | `[Chưa gắn route AppNavigation]` — Có object `Screen.DeviceCapabilities` và nhánh stub trống trong `SettingsCategoryScreen.kt`, nhưng **không** đăng ký `composable(...)` trong `AppNavigation.kt`. | **Hoạt động bình thường qua `SettingsAdaptiveScreen.kt`** (`SettingsDetailDestination.DeviceCapabilities`) — đã được test đầy đủ ở `TC-SET-029`, `TC-SET-030`, `TC-SET-031`. |
| `BetaInfoBottomSheet` | `app/.../presentation/components/BetaInfoBottomSheet.kt` | `[Chưa gắn route / Unwired]` — Không có caller trong cây UI. | — |
| `ChangelogBottomSheet` | `app/.../presentation/components/ChangelogBottomSheet.kt` | `[Chưa gắn route / Unwired]` — Không có caller trong cây UI. | — |
| `PlayStoreAnnouncementDialog` | `app/.../presentation/components/PlayStoreAnnouncementDialog.kt` | `[Chưa gắn route / Unwired]` — Không có caller trong cây UI. | — |
| `AppRebrandDialog` | `app/.../presentation/components/AppRebrandDialog.kt` | `[Chưa gắn route / Unwired]` — Chỉ còn DataStore flag `appRebrandDialogShownFlow` trong `UserPreferencesRepository` / `SettingsViewModel`, không có caller hiển thị dialog. | — |
| `HomeOptionsBottomSheet` | `app/.../presentation/components/HomeOptionsBottomSheet.kt` | `[Chưa gắn route / Unwired]` — Không được gọi trong `HomeScreen.kt`. | — |
| `Beta05CleanInstallDisclaimerDialog` | `app/.../presentation/components/Beta05CleanInstallDisclaimerDialog.kt` | `[Chưa gắn route / Unwired]` — Không có caller trong cây UI. | — |
| `NoInternetDialog` & `NoInternetScreen` | `app/.../presentation/components/NoInternetComponents.kt` | `[Chưa gắn route / Unwired]` — Không có caller hoạt động trong cây UI (`UnifiedPlayerSheetV2.kt` hiển thị `ExpressiveOfflineDialog` thay thế). | Luồng báo mất kết nối thực tế dùng `ExpressiveOfflineDialog` (`ExpressiveOfflineState.kt`). |
| `AllFilesAccessDialog` | `app/.../presentation/components/AllFilesAccessDialog.kt` | `[Chưa gắn route / Unwired]` — Được import trong `MainActivity.kt` nhưng không có lệnh gọi thực tế nào trong UI tree. | Quyền đọc nhạc chuẩn trên Android 11+ đi qua `SetupScreen` (`MediaPermissionPage`) / `READ_MEDIA_AUDIO` (`TC-NAV-006`, `TC-NAV-013`). |
| `SetupRestoreDialog` | `app/.../presentation/screens/SetupScreen.kt` (hàm `private`) | `[Chưa gắn route / Unwired]` — Hàm `private fun SetupRestoreDialog(...)` tồn tại trong `SetupScreen.kt` nhưng không có caller. | Bước 4 Onboarding (`BackupRestorePage`) gọi trực tiếp `BackupModuleSelectionDialog` — xem `TC-NAV-007`. |
| `Row4Actions` | `app/.../presentation/components/SongInfoBottomSheet.kt` (hàm `private`) | `[Chưa gắn route / Unwired]` — Hàm `private fun Row4Actions(...)` chứa log nút SendToWatch cũ không có caller trong `SongInfoBottomSheet`. | `SongInfoBottomSheet` dùng `RingtoneActionButton` (`TC-LIB-035`, `TC-LIB-036`); luồng gửi nhạc sang Watch thực tế khởi phát từ Watch (`SongListScreen` → `ConfirmSaveToWatchScreen` → `DownloadsScreen`, `TC-SET-033`). |
| `WatchTransferProgressDialog` | `app/.../presentation/screens/LibraryScreen.kt` (hàm `private`) | `[Chưa gắn route / Unwired]` — Hàm `private fun WatchTransferProgressDialog(...)` tồn tại trong `LibraryScreen.kt` nhưng chưa có caller hiển thị trên Phone UI. | Tiến trình nhận file sang Watch hiển thị qua `DownloadsScreen` (`WearScreens.DOWNLOADS`, `TC-SET-033`, `TC-SET-034`) và foreground notification của `WatchTransferForegroundService`. |
