# Foody

Foody là đồ án Food Review cho buổi 4, **App architecture and local data**, và bài tập nhắc nhở của buổi 5. Ứng dụng Android viết bằng Java, dùng giao diện XML và được phát triển trong Android Studio.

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



