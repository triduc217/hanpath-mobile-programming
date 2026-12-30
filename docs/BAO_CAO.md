# Báo cáo đồ án: HanPath Android

Môn Phát triển ứng dụng cho thiết bị di động (IT4785E) · Lê Đức Anh · MSSV 202417097

## 1. Bài toán

Người Việt tự học tiếng Trung theo chuẩn HSK 3.0 cần một ứng dụng trên điện thoại: học từ theo lộ trình, hiểu ngữ pháp bằng tiếng Việt, luyện 4 kỹ năng nghe – nói – đọc – viết và ôn đúng lúc sắp quên. Nhóm đã có bản web HanPath (Next.js); đồ án này viết lại thành ứng dụng Android gốc bằng Kotlin và Jetpack Compose, áp dụng đúng các kiến thức của học phần, dùng lại bộ dữ liệu (10.969 từ, 573 điểm ngữ pháp, 9 bài giáo trình, 102 bài đọc, khoảng 12.000 câu luyện đề).

## 2. Kiến trúc

Theo kiến trúc khuyến nghị ở Bài 7–9: UI layer → (domain) → data layer, dữ liệu một chiều.

```
Composable (Screen, không trạng thái)  ──sự kiện──▶  ViewModel  ──gọi──▶  Repository (interface)
        ▲                                             │                    │
        └──────── UiState (StateFlow) ◀───────────────┘                    ├─ Room (SSOT: tiến độ, từ vựng)
                                                                           ├─ DataStore (cài đặt)
                                                                           ├─ Assets JSON (Moshi)
                                                                           ├─ Retrofit (thứ tự nét) + cache Room
                                                                           └─ Coil (ảnh động thứ tự nét)
WorkManager (ReminderWorker) ──đọc──▶ Repository  ──▶  thông báo nhắc học mỗi ngày
```

- **Single source of truth**: tiến độ học nằm duy nhất trong Room; màn hình chỉ quan sát `Flow`.
- **UDF**: mỗi màn hình có một `XxxUiState` (data class), ViewModel cập nhật bằng `_uiState.update { it.copy(...) }`; UI gửi sự kiện qua lambda.
- **State hoisting**: mỗi màn hình tách `XxxRoute` (có ViewModel) và `XxxScreen` (không trạng thái, nhận state + callback; màn nhiều sự kiện gom vào `XxxEvents`) để @Preview và test.
- **Chữ giao diện trong `res/values/strings.xml`** (321 chuỗi): Composable gọi `stringResource()`; ViewModel không giữ Context nên trả về `UiText.Res(R.string.xxx, tham số)`; tầng domain chỉ giữ mã (enum), nhãn hiển thị ánh xạ ở `ui/components/Labels.kt`. Nội dung học (từ vựng, ngữ pháp, giáo trình) là dữ liệu nên nằm trong `assets/data` và `Curriculum.kt`.
- **DI thủ công**: `AppContainer` trong `HanPathApplication`, ViewModel tạo qua `viewModelFactory { initializer { … } }` với `APPLICATION_KEY` và `createSavedStateHandle()`.
- **Domain thuần Kotlin** (`domain/`): SM-2, luật mở bài, sinh câu hỏi, chấm đề, đọc path SVG — không phụ thuộc Android nên test bằng JUnit trên JVM.

## 3. Cơ sở dữ liệu Room (8 bảng)

| Bảng | Nội dung | Thao tác |
|---|---|---|
| `words` | 10.969 từ HSK + từ riêng giáo trình; cột `pinyin_key`, `vi_key` để tra không dấu | nạp lần đầu, `@Query` tra cứu với `LIKE`, `ORDER BY CASE` |
| `srs_cards` | thẻ ôn: từ × kỹ năng, ease, interval, due | `@Upsert`, `Flow` đếm thẻ đến hạn, `JOIN words` thống kê theo cấp |
| `study_days` | lượt ôn, số câu đúng, từ mới mỗi ngày | chuỗi ngày học, biểu đồ 7 ngày |
| `lesson_progress` | bài 15 từ đã học, điểm | khoá chính ghép (level, lesson_index) |
| `unit_progress` | 4 bước của bài giáo trình, điểm cao nhất | mở bài theo điểm 80% |
| `exam_results` | kết quả luyện đề | `@Insert`, `autoGenerate` |
| `bookmarks` | sổ tay từ + ghi chú | `@Insert`, `@Update`, `@Delete`, `JOIN` |
| `stroke_cache` | JSON thứ tự nét tải từ mạng | offline-first |

DataStore lưu: chế độ giao diện, hiện pinyin, tốc độ đọc, mục tiêu từ mỗi ngày, kỹ năng ôn, bật/tắt và giờ nhắc học, phiên bản dữ liệu đã nạp.

## 4. Thiết kế giao diện

Phong cách **giao diện trắng, khối nổi** (từ bản 1.5; trước đó là "brutalism thân thiện" vàng–cam, viền mực): khối bo góc có viền và bóng cứng xám nhạt, có linh vật gấu trúc **Bao** dẫn dắt và một bộ hình dán vẽ tay cùng nét với Bao. Chi tiết và lý do từng quyết định ở [DESIGN.md](DESIGN.md).

- **Theme Material 3 tuỳ biến** (Bài 6): bộ màu sáng/tối riêng, `Shapes` theo một bộ góc bo cố định, `Typography` dùng font **Nunito** đặt trong `res/font`.
- **Linh vật Bao**: 5 tư thế (chào, reo mừng, bối rối, ngủ, đọc sách) vẽ bằng SVG rồi xuất sang **Vector Drawable** (`res/drawable/bao_*.xml`) bằng script `docs/design/mascot/bao.py`. Mỗi tư thế gắn với một khoảnh khắc: chào ở màn Hôm nay, khen khi đạt, an ủi khi chưa đạt hoặc không tìm thấy, ngủ khi hết thẻ ôn, đọc sách khi đang tải.
- **Hình dán thay emoji** (bản 1.3): 26 hình vẽ bằng script `docs/design/stickers/stickers.py`, xuất ra **Vector Drawable** `res/drawable/st_*.xml` và SVG. Viền mực, màu phẳng của app, viền giấy bao ngoài để rõ trên nền tối. Dấu đúng/sai dùng icon vector `ic_check`/`ic_close` thay ký tự ✓ ✗. Không còn emoji của bàn phím ở đâu trong app.
- **Ảnh minh hoạ từ vựng và audit UI/UX** (bản 1.7): 316 ảnh nguồn mở OpenMoji (CC BY-SA 4.0) ghép với 538 từ HSK (soát tay HSK 1–3, luật chặt cho HSK 4–7), hiện ở thẻ học, chi tiết từ, tra cứu, sổ tay, từ của hôm nay; thêm dạng câu hỏi "Hình này là từ nào?" trong bài kiểm tra sau mỗi bài từ. Sửa 9 mục audit: hoàn tác khi xoá từ khỏi sổ tay (Snackbar), cột "hôm nay" ở chế độ tối, viền ô nhập đạt 3:1, cấu tạo chữ không còn ký hiệu bố cục khó hiểu, nút "Tiếp" là nút chính khi học thẻ, sổ tay trống có nút "Tra từ", dòng "Xem cả" trông bấm được, dòng cấp HSK không chật khi chữ 130%, hình đầu dòng thống nhất nền tròn.
- **Đánh giá theo heuristic Nielsen và sửa** (bản 1.8): làm bài kiểm tra hoặc đề dở mà bấm quay lại thì hỏi trước ("Đã làm 7/19 câu…", hai nút Làm tiếp / Thoát); câu nghe có lối "Không nghe được lúc này" (tạm bỏ câu nghe 15 phút, không tính điểm, dùng cho bài kiểm tra, đề và ôn tập); biểu đồ 7 ngày trống thay bằng câu hướng dẫn và nút "Vào học"; Hôm nay, Tiến độ, Hồ sơ có khung chờ cùng bố cục khi đang tải; nút chính ghi "Bắt đầu bài 1" với bài chưa mở, khớp trang HSK; dòng bài từ vựng ghi rõ "Từ vựng HSK 1 · bài 1" và ẩn khi trùng thẻ trên; Hồ sơ bỏ bốn ô số lặp với Tiến độ, thay bằng lối "Xem tiến độ"; đề nghe viết gọn ("Chọn từ vừa đọc", "Phát lại", "Phát chậm"), mục Giọng đọc bớt lặp chữ; 8 trang con (bài, đề, cấp HSK, bài giáo trình, chi tiết từ, luyện thi, bài đọc, ôn tập) có màn lỗi với Thử lại / Quay lại; thẻ ôn hiện ảnh minh hoạ sau khi trả lời.
- **Sửa lỗi lưu kết quả hai lần** (bản 1.8.1): bấm "Câu tiếp" / "Xem kết quả" liên tiếp ở câu cuối từng lưu bài kiểm tra hoặc đề hai lần, làm tỉ lệ đúng ở Tiến độ vượt 100%. Nay chỉ lưu một lần; có test cho cả bài kiểm tra và đề.
- **Bảng màu pastel, trang Hồ sơ, thành tích** (bản 1.6): bảng màu lấy từ bộ Figma "Language Learning App UI Kit" (xanh ngọc, đào, tím, san hô, lime trên nền trắng), pastel chỉ làm nền mảng, chữ trên pastel màu mực, nút chính tím đậm `#5B4BD6` (chữ trắng 6,1:1). Thêm 24 hình dán (8 ảnh đại diện con vật, 10 huy chương, huy chương khoá, chuông, trăng, bánh răng, mây cát tường, lấp lánh). Trang Hồ sơ mới: ảnh đại diện, tên, cấp mục tiêu với vòng tiến độ, 4 ô số liệu màu, 10 thành tích tính từ dữ liệu sẵn có (`domain/stats/Achievements.kt`), và toàn bộ cài đặt chia nhóm (trước đây dồn cuối màn Tiến độ).
- **Giao diện trắng** (bản 1.5): bỏ nền kem, viền mực đen và các thẻ tô vàng/xanh/cam; nền trắng, viền và bóng xám nhạt (bóng chỉ đổ xuống), một màu nhấn cam đậm cho nút và tiến độ với chữ trắng đạt tương phản WCAG AA. Màu sắc chỉ còn ở hình dán và linh vật.
- **Hình và lộ trình** (bản 1.4): thêm 9 hình dán (7 huy hiệu cấp từ mầm non tới vương miện, sao đạt/chưa đạt), mỗi cấp HSK có hình, tên chặng và nền màu riêng. Màn một cấp dựng lại theo kiểu lộ trình của Duolingo: thẻ cấp có vòng tiến độ, các bài là nút tròn lượn theo chặng 5 bài, bài học tiếp có quầng sáng và Bao đứng cạnh, mở màn là cuộn tới đó. Mục "Từ vựng theo cấp" ở tab Học thành lưới thẻ cấp có hình.
- **Bố cục** (bản 1.3): mỗi màn một việc chính đặt trên cùng (khối vàng, nút cam duy nhất); một cột rộng tối đa 640dp; các mục ngang hàng gom vào một khung ngăn bằng đường kẻ (`RowGroup`, `NavRow`) thay vì nhiều thẻ nổi; màn Học vẽ thành con đường các bài nối nhau; màn Hôm nay và Tiến độ bỏ lưới 4 ô số bằng nhau, dùng một khung có số chính dẫn đầu.
- **Thống nhất kiểu dáng**: chỉ thứ bấm được mới có bóng đổ; mọi danh sách cùng một khung có đường kẻ; thanh tiến độ luôn màu cam; nhãn 3 kiểu; tiêu đề màn và tiêu đề mục mỗi loại một mẫu; hình dán 3 cỡ (bảng quy tắc trong DESIGN.md).
- **Thành phần**: bong bóng thoại của Bao, khối kết quả có 3 sao, ô giấy tập viết cho chữ Hán, dải phản hồi đúng/sai, thẻ "Từ của hôm nay", ô nhập tên để Bao chào đúng tên, huy hiệu cấp HSK.
- **Chuyển động có mục đích**: lún khi nhấn, chuyển màn theo trục ngang (tab chỉ mờ dần), thẻ từ trượt theo hướng đi, đáp án sai lắc và đáp án đúng nảy, số liệu đếm lên, cột biểu đồ mọc lên, sao bật ra ở màn kết quả. Tắt khi máy bật chế độ giảm chuyển động.
- Thiết kế dựa trên các bộ skill UI/UX đã tham khảo (Impeccable, Appllama app design, Hallmark, Taste Skill, frontend-design của Anthropic): một màu hành động, một bộ góc bo, không dùng emoji hay ký tự làm icon, không nhãn nhỏ đặt trên tiêu đề, đủ trạng thái tải/trống/lỗi, mọi hiệu ứng phải có lý do.

### Phần Luyện thi (sửa ở bản 1.3)

Rà lại dữ liệu đề và cách app dùng nó, tìm ra ba lỗi làm câu hỏi sai, cộng với bố cục chưa giống đề thật:

| Vấn đề | Trước | Sau |
|---|---|---|
| Nghe hội thoại: 4–6 câu hỏi dùng chung một đoạn | xáo lẫn mọi câu rồi lấy 10, nên một đoạn bị cắt vụn, nghe lại đoạn cũ giữa lượt, câu hỏi sai thứ tự | `ExamRound.pick` chọn trọn từng đoạn, giữ thứ tự câu; khung đoạn hội thoại ghi tình huống, "câu 2/4 của đoạn này", chỉ tự đọc ở câu đầu của đoạn; xem lại lời thoại thì dòng chứa đáp án được tô |
| HSK 2 "nhìn pinyin viết chữ" (15 câu) | pinyin nằm ở trường `stemPy` không được đọc, câu chỉ còn chỗ trống | thêm `stemPinyin` cho dạng gõ chữ, hiện ngay dưới câu |
| HSK 2 "chữ thiếu bộ phận" (15 câu) | in nguyên câu, chữ cần hỏi hiện đầy đủ, tức là lộ đáp án | đọc `mark/shown/full`; chữ đó chỉ hiện phần còn lại cạnh ô trống nét đứt, trả lời xong mới hiện chữ đủ |
| Câu phần Đọc có kèm âm thanh | tự đọc to câu hỏi | phần Đọc không tự phát, có nút "Nghe câu hỏi" |
| Bố cục màn Luyện | hai hàng tab chồng nhau (cấp, đề/bài đọc), các dạng đề xếp phẳng | một hàng chọn cấp; **đề tổng hợp** theo thứ tự đề HSK thật (Nghe → Đọc → Viết, mỗi dạng 2 câu, dạng hội thoại một đoạn) có điểm theo từng phần; các dạng đề chia theo phần thi, mỗi dạng hiện điểm tốt nhất hoặc "Chưa làm"; bài đọc ở cuối, hiện 4 bài và nút "Xem cả" |

**Gọn chữ (audit UI/UX):** lời giải của gần 10.000 câu được tách thành ý chính / câu mẫu / nghĩa từng từ (gập lại); các dòng dạng đề chỉ còn tên ngắn và "số câu · trạng thái"; mục tiêu và lưu ý của bài giáo trình gập lại. Chi tiết ở mục "Chữ trên thẻ" của [DESIGN.md](DESIGN.md).

`AssetDataTest.examQuestions_extraFieldsMapped` kiểm tra lại cả ba chỗ trên với dữ liệu thật của 7 cấp; `AssetDataTest.examRounds_onRealData` và `ExamRoundTest` kiểm tra cách chọn câu. Đề tổng hợp thực tế có 17–22 câu tuỳ cấp.

## 5. Đối chiếu với nội dung học phần

| Bài | Kiến thức | Áp dụng trong project |
|---|---|---|
| 1 Kotlin cơ bản | `val/var`, null safety `?.` `?:`, `when`, vòng lặp, collection | khắp `domain/`; ví dụ `TextUtils.pinyinKey`, `SrsEngine.review` |
| 2 Hàm | hàm biểu thức, tham số mặc định, lambda, hàm bậc cao, `filter/map/flatMap`, sequence | `QuizGenerator.question` (asSequence + filter + distinct), callback điều hướng `(Int) -> Unit` |
| 3 Lớp & đối tượng | `data class` + `copy`, `enum class`, `sealed interface`, `object`, `companion object`, extension function, interface | `SrsCard`, `Skill`/`Grade`, `ExamQuestion`, `SvgPathParser`, `CreationExtras.container()`, các `Repository` |
| 4 App Compose đầu tiên | `ComponentActivity`, `enableEdgeToEdge`, `setContent`, `Scaffold`, `Modifier`, `@Preview`, chuỗi trong `strings.xml`, Gradle version catalog, khả năng tiếp cận (≥ 48dp, `contentDescription`, `clearAndSetSemantics`, tương phản) | `MainActivity`, `gradle/libs.versions.toml`, `res/values/strings.xml` + `stringResource`, 24 hàm Preview (annotation `@HanPathPreviews` vẽ bản sáng và tối, `@TabletPreview` cho màn rộng, dữ liệu mẫu ở `ui/preview/PreviewData.kt`), `NeoButton` cao ≥ 48dp, `SpeakButton` có mô tả |
| 5 Xây dựng UI | `Button`, `TextField` + `KeyboardOptions`, `Checkbox`, `Switch`, `RadioButton`, `Slider`, `remember`, state hoisting, unit test AAA, Compose UI test | ô gõ chữ Hán trong luyện đề, ô nhập tên gọi (`KeyboardCapitalization.Words`, `ImeAction.Done`), trang Hồ sơ: ô tên, chọn cấp mục tiêu, RadioButton giao diện, Switch pinyin/nhắc học, Slider mục tiêu/tốc độ đọc/giờ nhắc, Checkbox kỹ năng ôn, bảng chọn ảnh đại diện (`ModalBottomSheet`), `XxxRoute`/`XxxScreen`, `src/test`, `ChoiceQuestionUiTest` |
| 6.1 Danh sách | `LazyColumn` + `items`, `LazyVerticalGrid` + `GridCells.Adaptive`, `Card`, adaptive icon, vector drawable | danh sách tra cứu, Hôm nay, Học, Luyện thi, Tiến độ (`LazyColumn`, một cột rộng tối đa 640dp); màn Học là một `LazyVerticalGrid` + `GridCells.Adaptive(150.dp)`: tiêu đề và con đường bài giáo trình chiếm trọn hàng (`GridItemSpan(maxLineSpan)`), thẻ các cấp HSK tự chia cột (điện thoại 2 cột, máy tính bảng 3–4 cột); lộ trình bài từ vựng của một cấp là `LazyColumn` có cuộn tới bài đang học (`animateScrollToItem`); icon 汉 (foreground/background, vùng an toàn 66dp); 20 icon nét + 35 hình dán + 5 tư thế Bao đều là vector drawable |
| 6.2 Material 3 | `MaterialTheme` (color roles, typography, shapes), font tuỳ chỉnh, sáng/tối, `TopAppBar`, thứ tự Modifier, `animate*AsState`, `AnimatedVisibility`, `AnimatedContent`, `animateContentSize`, `rememberInfiniteTransition`, semantics | `ui/theme/Theme.kt` (giao diện trắng trên M3, bộ màu sáng/tối riêng, font Nunito trong `res/font`), `ui/theme/Motion.kt` (bộ thời lượng, đường cong, lò xo dùng chung), linh vật Bao là vector drawable, thẻ từ/câu hỏi đổi bằng `AnimatedContent`, số liệu đếm bằng `animateIntAsState`, Bao nhún bằng `rememberInfiniteTransition`, `neoBox` (bóng → nền → viền), màu đáp án `animateColorAsState`, biểu đồ cột `animateFloatAsState`, nhóm ngữ pháp `animateContentSize`, `stateDescription`, `heading()` |
| 7 Điều hướng & kiến trúc | vòng đời Activity, `rememberSaveable`, ViewModel + `StateFlow` + UiState, Navigation Compose (route, tham số, `popBackStack`, callback), Intent ngầm định, WindowSizeClass | log vòng đời ở `MainActivity`, `LifecycleEventEffect(ON_RESUME)`, route có tham số `level/{level}`, `NavigationBar`/`NavigationRail`/`PermanentNavigationDrawer` theo Compact/Medium/Expanded, list–detail ở Tra cứu, Intent ACTION_SEND/ACTION_VIEW/RECOGNIZE_SPEECH |
| 8 Kết nối Internet | coroutine (`launch`, `async/await`, `withContext`, `withTimeout`, dispatcher), Retrofit + Moshi + KSP, repository, DI thủ công, UiState loading/success/error, Coil (`AsyncImage`, `ImageRequest`), WorkManager | `StrokeApiService`, `StrokeViewModel` (tải song song từng chữ bằng `async`, giới hạn 15 giây), `AssetContentSource` (đọc trên `Dispatchers.IO`), `AppContainer` (một `OkHttpClient` dùng chung cho Retrofit và Coil); `StrokeOrderGifs`: `AsyncImage` tải ảnh động thứ tự nét từ Wikimedia Commons, `onSuccess`/`onError` để ẩn chữ không có ảnh; `ReminderWorker` (`CoroutineWorker`) + `PeriodicWorkRequest` 24 giờ, `enqueueUniquePeriodicWork(UPDATE)`, kênh thông báo, xin quyền `POST_NOTIFICATIONS` bằng `rememberLauncherForActivityResult` |
| 9 Lưu trữ | Flow (`map`, `combine`, `flatMapLatest`, `debounce`, `distinctUntilChanged`), Room (Entity, DAO, Database singleton `@Volatile`), `stateIn(WhileSubscribed(5_000))`, Preferences DataStore | `data/local/`, `LookupViewModel` (debounce + flatMapLatest), `TodayViewModel` (combine nhiều Flow), `UserPreferencesRepository` |

## 6. Kiểm thử

131 test, tất cả chạy được trên máy tính bằng `./gradlew testDebugUnitTest` (không cần máy ảo):

| Thư mục | Test | Nội dung |
|---|---|---|
| `src/test` | 60 test domain, dữ liệu, ViewModel | câu hỏi "nhìn ảnh, chọn chữ" chỉ dùng cho từ có ảnh, cấu tạo chữ bỏ ký hiệu bố cục; `AchievementsTest` (huy chương mở đúng mốc, tiến độ không vượt 1, gợi ý huy chương gần mở nhất); `AssetDataTest` đọc toàn bộ 28 file JSON thật trong assets bằng adapter Moshi của app và kiểm tra các trường phụ của đề (pinyin riêng, chữ thiếu bộ phận, nhóm hội thoại); `ExplanationTest` (tách lời giải dài thành ý chính / câu mẫu / nghĩa từng từ, bỏ đáp án nhắc lại), `ExamRoundTest` (giữ trọn đoạn hội thoại, đề tổng hợp đúng thứ tự Nghe → Đọc → Viết), và chạy thử cách chọn câu trên dữ liệu thật của cả 7 cấp với 10 lần xáo (lượt không trùng câu, đoạn hội thoại liền mạch, đề tổng hợp 15–25 câu đủ ba phần, câu sắp xếp đủ chữ, câu đúng/sai khớp câu nghe); SM-2, pinyin/tiếng Việt, luật lộ trình, chuỗi ngày học, sinh câu hỏi, đọc path SVG, chấm 4 dạng đề; `ViewModelTest` với repository giả (`Fakes.kt`) và `Dispatchers.setMain` |
| `src/test` | `ReminderTest` (4) | giờ chạy lần đầu của lịch nhắc, địa chỉ ảnh Commons, `ReminderWorker` gửi thông báo khi bật nhắc và chưa học, im lặng khi tắt (`TestListenableWorkerBuilder`, kiểm tra thông báo bằng Robolectric) |
| `src/test` | `PreviewRenderTest` (50), `LargeTextRenderTest` (6) | vẽ thử mọi hàm `@Preview` (34 màn hình/thành phần, có trang Hồ sơ, bảng chọn ảnh đại diện, câu hỏi chọn hình, màn lỗi, khung chờ, câu nghe kể cả linh vật, đoạn hội thoại, chữ thiếu bộ phận, lời giải đã tách, kết quả đề tổng hợp; thêm bản tối cho 16 màn), và vẽ lại 6 màn chính ở cỡ chữ 130% để soát chữ bị tràn hoặc dồn khối và lưu ảnh vào `app/build/outputs/previews` |
| `src/test` | `AppRunTest` (1) | chạy cả app như người dùng: mở `MainActivity`, chờ nạp 10.969 từ vào Room, rồi đi qua Hôm nay → Học → Bài 1 → lộ trình từ vựng HSK 1 (cuộn tới bài 7, bấm nút mở bài) → Luyện thi → Đề tổng hợp → Tra cứu (gõ "xuesheng", mở 学生) → Tiến độ → Hồ sơ (bấm ảnh đại diện, cuộn tới cài đặt); lưu ảnh từng bước vào `app/build/outputs/run`. Bắt lỗi lúc chạy mà `@Preview` không thấy (nạp dữ liệu, ViewModel factory, điều hướng, đọc assets) |
| `src/test` | `FriendlyDesignTest` (3) | lời chào theo buổi, "từ của hôm nay" cố định trong ngày và đổi sang ngày sau, số sao theo điểm |
| `src/sharedTest` | `ChoiceQuestionUiTest` (2), `DatabaseTest` (3), `ReminderSchedulingTest` (2) | Compose UI test (chọn sai → hiện đáp án đúng, khoá lựa chọn); Room trong bộ nhớ (tra cứu, tạo 4 thẻ ôn, chấm thẻ, sổ tay JOIN và xoá); WorkManager (`WorkManagerTestInitHelper`: đặt lịch hai lần chỉ còn một việc, huỷ lịch) |

`src/sharedTest` được khai báo là thư mục nguồn của cả `test` và `androidTest` trong `app/build.gradle.kts`, nên cùng một file chạy hai cách: trên máy tính qua Robolectric, và trên điện thoại/máy ảo qua `./gradlew connectedDebugAndroidTest`. Thư mục `HanPath-APK/` có sẵn file APK test và script chạy các test này trên điện thoại thật mà không cần cài Android Studio.

Android Lint (`./gradlew lintDebug`): 0 lỗi; các cảnh báo còn lại chỉ là thư viện có bản mới hơn và icon app.

## 7. Hạn chế và hướng phát triển

- Đăng nhập Google và đồng bộ tiến độ với máy chủ của bản web chưa làm (backend web dùng cookie trình duyệt); tiến độ hiện lưu trên máy.
- Thành tích "Thử sức" và "Tuyệt đối" tính trên 10 đề gần nhất; chuỗi ngày học dùng chuỗi hiện tại (chưa lưu chuỗi dài nhất).
- Viết tay chưa tự chấm nét, người học so với hoạt ảnh thứ tự nét rồi tự chấm.
- Ảnh động thứ tự nét của Wikimedia Commons chỉ có cho một phần chữ (đo được khoảng 43% chữ HSK 1, 25% HSK 2, 11% HSK 3); chữ không có ảnh thì app ẩn đi và vẫn còn hoạt ảnh vẽ từ dữ liệu hanzi-writer.
- Bài giảng soạn riêng mới có cho HSK 1–3; HSK 4 → 7–9 học theo từ vựng, ngữ pháp đề cương, bài đọc và luyện đề.
