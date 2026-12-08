# Session 6 — tích hợp vào Foody

Tài liệu đầu vào là `session-06.pdf` (40 trang), tên khác với `session6.pdf` trong yêu cầu. Bản trích văn bản và ảnh ghép từng trang nằm trong `artifacts/session6/` (không đưa vào Git).

## Kiến trúc và phạm vi

Android Java 11, XML Views, Material 3, Navigation Fragment, LiveData/ViewModel/SavedStateHandle, Room, WorkManager. Gradle dùng JDK 25. Giữ mô hình Fragment → ViewModel → Repository → DAO → Room. Ảnh nội bộ, camera hệ thống, đánh giá, danh sách yêu thích, tìm kiếm và nhắc quán đã có; không tạo lại.

Nhóm Khám phá & thực hành mở từ **Hồ sơ**, hoặc nút **Chỉ đường** trong chi tiết. Sidebar chia Khám phá địa điểm và Thực hành & kiến thức. Không thêm tab thứ năm vào thanh điều hướng chính.

## Đối chiếu từng trang

| Trang | Nội dung | Áp dụng / đối chiếu |
|---|---|---|
| 1 | Giới thiệu Session 6 | Xác định phạm vi khả năng thiết bị và bảo mật |
| 2 | Ôn Retrofit, Room, WebSocket, WorkManager | Room/WorkManager đã có; Foody chưa có máy chủ chat |
| 3 | Lịch học, bài tập cá nhân | Không phải chức năng ứng dụng |
| 4 | Phân đoạn quyền, vị trí, media | Nhóm bản đồ mới; media sẵn có |
| 5 | Quyền normal/dangerous | INTERNET/NETWORK_STATE; chỉ foreground coarse/fine khi cần |
| 6 | Sơ đồ check → rationale → request → grant/deny/settings | Luồng quyền trong RestaurantMapFragment; không hỏi khi mở bản đồ |
| 7 | PermissionRequester, đăng ký launcher sớm | Launcher là field; đồng thời fine/coarse; coarse đủ dùng |
| 8 | Bốn mức location priority và pin | Chọn balanced cho một lần lấy vị trí |
| 9 | Fresh fix, null, CancellationToken | ViewModel lấy fix mới, giới hạn 15 giây; hủy khi mất view; xử lý null/lỗi |
| 10 | Forward/reverse geocoding, executor cho API cũ | Tra địa chỉ quán bằng Geocoder trên executor; không chặn main thread |
| 11 | SupportMapFragment, marker, camera | Google Map nhúng khi có key; mở chi tiết bằng ID quán |
| 12 | Routes, polyline, nearby | Lọc dữ liệu Room theo bán kính; không vẽ đường chim bay thành tuyến đường bộ; không gọi API tính phí Places/Routes |
| 13 | Photo picker, TakePicture, CameraX | Picker và camera hệ thống đã có trong đóng góp quán; không cần camera UI riêng |
| 14 | Audio/video/Canvas | Canvas carousel có sẵn; phần ghi âm/video phục vụ chat, không đưa thành chức năng giả trong Foody |
| 15 | Nghỉ | Không có chức năng |
| 16 | Phân đoạn intents và bảo mật | Đối chiếu các thao tác hệ thống và release |
| 17 | Dial, geo intent, share chooser, ActivityNotFound | Giữ gọi điện/chia sẻ; mở bản đồ ngoài bằng tọa độ hoặc địa chỉ; bắt lỗi không có ứng dụng |
| 18 | Keystore AES-256-GCM | Giải thích trong ôn tập; Foody không có token để lưu |
| 19 | Sơ đồ login → token → bearer → 401 | Không dựng login/server giả; dành cho ứng dụng có backend |
| 20 | AuthInterceptor, token trong RAM | Chưa áp dụng vì không có Retrofit/session trong Foody |
| 21 | Chặn cleartext, ngoại lệ debug localhost | Manifest chặn cleartext; không mở ngoại lệ HTTP vì không có demo server |
| 22 | Sơ đồ R8, giữ reflection, API key restrictions | Build release chạy R8; key đọc local.properties, cần hạn chế trên Cloud |
| 23 | OWASP Mobile Top 10 (2024) | Đối chiếu quyền tối thiểu, URI ảnh riêng, không có credential hardcode; không tuyên bố chứng nhận bảo mật |
| 24 | MASVS 8 nhóm, MASTG | Dùng làm khung đối chiếu, không tuyên bố đã audit đủ MASVS |
| 25 | Case study Chat, release gaps | Không sao chép allowBackup=false/token policy sang dữ liệu quán không có session; giữ ngoại tuyến cho Room/nhắc quán |
| 26 | Quiz 5 câu | Bài ôn tập tương tác, đáp án và giải thích theo nguồn |
| 27 | Phân đoạn demo và bài tập | Tập trung bài Food Review |
| 28 | Demo vị trí gần đúng, từ chối, Settings | Coarse được chấp nhận; xem quán không yêu cầu vị trí |
| 29 | Maps key trong local.properties | Gradle placeholder + BuildConfig.HAS_MAPS_KEY; không commit key |
| 30 | Demo ảnh/voice | Ảnh có sẵn, voice là demo Chat |
| 31 | MediaRecorder source/format/encoder/file/release | Chưa đưa ghi âm vào Foody vì không có quy trình tin nhắn thoại |
| 32 | Demo token, 401, JWT | Kiến thức ôn tập, không sinh token giả |
| 33 | IV + ciphertext, GCM tag, decrypt | Giải thích đúng: Keystore giữ khóa; IV không bí mật; Base64 không phải mã hóa |
| 34 | Food Review: runtime location, map, restaurant markers | Màn hình bản đồ, tọa độ nullable, tra địa chỉ/nhập tay, marker mỗi quán có tọa độ |
| 35 | Acceptance: mở map, click permission, grant/deny, rotation | Đã viết luồng; Google tiles/blue dot còn cần kiểm chứng với key hợp lệ |
| 36 | Observe map ready, clear markers, bounds | Chờ getMapAsync; clear trước cập nhật; không tạo bounds rỗng; zoom riêng khi một marker |
| 37 | My position sau cho phép | Tái kiểm tra quyền; chỉ lấy fix sau thao tác người dùng; không lưu vị trí thiết bị xuống Room |
| 38 | Stretch picker và ảnh detail tồn tại sau restart | Đã có: ContributionPhotos copy ảnh vào files; review lưu URI được cấp quyền |
| 39 | Checklist launcher/lifecycle/null/key | Rà các nhánh tương ứng trong implementation |
| 40 | Tổng kết và kiểm thử buổi sau | Unit tests, lint, debug/release và instrumentation |

## Chức năng mới

- `SessionFragment`: shell và sidebar theo nhóm chủ đề.
- `RestaurantMapFragment`: Google Map, marker → chi tiết, fit camera, lưu tọa độ, geocoding theo yêu cầu, mở ứng dụng bản đồ và danh sách theo bán kính 1/3/5/10 km.
- `RestaurantMapViewModel`: nguồn quán từ repository, vị trí thiết bị chỉ ở RAM, executor geocoding, trạng thái lỗi/loading, hủy location theo vòng đời.
- `GeoMath`: phép tính Haversine dùng chung cho bộ lọc và trình chạy từng bước.
- `DistanceLabFragment`: sửa bốn tọa độ, tính toàn bộ, play/pause, trước/sau, restart và tốc độ; tô sáng đúng dòng và hiện đầu vào/đầu ra thực tế. Dừng khi rời màn hình. Dùng phông monospace cho công thức.
- `SessionQuizFragment`: năm câu trang 26, nhận phản hồi và giải thích, giữ câu trả lời khi xoay.

Haversine là phần mở rộng cho yêu cầu lọc khoảng cách trang 12, **không phải công thức có sẵn trong PDF**. Với φ là vĩ độ radian và λ là kinh độ radian:

```
a = sin²(Δφ/2) + cos(φ1) cos(φ2) sin²(Δλ/2)
c = 2 atan2(√a, √(1−a))
d = 6371.0088 × c  (km)
```

Clamp a vào [0,1] tránh lỗi làm tròn ở hai điểm đối cực. Khoảng cách tính trên hình cầu, không phải tuyến đường hoặc thời gian đi. Từ chối NaN, vô cực và tọa độ ngoài phạm vi.

## Dữ liệu và cấu hình

Schema 6 thêm `latitude REAL`, `longitude REAL`, nullable. Migration 5→6 chỉ thêm cột; không đoán tọa độ cho các quán mẫu. PDF không chứa seed JSON/toạ độ LMS, và repo này chưa có chúng. Chọn Tra địa chỉ còn thiếu để lấy dữ liệu từ Geocoder; kết quả phụ thuộc hệ thống/mạng. Có thể nhập tay và chỉnh lại, tọa độ lưu qua repository/DAO. Quán chưa có tọa độ vẫn xuất hiện trong danh sách, không vẽ marker giả; bộ lọc bán kính bỏ qua chúng vì không thể xác định khoảng cách.

Thêm dòng `MAPS_API_KEY=...` vào `local.properties` (đã gitignore), bật Maps SDK for Android và hạn chế key theo package `vn.edu.course.foody`, SHA-1 của bản ký và API. Không đưa key vào báo cáo/source. Build lại sau khi đổi key. Khi thiếu key, không khởi tạo SDK để tránh crash; danh sách, nhập tọa độ, geocoding, bản đồ ngoài, phép tính và quiz vẫn hoạt động thật.

Chỉ thêm hai SDK cần thiết: Google Maps và Fused Location. Phiên bản được kiểm tra với metadata chính thức Google Maven trong lúc làm việc.

## Giao diện

Giữ bảng màu cam/kem, token sáng/tối, component Material, khoảng cách và motion helper sẵn có. Theo yêu cầu riêng trong brief, thay chữ giao diện sang serif hệ thống, giữ chữ code monospace và tiêu đề đậm. Chuyển động của phép tính dựa trên trace thực; không tạo dữ liệu animation riêng. Tôn trọng cài đặt tắt animation của Android. Tất cả phần mới dùng tiếng Việt; chưa có bản dịch English cho các bài thực hành.

## Kiểm tra và giới hạn

- GeoMathTest: cùng điểm, một độ kinh tuyến xích đạo, đối xứng, vượt kinh tuyến 180°, đối cực, NaN/vô cực/ngoài phạm vi, trace và kết quả khớp.
- CoordinateMigrationTest: dựng schema 5 thật, migration lên 6, giữ yêu thích/tên và ghi/đọc tọa độ.
- SessionSixTest: mở màn hình không đòi vị trí, tái tạo Activity, chuyển sidebar, tính toàn bộ, lùi bước, restart và giữ trạng thái.
- Chạy cả bộ instrumentation cũ để phát hiện ảnh hưởng các luồng quán/đánh giá/nhắc nhở/carousel.
- Google tiles, vị trí xanh, camera theo fix và phản hồi của Cloud key chưa được xác nhận vì máy chưa có key. Geocoding không đảm bảo mọi địa chỉ mẫu có kết quả. Không có backend chat, bearer token, Routes hoặc Places tính phí.

Kết quả lệnh và ảnh kiểm tra: `artifacts/session6/`. Báo cáo Gradle: `app/build/reports/`. APK debug: `app/build/outputs/apk/debug/app-debug.apk`. APK release chưa ký: `app/build/outputs/apk/release/app-release-unsigned.apk`.

### Kết quả xác nhận

- `testDebugUnitTest`: 9 test đạt (8 GeoMath và 1 test sẵn có).
- Bộ instrumentation: 27 test, 25 đạt, 2 bỏ qua theo quyền thông báo hiện tại, không lỗi (xem XML report).
- `lintDebug`: không có lỗi chặn; vẫn còn các cảnh báo (gồm deprecation và hardcoded text của màn thực hành tiếng Việt).
- `assembleDebug`, `assembleRelease`: đạt; release đã chạy R8 và chưa ký.
- SessionSixTest được chạy riêng ở 375×812 Light và 812×375 Dark: đạt, xoay/tái tạo Activity và trace không crash.
- Đã xem ảnh thực tế sáng/tối; ảnh nằm trong artifacts/session6. Chưa đo FPS bằng profiler, vì vậy không tuyên bố đã chứng minh 60 fps.
- Cấu hình 100x global lưu Sol 6.1 high, fast cho cả năm vai trò theo xác nhận; `100x config validate` đạt. Chưa thiết lập command judge hoặc chạy judge ngoài.
