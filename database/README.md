# Cơ sở dữ liệu của bài demo

MySQL 8.4. File `01_schema_va_du_lieu_mau.sql` tạo năm bảng `nb_*`, khóa ngoại và hai sản phẩm giả định `DEMO-LIFE` và `DEMO-ACCIDENT`. Spring Boot tự chạy bản script cùng nội dung từ `src/main/resources/enrollment-schema.sql` khi khởi động. Không cần nhập thủ công nếu chạy bằng `CHAY_DEMO.command`.

Nếu dùng MySQL có sẵn, tạo một schema rỗng dành riêng cho demo, cấp quyền cho tài khoản cục bộ, rồi chạy script 01 trong schema đó. Có thể đặt `ENROLLMENT_DB_URL`, `ENROLLMENT_DB_USER` và `ENROLLMENT_DB_PASSWORD` để Spring Boot dùng schema/tài khoản tương ứng. Không chạy script trên cơ sở dữ liệu thật. Bản SQLite phụ trợ được ứng dụng tạo khi chạy; không có tệp dữ liệu SQLite nào phải chép vào kho.

Sau khi thao tác với dữ liệu mẫu, chạy `02_doi_chieu_demo.sql` để xem bốn số đếm và kiểm tra `order_id`. Gây lỗi sau khi ghi chi tiết đầu tiên thì bốn số đếm không đổi; gửi thành công với một sản phẩm chính và một bổ trợ thì tăng lần lượt **1, 2, 1, 1**. Mã ID cụ thể có thể khác lần chạy dùng để chụp ảnh.
