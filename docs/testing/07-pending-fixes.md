# 07. Test case của các bản sửa mới (`TC-NEW-001` .. `TC-NEW-030`)

> File này gom test case của những bản sửa mới, đã chạy chung một lượt ngày **26/12/2026**.
> Các case này **không tính** vào 229 case đã chốt ở `01`..`06`, nên số liệu trong `README.md` và báo cáo R3 giữ nguyên.
>
> **Kết quả:** 14/14 case đạt, trong đó 4 case còn bước chưa chạy được (`TC-NEW-004`, `TC-NEW-009`, `TC-NEW-011`, `TC-NEW-013`) và `TC-NEW-014` chưa thử DeX; xem [Kết quả chạy](#kết-quả-chạy-26122026) ở cuối file. Hai case icon `TC-NEW-015`, `TC-NEW-016` chạy riêng, kết quả ghi trong từng case. `TC-NEW-017` đến `TC-NEW-019` mới chạy một phần, kết quả cũng ghi trong từng case.
>
> **Test tự động:** toàn bộ 678 test của `:app` đạt, 0 lỗi, 0 bỏ qua. Các lớp đi kèm đợt sửa này: `NavigationBarAndRailPolicyTest`, `AdaptiveLayoutTest`, `UserPreferencesRepositoryTest`, `PlayerViewModelTest`, `EqualizerViewModelTest`, `VolumeSliderPolicyTest`, `PaneBottomSheetTest`, `AnimatedNavIconTest`.
>
> **Chạy lại ngày 29/12/2026** (commit `2a460ae`, sau `TC-NEW-017` đến `TC-NEW-025`): toàn bộ 698 test của `:app` đạt, 0 lỗi, 0 bỏ qua; có thêm `SearchStateHolderTest`.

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
- **Trạng thái:** `Đạt (chưa nghe TalkBack thật)`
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
- **Trạng thái:** `Đạt (chưa nghe TalkBack thật)`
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
- **Trạng thái:** `Đạt một phần`: bước 7 và 9 chưa thử với kiểu thẻ trượt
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
- **Trạng thái:** `Đạt một phần`: mới thử cửa sổ nổi 360 dp trên tablet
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
- **Trạng thái:** `Đạt một phần`: còn vài bước chưa thử, xem phần kết quả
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
- **Trạng thái:** `Đạt một phần`: còn vài bước chưa thử, xem phần kết quả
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
- **Trạng thái:** `Đạt một phần`: còn vài bước chưa thử, xem phần kết quả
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
- **Trạng thái:** `Đạt một phần`: còn Thiết lập ban đầu, Điền nhanh thể loại, bấm yêu thích và điện thoại thật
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
- **Trạng thái:** `Đạt một phần`: còn bước 7, chọn album và điện thoại thật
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
- **Trạng thái:** `Đạt một phần`: còn chọn thể loại, dạng danh sách và bước 4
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
- **Trạng thái:** `Đạt một phần`: còn bước 3 và bước 4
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
- **Trạng thái:** `Đạt một phần`: còn bấm đúp mục Tìm kiếm và bước 5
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
- **Trạng thái:** `Đạt một phần`: còn bước 7, bước 6 khi không có bài nào và điện thoại thật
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
- **Trạng thái:** `Đạt một phần`: còn màn hình dọc, bước 5, đóng bằng vuốt xuống và chỗ kéo lên đầu danh sách ở bản cuối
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
