# Circular Carousel trên Home

## Phạm vi và tham chiếu

Thay dải Danh mục bằng `CircularCarouselView` native Java/XML. Không sử dụng WebView, JavaScript, React hoặc Compose trong ứng dụng. Thanh tìm kiếm, thanh điều hướng và hình thức các thẻ món/thức uống giữ nguyên.

Đã đối chiếu trang https://www.reactbits.dev/components/circular-carousel và mã nguồn `src/content/Components/CircularCarousel/CircularCarousel.jsx` trong https://github.com/DavidHDev/react-bits. Tham khảo preset cylinder: thẻ được chia thành nhiều dải uốn quanh trụ, xoay theo trục Y, nghiêng cả vòng, phối cảnh, giảm độ nổi của mặt sau và lò xo căn giữa. Đây là phần triển khai Android riêng, không nhúng runtime/mã React.

## Component và chuyển động

- `CircularCarouselView extends ViewGroup`. Mỗi mục là một View con có click/focus/accessibility native; thứ tự vẽ được sắp từ xa tới gần.
- `Canvas.drawBitmapMesh`: 12 dải cong × 2 hàng, cong thật theo bán kính trụ, phép chiếu phối cảnh cả X/Y/Z. Mặt sau quay texture để chữ không bị lật gương. Bề mặt không cong theo chiều dọc nên hai hàng đủ cho góc nghiêng nhỏ, giảm vertex upload và phép tính mỗi frame. Bitmap bo góc, ảnh center-crop, bóng và lớp nền chữ được cache; viền cam chỉ xuất hiện trên mục đã chọn. Nhãn trước giữ cỡ 14sp sau khi fit màn hình, tối đa hai dòng khi phóng chữ.
- Tọa độ quay tính bằng đơn vị mục, không có đầu/cuối. Chỉ dùng sáu mục thật; không nhân bản ảnh hay View. Chuẩn hóa pha sau các vòng để tránh mất chính xác float.
- `GestureDetector` nhận tap, `VelocityTracker` đo vận tốc ngón tay, `OverScroller` xử lý quán tính. Khi hết quán tính, `SpringAnimation` của AndroidX DynamicAnimation căn danh mục gần nhất về giữa. Bấm thẻ bên cạnh chọn đường quay ngắn nhất. Kéo mới ngắt chuyển động cũ ngay.
- Autoplay chậm 5 độ/giây, chờ 6 giây sau tương tác. Autoplay chỉ thay đổi hình học; không phát callback chọn và không cập nhật bộ lọc. Viền cam tiếp tục chỉ mục đã lọc, kể cả khi nó đã đi khỏi giữa vòng.
- Kéo ngang được carousel giữ; khi xác định là kéo dọc, carousel nhường touch stream cho ScrollView cha. Có xử lý ACTION_CANCEL và chuyển ngón tay trong multi-touch.
- Tắt callback/scroll/animator khi component bị tháo, ra khỏi vùng nhìn thấy, mất focus cửa sổ hoặc Fragment chuyển nền. Tôn trọng Animator duration scale = 0, kể cả khi thay đổi lúc đang chạy. Khi TalkBack đang bật, không tự xoay; có thao tác accessibility cuộn trái/phải và bàn phím D-pad.

## Tích hợp dữ liệu

`HomeViewModel` dùng SavedStateHandle giữ bộ lọc và quan sát Room qua repository hiện có. Danh mục dùng chính `BrowseViewModel.Filter.includes`, giữ ánh xạ cũ:

| Danh mục | Bộ lọc hiện có |
| --- | --- |
| Món Việt | RICE |
| Ăn nhanh | OTHER |
| Đồ uống | CAFE |
| Bữa sáng | NOODLES |
| Bữa trưa | RICE |
| Bữa tối | OTHER |

Ban đầu vẫn là bốn món và bốn thức uống nổi bật cũ. Sau khi người dùng chọn/vuốt thả, hàng tương ứng hiển thị các quán Room đúng loại; hàng không liên quan ẩn đi. Tên quán và địa chỉ dùng kiểu thẻ cũ. Danh sách đổi bằng fade-out 100 ms rồi fade/slide-in 260 ms. Nút **Tất cả** ngay cạnh Danh mục khôi phục hai hàng nổi bật ban đầu. **Xem tất cả** tiếp tục mở màn Khám phá với bộ lọc tương ứng. Chạm thẻ kết quả vẫn mở Chi tiết quán, gồm shared-element ảnh có sẵn.

## Tái sử dụng

Khai báo `vn.edu.course.foody.ui.CircularCarouselView` trong XML, gọi `setItems(List<Item>)` trên UI thread rồi `setOnItemSelectedListener`. `restoreSelection(-1)` xóa chọn mà không phát sự kiện người dùng. `selectItem(index, animate)` chọn rõ ràng và phát callback khi căn giữa xong. Fragment sở hữu View nên gọi `setHostActive(false/true)` từ onPause/onResume và xóa listener trong onDestroyView. View tự tháo mọi observer khi detach.

| XML attribute | Đơn vị / ý nghĩa |
| --- | --- |
| carouselCardWidth / carouselCardHeight | dp, kích thước thẻ |
| carouselRadius | dp; 0 tự tính từ số mục và khoảng cách |
| carouselGap | dp, dùng tính bán kính tự động và độ nhạy kéo |
| carouselCornerRadius | dp, góc bo texture |
| carouselPerspective | dp, tiêu cự phối cảnh |
| carouselTilt | độ, nghiêng vòng theo trục X |
| carouselCurvature | 0–1; 0 thẻ phẳng, 1 cong theo trụ |
| carouselAutoRotate / carouselAutoSpeed | bật/tắt; độ mỗi giây |
| carouselResumeDelay | ms chờ sau tương tác |
| carouselInertia | hệ số quán tính 0.1–2 |
| carouselSpringStiffness | độ cứng lò xo 50–800 |
| carouselSpringDamping | tỷ lệ giảm chấn 0.5–1.5 |

Giá trị Home: thẻ 144 × 138 dp, component cao 180 dp; bán kính 190 dp, phối cảnh 1300 dp, nghiêng -5 độ. Tự scale vừa chiều rộng/chiều cao khi đổi kích thước. Dùng màu Foody hiện có và màu đêm tương ứng. Bitmap được decode theo kích thước cần dùng, không decode/rebuild khi xoay; mảng mesh, thứ tự vẽ và hình học cong được tái sử dụng.

## Kiểm tra

`CircularCarouselTest` kiểm tra lọc Room tại Home, giữ chọn qua recreate, xóa bộ lọc, tap thẻ cạnh, vòng cuối → đầu theo đường ngắn, swipe ngang không kéo trang, swipe dọc nhường ScrollView, tự xoay không đổi lọc và dừng khi chuyển nền.

Chạy `gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug`. Trên máy thử đã cấp quyền thông báo, chạy instrumentation class `vn.edu.course.foody.ui.CircularCarouselTest`. Các kiểm thử chuyển động cần bật Animator duration scale; kiểm tra riêng khi đặt scale = 0 để xác nhận chọn tức thì và không tự xoay. Đo frame time trên máy đích trước khi khẳng định 60 FPS; kết quả trên máy ảo renderer phần mềm không đại diện cho mọi GPU Android.

### Kết quả kiểm tra ngày 02/12/2026

- Gradle assembleDebug, assembleDebugAndroidTest, testDebugUnitTest và lintDebug thành công. Lint: 0 lỗi, 81 cảnh báo trên toàn dự án.
- Bộ hồi quy 16 test không có failure. Sau tinh chỉnh mesh và nhãn trên màn hình hẹp, sáu test carousel tiếp tục đạt trên bản cuối, gồm fling và reduced motion/accessibility.
- Đã xem ảnh sáng/tối ở viewport 432 × 960 dp và màn hình 320 × 740 dp với font scale 1.3. Ảnh QA nằm trong `artifacts/carousel-final-*.png` (thư mục artifacts không đưa vào Git).
- Máy ảo Pixel 10 Pro XL, Android API 37, GPU host Intel Iris Xe: đợt lấy mẫu sau khởi động ghi 552 frame, 36 janky frame (6.52%). Cửa sổ framestats cuối 120 frame có nhịp khoảng 54.5 FPS; thời gian input/layout trung vị khoảng 0.57 ms. Đây là kết quả quan sát trên môi trường thử, chưa xác nhận 60 FPS ổn định trên thiết bị thật. Log thô ở `artifacts/carousel-framestats-host.txt`.
