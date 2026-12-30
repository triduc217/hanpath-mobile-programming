# DESIGN.md — hệ thiết kế HanPath Android

Phong cách: **giao diện trắng, khối nổi** (bản 1.5). Giữ cấu trúc khối bo góc có viền và bóng cứng của các bản trước (gốc từ neo-brutalism của bản web), nhưng nền trắng, viền và bóng xám nhạt, một màu nhấn cam đậm; màu sắc còn lại đến từ linh vật Bao và bộ hình dán vẽ tay (thay cho emoji của bàn phím).

Các quy tắc dưới đây được rút ra từ những bộ skill thiết kế đã tham khảo (Impeccable, Appllama app design, Hallmark, Taste Skill, frontend-design của Anthropic) và áp vào Jetpack Compose + Material 3. Mọi giá trị nằm trong code ở `ui/theme/Theme.kt`, `ui/theme/Motion.kt` và `ui/components/`.

## 1. Màu (nền trắng + pastel Figma, bản 1.6)

Bản 1.5 chỉ còn trắng và một màu nhấn nên sạch nhưng nhạt. Bản 1.6 giữ nền trắng và thêm bảng pastel của bộ Figma "Language Learning App UI Kit" (Translate Teal `#23C9B6`, Flashcard Peach `#FFCEB8`, Pronunciation Purple `#A99AFF`, Accent Coral `#FF8C82`, Level Progress Lime `#D8FFB3`, Dialog White Smoke `#F7F7F7`). Các màu này đặt cạnh nhau có tương phản thấp (xanh ngọc trên khói chỉ 1,9:1), nên chia vai rõ ràng:

| Vai trò | Màu | Dùng cho |
|---|---|---|
| Nền, bề mặt | trắng; khối phụ `#F7F7F7` (tối: `#121214` / `#1C1C1F`) | nền màn hình, thẻ |
| **Màu hành động (duy nhất)** | tím đậm `#5B4BD6`, chữ trắng 6,1:1 (tối: tím `#A99AFF`, chữ mực) | nút chính, bài đang học, thanh và vòng tiến độ, cột "hôm nay" |
| Đang chọn | tím nhạt `#E6E1FF` | tab, chip, ô đáp án vừa chọn, phần chưa kéo của thanh trượt |
| Pastel làm nền mảng | tím `#EFECFF`, xanh `#DFF7F3`, đào `#FFF0E8`, san hô `#FFECEA`, lime `#F1FFE2` | thẻ việc chính (tím), từ của hôm nay (đào), ô số liệu, nền tròn sau hình dán, thẻ cấp HSK |
| Đúng / Sai | nền xanh ngọc `#23C9B6` / san hô `#FF8C82`, chữ mực (8,2:1 / 7,6:1); chữ báo trên nền trắng `#0A7C70` / `#C9372C` | ô đáp án, câu đúng/sai, cảnh báo |
| Viền và bóng | xám `#E4E4E8` | viền 2dp, bóng cứng 3dp đổ xuống |

Quy tắc: một màu hành động; pastel chỉ làm nền, chữ trên pastel luôn màu mực; mỗi hình dán có một màu nền cố định theo ý nghĩa (`stickerTintIndex`: nghe tím, đọc xanh, viết đào, nói san hô…), mỗi cấp HSK một màu (`levelTint`), để màu mang nghĩa chứ không rải ngẫu nhiên. Chế độ tối có bộ pastel tối riêng.

## 2. Hình dạng (shape lock)

| Thành phần | Góc bo |
|---|---|
| Nhãn, chip, tab, thanh tiến độ | viên thuốc (50%) |
| Ô nhập | 12dp |
| Nút, ô đáp án, dải phản hồi | 14dp |
| Thẻ | 16dp |
| Hộp thoại, sheet | 24dp |

Viền xám 2dp (nhãn 1.5dp). Bóng cứng xám 3dp đổ thẳng xuống dưới (bản 1.5; trước đó lệch xuống phải, màu mực), **chỉ cho thứ bấm được** (nút, ô đáp án, thẻ bài học, thẻ từ của hôm nay); khi nhấn, khối dịch đúng 3dp và bóng biến mất, trông như lún vào trang. Thẻ chỉ để đọc thì phẳng, chỉ có viền. Không lồng thẻ trong thẻ.

## 3. Chữ

- **Nunito** (SIL Open Font License, `res/font`, 4 độ đậm 400/600/700/800, đã cắt chỉ giữ Latin và tiếng Việt) cho toàn bộ chữ Latin, đưa vào `Typography` của Material 3.
- Chữ Hán dùng font hệ thống (Noto CJK), tối thiểu 20sp trong bài tập; chữ lớn đặt trên "ô giấy tập viết" có đường kẻ chữ thập.
- Tiêu đề đậm 800, nhãn 700, thân bài 400. Đơn vị sp để theo cỡ chữ của máy.

## 4. Hình dán (sticker) thay emoji

Bản 1.3 bỏ hết emoji của bàn phím và ký tự ✓ ✗: emoji hiển thị khác nhau theo hãng máy, nhìn "giống app do AI làm", và không cùng nét với linh vật. Thay vào đó là các hình dán vẽ tay (26 ở bản 1.3, 35 ở bản 1.4, 59 từ bản 1.6) cùng ngôn ngữ với Bao: viền mực, màu phẳng trong bảng màu của app, có vệt sáng, và một **viền giấy bao ngoài** (kiểu sticker bế) để nổi rõ cả trên nền tối.

| Nhóm | Hình dán (`res/drawable/st_*.xml`) |
|---|---|
| Chủ đề 9 bài giáo trình | bàn tay vẫy chào · đồng hồ · túi mua sắm · bảng màu · biển chỉ đường · nắng và mây · bát đũa · va li · ngôi nhà |
| Kỹ năng / phần thi | tai nghe (nghe) · sách mở (đọc) · bút lông (viết) · bong bóng thoại (nói) |
| Số liệu | ngọn lửa (chuỗi ngày) · chồng thẻ chữ 中 (từ đã học) · lịch có dấu tích (lượt ôn) · đồng hồ báo thức (đến hạn) · bia (độ chính xác) · hai bong bóng (lượt trả lời) |
| Mục tiêu, phản hồi | lá cờ · cúp · đèn lồng (từ của hôm nay) · dấu tích tròn (đúng) · bóng đèn (gợi ý khi sai) · tờ đề (đề tổng hợp) · sách |
| Cấp HSK (bản 1.4) | mầm non (1) · đốt tre (2) · cánh diều (3) · thuyền ra khơi (4) · bảo tháp (5) · đỉnh núi (6) · vương miện (7–9) |
| Ảnh đại diện (bản 1.6) | gấu trúc · mèo · cáo · thỏ · hổ · cú · ếch · koala, mỗi con một nền pastel |
| Huy chương (bản 1.6) | đĩa đồng / bạc / vàng / tím có ruy băng san hô–tím, hình nhỏ ở giữa ghép từ hình dán sẵn có (thu nhỏ bằng `xf`); huy chương khoá màu xám có ổ khoá |
| Cài đặt, trang trí (bản 1.6) | chuông (nhắc học) · trăng (giao diện) · bánh răng (dữ liệu) · mây cát tường 祥云 (góc thẻ hồ sơ) · lấp lánh (huy chương sắp mở) |
| Điểm (bản 1.4) | sao vàng (đạt) · sao kem (chưa đạt), dùng cho mọi hàng sao: bài giáo trình, nút bài từ vựng, màn kết quả |

- Nguồn: `docs/design/stickers/stickers.py` mô tả hình khối một lần, xuất SVG (`docs/design/stickers/st_*.svg`) và Vector Drawable. Sửa hình thì sửa script rồi chạy lại.
- Dấu đúng/sai trong ô đáp án, tab đã xong, lỗi hay gặp dùng icon vector `ic_check` / `ic_close` (đường nét Material), tô màu theo theme, có mô tả cho TalkBack.
- Hình dán là nội dung, không thay icon điều hướng (thanh tab, nút quay lại, nút loa vẫn là icon nét).
- Cấp HSK có nhận diện riêng (bản 1.4): mỗi cấp là một chặng của hành trình học, từ mầm non tới vương miện, nên hình tăng dần theo độ khó chứ không gán tuỳ tiện. Mỗi cấp có hình (`levelSticker`) và tên chặng (`levelNickname`); từ bản 1.5 thẻ cấp nền trắng, màu riêng của cấp nằm ở hình. Ba chỗ dùng chung: huy hiệu đầu dòng (`LevelBadge`), thẻ cấp trong lưới ở tab Học, thẻ cấp ở đầu màn một cấp. Trước bản 1.4, cấp chỉ là số trong ô tròn vàng, nên HSK 1 và HSK 6 trông y hệt nhau.

## 5. Linh vật Bao

Gấu trúc tên **Bao (包)**, quàng khăn màu cam của app. Vẽ bằng SVG theo một bộ quy tắc: nền hình elip, viền mực 4, mỗi mảng màu có 3 sắc (gốc, sáng, bóng) từ một hướng sáng, có bóng đổ dưới chân.

| Tư thế | File | Khi nào xuất hiện |
|---|---|---|
| Vẫy tay | `bao_wave` | lời chào ở màn Hôm nay |
| Reo mừng | `bao_cheer` | làm bài đạt; học hết một cấp |
| Bối rối | `bao_oops` | chưa đạt; không tìm thấy; lỗi |
| Ngủ | `bao_sleep` | không còn thẻ nào đến hạn |
| Đọc sách | `bao_read` | đang tải; danh sách trống chờ nội dung |

Nguồn: `docs/design/mascot/bao.py` mô tả hình khối một lần, xuất cả SVG (xem trên web) lẫn Android Vector Drawable (`res/drawable/bao_*.xml`). Sửa linh vật thì sửa script rồi chạy lại, không sửa tay file XML.

Bao luôn đứng trên nền tròn vàng nhạt để mảng đen của gấu trúc vẫn nổi trên giao diện tối.

## 6. Chuyển động

Mỗi hiệu ứng phải trả lời "để làm gì". Tần suất càng cao thì hiệu ứng càng kín đáo.

| Hiệu ứng | Mục đích | Cách làm (Compose) |
|---|---|---|
| Nút/thẻ lún khi nhấn | phản hồi chạm | `animateFloatAsState` + lò xo cứng, dịch bằng `graphicsLayer` |
| Chuyển giữa các tab | giữ tab là ngang hàng | chỉ mờ dần (`fadeIn`/`fadeOut`), không trượt |
| Vào màn con / quay lại | cho biết đi sâu hay lùi ra | `slideIntoContainer` 1/8 màn hình + mờ dần, quay lại thì ngược chiều |
| Đổi thẻ từ, câu hỏi | nối mạch giữa các thẻ | `AnimatedContent` trượt theo hướng đi tới |
| Chọn sai / đúng | báo kết quả | ô sai lắc ngang một lần, ô đúng nảy nhẹ, màu đổi bằng `animateColorAsState` |
| Dải phản hồi, phần mở rộng | báo trạng thái mới | `AnimatedVisibility` (mờ dần + mở rộng) |
| Thanh tiến độ, số liệu | báo giá trị vừa đổi | `animateFloatAsState`, `animateIntAsState` (đếm từ 0) |
| Biểu đồ 7 ngày | cho thấy số liệu vừa tính | cột mọc từ đáy, cột sau trễ hơn |
| Các khối màn Hôm nay/Học | dẫn mắt từ trên xuống khi mở màn | mờ dần + trồi 16dp, trễ 45ms mỗi khối, chỉ lần đầu |
| Bao nhún | nhân vật "sống" | `rememberInfiniteTransition`, chỉ ở chỗ Bao là nhân vật chính |
| Sao ở màn kết quả | khen (khoảnh khắc hiếm) | 3 sao hình dán bật ra lần lượt bằng lò xo nảy, xoay nhẹ về thẳng |
| Hình của cấp ở đầu màn cấp | cho màn có sức sống, nhận ra đang ở cấp nào | nhấp nhô 3dp, chu kỳ 2,4 giây, chỉ một hình mỗi màn |
| Vòng tiến độ của cấp | báo giá trị khi mở màn | cung cam chạy từ 0 tới giá trị (450ms, giảm tốc) |
| Nút bài đang học | chỉ chỗ học tiếp trên lộ trình dài | quầng cam lan ra rồi tắt (1,6 giây, lặp), nhãn "Bạn ở đây" nhún, Bao vẫy tay bên cạnh; mở màn thì cuộn tới nút này |
| Nút bài trên lộ trình | dẫn mắt theo đường đi, phản hồi chạm | xuất hiện lần lượt theo chặng; nhấn thì lún vào bóng như mọi thứ bấm được |

Thời lượng: phản hồi 120ms, đổi trạng thái 240ms, chuyển màn 300ms, khoảnh khắc chính 450ms. Đường cong giảm tốc mạnh `cubic-bezier(0.23, 1, 0.32, 1)`, không dùng ease-in khi xuất hiện; ra nhanh hơn vào. Ưu tiên animate qua `graphicsLayer` (dịch, phóng, mờ) và màu; chỉ thanh tiến độ và các nhóm mở/đóng (`animateContentSize`, `AnimatedVisibility`) mới đổi kích thước bố cục.

**Giảm chuyển động:** khi máy tắt hiệu ứng (thang thời lượng animation = 0), app bỏ Bao nhún, rung lắc, đếm số và hiệu ứng xuất hiện; trạng thái vẫn đổi màu để người dùng biết kết quả. Trong `@Preview` cũng tắt các hiệu ứng này để ảnh xem trước hiện đúng giá trị cuối.

## 7. Bố cục

Mỗi màn chỉ có **một việc chính**, đặt trên cùng, là khối vàng duy nhất chứa nút cam duy nhất. Phần còn lại sắp theo mức ưu tiên từ trên xuống, một cột rộng tối đa 640dp (máy tính bảng: cột nằm giữa, không kéo giãn).

| Màn | Thứ tự đọc |
|---|---|
| Hôm nay | lời chào của Bao (kèm số thẻ cần ôn) → việc nên làm ngay (ôn thẻ / học bài tiếp) → khung "hôm nay": mục tiêu từ mới, chuỗi ngày, lượt ôn, bài tiếp theo → từ của hôm nay → lối tắt |
| Học | con đường 9 bài: nút tròn nối bằng đường dọc (liền: đã mở, đứt: còn khoá), thẻ bài bên phải → từ vựng theo cấp, mỗi cấp một dòng |
| Luyện thi | chọn cấp → đề tổng hợp → phần Nghe → Đọc → Viết (như đề HSK thật), mỗi phần một khung các dạng đề kèm điểm tốt nhất → bài đọc |
| Tiến độ | một khung tổng quan (số từ đã học dẫn đầu, ba số phụ) → biểu đồ 7 ngày → theo cấp → theo kỹ năng → lịch sử luyện đề → cài đặt |

Các mục ngang hàng (dạng đề, cấp, lối tắt, lịch sử) nằm chung một khung, ngăn bằng đường kẻ mảnh (`RowGroup`, `NavRow`), thay vì mỗi mục một thẻ nổi. Dòng trong danh sách sáng nền khi nhấn, không lún như nút.

### Chữ trên thẻ (audit UI/UX, bản 1.3)

Rà bằng các skill `ui-review` (UXKIN), `copy-check` (UI/UX Behaves), Impeccable và Taste copywriting, xem ở cỡ chữ 100% và 130%. Quy tắc rút ra:

- **Một thẻ, một ý.** Phần ít khi cần (mục tiêu bài, lưu ý, nghĩa từng từ, thông tin đồ án) gập lại thành một dòng có số mục (`ExpandableSection`), bấm mới mở.
- **Tách lời giải dài.** Lời giải đề (trung bình 150–200 ký tự, có câu tới 700) được `Explanation.parse` tách thành: ý chính trong dải phản hồi, câu mẫu có pinyin và nút nghe, nghĩa từng từ dạng ô nhỏ (gập lại).
- **Không lặp từ.** Tiêu đề mang thuật ngữ, các dòng bên dưới chỉ nói phần riêng: dưới "Nghe" là "Chọn chữ Hán", "Đúng hay sai"… chứ không phải "Nghe từ…", "Nghe câu…". Khi sai, dòng "Đáp án: X" đã có thì lời giải không nhắc lại X.
- **Dòng trong danh sách** chỉ có tên và một dòng phụ ngắn (số câu · trạng thái); không in mô tả dài.
- **Câu ngắn, ý quan trọng đứng đầu:** "Từ mới hôm nay 9/15 · Còn 6 từ nữa", "Ôn đúng lúc, nhớ lâu hơn."

### Màn một cấp HSK: lộ trình (bản 1.4)

Đánh giá trong vai người dùng khó tính, màn cũ (lưới 34 ô "Bài N" với dãy chữ Hán) trượt vì: không biết học tiếp bài nào, dãy chữ Hán không pinyin, không nghĩa thì người mới không hiểu gì, nhãn "15 từ" lặp 34 lần, cấp nào trông cũng giống nhau, không có hình và chuyển động. Màn mới dựng theo khung các app học ngôn ngữ thật (Duolingo: lộ trình nút tròn lượn trái phải có trạng thái và nhân vật đi cùng; Drops: mỗi nhóm có màu và hình riêng):

- **Thẻ cấp** ở đầu: hình của cấp, tên chặng ("Mầm non"), số từ và số bài, vòng tiến độ, **một** nút cam "Bắt đầu bài 1" / "Học tiếp bài N" / "Ôn lại từ bài 1".
- **Lộ trình**: mỗi bài là một nút tròn 72dp có chữ Hán mở đầu bài; 5 bài một chặng, có dòng "Chặng 2 · Bài 6–10" ngăn cách (cúp khi xong cả chặng); nút lệch ngang tối đa 20% bề ngang và đổi phía mỗi chặng.
- **Trạng thái nút**: xong = xanh ngọc + sao bên dưới; bài học tiếp = cam + quầng sáng + "Bạn ở đây"; chưa học = nền giấy. Dưới nút là "Bài N" và nghĩa của 3 từ đầu ("của · rồi · tôi"), để biết bài nói về gì mà không phải mở.
- **Bao đi cùng**: vẫy tay cạnh bài đang học; ở giữa các chặng khác thì đọc sách (chưa xong) hoặc reo mừng (đã xong).
- TalkBack đọc mỗi nút thành một câu ("Bài 3, đã xong, đúng 90%") và là một nút bấm.

### Trang Hồ sơ (bản 1.6)

Mở bằng ảnh đại diện ở góc tab Tiến độ (quen thuộc như các app khác) hoặc lối tắt ở màn Hôm nay. Thứ tự: thẻ đầu trang nền tím có mây cát tường (ảnh đại diện có nút bút, tên, "Đường tới HSK 3" với vòng tiến độ) → 4 ô số liệu màu → thành tích (thẻ "Sắp mở" chỉ huy chương gần xong nhất để có đích ngắn hạn, lưới 10 huy chương, bấm vào xem điều kiện) → cấp mục tiêu → cài đặt chia 6 nhóm (Cá nhân, Học tập, Giọng đọc, Nhắc học, Giao diện, Dữ liệu), mỗi nhóm một tiêu đề có hình và một thẻ. Đổi ảnh đại diện bằng bảng trượt từ dưới lên; ảnh mới hiện bằng mờ dần + phóng nhẹ.

### Quy tắc thống nhất (bản 1.3)

Mọi màn dùng chung một bộ "từ vựng" giao diện; nếu một chỗ trông khác thì chỗ đó sai:

| Thành phần | Quy tắc | Code |
|---|---|---|
| Bóng đổ | chỉ thứ bấm được mới nổi lên; thẻ đọc thì phẳng | `NeoCard` tự chọn theo `onClick` |
| Danh sách | một khung viền xám, các dòng ngăn bằng đường kẻ mảnh, mũi tên ở cuối | `RowGroup` + `NavRow`; danh sách dài (tra cứu, sổ tay) dùng `ListSegment` |
| Thanh tiến độ | luôn màu cam (màu hành động); xanh ngọc chỉ cho đúng/đạt | `NeoProgressBar` mặc định |
| Biểu đồ | các ngày màu vàng thương hiệu, hôm nay màu cam | `WeekChart` |
| Nền nhạt | chỉ dùng token `highlightSoft`, `okSoft`, `badSoft`, `accentSoft`; không pha độ trong suốt tuỳ ý | `HanPathColors` |
| Nhãn | 3 kiểu: cấp HSK (vàng), đạt/điểm (xanh ngọc), thông tin (trắng) | `Tag` |
| Tiêu đề màn | Học, Luyện thi, Tra cứu, Tiến độ cùng cỡ chữ và khoảng cách | `ScreenTitle` |
| Tiêu đề mục | một mẫu: chữ lớn, hình dán 32dp tuỳ chọn, số mục ở cuối | `SectionTitle` |
| Hình dán | 3 cỡ: 32dp (tiêu đề mục, số liệu), 36dp (đầu dòng, phản hồi), 56dp (khối việc chính, thẻ bài) | `StickerSize` |

## 8. Trạng thái

Mọi danh sách có đủ trạng thái: đang tải (Bao đọc sách), trống (Bao + lời giải thích + cách lấp đầy), lỗi (Bao bối rối + nút thử lại), không tìm thấy, và trạng thái có nội dung.

## 9. Tránh

Theo các skill đã tham khảo: không gradient tím–xanh, không hiệu ứng kính mờ, không thẻ lồng trong thẻ, không emoji của bàn phím và ký tự ✓ ✗ làm icon, không nhãn chữ nhỏ đặt phía trên tiêu đề, không lưới các ô số to bằng nhau, không nhãn chữ in hoa giãn chữ, không pháo giấy cho hành động thường ngày, không hiệu ứng lặp mãi ngoài Bao ở màn chào.
