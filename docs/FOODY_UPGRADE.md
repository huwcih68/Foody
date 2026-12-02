# Tiếp tục nâng cấp Foody

## Kiến trúc và dữ liệu

Source hiện tại là ứng dụng Android chạy local, không có API server, tài khoản hay hàng đợi kiểm duyệt. Tiếp tục sử dụng `Fragment → ViewModel → Repository → DAO → Room`, LiveData, Navigation, WorkManager và tài nguyên gốc.

`RestaurantContributionViewModel` giữ bản nháp trong SavedStateHandle và SharedPreferences. `RestaurantSubmission` chứa toàn bộ thông tin, lịch hoạt động, tiện ích và thứ tự ảnh. Bản nháp được tự lưu khi chỉnh sửa; nút Lưu nháp đợi flush trên worker và không ghi đè nội dung nhập tiếp.

Room v4 bổ sung `restaurants.coverPhoto` và bảng `restaurant_info` lưu metadata, chủ sở hữu theo installation và submission ID duy nhất. Migration 3→4 dùng ALTER/CREATE, không xóa các bảng cũ. Việc tạo quán và metadata nằm trong một transaction. Gửi lại cùng submission ID trả về quán đã lưu, gửi bằng owner khác bị từ chối; tên/địa chỉ chuẩn hóa được kiểm tra trùng. Chỉ báo thành công sau callback lưu Room thành công. Quán mới xuất hiện trong Khám phá và bộ lọc phù hợp; trang chủ Tất cả vẫn là các món nổi bật có sẵn.

Quyền sở hữu local không phải xác thực tài khoản. Không tự tạo Pending/Approved/Rejected vì dự án chưa có quy trình kiểm duyệt; không có upload mạng hoặc đồng bộ cộng đồng. Repository là điểm tích hợp API về sau.

## Thành phần chính

| Nhóm | File |
| --- | --- |
| Điều hướng | `MainActivity.java`, `LiquidBottomNavigationView.java`, `activity_main.xml`, `BrowseFragment.java`, `BrowseViewModel.java` |
| Carousel | `CircularCarouselView.java`, `HomeFragment.java`, `fragment_home.xml` |
| Typography | `res/font/*`, `typography.xml`, `themes.xml`, `foody_styles.xml`, `FoodyTypography.java`, `FoodyDialogBuilder.java` |
| Đóng góp | `RestaurantFormFragment.java`, `RestaurantContributionViewModel.java`, `fragment_restaurant_form.xml`, `contribution_strings.xml` |
| Ảnh và xem trước | `ContributionPhotos.java`, `ContributionPhotoAdapter.java`, `ContributionPreviewView.java`, `PhotoPreviewDialog.java`, `item_contribution_photo.xml` |
| Lưu trữ | `RestaurantSubmission.java`, `RestaurantInfo.java`, `LocalDraftStore.java`, `Restaurant.java`, `RestaurantDetails.java`, `RestaurantDao.java`, `RestaurantRepository.java`, `FoodyDatabase.java`, schema `4.json` |
| Hiển thị quán đã đăng | `RestaurantPresentation.java`, `RestaurantAdapter.java`, `DetailFragment.java`, `fragment_detail.xml` |
| Camera | `AndroidManifest.xml`, `xml/contribution_paths.xml` |

## Chức năng và giới hạn

- Bốn bước: thông tin cơ bản; ảnh/địa chỉ; phục vụ/liên hệ; xem trước/đăng. Có validation tại trường, cuộn đến lỗi đầu, chống gửi lặp và dấu tích/confetti khi lưu thành công.
- Photo Picker nhiều ảnh với fallback của Activity Result Contracts; chụp qua FileProvider, không xin quyền toàn bộ bộ nhớ. Tối đa 10 ảnh, 25 MB/file, tối ưu cạnh dài 1600px JPEG 87 trên worker. Có ảnh bìa, xem lớn, thay/xóa và kéo đổi thứ tự.
- Hỗ trợ giờ qua nửa đêm, 24 giờ, ngày hoạt động, ngày nghỉ, khoảng giá, điện thoại, website và các tiện ích. Tỉnh/thành phố là trường nhập tự do để không áp danh sách hành chính thiếu hoặc lỗi thời.
- Nút bản đồ mở ứng dụng bản đồ bên ngoài với địa chỉ; không có chọn tọa độ hoặc bản đồ nhúng vì dự án chưa tích hợp SDK bản đồ.
- Không có ảnh thanh điều hướng đính kèm trong workspace của lượt tiếp tục này; hình học giọt nước thực hiện theo mô tả bằng Canvas và spring.

## Kiểm tra

```powershell
.\gradlew.bat assembleDebug lintDebug testDebugUnitTest connectedDebugAndroidTest --console=plain
```

`RestaurantFlowTest` kiểm tra bản nháp qua recreation, nhập ảnh provider thật qua importer, bốn bước, gửi lặp, trạng thái thành công, chi tiết, danh sách và tab Đã lưu. `ContributionStorageTest` kiểm tra migration giữ dữ liệu, transaction/idempotency/ownership, trùng tên có dấu, lịch qua đêm, liên hệ, round trip bản nháp, ảnh lỗi, giới hạn decode và ownership tệp. Các kiểm thử carousel và nhắc nhở gốc vẫn được giữ.

APK: `app/build/outputs/apk/debug/app-debug.apk`. Báo cáo thiết bị: `app/build/reports/androidTests/connected/debug/index.html`; lint: `app/build/reports/lint-results-debug.html`.

Kết quả ngày 02/12/2026: build debug, unit test và lint thành công; lint không có lỗi, còn 126 cảnh báo (bao gồm tài nguyên không dùng, thuộc tính theo API, dependency và cảnh báo trình bày). Bộ đầy đủ trên emulator Android 17/API 37 có 21 ca: 19 đạt, 2 bỏ qua theo điều kiện quyền thông báo; không có ca thất bại. Sau thay đổi hiển thị biểu tượng sao bằng vector, chạy lại hai ca RestaurantFlowTest: cả hai đạt. Báo cáo đầy đủ được giữ ở `app/build/reports/foody-full-verification/index.html`.

Đã kiểm tra trực quan Trang chủ ở Light/Dark Mode, rộng 432dp và 320dp, cùng bước đầu biểu mẫu. Ảnh chụp ở `app/build/foody-light.png`, `app/build/foody-small.png`, `app/build/foody-form.png`. Bốn font đúng trọng lượng và chứa đầy đủ glyph tiếng Việt được dùng trong tài nguyên; biểu tượng sao dùng vector để tránh fallback font hệ thống.

Chưa xác nhận trên thiết bị thật, Android 24 hoặc toàn bộ kích thước màn hình. Chưa đo jank/FPS bằng profiler; không cam kết tốc độ khung hình từ kết quả build. Camera ngoài và bộ chọn ảnh còn cần kiểm tra thủ công trên các hãng máy.
