# PixelPlayer: báo cáo R3 (đợt máy tính bảng)

Đo trên Galaxy Tab S10 Ultra (Android 17), bản `benchmark` 0.7.5-beta tại commit `6f38ab7`, thư viện hơn 5.300 bài. Phần P0 đo ở 60 Hz khi máy đang bật Tiết kiệm pin (mốc P95 16,6 ms); phần lớn P1 và P2 đo ở 120 Hz (mốc 8,3 ms), nên không so trực tiếp số đo giữa hai phần. Kết quả từng test case: [`R2-results.csv`](./R2-results.csv). Video, ảnh và số đo nằm trong thư mục `evidence/` trên máy tính này và không đưa lên git.

## 1. Kết luận

**Chưa nên phát hành bản hiện tại.** Đã duyệt đủ 229 test case trên máy tính bảng: 125 case đạt (40 case trong đó còn thiếu điều kiện), 80 case không đạt (24 case chỉ là "tạm") và 24 case chưa chạy được vì thiếu thiết bị, tài khoản hoặc sự đồng ý.

- **4 lỗi P0 cần sửa trước.** Nặng nhất là B38: khôi phục bản sao lưu làm mất danh sách phát thông minh. Cả 4 đã có bản sửa, thử trên máy đạt.
- **5 lỗi P1 mới từ đợt P1:** B73 (đang trộn bài, bấm "Phát ngay" thì bài cũ vẫn phát), B79 (Back rời Thư viện thay vì lùi thư mục), B100 (lời .ttml không bao giờ đọc được), B106 (ReplayGain mất tác dụng sau khoảng 1,2 giây khi Crossfade tắt) và B110 (app đã tắt thì nút trên tai nghe không phát được nhạc). Cả 5 đã có bản sửa, thử đạt trên máy tính bảng (Android 17) và máy ảo Android 16. B110 mới thử bằng phím giả lập.
- **App không tự văng lần nào** trong toàn bộ đợt chạy. Phần lớn màn hình gần như không giật. Ngoài lỗi khựng khi đổi bài với hàng đợi lớn (B51, đã có bản sửa), hai chỗ giật rõ là Equalizer chế độ HYBRID (B113) và kéo đổi độ rộng khung Cài đặt khi thẻ phát nhạc đang mở (B119).
- **Ở 120 Hz, nhiều màn hình vượt mốc P95 8,3 ms** dù hầu như không có khung nào trễ hạn. Các case này được ghi là "Fail (tạm)".
- **29 bản sửa đã viết.** Cả 29 đã thử trên máy tính bảng: 23 bản đạt trọn, 6 bản đạt phần chính nhưng còn phần chưa thử trên máy này (B13, B51, B52, B67, B106, B110). Kiểm tra quy chuẩn không báo lỗi; 565/565 unit test đạt khi áp cả 29 bản, gồm 2 test mới. Các bản sửa chưa nằm trong mã nguồn của dự án.
- **Còn thiếu:** điện thoại thật, máy 4 GB RAM, máy gập, đồng hồ Wear OS, loa hoặc TV có Cast, Android Auto, tai nghe thật, tài khoản Google, khóa AI, mô hình .gguf thật và bản release đã ký.

## 2. Kết quả

| Ưu tiên | Pass | Pass (tạm) | Fail | Fail (tạm) | Blocked | Chưa chạy | Tổng |
| :-: | :-: | :-: | :-: | :-: | :-: | :-: | :-: |
| P0 | 41 | 19 | 26 | 5 | 9 | 0 | 100 |
| P1 | 37 | 19 | 28 | 14 | 14 | 0 | 112 |
| P2 | 7 | 2 | 2 | 5 | 1 | 0 | 17 |
| **Tổng** | **85** | **40** | **56** | **24** | **24** | **0** | **229** |

- **Pass (tạm)**: phần đã chạy đều đúng, còn điều kiện chưa có (máy 4 GB RAM, thiết bị khác). Cột "Ghi chú" trong CSV nói rõ.
- **Fail (tạm)**: thường là P95 cao hơn mốc nhưng gần như không khung nào trễ hạn; một số ít là đo bằng cách giả lập. Cột "Ghi chú" nói rõ.
- **Blocked**: thiếu phần cứng, tài khoản hoặc sự đồng ý của bạn.

### Case chưa chạy được

| Test case | Mức | Lý do |
| :-- | :-: | :-- |
| TC-NAV-003 | P0 | Không tạo được điều kiện: việc quét bắt đầu ngay khi có quyền nhạc và ghi dần vào DB. Thử 3 lần, lần nhanh nhất lướt hết onboarding trong ~8 giây (5.343 bài) mà Trang chủ đã có bài nên lớp phủ không hiện. App dùng được ngay, không khựng. Nên viết lại case theo luồng hiện tại. |
| TC-AUD-022 | P0 | Không có thiết bị Cast (Chromecast/loa Google) trong mạng. |
| TC-AUD-027 | P0 | Không có xe hoặc bộ giả lập Android Auto. |
| TC-SET-018 | P0 | Cần API key AI do bạn tự nhập. |
| TC-SET-019 | P0 | AICore báo đúng "Không hỗ trợ" trên máy này. Phần tải/tạm dừng/tiếp tục mô hình cần tải 1,09 GB: chờ người dùng đồng ý. Lỗi nhẹ B35. |
| TC-SET-026 | P0 | Cần bạn tự đăng nhập tài khoản Google. |
| TC-SET-033 | P0 | Chưa cắm đồng hồ Wear OS. |
| TC-SET-036 | P0 | Chưa cắm đồng hồ Wear OS. |
| TC-SET-037 | P0 | Chưa cắm đồng hồ Wear OS. |
| TC-NAV-004 | P1 | Bản benchmark cố ý không ghi nhật ký lỗi nên hộp báo lỗi không hiện; bản release cần khóa ký của dự án (Gradle từ chối build khi thiếu), bản debug đang chứa dữ liệu của người dùng nên không đụng tới. Cần bản release đã ký để thử. |
| TC-AUD-023 | P1 | Không có thiết bị Cast trong mạng. |
| TC-AUD-024 | P1 | Không có thiết bị Cast trong mạng. |
| TC-AUD-025 | P1 | Không có thiết bị Cast trong mạng. |
| TC-AUD-026 | P1 | Không có thiết bị Cast trong mạng. |
| TC-AUD-028 | P1 | Không có xe hoặc bộ giả lập Android Auto. |
| TC-SET-020 | P1 | Cần một mô hình .gguf thật (bản nhỏ nhất app gợi ý 770 MB); chưa tải vì cần bạn đồng ý. Phần nhập tệp, kiểm tra chữ ký và nhánh chạy thử thất bại đã thử ở TC-SET-022. |
| TC-SET-021 | P1 | Cần mô hình .gguf thật để đo RAM và tốc độ sinh chữ; chưa tải vì cần bạn đồng ý. |
| TC-SET-027 | P1 | Bản build chưa có GOOGLE_WEB_CLIENT_ID và cần tài khoản Google của bạn nên không bật được Tự đồng bộ. |
| TC-SET-034 | P1 | Chưa cắm đồng hồ Wear OS. |
| TC-SET-038 | P1 | Chưa cắm đồng hồ Wear OS. |
| TC-SET-039 | P1 | Chưa cắm đồng hồ Wear OS. |
| TC-SET-040 | P1 | Chưa cắm đồng hồ Wear OS. |
| TC-PRF-003 | P1 | Cùng lý do với TC-NAV-003: lớp phủ không hiện vì thư viện được quét và ghi dần ngay trong onboarding. |
| TC-AUD-029 | P2 | Cần đồng hồ Wear OS đã ghép đôi hoặc ứng dụng đi kèm của đồng hồ. Tên gói nằm trong danh sách chặn nên không giả lập được bằng app thử. |

## 3. Lỗi P0 và P1

Đường dẫn tính từ `app/src/main/java/com/theveloper/pixelplay/`. Cột "Bản sửa" cho biết bản sửa đã được thử tới đâu, trên máy tính bảng nếu không ghi khác; các bản sửa **chưa** nằm trong mã nguồn của dự án.

| Lỗi | Mức | Người dùng gặp gì | Nguyên nhân gốc | Tệp | Test case | Bằng chứng | Bản sửa |
| :-: | :-: | :-- | :-- | :-- | :-- | :-- | :-- |
| B38 | P0 | Sao lưu bỏ sót danh sách phát thông minh; khôi phục thì xóa luôn chúng khỏi máy (mất dữ liệu) | `LOCAL_SOURCES` thiếu `"SMART"`; `restore()` ghi đè toàn bộ playlist | `data/backup/module/PlaylistsModuleHandler.kt` | TC-SET-023, TC-SET-024 | TC-SET-024_before.png, TC-SET-024_after.png | **Đã thử, đạt** |
| B25 | P0 | Tablet: bấm "Mở rộng toàn màn hình" một lần thì thanh tiến trình và các nút đứng hình tới khi mở lại app | Các khối `movableContentOf` ngừng cập nhật sau khi dời giữa hai bố cục. Lỗi B16 (thiếu nút Lời/Sắp phát) là hệ quả | `presentation/components/player/FullPlayerContent.kt` | TC-PLY-004, TC-PLY-015 | TC-PLY-B25_freeze.mp4 | **Đã thử, đạt** |
| B29 | P0 | Mở một tệp nhạc từ app khác rồi đóng: Tìm kiếm không ra kết quả nào tới khi mở lại app | `ExternalPlayerActivity` tạo `PlayerViewModel` thứ hai; khi đóng nó dọn luôn các bộ giữ trạng thái dùng chung | `ExternalPlayerActivity.kt` | TC-PLY-037 | TC-PLY-037_search_dead.mp4 | **Đã thử, đạt** |
| B20 | P0 | Phát bài từ hàng đợi mới thì lời bài hát không bao giờ nạp (5/5). Trên bố cục điện thoại còn mời tải lời trực tuyến dù tệp đã có lời | `onTimelineChanged` hủy tác vụ đang chờ 180 ms để nạp lời | `presentation/viewmodel/MediaControllerSyncStateHolder.kt` | TC-PLY-021, TC-PLY-022 | TC-PLY-021_newqueue.mp4 | **Đã thử, đạt** |
| B51 | P1 | Hàng đợi hàng nghìn bài: mỗi lần đổi bài giao diện khựng 100–283 ms | Media3 gửi lại toàn bộ hàng đợi sang hệ thống trên luồng chính (11–22 MB). Hàng đợi 10 bài: không khựng | `data/service/MusicService.kt` | TC-PRF-011 | TC-PRF-011_report.txt | **Đã thử, đạt**: 5 lần đổi bài gửi 0,9 MB thay vì 67 MB, khung trống dài nhất 90 ms thay vì 223 ms. Đổi lại Android Auto mất nút hàng đợi (chưa thử trên xe) |
| B67 | P1 | Bộ nhớ tăng mãi theo thời gian dùng: 66 → 313 MB sau 52 phút, xuống nền cũng không trả lại | Mỗi lần mở Tìm kiếm, các thẻ thể loại tạo lại phông chữ biến thể (+7–10 MB). Compose chỉ nhớ 16 phông loại này | `presentation/screens/search/components/GenreTypography.kt` | TC-PRF-018 | TC-PRF-018_soak.txt, FIX-B67_soak.txt | **Đạt phần chính**: hết rò khi mở Tìm kiếm (trước +104 MB mỗi 10 vòng, nay chững ở 80–97 MB). Soak 18 phút vẫn tăng 8,6 MB mỗi vòng (bản gốc 13,3 MB), nhưng xuống nền thì nhả còn 133 MB (bản gốc giữ khoảng 290 MB). Phần còn lại có thể là bộ nhớ đệm, chưa chứng minh được |
| B31 | P1 | Tạm dừng giữa lúc hòa âm: bài cũ vẫn kêu thêm khoảng 4 giây. Kèm B32 (Tiếp: chồng tiếng khoảng 3 giây) và B58 (mất âm thanh tạm thời: nhảy về bài cũ) | Vòng lặp hòa âm không theo dõi tạm dừng/đổi bài; `TransitionController` lập lịch lại giữa chừng | `data/service/player/DualPlayerEngine.kt`, `TransitionController.kt` | TC-AUD-002, TC-AUD-009 | TC-AUD-002_audioflinger.txt, TC-AUD-002_pause.mp4 | **Đã thử, đạt** cả B31, B32, B58 |
| B08 | P1 | Bấm mục điều hướng đang chọn không về trang gốc (Tìm kiếm, Cài đặt; Trang chủ sau khi mở lối tắt playlist, 4/4) | `navigateToTopLevelSafely` lưu rồi khôi phục lại ngay trang chi tiết | `presentation/navigation/NavControllerExtensions.kt` | TC-NAV-017, TC-NAV-034 | TC-NAV-017_settings.mp4, TC-NAV-034_home.mp4 | **Đã thử, đạt** cả ba trường hợp |
| B43 | P1 | Thư viện mất vị trí cuộn khi quay lại, nếu kiểu sắp xếp khác mặc định | Khung hình đầu dùng kiểu sắp xếp mặc định nên app tưởng vừa đổi sắp xếp | `presentation/screens/LibraryScreen.kt` | TC-NAV-016 | TC-NAV-016_scroll.mp4 | **Đã thử, đạt** |
| B53 | P1 | Từng mở app bằng lối tắt: khi hệ thống hủy rồi khôi phục app, lệnh cũ chạy lại | `onCreate` luôn xử lý intent cũ | `MainActivity.kt` | TC-NAV-032, TC-PRF-028 | TC-PRF-028_before.png, TC-PRF-028_after.png | **Đã thử, đạt**, có đối chứng với bản gốc |
| B60 | P1 | App đã tắt: nút Tiếp/Trước trên widget không làm gì (3/3) | Nhánh khởi động nguội chỉ tua, không phát | `data/service/MusicService.kt` | TC-AUD-033 | TC-AUD-033.mp4 | **Đã thử, đạt** |
| B52, B118 | P1 | "Phát ngay" trong playlist không cập nhật lối tắt và ô Cài đặt nhanh | Gọi `playSongs` thiếu id playlist | `presentation/screens/PlaylistDetailScreen.kt` | TC-NAV-034, TC-AUD-036 | TC-NAV-034.mp4, TC-AUD-036_open.png | **Đã thử, đạt** với lối tắt; ô Cài đặt nhanh chưa kiểm |
| B50 | P1 | Bố cục điện thoại: mở Cài đặt là bàn phím tự bật, che nửa màn hình (4/4) | `ThreePaneScaffold` tự lấy tiêu điểm; ô tìm kiếm là phần tử duy nhất nhận được | `presentation/screens/settings/SettingsAdaptiveScreen.kt` | TC-SET-001 | TC-SET-001_autofocus.png | **Đã thử, đạt** |
| B24, B96 | P1 | Tablet: "Lưu thành danh sách phát" từ hàng đợi không hiện bảng lưu (2/2) | Thẻ trình phát bị thu nhỏ trước, trong khi bảng lưu nằm trong chính thẻ đó | `presentation/components/UnifiedPlayerSheetV2.kt` | TC-PLY-033, TC-PLY-010 | TC-PLY-033_save.mp4, TC-PLY-010_save.mp4 | **Đã thử, đạt** |
| B11 | P1 | Không gỡ được bài khỏi playlist duy nhất chứa nó | Nút Lưu bị khóa khi không playlist nào được tích | `presentation/components/PlaylistBottomSheet.kt` | TC-LIB-027 | TC-LIB-027_untick_save.png | **Đã thử, đạt** |
| B06 | P1 | Tablet: trang album 2 cột không lấy màu theo bìa | Ảnh bìa ở bố cục 2 cột không báo đã tải xong | `presentation/screens/AlbumDetailScreen.kt` | TC-LIB-015 | TC-LIB-015_album.png | **Đã thử, đạt** |
| B23, B105 | P1 | Tablet: hộp "Tùy chỉnh thời gian" của hẹn giờ bị cắt, nhiều số không bấm được | `TimePicker` chọn bố cục theo hướng màn hình, không theo bề rộng thẻ | `presentation/components/TimerOptionsBottomSheet.kt` | TC-PLY-034 | TC-PLY-034_custom.png | **Đã thử, đạt** |
| B26 | P1 | Mở tệp nhạc từ ngoài: chấm tiến trình đứng ở 0 | Thanh trượt giữ hàm đọc vị trí của lần vẽ đầu tiên | `presentation/components/WavySliderExpressive.kt` | TC-PLY-038 | TC-PLY-038_seek.png | **Đã thử, đạt** |
| B13, B93 | P1 | Chọn nhiều bài trong Tìm kiếm/Thể loại: nút Sửa không làm gì | Chỉ đóng bảng chọn, không mở bảng sửa | `presentation/screens/SearchScreen.kt`, `GenreDetailScreen.kt` | TC-LIB-039, TC-LIB-040 | TC-LIB-040_batch.mp4 | **Đã thử, đạt** ở Tìm kiếm; Thể loại mới biên dịch |
| B14 | P1 | Chọn nhiều playlist trong Tìm kiếm: nút Gộp không làm gì | `onMergeAll` chỉ bỏ chọn | `presentation/screens/SearchScreen.kt` | – | (đọc mã; bản sửa đã thử trên máy) | **Đã thử, đạt** |
| B73 | P1 | Daily Mix, trang danh sách phát: đang trộn bài mà bấm "Phát ngay" thì bài cũ vẫn phát, chỉ tắt trộn (7/7) | `toggleShuffle()` gọi ngay sau `playSongs()` và hủy luôn lệnh phát đang chờ | `presentation/screens/DailyMixScreen.kt`, `PlaylistDetailScreen.kt`, `SearchScreen.kt` | TC-NAV-027 | TC-NAV-027_play.mp4, TC-NAV-027_fixed.mp4 | **Đã thử, đạt**: 15/15 lần phát đúng bài đầu (Daily Mix 7, trang danh sách phát 2 cột 5, Tìm kiếm 3), Tiếp theo đúng thứ tự |
| B79 | P1 | Thư viện: đổi sang tab khác rồi bấm Back thì rời Thư viện, thay vì lùi thư mục hoặc bỏ chọn (2/2) | `remember { derivedStateOf { … } }` thiếu khóa nên giữ mãi tab lúc mới vào | `presentation/screens/LibraryScreen.kt` | TC-LIB-004, TC-LIB-009 | TC-LIB-004.mp4, TC-LIB-004_fixed.mp4 | **Đã thử, đạt**: bỏ chọn ở Album và Bài hát, lùi hai cấp thư mục đều đúng |
| B100 | P1 | Lời .ttml không bao giờ đọc được trên Android; lời theo từng từ tải từ mạng cũng mất | `DocumentBuilderFactory` của Android không hỗ trợ các cờ được đặt nên ném lỗi, và lỗi bị nuốt. Unit test trên JVM vẫn qua | `utils/TtmlLyricsParser.kt` | TC-PLY-025 | TC-PLY-025_PPT_L2.png, TC-PLY-025_fixed_PPT_L2.png | **Đã thử, đạt**: tệp 12 dòng và tệp theo từng từ đều đọc được, tệp có DOCTYPE vẫn bị từ chối |
| B106 | P1 | ReplayGain mất tác dụng khoảng 1,2 giây sau khi phát, nếu Crossfade đang tắt (mặc định) | `cancelNext()` luôn đặt âm lượng về 1. Kéo thanh Âm lượng trong bảng thiết bị phát cũng vậy. Hàng chờ phục hồi sau khi mở lại app thì thiếu đường dẫn tệp | `data/service/player/DualPlayerEngine.kt`, `data/service/MusicService.kt`, `presentation/viewmodel/PlayerViewModel.kt` | TC-AUD-007 | TC-AUD-007_gain.txt | **Đã thử, đạt**: Crossfade tắt, giữ −9,5 dB khi phát, tiếp tục, chuyển bài và mở lại app; hòa âm bị cắt ngang cũng về đúng mức. Phần kéo thanh Âm lượng chỉ thử trên máy ảo. Hàng chờ lưu từ bản cũ có lại ReplayGain từ lần phát hàng chờ mới kế tiếp |
| B110 | P1 | App đã tắt: bấm Phát hoặc Tiếp trên tai nghe không phát nhạc (5/5, giả lập phím) | Dịch vụ tự tắt trước khi Media3 xử lý xong phím bấm. Bản sửa đã xác nhận điều này | `data/service/MusicService.kt` | TC-AUD-010 | TC-AUD-010_log.txt | **Đã thử, đạt** với phím giả lập gửi thẳng tới dịch vụ phát nhạc: 5 phím đều phát, bản gốc hỏng 3/3 với cùng cách gửi. Chưa thử tai nghe thật |

## 4. Lỗi P2

| Lỗi | Mô tả | Bản sửa |
| :-: | :-- | :-- |
| B69 | "Sao lưu gần đây": sau khi mở lại app, bấm vào bản sao lưu cũ báo lỗi không có quyền đọc tệp | **Đã thử, đạt** |
| B66 | Lặp tất cả: từ bài cuối về bài đầu không có hòa âm (3/3) | **Đã thử, đạt** |
| B57 | Tìm kiếm: đổi bộ lọc thì danh sách đứng ở giữa, không về đầu | **Đã thử, đạt** |
| B47 | Mất mạng khi tìm lời: báo "Không tìm thấy lời" thay vì lỗi mạng | Chưa có |
| B49 | Lời bài hát: cuộn tay không gọi lại thanh nút, và bị kéo về dòng đang hát ngay ở câu sau | Chưa có |
| B55 | Thu hồi quyền Âm nhạc/Thông báo: phải đi lại từ bước 1/10 của phần chào mừng | Chưa có |
| B56 | Tìm kiếm: nháy "Không có kết quả" 0,3–0,4 giây trước khi ra kết quả | Chưa có |
| B62, B75 | Trang chỉnh độ bo góc: trình phát thu nhỏ che phần xem trước | Chưa có |
| B63, B76 | Cài đặt: quay lại từ trang con thì danh sách nhảy về đầu | Chưa có |
| B33 | Tìm cài đặt "mo hinh offline" ra 2 dòng trùng tên | Chưa có |
| B34 | AI > Custom Provider: ô "URL cơ sở" gợi ý "Nhập API Key", dễ dán nhầm khóa | Chưa có |
| B41 | Trang bảng màu: 8 ô không có nhãn cho TalkBack | Chưa có |
| B18 | Phát bài từ Tìm kiếm trên tablet: bàn phím không ẩn | Chưa có |
| B27 | Trình phát tệp ngoài kéo giãn hết chiều ngang tablet | Chưa có |
| B01 | Hình trang Chào mừng méo ở màn ngang | Chưa có |
| B05 | Cụm ảnh Trang chủ bị cắt phẳng cạnh dưới ở màn ngang | Chưa có |
| B37, B44, B74 | Hộp sao lưu và bộ lọc Phát gần đây còn tiếng Anh | Chưa có |
| B71 | Thống kê: biểu đồ "Số lượt phát" đếm thiếu (tổng 25, biểu đồ 16) | Chưa có |
| B77 | Lệnh mở trình phát từ ngoài app chỉ hiện dạng thu gọn | Chưa có |
| B80 | Thư mục: nút "Tìm bài hát đang phát" mất sau khi đổi thư mục (3/3) | Chưa có |
| B82 | Xóa nhiều danh sách phát cùng lúc: xóa ngay, không hỏi lại, không hoàn tác được | Chưa có |
| B86 | Đổi ảnh nghệ sĩ xong chỉ thấy nốt nhạc, mở lại trang mới thấy ảnh | Chưa có |
| B90, B91 | Playlist AI: bấm Tạo thì hộp đóng ngay nên không thấy lỗi; nút "Bằng AI" vẫn bật khi chưa có khóa | Chưa có |
| B94 | Đổi hoặc xóa ảnh bìa: danh sách vẫn hiện ảnh cũ tới khi mở lại app | Chưa có |
| B97 | Tablet: chạm tên nghệ sĩ hoặc album trong thẻ trình phát làm thẻ thu lại | Chưa có |
| B98 | Tablet, ở Cài đặt: Back lần đầu không đóng hàng đợi | Chưa có |
| B102 | Màn lời kẹt "Đang tải" tới 3 phút 20 giây, không hủy được | Chưa có |
| B103 | Xoay màn hình khi nghe tệp mở từ app khác: bài phát lại từ đầu (2/2) | Chưa có |
| B108 | Tệp ALAC phát được nhưng không hiện trong thư viện | Chưa có |
| B109 | Chế độ Hi-Fi bỏ qua bộ giới hạn 192 kHz và bộ trộn 5.1/7.1 về stereo | Chưa có |
| B112 | Thanh Âm lượng trong Equalizer không theo phím cứng | Chưa có |
| B113 | Equalizer chế độ HYBRID: kéo thanh ngang giật 13–28% khung hình | Chưa có |
| B114 | Thông báo tạm "Đang xử lý thao tác phát nhạc…" kẹt lại (4/4) | Chưa có |
| B115 | Thông báo AI dùng trùng số hiệu với thông báo trình phát, có thể gỡ mất nút điều khiển nhạc (đọc mã, chưa dựng lại) | Chưa có |
| B117 | Widget PixelPlay đổi kích thước xong thì đứng, có lần gần 4 phút | Chưa có |
| B122 | TalkBack: nhiều nút không có nhãn vì `TightWrapText` tự vẽ chữ (26 chỗ) | Chưa có |
| B125 | Tắt app khi đang nhập mô hình .gguf: để lại tệp tạm (đo được 1 GB), không nơi nào dọn | Chưa có |
| B128 | Kéo trình phát lên rồi kéo ngược xuống và thả: vẫn bật mở (2/2) | Chưa có |
| B132 | TalkBack: nút Trộn, Lặp, Yêu thích không báo đang bật hay tắt | Chưa có |
| B135 | Tiếng Ả Rập: thanh tua ngược chiều với nhãn thời gian | Chưa có |
| B136 | Tiếng Ả Rập: bong bóng chữ cái của thanh cuộn bị cắt ngoài mép màn hình | Chưa có |
| B137 | Tiếng Ả Rập, tablet: hai khung Cài đặt đổi bề rộng cho nhau | Chưa có |

## 5. Lỗi P3

| Lỗi | Mô tả |
| :-: | :-- |
| B68 | Mở trình phát khi đang tạm dừng: chấm tiến trình đứng ở 0 (đã có bản sửa, đã thử đạt) |
| B02, B04, B09, B19, B21, B22, B28, B30, B35, B39, B42, B45, B46 | Chữ chưa dịch, dịch lẫn hoặc nhãn sai |
| B03, B07, B10, B15 | Nội dung hiển thị: "<unknown>", phụ đề "• 8" thiếu đơn vị, gợi ý ReplayGain trông như giá trị thật |
| B12 | Trình sửa thẻ ghi đường dẫn tệp vào nhật ký lỗi ở bản phát hành |
| B40 | Bản sao lưu vừa xuất không vào danh sách gần đây |
| B48 | Đổi thứ tự nguồn lời: mục số 1 mới bị cuộn khuất |
| B54 | Nút "Sắp xếp" bị cắt ở playlist 2 cột |
| B59, B61 | Widget: thẻ mới thêm hiện trống tới lần đổi trạng thái kế tiếp; cỡ lớn có khoảng trống |
| B65 | Equalizer: nhãn tần số lệch khỏi điểm trên đồ thị |
| B87, B88, B89, B92, B95, B99, B111, B124, B133, B138 | Chữ chưa dịch hoặc tên kỹ thuật hiện thô; bản tiếng Ả Rập còn thiếu khoảng 245 chuỗi |
| B70 | Trang chủ: Back từ trang con làm lùi vị trí cuộn 128 px khi đang ở cuối trang |
| B72, B81, B84, B101, B130 | Bố cục: ảnh bìa Daily Mix lệch trái, số đếm đè lên nhau, thiếu đơn vị, ảnh chia sẻ lời khác bản xem trước, gãy chữ ở cỡ chữ 200% |
| B78 | Xóa danh sách phát xong lối tắt vẫn còn và dẫn tới trang trống không có nút Quay lại |
| B83, B123 | Chia sẻ ZIP lớn và tạo lại bảng màu: không hủy được (bảng màu khóa app khoảng 7,5 phút) |
| B85 | Ảnh nghệ sĩ tự tải có thể là của người khác |
| B104 | Mở tệp hỏng từ app khác: không báo lỗi, hiện bài cũ |
| B107 | Nhật ký lặp cảnh báo sai mỗi lần đổi bài |
| B116 | Báo cáo hiệu năng ghi 0 tệp hi-res dù có |
| B119, B127, B139 | Hiệu năng: kéo khung Cài đặt giật 4,4%; khung đầu 30–34 ms khi đổi bài rồi mở ngay; kéo thẻ trình phát đo lại chữ liên tục |
| B120, B121 | Cài đặt: ví dụ tách nghệ sĩ không khớp mặc định; mốc 500 MB hiện 499 MB |
| B126 | Xóa mô hình AI 2,9 GB không hỏi lại; tệp .gguf cụt vẫn được giữ |
| B129 | Bảng Sửa bài hát mất chữ chưa lưu khi hệ thống thu hồi app |
| B131 | Gập máy khi hàng đợi đang mở: hàng đợi biến khỏi màn hình (giả lập, 3/3) |
| B134 | Danh sách phát không giữ được bài trùng; nhập M3U có bài lặp thì đổi cả thứ tự |
| B140 | Chào mừng: Back khi đang khôi phục vẫn rời bước được, rồi app tự nhảy trang |

## 6. Kịch bản đã chỉnh

- **TC-PLY-015**: thứ tự nút Lặp đúng là Tắt → Một bài → Tất cả → Tắt, như TC-AUD-030.
- **TC-SET-030**: ghi rõ báo cáo chẩn đoán gồm phần chữ và khối JSON.

## 7. Cách sửa

Các đoạn sửa cụ thể cho 29 lỗi đã thử nằm trong [`FIX-R2-BUGS-PROMPT.md`](../../FIX-R2-BUGS-PROMPT.md) để đưa cho Gemini. Sau khi sửa, chạy lại các test case ghi ở mục 3. Những lỗi ghi "Chưa có" thì chưa có đoạn sửa trong tệp đó.
