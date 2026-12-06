# Kiểm thử bản nâng cấp Nhóm 9

- Build JAR: thành công, Java 21 và Maven 3.9.9.
- H2: 39 ca, không lỗi, không bỏ qua.
- MySQL nhom09_wizard_test: cùng 39 ca, không lỗi, không bỏ qua.
- E2E JAR cuối trên cổng 5108: 34 điểm đạt, không có lỗi JavaScript chưa xử lý.
- Desktop 1440px, mobile 390px: không tràn ngang tài liệu. Thanh thao tác nằm sau trường nhập.
- Emulation prefers-reduced-motion: mọi lời gọi scrollIntoView dùng auto, tắt animation panel và transition nút. Chế độ bình thường còn animation chuyển bước.
- Quote mẫu 6.200.000 đồng/năm. Rollback giữ nguyên bốn số đếm, giữ giỏ và nháp. Commit tăng +1/+2/+1/+1 và xóa dữ liệu nhập.
- Gửi lại cùng quote, sửa giá, thay đổi dữ liệu/biểu phí, quyền truy cập và tổng thụ hưởng đều nằm trong kiểm thử tái sử dụng.
- Minh chứng MySQL ba pha và hai chi tiết cùng order_id nằm trong mysql-three-phases.json, cùng một runId.
- JAR SHA-256: 414adb9e4a9b05180c3a1b7731bf7987bd232687a98a2565d15cc9dafe0161e0

Môi trường nghiệp vụ là dữ liệu giả định, không giao dịch bảo hiểm thật. Các số đếm trong ảnh thuộc lần chạy đã lưu, không cần khớp số nền của lần demo mới.

Chưa kiểm chứng triển khai nhiều node hoặc phát hành bảo hiểm thực tế. Kiểm thử cú pháp script không thay thế chạy quy trình trên máy khác. Không chạy test xóa dữ liệu trên database demo gốc.
