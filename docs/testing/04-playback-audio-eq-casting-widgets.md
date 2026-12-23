# Bộ Test Case Kiểm Thử — Phát Nhạc, Audio Engine, Equalizer, Notification, Cast, Android Auto, Widget & Quick Settings Tiles (`TC-AUD-*`)

> **Phạm vi tài liệu (Milestone M4 — Phase R1):** Bao phủ toàn bộ hệ thống xử lý phát nhạc nền (`MusicService`, `DualPlayerEngine`, `TransitionController`), chính sách giải mã Hi-Res / Offload / Downmix / ReplayGain, nút điều khiển media phần cứng (`PixelPlayMediaButtonReceiver`), bộ cân bằng âm thanh (`EqualizerScreen`, `EqualizerManager`), thông báo media & cấp phát artwork (`LocalOnlyMediaNotificationProvider`, `SharedArtworkContentProvider`), truyền phát Cast & LAN HTTP Server (`CastBottomSheet`, `MediaFileHttpServerService`, `CastSessionSecurity`, `CastPlayer`), Android Auto (`AutoMediaBrowseTree`), Glance Widgets (`BarWidget4x1`, `ControlWidget4x2`, `GridWidget2x2`, `PixelPlayGlanceWidget`) và Quick Settings Tiles (`ShuffleAllTileService`, `LastPlaylistTileService`).
>
> **Quy ước cho R2:** Mọi ca `PERF` phải chạy trên build **`benchmark` hoặc `release`** (R8 + Baseline Profile, `packageId = com.theveloper.pixelplay`, `isDebuggable = false`), chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước khi thao tác và xuất bằng chứng theo tên `TC-AUD-NNN.*`.

---

## Tổng quan phân bổ Test Case

| Nhóm tính năng | Dải `TC-ID` | Số lượng | `FUNC` | `PERF` | `UX-EDGE` |
| :--- | :--- | :---: | :---: | :---: | :---: |
| 1. Audio Engine, Transitions, Hi-Res/Offload, ReplayGain & Media Button | `TC-AUD-001` .. `TC-AUD-010` | 10 | 6 | 2 | 2 |
| 2. Equalizer & Audio Effects (`EqualizerScreen`, `EqualizerManager`) | `TC-AUD-011` .. `TC-AUD-016` | 6 | 3 | 1 | 2 |
| 3. Media Notification, `CoilBitmapLoader` & `SharedArtworkContentProvider` | `TC-AUD-017` .. `TC-AUD-020` | 4 | 2 | 1 | 1 |
| 4. Cast & LAN HTTP Streaming (`CastBottomSheet`, `MediaFileHttpServerService`) | `TC-AUD-021` .. `TC-AUD-026` | 6 | 3 | 1 | 2 |
| 5. Android Auto (`AutoMediaBrowseTree`) | `TC-AUD-027` .. `TC-AUD-029` | 3 | 1 | 1 | 1 |
| 6. Glance Widgets & Quick Settings Tiles | `TC-AUD-030` .. `TC-AUD-036` | 7 | 3 | 1 | 3 |
| **Tổng cộng** | **`TC-AUD-001` .. `TC-AUD-036`** | **36** | **18** | **7** | **11** |

---

## Nhóm 1: Audio Engine, Transitions, Hi-Res/Offload, ReplayGain & Media Button

### TC-AUD-001: Phát nhạc Gapless liên tục giữa hai bài hát nối âm trong cùng album
- **Màn hình / Tính năng:** Phát nhạc liên tục không khoảng lặng (Gapless Playback) — `data/service/MusicService.kt`, `data/service/player/DualPlayerEngine.kt`, `data/service/player/TransitionController.kt` (Route: Service / `DualPlayerEngine`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị đã cài đặt PixelPlayer, cấp quyền đọc media.
  - Có sẵn 1 album gồm ít nhất 2 bài FLAC hoặc MP3 (có encoder delay/padding chuẩn hoặc LAME gapless header) nối âm liên tục ở điểm chuyển bài.
  - Trong Settings → Playback, chế độ Crossfade đang tắt (`isCrossfadeEnabledFlow = false` hoặc `TransitionMode.NONE` / `durationMs = 0`).
- **Các bước thực hiện:**
  1. Mở album nối âm, phát bài 1 và tua đến vị trí cách cuối bài `5 giây`.
  2. Để trình phát tự chuyển sang bài 2 (`Player.MEDIA_ITEM_TRANSITION_REASON_AUTO`).
  3. Quan sát âm thanh tại điểm chuyển bài, bộ đếm thời gian phát trên `UnifiedPlayerSheetV2` và log `TransitionDebug` trong Logcat.
- **Kết quả kỳ vọng:**
  - `TransitionController.scheduleTransitionFor` ghi nhận `"Crossfade globally disabled. Using default gap."` hoặc `"Transition disabled or zero duration."` và đảm bảo `engine.setPauseAtEndOfMediaItems(false)`.
  - Âm thanh chuyển từ bài 1 sang bài 2 mượt mà liên tục trên `playerA` mà không có khoảng im lặng kéo dài (`> 50 ms`) hay tiếng nổ lách tách (click/pop).
  - `MediaSession` cập nhật tiêu đề, thời lượng và `ListeningStatsTracker.onTrackChanged` bắt đầu phiên nghe mới cho bài 2 ngay tại điểm chuyển.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình hiển thị đồng hồ phát từ 5 giây cuối bài 1 sang 5 giây đầu bài 2 kèm thu âm trực tiếp đầu ra loa/tai nghe, lưu `TC-AUD-001.mp4`.
  - **Đo đạc / Công cụ:** Lọc `adb logcat -s TransitionDebug DualPlayerEngine`, kiểm tra không có `player_rebuild_start` hoặc `performOverlapTransition`.

### TC-AUD-002: Chuyển bài Crossfade bằng hai ExoPlayer và hủy kịp thời khi Skip hoặc Pause
- **Màn hình / Tính năng:** Điều phối Crossfade (Overlap Transition) — `data/service/player/TransitionController.kt`, `data/service/player/DualPlayerEngine.kt` (Route: Service / `DualPlayerEngine`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Có ít nhất 3 bài nhạc dài `> 30 giây` trong hàng chờ phát.
  - Bật Crossfade toàn cục (ví dụ `durationMs = 5000`) trong Settings → Playback hoặc qua `EditTransitionScreen`.
- **Các bước thực hiện:**
  1. Phát bài 1 và tua đến trước điểm kết thúc `20 giây` (cách `transitionPoint` > `15_000L` ms).
  2. Chờ đến mốc `<= 15 giây` trước `transitionPoint` để `DualPlayerEngine.prepareNext` khởi tạo `playerB`, rồi chờ `performOverlapTransition` chạy trong `5000 ms`.
  3. Khi bài 2 đã trở thành `playerA` và đang phát, tua đến trước `transitionPoint` của bài 2 và bấm nút **Next** thủ công giữa lúc Crossfade vừa bắt đầu (`progress ~ 0.4`).
  4. Lặp lại bước 2 trên bài 3 và bấm **Pause** ngay trước khi `transitionPoint` kích hoạt hoặc ngay trong lúc đang fade.
- **Kết quả kỳ vọng:**
  - Ở bước 2: Trong vòng 15 giây cuối trước `transitionPoint`, `playerB` được chuẩn bị ở `volume = 0f` và `pauseAtEndOfMediaItems = true` được bật cho `playerA`. Khi đến `transitionPoint`, `playerB` fade-in theo `envelope(progress, curveIn)` trong khi `playerA` fade-out theo `1f - envelope(progress, curveOut)` với bước `stepMs = 32L`, sau đó `playerB` được hoán đổi thành `playerA` và `playerB` cũ bị `pause()/stop()/clearMediaItems()`.
  - Ở bước 3: Khi người dùng skip thủ công (`reason != MEDIA_ITEM_TRANSITION_REASON_AUTO`), `DualPlayerEngine.cancelNext()` hủy ngay coroutine chuyển tiếp, không để 2 bài hát chồng lên nhau và `playerA.volume` trở lại `1f` (hoặc mức ReplayGain đúng).
  - Ở bước 4: Khi Pause, `TransitionController` hủy `transitionSchedulerJob` để không chạy vòng lặp chờ trên Main thread và tắt `pauseAtEndOfMediaItems`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình FullPlayer trong giai đoạn chuyển bài tự động, khi bấm Next giữa Crossfade và khi bấm Pause, lưu `TC-AUD-002.mp4`.
  - **Đo đạc / Công cụ:** Theo dõi `adb logcat -s TransitionDebug DualPlayerEngine`, xác nhận log `"FIRING TRANSITION NOW!"`, `"Swapped MediaSession player to new instance."` và sự kiện hủy khi skip/pause.

### TC-AUD-003: Độ mượt khung hình và tiêu thụ RAM khi Crossfade trên hàng chờ > 200 bài ở thiết bị RAM thấp
- **Màn hình / Tính năng:** Windowed Auxiliary Queue & Adaptive LoadControl — `data/service/player/DualPlayerEngine.kt` (`loadControlBufferProfileFor`, `auxiliaryWindowBounds`, `MAX_AUXILIARY_TIMELINE_ITEMS = 200`) (Route: Service / `DualPlayerEngine`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** cài trên thiết bị tầm trung / RAM thấp (`4 GB RAM` hoặc bật cờ `ActivityManager.isLowRamDevice`).
  - Thư viện có ít nhất `500 bài` nhạc Lossless FLAC/ALAC; bật Crossfade `4000 ms`.
  - Bật **Advanced Diagnostics** trong Settings → Device capabilities.
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Mở Library → Songs, phát toàn bộ danh sách `500+ bài` ở vị trí thứ `250`, mở `FullPlayerContent`.
  3. Tua đến cách cuối bài `18 giây` và để Crossfade diễn ra tự động trong khi vuốt qua lại `AlbumCarouselSection` / mở `QueueBottomSheet`.
  4. Ngay sau khi Crossfade hoàn tất, nhấn **Mark Lag Now** (nếu cảm nhận khựng) và xuất báo cáo hiệu năng `DebugPerformanceReport` trong Settings → Device capabilities.
- **Kết quả kỳ vọng:**
  - `playerB` chỉ nạp tối đa `MAX_AUXILIARY_TIMELINE_ITEMS = 200` item quanh `targetIndex` (`auxiliaryWindowBounds`), và bộ đệm dùng profile phù hợp (`30s/60s` trên máy thường hoặc `15s/30s` trên `isLowRamDevice`).
  - Không xảy ra giật UI khi hoán đổi player & `MediaSession`: `Janky frames < 2%`, P95 frame time `<= 16.6 ms` (60Hz) hoặc `<= 8.3 ms` (120Hz), FPS duy trì `>= 58 fps` (60Hz) / `>= 115 fps` (120Hz).
  - Không có Main-thread stall `> 100 ms` trong `DebugPerformanceReport` tại thời điểm `prepareNext` và `performOverlapTransition`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps" và "Profile HWUI rendering" (On screen as bars), quay màn hình `FullPlayerContent` suốt 20 giây quanh thời điểm Crossfade, lưu `TC-AUD-003.mp4`.
  - **Đo đạc / Công cụ:** Thu `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-AUD-003_gfxinfo.txt`, ghi trace Perfetto `TC-AUD-003.perfetto-trace` và xuất `DebugPerformanceReport_TC-AUD-003.json` (kiểm tra `PerformanceMetrics.Timings.TRANSITION`).

### TC-AUD-004: Chính sách Hi-Fi Mode (`PCM_FLOAT`), `HiResOutputPolicy` và `AudioDecoderPolicy` cho ALAC/MIDI/Lossy
- **Màn hình / Tính năng:** Đường dẫn giải mã Hi-Res & Extension Renderer — `data/service/player/HiFiCapabilityChecker.kt`, `data/service/player/HiResOutputPolicy.kt`, `data/service/player/AudioDecoderPolicy.kt`, `data/service/player/DualPlayerEngine.kt` (Route: Service / `DualPlayerEngine`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thiết bị hỗ trợ `ENCODING_PCM_FLOAT` (hoặc thiết bị giả lập không hỗ trợ để kiểm tra nhánh từ chối của `HiFiCapabilityChecker.isSupported()`).
  - Thư viện có 4 tệp mẫu: (A) FLAC 24-bit/96kHz (`bitrate > 1_000_000 bps`), (B) MP3 320 kbps (`lossy`), (C) ALAC `.m4a` (`audio/alac`), (D) MIDI `.mid` (`audio/midi`).
- **Các bước thực hiện:**
  1. Bật **Hi-Fi Mode** trong Settings → Playback → Audio (`userPreferencesRepository.hiFiModeEnabledFlow = true`).
  2. Phát lần lượt tệp (A) FLAC 24-bit/96kHz, rồi chuyển sang tệp (B) MP3 320 kbps mà không tắt Hi-Fi Mode.
  3. Phát tệp (C) ALAC `.m4a` và tệp (D) MIDI `.mid`.
  4. Kiểm tra Logcat tag `HiFiCapability`, `HiResOutput`, `DualPlayerEngine` và trạng thái `isAudioOffloadEnabled`.
- **Kết quả kỳ vọng:**
  - Khi bật Hi-Fi Mode: `DualPlayerEngine.setHiFiMode(true)` gọi `HiFiCapabilityChecker.isSupported()` (2 bước: `AudioTrack.getMinBufferSize` + tạo `AudioTrack` `ENCODING_PCM_FLOAT` 44.1kHz). Nếu hỗ trợ, `isAudioOffloadEnabled` chuyển thành `false` và player được rebuild (`rebuildPlayersPreservingMasterState`) giữ đúng bài & vị trí (`> 5000 ms`). Nếu thiết bị không hỗ trợ, giữ nguyên chế độ chuẩn và ghi log cảnh báo, không crash.
  - Với tệp (A) FLAC > 1000 kbps: `AdaptiveHiResMediaCodecAudioRenderer` và `AdaptiveHiResAudioSink` đánh dấu `allowFloatOutputForCurrentTrack = true` (`useFloat=true`).
  - Với tệp (B) MP3 lossy: `HiResOutputPolicy.isLossyMimeType` trả về `true`, ép `KEY_PCM_ENCODING = AudioFormat.ENCODING_PCM_16BIT` (`useFloat=false`, `SINK_FORMAT_SUPPORTED_WITH_TRANSCODING`) mà **không** cần rebuild lại `ExoPlayer`.
  - Với tệp (C) ALAC và (D) MIDI: `AudioDecoderPolicy.shouldUseExtensionRenderer` trả về `true`, bỏ qua platform MediaCodec để dùng FFmpeg/MIDI extension renderer phát được âm thanh chuẩn xác.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác bật Hi-Fi Mode và chuyển qua lại giữa các bài FLAC Hi-Res, MP3, ALAC, MIDI kèm kiểm tra thanh tiến trình phát chạy mượt, lưu `TC-AUD-004.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb logcat -s HiFiCapability HiResOutput DualPlayerEngine` và xuất `DebugPerformanceReport_TC-AUD-004.json` kiểm tra `audio_decoder_initialized` & `audio_format_changed`.

### TC-AUD-005: Giới hạn tần số lấy mẫu > 192 kHz (`HiResSampleRateCapAudioProcessor`) và downmix Surround 5.1/7.1 (`SurroundDownmixProcessor`)
- **Màn hình / Tính năng:** Audio Processor Chain cho Ultra-Hi-Res & Đa kênh — `data/service/player/HiResSampleRateCapAudioProcessor.kt`, `data/service/player/SurroundDownmixProcessor.kt` (Route: Service / `DualPlayerEngine`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (packageId `com.theveloper.pixelplay`, R8 + Baseline Profile, `isDebuggable = false`).
  - Bật **Advanced Diagnostics** trong Settings → Device capabilities.
  - Có tệp PCM/FLAC tần số cực cao `352.8 kHz` hoặc `384 kHz` và tệp FLAC/AC3 đa kênh `5.1 (6 channels)` hoặc `7.1 (8 channels)` với biên độ đỉnh sát 0 dBFS.
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước khi mở trình phát và bắt đầu cửa sổ đo.
  2. Phát tệp `352.8 kHz` / `384 kHz` từ Library và đo thời gian từ lúc bấm phát đến lúc `PlaybackState == STATE_READY` và âm thanh phát ra loa/tai nghe.
  3. Tua liên tục 5 lần trên tệp `384 kHz` để kiểm tra `flush()` / `queueEndOfStream()` của `HiResSampleRateCapAudioProcessor`.
  4. Phát tệp `5.1` và `7.1` đa kênh, nghe qua tai nghe stereo và kiểm tra hiện tượng vỡ tiếng (clipping) hoặc treo decoder, rồi thu `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-AUD-005_gfxinfo.txt`.
- **Kết quả kỳ vọng:**
  - `HiResSampleRateCapAudioProcessor` giảm tần số từ `352.8/384 kHz` xuống `<= 192_000 Hz` (`downsampleFactor = 2`, lọc FIR Hamming-windowed sinc), tránh lỗi treo vô hạn `"loading audio"` của `AudioTrack` trên Android; thời gian chuẩn bị phát (`PLAYBACK_PREPARE`) `<= 800 ms`.
  - `SurroundDownmixProcessor` nhận 6 hoặc 8 kênh PCM 16-bit/float và downmix sang stereo 2 kênh chuẩn hóa L1 (`COEFFS_51` / `COEFFS_71`), không vượt biên độ `[-1.0, 1.0]` / `[Short.MIN_VALUE, Short.MAX_VALUE]` (không vỡ tiếng).
  - UI Player giữ tốc độ khung hình `>= 58 fps` (60Hz) / `>= 115 fps` (120Hz), `Janky frames < 2%` khi tua liên tục.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình Player khi mở và tua tệp 384 kHz và tệp 5.1/7.1 kèm bật "Show taps" và "Profile HWUI rendering" (On screen as bars), lưu `TC-AUD-005.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước đo rồi thu `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-AUD-005_gfxinfo.txt`; xuất `DebugPerformanceReport_TC-AUD-005.json` để xác minh `PLAYBACK_PREPARE` (`<= 800 ms`), `AUDIO_DECODER_INIT`, và ghi `TC-AUD-005.perfetto-trace`.

### TC-AUD-006: Tự động Fallback khi Hardware Audio Offload bị treo/reset nhưng không rebuild nhầm khi Seek hoặc vừa Crossfade
- **Màn hình / Tính năng:** Bảo vệ chống kẹt Hardware Audio Offload — `data/service/player/DualPlayerEngine.kt` (`scheduleAudioOffloadFallbackIfNeeded`, `disableAudioOffloadForSession`, `shouldTriggerAudioOffloadStallFallback`, `shouldDisableAudioOffloadOnEarlyBuffering`) (Route: Service / `DualPlayerEngine`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị có Hardware Audio Offload đang bật (`hiFiModeEnabled == false`, thiết bị không nằm trong danh sách tắt mặc định Xiaomi SDK>=36 / Pixel SDK>=37 / Lava MTK SDK>=35).
  - Bật **Advanced Diagnostics** trong Settings → Device capabilities để quan sát các sự kiện `player_rebuild_start` và `offload_fallback`.
- **Các bước thực hiện:**
  1. **Kịch bản Seek sớm:** Phát 1 bài cục bộ (Opus/FLAC/MP3) và ngay trong vòng `500 ms` đầu sau khi nhạc vừa chạy (`lastPlayingAtMs > 0`), kéo thanh tua `WavySliderExpressive` liên tục 3 lần.
  2. **Kịch bản Post-Crossfade:** Bật Crossfade `3000 ms`, đợi chuyển sang bài 2 và quan sát trong `2000 ms` đầu sau hoán đổi (`POST_TRANSITION_OFFLOAD_GUARD_MS = 2000L`).
  3. **Kịch bản Stall thật (trên thiết bị/HAL lỗi offload hoặc mô phỏng):** Phát nhạc khi `playWhenReady = true` nhưng `!isPlaying` kéo dài quá `AUDIO_OFFLOAD_STALL_FALLBACK_MS = 4000 ms` hoặc HAL rơi vào `STATE_BUFFERING` trong `< 500 ms` không do seek/transition.
- **Kết quả kỳ vọng:**
  - Ở bước 1 & 2: Cờ `isPostSeekBuffering` (`< 1500 ms` từ `notifyExternalSeekInitiated` / `DISCONTINUITY_REASON_SEEK`), `isPostTransitionBuffering` (`< 2000 ms`), và `isPostMediaItemTransition` (`< 2000 ms`) chặn không cho `shouldDisableAudioOffloadOnEarlyBuffering` kích hoạt rebuild nhầm -> không có tiếng khựng hay rớt `MediaSession`.
  - Ở bước 3: Sau `4000 ms` stall hoặc early HAL reset thật sự, `disableAudioOffloadForSession` đặt `audioOffloadEnabled = false`, ghi `PerformanceMetrics.recordOffloadFallback`, rebuild `playerA` (giữ nguyên queue, index, repeat/shuffle và vị trí nếu `> 5000 ms`) và phát lại âm thanh bình thường qua đường PCM mà không bị kẹt câm tiếng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác seek sớm và theo dõi thanh thời gian chạy tiếp không bị đứng ở 0:00, lưu `TC-AUD-006.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s DualPlayerEngine TransitionDebug` và xuất `DebugPerformanceReport_TC-AUD-006.json` đối chiếu `offload_fallback` (`offloadFallbackCount`) và `player_rebuild_start`.

### TC-AUD-007: Chuẩn hóa âm lượng ReplayGain (Track / Album) và chống vọt âm lượng khi chuyển bài hoặc Crossfade
- **Màn hình / Tính năng:** ReplayGain Normalization — `data/media/ReplayGainManager.kt`, `data/service/ReplayGainProcessor.kt`, `data/service/MusicService.kt` (Route: Service / `ReplayGainProcessor`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Có ít nhất 2 bài hát có tag ReplayGain âm sâu (ví dụ Bài 1: `REPLAYGAIN_TRACK_GAIN = -9.5 dB`, `REPLAYGAIN_ALBUM_GAIN = -6.0 dB`; Bài 2: không có tag ReplayGain hoặc `R128_TRACK_GAIN`).
  - Trong Settings → Playback, bật **ReplayGain** và chuẩn bị chuyển đổi chế độ **Track Gain** / **Album Gain**.
- **Các bước thực hiện:**
  1. Bật ReplayGain ở chế độ **Track Gain**, phát Bài 1 (có tag `-9.5 dB`).
  2. Chuyển chế độ sang **Album Gain** khi Bài 1 đang phát.
  3. Bật Crossfade `3000 ms`, chuyển từ Bài 2 (không tag, volume `1.0f`) sang Bài 1 (`-9.5 dB`) rồi ngược lại.
  4. Tạm dừng rồi bấm phát lại Bài 1, hoặc tua trên Bài 1, kiểm tra xem có bị vọt âm lượng tối đa (`1.0f`) thoáng qua rồi mới tụt xuống hay không.
  5. Tắt ReplayGain khi đang phát Bài 1.
- **Kết quả kỳ vọng:**
  - Ở bước 1 & 2: `ReplayGainManager.gainDbToVolume` chuyển dB thành hệ số tuyến tính `10^(gainDb/20)` giới hạn `[0.0, 1.0]` (không làm thay đổi `userSelectedVolume` do `expectedVolume` lọc phản hồi `onVolumeChanged`). Chuyển Track <-> Album cập nhật âm lượng ngay tức thì qua `replayGainProcessor.apply(...)`.
  - Ở bước 3: `prepareForTransition` nạp trước `incomingTrackReplayGainVolume` từ cache để vòng lặp fade-in kết thúc đúng ở mức ReplayGain của Bài 1, không bị nhảy vọt âm lượng lúc kết thúc Crossfade.
  - Ở bước 4: `reapplyLastAppliedVolume` áp dụng lại ngay mức gain trước đó khi resume/seek cùng bài, không có đỉnh âm lượng bất ngờ.
  - Ở bước 5: Tắt ReplayGain khôi phục `engine.masterPlayer.volume` về đúng `userSelectedVolume`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình Settings + Player kèm ghi âm so sánh độ lớn âm thanh khi chuyển đổi ReplayGain và Crossfade, lưu `TC-AUD-007.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s ReplayGainManager MusicService_PixelPlay` các dòng `"ReplayGain: Applied volume=..."` và `"ReplayGain: Stored pending volume=..."`.

### TC-AUD-008: Tự động tạm dừng khi âm lượng về 0 (`pauseOnVolumeZero`) và tự phát lại khi cắm lại tai nghe/Bluetooth (`resumeOnHeadsetReconnect`)
- **Màn hình / Tính năng:** Phản ứng phần cứng âm lượng & tai nghe — `data/service/MusicService.kt` (`systemVolumeObserver`, `headsetReconnectCallback`, `HEADSET_RECONNECT_RESUME_WINDOW_MS = 15_000L`), `presentation/screens/SettingsCategoryScreen.kt` (Route: `SettingsCategory.PLAYBACK` / `MusicService`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Mở Settings → Playback, bật cả **Pause when volume reaches 0** (`pauseOnVolumeZero`) và **Resume on headset reconnect** (`resumeOnHeadsetReconnect`).
  - Có tai nghe có dây / USB-C hoặc tai nghe Bluetooth A2DP/BLE đã ghép đôi.
- **Các bước thực hiện:**
  1. Phát nhạc qua loa ngoài hoặc tai nghe, nhấn nút giảm âm lượng phần cứng của điện thoại cho đến khi `STREAM_MUSIC == 0`.
  2. Bấm phát lại nhạc với tai nghe đang kết nối ở mức âm lượng `> 0`.
  3. Rút tai nghe (hoặc tắt kết nối Bluetooth trên tai nghe) để kích hoạt `AUDIO_BECOMING_NOISY`. Xác nhận nhạc tạm dừng.
  4. **Trong vòng `< 15 giây`** (`HEADSET_RECONNECT_RESUME_WINDOW_MS`), cắm lại tai nghe hoặc bật lại Bluetooth tai nghe.
  5. Lặp lại bước 3 nhưng **đợi `> 16 giây`** mới cắm lại tai nghe.
- **Kết quả kỳ vọng:**
  - Ở bước 1: Ngay khi `STREAM_MUSIC` chạm `0`, `systemVolumeObserver` / `onVolumeChanged(0f)` gọi `player.pause()`.
  - Ở bước 3 & 4: `onPlayWhenReadyChanged(false, PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY)` đánh dấu `shouldResumeAfterHeadsetReconnect = true`; khi cắm/kết nối lại tai nghe hỗ trợ (`TYPE_WIRED_HEADSET`, `TYPE_USB_HEADSET`, `TYPE_BLUETOOTH_A2DP`, `TYPE_BLE_HEADSET`,...) trong vòng `<= 15 giây`, `maybeResumeAfterHeadsetReconnect()` tự gọi `player.play()`.
  - Ở bước 5: Sau quá 15 giây (`elapsedSinceNoisyPause > 15_000L`), `clearHeadsetReconnectResume()` xóa cờ và nhạc **không** tự phát lại bất ngờ.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình thể hiện thanh âm lượng hệ thống xuống 0 -> icon Play/Pause đổi trạng thái, và test cắm/rút tai nghe trong khung `< 15s` và `> 15s`, lưu `TC-AUD-008.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s MusicService_PixelPlay` các log `"pauseOnVolumeZero"`, `"Marked playback for headset reconnect resume"`, `"Resuming playback after headset reconnect"`.

### TC-AUD-009: Xử lý mất/nhận lại Audio Focus (`LOSS`, `LOSS_TRANSIENT`, `DELAYED`) khi đang phát bình thường và khi đang Crossfade
- **Màn hình / Tính năng:** Quản lý Audio Focus — `data/service/player/DualPlayerEngine.kt` (`focusChangeListener`, `requestAudioFocus`, `shouldResumeAfterTransientAudioFocusLoss`) (Route: Service / `DualPlayerEngine`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Bật Crossfade `5000 ms` để dễ quan sát trạng thái có 2 player chạy song song (`transitionRunning == true`).
  - Có sẵn 1 ứng dụng khác chiếm Audio Focus (ví dụ: cuộc gọi đến / trình gọi mô phỏng `AUDIOFOCUS_GAIN_TRANSIENT`, và YouTube/Spotify gây `AUDIOFOCUS_GAIN` lâu dài).
- **Các bước thực hiện:**
  1. Phát nhạc trên PixelPlayer và kích hoạt 1 cuộc gọi thoại ngắn (hoặc app phát âm báo `AUDIOFOCUS_GAIN_TRANSIENT`) đúng lúc `playerA` đang phát bình thường, rồi kết thúc cuộc gọi sau 5 giây.
  2. Kích hoạt lại `AUDIOFOCUS_LOSS_TRANSIENT` đúng lúc **Crossfade đang chạy giữa `playerA` và `playerB`**, rồi trả lại Audio Focus (`AUDIOFOCUS_GAIN`).
  3. Phát nhạc trên PixelPlayer rồi mở YouTube phát 1 video có tiếng (gây `AUDIOFOCUS_LOSS` vĩnh viễn), sau đó tắt YouTube.
- **Kết quả kỳ vọng:**
  - Ở bước 1: `AUDIOFOCUS_LOSS_TRANSIENT` đặt `isFocusLossPause = true`, tạm dừng `playerA`; khi nhận `AUDIOFOCUS_GAIN`, nhạc tự động phát tiếp.
  - Ở bước 2: Cả `playerA.playWhenReady` và `playerB.playWhenReady` đều bị tạm dừng đồng thời; `shouldResumeAfterTransientAudioFocusLoss` giữ `isFocusLossPause = true` và khi nhận `AUDIOFOCUS_GAIN`, cả 2 player đang transition đều được phục hồi (`if (transitionRunning) playerB?.playWhenReady = true`) mà không bị câm 1 kênh hay rò rỉ âm thanh nền khi đang mất focus.
  - Ở bước 3: `AUDIOFOCUS_LOSS` đặt `isFocusLossPause = false`, tạm dừng cả 2 player và gọi `abandonAudioFocus()`; khi tắt YouTube, PixelPlayer **không** tự phát lại trái ý người dùng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay toàn cảnh chia đôi hoặc chuyển app YouTube/Cuộc gọi để chứng minh hành vi pause/resume đúng chuẩn, lưu `TC-AUD-009.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s TransitionDebug` và `adb shell dumpsys audio` xác nhận focus stack.

### TC-AUD-010: Nhận lệnh Media Button (`KEYCODE_MEDIA_PLAY_PAUSE`, `NEXT`, `PREVIOUS`) khi Cold Start hoặc app ở trạng thái nền
- **Màn hình / Tính năng:** Bộ thu phím Media phần cứng — `data/service/PixelPlayMediaButtonReceiver.kt`, `data/service/MusicService.kt` (`ColdStartActionBuffer`, `markPendingMediaButtonForegroundStart`) (Route: BroadcastReceiver / Service)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Trước đó đã phát một danh sách nhạc để `MusicService` lưu `PlaybackQueueSnapshot` vào DataStore, sau đó vuốt đóng hoàn toàn ứng dụng khỏi Recents (`onTaskRemoved` khi `keepPlayingInBackground = false` hoặc force stop service).
  - Kết nối tai nghe Bluetooth / tai nghe có phím bấm hoặc dùng lệnh ADB mô phỏng phím media.
- **Các bước thực hiện:**
  1. Đảm bảo `MusicService` chưa chạy (`adb shell dumpsys activity services com.theveloper.pixelplay` không có `MusicService`).
  2. Nhấn phím Play/Pause trên tai nghe Bluetooth (hoặc gửi `adb shell cmd media_session dispatch play-pause`).
  3. Trong vòng 300 ms tiếp theo khi `MusicService` đang khôi phục snapshot, bấm thêm phím Next (`KEYCODE_MEDIA_NEXT`).
- **Kết quả kỳ vọng:**
  - `PixelPlayMediaButtonReceiver.onReceive` gọi `MusicService.markPendingMediaButtonForegroundStart()` và xử lý an toàn trường hợp `BackgroundServiceStartNotAllowedException` nếu app đang cached (không crash).
  - `MusicService.onCreate()` thăng cấp foreground tạm thời (`startTemporaryForegroundForCommand`, notification `NOTIFICATION_ID = 101`, channel `pixelplay_music_channel`) trong hạn mức 5 giây của Android.
  - Các thao tác gửi trong lúc `isRestorePending == true` được xếp vào `ColdStartActionBuffer` (`ColdStartPendingAction.MediaButton`), phát lại ngay sau khi `restorePlaybackQueueSnapshotIfNeeded()` nạp xong queue (chú ý 2 lệnh `PlayOrToggle` liên tiếp tự triệt tiêu nhau nếu bấm đúp), và không bỏ sót lệnh `Next`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay từ màn hình Home khi app đang tắt hoàn toàn, bấm phím tai nghe hoặc chạy lệnh ADB và thấy notification player hiện lên phát nhạc, lưu `TC-AUD-010.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s MediaButtonReceiver MusicService_PixelPlay` không có `ForegroundServiceStartNotAllowedException` chưa được bắt.

---

## Nhóm 2: Equalizer & Audio Effects

### TC-AUD-011: Bật/tắt Equalizer và chuyển đổi mượt giữa 3 chế độ `SLIDERS`, `GRAPH`, `HYBRID`
- **Màn hình / Tính năng:** Màn hình Equalizer & View Modes — `presentation/screens/EqualizerScreen.kt`, `presentation/viewmodel/EqualizerViewModel.kt`, `data/equalizer/EqualizerManager.kt` (Route: `Screen.Equalizer` / `"equalizer"`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đang phát 1 bài nhạc qua loa hoặc tai nghe để `dualPlayerEngine.getAudioSessionId() != 0`.
  - Điều hướng tới `EqualizerScreen` (từ Navigation Rail, `AppSidebarDrawer`, hoặc `SettingsAdaptiveScreen`).
- **Các bước thực hiện:**
  1. Nhấn nút nguồn (`FilledIconToggleButton`, `equalizer_enable_cd`) ở góc trên bên phải TopBar (hoặc `embedded_eq_controls_bar` trên tablet) để bật Equalizer.
  2. Kiểm tra chế độ mặc định `EqualizerViewMode.SLIDERS` (10 band chia thành 2 trang trong `HorizontalPager`, mỗi trang 5 thanh `VerticalBandSlider` từ `-15` đến `+15`). Kéo thanh 62Hz lên `+8` và vuốt sang trang 2 kéo thanh 4kHz xuống `-5`.
  3. Nhấn nút đổi chế độ hiển thị (`equalizer_change_view_mode_cd`) để chuyển sang `EqualizerViewMode.GRAPH` (`GraphBandSliders` hiển thị đủ 10 cột kèm đường cong Cubic Bézier và vùng tô gradient). Kéo một điểm trên đồ thị.
  4. Nhấn nút đổi chế độ lần nữa để chuyển sang `EqualizerViewMode.HYBRID` (`HybridFrequencyResponseGraph` ở trên + 4 tab nhóm tần số `Bass`, `Low Mids`, `High Mids`, `Treble` với `HybridHorizontalSlider`).
  5. Tắt Equalizer và thoát màn hình rồi mở lại.
- **Kết quả kỳ vọng:**
  - Khi bật, hình dạng nút nguồn morph bo tròn (`12` -> `50`), `EqualizerManager.attachToAudioSessionIfNeeded` gắn effect vào `audioSessionId` hiện tại và ánh xạ 10 band UI sang số band phần cứng (`deviceBandCount`, thường 5 band bằng cách tính trung bình các band tương ứng).
  - Giá trị từng band đồng bộ 100% khi chuyển qua lại `SLIDERS` <-> `GRAPH` <-> `HYBRID`, badge preset tự đổi sang `Custom` và hiện nút `Save` (`R.string.common_save`).
  - Trạng thái bật/tắt, viewMode và các mức band được lưu qua `EqualizerPreferencesRepository` (debounce 150ms + flush trong `onCleared()`) và giữ nguyên khi quay lại màn hình.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác bật EQ, kéo band ở cả 3 chế độ `SLIDERS`/`GRAPH`/`HYBRID`, thoát và vào lại màn hình, lưu `TC-AUD-011.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s EqualizerManager EqualizerViewModel` xác nhận `equalizer_attach_success` và mapping `Set band X to Y mB`.

### TC-AUD-012: Quản lý Custom Preset (`SavePresetDialog`, `CustomPresetsSheet`, `RenamePresetDialog`, `ReorderPresetsSheet`)
- **Màn hình / Tính năng:** Quản lý Preset Equalizer — `presentation/screens/EqualizerScreen.kt`, `presentation/components/SavePresetDialog.kt`, `presentation/components/CustomPresetsSheet.kt`, `presentation/components/ReorderPresetsSheet.kt` (Route: `Screen.Equalizer` + Modals)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang ở `EqualizerScreen`, Equalizer đang bật và đã chỉnh ít nhất 2 thanh band để trạng thái chuyển sang `"custom"`.
- **Các bước thực hiện:**
  1. Bấm chip **Save** (`R.string.common_save`) để mở `SavePresetDialog`. Thử bấm Save khi ô tên trống -> kiểm tra lỗi validate (`equalizer_error_name_empty`).
  2. Nhập tên `"My Bass Curve"` và bấm Save.
  3. Chỉnh thêm 1 thanh band bất kỳ trên `"My Bass Curve"`, kiểm tra xuất hiện 2 chip **Update** (`equalizer_action_update`) và **Save New** (`equalizer_action_save_new`); bấm **Update**.
  4. Bấm vào chip tên preset hiện tại (có icon `ExpandMore`) để mở `CustomPresetsSheet`: thử bấm Pin/Unpin (ngôi sao), bấm Rename (`RenamePresetDialog`) đổi thành `"Late Night"`, rồi bấm Delete để xóa preset đang chọn.
  5. Bấm tab **Edit** (icon bút chì) ở cuối `PresetTabsRow` để mở toàn màn hình `ReorderPresetsSheet`: kéo thả đổi vị trí các preset đang ghim bằng `draggableHandle()`, bấm icon con mắt để ẩn/hiện một preset hệ thống, bấm nút **Done** (FAB); sau đó mở lại và thử nút **Reset to default** (`AlertDialog` xác nhận).
- **Kết quả kỳ vọng:**
  - `SavePresetDialog` và `RenamePresetDialog` chặn tên rỗng/chỉ có khoảng trắng bằng thông báo lỗi đỏ.
  - Preset mới lưu được tự động ghim (`togglePinPreset`) và chọn ngay (`selectPreset`).
  - Khi xóa preset đang được dùng ở `CustomPresetsSheet`, `EqualizerViewModel.deleteCustomPreset` tự chuyển về `EqualizerPreset.FLAT`.
  - Thứ tự và danh sách preset ẩn/hiện trong `ReorderPresetsSheet` phản ánh chính xác lên `PresetTabsRow` sau khi bấm Done, và khôi phục hoàn toàn về `EqualizerPreset.ALL_PRESETS` khi xác nhận Reset.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay toàn bộ vòng đời Save -> Update -> Rename -> Reorder -> Reset -> Delete preset, lưu `TC-AUD-012.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra DataStore preferences của `EqualizerPreferencesRepository` giữ nguyên sau khi kill app và mở lại.

### TC-AUD-013: Điều khiển Bass Boost, Virtualizer, Loudness Enhancer, `UnsupportedEffectCard` và `systemVolume` Slider
- **Màn hình / Tính năng:** Hiệu ứng âm thanh phụ trợ & Âm lượng hệ thống — `presentation/screens/EqualizerScreen.kt`, `data/equalizer/EqualizerManager.kt`, `presentation/viewmodel/EqualizerViewModel.kt` (Route: `Screen.Equalizer`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang phát nhạc trên thiết bị thực (kiểm tra trên 1 máy có đầy đủ BassBoost/Virtualizer/Loudness và 1 máy/emulator thiếu UUID Virtualizer hoặc BassBoost nếu có).
- **Các bước thực hiện:**
  1. Ở phần `EffectControlsSection`, cuộn ngang để quan sát 3 thẻ: **Bass Boost**, **Virtualizer**, **Loudness**.
  2. Bật `Switch` của Bass Boost, xoay/kéo `WavyArcSlider` từ `0%` lên `75%` (`750/1000`). Thực hiện tương tự cho Virtualizer (`50%`) và Loudness (`60%`, tương đương `600 mB`).
  3. Nếu có hiệu ứng không được phần cứng hỗ trợ (`isSupported == false`), kiểm tra hiển thị `UnsupportedEffectCard` và bấm nút `Close` để ẩn thẻ (`set...Dismissed(true)`).
  4. Cuộn xuống `VolumeControlCard`, kéo thanh `Slider` âm lượng (`systemVolume`) từ `30%` lên `80%` và đối chiếu với phím âm lượng hệ thống.
- **Kết quả kỳ vọng:**
  - `WavyArcSlider` hiển thị đúng phần trăm (`common_percentage_text`), khi `isEnabled == false` thanh trượt bị vô hiệu hóa (`enabled = false`).
  - `EqualizerManager` gọi đúng `bassBoost.setStrength(0..1000)`, `virtualizer.setStrength(0..1000)`, và `loudnessEnhancer.setTargetGain(0..1000)` (`MAX_LOUDNESS_GAIN_MB = 1000`).
  - Thẻ không hỗ trợ hiển thị `"Not supported"` và ẩn vĩnh viễn sau khi bấm Dismiss (lưu trong DataStore).
  - Kéo `VolumeControlCard` thay đổi trực tiếp `AudioManager.STREAM_MUSIC` với flag `0` (không bật popup hệ thống gây che UI) và kích hoạt haptic feedback mỗi bước `5%`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác bật từng effect, xoay `WavyArcSlider` và kéo `VolumeControlCard`, lưu `TC-AUD-013.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s EqualizerManager` xác nhận các log `"Bass boost strength: ..."`, `"Virtualizer strength: ..."`, `"Loudness enhancer strength: ..."`.

### TC-AUD-014: Độ mượt khung hình khi kéo nhanh thanh tần số dọc (`CustomVerticalSlider`) và vẽ đồ thị `GraphBandSliders`
- **Màn hình / Tính năng:** Hiệu năng render Canvas & Slider Equalizer — `presentation/screens/EqualizerScreen.kt` (`CustomVerticalSlider`, `GraphBandSliders`, `HybridFrequencyResponseGraph`) (Route: `Screen.Equalizer`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`**, màn hình 60Hz/120Hz.
  - Đang mở `EqualizerScreen` ở chế độ `GRAPH` (`GraphBandSliders` vẽ 10 cột + `Path.cubicTo` + gradient fill theo thời gian thực) và đang phát nhạc.
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset`.
  2. Dùng ngón tay kéo nhanh liên tục lên xuống trên các cột tần số (62Hz, 250Hz, 1kHz, 4kHz, 16kHz) trong 10 giây ở chế độ `GRAPH`.
  3. Chuyển sang chế độ `SLIDERS` và kéo liên tục `CustomVerticalSlider` (có xoay hình `RoundedStarShape` 0–360 độ theo giá trị) trong 10 giây.
  4. Chuyển sang chế độ `HYBRID` và kéo `HybridHorizontalSlider` xem `HybridFrequencyResponseGraph` cập nhật.
- **Kết quả kỳ vọng:**
  - Đường cong `Path.cubicTo` và `RoundedStarShape` thumb bám sát ngón tay theo từng frame, không có độ trễ thị giác `> 16 ms` và không giật âm thanh khi `EqualizerManager.applyBandLevels` chạy đồng thời với debounce `SLIDER_PERSIST_DEBOUNCE_MS = 150L`.
  - P95 frame time `<= 16.6 ms` (60Hz) hoặc `<= 8.3 ms` (120Hz), `Janky frames < 2%`, FPS `>= 58 fps` (60Hz) / `>= 115 fps` (120Hz).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps" + "Profile HWUI rendering" (On screen as bars), quay thao tác kéo nhanh ở cả 3 mode, lưu `TC-AUD-014.mp4`.
  - **Đo đạc / Công cụ:** Thu `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-AUD-014_gfxinfo.txt` và `TC-AUD-014.perfetto-trace`.

### TC-AUD-015: Giữ nguyên hiệu ứng Equalizer qua Crossfade / thay đổi AudioSessionId và tự giải phóng khi tắt hết hiệu ứng
- **Màn hình / Tính năng:** Vòng đời Audio Session của Equalizer — `data/equalizer/EqualizerManager.kt` (`attachToAudioSessionIfNeeded`, `releaseIfUnused`, `failedEqualizerSessionIds`), `data/service/MusicService.kt` (Route: Service / `EqualizerManager`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Bật Crossfade `4000 ms`, bật Equalizer với preset dễ nhận biết (ví dụ: Bass cực đại `+15 dB` ở 31/62/125Hz và `-15 dB` ở dải cao).
  - Bật **Advanced Diagnostics** trong Settings → Device capabilities.
- **Các bước thực hiện:**
  1. Phát bài 1, tua đến cuối bài để `DualPlayerEngine` thực hiện Crossfade và hoán đổi `playerB -> playerA`, tạo ra `activeAudioSessionId` mới.
  2. Lắng nghe chất lượng âm thanh trên bài 2 và kiểm tra `EqualizerScreen` xem preset & mức band có bị reset hoặc mất tác dụng sau khi đổi session hay không.
  3. Tắt lần lượt tất cả các công tắc trên `EqualizerScreen` (Equalizer OFF, BassBoost OFF, Virtualizer OFF, Loudness OFF).
  4. Bật lại riêng Bass Boost hoặc Equalizer ngay sau đó.
- **Kết quả kỳ vọng:**
  - Ở bước 1 & 2: `MusicService` thu `engine.activeAudioSessionId` mới và gọi `equalizerManager.attachToAudioSessionIfNeeded(newSessionId)` dưới `attachMutex`, giải phóng handle cũ và gắn lại đúng band levels & effect state lên session mới — không rò rỉ native `AudioEffect` handle, không mất chất âm EQ sau Crossfade.
  - Ở bước 3: Khi `hasAnyEnabledEffects == false`, `EqualizerManager.releaseIfUnused()` giải phóng toàn bộ native `Equalizer`/`BassBoost`/`Virtualizer`/`LoudnessEnhancer` để tiết kiệm CPU/DSP và tránh xung đột Audio Offload.
  - Ở bước 4: Khi bật lại bất kỳ effect nào, `EqualizerViewModel` gọi `attachToAudioSessionIfNeeded(dualPlayerEngine.getAudioSessionId())` gắn lại hiệu ứng ngay lập tức.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình `EqualizerScreen` hoặc `FullPlayerContent` suốt thời điểm Crossfade và khi tắt/bật các công tắc effect, lưu `TC-AUD-015.mp4`.
  - **Đo đạc / Công cụ:** Xuất `DebugPerformanceReport_TC-AUD-015.json` kiểm tra chuỗi sự kiện `audio_session_changed` -> `equalizer_attach_success`, và log `adb logcat -s EqualizerManager`.

### TC-AUD-016: Xung đột cử chỉ giữa kéo thanh `CustomVerticalSlider`, `HorizontalPager` và cuộn `LazyColumn` / `TopBar` trên EqualizerScreen
- **Màn hình / Tính năng:** Cô lập cử chỉ cảm ứng đa hướng — `presentation/screens/EqualizerScreen.kt` (`CustomVerticalSlider`, `CollapsibleCommonTopBar`, `NestedScrollConnection`) (Route: `Screen.Equalizer`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Mở `EqualizerScreen` ở chế độ `SLIDERS` (có `HorizontalPager` bọc ngoài các `CustomVerticalSlider` nằm trong `LazyColumn` có `CollapsibleCommonTopBar`).
- **Các bước thực hiện:**
  1. Đặt ngón tay lên thanh `CustomVerticalSlider` (ví dụ 250Hz) và kéo dọc lên/xuống nhưng hơi chếch ngang (~20 độ).
  2. Thả tay và thử vuốt ngang ở vùng khoảng trống giữa 2 thanh slider để chuyển từ trang band 1 (31Hz–500Hz) sang trang band 2 (1kHz–16kHz).
  3. Đặt ngón tay vào vùng ngoài card slider (ví dụ tiêu đề hoặc khoảng trống) để cuộn `LazyColumn` xuống `VolumeControlCard` và thu gọn `CollapsibleCommonTopBar`.
  4. Xoay màn hình sang Landscape hoặc sử dụng chế độ Tablet (`embeddedInPane = true` trong `SettingsAdaptiveScreen`).
- **Kết quả kỳ vọng:**
  - Ở bước 1: `view.parent?.requestDisallowInterceptTouchEvent(true)` trong `CustomVerticalSlider` giữ quyền kéo cho thanh tần số — không bị `LazyColumn` cuộn trang hay `HorizontalPager` lật trang cướp cử chỉ giữa chừng.
  - Ở bước 2 & 3: Khi chạm ngoài thanh slider, `HorizontalPager` chuyển trang mượt và `NestedScrollConnection` thu gọn/mở rộng `CollapsibleCommonTopBar` đúng ngưỡng trung điểm, không kẹt nửa chừng.
  - Ở bước 4: Khi `embeddedInPane = true`, `CollapsibleCommonTopBar` được ẩn và thay bằng `embedded_eq_controls_bar`; không thanh nào bị cắt hay chồng lấn `MiniPlayerHeight`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay thử kéo lệch góc trên slider, chuyển trang pager và xoay ngang màn hình, lưu `TC-AUD-016.mp4`.
  - **Đo đạc / Công cụ:** Dùng `Layout Inspector` kiểm tra bounds của `CustomVerticalSlider` và padding đáy `MiniPlayerHeight`.

---

## Nhóm 3: Media Notification & SharedArtworkContentProvider

### TC-AUD-017: Media Notification hiển thị đầy đủ metadata, các nút tùy chỉnh (`Like`, `Shuffle`, `Repeat`, `Close`) và cờ `setLocalOnly(true)`
- **Màn hình / Tính năng:** Thông báo Media & Custom Commands — `data/service/LocalOnlyMediaNotificationProvider.kt`, `data/service/MusicNotificationProvider.kt`, `data/service/MusicService.kt` (Route: System Notification / `MediaLibrarySession`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Cấp quyền `POST_NOTIFICATIONS` (Android 13+).
  - Mở app phát một bài hát có đầy đủ Title, Artist, Album Art và đang có danh sách phát >= 3 bài.
- **Các bước thực hiện:**
  1. Kéo thanh thông báo hệ thống (Notification Shade) xuống để quan sát Media Notification của PixelPlayer.
  2. Kiểm tra các nút điều khiển chính (Play/Pause, Previous, Next) và các nút mở rộng (`buildMediaButtonPreferences`: Like, Close `R.drawable.rounded_close_24`, Shuffle, Repeat).
  3. Bấm nút **Like** trên notification, sau đó mở app kiểm tra trạng thái yêu thích của bài hát; làm ngược lại (Like trong app -> kiểm tra notification).
  4. Bấm **Shuffle** và **Repeat** trên notification, đối chiếu đồng bộ trạng thái trên app và Glance Widget.
  5. Kiểm tra kết nối Wear OS (nếu có đồng hồ ghép đôi) xem notification hệ thống điện thoại có bị nhân bản thành media control chung của Wear hay không.
- **Kết quả kỳ vọng:**
  - Notification hiển thị đúng tiêu đề, nghệ sĩ, ảnh bìa, thanh tiến trình và các nút Previous/Play-Pause/Next không bị xám trên SystemUI/OEM control center.
  - Bấm Like/Shuffle/Repeat kích hoạt `onCustomCommand` trong `MusicService`, cập nhật ngay icon (`ICON_HEART_FILLED`/`UNFILLED`, `ICON_SHUFFLE_ON`/`OFF`, `ICON_REPEAT_ONE`/`ALL`/`OFF`) qua `setMediaButtonPreferences` (debounce `250 ms`) và đồng bộ 2 chiều với Room/UI/Widget.
  - `LocalOnlyMediaNotificationProvider.createNotification` gắn `setLocalOnly(true)` để hệ thống không bridge trùng thông báo lên đồng hồ Wear OS.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác kéo notification, bấm Like/Shuffle/Repeat/Play-Pause rồi mở app kiểm tra đồng bộ, lưu `TC-AUD-017.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb shell dumpsys notification --noredact` kiểm tra `FLAG_LOCAL_ONLY` (`0x100`) và các `Notification.Action` của `NOTIFICATION_ID = 101`.

### TC-AUD-018: Đóng trình phát từ nút Close trên Media Notification (`CUSTOM_COMMAND_CLOSE_PLAYER`)
- **Màn hình / Tính năng:** Dọn dẹp Service & Notification khi bấm Close — `data/service/MusicService.kt` (`closeNotificationPlayer`, `stopPlaybackAndUnload`) (Route: System Notification / `MusicService`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang phát nhạc (có `MusicService` chạy foreground với `NOTIFICATION_ID = 101`), đã gắn ít nhất 1 Glance Widget ra màn hình chính.
- **Các bước thực hiện:**
  1. Đưa app xuống nền hoặc tắt màn hình rồi mở khóa, kéo thanh thông báo xuống.
  2. Bấm nút **Close** (`CUSTOM_COMMAND_CLOSE_PLAYER`) trên Media Notification.
  3. Kiểm tra lại thanh thông báo, widget trên màn hình chính và danh sách service đang chạy.
- **Kết quả kỳ vọng:**
  - `stopPlaybackAndUnload(reason = "notification_close_button", preservePlaybackSnapshot = false)` dừng phát ngay, gọi `player.stop()` và `player.clearMediaItems()`, xóa `PlaybackQueueSnapshot` đã lưu, hoàn tất `listeningStatsTracker.finalizeCurrentSession(forceSynchronousPersistence = true)`.
  - `stopForeground(STOP_FOREGROUND_REMOVE)` gỡ bỏ notification, `widgetUpdateManager.flushImmediateUpdate()` (timeout tối đa `1500 ms`) cập nhật widget về trạng thái chưa phát trước khi gọi `stopSelf()`.
  - Không xảy ra crash `ForegroundServiceDidNotStopInTimeException` hoặc notification treo.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay từ notification đang phát -> bấm Close -> kiểm tra notification biến mất và widget cập nhật trạng thái dừng, lưu `TC-AUD-018.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb shell dumpsys activity services com.theveloper.pixelplay` xác nhận `MusicService` đã dừng sạch.

### TC-AUD-019: Giải mã ảnh bìa dung lượng lớn (10–30 MB) cho Notification (`CoilBitmapLoader`) & `SharedArtworkContentProvider`
- **Màn hình / Tính năng:** Hiệu năng BitmapLoader & Stream Artwork — `data/service/CoilBitmapLoader.kt`, `data/provider/SharedArtworkContentProvider.kt` (Route: Service / ContentProvider)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`**.
  - Chuẩn bị hàng chờ gồm 10 bài nhạc có ảnh bìa nhúng kích thước lớn (`4000x4000 px`, `10–30 MB` JPEG/PNG mỗi ảnh).
  - Bật **Advanced Diagnostics** trong Settings → Device capabilities.
- **Các bước thực hiện:**
  1. Phát bài đầu tiên trong danh sách ảnh bìa lớn và bấm **Next** liên tiếp qua 10 bài (mỗi bài cách nhau ~1 giây).
  2. Quay lại bài trước đó (`Previous`) để kiểm tra hit cache `recentBitmapCache` (LRU 3 entries) của `CoilBitmapLoader`.
  3. Mở `DebugPerformanceReport` trong Settings → Device capabilities để xem metric `ARTWORK_DECODE` và kích thước bitmap đã decode.
- **Kết quả kỳ vọng:**
  - `CoilBitmapLoader` giới hạn kích thước decode tối đa `MAX_NOTIFICATION_ARTWORK_SIZE_PX = 1024` (`allowHardware(false)`, `CachePolicy.DISABLED`) nên không gây `TransactionTooLargeException` hay OOM khi truyền bitmap qua `MediaSession`/SystemUI IPC.
  - Thời gian decode trung bình `ARTWORK_DECODE <= 250 ms`/ảnh, không gây nghẽn Main thread (`MainThreadStallMonitor` không ghi nhận stall `> 100 ms`).
  - Bấm `Previous` quay lại 1 trong 3 bài gần nhất trả về ngay `Futures.immediateFuture(cached)` không giải mã lại từ đĩa.
  - `SharedArtworkContentProvider` giới hạn `MAX_CONCURRENT_IO_WORKERS = 4`, gộp các yêu cầu trùng `songId` qua `inFlightResolves` và timeout `8000 ms`, không làm nghẽn I/O.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác bấm Next liên tục trên notification/lockscreen hoặc FullPlayer với các bài ảnh bìa 10–30 MB, lưu `TC-AUD-019.mp4`.
  - **Đo đạc / Công cụ:** Xuất `DebugPerformanceReport_TC-AUD-019.json` kiểm tra `ARTWORK_DECODE` và kích thước bitmap (`<= 1024x1024`), kết hợp `TC-AUD-019.perfetto-trace`.

### TC-AUD-020: Bảo mật URI và kiểm soát quyền đọc trên `SharedArtworkContentProvider`
- **Màn hình / Tính năng:** Bảo mật Provider ảnh bìa — `data/provider/SharedArtworkContentProvider.kt`, `data/service/MusicService.kt` (`grantArtworkUriPermissions`), `app/src/main/AndroidManifest.xml` (Route: `content://${applicationId}.artwork`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Ứng dụng có cấu hình `android:exported="false"` và `android:grantUriPermissions="true"` cho `SharedArtworkContentProvider` với authority `${applicationId}.artwork`.
  - Chuẩn bị lệnh ADB `content read` hoặc 1 app/controller ngoài chưa được cấp URI grant.
- **Các bước thực hiện:**
  1. Thử đọc URI hợp lệ `content://com.theveloper.pixelplay.artwork/song/123` từ một tiến trình ngoài chưa được `grantUriPermission` (ví dụ qua `adb shell content read --uri content://com.theveloper.pixelplay.artwork/song/123` dưới shell/app khác không có quyền UID của app).
  2. Thử mở URI với mode ghi `"w"` hoặc `"rw"`, hoặc URI sai định dạng (`.../song/abc`, `.../song/-1`, `.../song/1/extra`, `.../other/1`).
  3. Kiểm tra khi một controller hợp lệ (như Android Auto) kết nối qua `MusicService.onConnect` / `onGetChildren` / `onGetItem`, ảnh bìa `content://com.theveloper.pixelplay.artwork/song/{id}` có tải thành công không.
- **Kết quả kỳ vọng:**
  - Truy cập từ tiến trình chưa có `FLAG_GRANT_READ_URI_PERMISSION` bị chặn bằng `SecurityException("Caller does not hold read URI grant...")`.
  - Mọi mode khác `"r"` hoặc `songId` không hợp lệ (`parseSongId == null`) ném `FileNotFoundException` rõ ràng, không lộ đường dẫn file nội bộ; `insert`/`delete`/`update`/`query` đều trả về `null` hoặc `0`.
  - Controller hợp lệ được `MusicService.grantArtworkUriPermissions` cấp `FLAG_GRANT_READ_URI_PERMISSION` đọc ảnh thành công qua `ParcelFileDescriptor.createReliablePipe()`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay log kiểm tra từ terminal/ADB hoặc trên Android Auto hiển thị đúng ảnh bìa được cấp quyền, lưu `TC-AUD-020.mp4`.
  - **Đo đạc / Công cụ:** Chạy lệnh `adb shell content query/read` và kiểm tra log `SharedArtworkContentProvider` / `MusicService_PixelPlay`.

---

## Nhóm 4: CastBottomSheet & LAN HTTP Streaming

### TC-AUD-021: Quy trình xin quyền (`CastPermissionStep`), cảnh báo bảo mật (`CastSecurityWarningDialog`) và giao diện `CastBottomSheet`
- **Màn hình / Tính năng:** Cast Bottom Sheet (Controls & Devices Tabs) — `presentation/components/CastBottomSheet.kt` (Route: Modal / `PlayerCardOverlaySheet`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Cài đặt mới app hoặc thu hồi quyền `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN`, `NEARBY_WIFI_DEVICES` (Android 13+) / `ACCESS_FINE_LOCATION` (Android <= 11).
  - Bật phát nhạc trên `UnifiedPlayerSheetV2` và nhấn icon Cast/Output để mở `CastBottomSheet`.
- **Các bước thực hiện:**
  1. Ở lần mở đầu tiên khi thiếu quyền, quan sát màn hình `CastPermissionStep`, bấm **Allow access** (`cast_allow_access`) và cấp các quyền hệ thống.
  2. Quan sát tab **Controls** (`CastControlsTabContent`): kiểm tra `ActiveDeviceHero` (hiển thị "This phone" hoặc tên Bluetooth đang kết nối + % pin nếu có + thanh `Slider` âm lượng) và hàng `QuickSettingsRow` (ô Cast & ô Bluetooth).
  3. Bấm vào ô **Cast** trong `QuickSettingsRow`: kiểm tra hộp thoại `CastSecurityWarningDialog` (hiển thị cảnh báo về LAN streaming; nếu Wi-Fi đang tắt thì hiện khối màu lỗi `cast_security_dialog_wifi_off_hint` và nút đổi thành mở cài đặt Wi-Fi).
  4. Xác nhận quét (`cast_security_dialog_confirm`), quan sát sheet tự chuyển sang tab **Devices** (`CastDevicesTabContent`), kiểm tra `LinearWavyProgressIndicator` khi đang quét và danh sách `CastDeviceRow` (cả thiết bị Cast lẫn thiết bị Bluetooth).
  5. Tắt cả Wi-Fi và Bluetooth, kiểm tra trạng thái `EmptyDeviceStateMode.CONNECTIVITY_OFF` với 2 nút tắt mở nhanh Wi-Fi và Bluetooth.
- **Kết quả kỳ vọng:**
  - Thiếu quyền -> hiện `CastPermissionStep`; cấp xong tự gọi `actions.onRefreshDevices()` và chuyển vào `CastSheetContent`.
  - Ô Cast trong `QuickSettingsRow` luôn kích hoạt `CastSecurityWarningDialog` trước khi quét & chuyển sang tab Devices.
  - Ở `EmptyDeviceState`, chuyển tiếp giữa 3 trạng thái `CONNECTIVITY_OFF` / `SCANNING` / `IDLE` dùng `AnimatedContent` mượt mà; bấm nút Wi-Fi / Bluetooth mở đúng `Settings.Panel.ACTION_WIFI` / `ACTION_REQUEST_ENABLE` hoặc `ACTION_BLUETOOTH_SETTINGS`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay trọn luồng cấp quyền -> tab Controls -> `CastSecurityWarningDialog` -> tab Devices -> tắt Wi-Fi/BT kiểm tra empty state, lưu `TC-AUD-021.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `Layout Inspector` trên `CastBottomSheet` (cả chế độ phone `ModalBottomSheet` và tablet `isContainedInCard = true` dùng `PlayerCardOverlayDialog`).

### TC-AUD-022: Truyền phát nhạc sang thiết bị Google Cast qua `MediaFileHttpServerService` và chuyển phát về điện thoại khi ngắt kết nối
- **Màn hình / Tính năng:** Cast Transfer & LAN HTTP Server — `presentation/viewmodel/CastRouteStateHolder.kt`, `presentation/viewmodel/CastTransferStateHolder.kt`, `data/service/http/MediaFileHttpServerService.kt`, `data/service/player/CastPlayer.kt`, `data/service/CastSyncCoordinator.kt` (Route: `CastBottomSheet` / Services)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Điện thoại và 1 thiết bị Google Cast / Chromecast / Google TV ở cùng một mạng Wi-Fi LAN.
  - Đang phát hàng chờ >= 3 bài MP3/FLAC trên điện thoại tại vị trí `~45 giây`.
- **Các bước thực hiện:**
  1. Mở `CastBottomSheet` -> tab **Devices** -> chọn thiết bị Google Cast.
  2. Quan sát trạng thái `CircularWavyProgressIndicator` ("Connecting...") cho đến khi chuyển sang "Connected" trên `ActiveDeviceHero` và `CastDeviceRow` (biểu tượng `RoundedStarShape` xoay nhẹ).
  3. Kiểm tra trên loa/TV Google Cast: tên bài hát, nghệ sĩ, ảnh bìa (qua `/art/{songId}`) và vị trí phát (`~45s`).
  4. Thực hiện Play, Pause, Next, Previous, Seek trên app điện thoại và kiểm tra thanh âm lượng `ActiveDeviceHero` (`onSetRouteVolume`).
  5. Bấm nút **Disconnect** (`cast_disconnect`) trên `ActiveDeviceHero` (hoặc bấm lại dòng thiết bị đang kết nối).
- **Kết quả kỳ vọng:**
  - `CastRouteStateHolder` gọi `primeHttpServerStart()`, `MediaFileHttpServerService` bind được IPv4 LAN cùng subnet với Cast (`selectIpAddress`, cổng mặc định `8080` hoặc fallback nếu bận) và mở notification foreground `ID = 1002`.
  - Nhạc trên điện thoại tạm dừng (`localPlayer.pause()`), `CastPlayer.loadQueue` đẩy queue kèm `auth` token lên Cast; thiết bị Cast phát đúng bài từ khoảng `45s` và hiển thị ảnh bìa từ `/art/{songId}`.
  - `CastSyncCoordinator` đồng bộ tiến độ & `ListeningStatsTracker` từ `RemoteMediaClient` ra Notification và Glance Widgets.
  - Khi bấm Disconnect, `stopServerAndTransferBack()` dừng `MediaFileHttpServerService`, khôi phục queue, vị trí phát, repeat/shuffle và trạng thái đang phát về `dualPlayerEngine.masterPlayer`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay đồng thời điện thoại và TV/màn hình Cast (hoặc thu âm loa Cast) khi Connect -> Next/Seek -> Disconnect trả về điện thoại, lưu `TC-AUD-022.mp4`.
  - **Đo đạc / Công cụ:** Lọc `adb logcat -s CastHttpServer PX_CAST_QLOAD PX_CAST_HTTP PlayerCastTransfer CastPlayer`.

### TC-AUD-023: Kiểm soát bảo mật LAN HTTP Server (`CastSessionSecurity`) chống truy cập trái phép và rò rỉ token
- **Màn hình / Tính năng:** Bảo mật phiên Cast HTTP — `data/service/http/CastSessionSecurity.kt`, `data/service/http/MediaFileHttpServerService.kt` (Route: HTTP `GET/HEAD /song/{songId}`, `/art/{songId}`, `/health`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang có phiên Cast hoạt động (`MediaFileHttpServerService` đang chạy tại `http://<LAN_IP>:<PORT>` với `CastAccessPolicy` đã cấu hình `authToken`, `allowedSongIds`, `allowedClientAddresses`).
  - Có 1 thiết bị thứ 3 (laptop/điện thoại khác) trong cùng mạng Wi-Fi (IP khác với Cast device và khác IP điện thoại).
- **Các bước thực hiện:**
  1. Từ thiết bị thứ 3 trên cùng mạng Wi-Fi, gửi HTTP GET tới `/health`, `/song/<validSongId>` (không kèm `?auth=`), và `/song/<validSongId>?auth=wrongtoken`.
  2. Thử truy cập với `auth` token đúng nhưng `songId` nằm **ngoài** danh sách hàng chờ đang Cast (`allowedSongIds`).
  3. Kiểm tra Logcat trên máy phát (`CastHttpServer`, `PX_CAST_QLOAD`, `PlayerCastTransfer`) xem `authToken` thật có bị in ra log hay không.
- **Kết quả kỳ vọng:**
  - Yêu cầu tới `/health` từ IP ngoài loopback bị từ chối (`ensureLoopbackHealthRequest`).
  - Mọi request thiếu/sai `auth` token, từ IP ngoài `allowedClientAddresses` (`enforceClientAddressAllowlist = true` khi có `castDeviceIpHint`), hoặc hỏi `songId` ngoài queue đều bị HTTP Server từ chối (401/403 Forbidden), không trả dữ liệu nhạc/ảnh.
  - Mọi URL in ra log phải được che bằng `CastSessionSecurity.redactAuthToken` (`auth=<redacted>`), không lộ token 32 ký tự hex.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình `curl` từ laptop gửi request kiểm tra phản hồi HTTP 401/403 và màn hình Logcat đã che token, lưu `TC-AUD-023.mp4`.
  - **Đo đạc / Công cụ:** Lưu output `curl -i` và `adb logcat -d` kiểm tra không tìm thấy chuỗi `authToken` dạng rõ.

### TC-AUD-024: Transcode ALAC / FLAC / AC3 sang AAC ADTS có cache & hỗ trợ HTTP Range Seek khi Cast
- **Màn hình / Tính năng:** Transcode & Bộ đệm LRU khi Cast — `data/service/http/MediaFileHttpServerService.kt` (`respondTranscodedWithCache`, `selectTranscodeCacheEvictions`, `MAX_TRANSCODE_CACHE_ENTRIES = 6`, `MAX_TRANSCODE_CACHE_BYTES = 128 MB`), `data/service/player/CastPlayer.kt` (Route: HTTP `/song/{songId}`)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`** (packageId `com.theveloper.pixelplay`, R8 + Baseline Profile, `isDebuggable = false`).
  - Hàng chờ gồm 8 bài: pha trộn ALAC (`.m4a`), FLAC 24-bit/96kHz (`.flac`), và AC3/EAC3.
  - Kết nối tới một thiết bị Google Cast hỗ trợ nhận AAC ADTS (`audio/aac`).
- **Các bước thực hiện:**
  1. Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước khi kích hoạt Cast transcode/seek.
  2. Bắt đầu Cast bài ALAC hoặc FLAC dài `> 4 phút` và đo thời gian từ lúc chọn thiết bị Cast đến lúc âm thanh phát ra trên thiết bị Cast.
  3. Trên `FullPlayerContent` (đang ở chế độ Remote), kéo thanh tua `WavySliderExpressive` nhảy tới 50% rồi 80% bài hát để kích hoạt HTTP `Range: bytes=...` trên file đang/đã transcode.
  4. Bấm **Next** qua hết 8 bài trong hàng chờ để kích hoạt vượt ngưỡng `MAX_TRANSCODE_CACHE_ENTRIES = 6` (hoặc `128 MB`), sau đó thu `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-AUD-024_gfxinfo.txt`.
- **Kết quả kỳ vọng:**
  - `CastPlayer.loadQueue` nhận diện chính xác ALAC/FLAC/AC3 (`forcedMime = "audio/aac"`), chạy probe trong sliding window `(safeStartIndex - 2)..(safeStartIndex + 8)` trên `Dispatchers.IO` không làm đơ UI (`frame time <= 16.6 ms`).
  - `MediaFileHttpServerService` vừa transcode vừa stream (`copyGrowingFileToStream`), đồng thời cho phép seek bằng HTTP `Range` khi file đệm xong; thời gian bắt đầu phát bài đầu tiên trên Cast `<= 4000 ms` (không chạm `queueLoadTimeoutMs = 25_000L`).
  - Khi vượt 6 bài hoặc 128 MB, `selectTranscodeCacheEvictions` dọn các file tạm cũ nhất có `activeConsumers == 0`, không gây tràn bộ nhớ cache và không xóa nhầm bài đang có consumer đọc.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác Cast bài FLAC/ALAC -> tua qua lại -> bấm Next liên tục qua 8 bài, lưu `TC-AUD-024.mp4`.
  - **Đo đạc / Công cụ:** Chạy `adb shell dumpsys gfxinfo com.theveloper.pixelplay reset` trước khi bắt đầu Cast/seek, theo dõi `adb logcat -s CastHttpServer PX_CAST_HTTP PX_CAST_QLOAD` và thu `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats > TC-AUD-024_gfxinfo.txt`.

### TC-AUD-025: Hành vi Cast Autoplay (`autoPlay = wasPlaying`) và đối chiếu cài đặt `disableCastAutoplay`
- **Màn hình / Tính năng:** Cast Autoplay khi kết nối & ngắt kết nối — `presentation/viewmodel/CastTransferStateHolder.kt` (`transferPlayback`, `stopServerAndTransferBack`), `data/service/player/CastPlayer.kt`, `presentation/screens/SettingsCategoryScreen.kt` (Route: `SettingsCategory.PLAYBACK` / `CastBottomSheet`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Có thiết bị Google Cast sẵn sàng trong LAN.
  - Chuẩn bị 2 trạng thái cục bộ: (1) Nhạc đang **Paused** và (2) Nhạc đang **Playing**.
- **Các bước thực hiện:**
  1. Để trình phát cục bộ ở trạng thái **Paused**, kết nối tới thiết bị Cast. Kiểm tra xem thiết bị Cast có tự động phát hay giữ trạng thái Paused (`if (!autoPlay) client.pause()`).
  2. Vào **Settings → Playback → Cast**, bật tùy chọn tắt **Auto-play on cast connect/disconnect** (`disableCastAutoplay = true`).
  3. Phát nhạc cục bộ (**Playing**), rồi kết nối sang thiết bị Cast.
  4. Khi đang phát trên Cast, bấm **Disconnect** để chuyển lại về điện thoại.
- **Kết quả kỳ vọng:**
  - Ở bước 1: `wasPlaying == false` -> `CastPlayer.loadQueue(..., autoPlay = false)` gọi `client.pause()` sau `queueLoad`, thiết bị Cast nạp sẵn hàng chờ ở trạng thái Paused (không tự phát ngoài ý muốn).
  - Ở bước 3 & 4 *(Lưu ý kiểm tra đối chiếu mã nguồn)*: Hiện tại trong codebase, `CastTransferStateHolder.transferPlayback` truyền cứng `autoPlay = wasPlaying` (`localPlayer.isPlaying || localPlayer.playWhenReady`) và `stopServerAndTransferBack` dùng `if (wasPlaying) localPlayer.play()`, **chưa** đọc `userPreferencesRepository.disableCastAutoplayFlow`. Tester phải ghi nhận rõ trong báo cáo R2 xem thực tế khi `disableCastAutoplay = true` mà đang phát nhạc thì Cast/Local có tự phát tiếp theo `wasPlaying` hay không (nếu vẫn tự phát -> ghi nhận bug sai lệch giữa UI Settings `disableCastAutoplay` và `CastTransferStateHolder`).
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay rõ thao tác chuyển toggle `disableCastAutoplay` trong Settings rồi thực hiện Connect/Disconnect Cast trong cả 2 trạng thái Playing & Paused, lưu `TC-AUD-025.mp4`.
  - **Đo đạc / Công cụ:** Theo dõi `adb logcat -s PX_CAST_QLOAD PlayerCastTransfer` để kiểm tra giá trị `autoPlay=...` thực tế gửi đi.

### TC-AUD-026: Phục hồi tự động khi Cast bị kẹt Buffering (`6s / 14s / 28s`) hoặc mất kết nối Wi-Fi / Suspended Session (`12s`)
- **Màn hình / Tính năng:** Watchdog & Phục hồi lỗi phiên Cast — `presentation/viewmodel/CastTransferStateHolder.kt` (`updateRemoteBufferingWatchdog`, `scheduleSessionSuspendedRecovery`, `scheduleCastErrorRecoveryIfNeeded`) (Route: Service / `CastTransferStateHolder`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đang Cast nhạc sang thiết bị Google Cast.
- **Các bước thực hiện:**
  1. **Kịch bản lỗi item (`IDLE_REASON_ERROR`) hoặc kẹt Buffering:** Khi đang Cast, ngắt mạng tạm thời trên thiết bị Cast hoặc ép stream gặp lỗi / kẹt `PLAYER_STATE_BUFFERING` quá 6s -> 14s -> 28s.
  2. **Kịch bản mất Wi-Fi trên điện thoại:** Tắt Wi-Fi trên điện thoại trong lúc đang Cast để kích hoạt `onSessionSuspended` / `onSessionEnded`. Đợi quá `12 giây` (`scheduleSessionSuspendedRecovery`).
  3. Quan sát UI `FullPlayerContent`, `CastBottomSheet` và thông báo toast lỗi.
- **Kết quả kỳ vọng:**
  - Khi kẹt buffering: tại `6s` (`remoteBufferingSoftRecoveryMs`) thử gửi `requestStatus()` + `castPlayer.play()`; tại `14s` (`remoteBufferingReloadMs`) thử reload queue từ vị trí cuối; tại `28s` (`remoteBufferingTransferBackMs`) hoặc khi gặp `IDLE_REASON_ERROR` phát toast `"Cast lost the stream. Resuming on this device."` / `"Cast stayed stuck loading. Resuming on this device."` và tự kết thúc phiên Cast để trả playback về điện thoại.
  - Khi suspended quá `12s` không có `remoteMediaClient` hoặc rớt Wi-Fi, app thoát khỏi trạng thái `"Connecting..."` (`isCastConnecting = false`), dừng `MediaFileHttpServerService` và không bị treo vòng xoay tải vô hạn.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình `CastBottomSheet` và `FullPlayerContent` từ lúc tắt Wi-Fi/mất mạng đến lúc app hiện toast và trả playback về máy, lưu `TC-AUD-026.mp4`.
  - **Đo đạc / Công cụ:** Theo dõi `adb logcat -s PX_CAST_BUFFERING PX_CAST_RECOVERY PX_CAST_ITEM_ERROR PlayerCastTransfer`.

---

## Nhóm 5: Android Auto (`AutoMediaBrowseTree`)

### TC-AUD-027: Duyệt đầy đủ 6 nhánh cây thư mục Android Auto và phát hàng chờ theo ngữ cảnh (`Context Queue`)
- **Màn hình / Tính năng:** Cây duyệt nội dung Android Auto — `data/service/auto/AutoMediaBrowseTree.kt`, `data/service/MusicService.kt` (`onGetLibraryRoot`, `onGetChildren`, `onSetMediaItems`, `resolveContextQueueForRequestedItem`) (Route: `MediaLibraryService` / Android Auto)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Kết nối thiết bị với đầu xe Android Auto hoặc **Desktop Head Unit (DHU)** (bật Developer Mode trên Android Auto app).
  - Thư viện có lịch sử nghe (`engagementDao`), bài hát yêu thích (`FAVORITES`), playlist (`PLAYLISTS`), album (`ALBUMS`), nghệ sĩ (`ARTISTS`) và danh sách tất cả bài hát (`SONGS`).
- **Các bước thực hiện:**
  1. Mở PixelPlayer trên màn hình Android Auto / DHU. Kiểm tra nhánh gốc `ROOT` hiển thị đủ 6 mục: `Recently Played` (`RECENT`), `Favorites` (`FAVORITES`), `Playlists` (`PLAYLISTS`), `Albums` (`ALBUMS`), `Artists` (`ARTISTS`), `All Songs` (`SONGS`).
  2. Đi vào **Albums** -> chọn 1 Album có >= 4 bài (`ALBUM_<id>`) -> bấm phát bài thứ 2.
  3. Kiểm tra danh sách hàng chờ (Queue) đang phát trên màn hình Android Auto và bấm Next.
  4. Lặp lại thao tác vào **Favorites** hoặc **Playlists** (`PLAYLIST_<id>`) và phát 1 bài bất kỳ.
- **Kết quả kỳ vọng:**
  - Tất cả 6 nhánh tải đúng dữ liệu, hiển thị đúng tiêu đề, phụ đề nghệ sĩ và ảnh bìa (`MediaItemBuilder.externalControllerArtworkUri` qua `SharedArtworkContentProvider`).
  - Khi phát bài thứ 2 trong Album, `MusicService.onSetMediaItems` gọi `resolveContextQueueForRequestedItem` xây dựng hàng chờ gồm đầy đủ các bài của Album đó và bắt đầu đúng tại `startIndex = 1` (bài thứ 2); bấm Next chuyển đúng sang bài thứ 3 của Album.
  - Tương tự cho `RECENT`, `FAVORITES`, `PLAYLIST_<id>`, `ARTIST_<id>`, `SONGS`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình Android Auto / DHU khi duyệt đủ 6 mục, mở Album chọn bài giữa và kiểm tra Queue + ảnh bìa, lưu `TC-AUD-027.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s MusicService_PixelPlay` các callback `onGetLibraryRoot`, `onGetChildren`, `onSetMediaItems` và `SharedArtworkContentProvider`.

### TC-AUD-028: Tìm kiếm bằng giọng nói/văn bản trên Android Auto (`onSearch` / `onGetSearchResult`) và phân trang thư viện lớn
- **Màn hình / Tính năng:** Tìm kiếm & Phân trang trên Android Auto — `data/service/auto/AutoMediaBrowseTree.kt` (`search`, `getChildren`), `data/service/MusicService.kt` (`onSearch`, `onGetSearchResult`) (Route: `MediaLibraryService` / Android Auto)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`**, kết nối Android Auto / DHU.
  - Thư viện có `>= 5.000 bài hát`, `>= 500 album`.
  - Bật **Advanced Diagnostics** trong Settings → Device capabilities.
- **Các bước thực hiện:**
  1. Trên Android Auto / DHU, mở nhánh **All Songs** (`SONGS`) và cuộn nhanh qua nhiều trang dữ liệu (kiểm tra cơ chế `page` / `pageSize` trên `getSongsPage`).
  2. Kích hoạt tìm kiếm bằng bàn phím hoặc Google Assistant ("Play <tên bài/nghệ sĩ> on PixelPlayer") trên Android Auto với từ khóa khớp cả bài hát, album và nghệ sĩ.
  3. Chọn phát một kết quả bài hát hoặc mở một kết quả album/nghệ sĩ từ danh sách tìm kiếm.
- **Kết quả kỳ vọng:**
  - `AutoMediaBrowseTree.getChildren` phân trang `SONGS`, `ALBUMS`, `ARTISTS`, `FAVORITES` từ Room hiệu quả; `MEDIASESSION_ITEM_BUILD` không làm treo quá trình phản hồi `onGetChildren` (`< 500 ms`/trang), màn hình DHU không báo timeout tải danh sách.
  - `onSearch` trả `LibraryResult.ofVoid()` và `onGetSearchResult` trả tối đa `MAX_SEARCH_RESULTS = 30` kết quả kết hợp cả bài hát (playable), album (browsable) và nghệ sĩ (browsable), kèm cấp quyền ảnh bìa đầy đủ.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình DHU lúc cuộn danh sách 5.000 bài và thực hiện tìm kiếm giọng nói/chữ, lưu `TC-AUD-028.mp4`.
  - **Đo đạc / Công cụ:** Xuất `DebugPerformanceReport_TC-AUD-028.json` kiểm tra metric `MEDIASESSION_ITEM_BUILD` và log `adb logcat -s MusicService_PixelPlay`.

### TC-AUD-029: Từ chối controller hệ thống Wear OS kết nối nhầm vào `MediaLibrarySession` (`shouldRejectWearController`)
- **Màn hình / Tính năng:** Lọc Controller kết nối tới `MediaLibrarySession` — `data/service/MusicService.kt` (`onConnect`, `shouldRejectWearController`, `BLOCKED_WEAR_CONTROLLER_PREFIXES`) (Route: Service / `MediaLibrarySession`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Ghép đôi điện thoại với 1 đồng hồ Wear OS có cài đặt ứng dụng PixelPlayer Watch (hoặc dịch vụ Wear companion của Google/Samsung trên điện thoại).
- **Các bước thực hiện:**
  1. Phát nhạc trên điện thoại và để dịch vụ đồng bộ Media của hệ thống Wear OS (`com.google.android.wearable`, `com.google.android.apps.wear.companion`, `com.samsung.android.app.watchmanager`,...) cố kết nối `MediaController` vào `MusicService`.
  2. Song song đó, mở ứng dụng PixelPlayer trên đồng hồ Wear OS (giao tiếp qua `WearStatePublisher` / `WearCommandReceiver`) và mở `MainActivity` trên điện thoại + Android Auto.
- **Kết quả kỳ vọng:**
  - `shouldRejectWearController` trả `true` và từ chối (`MediaSession.ConnectionResult.reject()`) các package thuộc `BLOCKED_WEAR_CONTROLLER_PREFIXES` hoặc có `WEAR_HINT_KEY_MARKERS` trong `connectionHints`, tránh hiện trình điều khiển media chung bị trùng trên đồng hồ.
  - Ngược lại, controller nội bộ (`com.theveloper.pixelplay*`) và Android Auto (`com.google.android.projection.gearhead*`) vẫn kết nối bình thường và được ghi nhận trên `PerformanceMetrics.recordControllerConnected`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình đồng hồ Wear OS cho thấy giao diện điều khiển chuyên dụng của PixelPlayer hoạt động mà không bị đè bởi notification media hệ thống, lưu `TC-AUD-029.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s MusicService_PixelPlay` tìm dòng `"Rejecting Wear system controller connection from package=..."`.

---

## Nhóm 6: Glance Widgets & Quick Settings Tiles

### TC-AUD-030: Hiển thị và điều khiển phát nhạc trên `BarWidget4x1`, `ControlWidget4x2` và `GridWidget2x2`
- **Màn hình / Tính năng:** Glance Widgets chuyên biệt — `ui/glancewidget/BarWidget4x1.kt`, `ui/glancewidget/ControlWidget4x2.kt`, `ui/glancewidget/GridWidget2x2.kt`, `ui/glancewidget/PlayerControlActionCallback.kt` (Route: AppWidget / Glance)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Đã thêm cả 3 widget (`BarWidget4x1`, `ControlWidget4x2`, `GridWidget2x2`) ra màn hình chính (Launcher).
  - Hàng chờ đang có >= 3 bài nhạc có ảnh bìa và bảng màu theme hợp lệ.
- **Các bước thực hiện:**
  1. Phát nhạc trong app và quay về màn hình chính. Kiểm tra hiển thị Title, Artist, Album Art và màu động (`WidgetThemeColors`) ở cả chế độ Light/Dark của hệ thống trên cả 3 widget.
  2. Trên `BarWidget4x1`: bấm **Play/Pause**, **Next**, **Previous**, rồi bấm vào vùng nền/ảnh bìa để mở `MainActivity`.
  3. Trên `ControlWidget4x2`: bấm nút **Shuffle** (`PlayerActions.SHUFFLE`) và **Repeat** (`PlayerActions.REPEAT` — xoay vòng `OFF -> ONE -> ALL -> OFF`), xác nhận màu nền nút Shuffle/Repeat đổi tương phản rõ khi bật và icon Repeat đổi sang `rounded_repeat_one_24` ở `REPEAT_MODE_ONE`.
  4. Trên `GridWidget2x2`: bấm **Play/Pause**, **Previous**, **Next** ở 3 góc ô vuông.
- **Kết quả kỳ vọng:**
  - Cả 3 widget hiển thị đúng tên bài, nghệ sĩ, ảnh bìa bo góc, nút Play/Pause đổi bo góc động giữa Paused (`20.dp`) và Playing (`16.dp`) trên 4x1 và 4x2.
  - Mọi nút đều gửi `PlayerControlActionCallback` -> `MusicService.onStartCommand` đúng action (`PLAY_PAUSE`, `NEXT`, `PREVIOUS`, `SHUFFLE`, `REPEAT`), phản hồi đổi trạng thái bài hát/nút bấm trên tất cả các widget đồng thời.
  - Bấm vào vùng nền widget mở đúng `MainActivity`.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình chính đặt cả 3 widget, bấm lần lượt các nút trên từng widget và đổi Dark/Light theme, lưu `TC-AUD-030.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s PlayerControlCallback MusicService_PixelPlay` xác nhận nhận đủ action và `WidgetUpdateManager` cập nhật đủ các receiver.

### TC-AUD-031: Widget đáp ứng kích thước `PixelPlayGlanceWidget` từ `1x1` đến `ExtraLarge` (nút Favorite & 4 ô Next Up Queue)
- **Màn hình / Tính năng:** Responsive Glance Widget — `ui/glancewidget/PixelPlayGlanceWidget.kt`, `ui/glancewidget/PlayerControlActionCallback.kt` (Route: AppWidget / Glance)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đã thêm `PixelPlayGlanceWidget` ra màn hình chính (trên Launcher hỗ trợ kéo giãn kích thước widget tự do).
  - Hàng chờ đang có >= 6 bài hát tiếp theo.
- **Các bước thực hiện:**
  1. Kéo co widget xuống kích thước nhỏ nhất (`< 120dp` ngang/cao -> `OneByOneWidgetLayout`) và kích thước dẹt (`VeryThinWidgetLayout` / `ThinWidgetLayout`) rồi kích thước cột dọc (`GabeWidgetLayout`).
  2. Kéo giãn widget lên kích thước `LargeWidgetLayout` (`>= 300x180 dp` hoặc `< 300x220 dp`): kiểm tra nút **Favorite** (trái tim) và bấm bật/tắt yêu thích.
  3. Kéo giãn tối đa lên `ExtraLargeWidgetLayout` (`>= 300x220 dp`): kiểm tra hàng 4 ảnh bìa tiếp theo ở phía dưới (`queue.take(4)` hoặc `EndOfQueuePlaceholder` nếu cuối hàng chờ).
  4. Bấm trực tiếp vào ảnh bìa thứ 2 trong hàng 4 bài "Next Up" (`PlayerActions.PLAY_FROM_QUEUE` kèm `songIdKey`).
- **Kết quả kỳ vọng:**
  - `PixelPlayGlanceWidget` chuyển đổi layout sạch sẽ theo `LocalSize.current` tại mọi ngưỡng kích thước, không bị cắt mất nút Play/Pause hoặc tràn chữ.
  - Ở `LargeWidgetLayout`, bấm tim gọi `PlayerActions.FAVORITE`, cập nhật icon `round_favorite_24` <-> `rounded_favorite_24` và ghi vào Room DB.
  - Ở `ExtraLargeWidgetLayout`, bấm vào ảnh bìa trong hàng queue gọi `PlayerActions.PLAY_FROM_QUEUE` (`song_id`), chuyển trình phát nhảy thẳng tới bài hát đó và cập nhật lại hàng 4 bài kế tiếp.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác resize `PixelPlayGlanceWidget` qua các kích thước nhỏ/trung/lớn/rất lớn, bấm Favorite và bấm chọn bài từ 4 ô queue, lưu `TC-AUD-031.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s PixelPlayGlanceWidget PlayerControlCallback`.

### TC-AUD-032: Hiệu năng debounce & pre-decode ảnh bìa của `WidgetUpdateManager` và `WidgetArtworkDecoder` khi bấm Next liên tiếp
- **Màn hình / Tính năng:** Hiệu năng cập nhật hàng loạt Widget — `data/service/WidgetUpdateManager.kt`, `ui/glancewidget/WidgetArtworkDecoder.kt` (`warmWidgetAlbumArtCache`, `PerformanceMetrics.Timings.WIDGET_UPDATE`) (Route: Service / Glance)
- **Loại:** `PERF`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Build **`benchmark` hoặc `release`**.
  - Đã gắn cả 4 loại widget (`PixelPlayGlanceWidget`, `BarWidget4x1`, `ControlWidget4x2`, `GridWidget2x2`) ra màn hình chính; thư viện dùng các bài có ảnh bìa > 2 MB.
  - Bật **Advanced Diagnostics** trong Settings → Device capabilities.
- **Các bước thực hiện:**
  1. Phát nhạc và mở nhanh thông báo hoặc màn hình chính có widget, bấm **Next** liên tiếp 10 lần thật nhanh trong 3 giây.
  2. Dừng lại 1 giây để `WidgetUpdateManager` xả bản cập nhật cuối (`FORCED_DEBOUNCE_MS = 250L` / `NORMAL_DEBOUNCE_MS = 300L`), sau đó kiểm tra trạng thái cuối cùng trên cả 4 widget.
  3. Mở Settings → Device capabilities và xuất `DebugPerformanceReport` để kiểm tra chỉ số `WIDGET_UPDATE`.
- **Kết quả kỳ vọng:**
  - `WidgetUpdateManager.requestFullUpdate` hủy `debouncedUpdateJob` cũ để gộp các lần skip liên tiếp, không gây bão IPC `AppWidgetManager.updateAppWidget` hay giật Launcher.
  - `WidgetArtworkDecoder.warmWidgetAlbumArtCache` pre-decode bitmap theo đúng kích thước target trên `Dispatchers.IO` (`inSampleSize` hợp lý) và `ArtworkTransportSanitizer.WIDGET_CONFIG` giới hạn kích thước byte truyền qua DataStore/Glance, không làm vọt RAM.
  - Thời gian mỗi lần `updateGlanceWidgets` (`WIDGET_UPDATE`) `<= 250 ms` trên cả 4 widget; kết thúc skip, cả 4 widget khớp 100% với bài hát hiện tại.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác bấm Next liên tiếp trên `BarWidget4x1` / Notification và quan sát tốc độ cập nhật ảnh bìa + tiêu đề trên màn hình chính, lưu `TC-AUD-032.mp4`.
  - **Đo đạc / Công cụ:** Xuất `DebugPerformanceReport_TC-AUD-032.json` kiểm tra `WIDGET_UPDATE` (P95 `<= 250 ms`) và `TC-AUD-032.perfetto-trace`.

### TC-AUD-033: Bấm điều khiển trên Glance Widget khi app đã tắt hoàn toàn (Cold Start & Android 12+ Background FGS Restriction)
- **Màn hình / Tính năng:** Khởi chạy phát nhạc từ Widget khi app đang tắt — `ui/glancewidget/PlayerControlActionCallback.kt`, `data/service/MusicService.kt` (`ColdStartActionBuffer`, `EXTRA_FORCE_FOREGROUND_ON_START`), `ui/glancewidget/WidgetUpdateReceiver.kt` (Route: AppWidget / `MusicService`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P0`
- **Điều kiện tiên quyết:**
  - Thiết bị chạy Android 12+ (API 31+) để kiểm tra đầy đủ ràng buộc `ForegroundServiceStartNotAllowedException`.
  - Trước đó đã có `PlaybackQueueSnapshot` hợp lệ và đã đặt `BarWidget4x1` + `PixelPlayGlanceWidget` (`ExtraLarge`) ra màn hình chính.
  - Vuốt đóng app hoàn toàn khỏi Recents và đợi 5 giây để tiến trình app dừng / ở nền.
- **Các bước thực hiện:**
  1. Từ màn hình chính (khi app chưa chạy), bấm nút **Play/Pause** trên `BarWidget4x1`.
  2. Chờ 2 giây, kiểm tra nhạc có phát và nút Play đổi thành Pause không.
  3. Lặp lại trạng thái app đã tắt hoàn toàn, lần này bấm nút **Next** hoặc bấm thẳng vào một bài trong 4 ô "Next Up" (`PLAY_FROM_QUEUE`) trên `PixelPlayGlanceWidget`.
- **Kết quả kỳ vọng:**
  - `PlayerControlActionCallback` bắt `IllegalStateException` từ `startService` khi ở nền và tự động gắn `EXTRA_FORCE_FOREGROUND_ON_START = true` gọi `context.startForegroundService(serviceIntent)`.
  - `MusicService` thăng cấp foreground trong `onCreate()`/`onStartCommand()`, xếp lệnh vào `ColdStartActionBuffer` trong lúc chờ `restorePlaybackQueueSnapshotIfNeeded()` khôi phục queue từ DataStore, sau đó `replayBufferedColdStartActions` thực thi đúng `PlayOrToggle` / `Next` / `PlayFromQueue` — nhạc phát ra tiếng và widget đổi trạng thái đúng, không crash.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay từ bước vuốt tắt app -> bấm Play trên Widget -> nhạc phát và notification hiện lên, lặp lại với `PLAY_FROM_QUEUE`, lưu `TC-AUD-033.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s PlayerControlCallback MusicService_PixelPlay` xác nhận không có crash FGS.

### TC-AUD-034: Giải phóng bộ nhớ Cache ảnh bìa Widget khi nhận `onTrimMemory` và phục hồi bình thường
- **Màn hình / Tính năng:** Giải phóng bộ nhớ Widget khi thiếu RAM — `data/service/MusicService.kt` (`onTrimMemory`), `data/service/WidgetUpdateManager.kt` (`clearCachedState`) (Route: Service / Memory Trim)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Điều kiện tiên quyết:**
  - Có ít nhất 1 widget trên màn hình chính; app đang phát nhạc bình thường (đã có `cachedWidgetArtBytes` và `lastWidgetPlayerInfo`).
- **Các bước thực hiện:**
  1. Gửi tín hiệu thiếu bộ nhớ mức `TRIM_MEMORY_RUNNING_LOW` (10) hoặc `TRIM_MEMORY_BACKGROUND` (40) tới tiến trình app (qua `adb shell am send-trim-memory com.theveloper.pixelplay RUNNING_LOW`).
  2. Kiểm tra Logcat xác nhận `MusicService` giải phóng `cachedWidgetArtBytes` và `widgetUpdateManager.clearCachedState()`.
  3. Bấm **Next** trên notification hoặc player để chuyển sang bài hát kế tiếp, rồi kiểm tra widget trên màn hình chính.
- **Kết quả kỳ vọng:**
  - `onTrimMemory(level >= 10)` chạy `invalidateCachedWidgetArtwork()` và `widgetUpdateManager.clearCachedState()` mà không làm crash tiến trình hoặc mất dữ liệu đang phát.
  - Ở lần chuyển bài tiếp theo, `buildPlayerInfo()` dựng lại `PlayerInfo` và ảnh bìa widget đầy đủ, không bị đen hoặc mất ảnh bìa vĩnh viễn.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay màn hình chính sau khi gửi trim memory và chuyển bài kiểm tra ảnh bìa widget tải lại bình thường, lưu `TC-AUD-034.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s MusicService_PixelPlay` dòng `"onTrimMemory(level=...): releasing widget bitmap caches"`.

### TC-AUD-035: Quick Settings Tile "Shuffle All" (`ShuffleAllTileService`) phát ngẫu nhiên toàn bộ thư viện
- **Màn hình / Tính năng:** Quick Settings Tile Phát Ngẫu Nhiên — `data/service/tile/ShuffleAllTileService.kt`, `data/service/tile/TileServiceCompat.kt`, `app/src/main/AndroidManifest.xml` (Route: Quick Settings Tile / `MainActivityIntentContract.ACTION_SHUFFLE_ALL`)
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Thư viện có ít nhất 10 bài hát.
  - Thêm tile **Shuffle All** (`tile_shuffle_all`) của PixelPlayer vào bảng Cài đặt nhanh (Quick Settings) của hệ thống.
- **Các bước thực hiện:**
  1. Kéo bảng Quick Settings xuống khi app đang mở hoặc đang tắt hoàn toàn, kiểm tra nhãn, icon (`ic_shortcut_shuffle`) và trạng thái của tile (`Tile.STATE_INACTIVE`).
  2. Bấm vào tile **Shuffle All**.
  3. Quan sát bảng Quick Settings tự thu gọn, `MainActivity` mở lên và trạng thái hàng chờ / chế độ Shuffle.
- **Kết quả kỳ vọng:**
  - `ShuffleAllTileService.onClick` gửi `Intent` với `action = MainActivityIntentContract.ACTION_SHUFFLE_ALL` qua `startActivityAndCollapseCompat` (dùng `PendingIntent` trên Android 14+ / `Intent` trên Android 11–13).
  - Bảng Quick Settings đóng gọn, `MainActivity` kích hoạt `PlayerViewModel.shuffleAllSongs()`, bật chế độ Shuffle và phát ngẫu nhiên một bài từ toàn bộ thư viện.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay từ thao tác kéo Quick Settings -> bấm tile Shuffle All -> app mở và phát bài ngẫu nhiên, lưu `TC-AUD-035.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat -s ActivityTaskManager` xác nhận `ACTION_SHUFFLE_ALL` được giao cho `MainActivity`.

### TC-AUD-036: Quick Settings Tile "Last Playlist" (`LastPlaylistTileService`) mở playlist gần nhất và tự khóa khi playlist không còn tồn tại
- **Màn hình / Tính năng:** Quick Settings Tile Playlist Gần Nhất — `data/service/tile/LastPlaylistTileService.kt`, `data/service/tile/TileServiceCompat.kt` (Route: Quick Settings Tile / `MainActivityIntentContract.ACTION_OPEN_PLAYLIST`)
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Điều kiện tiên quyết:**
  - Đã thêm tile **Last Playlist** (`tile_last_playlist`) vào bảng Quick Settings.
  - Chuẩn bị 2 trạng thái: (A) Vừa phát 1 Playlist người dùng hoặc Folder Playlist (`folder_playlist:...`); (B) Sau đó xóa playlist đó (hoặc xóa toàn bộ bài trong thư mục đó) rồi kiểm tra lại tile.
- **Các bước thực hiện:**
  1. Ở trạng thái (A), kéo bảng Quick Settings xuống xem trạng thái `LastPlaylistTileService`, sau đó bấm vào tile.
  2. Quay lại app, xóa chính playlist vừa lưu làm `lastPlaylistId`, rồi tắt app.
  3. Kéo bảng Quick Settings xuống lại (kích hoạt `onStartListening()`) và kiểm tra trạng thái tile; nếu hệ thống vẫn cho bấm (hoặc trường hợp playlist bị xóa giữa lúc panel đang mở), bấm vào tile.
- **Kết quả kỳ vọng:**
  - Ở bước 1: `onStartListening` đọc DataStore bất đồng bộ trên `Dispatchers.IO` (không block binder thread gây ANR), đặt `Tile.STATE_INACTIVE`; khi bấm gửi `ACTION_OPEN_PLAYLIST` kèm `EXTRA_PLAYLIST_ID` mở đúng playlist/folder playlist trong `MainActivity`.
  - Ở bước 3: `resolveLaunchablePlaylistId()` phát hiện playlist không còn tồn tại -> gọi `prefsRepo.clearLastPlaylist()`, đặt `qsTile.state = Tile.STATE_UNAVAILABLE`; nếu người dùng vẫn kịp bấm trước khi refresh, hiển thị `Toast` `R.string.tile_last_playlist_unavailable` và không mở màn hình lỗi/rỗng.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay thao tác bấm Last Playlist khi hợp lệ -> xóa playlist -> kéo Quick Settings kiểm tra tile chuyển sang trạng thái mờ (`STATE_UNAVAILABLE`) hoặc hiện Toast, lưu `TC-AUD-036.mp4`.
  - **Đo đạc / Công cụ:** Kiểm tra `adb logcat` không có ANR trên `LastPlaylistTileService` và xác nhận `lastPlaylistIdFlow` đã được xóa sạch.
