# Foody · Rà soát màn hình và liên kết

Phạm vi là ứng dụng Android Java/XML trong `app/src/main`. Bảng dưới đây mô tả đường đi trong mã nguồn. Kết quả đo trên thiết bị được báo cáo riêng.

## Màn hình và điều hướng

`MainActivity` là Activity khởi chạy duy nhất. `res/navigation/foody_nav.xml` khai báo bảy đích. Thanh dưới có bốn mục vì Khám phá và Đã lưu dùng chung một Fragment. Room là nguồn dữ liệu quán, món ăn, đánh giá và đóng góp. Ứng dụng không có máy chủ tải ảnh hay API phân trang.

| Đích | Điểm vào và màn hình con | Đường ra |
|---|---|---|
| `homeFragment` | Mở ứng dụng, Trang chủ. Vòng danh mục lọc các nhóm quán. Có quán nổi bật, món ăn, thức uống và quán đã lưu. | Tìm kiếm và Xem tất cả mở Khám phá qua `MainActivity.openBrowse`. Biểu tượng cài đặt mở Cá nhân. Thẻ quán dùng `homeToDetail`. |
| `browseFragment` | Khám phá, Tìm kiếm, gợi ý, kết quả, danh mục, Đã lưu và danh sách rỗng. `requestedFilter` chọn bộ lọc, `focusSearch` đưa con trỏ vào ô tìm kiếm. | Nhấn kết quả hoặc gợi ý chạy `openDetail`. Nút thêm chạy `openForm`. Bộ lọc gồm tất cả, bún/phở, cơm, đồ uống, khác và đã lưu. |
| `profileFragment` | Cá nhân, cài đặt giao diện, ngôn ngữ, sắp xếp và nhắc quán. | Mở danh sách Đã lưu, bản đồ không chọn sẵn quán, quyền và cài đặt thông báo Android. |
| `detailFragment` | Nhận `restaurantId` từ card, bản đồ, form hoặc thông báo. Có ảnh, thông tin, yêu thích, thực đơn, phân bố sao, toàn bộ đánh giá, lọc sao và mở rộng bình luận. | Mở ảnh toàn màn hình, chia sẻ, quay số, website quán đã đóng góp, `restaurantMapFragment` với ID quán hoặc `openReview`. Back trở về nguồn đã mở. |
| `restaurantMapFragment` | Từ chi tiết hoặc Cá nhân. ID mặc định 0 nghĩa là chưa chọn. Tìm tên/địa chỉ, gợi ý, lọc danh mục, vị trí, bán kính khi có tọa độ, thu/phóng và căn các điểm trên bản đồ. | Chọn dòng, gợi ý hoặc điểm để mở thẻ trong bảng kéo. Thẻ mở chỉ đường ngoài ứng dụng hoặc chi tiết quán. Khi thiếu khóa Maps, danh sách, tìm kiếm, chọn quán và chỉ đường ngoài vẫn khả dụng. |
| `reviewFragment` | Nhận `restaurantId` từ chi tiết. Chọn sao, nhập nội dung, chọn tối đa bốn ảnh, xem/xóa ảnh, gửi. | Xác nhận bỏ nội dung khi quay lại nếu chưa gửi. Sau khi lưu, trở về chi tiết để xem đánh giá từ Room. |
| `restaurantFormFragment` | Khám phá → Thêm quán. Năm bước gồm tên và danh mục, địa chỉ và liên hệ, ảnh, giờ mở cửa và thông tin, xem trước và xác nhận. Hỗ trợ lưu nháp, thay ảnh, sắp xếp, đặt ảnh bìa và tối đa mười ảnh. | Back về bước trước hoặc xác nhận giữ nháp. Quán trùng cho phép mở quán đã có hoặc chỉnh bản nháp. Mở chi tiết sau khi lưu sẽ loại form khỏi ngăn xếp. |

`homeToBrowse` tồn tại trong graph. Lời gọi thực tế đi qua Activity để đồng bộ tab và bộ lọc. Mỗi lần mở từ ảnh đều chuyển thông tin nguồn qua đối số của lần điều hướng đó. Nút mở từ thông báo hoặc form không có card nguồn. Hình ảnh, tìm kiếm, bộ lọc, lựa chọn danh mục và các bước trong form không tạo thêm route.

Không tìm thấy đích riêng cho đăng nhập, đăng ký, chỉnh hồ sơ, sửa quán đã đăng, sửa đánh giá đã đăng, quán liên quan, quản trị, hộp thư thông báo hoặc chọn ngày. Đánh giá hiển thị ngay trong chi tiết. Yêu thích và Đã lưu dùng cùng cờ `favorite`. Cài đặt nằm tại Cá nhân và menu Khám phá.

## Hộp thoại, bảng kéo và cửa sổ hệ thống

| Nơi mở | Nội dung |
|---|---|
| Khám phá | Menu cài đặt, chọn ngôn ngữ, thứ tự gần đây hoặc tên. |
| Cá nhân | Theo hệ thống/sáng/tối, ngôn ngữ, sắp xếp, yêu cầu quyền thông báo và mở cài đặt thiết bị. |
| Bản đồ | `BottomSheetBehavior` chứa danh sách và quán được chọn. Hộp thoại lý do xin quyền vị trí và chọn bán kính. Android xử lý quyền vị trí gần đúng hoặc chính xác. |
| Thêm quán | Danh sách thả xuống danh mục và loại món, chọn giờ mở/đóng, xác nhận trùng quán, xác nhận rời bản nháp, trình chọn ảnh và camera. |
| Viết đánh giá | Hộp thoại xác nhận rời bài chưa gửi và trình chọn ảnh Android. |
| Chi tiết, thêm quán, đánh giá | `PhotoPreviewDialog` hiển thị ảnh toàn màn hình. Chi tiết còn mở trình chia sẻ và quay số. `GlassNotice` báo lỗi hoặc trạng thái thao tác trong ứng dụng. |

## Intent, URL và dữ liệu

| Giao diện | Hành vi và kiểm tra |
|---|---|
| Khởi chạy và nhắc quán | Manifest chỉ công khai `MAIN/LAUNCHER`, không khai báo App Link, scheme nhận URL hay `<deepLink>`. Worker dùng `PendingIntent` bất biến trỏ thẳng tới `MainActivity`. `vn.edu.course.foody.RESTAURANT_ID` được đọc một lần khi mở mới hoặc `onNewIntent`. ID âm hợp lệ cho dữ liệu đi kèm, bỏ qua 0. |
| Chỉ đường | `https://www.google.com/maps/dir/?api=1&destination=…` ưu tiên vĩ độ, kinh độ hữu hạn trong phạm vi hợp lệ. Nếu thiếu hoặc sai tọa độ, dùng địa chỉ lưu trong Room. Không đặt ghim cho điểm chưa biết. |
| Xem địa chỉ bản nháp | `https://www.google.com/maps/search/?api=1&query=…` dùng địa chỉ, phường và thành phố đã nhập. Hai mẫu Maps dùng UTF-8, giới hạn 2.048 ký tự theo [tài liệu Google Maps URLs](https://developers.google.com/maps/documentation/urls/get-started). `ACTION_VIEW` thử gói `com.google.android.apps.maps` rồi mở URL HTTPS qua `CATEGORY_BROWSABLE`. Nếu cả hai đều không mở được, giao diện báo lỗi. |
| Chia sẻ và điện thoại | `ACTION_SEND` với `text/plain` qua chooser gồm tên, địa chỉ và URL chỉ đường khi hợp lệ. `ACTION_DIAL` dùng `tel:` cho quán có số. Android để người dùng quyết định gọi. |
| Website do người dùng nhập | `RestaurantSubmission.validWebsite()` kiểm tra HTTP(S), host có dấu chấm và không có thông tin tài khoản. Tên miền thiếu giao thức được thêm HTTPS. `ContributionPreviewView` mở trang đã kiểm tra bằng `ACTION_VIEW`. Tính sẵn sàng phụ thuộc từng tên miền. |
| Ảnh | `PickVisualMedia`, `PickMultipleVisualMedia`, `TakePicture` và quyền truy cập URI của Android. FileProvider `${applicationId}.files` không công khai, giới hạn ở `files/contributions/` và `cache/camera/`. Ảnh đóng góp được nhập vào bộ nhớ ứng dụng. |
| Cài đặt Android | `ACTION_APP_NOTIFICATION_SETTINGS` hoặc `ACTION_APPLICATION_DETAILS_SETTINGS` với `package:<applicationId>`. Xin quyền thông báo từ API 33 và xin vị trí khi người dùng yêu cầu. |

## Bằng chứng và giới hạn

- Kiểm tra tĩnh 29 dòng quán của `FoodyDatabase` cho thấy các ID khác nhau và địa chỉ không rỗng. Cả 29 địa chỉ tạo được URL chỉ đường hợp lệ về cú pháp. URL dài nhất có 133 ký tự. Dữ liệu mẫu chưa có tọa độ đã xác minh. `FoodyDatabase.addRestaurant` chỉ ghi tên, địa chỉ, số điện thoại, danh mục và trạng thái yêu thích cùng ID.
- Gửi GET cho hai mẫu URL Maps với địa chỉ đi kèm “28 Nguyễn Du, Quận 1”. Cả hai trả HTTP 200. Mười liên kết duy nhất trong `assets/photo_credits.txt` cũng trả HTTP 200 sau chuyển hướng. Chúng là nguồn ảnh và giấy phép, không phải đích điều hướng trong ứng dụng.
- HTTP 200 chỉ xác nhận trang phản hồi. Cần kiểm tra thực địa để xác nhận chi nhánh và hành trình. Bản build kiểm tra không có `MAPS_API_KEY` trong biến môi trường hay `local.properties`. Vì thế chưa thể xác minh lớp bản đồ nhúng, ghim, thu/phóng hay ảnh nền chụp từ Maps SDK. Hai loại URL mở ngoài ứng dụng hoạt động độc lập với khóa này.
- Cả bốn bài JVM `MapDirectionsTest` đã đạt, gồm URL, tọa độ, Unicode và giới hạn độ dài. `MapDirectionsIntentTest` kiểm tra cấu trúc Intent và tình huống thiếu trình xử lý bằng Context ghi nhận lời gọi. `MapExperienceTest` dành cho tìm kiếm và chọn quán khi thiếu khóa Maps. Các kiểm thử này không xác nhận dịch vụ Google chỉ đường đến đúng cơ sở ngoài đời.

## Kết quả kiểm tra trên máy ảo Android 17

Các tệp bằng chứng nằm trong `artifacts/foody-liquid-glass/` trên máy làm việc. Thư mục này được Git bỏ qua theo cấu hình của dự án.

| Hạng mục | Kết quả |
|---|---|
| Build | Gradle `:app:build :app:lint :app:assembleDebugAndroidTest` thành công. Đã tạo APK debug và APK release chưa ký. Lint báo 0 lỗi, 141 cảnh báo. |
| Kiểm thử | 20 bài JVM đạt. 49 bài Android khác nhau đã đạt qua nhiều lượt trong quá trình sửa. Lượt đầu có 42 bài đạt và 2 bài bỏ qua do thiếu quyền. Cả hai đã đạt khi cấp quyền thông báo tạm thời trên máy ảo. Đã thu hồi quyền và dọn hai bản ghi do kiểm thử tạo. Xem `android-tests.txt` để đối chiếu từng bài. |
| Chuyển ảnh | Đã quay thao tác mở ảnh bìa và vuốt cạnh để quay về Trang chủ trong `home-back.mp4` trong quá trình phát triển. Bốn bài `PhotoReturnTest` kiểm tra chọn đúng ảnh khi quán lặp lại, hủy vuốt qua AndroidX, Back liên tiếp, vị trí cuộn, tạo lại Activity trong lúc viết đánh giá, tìm kiếm, gợi ý và bỏ lưu quán. Có thêm bài kiểm tra đi từ thẻ bản đồ và quay về kết quả đã lọc. |
| Ảnh và biểu mẫu | Đã kiểm tra xem ảnh toàn màn hình, chọn sao, nhập liệu khi có bàn phím, phục hồi nháp, lưu đánh giá và thêm quán kèm ảnh qua bộ nhớ ứng dụng. Bài kiểm tra nhập ảnh dùng URI do FileProvider cấp. Chưa xác minh từng ứng dụng camera hay trình chọn ảnh của nhà sản xuất. |
| Bản đồ | Đã kiểm tra thao tác Chỉ đường mở Google Maps và quan sát Intent chứa đúng địa chỉ mã hóa của Phở Nhà Mộc. Chuyển sang trình duyệt khi thiếu Google Maps được kiểm tra bằng trình xử lý Intent mô phỏng. |
| Hiệu năng | `frames-emulator.txt` ghi 177/218 khung hình trễ ở lần đo bằng SwiftShader. Lần đo khi quay màn hình với GPU máy chủ ghi 22/22 khung hình trễ. Máy ảo cũng báo ANR trong các tiến trình hệ thống. Có một ANR khi Foody khởi động, luồng chính đợi bộ dựng hình. Đã bỏ cơ chế tự giữ splash trên Android 12 trở lên và quan sát ứng dụng vào lại Trang chủ. Chưa thể kết luận đã loại bỏ mọi ANR, rò rỉ bộ nhớ, nhấp nháy hoặc đạt 60/90/120 FPS trên máy thật. |

## Cách chuyển ảnh và giữ trạng thái

`FoodyNavHost` dùng FragmentNavigator với cùng ID của NavBackStackEntry. Khi đi từ thẻ quán, Fragment nguồn chuyển sang STARTED và giữ cây View, RecyclerView, dữ liệu, vị trí cuộn và các bộ lọc. Mỗi lần mở có một tên chuyển ảnh riêng, gắn với ID của màn hình nguồn, khu vực, ô ảnh và ID quán. Khi cần gắn lại, mã chỉ tìm trong đúng khu vực và từ chối phần tử đã bị loại khỏi adapter.

`RestaurantPhotoReveal` vẽ một Drawable trên lớp tạm, nội suy khung ảnh, vùng nhìn thấy, centerCrop và góc bo. Một OnBackPressedCallback điều khiển nút quay lại và tiến trình vuốt. Hủy vuốt đưa ảnh về tiêu đề. Chỉ thao tác hoàn tất mới gọi pop. Nếu ảnh tiêu đề đã cuộn khỏi màn hình, chuyển động bắt đầu ở mép thanh điều hướng. Nếu mất nguồn, màn hình mờ dần. Bộ dựng kính dùng lại hậu cảnh đã lấy mẫu trong lúc chuyển ảnh.

Phần kính dựa trên cơ chế Android sẵn có với RuntimeShader, RenderEffect và phương án dự phòng cho Android cũ. [Tài liệu Liquid Glass](https://liquidglass.onemorethink.dev/docs) mô tả React và WebGL2, được dùng để tham khảo chuyển động và hiệu ứng quang học. Cử chỉ quay lại dựa trên [hướng dẫn Predictive Back của Android](https://developer.android.com/guide/navigation/custom-back/predictive-back-gesture).
