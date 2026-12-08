# Foody

Foody là đồ án Food Review cho buổi 4, **App architecture and local data**, bài tập nhắc nhở của buổi 5 và bản đồ/thực hành của buổi 6. Ứng dụng Android viết bằng Java, dùng giao diện XML và được phát triển trong Android Studio.

## Chức năng

- Duyệt thẻ ảnh món ăn, tìm theo tên hoặc địa chỉ (kể cả tiếng Việt không dấu) và lọc theo loại món.
- Xem chi tiết quán, điểm sao, địa chỉ, giờ mở cửa, thực đơn và nhận xét. Nút Gọi điện mở trình gọi điện của Android.
- Thêm quán với tên, địa chỉ, loại hình và số điện thoại tùy chọn. Danh sách tự cập nhật sau khi Room ghi dữ liệu.
- Lưu quán yêu thích và lọc theo danh sách đã lưu. Viết đánh giá từ 1 đến 5 sao, kèm nhận xét và tối đa bốn ảnh từ trình chọn ảnh Android.
- Bản cài mới mở bằng tiếng Việt. Có thể đổi ngôn ngữ và thứ tự hiển thị trong Cài đặt.
- Nhắc khám phá một quán mỗi ngày bằng WorkManager, ưu tiên quán yêu thích. Chạm thông báo để mở đúng chi tiết quán; bật/tắt trong **Hồ sơ → Cài đặt → Nhắc khám phá quán mỗi ngày**.

## Cách chạy

1. Mở thư mục chứa `settings.gradle.kts` trong Android Studio và đồng bộ Gradle. Dự án dùng Android SDK 37, Gradle Wrapper 9.6 và JDK 25 cho Gradle. Mã ứng dụng dùng cú pháp Java 11.
2. Chọn cấu hình `app` và chạy trên giả lập hoặc thiết bị tương thích.
3. Để tạo APK từ terminal trên Windows, chạy `.\gradlew.bat :app:assembleDebug`. Kết quả ở `app/build/outputs/apk/debug/app-debug.apk`. Bản ZIP nộp bài chứa bản sao ở `apk/Foody-debug.apk`.

## Kiến trúc

### Danh mục 3D trên Trang chủ

`CircularCarouselView` là Custom ViewGroup Java/XML, uốn ảnh bằng Canvas Mesh quanh trụ 3D, có kéo/vuốt, quán tính, căn giữa bằng SpringAnimation và tự xoay chậm. Sáu món đại diện được tách nền trong suốt, giữ ảnh và nhãn trên vòng xoay; sau khi chạm hoặc vuốt, vòng chờ 4,5 giây rồi mới xoay tiếp. Tự xoay không đổi danh sách; chỉ thao tác chọn của người dùng đổi bộ lọc. Chọn **Tất cả** cạnh Danh mục để xóa lựa chọn. Component giữ nguyên sáu bộ lọc cũ; kết quả lấy từ Room qua `HomeViewModel`.

Chi tiết kiến trúc, XML attributes, vòng đời, trợ năng và kiểm thử ở [docs/CIRCULAR_CAROUSEL.md](docs/CIRCULAR_CAROUSEL.md).

```text
Fragment → ViewModel → Repository → DAO → Room
Fragment ← LiveData  ← ViewModel  ← truy vấn Room
```

- `FoodyApplication` khởi tạo một cơ sở dữ liệu `foody.db`, một repository và một executor cho thao tác ghi.
- `RestaurantDao` trả về LiveData cho danh sách và chi tiết. Chi tiết lấy các món ăn và đánh giá liên quan theo khóa ngoại trong một truy vấn giao dịch Room.
- Các Fragment quan sát LiveData theo vòng đời của giao diện. `SavedStateHandle` giữ từ khóa, bộ lọc và bản nháp đánh giá khi tạo lại màn hình.
- `FoodyPreferences` dùng SharedPreferences để lưu thứ tự sắp xếp. Jetpack Navigation điều hướng giữa danh sách, chi tiết và biểu mẫu.
- Room lưu lược đồ trong `app/schemas/`, nâng cấp 1 → 2 cho tên người nhận xét và ảnh đánh giá, 2 → 3 cho dữ liệu mẫu mở rộng, 3 → 4 cho ảnh bìa và thông tin quán đóng góp, 4 → 5 thêm mười địa điểm mẫu; migration giữ nguyên dữ liệu đã lưu. Tên quán bổ sung là dữ liệu minh họa ngoại tuyến.

### Giao diện và đóng góp địa điểm

Giao diện dùng serif hệ thống, tiêu đề đậm và công thức monospace; thanh điều hướng giọt nước được vẽ bằng Canvas và spring. Thêm quán gồm bốn bước, có chọn/chụp nhiều ảnh, ảnh đại diện, đổi thứ tự, validation, lưu nháp và lưu Room thực tế. Ứng dụng hiện lưu trên thiết bị; chưa có máy chủ hoặc kiểm duyệt cộng đồng. Danh sách file, kiến trúc và giới hạn được ghi trong [báo cáo nâng cấp](docs/FOODY_UPGRADE.md).

## Session 5: nhắc khám phá quán

Phạm vi theo `session-05.pdf`, trang 33–38: Dữ liệu Food Review lưu trên thiết bị. REST, WebSocket và outbox trong phần bài giảng là ví dụ cho đồ án Chat, không phải yêu cầu tích hợp vào Foody.

- `RestaurantReminderWorker` đọc quán bằng truy vấn Room đồng bộ trong `doWork()`. Chọn ngẫu nhiên trong nhóm yêu thích trước; nếu chưa có yêu thích thì chọn trong toàn bộ danh sách; bảng rỗng thì bỏ qua.
- `RestaurantReminders` tạo kênh `restaurant_reminders` khi ứng dụng khởi động và dùng `enqueueUniquePeriodicWork` với tên `daily-restaurant-reminder`, chính sách `KEEP`, chu kỳ 1 ngày. Mở lại ứng dụng không tạo lịch thứ hai.
- Lần nhắc đầu sau khoảng 24 giờ. WorkManager không phải báo thức chính xác; Android có thể trì hoãn do pin hoặc chế độ nghỉ. Worker không cần kết nối mạng. Từ Session 6, ứng dụng có quyền INTERNET và ACCESS_NETWORK_STATE cho bản đồ và geocoding.
- Android 13+ hỏi `POST_NOTIFICATIONS` lần đầu. Từ chối thì tắt nhắc nhở, hủy lịch và hiện thông báo giải thích; ứng dụng vẫn sử dụng bình thường. Có thể bật lại tại Hồ sơ. Nút **Cài đặt thông báo** giúp khôi phục khi hệ thống chặn quyền hoặc chặn kênh.
- Công tắc lưu vào SharedPreferences; bật thì xếp lịch duy nhất, tắt thì hủy lịch và xóa thông báo đang hiển thị. Worker cũng kiểm tra lại lựa chọn và quyền trước khi gửi.
- PendingIntent dùng `FLAG_IMMUTABLE | FLAG_UPDATE_CURRENT`; `MainActivity` xử lý cả khởi động mới và nhận intent khi đang mở. ID quán mẫu âm cũng được hỗ trợ. Xoay màn hình không mở trùng chi tiết.
- Nội dung thông báo và trạng thái cài đặt có cả tiếng Việt và tiếng Anh trong tài nguyên chuỗi.

### Kiểm tra bài tập buổi 5

1. Mở ứng dụng, cho phép thông báo trên Android 13+. Vào Hồ sơ kiểm tra công tắc nhắc nhở.
2. Trong Android Studio, mở **App Inspection → Background Task Inspector**: kiểm tra một periodic request có tag `daily-restaurant-reminder`. Đóng/mở ứng dụng để xác nhận không thêm request đang hoạt động.
3. Đánh dấu yêu thích một quán. Dùng **Run** trong Background Task Inspector để chạy Worker ngay nếu phiên bản IDE hỗ trợ, thay vì đợi một ngày. Kiểm tra tên quán trong thông báo và chạm để mở chi tiết.
4. Tắt công tắc: lịch bị hủy, thông báo hiện tại biến mất. Mở lại ứng dụng: lựa chọn vẫn tắt.
5. Trên bản cài thử riêng, từ chối quyền thông báo: không crash, có lời giải thích nhắc nhở tắt. Bật lại từ Hồ sơ; nếu hệ thống không hỏi lại, vào **Cài đặt thông báo**.
6. Bật chế độ máy bay và chạy Worker: vẫn chọn được quán từ Room và gửi thông báo nếu đã được cấp quyền.

Kiểm thử tự động: `.\gradlew.bat :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:lintDebug`. `ReminderTest` kiểm tra chọn quán, lịch duy nhất và hủy lịch, Worker khi tắt, thông báo và mở chi tiết qua PendingIntent. Kiểm thử trên thiết bị cần cho phép thông báo cho gói debug trước khi chạy; các trường hợp thiếu quyền tự kiểm tra nhánh bỏ qua.

## Kịch bản demo

1. Mở quán **Phở Nhà Mộc**, kiểm tra thực đơn rồi bấm **Gọi điện** để mở ứng dụng gọi. Các quán và số điện thoại mẫu chỉ minh họa.
2. Bấm **Thêm quán**, nhập tên/danh mục, sang bước 2 để chọn ít nhất một ảnh và nhập địa chỉ. Thử lưu nháp hoặc xoay màn hình, kiểm tra dữ liệu còn nguyên. Điền thông tin phục vụ ở bước 3, xem lại ở bước 4 rồi bấm **Đăng quán**. Chỉ khi lưu thành công mới hiện lời cảm ơn; bấm **Xem quán** để mở chi tiết.
3. Kiểm tra quán mới xuất hiện trong danh sách. Đóng và mở lại ứng dụng để kiểm tra dữ liệu vẫn còn.
4. Lọc theo loại món rồi mở một quán. Bấm **Viết đánh giá**, chọn sao, thêm ảnh rồi gửi. Khi quay lại chi tiết, kiểm tra nhận xét mới và điểm sao. Sau khi lưu quán, có thể tìm lại bằng bộ lọc **Đã lưu**.
5. Vào **Cài đặt** để chuyển giữa **Tiếng Việt** và **English**, hoặc đổi thứ tự hiển thị.
6. Dùng **App Inspection → Database Inspector** trong Android Studio để xem các bảng `restaurants`, `dishes` và `reviews` khi chạy bản debug.

Nguồn ảnh món ăn và quy ước giao diện được ghi trong [DESIGN.md](DESIGN.md).

## Session 6: bản đồ và thực hành

Mở **Hồ sơ → Khám phá & thực hành**, hoặc **Chỉ đường** ở chi tiết quán. Sidebar có bản đồ, trình tính khoảng cách từng bước và bài ôn tập. Thêm `MAPS_API_KEY` vào `local.properties` rồi build lại để bật Google Map nhúng; thiếu key vẫn dùng được danh sách, nhập/tra tọa độ và mở bản đồ ngoài. Quyền vị trí chỉ được hỏi khi bấm **Vị trí của tôi**. Cơ sở dữ liệu tự nâng lên schema 6 và giữ dữ liệu cũ.

Ứng dụng nay dùng mạng cho Google Map/Geocoder; Room, đánh giá, yêu thích và Worker nhắc quán vẫn dùng dữ liệu trên thiết bị. Theo yêu cầu Session 6, chữ giao diện chuyển sang serif; công thức giữ monospace.

Đối chiếu toàn bộ 40 trang, công thức, thay đổi và giới hạn kiểm chứng tại [docs/SESSION6.md](docs/SESSION6.md).
