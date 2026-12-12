# Foody — kết quả nâng cấp ngày 08/12/2026

Đã chỉnh sửa trực tiếp Android Java/XML, giữ Room, Navigation, WorkManager và các luồng đóng góp hiện có. Đây là bản nâng cấp có thể build và kiểm thử; chưa đủ bằng chứng để gọi là bản thương mại hoàn tất.

## Đã triển khai

- Đồng bộ token Light Platinum/Plum/Amber và Dark Coffee/Silver/Lavender; dùng sắc amber tối cho chữ nhỏ để giữ độ tương phản. Khôi phục Be Vietnam Pro thay các khai báo serif, logo và tiêu đề chính đậm.
- Bottom navigation nổi trên nội dung, có giọt chuyển tab bằng hai spring giữ vận tốc khi đổi đích. Lớp nền lấy mẫu nội dung bên dưới ở độ phân giải thấp trên API 31+, có đường phản sáng; thiết bị cũ dùng nền đặc hơn. Đây là mô phỏng kính bằng downsampling, không phải shader khúc xạ vật lý.
- Dialog dùng window blur trên Android hỗ trợ. Thanh tìm kiếm và thẻ chọn quán có nền kính theo theme. Chưa triển khai blur hậu cảnh thật cho mọi nút, chip và bottom sheet.
- Danh mục Cover Flow có nội suy phối cảnh, scale, opacity và độ mờ theo vị trí; caption giữ nét. Tắt tự xoay, giữ fling/snap/spring và hỗ trợ giảm chuyển động.
- Tách nền lại sáu ảnh danh mục từ tài nguyên đang có bằng rembg, xuất WebP alpha và bản mờ/desaturate cho chiều sâu. Tổng 12 ảnh khoảng 377 KB. Không tạo ảnh AI mới; ảnh vẫn có khác biệt góc chụp và chất lượng tách nền, cần bộ ảnh được chụp/tạo thống nhất để đáp ứng đầy đủ brief.
- Giữ shared image transition, parallax, hiệu ứng nhấn, sao đánh giá, dấu tích và confetti có sẵn; hệ màu/font mới áp dụng qua tài nguyên dùng chung.
- Tách bản đồ khỏi màn hình học tập, có tìm kiếm tên/địa chỉ, bộ lọc loại quán/bán kính, chọn quán từ danh sách hoặc marker, ảnh/điểm/địa chỉ/nút chi tiết và mở Google Maps chỉ đường. Có camera tới quán và fit bounds, theme bản đồ tối, xử lý thiếu key, ngoại tuyến, GPS tắt và quyền vị trí. Marker chọn đổi màu; chưa có animation marker riêng.
- Key được đọc từ local.properties hoặc biến môi trường. Không lưu key giả. Loại bỏ geocoding tự ghi tọa độ vì khớp địa chỉ không chứng minh đúng quán.
- Xóa SessionFragment, SessionQuizFragment, DistanceLabFragment, route/menu/layout/icon và chuỗi thực hành; thay nút hồ sơ và chi tiết bằng bản đồ riêng.
- Room schema 7 và migration 6→7 xóa Trà Cháy cùng dishes/reviews/restaurant_info, giữ quán khác và dữ liệu yêu thích. Kiểm thử phân biệt rõ Trà Cháy với Trà Chay. Source ban đầu không có bản ghi Trà Cháy; migration xử lý nếu có trên bản cài trước.
- Bỏ ba đánh giá seed và số điện thoại giả chính xác; ngừng hiển thị giờ mở cửa tự đặt.

## Kiểm chứng

- assembleDebug, testDebugUnitTest và lintDebug thành công. Lint còn 152 cảnh báo, không có lỗi; không coi đây là lint sạch.
- Pixel 10 Pro XL emulator, Android 17/API 37: suite gồm 28 trường hợp, 26 qua, 2 bỏ qua do quyền thông báo. Có thêm kiểm thử xóa dữ liệu/quan hệ và luồng bản đồ thiếu key. Hai test thông báo cần chạy lại sau khi cấp POST_NOTIFICATIONS.
- Đã xem ảnh chụp Light/Dark và màn hình bản đồ thiếu key; điều hướng trên emulator hoạt động. Đã cài và mở APK debug.
- Những lần chạy đầu phát hiện thiếu đường migration trong test và lỗi xóa cả tên gần giống, đã sửa. Một số lượt gặp lỗi UiAutomation của runner; lượt cuối đầy đủ thành công.
- Chưa xác nhận mục tiêu 60 FPS bằng trace/benchmark, chưa chạy thiết bị thật hoặc toàn bộ ma trận kích thước/phiên bản Android. Chưa kiểm chứng TalkBack, shader nâng cao hoặc Maps có key thật.

## Còn thiếu để phát hành

1. API key Google Maps hợp lệ, billing, bật SDK và giới hạn package/SHA-1. Xem [MAPS_SETUP.md](MAPS_SETUP.md).
2. Xác thực 29 địa điểm kế thừa. Seed cũ có tên hư cấu; không có cơ sở để gán tọa độ. Danh sách đầy đủ ở [LOCATION_AUDIT.md](LOCATION_AUDIT.md). Không có marker cho địa điểm chưa có tọa độ. Chưa hoàn tất đối chiếu thực tế từng chi nhánh.
3. Quyền sử dụng và thông tin tác giả/giấy phép của bộ ảnh gốc cần được rà soát trước khi phát hành. Tách nền không tạo ra quyền sử dụng mới. Không khẳng định ảnh món ăn hiện có là ảnh của quán được đặt tên.
4. Ứng dụng tiếp tục lưu quán/đánh giá cục bộ. Chưa có backend tài khoản, đồng bộ cộng đồng, kiểm duyệt nội dung hoặc xác minh chủ quán; chưa thể coi là nền tảng đánh giá đa người dùng hoàn chỉnh.
5. Cần hoàn tất kính trên các loại surface còn lại, ảnh đồng bộ, kiểm thử bản đồ thật, hiệu năng và accessibility trước khi phát hành.

## Tệp kiểm tra trên máy

- APK: app/build/outputs/apk/debug/app-debug.apk
- Log build cuối: artifacts/product-final-build.log
- Log suite đầy đủ: artifacts/product-verification-final.log
- Báo cáo UI test: app/build/reports/androidTests/connected/debug/index.html
- Lint: app/build/reports/lint-results-debug.html
- Ảnh: artifacts/product-final-light.png, artifacts/product-final-dark.png, artifacts/product-map-dark.png, artifacts/category-assets-final.png

Cấu hình 100x hiện có dùng Sol 6.1 high với service tier priority. `100x config validate` hợp lệ. Không chạy judge độc lập trong công việc này.
