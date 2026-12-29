# Quy chuẩn UI/UX — PixelPlayer

> Ngôn ngữ thiết kế: **Material 3 Expressive + Material You**, cảm giác "Pixel" — bo góc mềm (squircle),
> chuyển động lò xo, màu động theo hình nền hoặc ảnh bìa album, haptics tinh tế.
> Quy tắc tổng quát ở [`AGENTS.md`](../../AGENTS.md). Code liên quan: `ui/theme/`, `presentation/components/`,
> `presentation/navigation/Transitions.kt`, `presentation/utils/AppHaptics.kt`.

---

## 1. Nguyên tắc trải nghiệm

1. **Âm nhạc là trung tâm:** ảnh bìa và player luôn là điểm nhấn; chrome (thanh, nút) lùi lại.
2. **Nhất quán hơn sáng tạo:** màn hình mới phải trông như "anh em" với màn hình cũ — tái sử dụng
   component có sẵn (§7) trước khi viết mới.
3. **Phản hồi tức thì:** mọi thao tác có phản hồi thị giác (ripple/scale/morph) trong ≤ 100 ms; thao tác
   quan trọng có haptic (tôn trọng cài đặt người dùng).
4. **Mượt trên máy tầm trung:** thiết kế giả định thư viện 5 000+ bài trên Snapdragon 680 / 4 GB RAM.
   Hiệu ứng đẹp nhưng làm giật khung hình là lỗi (xem §9).
5. **Tôn trọng người dùng:** hỗ trợ dark/light, màu động, cỡ chữ hệ thống, TalkBack, RTL (có `values-ar`).

---

## 2. Màu sắc

- **Chỉ dùng color role:** `MaterialTheme.colorScheme.primary/onPrimary/primaryContainer/…/surfaceContainer*`.
  Không `Color(0xFF…)`, `Color.Black/White` trong composable màn hình (trừ scrim/overlay trên ảnh, phải có comment).
- Nguồn màu do `PixelPlayTheme` quyết định: (1) override từ ảnh bìa album (`ColorSchemePair`,
  sinh bởi `ui/theme/ColorRoles.kt` theo `AlbumArtPaletteStyle`), (2) dynamic color Android 12+,
  (3) `DarkColorScheme`/`LightColorScheme`. Component **không** tự gọi `dynamicColorScheme` hay tự trích palette.
- Màu cố định hợp lệ chỉ nằm trong `ui/theme/Color.kt`, `ui/theme/GenreColors.kt` (màu thể loại),
  và palette Wear (`WearThemePaletteFactory`). Cần màu thương hiệu mới → thêm vào `Color.kt`, đặt tên ngữ nghĩa.
- Bề mặt phân tầng: nền `surface`/`background`; thẻ/nhóm cài đặt `surfaceContainer`; phần tử nổi
  `surfaceContainerHigh/Highest`. Văn bản phụ `onSurfaceVariant`. Viền `outlineVariant`.
- Cặp màu luôn đi đôi: nền `xxxContainer` ↔ chữ/icon `onXxxContainer`. Không đặt `primary` lên `primaryContainer`.
- Kiểm tra dark mode bằng `LocalPixelPlayDarkTheme.current` (không gọi `isSystemInDarkTheme()` trong component).
- Độ tương phản chữ ≥ 4.5:1 (chữ thường), ≥ 3:1 (chữ lớn, icon). Chữ đè lên ảnh bìa phải có gradient scrim.

## 3. Typography

- Chỉ dùng `MaterialTheme.typography.*`. Font mặc định: **Google Sans Flex Rounded** (`GoogleSansRounded`,
  `res/font/gflex_variable`). Không thêm font khác.
- Tiêu đề "expressive" lớn (header màn hình chính, hero) dùng `ExpTitleTypography` (Montserrat, scaleX) —
  chỉ cho tiêu đề display, không cho body.
- Bảng dùng thường gặp:

| Vai trò                          | Style                                  |
| -------------------------------- | -------------------------------------- |
| Tiêu đề màn hình (top bar lớn)   | `headlineMedium` / `headlineLarge`     |
| Tiêu đề section, tên bài trong list | `titleMedium` (đậm vừa)            |
| Dòng phụ (nghệ sĩ, album, mô tả) | `bodyMedium` / `bodySmall` + `onSurfaceVariant` |
| Nhãn nút, chip                   | `labelLarge`                           |
| Tiêu đề nhóm cài đặt             | `labelMedium` + `primary` + Bold       |

- Chỉ chỉnh `fontWeight`/`color` khi cần; không ghi đè `fontSize` bằng số cứng. Dùng `sp` cho chữ (không `dp`).
- Văn bản có thể dài (tên bài/nghệ sĩ): `maxLines = 1` + `overflow = TextOverflow.Ellipsis`, hoặc marquee
  có kiểm soát ở player.

## 4. Shape (bo góc)

- Phong cách: **smooth corner (squircle)** qua `racra AbsoluteSmoothCornerShape`, `smoothnessAsPercent = 60`.
- **Dùng instance cache:** `ShapeCache.smooth8 … smooth32`, `ShapeCache.smoothPill`. Không tạo
  `AbsoluteSmoothCornerShape(...)` mới bên trong item của `LazyColumn/LazyGrid` (tốn path mỗi lần compose).
  Bán kính chưa có trong cache mà dùng ≥ 2 nơi → thêm vào `ShapeCache`.
- Bảng bán kính:

| Thành phần                               | Bán kính                       |
| ---------------------------------------- | ------------------------------ |
| Chip nhỏ, badge, thumbnail nhỏ           | 8–10 dp                        |
| Item danh sách bài hát, item cài đặt     | 10–12 dp (nhóm item liền nhau: góc ngoài lớn, góc trong nhỏ) |
| Thẻ album/playlist                       | 16 dp                          |
| Thẻ lớn, panel                           | 20–24 dp                       |
| Dialog                                   | 24–28 dp                       |
| Bottom sheet, panel nổi                  | 28–32 dp (góc trên)            |
| Nút, FAB pill, segmented                 | `smoothPill` / `CircleShape`   |
| Hình trang trí expressive (ảnh nghệ sĩ, icon nền) | Shape tuỳ biến trong `utils/shapes/` (`RoundedStarShape`, `PolygonShape`, `createRoundedHexagonShape(…)`) hoặc `androidx.graphics.shapes` — tạo trong `remember` |

- `RoundedCornerShape` vẫn chấp nhận cho phần tử nhỏ không nổi bật (track progress, indicator) và trong code cũ.
- Người dùng có thể chỉnh bo góc thanh điều hướng (`NavBarCornerRadiusScreen`) — đừng hardcode bo góc cho nav bar.

## 5. Spacing & layout

- Lưới **4 dp**. Giá trị chuẩn: `4, 8, 12, 16, 24, 32` (thỉnh thoảng 6/10/14/20 cho tinh chỉnh nội bộ component).
- Lề ngang màn hình: **16 dp**. Khoảng cách giữa section: 24 dp. Khoảng cách item trong list: 2–8 dp.
- Kích thước icon: 24 dp (mặc định), 20 dp (trong list/item dày), 18 dp (inline với chữ). Vùng chạm tối thiểu **48 dp**.
- Ảnh bìa trong list: 48–56 dp, dùng `SmartImageListTargetSize`/`SmartImageCompactListTargetSize`.
- **Edge-to-edge:** status/navigation bar trong suốt (`PixelPlayStatusBarStyle`). Nội dung cuộn phải chừa:
  - `WindowInsets.statusBars` ở trên (hoặc top bar tự xử lý),
  - phía dưới: `MiniPlayerHeight` (64 dp) + `MiniPlayerBottomSpacer` + chiều cao nav bar + `WindowInsets.navigationBars`
    — dùng các hằng/hàm hiện có (`calculateBottomPadding`, `NavBarContentHeight`), không tự cộng số cứng.
- Màn hình phải hoạt động ở cỡ chữ 200 % và chiều rộng 320 dp (không cắt nội dung quan trọng).

## 6. Motion

Chọn hiệu ứng theo **tình huống**, không chọn theo màn hình:

| Tình huống | Hiệu ứng | Thông số |
| :--- | :--- | :--- |
| Mở trang con, bấm Quay lại | Trượt ngang nhẹ, trang cũ mờ hết rồi trang mới hiện; quay lại là ảnh gương của mở | `DURATION_PAGE` (350) |
| Vuốt cạnh để quay lại | Trang bám theo ngón tay, trang trước mờ nhoè phía sau | `backGesture*`; từ trang album: trang thu dần về thẻ |
| Bấm thanh điều hướng, kể cả từ trang chi tiết | Mờ dần tại chỗ, không trượt | `DURATION_SWITCH` (300) |
| Album từ lưới ra trang chi tiết (điện thoại) | Chính thẻ album lớn dần thành cả trang, lưới phía sau đứng yên, danh sách bài hiện dần từ 35 % cuối; đóng thì thu về đúng thẻ | mở `DURATION_CONTAINER` (450), đóng `DURATION_SWITCH` (300) |
| Chuyển tab, chuyển bước | Trượt ngang theo hướng, không mờ | pager / `contentStep` (350) |
| Mở thư mục ngay trong màn | Giống mở trang con | `contentOpen` (350) |
| Đổi nội dung tại chỗ (đang tải, kết quả, trống, tiêu đề) | Mờ cũ rồi hiện mới | `contentSwitch` (300) |
| Hộp thoại phủ kín màn hình | Trượt hẳn từ dưới lên, không mờ | `fullScreenDialogEnter/Exit` (350 / 200) + `DisableDialogWindowAnimation` |
| Biểu tượng trong nút (phát / tạm dừng) | Phóng nhẹ, mờ nhanh | `iconSwap` |
| Trình phát, hàng đợi, bảng từ đáy | Lò xo, kéo theo tay | `defaultSpatialSpec` / `slowSpatialSpec` |
| Lời bài hát phủ lên trình phát | Trình phát mờ hết rồi lời nhô lên | `playerLayerEnter/Exit` + `coveredByLayerSpec` |
| Nút, công tắc, màu sắc | Hình dạng nảy nhẹ; màu và độ mờ không nảy | `fastSpatialSpec` / `*EffectsSpec` |

- **Thời lượng và easing của `tween`:** chỉ lấy từ `AppMotion` (`ui/theme/AppMotion.kt`): 100, 200, 300, 350, 400, 450, 500 ms.
  Không viết số, `spring(...)` hay `CubicBezierEasing` mới trong màn hình. Ngoại lệ: hiệu ứng lặp vô hạn, phần chạy
  theo nhạc hoặc theo ngón tay; ghi `// Motion: <lý do>` ngay trên dòng đó.
  - Kích thước, thanh tiến độ, vị trí trong danh sách (không được vọt quá đích): `AppMotion.emphasized()`.
  - Đầu trang co giãn tự về nấc gần nhất: `AppMotion.headerSnap()`.
- **Viền thẻ:** dùng `Modifier.cardStateBorder` (`presentation/components/subcomps/CardState.kt`), chỉ đổi độ mờ, không đổi
  độ dày. Độ dày chạy lò xo làm viền loé lại 1 px sau khi đã tắt.
- **Thẻ có ảnh khi co giãn:** vẽ thành một tấm (`Modifier.cardScale` hoặc `CompositingStrategy.Offscreen`), nếu không
  màu nền thẻ lọt ra thành vệt sáng ở mép ảnh.
- **Kiểm tra tự động:** `scripts/check-standards.sh` quét toàn bộ app và báo `ERROR` khi có thời lượng, easing, `spring`
  viết tay, `Crossfade`, hoặc `AnimatedContent` thiếu `transitionSpec`.
- **Không chồng hai nội dung:** cái cũ mờ hết trong 35 % đầu (`AppMotion.fadeOutPart`) rồi cái mới mới hiện.
- **Điều hướng màn hình:** chỉ dùng helper trong `presentation/navigation/Transitions.kt`, theo đúng
  pattern chuyển cảnh của M3 (m3.material.io/styles/motion/transitions):
  - *Forward/backward* (màn cha → con): `aospSharedAxisEnter/Exit/PopEnter/PopExit`
    (`AppMotion.DURATION_PAGE`). Khi vuốt cạnh dùng `backGestureEnter/Exit`; `AppNavigation.kt` tự chọn.
  - *Top level* (bấm navigation bar/rail, từ bất kỳ màn nào): `topLevelFadeThroughEnter/Exit` — fade out hết rồi
    mới fade in (ngưỡng 35 %), **không** trượt ngang. Áp dụng qua `mainRootEnter/Exit` trong
    `AppNavigation.kt`; thêm đích top-level mới thì cập nhật `isMainRootRoute` trong `MainRootRoutes.kt`.
  - *Lateral* (tab trong cùng màn, carousel): pager trượt, không fade.
  - Chuyển cảnh màn hình dùng `tween` + easing emphasized, **không** dùng spring nảy
    (M3 vẫn dùng hệ easing/duration cho transitions; `MotionScheme` dành cho component).
  Không tự viết transition riêng cho từng route.
- **Container transform** (thẻ album ở lưới Library → trang `AlbumDetail`, chỉ trên điện thoại): thẻ đánh dấu bằng
  `Modifier.albumHeroCard`, trang tự vẽ mình lớn lên từ thẻ qua `rememberAlbumContainerTransform`
  (`presentation/navigation/SharedHeroTransitions.kt`). Trang chỉ được dựng một lần ở cỡ cuối; mọi thứ chạy ở pha vẽ.
  Máy tính bảng dùng kiểu trượt trang thường. Tắt toàn bộ bằng `EnableAlbumHeroTransition = false`.
- **Gọi điều hướng:** chỉ qua helper trong `NavControllerExtensions.kt` (`navigateSafely`,
  `navigateSafelyReplacing`, `navigateToTopLevelSafely`, `popBackStackSafely`) — không gọi
  `navController.navigate(...)`/`popBackStack()` trực tiếp. Nút Back trên toolbar bọc theo cách Google
  khuyến nghị: `onBackClick = dropUnlessResumed { navController.popBackStackSafely() }`.
- **Component:** ưu tiên spring / `MotionScheme.expressive()` (`fastSpatialSpec`, `defaultSpatialSpec`,
  `defaultEffectsSpec`). Dùng `tween` chỉ khi cần thời lượng xác định (fade, đồng bộ với nhạc).
  - Spatial (vị trí, kích thước, scale): spring có độ nảy nhẹ.
  - Effects (alpha, màu): không nảy.
- **Đổi nội dung trong màn:** `AnimatedContent` với helper trong `presentation/components/ContentTransitions.kt`.
  Không dùng `Crossfade`, không để `AnimatedContent` thiếu `transitionSpec`.
  - Nội dung bên trong chỉ đọc state mà lambda nhận được, để phần đang rời đi không đổi sang dữ liệu mới.
  - Đặt `contentKey` khi state còn đổi vì lý do khác (tiến độ, yêu thích), nếu không màn hình sẽ nháy.
- **Giới hạn trong Lazy list:** tối đa 1–2 `animate*AsState` mỗi item; không `AnimatedVisibility` cho từng item
  của section dài — dùng `Modifier.animateItem()` của LazyList.
- Đọc giá trị animation trong `graphicsLayer { }` / lambda modifier để chỉ invalidate draw, không recompose.
- Tôn trọng "giảm chuyển động" của hệ thống khi thêm animation trang trí lặp vô hạn.

## 7. Component — dùng cái có sẵn trước

| Nhu cầu                       | Dùng                                                                                   |
| ----------------------------- | -------------------------------------------------------------------------------------- |
| Ảnh bìa/ảnh nghệ sĩ           | `SmartImage(model, contentDescription, targetSize = …, shape = ShapeCache.smoothXX)` |
| Top bar co giãn màn hình con  | `CollapsibleCommonTopBar`                                                              |
| Top bar có gradient thể loại  | `GenreGradientTopBar` / `HomeGradientTopBar`                                           |
| Thanh cuộn nhanh có nhãn      | `ExpressiveScrollBar` (tôn trọng `LocalShowScrollbar`)                                 |
| Loading                       | `LoadingIndicator` / `ContainedLoadingIndicator` (M3 Expressive); placeholder list: `ShimmerBox` |
| Tiến trình                    | `LinearWavyProgressIndicator` / `CircularWavyProgressIndicator`                        |
| Trạng thái rỗng               | Mẫu `LibraryExpressiveEmptyState` (icon trong khối bo tròn + tiêu đề + mô tả + hành động) |
| Offline / lỗi mạng            | `ExpressiveOfflineState`, `ExpressiveOfflineDialog`                                    |
| Hoàn tác sau khi xoá          | `DismissUndoBar`                                                                       |
| Lựa chọn 2–4 tuỳ chọn         | `ToggleSegmentButton`                                                                  |
| Mục cài đặt                   | `SettingsSection`, `SettingsItem`, `SwitchSettingItem` (`SettingsComponents.kt`)       |
| Tuỳ chọn/hành động phụ        | `ModalBottomSheet` (ưu tiên hơn dialog cho danh sách hành động)                        |
| Xác nhận phá huỷ              | `AlertDialog` — nút xác nhận mô tả hành động ("Delete"), không "OK"                    |
| Nút chính / phụ               | `Button` / `FilledTonalButton` (phổ biến nhất) / `TextButton`; icon-only: `IconButton`/`FilledTonalIconButton` |

- Component mới tái sử dụng được → đặt trong `presentation/components/`, có tham số
  `modifier: Modifier = Modifier` (tham số tuỳ chọn đầu tiên), nhận dữ liệu + lambda, **không** nhận ViewModel.
- Chỉ màn hình cấp route (`XxxScreen`) được lấy ViewModel qua `hiltViewModel()`.

## 8. Icon & hình ảnh

- Icon Material **Rounded**: `Icons.Rounded.*`, `Icons.AutoMirrored.Rounded.*` (cho icon có hướng — hỗ trợ RTL),
  hoặc drawable `R.drawable.rounded_*`. Không trộn Filled/Outlined trừ khi biểu thị trạng thái (vd. tim rỗng/đầy).
- Icon mới dạng vector XML đặt tên `rounded_<tên>.xml`.
- Ảnh: luôn qua `SmartImage` với `targetSize` phù hợp (không tải ảnh full-res cho thumbnail); placeholder
  `ic_music_placeholder`.

## 9. Hiệu năng UI (bắt buộc)

- `LazyColumn/LazyGrid`: `items(list, key = { it.id }, contentType = { … })`.
- **Slice state:** không collect cả `PlayerUiState` để đọc 1–2 field. Dùng
  `viewModel.playerUiState.map { it.foo }.distinctUntilChanged().collectAsStateWithLifecycle(initial)`
  (mẫu: `UnifiedPlayerSheetV2.kt`), hoặc expose `StateFlow` riêng.
- Vị trí phát nhạc (cập nhật liên tục) chỉ được đọc ở composable nhỏ nhất cần nó (slider, thời gian).
- Không sắp xếp/lọc/`toImmutableList()` danh sách lớn trong composition — làm ở ViewModel/StateHolder
  (`Dispatchers.Default`), hoặc `remember(key) { … }` nếu nhỏ.
- Lambda truyền xuống item nên ổn định (`remember` hoặc method reference).
- Hiệu ứng blur/shader nặng phải tôn trọng cờ tắt blur (`disableBlurAllOver`) và có fallback.
- Màn hình mới quan trọng nên được thêm vào baseline profile (`:baselineprofile`).

## 10. Haptics

- Dùng `LocalAppHapticsConfig.current` + `View.performAppHapticFeedback(...)` /
  `performAppCompatHapticFeedback(...)` (tự bỏ qua khi người dùng tắt haptics).
- Gợi ý: `CONTEXT_CLICK`/`CLOCK_TICK` cho toggle, kéo slider qua nấc; `LONG_PRESS` cho chọn nhiều;
  `CONFIRM`/`REJECT` (API 30+) cho thành công/thất bại. Không rung cho mỗi lần cuộn.

## 11. Nội dung & ngôn ngữ (UX copy)

- Mọi chuỗi trong `res/values/strings_<feature>.xml` (tiếng Anh là ngôn ngữ gốc):
  `strings_player.xml`, `strings_library.xml`, `strings_settings.xml`, `strings_screens.xml`,
  `strings_home_screen.xml`, `strings_cloud_services.xml`, `strings_equalizer.xml`, `strings_widget.xml`;
  chung → `strings.xml`. Tên key: `<feature>_<ngữ cảnh>_<vai trò>` (vd. `lyrics_sync_offset_title`).
- Bản dịch (`values-xx`) có thể bổ sung sau; thiếu bản dịch sẽ fallback tiếng Anh — **không** đặt chuỗi
  ngôn ngữ khác vào `values/`.
- Số nhiều dùng `<plurals>` + `pluralStringResource`; định dạng dùng placeholder `%1$s`, `%1$d`.
- Văn phong: ngắn, chủ động, Sentence case ("Add to playlist", không "ADD TO PLAYLIST").
  Lỗi = điều gì xảy ra + cách khắc phục ("Couldn't load lyrics. Check your connection and try again.").
- Trạng thái rỗng luôn có lời giải thích và (nếu có) hành động tiếp theo.

## 12. Accessibility

- `contentDescription`: bắt buộc cho icon/ảnh mang nghĩa và mọi `IconButton`; `null` chỉ cho phần tử trang trí
  hoặc khi chữ bên cạnh đã mô tả đủ.
- Vùng chạm ≥ 48 × 48 dp (`Modifier.minimumInteractiveComponentSize()` nếu icon nhỏ).
- Phần tử tuỳ biến có vai trò: `Modifier.semantics { role = Role.Button / Role.Switch; stateDescription = … }`;
  gộp item list bằng `Modifier.semantics(mergeDescendants = true)`.
- Slider/seekbar tuỳ biến (Wavy) cần `progressSemantics`/`setProgress` để TalkBack điều khiển được.
- Không truyền đạt thông tin chỉ bằng màu (bài đang phát: màu + icon equalizer/indicator).

## 13. Wear OS (`:wear`)

- Không dùng component Compose điện thoại (`androidx.compose.material3`) trong `:wear`.
- Hiện trạng: phần lớn màn hình dùng `androidx.wear.compose.material` + Horologist, một số đã dùng
  `androidx.wear.compose.material3`. **Theo thư viện mà file/màn hình đó đang dùng; không trộn hai thư viện
  trong cùng một màn hình.** Chuyển Wear sang Material 3 là một task riêng, không làm lẻ tẻ.
- Danh sách: `ScalingLazyColumn` (theo Horologist layout như hiện có), vùng chạm ≥ 48 dp.
- Màu lấy từ `WearThemePalette` gửi từ điện thoại (`:shared`), có fallback khi chưa đồng bộ.

## 14. Checklist UI trước khi hoàn tất

- [ ] Đã kiểm tra light + dark + màu từ ảnh bìa (không có màu cứng).
- [ ] Không chuỗi cứng; có `contentDescription` hợp lý.
- [ ] Dùng component có sẵn ở §7; shape từ `ShapeCache`; icon Rounded.
- [ ] Insets đúng, nội dung không bị mini player/nav bar che.
- [ ] Lazy list có `key`; state được slice; không tính toán nặng trong composition.
- [ ] Motion dùng `Transitions.kt` / `MotionScheme.expressive()`; haptics qua `LocalAppHapticsConfig`.
- [ ] Hoạt động ở cỡ chữ lớn và RTL.
