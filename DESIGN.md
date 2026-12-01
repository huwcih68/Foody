# Giao diện Foody Android

Foody giúp người dùng tìm quán theo tên, địa chỉ hoặc loại món, đọc nhận xét và gửi đánh giá. Phương án A dùng một cột thẻ trên Trang chủ để ảnh món và điểm sao dễ thấy khi lướt.

## Hình thức

- Bộ mặt Photo với nền kem sáng, mặt thẻ trắng, cam đất `#A43D26`. Màu và kiểu chữ được khai trong `app/src/main/res/values/foody_styles.xml`.
- Tiêu đề quán và chữ Foody dùng font serif của Android. Nội dung, nhãn và nút dùng sans-serif của hệ thống. Cỡ chữ dùng `sp` để theo mức phóng chữ của thiết bị.
- Ảnh món bo 22 dp, khối thông tin và nhận xét bo 18 dp, nút bo 14 dp. Điểm sao có ký hiệu, số và mô tả cho trình đọc màn hình.
- Giao diện dùng chủ đề sáng. Khi Android tắt hoạt ảnh, app bỏ hiệu ứng trượt thẻ, mờ danh sách, mở rộng ảnh, nảy sao và thu nút, đồng thời hiện dấu tích ngay khi gửi thành công.

## Luồng

1. Trang chủ → chạm thẻ quán → Chi tiết quán.
2. Chi tiết quán → **Viết đánh giá** → màn đánh giá của chính quán đó.
3. Viết đánh giá → chọn 1–5 sao → thêm nhận xét và ảnh tùy chọn → **Gửi đánh giá**.
4. **Đã gửi đánh giá** → **Về chi tiết quán** → cập nhật điểm và danh sách nhận xét. Nếu lưu lỗi, biểu mẫu giữ bản nháp để gửi lại.

## Dữ liệu mẫu

Tên quán, địa chỉ, giờ, số điện thoại, thực đơn và nhận xét có sẵn đều là dữ liệu minh họa. Ảnh người dùng chọn được giữ theo quyền đọc ảnh đã cấp cho app và đánh giá được lưu trên thiết bị bằng Room.

- Ảnh phở dùng tài nguyên `foody_hero.png` được tạo bằng ImageGen trong dự án.
- Ảnh cơm tấm của [Phương Huy](https://commons.wikimedia.org/wiki/File:C%C6%A1m_t%E1%BA%A5m_S%C3%A0i_G%C3%B2n_(s%C6%B0%E1%BB%9Dn_tr%E1%BB%A9ng),_ng15th8n2022.jpg), giấy phép [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Ảnh được giảm kích thước và chuyển sang WebP.
- Ảnh cà phê của [Dương Vinh Hoàng](https://commons.wikimedia.org/wiki/File:C%C3%A0_ph%C3%AA_s%E1%BB%AFa_%C4%91%C3%A1_VN.jpg), giấy phép [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Ảnh được giảm kích thước và chuyển sang WebP.
