# Foody

Foody là đồ án Food Review cho buổi 4, **App architecture and local data**. Ứng dụng Android viết bằng Java, dùng giao diện XML và được phát triển trong Android Studio.

## Chức năng

- Duyệt thẻ ảnh món ăn, tìm theo tên hoặc địa chỉ (kể cả tiếng Việt không dấu) và lọc theo loại món.
- Xem chi tiết quán, điểm sao, địa chỉ, giờ mở cửa, thực đơn và nhận xét. Nút Gọi điện mở trình gọi điện của Android.
- Thêm quán với tên, địa chỉ, loại hình và số điện thoại tùy chọn. Danh sách tự cập nhật sau khi Room ghi dữ liệu.
- Lưu quán yêu thích và lọc theo danh sách đã lưu. Viết đánh giá từ 1 đến 5 sao, kèm nhận xét và tối đa bốn ảnh từ trình chọn ảnh Android.
- Bản cài mới mở bằng tiếng Việt. Có thể đổi ngôn ngữ và thứ tự hiển thị trong Cài đặt.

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
- Các Fragment quan sát LiveData theo vòng đời của giao diện. `SavedStateHandle` giữ từ khóa, bộ lọc và bản nháp đánh giá khi tạo lại màn hình.
- `FoodyPreferences` dùng SharedPreferences để lưu thứ tự sắp xếp. Jetpack Navigation điều hướng giữa danh sách, chi tiết và biểu mẫu.
- Room lưu lược đồ trong `app/schemas/` và nâng cấp từ phiên bản 1 lên 2 để lưu tên người nhận xét mẫu và ảnh đánh giá.

## Kịch bản demo

1. Mở quán **Phở Nhà Mộc**, kiểm tra thực đơn rồi bấm **Gọi điện** để mở ứng dụng gọi. Các quán và số điện thoại mẫu chỉ minh họa.
2. Bấm **Thêm quán**, nhập tên và địa chỉ, rồi xoay thiết bị. Kiểm tra nội dung các trường và loại hình, sau đó bấm **Lưu quán**.
3. Kiểm tra quán mới xuất hiện trong danh sách. Đóng và mở lại ứng dụng để kiểm tra dữ liệu vẫn còn.
4. Lọc theo loại món rồi mở một quán. Bấm **Viết đánh giá**, chọn sao, thêm ảnh rồi gửi. Khi quay lại chi tiết, kiểm tra nhận xét mới và điểm sao. Sau khi lưu quán, có thể tìm lại bằng bộ lọc **Đã lưu**.
5. Vào **Cài đặt** để chuyển giữa **Tiếng Việt** và **English**, hoặc đổi thứ tự hiển thị.
6. Dùng **App Inspection → Database Inspector** trong Android Studio để xem các bảng `restaurants`, `dishes` và `reviews` khi chạy bản debug.

Nguồn ảnh món ăn và quy ước giao diện được ghi trong [DESIGN.md](DESIGN.md).
