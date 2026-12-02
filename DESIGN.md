# Giao diện Foody Android

Foody giúp người dùng tìm quán theo tên, địa chỉ hoặc loại món, đọc nhận xét và gửi đánh giá. Phương án A dùng một cột thẻ trên Trang chủ để ảnh món và điểm sao dễ thấy khi lướt.

## Hình thức

- Bộ mặt Photo dựa trên Figma: Home nền đào `#FFD5B7`, các màn khám phá và chi tiết nền trắng, màu nhấn cam `#FF6B00`. Màu và kiểu chữ được khai trong `app/src/main/res/values/foody_styles.xml`.
- Chữ Foody màu cam ở góc trên trái Trang chủ là dấu hiệu nhận diện; thanh điều hướng dưới cùng trải hết chiều rộng thiết bị.
- Tiêu đề, nội dung, nhãn và nút dùng sans-serif của hệ thống để gần typography Inter của Figma. Cỡ chữ dùng `sp` để theo mức phóng chữ của thiết bị.
- Ảnh món bo 22 dp, khối thông tin và nhận xét bo 18 dp, nút bo 14 dp. Điểm sao có ký hiệu, số và mô tả cho trình đọc màn hình.
- Giao diện hỗ trợ sáng, tối và theo hệ thống. Khi Android tắt hoạt ảnh, app bỏ hiệu ứng trượt thẻ, mờ danh sách, mở rộng ảnh, nảy sao và thu nút, đồng thời hiện dấu tích ngay khi gửi thành công.
- Đầu Trang chủ dùng gradient cam đào–hồng san hô; viên chỉ báo dưới bộ lọc dùng cùng dải màu. Thẻ quán lên lệch nhịp và nảy nhẹ, ảnh chi tiết theo cuộn, sao đánh giá sáng lần lượt, gửi thành công có confetti nhỏ. Các chuyển động này cũng tắt khi hệ thống tắt hoạt ảnh.
- Thẻ món ăn và thức uống nổi bật chuyển chính ảnh món sang ảnh đầu trang Chi tiết trong 480 ms; khi hệ thống tắt hoạt ảnh, trang mở ngay. Hiệu ứng chạm không co thẻ để ảnh chuyển tiếp bắt đầu đúng vị trí.

## Luồng

1. Trang chủ → chạm thẻ quán → Chi tiết quán.
   Mỗi món ăn hoặc thức uống nổi bật cũng mở thẳng chi tiết quán tương ứng.
2. Chi tiết quán → **Viết đánh giá** → màn đánh giá của chính quán đó.
3. Viết đánh giá → chọn 1–5 sao → thêm nhận xét và ảnh tùy chọn → **Gửi đánh giá**.
4. **Đã gửi đánh giá** → **Về chi tiết quán** → cập nhật điểm và danh sách nhận xét. Nếu lưu lỗi, biểu mẫu giữ bản nháp để gửi lại.

## Dữ liệu mẫu

Tên quán, địa chỉ, giờ, số điện thoại, thực đơn và nhận xét có sẵn đều là dữ liệu minh họa. Ảnh món là ảnh chụp thật nhưng không đại diện cho chính các quán mẫu. Ảnh người dùng chọn được giữ theo quyền đọc ảnh đã cấp cho app và đánh giá được lưu trên thiết bị bằng Room. Bản dữ liệu mới có thêm 15 quán và thực đơn, kể cả khi nâng cấp từ bản cài cũ.

Mỗi quán mẫu có ảnh riêng; 6 danh mục Trang chủ cũng dùng 6 ảnh khác, không trùng với thẻ quán. Bảng nguồn, tác giả và giấy phép của toàn bộ ảnh mới ở [PHOTO_CREDITS.md](PHOTO_CREDITS.md).

- Ảnh phở mới: [GiveMeMollusks](https://commons.wikimedia.org/wiki/File:Two_bowls_of_ph%E1%BB%9F_b%C3%B2_with_various_toppings.jpg), [CC0](https://creativecommons.org/publicdomain/zero/1.0/).
- Ảnh cơm tấm của [Phương Huy](https://commons.wikimedia.org/wiki/File:C%C6%A1m_t%E1%BA%A5m_S%C3%A0i_G%C3%B2n_(s%C6%B0%E1%BB%9Dn_tr%E1%BB%A9ng),_ng15th8n2022.jpg), giấy phép [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Ảnh được giảm kích thước và chuyển sang WebP.
- Ảnh cà phê của [Dương Vinh Hoàng](https://commons.wikimedia.org/wiki/File:C%C3%A0_ph%C3%AA_s%E1%BB%AFa_%C4%91%C3%A1_VN.jpg), giấy phép [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Ảnh được giảm kích thước và chuyển sang WebP.
- Ảnh burger của [Amebrahtu1997](https://commons.wikimedia.org/wiki/File:A_Homemade_Cheeseburger.jpg), pizza của [Douglas Perkins](https://commons.wikimedia.org/wiki/File:Margarita_Pizza.jpg), bánh sô cô la của [Raysonho](https://commons.wikimedia.org/wiki/File:ChocolateCake.jpg): [CC0](https://creativecommons.org/publicdomain/zero/1.0/).
- Ảnh sữa lắc dâu của [Vancouver Bites!](https://commons.wikimedia.org/wiki/File:Strawberry_Milkshake_-_Acme_Cafe_in_Vancouver.jpg): [CC BY-SA 2.0](https://creativecommons.org/licenses/by-sa/2.0/).
- Ảnh sinh tố xoài của [Bahnfrend](https://commons.wikimedia.org/wiki/File:Mango_Smoothie,_Petra_Restaurant,_2026_(02).jpg): [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
- Ảnh cappuccino của [Alex1011](https://commons.wikimedia.org/wiki/File:Capuccino.jpg), ảnh bún bò của [Takeaway](https://commons.wikimedia.org/wiki/File:Saigon_Bun_bo_hue.jpg): [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/).
- Ảnh món chay của [Takeaway](https://commons.wikimedia.org/wiki/File:Saigon_Vegetarian_food.jpg): [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/).
- Các ảnh nguồn mới được thu nhỏ và chuyển sang WebP; các bản WebP phái sinh giữ cùng giấy phép tương ứng. Danh sách tệp nguồn và lệnh tải nằm trong `photo_sources.py`.
