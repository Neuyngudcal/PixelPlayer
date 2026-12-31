# 07. Test case của các bản sửa mới (`TC-NEW-001` .. `TC-NEW-044`)

> File này gom test case của những bản sửa mới, đã chạy chung một lượt ngày **26/12/2026**.
> Các case này **không tính** vào 229 case đã chốt ở `01`..`06`, nên số liệu trong `README.md` và báo cáo R3 giữ nguyên.
>
> **Kết quả:** 14/14 case đạt, trong đó 4 case còn bước chưa chạy được (`TC-NEW-004`, `TC-NEW-009`, `TC-NEW-011`, `TC-NEW-013`) và `TC-NEW-014` chưa thử DeX; xem [Kết quả chạy](#kết-quả-chạy-26122026) ở cuối file. Hai case icon `TC-NEW-015`, `TC-NEW-016` chạy riêng, kết quả ghi trong từng case. `TC-NEW-017` đến `TC-NEW-019` mới chạy một phần, kết quả cũng ghi trong từng case.
>
> **Test tự động:** toàn bộ 678 test của `:app` đạt, 0 lỗi, 0 bỏ qua. Các lớp đi kèm đợt sửa này: `NavigationBarAndRailPolicyTest`, `AdaptiveLayoutTest`, `UserPreferencesRepositoryTest`, `PlayerViewModelTest`, `EqualizerViewModelTest`, `VolumeSliderPolicyTest`, `PaneBottomSheetTest`, `AnimatedNavIconTest`.
>
> **Chạy lại ngày 29/12/2026** (commit `2a460ae`, sau `TC-NEW-017` đến `TC-NEW-025`): toàn bộ 698 test của `:app` đạt, 0 lỗi, 0 bỏ qua; có thêm `SearchStateHolderTest`.
>
> **Chạy nốt các bước còn thiếu (31/12/2026):** máy ảo Android 16, cỡ điện thoại (411, 360, 320 dp) và cỡ máy tính bảng (2960 × 1848), không văng lần nào. Kết quả ghi ở dòng "Kết quả máy ảo" của từng case; các ghi chú "Chưa thử", "Chưa chạy" có ngày cũ hơn là của lượt trước. Lỗi tìm ra trong lượt này đã sửa và gom ở `TC-NEW-043`. Toàn bộ 745 test của `:app` đạt.
>
> **Điện thoại thật (31/12/2026):** Galaxy S25 Ultra, bản release, thư viện 23 bài, không văng lần nào. Độ mượt đo ở 120 Hz:
>
> | Thao tác | Khung hình | Khung giật | p50 / p90 / p99 |
> |---|---|---|---|
> | Mở, đóng trình phát (3 lượt) | 881 | 1,59 % | 10 / 15 / 28 ms |
> | Chuyển thẻ điều hướng (6 lần) | 331 | 4,83 % | 7 / 13 / 30 ms |
> | Cuộn Trang chủ (6 lần) | 568 | 2,11 % | 7 / 11 / 14 ms |
> | Mở, đóng album (3 lượt) | 294 | 4,42 % | 10 / 14 / 26 ms |
>
> **Máy tính bảng thật (31/12/2026):** Galaxy Tab S10 Ultra cầm dọc, bản thử đã tối ưu cài riêng (đã gỡ), khoảng 5.000 bài, không văng lần nào. Máy đang đặt 60 Hz nên số đo là ở 60 Hz:
>
> | Thao tác | Khung hình | Khung giật | p50 / p90 / p99 |
> |---|---|---|---|
> | Mở, đóng trình phát gắn cạnh (4 lượt) | 1144 | 0 % | 11 / 16 / 29 ms |
> | Chuyển thẻ điều hướng (9 lần) | 964 | 0 % | 11 / 14 / 38 ms |
> | Cuộn lưới album (7 lần) | 760 | 0,13 % | 11 / 16 / 40 ms |
> | Mở, đóng album (4 lượt) | 398 | 0 % | 11 / 20 / 65 ms |
>
> **Còn lại:** Cast (`TC-NEW-009` bước 5), bảng chọn model AI (`TC-NEW-011`, cần khóa API), DeX (`TC-NEW-014`), độ mượt ở 120 Hz trên máy tính bảng, Android 12 trở xuống, launcher khác, và các bước ghi ở `TC-NEW-029`, `032`, `034`, `039`.

| Bản sửa | Test case |
| :--- | :--- |
| Thanh tìm kiếm trong Cài đặt bị bay lên cao | `TC-NEW-001`, `TC-NEW-002` |
| Chọn từng góc để bo của thanh điều hướng | `TC-NEW-003`, `TC-NEW-004` |
| Ẩn thanh nhạc nhỏ ở màn Chỉnh độ bo góc | `TC-NEW-005` |
| Thu nhỏ cảnh báo Cast và các hộp thoại cùng khung | `TC-NEW-006`, `TC-NEW-007` |
| Bỏ hiệu ứng thu nhỏ trình phát khi mở bảng kết nối thiết bị | `TC-NEW-008` |
| Thanh âm lượng nhảy số sau khi thả tay | `TC-NEW-009` |
| Bảng chọn trong Cài đặt bám theo card cài đặt | `TC-NEW-010`, `TC-NEW-011` |
| Thanh điều hướng chuyển mục với ô chọn bung ngang và biểu tượng biến hình | `TC-NEW-012`, `TC-NEW-013` |
| Thanh bên trái luôn thu gọn, các mục nằm giữa (bỏ nút kéo ra) | `TC-NEW-014` |
| Icon ứng dụng mới, đổi theo giao diện sáng/tối | `TC-NEW-015`, `TC-NEW-016` |
| Lưới thể loại ở màn Tìm kiếm: số cột theo bề rộng màn hình, thẻ trượt theo tay khi kéo trình phát | `TC-NEW-017`, `TC-NEW-018` |
| Lưới bài hát và album ở Thư viện: số cột theo chỗ trống thật; máy 10 inch dựng dọc mở trình phát toàn màn hình | `TC-NEW-019` |
| Trang chủ: tiêu đề "Tuyển tập của bạn" đổi số dòng khi kéo trình phát, khối ảnh nghiêng bị xén đáy | `TC-NEW-020` |
| Máy tính bảng: trang đang chuyển trượt đè lên thanh điều hướng và ló ra cạnh trình phát | `TC-NEW-021` |
| Chuyển trang theo quy chuẩn mới (đợt 1): Quay lại đối xứng với mở, thanh điều hướng luôn mờ dần | `TC-NEW-022` |
| Đổi nội dung trong màn theo quy chuẩn mới (đợt 2): tìm kiếm, tạo danh sách, thư mục, lời bài hát | `TC-NEW-023` |
| Mọi thời lượng, lò xo của hiệu ứng lấy từ giá trị chung (đợt 3), có kiểm tra tự động | `TC-NEW-024` |
| Máy tính bảng: trình phát cạnh bên tự thu nhỏ khi mở trang nghệ sĩ, hoặc bấm tên nghệ sĩ, album trong trình phát | `TC-NEW-025` |
| Vệt sáng nháy ở mép ảnh bìa khi kéo trình phát; viền thẻ nháy khi đổi bài | `TC-NEW-026` |
| Thanh thẻ Thư viện: các nút nối liền, thẻ đang chọn thành viên thuốc | `TC-NEW-027` |
| Màn Tìm kiếm: tiêu đề, ô tìm kiếm rồi đến lưới thể loại | `TC-NEW-028` |
| Điện thoại: thẻ album lớn dần thành cả trang khi mở, thu về đúng thẻ khi đóng | `TC-NEW-029` |
| Máy tính bảng: menu sắp xếp lại thẻ thư viện gọn, canh giữa khung Thư viện | `TC-NEW-030` |
| Máy tính bảng: kéo đổi vị trí bài hát trong **Sắp phát**; nút ba chấm mở menu của bài hát | `TC-NEW-031` |
| Cỡ chữ lấy từ thang Material 3 thay cho số cứng (37 chỗ) | `TC-NEW-032` |
| Thẻ cài đặt cao tối thiểu 72 dp, đệm dọc 12 dp; mô tả ở trang chính cỡ 14 sp | `TC-NEW-033` |
| Màn Phát gần đây: nút chọn thời gian dùng bản dịch thay cho tiếng Anh | `TC-NEW-034` |
| Thể loại nhạc: gom nhóm và xếp theo số bài | `TC-NEW-035`, `TC-NEW-036` |
| Thanh tìm kiếm, nút gạt và cách sắp xếp trang Cài đặt | `TC-NEW-037` đến `TC-NEW-039` |
| Thiết lập lần đầu, chữ của phần sao lưu, chọn ngôn ngữ | `TC-NEW-040` đến `TC-NEW-042` |
| Các lỗi tìm ra khi chạy nốt bước còn thiếu: đổi ngôn ngữ, chữ bị cắt, TalkBack, màu trình phát | `TC-NEW-043` |
| Mở ứng dụng nhanh hơn: hoãn quét nhạc lúc mở, làm mới hồ sơ khởi động | `TC-NEW-044` |

---

### TC-NEW-001: Thanh tìm kiếm cài đặt nằm sát đáy khi `MiniPlayer` không che nó (Tablet ngang)
- **Màn hình / Tính năng:** Thanh tìm kiếm nổi trong Cài đặt — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/settings/SettingsAdaptiveScreen.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Điều kiện tiên quyết:**
  - Tablet nằm ngang, có bài hát đang tạm dừng, trình phát đang thu nhỏ.
- **Các bước thực hiện:**
  1. Mở **Settings** và nhìn vị trí thanh tìm kiếm so với đáy màn hình.
  2. Kéo thanh chia giữa hai cột sang phải tới mức rộng nhất, rồi kéo về.
  3. Mở trình phát ở dạng cột bên phải, rồi thu nhỏ lại.
- **Kết quả kỳ vọng:**
  - Thanh tìm kiếm nằm sát đáy (cách thanh điều hướng hệ thống một khoảng `spacing.md`), không còn bay lên cao.
  - Khi cột danh sách rộng tới mức chạm `MiniPlayer`, thanh tìm kiếm nhích lên trên `MiniPlayer`; kéo về thì hạ xuống êm, không giật.
  - Khi trình phát mở ở cột bên, thanh tìm kiếm vẫn nằm sát đáy.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay cảnh mở Settings, kéo thanh chia và mở/thu trình phát; lưu `TC-NEW-001.mp4`.
  - **Đo đạc / Công cụ:** `Layout Inspector`: khung thanh tìm kiếm không giao với khung `MiniPlayer`.

---

### TC-NEW-002: Thanh tìm kiếm cài đặt trên điện thoại, tablet dọc và khi mở bàn phím
- **Màn hình / Tính năng:** Thanh tìm kiếm nổi trong Cài đặt — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/settings/SettingsAdaptiveScreen.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Điều kiện tiên quyết:**
  - Có bài hát đang tạm dừng.
  - Chạy trên cả điện thoại và tablet dọc.
- **Các bước thực hiện:**
  1. Mở **Settings** khi `MiniPlayer` đang hiện.
  2. Chạm thanh tìm kiếm để mở bàn phím, gõ `"playback"`, cuộn tới kết quả cuối.
  3. Đóng bàn phím, rồi vuốt bỏ `MiniPlayer`.
  4. Xoay máy khi bàn phím đang mở.
- **Kết quả kỳ vọng:**
  - Khi `MiniPlayer` nằm đè lên cột danh sách, thanh tìm kiếm nằm trên nó.
  - Khi bàn phím mở, thanh tìm kiếm nằm ngay trên bàn phím, không hở thêm một khoảng bằng chiều cao `MiniPlayer`.
  - Khi hết bài đang phát, thanh tìm kiếm hạ xuống sát đáy.
  - Kết quả cuối vẫn cuộn hết lên khỏi thanh tìm kiếm; từ khóa giữ nguyên sau khi xoay.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay cảnh mở/đóng bàn phím và xoay máy; lưu `TC-NEW-002.mp4`.
  - **Đo đạc / Công cụ:** So khoảng cách thanh tìm kiếm với bàn phím trên ảnh chụp.

---

### TC-NEW-003: Chọn từng góc để bo trong màn Chỉnh độ bo góc
- **Màn hình / Tính năng:** Độ bo góc thanh điều hướng — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/NavBarCornerRadiusScreen.kt`, `app/src/main/java/com/theveloper/pixelplay/MainActivity.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Điều kiện tiên quyết:**
  - Điện thoại, hoặc cửa sổ nhỏ dùng thanh điều hướng dưới.
  - **Nav Bar Style** là `DEFAULT`.
- **Các bước thực hiện:**
  1. Vào **Settings → Appearance → Độ bo góc**.
  2. Kiểm tra lựa chọn ban đầu, rồi bật/tắt từng góc trong bốn nút góc.
  3. Chỉ chọn hai góc bên trái, kéo thanh trượt lên 48 dp, bấm **Xong**.
  4. Xem thanh điều hướng thật khi có và không có `MiniPlayer`.
  5. Đóng hẳn app rồi mở lại.
- **Kết quả kỳ vọng:**
  - Mặc định chọn hai góc dưới, hình dáng thanh điều hướng giống bản cũ.
  - Hình xem trước đổi đúng góc vừa chọn; góc không chọn còn 10 dp.
  - Sau khi bấm **Xong**, thanh thật bo đúng hai góc trái với 48 dp và giữ nguyên sau khi mở lại app.
  - Bấm Back thay vì **Xong** thì không lưu gì.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh chọn góc, bấm Xong và xem thanh thật; lưu `TC-NEW-003.mp4`.
  - **Đo đạc / Công cụ:** Đối chiếu ảnh chụp thanh thật với hình xem trước.

---

### TC-NEW-004: Góc bo riêng cho từng kiểu thanh, nút đặt lại và khi không chọn góc nào
- **Màn hình / Tính năng:** Độ bo góc thanh điều hướng — `app/src/main/java/com/theveloper/pixelplay/presentation/screens/NavBarCornerRadiusScreen.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** TalkBack đọc đúng tên góc và trạng thái chọn; giao diện phải sang trái: góc trái vẫn là góc trái.
- **Điều kiện tiên quyết:**
  - Đã lưu một lựa chọn góc khác mặc định ở kiểu `DEFAULT`.
- **Các bước thực hiện:**
  1. Đổi **Nav Bar Style** sang `FULL_WIDTH` rồi mở màn Độ bo góc.
  2. Bỏ chọn hết bốn góc.
  3. Bấm nút đặt lại, bấm **Xong**.
  4. Đổi về kiểu `DEFAULT` và mở lại màn này.
  5. Bật ngôn ngữ Ả Rập (RTL) và bật TalkBack, mở lại màn này.
- **Kết quả kỳ vọng:**
  - `FULL_WIDTH` mặc định chọn hai góc trên; góc không chọn là 0 dp (vuông).
  - Khi không chọn góc nào, thanh trượt bị khóa và hình xem trước vuông góc.
  - Nút đặt lại trả về 32 dp và các góc mặc định của kiểu đang dùng.
  - Lựa chọn cũ của kiểu `DEFAULT` còn nguyên.
  - Ở RTL, nút bên trái vẫn là góc trái thật; TalkBack đọc tên góc cùng trạng thái đã chọn/chưa chọn.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay cả hai kiểu thanh và màn RTL; lưu `TC-NEW-004.mp4`.
  - **Đo đạc / Công cụ:** TalkBack hoặc Accessibility Scanner: vùng chạm mỗi nút cao ít nhất 48 dp.

---

### TC-NEW-005: Ẩn `MiniPlayer` khi vào màn Chỉnh độ bo góc
- **Màn hình / Tính năng:** `MiniPlayer` trong Cài đặt — `app/src/main/java/com/theveloper/pixelplay/MainActivity.kt`, `app/src/main/java/com/theveloper/pixelplay/presentation/screens/settings/SettingsAdaptiveScreen.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Điều kiện tiên quyết:**
  - Có bài hát đang phát, trình phát đang thu nhỏ.
  - Chạy trên cả điện thoại và tablet.
- **Các bước thực hiện:**
  1. Vào **Settings → Appearance → Độ bo góc**.
  2. Quay lại bằng nút trên màn hình, rồi vào lại và quay lại bằng cử chỉ Back.
  3. Trên tablet, chọn mục cài đặt khác ở cột trái khi màn Độ bo góc đang mở.
  4. Trên tablet, mở trình phát ở cột bên phải rồi vào màn Độ bo góc.
  5. Chuyển thẳng sang tab khác khi đang ở màn này.
- **Kết quả kỳ vọng:**
  - `MiniPlayer` mờ dần rồi biến mất, không che hình xem trước; nhạc vẫn phát.
  - Rời màn bằng bất kỳ cách nào, `MiniPlayer` hiện lại êm, đúng bài và đúng vị trí.
  - Trình phát đang mở ở cột bên không bị đóng hay biến mất.
  - Trên tablet có dòng ghi chú rằng tùy chọn này dành cho thanh điều hướng dưới.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh vào và ra màn này; lưu `TC-NEW-005.mp4`.
  - **Đo đạc / Công cụ:** Logcat không có exception; `dumpsys media_session` vẫn ở trạng thái PLAYING.

---

### TC-NEW-006: Cảnh báo an toàn khi Cast không trải hết chiều ngang (Tablet)
- **Màn hình / Tính năng:** `CastSecurityWarningDialog` — `app/src/main/java/com/theveloper/pixelplay/presentation/components/CastBottomSheet.kt`, `presentation/components/player/PlayerCardOverlayHost.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Điều kiện tiên quyết:**
  - Tablet nằm ngang, trình phát mở toàn màn hình.
- **Các bước thực hiện:**
  1. Bấm nút thiết bị phát ở góc trên phải.
  2. Bấm ô **Cast** để hiện cảnh báo "An toàn & riêng tư khi Cast".
  3. Bấm **Hủy**, mở lại, rồi chạm ra ngoài để đóng.
  4. Tắt Wi-Fi và mở lại cảnh báo.
  5. Lặp lại ở tablet dọc, trình phát dạng cột bên và điện thoại.
- **Kết quả kỳ vọng:**
  - Hộp cảnh báo nằm giữa, rộng tối đa 560 dp, bằng bề rộng bảng thiết bị bên dưới; chữ tự xuống dòng.
  - Hai nút nằm trong hộp, đọc đủ chữ; không có gì bị cắt khi hiện thêm dòng nhắc bật Wi-Fi.
  - Ở cột bên và điện thoại, hộp vẫn vừa khung với lề 16 dp như trước.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay cảnh mở cảnh báo ở từng hướng màn hình; lưu `TC-NEW-006.mp4`.
  - **Đo đạc / Công cụ:** `Layout Inspector`: bề rộng hộp không quá 560 dp.

---

### TC-NEW-007: Các hộp thoại khác trong trình phát toàn màn hình dùng cùng khung (Tablet)
- **Màn hình / Tính năng:** Các nơi dùng `PlayerCardOverlayDialog` — `presentation/components/player/PlayerCardOverlayHost.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt`
- **Điều kiện tiên quyết:**
  - Tablet nằm ngang, trình phát mở toàn màn hình.
- **Các bước thực hiện:**
  1. Mở lần lượt: tìm lời bài hát, lưu lời bài hát, hộp thoại trong menu lời bài hát, thông tin bài hát, hẹn giờ ngủ, lưu hàng đợi thành playlist.
  2. Với hộp có ô nhập, mở bàn phím.
- **Kết quả kỳ vọng:**
  - Mọi hộp nằm giữa, rộng tối đa 560 dp, nội dung không bị cắt.
  - Ô nhập và nút vẫn dùng được khi bàn phím mở.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay lần lượt từng hộp thoại; lưu `TC-NEW-007.mp4`.
  - **Đo đạc / Công cụ:** So ảnh chụp từng hộp với TC-NEW-006.

---

### TC-NEW-008: Trình phát đứng yên khi mở bảng kết nối thiết bị
- **Màn hình / Tính năng:** Bảng kết nối thiết bị trên trình phát — `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetLayers.kt`, `UnifiedPlayerSheetV2.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Điều kiện tiên quyết:**
  - Đang phát nhạc, trình phát đang mở lớn.
  - Chạy trên điện thoại (dọc và ngang), tablet dạng cột bên và tablet toàn màn hình.
- **Các bước thực hiện:**
  1. Bấm nút kết nối thiết bị để mở bảng, rồi đóng bằng cách kéo xuống.
  2. Mở lại, đóng bằng cách chạm ra ngoài, rồi bằng nút Back.
  3. Bấm mở và đóng liên tục 5 lần.
  4. Mở rồi đóng hàng đợi bài hát.
- **Kết quả kỳ vọng:**
  - Ở mọi dạng màn hình, trình phát phía sau giữ nguyên kích thước và vị trí khi bảng mở hoặc đóng; chỉ có lớp nền tối và bảng thiết bị chuyển động.
  - Không lộ viền hay nền ở mép trình phát.
  - Hàng đợi vẫn giữ hiệu ứng lùi nhẹ như trước.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh mở/đóng bảng ở từng dạng màn hình; lưu `TC-NEW-008.mp4`.
  - **Đo đạc / Công cụ:** Tua từng khung hình và so vị trí mép ảnh bìa trước và sau khi mở bảng.

---

### TC-NEW-009: Thanh âm lượng không tự lùi hoặc nhích sau khi thả tay
- **Màn hình / Tính năng:** Thanh âm lượng của bảng thiết bị và Equalizer — `app/src/main/java/com/theveloper/pixelplay/presentation/components/CastBottomSheet.kt`, `presentation/components/VolumeSliderPolicy.kt`, `presentation/screens/EqualizerScreen.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt (bước 5 bị chặn: không có thiết bị Cast)`
- **Điều kiện tiên quyết:**
  - Đang phát nhạc trên loa máy.
  - Bước 5 cần một thiết bị Cast; nếu không có thì ghi `Blocked` riêng cho bước đó.
- **Các bước thực hiện:**
  1. Mở bảng kết nối thiết bị, kéo chậm thanh âm lượng từ 0% lên 100% rồi về lại.
  2. Dừng ở vài vị trí khác nhau, thả tay và nhìn thanh cùng con số trong 1 giây.
  3. Bấm phím âm lượng cứng khi bảng đang mở.
  4. Lặp lại bước 1 và 2 với thanh âm lượng ở màn **Equalizer**.
  5. Đang Cast, lặp lại bước 1 và 2 với âm lượng thiết bị nhận.
- **Kết quả kỳ vọng:**
  - Thanh và con số nhảy theo từng nấc của máy ngay lúc kéo; rung nhẹ một lần mỗi nấc trong bảng thiết bị.
  - Sau khi thả tay, thanh và con số đứng yên, đúng bằng âm lượng hệ thống.
  - Kéo hết hai đầu được đúng 0% và 100%; không có dãy chấm lạ trên thanh.
  - Phím âm lượng cứng làm thanh trong bảng thiết bị nhảy đúng một nấc.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh kéo chậm và thả tay ở cả hai màn; lưu `TC-NEW-009.mp4`.
  - **Đo đạc / Công cụ:** So con số với `adb shell cmd media_session volume --stream 3 --get`.

---

### TC-NEW-010: Bảng chọn rộng bằng card cài đặt khi chia đôi, canh giữa khi phóng to (Tablet)
- **Màn hình / Tính năng:** Bảng chọn trượt từ đáy trong Cài đặt — `app/src/main/java/com/theveloper/pixelplay/presentation/components/PaneBottomSheet.kt`, `presentation/screens/SettingsComponents.kt`, `presentation/screens/settings/SettingsAdaptiveScreen.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Điều kiện tiên quyết:**
  - Tablet nằm ngang, **Settings** đang chia hai cột.
- **Các bước thực hiện:**
  1. Mở trình phát ở cột bên phải, vào **Appearance → Carousel Style**.
  2. Đóng bảng, thu nhỏ trình phát, mở lại **Carousel Style**.
  3. Kéo thanh chia để card cài đặt đổi bề rộng, mở lại bảng.
  4. Bấm nút phóng to card cài đặt, mở lại bảng khi có và không có trình phát ở cột bên.
  5. Lặp lại bước 1 và 4 ở tablet dọc và ở ngôn ngữ Ả Rập (RTL).
- **Kết quả kỳ vọng:**
  - Khi chia hai cột, mép trái và mép phải của bảng trùng với hai mép card cài đặt, không lấn sang cột danh sách hay trình phát.
  - Khi phóng to, bảng trượt từ đáy lên, rộng tối đa 640 dp và nằm giữa card theo chiều ngang.
  - Kéo xuống, chạm ra ngoài và nút Back đều đóng được bảng, không bị giật ngang.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay cảnh mở bảng ở từng bố cục; lưu `TC-NEW-010.mp4`.
  - **Đo đạc / Công cụ:** `Layout Inspector`: so tọa độ trái/phải của bảng và card cài đặt.

---

### TC-NEW-011: Mọi bảng trượt từ đáy trong Cài đặt dùng cùng cách hiện
- **Màn hình / Tính năng:** Bảng chọn model AI, tạo lại bảng màu, preset Equalizer — `presentation/screens/SettingsComponents.kt`, `presentation/screens/SettingsCategoryScreen.kt`, `presentation/components/CustomPresetsSheet.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt (chưa chạy bảng chọn model AI)`
- **Điều kiện tiên quyết:**
  - Tablet nằm ngang; có ít nhất một preset Equalizer tự tạo.
  - Bảng chọn model AI cần có danh sách model; nếu không có thì ghi `Blocked` riêng cho phần đó.
- **Các bước thực hiện:**
  1. Trong **Settings**, mở lần lượt: theme, ngôn ngữ, Collage Pattern, tạo lại bảng màu cho một bài, model AI, preset đã lưu của Equalizer.
  2. Ở bảng có ô tìm kiếm, mở bàn phím và gõ thử.
  3. Mở **Equalizer** từ thanh bên trái rồi mở preset đã lưu.
  4. Mở vài bảng chọn trên điện thoại.
- **Kết quả kỳ vọng:**
  - Mọi bảng bám theo card cài đặt giống `TC-NEW-010`; bàn phím không che ô tìm kiếm.
  - Equalizer mở từ thanh bên trái và các bảng trên điện thoại vẫn hiện như trước.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay lần lượt từng bảng; lưu `TC-NEW-011.mp4`.
  - **Đo đạc / Công cụ:** So ảnh chụp từng bảng với `TC-NEW-010`.

---

### TC-NEW-012: Hoạt ảnh chuyển mục trên thanh điều hướng (Điện thoại và Tablet)
- **Màn hình / Tính năng:** Mục của thanh dưới đáy và thanh bên trái — `app/src/main/java/com/theveloper/pixelplay/presentation/components/scoped/AnimatedNavigationItem.kt`, `AnimatedNavIcon.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Điều kiện tiên quyết:**
  - `Animator duration scale = 1x`.
- **Các bước thực hiện:**
  1. Trên điện thoại, chạm lần lượt **Home → Search → Library**, rồi chạm ngược lại.
  2. Trên tablet, chạm lần lượt cả 5 mục từ trên xuống, rồi từ dưới lên.
  3. Chạm thật nhanh qua lại giữa hai mục khi hoạt ảnh chưa xong.
  4. Chạm vào phần tên của một mục thay vì biểu tượng.
  5. Lặp lại bước 1 ở giao diện sáng, tối và khi đổi màu theo bài hát.
- **Kết quả kỳ vọng:**
  - Ô chọn mới bung ngang từ giữa ra, ô cũ co ngang vào giữa rồi mất; chiều cao ô giữ nguyên.
  - Home nhún rồi tô đầy; kính lúp lật quanh tay cầm; bìa sau của Library trượt vào rồi ra; các cột Equalizer gợn sóng; bánh răng Settings xoay một nấc rồi tô đầy.
  - Mục bị bỏ chọn chạy hoạt ảnh ngược lại về dạng viền.
  - Tên mục đang chọn có màu nhấn cùng tông với ô chọn, chữ không đổi độ đậm nên không xô lệch.
  - Chạm nhanh thì hoạt ảnh đảo chiều từ chỗ đang đứng, không giật về đầu.
  - Gợn sóng khi chạm chỉ nằm trong ô chọn và lan từ phía ngón tay.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Bật "Show taps", quay 60 fps trở lên; lưu `TC-NEW-012.mp4` và so từng khung hình với video mẫu.
  - **Đo đạc / Công cụ:** `adb shell dumpsys gfxinfo com.theveloper.pixelplay framestats` khi chuyển mục 10 lần; `Layout Inspector` để xem số lần recompose.

---

### TC-NEW-013: Thanh điều hướng mới ở chế độ gọn, TalkBack và chạm đúp Search
- **Màn hình / Tính năng:** `AnimatedNavigationItem.kt`, `PlayerInternalNavigationBar.kt`, `PixelPlayNavigationRail.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** TalkBack đọc đúng thanh điều hướng thường và thanh gọn.
- **Điều kiện tiên quyết:**
  - Điện thoại; bật được chế độ thanh điều hướng gọn trong **Settings**.
- **Các bước thực hiện:**
  1. Bật chế độ gọn, chuyển qua ba mục, rồi tắt.
  2. Bật TalkBack và vuốt qua từng mục ở cả hai chế độ, trên điện thoại và tablet.
  3. Chạm đúp **Search** khi đang ở Home và khi đang ở Search.
  4. Đặt cỡ chữ hệ thống lớn nhất rồi xem lại hai thanh.
- **Kết quả kỳ vọng:**
  - Chế độ gọn chỉ hiện biểu tượng, vẫn có đủ hoạt ảnh.
  - TalkBack đọc tên mỗi mục đúng một lần, kèm trạng thái đã chọn.
  - Chạm đúp Search vẫn mở ô tìm kiếm như trước.
  - Chữ lớn không đè lên ô chọn hay mục bên cạnh.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Lưu `TC-NEW-013.mp4`.
  - **Đo đạc / Công cụ:** TalkBack; `Layout Inspector` xem semantics.

---

### TC-NEW-014: Thanh bên trái luôn thu gọn và nằm giữa (Tablet)
- **Màn hình / Tính năng:** `PixelPlayNavigationRail.kt`, `MainActivity.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt (chưa thử DeX)`
- **Điều kiện tiên quyết:**
  - Tablet; có thể mở cửa sổ chia đôi hoặc cửa sổ nổi.
- **Các bước thực hiện:**
  1. Mở app ở tablet ngang, tablet dọc và (nếu có) DeX.
  2. Mở trình phát ở cột bên phải rồi thu nhỏ.
  3. Thu cửa sổ thật thấp nhưng vẫn rộng hơn 600 dp, cuộn thanh.
  4. Từ một album, chạm lại **Library**.
- **Kết quả kỳ vọng:**
  - Không còn nút menu, chữ "PixelPlayer" và đường kẻ chia; thanh luôn rộng 80 dp.
  - Năm mục cách đều nhau và nằm giữa theo chiều dọc.
  - Nội dung chính và thanh nhạc nhỏ canh đúng với thanh ở mọi bước.
  - Cửa sổ thấp thì cuộn được tới mục đầu và mục cuối.
  - Chạm lại Library đưa về màn Library gốc.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Lưu `TC-NEW-014.mp4`.
  - **Đo đạc / Công cụ:** `Layout Inspector` đo bề rộng thanh và khoảng cách trên/dưới của nhóm mục.

---

### TC-NEW-015: Icon launcher, themed icon và splash theo giao diện sáng/tối của hệ thống
- **Màn hình / Tính năng:** Icon ứng dụng — `mipmap-anydpi-v26/ic_launcher.xml`, `mipmap-*/ic_launcher_foreground.png`, `mipmap-night-*/ic_launcher_foreground.png`, `ic_launcher_colors.xml` trong `values` và `values-night`; `LauncherIconSync`, `LauncherIconWorker`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt` trên One UI (Android 17) và Pixel Launcher (Android 16); chưa thử launcher khác
- **Điều kiện tiên quyết:**
  - Đã cài app và mở ít nhất một lần, hệ thống ở chế độ sáng, themed icon và Tiết kiệm pin đang tắt.
- **Các bước thực hiện:**
  1. Xem icon trong danh sách ứng dụng, force-stop app rồi mở lại để xem splash.
  2. Chuyển hệ thống sang tối (`adb shell cmd uimode night yes`), lặp lại bước 1.
  3. Cài lại app khi hệ thống đang tối, xem lại icon.
  4. Bật themed icon (Android 13 trở lên), xem icon trên màn hình chính ở cả hai chế độ.
  5. Đóng hẳn app (`adb shell am kill <package>`, không dùng force-stop), đổi sáng/tối bằng tay vài lượt, xem icon.
  6. Đóng hẳn app, đặt lịch dark mode, chờ qua giờ bật: một lần khi đang sạc, một lần khi máy ngủ rồi bật màn hình.
  7. Bật Tiết kiệm pin, đóng hẳn app, đổi sáng/tối, rồi tắt Tiết kiệm pin.
- **Kết quả kỳ vọng:**
  - Sáng: nền trắng, nốt nhạc xanh đậm. Tối: nền xanh đậm, nốt nhạc trắng. Hình không bị mặt nạ của launcher cắt.
  - Splash hiện nốt nhạc mới, đọc rõ ở cả hai chế độ.
  - Themed icon là hình một màu, theo màu hình nền.
  - Bước 5: icon đổi sau vài giây. Bước 6: icon đổi khoảng một phút sau giờ hẹn; nếu máy đang ngủ thì đổi vài giây sau khi bật màn hình.
  - Bước 7: Android hoãn tác vụ nền nên icon giữ bản cũ, và đổi sau khi tắt Tiết kiệm pin hoặc mở app.
  - Sau force-stop, icon chỉ đổi lại khi mở app.
- **Kết quả (26/12/2026):**
  - Máy ảo Android 16, Pixel Launcher: bước 1–4 đạt. Bước 5: 4/4 lượt, khoảng 2,6 giây. Bước 6: đang sạc đổi 66 giây sau giờ hẹn; đang ngủ đổi 4,6 giây sau khi bật màn hình. Bước 7: bị giữ khi bật, đổi 1,8 giây sau khi tắt.
  - Máy tính bảng Samsung Android 17, One UI, bản debug: đổi khi app mở đạt. Bước 5: 4/4 lượt, 1,6–5,5 giây.
  - Chưa thử: bước 6 trên One UI, lịch theo hoàng hôn, trường hợp force-stop, HyperOS, ColorOS, Wear OS, bản release.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Chụp danh sách ứng dụng và splash ở hai chế độ, lưu `TC-NEW-015.png`.

---

### TC-NEW-016: Logo trong app và icon thông báo mới
- **Màn hình / Tính năng:** `AboutScreen.kt`, `AlbumPlaceholder` trong `FullPlayerContent.kt`, thông báo của `MusicService.kt`, `WatchTransferForegroundService.kt`, `MediaFileHttpServerService.kt`; đều dùng `drawable/pixelplayer_mark.xml`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt một phần`: màn Giới thiệu và thông báo phát nhạc đạt; các chỗ còn lại chưa thử
- **Điều kiện tiên quyết:**
  - Có ít nhất một bài hát, đã cấp quyền thông báo.
- **Các bước thực hiện:**
  1. Đặt hệ thống ở chế độ tối, chọn giao diện Sáng trong app, mở màn Giới thiệu.
  2. Đặt hệ thống ở chế độ sáng, chọn giao diện Tối trong app, mở lại màn Giới thiệu.
  3. Phát nhạc, xem icon nhỏ trong thông báo.
  4. Phát tới thiết bị Cast và chuyển bài sang đồng hồ, xem icon của hai thông báo đó.
- **Kết quả kỳ vọng:**
  - Logo ở màn Giới thiệu theo giao diện chọn trong app, không theo hệ thống.
  - Icon thông báo là nốt nhạc mới, một màu, không thành ô vuông đặc.
- **Kết quả (26/12/2026, máy ảo Android 16):** bước 1 và 3 đạt. Chưa thử bước 2, bước 4 và ảnh chờ album.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Chụp màn Giới thiệu ở hai tổ hợp và khay thông báo khi đang phát, lưu `TC-NEW-016.png`.

---

### TC-NEW-017: Thẻ thể loại trượt êm giữa hai bố cục khi mở và thu nhỏ trình phát (Tablet)
- **Màn hình / Tính năng:** "Duyệt theo thể loại" ở màn Tìm kiếm: `GenreCategoriesGrid.kt`, `AdaptiveCardGrid.kt`, `GenreTypography.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** bước 7 (thẻ bên cạnh ↔ toàn màn hình) và bước 9 (phải sang trái, kéo chậm) đạt; 6 cột khi thu nhỏ, 4 cột khi mở.
- **Điều kiện tiên quyết:**
  - Tablet ngang, có trên 20 thể loại, một bài đang tạm dừng, trình phát ở chế độ cột bên.
- **Các bước thực hiện:**
  1. Mở **Search**, ghi lại số cột và thứ tự các thẻ.
  2. Kéo thật chậm `MiniPlayer` lên thành cột bên, dừng tay giữa chừng, rồi kéo hết.
  3. Kéo trình phát xuống để thu nhỏ. Vuốt nhanh lên xuống vài lần.
  4. Cuộn lưới xuống giữa rồi lặp lại bước 2 và 3. Làm lại khi đã cuộn tới cuối.
  5. Đổi sang dạng danh sách bằng nút góc phải, lặp lại bước 2 và 3.
  6. Lặp lại bước 1 đến 3 với tablet dọc.
  7. Chuyển trình phát sang toàn màn hình rồi về cột bên.
  8. Khi trình phát đang mở ở cột bên, sang tab khác rồi quay lại **Search**, sau đó thu nhỏ trình phát.
  9. Lặp lại bước 2 và 3 với ngôn ngữ viết từ phải sang trái.
- **Kết quả kỳ vọng:**
  - Galaxy Tab S10 Ultra nằm ngang: 6 cột khi trình phát thu nhỏ, 4 cột khi mở ở cột bên. Nằm dọc: 4 và 2 cột.
  - Khi kéo, từng thẻ trượt liên tục theo tay từ chỗ cũ sang chỗ mới; dừng tay thì thẻ dừng, kéo ngược thì thẻ quay lại. Không thẻ nào nhảy cóc, biến mất hay chớp, kể cả ở khung hình đầu và cuối. Kéo chậm thì các thẻ có thể đè lên nhau ở giữa đường (đã thử kiểu mờ dần, bỏ vì khung bị trống giữa chừng).
  - Cách ngắt dòng của tên giữ nguyên; tên không bị cắt thành "…" giữa chừng.
  - Nút đổi dạng xem luôn bám mép phải của khung.
  - Bước 4: các thẻ đang xem vẫn còn trên màn hình; mở rồi đóng trình phát mà không cuộn thì về đúng chỗ cũ.
  - Bước 5: dạng danh sách luôn một cột, chỉ co giãn theo chiều ngang.
  - Bước 7, 8: không thấy lưới nhảy cột.
- **Kết quả (27/12/2026, Galaxy Tab S10 Ultra, bản release):**
  - Bước 1–4, 8 (nằm ngang): đạt; số cột 6 và 4, không khung hình nào nhảy hay trống, vị trí cuộn giữ đúng cả khi ở cuối danh sách. Bước 5: đạt ở trạng thái đầu và cuối.
  - Bước 6: số cột 4 và 2 đúng; mới xem trạng thái đầu và cuối.
  - Bước 7 và 9 chỉ mới đạt trên bản thử kiểu mờ dần, đã bỏ.
  - fps mở / thu nhỏ: bản cũ 120 / 112, quãng khựng dài nhất 43 ms; bản mới 119 / 119 (8 lượt), dài nhất 26 ms.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay 120 fps, lưu `TC-NEW-017.mp4`, xem lại từng khung hình.
  - **Đo đạc / Công cụ:** `dumpsys gfxinfo` khi mở và thu nhỏ trình phát ở màn Tìm kiếm, trên bản **release**, so với bản trước khi sửa.

---

### TC-NEW-018: Lưới thể loại hai cột trên điện thoại và cửa sổ nổi
- **Màn hình / Tính năng:** `GenreCategoriesGrid.kt`, `GenreTypography.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt trên máy ảo`; chưa thử điện thoại thật
- **Kết quả máy ảo (31/12/2026):** dọc, ngang, rộng 360 dp và phải sang trái đều đạt.
- **Điều kiện tiên quyết:**
  - Có thể loại tên dài như "Contemporary R&B", "Singer/Songwriter", "Electro Pop/Electro Rock".
- **Các bước thực hiện:**
  1. Mở **Search** trên điện thoại dọc rộng 360 dp và 411 dp.
  2. Trên tablet, mở app trong cửa sổ nổi rồi kéo cho hẹp nhất.
  3. Đổi sang dạng danh sách rồi về dạng lưới.
  4. Đặt cỡ chữ hệ thống 200 %.
  5. Đổi sang ngôn ngữ viết từ phải sang trái.
  6. Xoay ngang điện thoại.
  7. Nhấn giữ một thẻ để chọn, chọn thêm vài thẻ khác.
- **Kết quả kỳ vọng:**
  - Bước 1, 2: luôn hai cột, thẻ nằm ngang (tỉ lệ khoảng 1,6 : 1), thấy ít nhất bốn hàng trên điện thoại 411 x 915 dp.
  - Tên thể loại đọc được trọn vẹn, tối đa hai dòng, không đè lên biểu tượng tới mức khó đọc.
  - Bước 3: dạng danh sách vẫn một cột, mỗi thẻ cao 100 dp.
  - Bước 4: hai dòng chữ không bị cắt phía dưới.
  - Bước 6: số cột tăng theo bề rộng, thẻ không cao quá.
  - Bước 7: viền chọn và số thứ tự khớp với khung thẻ mới.
- **Kết quả (27/12/2026, Galaxy Tab S10 Ultra, bản release):** cửa sổ nổi rộng 360 dp: hai cột, tên đọc trọn vẹn. Các bước còn lại và điện thoại thật chưa thử.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Chụp từng bước, lưu `TC-NEW-018.png`.
- **Test tự động đi kèm:** `AdaptiveCardGridTest`.

---

### TC-NEW-019: Lưới Thư viện vừa với mọi cỡ màn hình
- **Màn hình / Tính năng:** Tab Bài hát và Album dạng lưới, trình phát dạng cột bên: `AdaptiveCardGrid.kt`, `LibrarySongsTab.kt`, `LibraryMediaTabs.kt`, `NowPlayingLayoutPolicy.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** cỡ máy tính bảng ngang và dọc: cuộn tới cuối danh sách, mở album khi trình phát ở cạnh bên rồi quay lại đều đạt.
- **Điều kiện tiên quyết:**
  - Trên 60 bài hát có ảnh bìa, một bài đang tạm dừng.
- **Các bước thực hiện:**
  1. Mở **Library**, tab Bài hát, dạng lưới. Ghi lại số cột khi trình phát thu nhỏ.
  2. Kéo thật chậm `MiniPlayer` lên, dừng tay giữa chừng, rồi kéo hết. Ghi lại số cột. Kéo xuống để thu nhỏ.
  3. Cuộn xuống giữa rồi tới cuối danh sách, mỗi lần lặp lại bước 2.
  4. Khi trình phát đang mở, đổi sang dạng danh sách rồi về dạng lưới, sau đó thu nhỏ trình phát.
  5. Lặp lại bước 1 đến 3 ở tab Album. Mở một album rồi quay lại.
  6. Lặp lại bước 1 và 2 với từng cỡ màn hình trong bảng dưới (máy ảo: `wm size`, `wm density 320`).
  7. Kéo thật chậm `MiniPlayer` lên rồi xuống ở tab Bài hát và tab Album, nhìn mép dưới của ảnh bìa trên từng thẻ.
- **Kết quả kỳ vọng:**

| Cỡ màn hình (dp) | Số cột khi thu nhỏ | Số cột khi mở |
| :--- | :--- | :--- |
| 14,6 inch ngang (1480 x 924) | 6 | 4 |
| 14,6 inch dọc (924 x 1480) | 4 | 2 |
| 10–11 inch ngang (1280 x 800, 1152 x 720) | 5 | 3 |
| 10–11 inch dọc (800 x 1280) | 3 | trình phát toàn màn hình |
| 8,7 inch ngang (960 x 600) | 4 | 2 |
| 8,7 inch dọc (600 x 960) | 2 | trình phát toàn màn hình |
| Điện thoại dọc (360 x 800, 411 x 915) | 2 | trình phát toàn màn hình |

  - Khi kéo, từng thẻ trượt theo tay; không thẻ nào nhảy cóc hay biến mất.
  - Bước 3: mở rồi thu nhỏ mà không cuộn thì về đúng chỗ cũ.
  - Bước 4: danh sách không nhảy sang chỗ khác.
  - Bước 7: ảnh bìa hoà liền vào nền thẻ, không lúc nào có vệt kẻ ngang ở mép dưới ảnh.
- **Kết quả (27/12/2026, máy ảo Android, bản release, 12 bài hát):**
  - Bước 1, 2 (1280 x 800) và số cột ở mọi cỡ trong bảng, trừ 924 x 1480: đạt.
  - Bước 5: số cột đúng; chưa kéo chậm.
- **Kết quả (27/12/2026, Tab S10 Ultra, cùng bản release):**
  - Bước 1, 2: đạt, 6 cột khi thu nhỏ và 4 cột khi mở; không thẻ nào nhảy hay mất trong các khung hình đã xem.
  - Bước 3: đạt ở giữa danh sách; chưa thử ở cuối danh sách.
  - Bước 4: đạt.
  - Bước 5: số cột và chỗ đang cuộn đúng; chưa kéo chậm, chưa mở album rồi quay lại.
  - Bước 6, dựng dọc (924 x 1480): đạt, 4 cột khi thu nhỏ và 2 cột khi mở.
  - Độ mượt ở tab Bài hát (8 lượt): mở 120 fps, thu nhỏ 117 fps, khoảng hở dài nhất 23 ms.
- **Gợi ý quay video & đo hiệu năng (R2):**
  - **Quay video:** Quay 120 fps bước 2 trên bản **release**, lưu `TC-NEW-019.mp4`.
  - **Đo đạc / Công cụ:** `dumpsys gfxinfo` khi mở và thu nhỏ trình phát ở Thư viện.
- **Test tự động đi kèm:** `AdaptiveCardGridTest`, `NowPlayingLayoutPolicyTest`, `AdaptiveLayoutTest`.
- **Kết quả (27/12/2026, máy ảo Android, bản release):**
  - Bước 7: đạt ở 5 vị trí giữ tay trên mỗi tab, chỉ với 2 ảnh bìa mẫu.
- **Kết quả (27/12/2026, Tab S10 Ultra, bản release dựng 03:59):**
  - Bước 7: đạt, giữ tay ở 3 vị trí trên mỗi tab, không thấy vệt ngang.
  - Độ mượt ở tab Album (5 lượt): mở 120 fps, thu nhỏ 119 fps, khoảng hở dài nhất 18 ms.

---

### TC-NEW-020: Tiêu đề và cụm ảnh ở Trang chủ khi kéo trình phát
- **Màn hình / Tính năng:** Trang chủ trên máy tính bảng, "Tuyển tập của bạn": `HomeScreen.kt`, `AlbumArtCollage.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** bước 4 (đủ 4 kiểu ghép ảnh, trình phát mở và thu nhỏ) và kéo chậm khi dựng dọc máy đạt: tiêu đề luôn 2 dòng, đủ 5 khối ảnh.
- **Điều kiện tiên quyết:**
  - Máy tính bảng để ngang, có một bài đang tạm dừng, trình phát dạng cột bên.
- **Các bước thực hiện:**
  1. Mở **Trang chủ**, trình phát đang mở. Ghi lại số dòng của tiêu đề.
  2. Kéo thật chậm trình phát xuống hết, rồi kéo lên hết.
  3. Nhìn đáy của 5 khối ảnh, lúc đứng yên và lúc đang kéo.
  4. Đổi từng kiểu xếp ảnh trong **Cài đặt**, lặp lại bước 3.
  5. Lặp lại bước 1 đến 3 khi dựng dọc máy, và bước 3 trên điện thoại.
- **Kết quả kỳ vọng:**
  - Tiêu đề giữ nguyên số dòng và chỗ ngắt dòng, chỉ lớn lên hoặc nhỏ lại đều theo tay.
  - Dòng phụ, nút trộn bài và cụm ảnh trôi liền mạch, không nhảy.
  - Không khối ảnh nào bị xén phẳng; cụm ảnh không đè lên phần bên cạnh.
- **Kết quả (27/12/2026, máy ảo Android, bản release):**
  - Bước 1 đến 3 (1480 x 924, tiếng Việt): đạt, tiêu đề luôn 2 dòng, đủ 5 khối ảnh.
  - Bước 5: điện thoại 411 x 915 hiện đủ hình; chưa kéo khi dựng dọc máy tính bảng.
  - Chưa thử: bước 4.
- **Kết quả (27/12/2026, Tab S10 Ultra, bản release dựng 03:59):**
  - Bước 1 đến 3: đạt.
  - Độ mượt ở Trang chủ (5 lượt): mở 121 fps, thu nhỏ 119 fps, khoảng hở dài nhất 20 ms.
  - Chưa thử: bước 4, và bước 5 khi dựng dọc máy.

---

### TC-NEW-021: Chuyển trang không đè lên thanh điều hướng
- **Màn hình / Tính năng:** Chuyển trang trên máy tính bảng: `MainActivity.kt`, `Transitions.kt`, `AppNavigation.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** album và thể loại, vuốt cạnh dừng giữa chừng, bấm Trang chủ, Cài đặt, Thư viện từ trang album đều đạt.
- **Điều kiện tiên quyết:**
  - Máy tính bảng để ngang, có thanh điều hướng bên trái, trình phát dạng cột bên đang mở.
- **Các bước thực hiện:**
  1. Ở **Trang chủ** mở **Thống kê nghe nhạc**, rồi bấm nút quay lại.
  2. Ở **Tìm kiếm** mở một thể loại, rồi quay lại. Làm tương tự với một album ở **Thư viện**.
  3. Quay lại bằng cử chỉ vuốt cạnh, kéo chậm và dừng giữa chừng.
  4. Đang ở trang chi tiết, bấm từng mục trên thanh điều hướng.
  5. Lặp lại bước 1 đến 4 khi trình phát thu nhỏ, và bước 1, 2 trên điện thoại.
- **Kết quả kỳ vọng:**
  - Thanh điều hướng luôn hiện đủ, không trang nào vẽ đè lên.
  - Không có gì ló ra ở mép phải trình phát.
  - Trang cũ mờ hẳn rồi trang mới mới hiện rõ, hai trang không chồng chữ lên nhau.
  - Trên điện thoại, hiệu ứng chuyển trang như cũ.
- **Kết quả (27/12/2026, máy ảo Android, bản release):**
  - Bước 1, bước 2 với thể loại (trình phát đang mở): đạt.
  - Chưa thử: album ở bước 2, bước 3, bước 4, bước 5.
- **Kết quả (27/12/2026, Tab S10 Ultra, bản release dựng 03:59):**
  - Bước 1, 2, 3: đạt.
  - Bước 4: đạt với mục Trang chủ, bấm từ trang chi tiết album; các mục khác chưa thử.
  - Chưa thử: bước 5.

---

## Kết quả chạy 26/12/2026

**Thiết bị:** tablet Samsung 1848 x 2960 (bản release) và máy ảo Android giả lập cỡ điện thoại 1080 x 2340 và cỡ tablet 2960 x 1848. Các bước cần bàn phím ảo chạy trên máy ảo, vì bàn phím Samsung tự ẩn khi đang chiếu màn hình lên máy tính. Không quay video riêng cho từng case.

**Lỗi tìm ra khi chạy, đã sửa và thử lại đạt:**

| Case | Lỗi | Cách sửa |
| :--- | :--- | :--- |
| `TC-NEW-002` | Xoay từ ngang sang dọc trong Cài đặt thì màn hình vẫn giữ bố cục hai cột cũ | `SettingsAdaptiveScreen` cập nhật lại bố cục mỗi khi số cột đổi |
| `TC-NEW-007` | Hộp tìm lời bài hát và tìm lời thủ công trải hết chiều ngang tablet | `FetchLyricsDialog` dùng chung giới hạn 560 dp |
| `TC-NEW-008` | Điện thoại nằm ngang: hàng CONTROLS / DEVICES trong bảng thiết bị bị ép dẹt | `CastBottomSheet` giữ nguyên chiều cao hàng tab, phần trên cuộn được |
| `TC-NEW-010` | Ngôn ngữ viết từ phải sang trái: cột danh sách Cài đặt sai bề rộng | Mốc chia cột tính từ cạnh phải |
| `TC-NEW-010` | Tablet dọc: bảng chọn lệch 40 dp so với card | Bảng luôn canh theo card, kể cả khi chỉ có một cột |
| `TC-NEW-013` | Chạm đúp Search lần đầu sau khi mở app không bật bàn phím | `PlayerViewModel` giữ sự kiện cho tới khi màn Search mở; có test tự động |
| `TC-NEW-013` | Cỡ chữ 200 %: nhãn trên thanh bên trái bị ngắt giữa từ | Nhãn tự thu nhỏ để vừa một dòng |

**Chưa chạy được:**
- `TC-NEW-009` bước 5 (âm lượng thiết bị Cast): TV đang bận.
- `TC-NEW-011`: bảng chọn model AI, cần khóa API.
- `TC-NEW-004`, `TC-NEW-013`: chưa nghe TalkBack thật; chỉ kiểm tra thông tin trợ năng của từng mục.
- `TC-NEW-014`: chưa thử DeX.

**Ghi chú:** khi bàn phím mở trên tablet ngang, hộp tìm lời thủ công vẫn dùng được hai ô nhập và nút Search, nhưng các nút bên dưới bị bàn phím che cho tới khi đóng bàn phím.

---

### TC-NEW-022: Chuyển trang theo quy chuẩn mới (đợt 1)
- **Màn hình / Tính năng:** Mọi lần chuyển trang: `AppMotion.kt`, `Transitions.kt`, `AppNavigation.kt`, `NavControllerExtensions.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`; chưa thử trên điện thoại thật
- **Kết quả máy ảo (31/12/2026):** vuốt cạnh để quay lại đạt.
- **Điều kiện tiên quyết:**
  - Bản release. Bật điều hướng bằng cử chỉ. Có một bài đang tạm dừng.
- **Các bước thực hiện:**
  1. **Trang chủ** → **Thống kê nghe nhạc** → bấm nút Quay lại trên màn hình.
  2. **Thư viện** → mở một album → bấm **Trang chủ** trên thanh điều hướng.
  3. Mở một album, rồi lần lượt bấm **Tìm kiếm** và **Thư viện** trên thanh điều hướng.
  4. Quay lại **Thư viện** đang mở album (mục vừa rời đi), rồi quay lại bằng nút và bằng cử chỉ.
  5. Từ một trang chi tiết, vuốt cạnh thật chậm, dừng giữa chừng rồi huỷ. Vuốt lần nữa và thả để quay lại.
  6. Bấm nhanh qua lại các mục trên thanh điều hướng.
  7. Lặp lại trên điện thoại; thêm bước mở album từ lưới rồi quay lại.
- **Kết quả kỳ vọng:**
  - Bước 1: quay lại là ảnh gương của mở; trang cũ mờ hết rồi trang trước mới hiện, không trang nào trượt đè lên trang kia.
  - Bước 2, 3: luôn mờ dần tại chỗ, không trượt ngang.
  - Bước 4: vẫn trượt như một lần quay lại thật.
  - Bước 5: trang bám theo tay suốt lúc kéo; huỷ thì về đúng chỗ cũ.
  - Bước 6: không kẹt, không màn trắng.
  - Bước 7: trên điện thoại ảnh bìa vẫn phóng ra và thu về đúng thẻ.
- **Kết quả (27/12/2026, Tab S10 Ultra, bản release dựng 04:35):**
  - Bước 1 đến 6: đạt, không văng ứng dụng.
  - Độ mượt: Trang chủ ↔ Thống kê 770 khung, giật 1,04 %; thanh điều hướng 1000 khung, giật 0,10 %.
- **Kết quả (27/12/2026, máy ảo Android cỡ điện thoại, cùng bản):**
  - Mở album từ lưới rồi quay lại, mở Cài đặt rồi quay lại, đổi mục trên thanh dưới: đạt.
  - Chưa thử: vuốt cạnh để quay lại; điện thoại thật.
- **Kết quả (29/12/2026, cửa sổ nổi cỡ điện thoại 411 dp trên Tab S10 Ultra, bản release dựng 14:18):**
  - Mở và quay lại Cài đặt, đổi mục trên thanh dưới, mở album từ lưới rồi quay lại, vuốt cạnh (huỷ và quay lại): đạt.
  - Lỗi thấy khi thử, đã sửa và thử lại đạt: giữ tay giữa chừng ở trang album thì ảnh bìa nằm trên nền trống; giờ Thư viện hiện mờ phía sau (`containerTransformBackGestureEnter`).
  - Độ mượt: đổi mục 2260 khung, mở album 1704 khung, đều giật 0 %.


---

### TC-NEW-023: Đổi nội dung trong màn theo quy chuẩn mới (đợt 2)
- **Màn hình / Tính năng:** `ContentTransitions.kt`; Tìm kiếm, Tạo danh sách phát, Điền nhanh thể loại, Thư mục, Lời bài hát, Thiết lập ban đầu, các hộp thoại phủ kín màn hình
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt trên máy ảo`; chưa thử điện thoại thật
- **Kết quả máy ảo (31/12/2026):** Thiết lập ban đầu và Điền nhanh thể loại đạt. Màn lời bài hát không có nút yêu thích nên bỏ phần đó.
- **Điều kiện tiên quyết:**
  - Bản release. Có bài có lời chạy theo nhạc, bài chỉ có lời thường và bài không có lời. Có thư mục lồng nhau.
- **Các bước thực hiện:**
  1. **Tìm kiếm**: gõ từ khoá có kết quả, gõ tiếp thành từ khoá không có kết quả, rồi xoá hết.
  2. **Thư viện** → **Danh sách phát** → tạo mới → đổi kiểu bìa → bấm sang bước chọn bài → quay lại → đóng.
  3. Vừa mở lại ứng dụng: **Thư viện** → **Danh sách phát** → **Thư mục**; mở hai cấp thư mục rồi quay lại từng cấp.
  4. Ở một thẻ bất kỳ trong **Thư viện**, giữ một bài để chọn, rồi bỏ chọn.
  5. Mở bảng **Lời bài hát** cạnh trình phát và toàn màn hình; chuyển bài; bấm yêu thích khi đang xem lời; đổi giữa lời chạy và lời thường.
  6. Đổi qua lại giữa **Hàng đợi** và **Lời bài hát** trong bảng cạnh trình phát.
  7. Mở **Sửa thông tin bài hát** rồi đóng mà không lưu.
  8. Trên máy mới cài: chạy hết phần **Thiết lập ban đầu**.
- **Kết quả kỳ vọng:**
  - Bước 1: không hiện "Không tìm thấy" khi còn đang gõ; nội dung cũ mờ hết rồi nội dung mới mới hiện.
  - Bước 2: đổi bước thì hai trang trượt sát nhau theo hướng; tiêu đề và bìa mờ cũ hiện mới.
  - Bước 3: mở và quay lại đối xứng; thư mục đang rời đi giữ nguyên danh sách của nó; không nháy "Không tìm thấy thư mục nào", nút "Mới" không đổi thành "Trộn bài" khi mờ đi.
  - Bước 4, 6: mờ dần tại chỗ, không trượt.
  - Bước 5: mở và đóng lời thì chữ không đè lên ảnh bìa; bài mới mở đúng dòng đang hát; bấm yêu thích không làm đầu trang nháy.
  - Bước 7: hộp thoại trượt hẳn từ dưới lên và hạ xuống, không lẫn với màn phía sau, không giật.
  - Bước 8: chữ "Bước n" mờ cũ hiện mới, nút tiếp theo đổi biểu tượng êm.
- **Test tự động:** `SearchStateHolderTest`.
- **Kết quả (27/12/2026, Tab S10 Ultra, bản release dựng 05:03 đến 22:55):**
  - Đạt: bước 1 đến 4, bước 6, bước 7; bước 5 trừ phần bấm yêu thích. Không văng ứng dụng.
  - Lỗi thấy khi thử, đã sửa và thử lại đạt: nút "Mới" đổi thành "Trộn bài" khi mờ đi; thẻ Thư mục nháy "Không tìm thấy thư mục nào"; chữ lời đè lên ảnh bìa khi mở, đóng lời; hộp thoại phủ kín lẫn với màn phía sau lúc mở.
  - Độ mượt: mở, đóng lời 778 khung, giật 1,03 %; thư mục 2786 khung, giật 0 %; hộp tạo danh sách phát 604 khung, giật 1,32 %.
  - Chưa thử: bước 8, Điền nhanh thể loại, bấm yêu thích khi đang xem lời, điện thoại.
- **Kết quả (29/12/2026, cửa sổ nổi cỡ điện thoại 411 dp trên Tab S10 Ultra):**
  - Bước 1, 2, 3, 7: đạt. Bước 5: mở, đóng lời và vuốt sang bài khác đạt.


---

### TC-NEW-024: Hiệu ứng nhỏ dùng giá trị chung (đợt 3)
- **Màn hình / Tính năng:** `AppMotion.kt`, `scripts/check-standards.sh` và mọi hiệu ứng nhỏ trong app
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt trên máy ảo`; chưa thử điện thoại thật
- **Kết quả máy ảo (31/12/2026):** bước 7 và chọn nhiều album đạt.
- **Điều kiện tiên quyết:**
  - Bản release. Có album nhiều bài, hàng đợi có ít nhất 5 bài.
- **Các bước thực hiện:**
  1. Chạy `scripts/check-standards.sh`. Thêm thử `tween(250)`, `spring(...)` và một `AnimatedContent` thiếu `transitionSpec` rồi chạy lại.
  2. **Thư viện**: giữ một bài, một album để chọn; kéo thanh cuộn bên phải; mở bảng sắp xếp và đổi chiều.
  3. Mở trang nghệ sĩ: mở và đóng một album trong danh sách; kéo lưng chừng đầu trang rồi thả.
  4. Hàng đợi: kéo đổi chỗ một bài, vuốt một bài sang trái rồi hoàn tác.
  5. Trình phát: tạm dừng, phát lại, kéo thanh nhạc, xem lời đang chạy.
  6. **Cài đặt**: bật và tắt một công tắc; kéo lưng chừng đầu trang rồi thả; bật và tắt ReplayGain.
  7. **Cài đặt** → chuyển bài: bật và tắt chuyển tiếp mượt.
- **Kết quả kỳ vọng:**
  - Bước 1: lần đầu 0 lỗi; lần sau báo đúng ba lỗi vừa thêm.
  - Bước 2 đến 7: mọi thứ chuyển động như trước hoặc gọn hơn, không vọt quá đích, không nháy, không văng.
- **Kết quả (27/12/2026, Tab S10 Ultra, bản release dựng 23:17):**
  - Đạt: bước 1; bước 2 với bài hát; bước 3, đầu trang co giãn thử ở màn Thống kê; bước 4; bước 5; bước 6. Không văng ứng dụng.
  - Độ mượt: mở, đóng hàng đợi 2288 khung; lời bài hát 2306 khung; chọn bài 1556 khung; đổi thẻ Thư viện 1452 khung; tất cả giật 0 %.
  - Chưa thử: bước 7, chọn album, điện thoại.
  - Thấy khi thử, có từ trước đợt 3, sửa ở `TC-NEW-025`: trên máy tính bảng, mỗi lần trang nghệ sĩ hiện ra thì trình phát cạnh bên tự thu nhỏ (`collapsePlayerSheet()` trong `ArtistDetailScreen`).
- **Kết quả (29/12/2026, cửa sổ nổi cỡ điện thoại 411 dp trên Tab S10 Ultra):**
  - Hàng đợi, danh sách bài, bảng tuỳ chọn bài hát: đạt.


---

### TC-NEW-025: Trình phát cạnh bên vẫn mở khi vào trang nghệ sĩ và album
- **Màn hình / Tính năng:** `ArtistDetailScreen`, `PlayerArtistNavigationEffect`, `PlayerAlbumNavigationEffect`, `PlayerViewModel`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Các bước thực hiện:**
  1. Máy tính bảng ngang, trình phát mở cạnh bên: **Thư viện** → **Nghệ sĩ** → mở một nghệ sĩ.
  2. Bấm **Trang chủ** rồi bấm lại **Thư viện** (trang nghệ sĩ vẫn đang mở).
  3. Bấm tên nghệ sĩ, rồi bấm ảnh bìa album trong trình phát cạnh bên.
  4. Phóng trình phát ra toàn màn hình rồi bấm tên nghệ sĩ.
  5. Điện thoại: mở trình phát toàn màn hình, bấm tên nghệ sĩ và ảnh bìa album.
- **Kết quả kỳ vọng:**
  - Bước 1 đến 3: trình phát vẫn mở cạnh bên, trang mới hiện bên trái.
  - Bước 4: trình phát về lại cạnh bên, không thu thành thanh nhỏ.
  - Bước 5: trình phát thu xuống rồi trang mới hiện, như trước.
- **Kết quả (27/12/2026, máy ảo Android cỡ điện thoại, bản release dựng 23:50):**
  - Bước 5: đạt.
- **Kết quả (29/12/2026, Tab S10 Ultra, cùng bản):**
  - Bước 1 đến 4: đạt, không văng ứng dụng.

---

### TC-NEW-026: Mép ảnh bìa và viền thẻ không nháy
- **Màn hình / Tính năng:** `AdaptiveCardGrid.kt`, `CardState.kt`; thẻ bài hát, album, thể loại, danh sách phát và kết quả tìm kiếm
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** chọn thể loại ở dạng lưới, dạng danh sách và bước 4 đạt, xem từng khung hình không có vệt nháy.
- **Các bước thực hiện:**
  1. Máy tính bảng ngang, **Thư viện** → **Album** dạng lưới: kéo thanh nhạc nhỏ lên xuống thật chậm. Lặp lại ở **Bài hát** dạng lưới và **Tìm kiếm** → thể loại.
  2. **Bài hát** dạng lưới: bấm qua lại giữa hai bài.
  3. Giữ một bài, một album, một thể loại để chọn, rồi bỏ chọn. Lặp lại ở dạng danh sách.
  4. **Cài đặt** → **Giao diện** → kiểu bảng màu: chọn qua lại vài kiểu.
- **Kết quả kỳ vọng:**
  - Bước 1: không có vệt sáng dọc hay ngang ở mép ảnh bìa trong suốt lúc kéo.
  - Bước 2 đến 4: viền hiện dần và mờ dần với độ dày không đổi; không dày lên rồi co lại, không loé lại sau khi đã mất.
- **Kết quả (29/12/2026, Tab S10 Ultra, bản release dựng 23:54):**
  - Bước 1: đạt với album; đo 300 khung ở 3 mép thẻ, không khung nào có vệt sáng dọc. Kéo thanh nhạc 1050 khung, giật 0,10 %.
  - Bước 2 (đổi bài lúc đang tạm dừng) và chọn, bỏ chọn một bài: đạt. Viền luôn dày 4 px, chỉ sáng dần hoặc mờ dần một chiều.


---

### TC-NEW-027: Thanh thẻ Thư viện dạng nút nối liền
- **Màn hình / Tính năng:** `ConnectedTab.kt`, `LibraryScreen.kt`
- **Loại:** `UI`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** bước 3 và bước 4 đạt.
- **Các bước thực hiện:**
  1. Mở **Thư viện** trên máy tính bảng ngang, dọc và trên điện thoại (hoặc cửa sổ nổi).
  2. Bấm lần lượt từng thẻ, rồi vuốt trang để đổi thẻ.
  3. Bấm nút bút chì ở cuối thanh, đổi thứ tự thẻ rồi quay lại.
  4. Đổi giao diện sáng/tối; đặt cỡ chữ lớn nhất; đổi sang một ngôn ngữ viết từ phải sang trái.
- **Kết quả kỳ vọng:**
  - Các thẻ nằm sát nhau (khe 3 dp); hai đầu thanh bo tròn, góc giữa hai thẻ bo nhỏ 8 dp; thẻ đang chọn là viên thuốc màu chính.
  - Đổi thẻ thì góc biến hình êm, các thẻ khác không xê dịch.
  - Chữ viết hoa chữ đầu, không bị cắt; thẻ đang chọn luôn cuộn vào tầm nhìn.
- **Kết quả (29/12/2026, Tab S10 Ultra, bản release dựng 23:54, và cửa sổ nổi cỡ điện thoại):**
  - Bước 1, bấm đổi thẻ ở bước 2: đạt.


---

### TC-NEW-028: Bố cục mới của màn Tìm kiếm
- **Màn hình / Tính năng:** `SearchScreen.kt`, `GenreCategoriesGrid.kt`
- **Loại:** `UI`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** bấm đúp mục Tìm kiếm mở bàn phím; bước 5 đạt.
- **Các bước thực hiện:**
  1. Mở **Tìm kiếm** trên điện thoại (hoặc cửa sổ nổi) và máy tính bảng ngang, dọc.
  2. Bấm nút đổi lưới / danh sách ở hàng tiêu đề, hai lần.
  3. Gõ từ khoá rồi xoá hết; bấm đúp mục **Tìm kiếm** trên thanh điều hướng.
  4. Kéo thanh nhạc nhỏ lên xuống ở máy tính bảng; cuộn lưới xuống rồi kéo lại.
  5. Xoay điện thoại ngang; đặt cỡ chữ lớn nhất.
- **Kết quả kỳ vọng:**
  - Từ trên xuống: tiêu đề "Tìm kiếm", ô tìm kiếm rộng bằng lưới (tối đa 720 dp trên máy tính bảng), rồi đến lưới thể loại.
  - Màu, thẻ, biểu tượng và số cột giữ nguyên như trước. Nút Cài đặt trên điện thoại nằm cùng hàng tiêu đề.
  - Nút đổi lưới / danh sách mờ đi khi đang tìm và hiện lại khi xoá hết chữ.
  - Thẻ vẫn trượt đúng chỗ khi kéo trình phát, không lệch hàng.
  - Điện thoại nằm ngang không có tiêu đề, ô tìm kiếm và các nút chung một hàng.
- **Kết quả (29/12/2026, Tab S10 Ultra, bản release dựng 23:54, và cửa sổ nổi cỡ điện thoại):**
  - Bước 1, 2, 4, gõ và xoá từ khoá ở bước 3: đạt.


---

### TC-NEW-029: Mở album từ thẻ trên điện thoại
- **Màn hình / Tính năng:** `SharedHeroTransitions.kt`, `AppNavigation.kt`, `AlbumDetailScreen.kt`, `ScreenWrapper.kt`
- **Loại:** `UX-EDGE`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`; trên điện thoại thật mới thử một thẻ album
- **Kết quả máy ảo (31/12/2026):** bước 7 đạt; mở album từ kết quả Tìm kiếm và vuốt quay lại cũng đạt.
- **Kết quả điện thoại thật (31/12/2026, Galaxy S25 Ultra):** mở và đóng album từ thẻ khi không có bài nào (bước 6) đạt. Mở, đóng album 294 khung, giật 4,42 %.
- **Điều kiện tiên quyết:**
  - Điện thoại hoặc cửa sổ nổi cỡ điện thoại, bản release, **Thư viện** → **Album** dạng lưới.
- **Các bước thực hiện:**
  1. Bấm một thẻ album ở mỗi góc lưới, và một thẻ đang bị cắt một phần ở đáy. Bấm nút Quay lại trên màn hình.
  2. Mở album rồi bấm quay lại ngay khi trang còn đang lớn lên.
  3. Mở album, cuộn danh sách bài cho đầu trang thu gọn, rồi quay lại.
  4. Vuốt cạnh thật chậm, giữ tay giữa chừng, huỷ; vuốt lần nữa và thả.
  5. Mở album → tên nghệ sĩ trong menu bài hát → quay lại album → quay lại Thư viện.
  6. Mở album khi thanh nhạc nhỏ đang hiện và khi không có bài nào.
  7. Mở album từ **Tìm kiếm** và từ **Album** dạng danh sách.
  8. Máy tính bảng: mở album từ lưới rồi quay lại.
- **Kết quả kỳ vọng:**
  - Bước 1: chính tấm thẻ lớn dần thành cả trang trong 450 ms, giữ góc bo tới gần cuối; ảnh bìa lớn theo, không nhảy khung; tên và danh sách bài hiện dần ở phần sau. Lưới phía sau đứng yên, không mờ, không tối. Đóng trong 300 ms, thu về đúng thẻ, chữ trên thẻ không nháy.
  - Bước 2 đến 4: chuyển động nối tiếp từ vị trí đang có, không giật, không kẹt; huỷ thì về đủ trang.
  - Bước 5: album → nghệ sĩ và quay lại vẫn trượt trang thường; lần quay lại cuối thu về thẻ.
  - Bước 7: trượt trang thường. Bước 8: giống hệt trước khi sửa.
- **Kết quả (29/12/2026, Tab S10 Ultra, bản release dựng 23:54, cửa sổ nổi cỡ điện thoại):**
  - Bước 1 đến 5, bước 8: đạt, không văng. Mở, đóng album 606 khung, giật 0,83 %.
  - Lỗi thấy khi thử trên máy ảo, đã sửa và thử lại đạt: trang và thẻ chồng lệch thành hai hình ở cuối lúc đóng; đường kẻ mảnh dưới ảnh bìa; chữ tan chậm lúc đóng.

---

### TC-NEW-030: Menu sắp xếp lại thẻ thư viện trên máy tính bảng
- **Màn hình / Tính năng:** `ReorderTabsSheet.kt`, `PaneBottomSheet.kt`, `LibraryScreen.kt`
- **Loại:** `UI`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** màn hình dọc, kéo dòng lên đầu, vuốt xuống để đóng (không lưu) và bước 5 (cỡ chữ 200%, cửa sổ cao 500 dp) đạt.
- **Các bước thực hiện:**
  1. Máy tính bảng ngang, **Thư viện** → nút bút chì, khi trình phát thu nhỏ và khi mở cạnh bên. Lặp lại ở màn hình dọc.
  2. Kéo tay nắm bên phải một dòng lên đầu, xuống cuối danh sách; bấm **Xong**, rồi mở lại menu.
  3. Đổi thứ tự rồi đóng bằng cách bấm ra ngoài, vuốt xuống, và nút quay lại.
  4. Bấm **Đặt lại**, huỷ; bấm lần nữa và đồng ý.
  5. Đặt cỡ chữ lớn nhất, cửa sổ thấp.
  6. Điện thoại: mở cùng menu.
  7. **Cài đặt** → **Giao diện** → mở một menu có bảng trượt từ đáy.
- **Kết quả kỳ vọng:**
  - Bước 1: bảng rộng tối đa 480 dp, cao vừa đủ 6 dòng, nằm giữa khung Thư viện; không che thanh thẻ và trình phát.
  - Bước 2: dòng đang kéo thành viên thuốc màu nổi; thứ tự được lưu, thanh thẻ đổi theo. Bước 3: không lưu.
  - Bước 5: danh sách cuộn được, hai nút luôn thấy.
  - Bước 6, 7: giống trước khi sửa.
- **Kết quả (30/12/2026, Tab S10 Ultra ngang, bản release dựng 00:41):**
  - Bước 1 ở màn hình ngang, bước 2, đóng bằng cách bấm ra ngoài và nút quay lại ở bước 3, bước 4, 6, 7: đạt. Không văng ứng dụng.
  - Thấy khi thử, đã sửa ở bản dựng 01:07, chưa xem lại vì máy khoá: dòng đang kéo bị cắt nửa trên khi lên sát đầu danh sách.

### TC-NEW-031: Đổi vị trí bài hát và nút ba chấm trong khung Sắp phát của máy tính bảng
- **Màn hình / Tính năng:** `TabletNowPlayingSidePanel.kt`, `QueueReorder.kt`, `QueueBottomSheet.kt`
- **Loại:** `FUNC`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`; cỡ điện thoại mới thử bằng cửa sổ nhỏ trên máy tính bảng
- **Các bước thực hiện:**
  1. Máy tính bảng ngang, trình phát toàn màn hình, mở khung **Sắp phát**.
  2. Kéo tay nắm bên trái một bài chưa phát lên và xuống; kéo tới mép danh sách và giữ.
  3. Bấm chuyển bài để nghe đúng thứ tự mới; mở danh sách phóng to để so.
  4. Bấm nút ba chấm của bài đang phát và của một bài khác; không bấm **Xóa** vì nút này xoá tệp nhạc khỏi máy.
  5. Vuốt một bài sang trái để xoá, rồi hoàn tác. Vuốt danh sách để cuộn.
  6. Danh sách có hai lần cùng một bài: kéo bản thứ hai.
  7. Điện thoại và danh sách phóng to: lặp lại bước 2 và 5.
- **Kết quả kỳ vọng:**
  - Bước 1: bài đang phát và bài đã phát không có tay nắm, giống điện thoại.
  - Bước 2: dòng đang kéo có nền đặc, không lộ chữ của dòng bên dưới; thả ra không giật về chỗ cũ. Danh sách tự cuộn ở mép.
  - Bước 3: thứ tự phát, khung và danh sách phóng to khớp nhau.
  - Bước 4: mở menu của đúng bài đã bấm, không mở danh sách phóng to.
  - Bước 6: đúng bản được kéo đổi chỗ.
- **Kết quả 30/12/2026** (Tab S10 Ultra, ngang, nhạc tạm dừng):
  - Bước 1 đến 5 đạt; **Hoàn tác** đưa bài về đúng chỗ cũ.
  - Bước 6: thêm "JC Elton's" lần thứ hai, kéo bản thứ hai thì chỉ bản đó đổi chỗ.
  - Bước 7: cửa sổ cỡ điện thoại kéo, vuốt xoá và hoàn tác đều đạt; danh sách phóng to trên máy tính bảng kéo đạt.
  - Dòng đang kéo ban đầu bị chìm vào nền; đã làm sáng hơn (0,16 lên 0,28), cài lại và thấy rõ.
- **Test tự động:** `QueueReorderKeysTest`.

### TC-NEW-032: Cỡ chữ theo thang Material 3
- **Loại:** `UI`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt một phần`: còn quản lý preset và sửa danh sách phát ở bước 3
- **Kết quả máy ảo (31/12/2026):** tên bài rất dài, trang 5 dải tần còn lại, chọn thư mục, tạo danh sách phát, nhập bản sao lưu, thiết lập tiếng Đức ở 320 dp đạt. Bước 6 lộ vài chữ bị cắt, đã sửa (`TC-NEW-043`).
- **Các bước thực hiện:**
  1. Điện thoại, cỡ chữ hệ thống 100%: mở Thư viện, Tìm kiếm, Daily Mix, Mới nghe gần đây, Thống kê, một trang album và một trang nghệ sĩ.
  2. Phát một bài, xem trình phát thu nhỏ với tên bài ngắn và tên bài rất dài.
  3. Mở bộ chỉnh âm có 5 và 10 dải tần; mở quản lý preset, chọn thư mục, tạo và sửa danh sách phát, chọn mục khôi phục.
  4. Mở lời bài hát, chỉnh lệch thời gian.
  5. Xoá dữ liệu ứng dụng, đi hết màn hình thiết lập ban đầu. Lặp lại với tiếng Đức ở màn hình rộng 320 dp.
  6. Lặp lại bước 1 đến 4 với cỡ chữ 200%.
- **Kết quả 30/12/2026:** bước 1 và 4 đạt ở cửa sổ cỡ điện thoại (cỡ chữ 100%); trình phát thu nhỏ với tên ngắn và bộ chỉnh âm trang 5 dải đầu đạt. Trên máy tính bảng ngang, Thư viện, Tìm kiếm, Daily Mix, trang album và bộ chỉnh âm cũng đạt. Chưa thử tên bài rất dài, 5 dải tần còn lại, các hộp thoại ở bước 3, bước 5 và bước 6.
- **Kết quả kỳ vọng:**
  - Bước 1: tiêu đề không bị cắt chân chữ; ô tên thẻ ở Thư viện vẫn cao 52 dp và chữ nằm giữa.
  - Bước 2: tên bài và nghệ sĩ nằm giữa thanh, không chạm mép; tên dài vẫn chạy chữ.
  - Bước 3: nhãn của 10 dải tần không đè lên nhau.
  - Bước 5: lời chào không tràn khỏi màn hình.
  - Bước 6: vẫn đọc được nội dung chính; ghi lại chỗ bị cắt.

### TC-NEW-033: Khoảng cách thẻ cài đặt
- **Loại:** `UI`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** các trang Giao diện, Thư viện nhạc, Nghệ sĩ, Sao lưu và Crossfade đạt; bước 3 đạt sau khi sửa tên mục bị cắt.
- **Các bước thực hiện:**
  1. Điện thoại: mở Cài đặt, rồi mở lần lượt từng mục.
  2. Máy tính bảng ngang: mở Cài đặt ở dạng hai khung.
  3. Lặp lại bước 1 với cỡ chữ 200%.
- **Kết quả 30/12/2026:** trang chính và Quản lý nhạc ở cỡ điện thoại đạt, thẻ hai dòng đo trên ảnh khoảng 72 dp. Bước 2 hiển thị đúng ở mục Quản lý nhạc.
- **Kết quả kỳ vọng:**
  - Bước 1: thẻ hai dòng cao 72 dp, các thẻ cách nhau 2 dp; mô tả ở trang chính cùng cỡ 14 sp với các trang con.
  - Bước 2: danh sách mục bên trái giữ nguyên như trước.
  - Bước 3: thẻ tự cao lên, không cắt chữ.

### TC-NEW-034: Nút chọn thời gian ở màn Phát gần đây theo ngôn ngữ của ứng dụng
- **Màn hình / Tính năng:** `RecentlyPlayedRangeSelector.kt`, `RecentlyPlayedScreen.kt`
- **Loại:** `UI`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt một phần`: còn bước 4
- **Kết quả máy ảo (31/12/2026):** bước 3 đạt, hiện "Không có lượt phát nào trong hôm nay".
- **Các bước thực hiện:**
  1. Ngôn ngữ tiếng Việt: Trang chủ → **Phát gần đây**, vuốt ngang hàng nút chọn thời gian.
  2. Chọn lần lượt từng nút.
  3. Chọn một khoảng chưa có lượt phát nào.
  4. Lặp lại bước 1 với tiếng Anh.
- **Kết quả 30/12/2026** (Tab S10 Ultra, ngang): bước 1 và 2 đạt. Bước 3 chưa thử được vì khoảng nào cũng đã có lượt phát.
- **Kết quả kỳ vọng:**
  - Bước 1: thấy "Hôm nay", "Tuần này", "Tháng này", "Năm nay", "Mọi lúc", giống màn Thống kê.
  - Bước 2: danh sách đổi theo nút, nút đang chọn có biểu tượng và nền màu.
  - Bước 3: dòng báo trống dùng tên khoảng thời gian đã dịch, ví dụ "Không có lượt phát nào trong hôm nay".
  - Bước 4: tên nút như trước khi sửa.

### TC-NEW-035: Gom thể loại nhạc ở màn Tìm kiếm
- **Màn hình / Tính năng:** `GenreClassifier.kt`, `GenreCatalog.kt`, `GenreGuesser.kt`, `GenreDetailScreen.kt`, `MusicRepositoryImpl.kt`
- **Loại:** `Chức năng`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** thể loại tự tạo, loại trừ thư mục (Pop 15 → 10 bài), cỡ chữ 200% đạt. Bước 12: thư viện 5.083 bài, thẻ Pop 2.510 bài mở sau khoảng 1–2 giây, cuộn không văng.
- **Các bước thực hiện:**
  1. Mở **Tìm kiếm**, xem danh sách thẻ thể loại.
  2. Mở thẻ **Pop**, đếm bài; tìm một bài có nhãn "Pop/Rock; Pop".
  3. Mở thẻ **Dance & Electronic**, bấm từng nút lọc, đổi cách sắp xếp khi đang lọc, rồi bấm **Tất cả**.
  4. Khi đang lọc, bấm phát một bài rồi xem hàng đợi; quay lại và phát trộn.
  5. Mở menu ⋮ của bài có nhãn "Asian Music, K-Pop", bấm vào dòng Thể loại. Lặp lại với bài nhãn "House".
  6. Mở nút lọc **Đoán theo ca sĩ** (nếu có), rồi mở thẻ **Unknown**.
  7. Trong thẻ **Unknown**, dùng **Gán nhanh thể loại** với một thể loại tự tạo tên "House", rồi về Tìm kiếm.
  8. Nhấn giữ hai thẻ có chung bài, thêm cả hai vào hàng đợi.
  9. Chặn thư mục nhạc trong Cài đặt rồi mở lại thẻ Pop.
  10. Lặp lại bước 1 đến 3 ở cửa sổ cỡ điện thoại và với cỡ chữ 200%.
  11. Mở **Thống kê**, xem mục nghe theo thể loại.
  12. Mở một thẻ khi thư viện có 5.000 bài.
- **Kết quả kỳ vọng:**
  - Bước 1: mỗi thể loại một thẻ; không còn "Pop/Rock; Pop", "Asian Music", hay hai thẻ Hip Hop.
  - Bước 2: thấy bài đó trong Pop; thẻ Rock không có bài đó.
  - Bước 3: danh sách khớp số ghi trên nút, thứ tự đúng, **Tất cả** trả lại đủ bài.
  - Bước 4: hàng đợi chỉ có các bài đang lọc.
  - Bước 5: mở K-Pop; bài "House" mở Dance & Electronic với nút House đang chọn.
  - Bước 6: bài được đoán hiện ở cả thể loại đoán và Unknown; nhãn trong file không đổi.
  - Bước 7: ứng dụng không thoát đột ngột; có thẻ "House" riêng cho thể loại tự tạo.
  - Bước 8: mỗi bài chỉ vào hàng đợi một lần.
  - Bước 9: bài trong thư mục bị chặn không hiện.
  - Bước 10: hàng nút lọc vuốt ngang được, chữ không bị cắt.
  - Bước 11: các cách viết của một thể loại cộng chung một dòng.
  - Bước 12: trang mở mượt, không khựng thấy rõ.
- **Kết quả 30/12/2026 (Tab S10 Ultra):**
  - Đạt: bước 1, 2, 3, 4 (lọc rồi bấm phát, hàng đợi đúng 4 bài), 5, 6, 8 (Rock 3 bài và Dance & Electronic 147 bài, trùng 1, hàng đợi có 149), 11; cỡ điện thoại ở bước 10.
  - Bước 7: mở được cả hai màn Gán nhanh, chưa lưu thử.
  - Chưa chạy: thể loại tự tạo (bước 7), bước 9, cỡ chữ 200% (bước 10), bước 12.
  - Sửa sau khi thử: "Ringtone" và "Alert Tone" không còn là thẻ riêng; mở từ menu bài hát thì hàng nút tự cuộn tới nút đang chọn. Đã cài lại và thử đạt.
  - Còn lại: ở cỡ điện thoại, khi đầu trang đã thu, vuốt hàng nút từ sát mép phải bị thanh cuộn dọc nhận mất.

### TC-NEW-036: Thẻ thể loại xếp theo số bài
- **Màn hình / Tính năng:** `GenreCategoriesGrid.kt`, `MusicRepositoryImpl.getGenres`
- **Loại:** `Chức năng`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** bước 4: đổi một bài Blues sang Jazz, Jazz lên 4 bài và nhảy lên trước các thẻ 3 bài; bước 6 đạt.
- **Các bước thực hiện:**
  1. Mở **Tìm kiếm**, xem thứ tự thẻ và số bài ở góc dưới trái của thẻ.
  2. Mở lần lượt vài thẻ, so số bài trên thẻ với số bài trong trang.
  3. Chuyển sang dạng danh sách.
  4. Sửa thể loại của một bài rồi quay lại **Tìm kiếm**.
  5. Mở trình phát cạnh bên trên máy tính bảng, rồi thử cửa sổ cỡ điện thoại.
  6. Đặt cỡ chữ 200% và nhìn các thẻ có tên hai dòng.
- **Kết quả kỳ vọng:**
  - Bước 1: thẻ nhiều bài đứng trước, hai thẻ bằng nhau thì xếp theo tên, **Unknown** luôn ở cuối.
  - Bước 2: hai số bằng nhau, tính cả bài đoán theo ca sĩ.
  - Bước 3: danh sách cùng thứ tự, số bài không đè lên tên.
  - Bước 4: số bài và thứ tự cập nhật theo.
  - Bước 5 và 6: tên và số bài không đè lên nhau, không bị cắt.
- **Kết quả 30/12/2026 (Tab S10 Ultra):**
  - Đạt: bước 1, 2 (5 thẻ), 3, 5.
  - Chưa chạy: bước 4 (sửa thể loại của một bài), bước 6 (cỡ chữ 200%).

### TC-NEW-037: Thanh tìm kiếm ở tab Tìm kiếm và ở Cài đặt
- **Màn hình / Tính năng:** `SearchScreen.kt`, `SettingsAdaptiveScreen.kt`
- **Loại:** `Giao diện`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** giao diện tối, điện thoại nằm ngang, bước 3 và bước 4 đạt; đầu phải thanh tìm kiếm đi theo khung thẻ.
- **Các bước thực hiện:**
  1. So thanh ở tab **Tìm kiếm** với thanh ở **Cài đặt**, ở giao diện sáng và tối.
  2. Trên máy tính bảng, xem hai đầu thanh so với hai mép khung trắng chứa thẻ.
  3. Mở rồi đóng trình phát cạnh bên, nhìn đầu phải của thanh trong lúc chuyển động.
  4. Chuyển sang dạng danh sách.
  5. Gõ chữ, bấm nút xoá, rồi gõ lại và xem kết quả.
  6. Bấm đúp vào mục **Tìm kiếm** trên thanh điều hướng.
  7. Thử cửa sổ cỡ điện thoại, cả dọc và ngang.
- **Kết quả kỳ vọng:**
  - Bước 1: hai thanh cùng màu nền, màu biểu tượng, màu chữ gợi ý và đều không đổ bóng.
  - Bước 2 và 4: hai đầu thanh thẳng với hai mép khung trắng (trên điện thoại không có khung thì thẳng với thẻ).
  - Bước 3: thanh co lại và dài ra cùng lúc với khung trắng, không giật.
  - Bước 5: nút xoá nằm sát đầu phải của thanh, bấm là xoá hết chữ.
  - Bước 6: bàn phím mở, con trỏ nằm trong thanh.
  - Bước 7: thanh dọc bằng cả hàng thẻ; ngang thì nằm cùng hàng với các nút.
- **Kết quả 30/12/2026 (Tab S10 Ultra):**
  - Đạt: bước 1 (giao diện sáng), 5, 6, 7 (cửa sổ dọc).
  - Cần chạy lại: bước 2, 3, 4, vì sau đó thanh đổi từ thẳng với thẻ sang thẳng với khung trắng.
  - Chưa chạy: giao diện tối, cửa sổ điện thoại nằm ngang.

### TC-NEW-038: Nút gạt bật tắt không còn kí hiệu
- **Màn hình / Tính năng:** `SettingsComponents.kt`, `SettingsCategoryScreen.kt`, `BackupModuleSelectionDialog.kt`, `LibrarySortBottomSheet.kt`, `TimerOptionsBottomSheet.kt`, `EqualizerScreen.kt`
- **Loại:** `Giao diện`
- **Độ ưu tiên:** `P3`
- **Trạng thái:** `Đạt trên máy ảo`
- **Kết quả máy ảo (31/12/2026):** cả 4 bước đạt ở giao diện sáng và tối.
- **Các bước thực hiện:**
  1. Mở **Cài đặt**, gạt một mục đang tắt sang bật rồi gạt lại, ở giao diện sáng và tối.
  2. Mở bảng chọn mục của **Sao lưu & Khôi phục**.
  3. Mở bảng sắp xếp của **Thư viện** ở tab có nút gạt.
  4. Mở **Hẹn giờ tắt**.
  5. Mở **Equalizer**, xem nút gạt của từng hiệu ứng.
  6. Bật TalkBack rồi chạm vào một nút gạt.
- **Kết quả kỳ vọng:**
  - Bước 1 đến 5: núm gạt trơn, không có dấu tích hay dấu X, vẫn phân biệt rõ bật và tắt qua màu, vị trí và cỡ núm.
  - Bước 6: vẫn đọc đúng trạng thái bật hoặc tắt.

### TC-NEW-039: Cài đặt sắp xếp theo kiểu Android 17
- **Màn hình / Tính năng:** `SettingsAdaptiveScreen.kt`, `SettingsCategoryScreen.kt`, `SettingsCategoryPages.kt`, `SettingsFeatureScreen.kt`, `SettingsPageScaffold.kt`, `SettingsComponents.kt`, `SettingsSearchIndex.kt`, `ArtistSettingsScreen.kt`, `ExperimentalSettingsScreen.kt`
- **Loại:** `Giao diện / Chức năng`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt một phần`: còn bước 11 và đổi quyền pin ở bước 7
- **Kết quả máy ảo (31/12/2026):** bước 8, 9, 12, 13 đạt: khi đang quét, dòng xây dựng lại mờ đi và không bấm được.
- **Các bước thực hiện:**
  1. Mở **Cài đặt** trên máy tính bảng và trên cửa sổ cỡ điện thoại, ở giao diện sáng và tối.
  2. Mở lần lượt cả 10 mục của trang chính.
  3. Trong **Trình phát**, đổi **Màu sắc trình phát** và **Kiểu màu nút trình phát**.
  4. Trong **Âm thanh và phát nhạc**, gạt nút của **Crossfade**, sau đó chạm vào phần chữ của dòng này.
  5. Ở trang **Crossfade**, tắt rồi bật thanh công tắc chính, kéo thời lượng, rồi quay lại. Làm tương tự với **Cân bằng âm lượng** và **Lời bài hát toàn màn hình**.
  6. Trong **Giao diện**, tắt **Hiệu ứng làm mờ** rồi bật lại.
  7. Trong **Âm thanh và phát nhạc**, chạm **Tối ưu hóa pin**, cho phép trong hộp thoại hệ thống rồi quay lại ứng dụng.
  8. Trong **Thư viện nhạc**, chạm **Làm mới thư viện**, trong lúc quét thử chạm **Xây dựng lại cơ sở dữ liệu**.
  9. Trong **Tích hợp AI**, mở **Câu lệnh và tham số**, dữ liệu bài hát và báo cáo mức dùng.
  10. Tìm "crossfade", "can bang am luong", "ngon ngu", "equalizer" trong ô tìm kiếm của Cài đặt rồi mở từng kết quả.
  11. Mở cài đặt AI từ **Thư viện**, vào một trang con rồi quay lại từng bước.
  12. Tăng cỡ chữ hệ thống lên mức lớn nhất và mở lại trang **Âm thanh và phát nhạc**.
  13. Bật TalkBack, lướt qua dòng **Crossfade**.
- **Kết quả kỳ vọng:**
  - Bước 1: 10 mục chia bốn nhóm không có tiêu đề, cách nhau bằng khoảng trống. Trên máy tính bảng, mục đang mở được tô màu.
  - Bước 2: dòng trong trang không có biểu tượng hay mũi tên, không mục cài đặt nào bị thiếu so với bản trước.
  - Bước 3: giá trị đang chọn hiện ngay dưới tên mục và đổi theo lựa chọn; lời giải thích nằm trong bảng chọn.
  - Bước 4: gạt nút chỉ bật tắt, chạm phần chữ thì mở trang riêng.
  - Bước 5: khung minh họa để trống, công tắc chính đổi màu, tùy chọn bên dưới mờ đi khi tắt; quay lại thì về đúng trang cha và dòng Crossfade hiện đúng số giây.
  - Bước 6: tắt thì ứng dụng hết làm mờ, bật thì làm mờ trở lại (không bị ngược).
  - Bước 7: dòng đổi từ "Bị hạn chế" sang "Không hạn chế".
  - Bước 8: tiến độ quét hiện trong dòng đầu, dòng xây dựng lại bị mờ và không bấm được cho đến khi quét xong.
  - Bước 9: đủ câu lệnh, sáu tham số, bốn mục dữ liệu, tổng mức dùng và nhật ký.
  - Bước 10: kết quả đầu tiên mở đúng trang của mục đó; dòng phụ cho biết mục nằm ở trang nào.
  - Bước 11: mỗi lần quay lại lùi đúng một trang và về lại Thư viện.
  - Bước 12: chữ xuống dòng, không bị cắt, nút gạt không bị đẩy ra ngoài.
  - Bước 13: đọc riêng phần mở trang và phần công tắc, công tắc có tên và trạng thái.
- **Kết quả đã chạy (30/12/2026, giao diện sáng):**
  - Đạt: bước 1 đến 4, bước 6 và bước 9, ở toàn màn hình máy tính bảng; bước 1 đến 4 xem thêm ở cửa sổ cỡ điện thoại với bốn trang.
  - Bước 5: đạt phần bật tắt và quay lại của Crossfade; chưa kéo thời lượng, hai trang còn lại mới mở xem.
  - Bước 7: dòng đang báo "Không hạn chế"; chưa thử đổi quyền.
  - Bước 8: tiến độ quét hiện đúng; quét 409 bài chỉ khoảng hai giây nên chưa kịp xem dòng xây dựng lại bị mờ.
  - Bước 10: cả bốn từ khóa đều mở đúng trang. Phát hiện dòng phụ lặp lại tên trang, đã sửa và xem lại đạt.
  - Phát hiện tiêu đề Crossfade bị cắt ở cỡ điện thoại, đã sửa cho xuống dòng và xem lại đạt.
  - Giao diện tối: mới xem trang Trình phát, Crossfade, Cân bằng âm lượng và kết quả tìm kiếm, đều đạt.
  - Chưa chạy: bước 11, 12 và 13.

### TC-NEW-040: Thiết lập lần đầu theo kiểu Android 17
- **Màn hình / Tính năng:** `SetupScreen.kt`, `screens/setup/*`, `SetupViewModel.kt`
- **Loại:** `Giao diện / Chức năng`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt trên Tab S10 Ultra và máy ảo Android 16`, còn độ mượt ở 120 Hz
- **Kết quả máy ảo (31/12/2026):** đi hết phần thiết lập bằng TalkBack đạt.
- **Điều kiện:** cài mới hoặc dùng bản debug (`.debug`) để không mất dữ liệu của bản đang dùng.
- **Các bước thực hiện:**
  1. Mở ứng dụng lần đầu, xem màn chào khoảng 10 giây, ở cỡ điện thoại, máy tính bảng ngang và dọc, giao diện sáng và tối.
  2. Bấm nút bắt đầu. Ở bước quyền, bấm nút chính **Cho phép** rồi từ chối trong hộp thoại, bấm lại và cho phép; làm tiếp với thông báo.
  3. Từ chối một quyền hai lần rồi bấm **Cho phép** lần nữa.
  4. Chạm dòng hẹn giờ và dòng phát nhạc trong nền, cho phép trong trang hệ thống rồi quay lại.
  5. Ở bước thư viện, bỏ qua một thư mục rồi xem dòng phụ. Chọn một tệp sao lưu sai, rồi một tệp đúng và khôi phục.
  6. Ở bước giao diện, đổi chủ đề, kiểu thư viện, và trên điện thoại đổi cả thanh điều hướng và độ bo góc.
  7. Bấm quay lại từng bước bằng nút trên màn hình và bằng cử chỉ. Xoay máy ở mỗi bước.
  8. Ở bước cuối bấm **Mở thư viện**.
  9. Tắt hiệu ứng chuyển động của hệ thống rồi mở lại từ đầu. Lặp lại với cỡ chữ lớn nhất và với TalkBack.
- **Kết quả kỳ vọng:**
  - Bước 1: đĩa rơi xuống đồi, đường đồi rung thành sóng rồi lặng, lời chào đổi ngôn ngữ đúng lúc chạm; lời chào đầu tiên theo ngôn ngữ của máy. Hình không méo, không đè lên chữ.
  - Bước 2: chưa đủ hai quyền bắt buộc thì nút chính vẫn là **Cho phép** và không sang bước sau; đủ rồi đổi thành **Tiếp tục**. Dòng đã cho phép hiện dấu tích.
  - Bước 3: mở trang thông tin ứng dụng của hệ thống, không bị kẹt.
  - Bước 4: quay lại thì dòng tương ứng hiện dấu tích.
  - Bước 5: dòng phụ hiện số thư mục bỏ qua; tệp sai báo lỗi và vẫn ở lại; tệp đúng thì sang thẳng bước cuối.
  - Bước 6: bản thu nhỏ đổi theo ngay. Máy tính bảng không có phần thanh điều hướng dưới.
  - Bước 7: lùi đúng một bước, giữ nguyên bước khi xoay, màn chào thì thoát ứng dụng.
  - Bước 8: vào ứng dụng và bắt đầu quét nhạc.
  - Bước 9: không có chuyển động nhưng đủ nội dung; chữ không bị cắt; TalkBack đọc một tiêu đề cố định ở màn chào và đọc được trạng thái của từng quyền.
- **Đã chạy trên máy ảo:** bước 1, 2, 3, 4, 6 (trừ độ bo góc và kiểu tràn viền), 7 (nút quay lại của hệ thống, đổi cỡ màn hình), 8, tắt hiệu ứng chuyển động, cỡ chữ 1.5.
- **Đã chạy trên Tab S10 Ultra (bản debug):** cả 5 bước ở giao diện máy tính bảng và cỡ điện thoại, cả 4 quyền, loại trừ một thư mục, tệp sao lưu hỏng và tệp tốt, đổi giao diện, thanh tràn viền, mở màn chỉnh độ bo góc, vào thư viện và quét nhạc.
- **Lỗi tìm thấy và đã sửa:** chọn thanh **Tràn viền** rồi mở thư viện làm ứng dụng văng (`Corner size in Px can't be negative`), do hiệu ứng nảy đưa bán kính góc xuống dưới 0. Đã chặn trong `navBarCornerShape`, có unit test, chạy lại không văng.
- **Đã sửa sau đó:** tên các phần sao lưu và chi tiết lỗi lúc khôi phục còn là tiếng Anh, xem `TC-NEW-041`.
- **Chưa chạy:** TalkBack, độ mượt ở 120 Hz (lúc thử tấm nền màn hình đang tắt nên máy ghìm số khung hình).
- **Sửa kèm:** xoay máy khi chủ đề ứng dụng khác chủ đề hệ thống làm biểu tượng thanh trạng thái chìm vào nền (`Theme.kt`). Xoay lại, biểu tượng phải luôn đọc được.

### TC-NEW-041: Chữ của phần sao lưu và khôi phục theo ngôn ngữ ứng dụng
- **Màn hình / Tính năng:** `BackupStrings.kt`, `BackupSection.kt`, `BackupManager.kt`, `RestoreExecutor.kt`, các bộ kiểm tra tệp, `BackupModuleSelectionDialog.kt`, `SettingsCategoryScreen.kt`, `AccountsScreen.kt`
- **Loại:** `Giao diện / Chức năng`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt`
- **Kết quả máy ảo (31/12/2026):** bước 6: đổi sang tiếng Anh, không khởi động lại, xuất rồi nhập bản sao lưu đều hiện tiếng Anh.
- **Điều kiện:** ngôn ngữ ứng dụng là Tiếng Việt, có sẵn một tệp sao lưu cũ tạo trước bản sửa, một tệp hỏng và một tệp ảnh đổi đuôi thành `.pxpl`.
- **Các bước thực hiện:**
  1. Vào **Cài đặt** → **Sao lưu và khôi phục** → xuất bản sao lưu, xem danh sách các mục rồi xem hộp tiến trình.
  2. Nhập lại tệp vừa tạo, xem ngày tạo, danh sách mục, tiến trình và thông báo cuối.
  3. Nhập tệp sao lưu cũ.
  4. Nhập tệp hỏng rồi nhập tệp ảnh đổi đuôi.
  5. Lặp lại bước 4 ở bước thư viện của phần thiết lập lần đầu.
  6. Đổi ngôn ngữ ứng dụng sang ngôn ngữ khác, không tắt ứng dụng, rồi lặp lại bước 2.
- **Kết quả kỳ vọng:**
  - Bước 1, 2: tên mục, mô tả, tiến trình và ngày giờ đều là tiếng Việt, không còn "at" trong ngày.
  - Bước 3: khôi phục được bình thường, vì khóa lưu trong tệp không đổi.
  - Bước 4, 5: báo lỗi tiếng Việt dễ hiểu, không hiện chữ kỹ thuật tiếng Anh, dữ liệu hiện tại giữ nguyên.
  - Bước 6: chữ theo ngôn ngữ mới.
- **Test tự động:** `BackupStringsTest` (đủ 66 chuỗi ở 12 ngôn ngữ, đúng tham số), `BackupManagerTest`, `RestoreExecutorTest`, `BackupSectionTest`.

### TC-NEW-042: Chọn ngôn ngữ trong thiết lập lần đầu, màn chào đổi ngôn ngữ
- **Màn hình / Tính năng:** `SetupLanguagePage.kt`, `SetupLanguages.kt`, `SetupPages.kt`, `SetupScreen.kt`, `SetupViewModel.kt`
- **Loại:** `Giao diện / Chức năng`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt trên Tab S10 Ultra và máy ảo Android 16`; chưa chạy Android 12 trở xuống
- **Kết quả máy ảo (31/12/2026):** TalkBack đạt.
- **Điều kiện:** cài mới hoặc xóa dữ liệu bản debug.
- **Các bước thực hiện:**
  1. Mở ứng dụng, xem màn chào qua vài lần đổi lời chào.
  2. Bấm nút bắt đầu khi lời chào đang ở một ngôn ngữ khác ngôn ngữ của máy.
  3. Chọn **Tiếng Việt**, rồi bấm quay lại và bấm bắt đầu lần nữa.
  4. Bấm **Tiếp tục** đến hết phần thiết lập.
  5. Chọn lại **Mặc định hệ thống**.
  6. Tắt hẳn ứng dụng giữa chừng rồi mở lại.
  7. Lặp lại ở máy tính bảng ngang, cỡ chữ 1.5 và với TalkBack.
- **Kết quả kỳ vọng:**
  - Bước 1: lời chào, câu giới thiệu và chữ trên nút cùng đổi sang một ngôn ngữ; lời chào không nhảy lên xuống khi câu giới thiệu dài ngắn khác nhau.
  - Bước 2: trang chọn ngôn ngữ hiện ngay sau màn chào, **Mặc định hệ thống** được chọn sẵn và ghi tên ngôn ngữ của máy. Mỗi ngôn ngữ ghi bằng tên của chính nó.
  - Tên từng ngôn ngữ không đổi khi đổi ngôn ngữ ứng dụng (chọn 한국어 rồi vẫn thấy "English", "Tiếng Việt").
  - Bước 3: cả trang đổi sang tiếng Việt ngay và vẫn ở bước đó; màn chào bắt đầu bằng "Xin chào".
  - Bước 4: mọi bước sau và các thông báo đều là tiếng Việt.
  - Bước 5: trở về ngôn ngữ của máy.
  - Bước 6: ngôn ngữ đã chọn vẫn giữ nguyên.
  - Bước 7: không cắt chữ; danh sách cuộn được đến cuối; TalkBack đọc một lời chào cố định, đọc được ngôn ngữ nào đang chọn.
- **Đã chạy:** bước 1 đến 6 (bước 4 đến trang cuối), máy tính bảng ngang, cỡ chữ 1.5.
- **Đã sửa khi thử trên máy tính bảng:** 10 bản dịch có tên ngôn ngữ riêng (tiếng Đức hiện "Türkisch", tiếng Hàn hiện "영어"), giờ mọi bản dịch dùng chung tên gốc.
- **Chưa chạy:** TalkBack, Android 12 trở xuống.
- **Test tự động:** `SetupLanguagesTest`, `SetupFlowTest`.

### TC-NEW-043: Các lỗi tìm ra khi chạy nốt bước còn thiếu
- **Màn hình / Tính năng:** `PixelPlayApplication.kt`, `GenreCategoriesGrid.kt`, `SearchScreen.kt`, `SettingsAdaptiveScreen.kt`, `SettingsComponents.kt`, `LibraryActionRow.kt`, `StatsOverviewCard.kt`, `TightWrapText.kt`, `EnhancedSongListItem.kt`, `EditSongSheet.kt`, `EditMultipleSongsSheet.kt`, `SheetThemeState.kt`, `MusicService.kt`, `GenreDetailScreen.kt`, `OptimizedAlbumArt.kt`
- **Loại:** `Giao diện / Trợ năng`
- **Độ ưu tiên:** `P2`
- **Trạng thái:** `Đạt trên máy ảo Android 16 (31/12/2026)`, trừ phần ghi ở "Chưa xem tận mắt"; `Đạt một phần trên Galaxy S25 Ultra và Tab S10 Ultra`
- **Các bước thực hiện:**
  1. Đổi ngôn ngữ ứng dụng, không khởi động lại, xem số bài hát và các nút.
  2. Đặt cỡ chữ 200%, xem lưới thể loại, nút **Trộn bài**, tên mục Cài đặt và nhãn thứ trong thẻ Thống kê.
  3. Bật TalkBack, chạm dòng bài hát, mục Cài đặt, nút trong menu bài hát và ô chọn bảng màu.
  4. Phát một bài có ảnh bìa rồi một bài không có ảnh.
  5. Mở **Chỉnh sửa thông tin bài hát**, cuộn xuống rồi cuộn lên.
  6. Máy tính bảng: mở trang thể loại, album, nghệ sĩ và xem số bài.
  7. Tiếng Việt: xem tab **Thư mục**, tên hàng đợi khi phát từ Tìm kiếm, tên nút trên thông báo phát nhạc và phần giải thích ở trang **Nghệ sĩ** của Cài đặt.
  8. Tắt hẳn rồi mở lại ứng dụng, vào ngay tab **Tìm kiếm**.
  9. Nền tối, mở thể loại **Unknown** từ Tìm kiếm, cuộn xuống rồi cuộn lên. Làm lại ở nền sáng và với một thể loại có màu.
  10. Mở trình phát lớn với bài không có ảnh bìa.
- **Kết quả kỳ vọng:**
  - Bước 1: mọi chữ đổi theo ngôn ngữ mới ngay.
  - Bước 2: chữ không bị cắt chân hoặc xuống dòng giữa từ.
  - Bước 3: mỗi tên đọc một lần, có báo là nút hoặc đang chọn; trên điện thoại, mục Cài đặt không còn bị đọc "Not selected".
  - Bước 4: bài không có ảnh về màu mặc định, không giữ màu của bài trước.
  - Bước 5: thanh **Hủy / Lưu** ẩn hẳn khi cuộn xuống và hiện đủ khi cuộn lên.
  - Bước 6: hiện "10 bài hát", không phải số trơ.
  - Bước 7: "Bộ nhớ trong", "Tìm kiếm: …", "Yêu thích / Trộn bài / Lặp lại"; câu giải thích có đủ dấu `\`.
  - Bước 8: không hiện thoáng dòng "Chưa có thể loại nào" lúc đang tải.
  - Bước 9: tên thể loại luôn đọc được, không thành chữ đen trên nền tối; thể loại có màu giữ màu chữ cũ.
  - Bước 10: chỉ một hình nốt nhạc ở giữa, không có hình thứ hai lấp ló phía sau.
- **Kết quả điện thoại thật (31/12/2026, Galaxy S25 Ultra, bản release):** bước 4, 5 và tên hàng đợi, tên nút phát nhạc của bước 7 đạt. Bước 9 là lỗi tìm ra trên máy này, đã sửa trong `GenreDetailScreen.kt` và đạt trên máy ảo; điện thoại chưa cài lại bản có sửa. Bước 1, 2, 3 cần đổi cài đặt máy nên chỉ chạy trên máy ảo.
- **Kết quả máy tính bảng thật (31/12/2026, Galaxy Tab S10 Ultra):** bước 4, 5, 6 (trang thể loại dạng hai cột "51 bài hát", trang nghệ sĩ "4 bài hát") và bước 9 đạt. Bước 10 là lỗi tìm ra trên máy này, đã sửa và đạt trên máy ảo; chưa cài lại lên máy thật.
- **Chưa xem tận mắt:** trang nghệ sĩ dạng hai cột (mới xem dạng một cột); bước 8 chưa bắt được đúng khoảnh khắc đang tải.
- **Test tự động:** `SheetThemeStateTest` (thêm 3 test cho bước 4).
- **Ghi nhận, chưa sửa:** ở cỡ chữ 200% và cửa sổ cao 500 dp, mục cuối của thanh điều hướng dọc bị cắt chữ; tiếng Đức và tiếng Tây Ban Nha còn vài câu tiếng Anh; bản sao lưu tiếng Anh ghi "1 entries".

### TC-NEW-044: Mở ứng dụng nhanh hơn sau khi cài hoặc khởi động lại máy
- **Màn hình / Tính năng:** `SyncManager.kt`, `BaselineProfileGenerator.kt`, `baseline-prof.txt`, `startup-prof.txt`
- **Loại:** `Hiệu năng`
- **Độ ưu tiên:** `P1`
- **Trạng thái:** `Đạt một phần trên Galaxy Tab S10 Ultra (01/01/2027)`
- **Điều kiện:** bản `release` hoặc `benchmark`. Không đo trên bản `debug`.
- **Các bước thực hiện:**
  1. Cài mới, chạy `cmd package compile --reset <gói>`, mở lạnh 10 lần và ghi `TotalTime` của `am start -W`.
  2. Chạy `cmd package compile -m speed-profile -f <gói>`, mở lạnh 10 lần.
  3. Khởi động lại máy, đợi mở khóa rồi mở ứng dụng, đọc dòng `Displayed`, `Fully drawn` và `Skipped frames` trong logcat.
  4. Mở ứng dụng, xem lúc nào logcat ghi `Foreground catch-up`.
  5. Mở ứng dụng rồi về màn hình chính trong vòng 1 giây; đợi 5 giây rồi mở lại.
  6. Để ứng dụng chạy nền hơn 1 phút, chép thêm một bài hát vào máy, mở lại ứng dụng.
- **Kết quả kỳ vọng:**
  - Bước 1, 2: bản mới không chậm hơn bản cũ; bước 2 nhanh hơn bước 1.
  - Bước 3: màn hình đầu hiện ra, cuộn được ngay.
  - Bước 4: lượt quét bắt đầu khoảng 1,8 giây sau khi mở, không trùng lúc vẽ màn hình đầu.
  - Bước 5: lần mở đầu không quét; lần mở sau có quét.
  - Bước 6: bài mới tự hiện trong Thư viện.
- **Kết quả máy ảo Android 16 (01/01/2027):** `TotalTime` trung vị, mỗi bản 2 lượt × 7 lần mở lạnh. Chưa tối ưu: bản cũ 2142 / 1871 ms, bản mới 2110 / 2068 ms. Đã tối ưu theo hồ sơ: bản cũ 1929 / 1859 ms, bản mới 1897 / 1866 ms. Không thấy khác biệt rõ; máy ảo phải dịch mã ARM nên chỉ dùng để chắc bản mới không hỏng.
- **Bước 4 đạt trên máy ảo:** `Foreground catch-up` ghi sau dòng `Displayed`.
- **Hồ sơ mới:** thêm trình phát lớn, hàng đợi, lời bài hát, tìm kiếm, thư viện, trang album / nghệ sĩ / thể loại và thanh điều hướng của máy tính bảng. Trang Daily Mix chưa có vì bước ghi đó bị bỏ qua; công cụ ghi đã sửa và dựng được, nhưng chưa ghi lại.
- **Kết quả máy tính bảng thật (01/01/2027, Galaxy Tab S10 Ultra, Android 17, 60 Hz, mỗi bản 2 lượt × 7 lần mở lạnh, `TotalTime` trung vị):**

  | Trạng thái | Bản cũ | Bản mới |
  | :--- | :---: | :---: |
  | Release, vừa cài, chưa tối ưu (`verify`) | 275 / 275 ms | 271 / 265 ms |
  | Release, đã tối ưu (`speed-profile`) | 214 / 192 ms | 180 / 191 ms |
  | Khung hình từ 100 ms trở lên trong 2,5 giây đầu, chưa tối ưu | 7–9 | 9 |
  | Khung hình từ 100 ms trở lên trong 2,5 giây đầu, đã tối ưu | 3 | 0–2 |
  | Debug (chỉ để so sánh) | | 1138 ms, 19–23 khung hình |

- **Bước 4, 5 đạt trên máy thật:** quét sau `onStart` 1,8 giây; thoát ra ngay thì không quét, mở lại thì có quét.
- **Rút ra:** hồ sơ chỉ có tác dụng sau khi Android biên dịch. Cài qua `adb` thì chạy thêm `cmd package compile -m speed-profile -f <gói>` (sau khi gửi `androidx.profileinstaller.action.INSTALL_PROFILE`).
- **Chưa chạy:** bước 3 (khởi động lại máy) với bản release, bước 6 (chép thêm bài hát).
