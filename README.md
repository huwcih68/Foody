# Foody

Foody là đồ án Food Review cho buổi 4, **App architecture and local data**. Ứng dụng Android viết bằng Java, dùng giao diện XML và được phát triển trong Android Studio.

## Chức năng

- Hiển thị danh sách quán bằng RecyclerView, ListAdapter và DiffUtil. Tìm theo tên hoặc địa chỉ, kể cả khi gõ tiếng Việt không dấu.
- Xem chi tiết quán, số điện thoại, thực đơn và đánh giá. Nút gọi mở bàn phím gọi điện của Android.
- Thêm quán với tên, địa chỉ, loại hình và số điện thoại tùy chọn. Danh sách tự cập nhật sau khi Room ghi dữ liệu.
- Lưu quán yêu thích và lọc theo danh sách đã lưu. Chấm điểm từ 1 đến 5 sao, kèm nhận xét tùy chọn.
- Đổi ngôn ngữ Việt hoặc Anh và chọn thứ tự hiển thị trong Cài đặt. Dữ liệu do người dùng nhập được giữ nguyên theo ngôn ngữ gốc.

## Cách chạy

1. Mở thư mục chứa `settings.gradle.kts` trong Android Studio và đồng bộ Gradle. Dự án dùng Android SDK 37, Gradle Wrapper 9.6 và JDK 25 cho Gradle. Mã ứng dụng dùng cú pháp Java 11.
2. Chọn cấu hình `app` và chạy trên giả lập hoặc thiết bị tương thích.
3. Để tạo APK từ terminal trên Windows, chạy `.\gradlew.bat :app:assembleDebug`. Kết quả ở `app/build/outputs/apk/debug/app-debug.apk`. Bản ZIP nộp bài chứa bản sao ở `apk/Foody-debug.apk`.

## Kiến trúc

```text
Fragment → ViewModel → Repository → DAO → Room
Fragment ← LiveData  ← ViewModel  ← truy vấn Room
```

- `FoodyApplication` khởi tạo một cơ sở dữ liệu `foody.db`, một repository và một executor cho thao tác ghi.
- `RestaurantDao` trả về LiveData cho danh sách và chi tiết. Chi tiết lấy các món ăn và đánh giá liên quan theo khóa ngoại trong một truy vấn giao dịch Room.
- Các Fragment quan sát LiveData bằng `getViewLifecycleOwner()`. Android lưu nội dung các trường nhập theo ID của view khi tạo lại màn hình. `SavedStateHandle` giữ từ khóa và bộ lọc danh sách.
- `FoodyPreferences` dùng SharedPreferences để lưu thứ tự sắp xếp. Jetpack Navigation điều hướng giữa danh sách, chi tiết và biểu mẫu.
- Room xuất lược đồ phiên bản 1 trong `app/schemas/`.

## Kịch bản demo

1. Mở quán **Phở Nhà Mộc**, kiểm tra thực đơn rồi bấm **Gọi điện** để mở ứng dụng gọi. Các quán và số điện thoại mẫu chỉ minh họa.
2. Bấm **Thêm**, nhập tên và địa chỉ, rồi xoay thiết bị. Kiểm tra nội dung các trường và loại hình, sau đó bấm **Lưu quán**.
3. Kiểm tra quán mới xuất hiện trong danh sách. Đóng và mở lại ứng dụng để kiểm tra dữ liệu vẫn còn.
4. Mở một quán, lưu vào mục yêu thích và đăng đánh giá. Quay lại danh sách, chọn **Đã lưu** rồi tìm theo tên.
5. Vào **Cài đặt** để chuyển giữa **Tiếng Việt** và **English**, hoặc đổi thứ tự hiển thị.
6. Dùng **App Inspection → Database Inspector** trong Android Studio để xem các bảng `restaurants`, `dishes` và `reviews` khi chạy bản debug.

Ảnh bìa trong `app/src/main/res/drawable-nodpi/foody_hero.png` được tạo bằng ImageGen với mô tả ảnh ẩm thực chân thực của một tô phở bò Việt Nam, có rau thơm, ớt và chanh trên bàn gỗ với ánh sáng ấm.
