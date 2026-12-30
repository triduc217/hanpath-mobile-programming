# 汉 HanPath Android — đồ án môn Lập trình thiết bị di động (IT4785E)

Ứng dụng Android tự học tiếng Trung HSK 3.0 (HSK 1 → 7–9), viết lại hoàn toàn bằng **Kotlin + Jetpack Compose + Material 3** từ bản web HanPath (Next.js). Giao diện tiếng Việt, chạy offline; chỉ dữ liệu thứ tự nét (Retrofit) và ảnh động thứ tự nét (Coil) tải từ mạng lần đầu rồi lưu lại.

- Sinh viên: Lê Đức Anh — MSSV 202417097
- Môn: Phát triển ứng dụng cho thiết bị di động (IT4785/IT4785E), lớp 171186, học kỳ 20261, ĐHBK Hà Nội

## Chức năng

| Tab | Chức năng |
|---|---|
| Hôm nay | Bước học tiếp theo, số thẻ đến hạn, chuỗi ngày học, mục tiêu từ mới, biểu đồ 7 ngày |
| Học | Lộ trình 9 bài giáo trình HSK 1–3 (Từ mới → Ngữ pháp dạng slide → Luyện tập có đáp án mẫu → Kiểm tra 20 câu, đạt 80% mở bài sau); từ vựng theo cấp HSK 1 → 7–9, mỗi bài 15 từ, có thẻ từ, câu ví dụ, thứ tự nét và bài trắc nghiệm |
| Luyện | Luyện đề theo dạng đề HSK (nghe, đọc, viết; 4 dạng câu: chọn đáp án, đúng/sai, sắp xếp câu, gõ chữ Hán) và 102 bài đọc phân cấp có chú giải |
| Tra cứu | Từ điển 10.969 từ: tra bằng chữ Hán, pinyin có/không dấu, tiếng Việt không dấu; chi tiết từ, cấu tạo chữ, thứ tự nét, câu ví dụ, sổ tay có ghi chú |
| Tiến độ | Thống kê theo cấp và kỹ năng, lịch sử luyện đề, cài đặt (giao diện sáng/tối, pinyin, tốc độ đọc, mục tiêu, kỹ năng ôn, nhắc học hằng ngày) |

Nhắc học: bật trong tab Tiến độ và chọn giờ. WorkManager chạy mỗi ngày một lần vào giờ đó, kể cả khi đã tắt app; nếu hôm đó chưa học, app gửi thông báo kèm số thẻ đang chờ ôn. Từ Android 13 app xin quyền gửi thông báo đúng lúc bật nhắc.

Ôn tập lặp lại ngắt quãng (SM-2) cho 4 kỹ năng của mỗi từ: **Đọc** (thấy chữ, chọn nghĩa), **Nghe** (nghe, chọn chữ), **Viết** (viết tay lên ô chữ điền rồi so với thứ tự nét), **Nói** (đọc to, nhận dạng giọng nói qua Intent; máy không có thì tự chấm).

## Chạy project

**Cách 1 — chỉ cài app lên điện thoại (không cần Android Studio).** File cài sẵn nằm ở `../HanPath-APK/HanPath-1.1.apk`. Chép file sang điện thoại Android 7.0 trở lên, mở file, cho phép "Cài ứng dụng không rõ nguồn gốc" khi máy hỏi, rồi cài.

**Cách 2 — mở bằng Android Studio để xem và sửa code.**
1. Cài **Android Studio** (bản mới nhất), mở thư mục `HanPathAndroid` này (File → Open).
2. Đợi Gradle Sync xong (lần đầu tải Gradle 9.4.1 và thư viện, cần mạng).
3. Chọn máy ảo (Device Manager → API 35 trở lên, có Google Play để có giọng đọc tiếng Trung) hoặc cắm điện thoại, bấm **Run**.
4. Lần mở đầu tiên app nạp 10.969 từ vào cơ sở dữ liệu (vài giây).
5. Mở một file màn hình (ví dụ `ui/today/TodayScreen.kt`) và chọn chế độ **Split** để xem các `@Preview` (bản sáng và tối).

Kiểm thử (131 test, chi tiết ở `docs/BAO_CAO.md`):
- Trên máy tính, không cần máy ảo: `./gradlew testDebugUnitTest` hoặc chuột phải `app/src/test` → Run Tests. Gồm test domain, dữ liệu, ViewModel, WorkManager, vẽ thử mọi `@Preview`, một lượt chạy cả app qua 5 tab (`AppRunTest`, ảnh chụp ở `app/build/outputs/run`), và các test giao diện/Room trong `app/src/sharedTest` (chạy bằng Robolectric).
- Trên điện thoại thật hoặc máy ảo: `./gradlew connectedDebugAndroidTest` chạy các test trong `app/src/sharedTest`. Không có Android Studio thì dùng `../HanPath-APK/chay-test-tren-dien-thoai.command` (xem `../HanPath-APK/HUONG-DAN.md`).

Giọng đọc: từ HSK 1–2 có ghi âm người thật đóng gói trong app. Các từ và câu còn lại dùng giọng đọc tiếng Trung của máy (Cài đặt → Hệ thống → Ngôn ngữ → Chuyển văn bản thành giọng nói). Tab Tiến độ có nút "Nghe thử" và "Cài đặt giọng đọc".

## Giao diện

Nền trắng + bảng pastel lấy từ bộ Figma "Language Learning App UI Kit" (bản 1.6), nút chính tím, linh vật gấu trúc **Bao**, trang Hồ sơ có ảnh đại diện, thành tích và cài đặt, bo góc, 59 hình dán vẽ tay thay cho emoji của bàn phím, 316 ảnh minh hoạ từ vựng nguồn mở OpenMoji (CC BY-SA 4.0, xem `docs/design/vocab-images/`) (mỗi cấp HSK có hình riêng, từ mầm non tới vương miện), màn từ vựng của mỗi cấp là một lộ trình nút bài kiểu Duolingo, chuyển động có mục đích (tắt khi máy bật giảm chuyển động). Quy tắc thiết kế: [docs/DESIGN.md](docs/DESIGN.md). Hình gốc (SVG) và script sinh vector drawable: Bao ở `docs/design/mascot/`, hình dán ở `docs/design/stickers/`. Font Nunito theo giấy phép SIL OFL (`docs/design/licenses/`).

## Không có thư mục ẩn

Project không chứa thư mục ẩn nào. Bộ đệm mà Gradle và Kotlin thường đặt trong `.gradle` và `.kotlin` được chuyển vào thư mục `build-cache/`:
- `gradle.properties`: `org.gradle.projectcachedir=build-cache/gradle`
- `local.properties`: `kotlin.project.persistent.dir=<đường dẫn tuyệt đối tới>/build-cache/kotlin` (Kotlin chỉ nhận đường dẫn tuyệt đối, nên dòng này nằm trong `local.properties` là file riêng của từng máy). Nếu chuyển project sang máy khác, sửa lại đường dẫn này cho đúng máy đó.

Riêng Android Studio luôn tự tạo thư mục `.idea` khi mở project; đó là thư mục cấu hình của IDE, không phải của project. Công cụ `adb` (khi chạy test trên điện thoại) tạo thư mục `~/.android` trong thư mục nhà của máy, không nằm trong project.

## Cấu trúc mã nguồn

```
app/src/main/java/com/hust/hanpath/
├── HanPathApplication.kt      Application giữ AppContainer (DI thủ công), cấu hình Coil
├── MainActivity.kt            Activity duy nhất, ghi log vòng đời, tính WindowSizeClass
├── domain/                    Logic thuần Kotlin, không phụ thuộc Android (dễ test)
│   ├── srs/SrsEngine.kt       Thuật toán SM-2, enum Skill, Grade
│   ├── curriculum/            Luật lộ trình (80% để mở bài), thông tin 9 bài
│   ├── quiz/QuizGenerator.kt  Sinh câu trắc nghiệm 4 lựa chọn
│   ├── exam/ExamQuestion.kt   4 dạng câu luyện đề (sealed interface) + chấm điểm
│   ├── stroke/StrokePath.kt   Đọc đường SVG thứ tự nét
│   ├── search/, stats/, text/ Tra cứu, chuỗi ngày học, xử lý pinyin/tiếng Việt
│   └── model/Models.kt        Model dùng cho UI (data class)
├── data/
│   ├── AppContainer.kt        Tạo Room, DataStore, Retrofit, repository
│   ├── local/                 Room: Entities, DAOs, HanPathDatabase (8 bảng)
│   ├── prefs/                 Preferences DataStore (cài đặt)
│   ├── remote/                Retrofit + Moshi (dữ liệu thứ tự nét), địa chỉ ảnh Wikimedia
│   ├── content/               Đọc JSON trong assets bằng Moshi
│   └── repository/            Interface + bản cài đặt của từng repository
├── platform/SpeechPlayer.kt   TextToSpeech + MediaPlayer
├── work/                      WorkManager: ReminderWorker, ReminderScheduler (nhắc học hằng ngày)
└── ui/
    ├── HanPathApp.kt          NavHost + điều hướng thích ứng (bottom bar / rail / drawer)
    ├── AppViewModelProvider.kt Factory tạo mọi ViewModel
    ├── theme/                 Material 3: màu, chữ Nunito, hình dạng, bộ chuyển động (Motion.kt)
    ├── components/            Thành phần dùng chung: NeoCard, NeoButton, linh vật Bao (Mascot.kt), StrokeOrderCanvas, DrawingPad, StrokeOrderGifs (Coil),
    │                          UiText (chữ từ ViewModel), Labels (nhãn enum lấy từ strings.xml)
    ├── preview/               Dữ liệu mẫu và annotation cho @Preview
    └── today/ learn/ review/ practice/ lookup/ progress/   Mỗi màn hình: Route + Screen + ViewModel + UiState
app/src/main/res/values/strings.xml   Toàn bộ chữ trên giao diện (321 chuỗi)
app/src/test/        Test chạy trên máy tính (JVM, Robolectric)
app/src/sharedTest/  Test chạy được cả trên máy tính lẫn trên điện thoại
```

Chi tiết kiến trúc, cơ sở dữ liệu và bảng đối chiếu với từng bài giảng: [docs/BAO_CAO.md](docs/BAO_CAO.md).

## Nguồn dữ liệu

complete-hsk-vocabulary (MIT), đề cương HSK 3.0 (ivankra/hsk30), chinese-example-sentences, hanzi-writer-data / Make Me a Hanzi (Arphic Public License), bài nghe QuizLingo (dùng có phép tác giả), hsk-trainer (GPL-3.0). Dữ liệu lấy từ bản web HanPath (`../web-original/public/data`). Font Nunito (SIL Open Font License). Ảnh động thứ tự nét tải lúc chạy từ Wikimedia Commons Stroke Order Project (giấy phép Creative Commons, ghi nguồn ngay dưới ảnh).
