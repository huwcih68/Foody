# Foody — native Android design

Ứng dụng dùng Java, XML, Material Components và Custom View; không có WebView hoặc Compose. Giữ bảng màu cam/đào và tài nguyên ảnh hiện có.

- Font offline: Be Vietnam Pro 400/500/600/700 trong `res/font`. Thương hiệu dùng 700, tiêu đề và nút dùng 600, chip dùng 500, nội dung dùng 400. Giấy phép ở `docs/licenses`.
- Token: `values/foody_styles.xml`, `values/dimens.xml`, `values/typography.xml`, `values/themes.xml`; bảng màu tối ở `values-night/colors.xml`. `foody_primary` và `foody_on_primary` dành cho hành động cần tương phản cao; `foody_accent` giữ màu nhận diện.
- Spacing theo nhịp 4/8dp, vùng chạm tối thiểu 48dp. Gallery tự chọn 2–4 cột theo chiều rộng để giữ vùng chạm của hai nút trên ảnh.
- Carousel là trụ 3D dùng mesh ảnh, có quán tính, spring và tự xoay. Chỉ lựa chọn chủ động thay bộ lọc. Chi tiết trong `docs/CIRCULAR_CAROUSEL.md`.
- Navigation dùng Canvas, hai spring với độ trễ khác nhau và cầu nối cubic Bézier. Khi bấm liên tục, spring giữ vị trí và vận tốc hiện tại. Icon và nhãn chuyển trạng thái đồng thời; dừng chuyển động khi cửa sổ bị ẩn.
- Biểu mẫu chia bốn bước, giữ dữ liệu bằng ViewModel/SavedStateHandle và bản nháp trên đĩa; xem trước dùng cùng component với chi tiết quán đã đăng.
- Tôn trọng cài đặt tắt animation của hệ thống. Không coi kiểm thử emulator là bằng chứng đạt 60 FPS trên mọi máy; cần profile thêm trên thiết bị thật.

Nguồn ảnh món ăn hiện có được giữ nguyên từ dự án. Không bổ sung ảnh stock để thay ảnh người dùng đóng góp.
