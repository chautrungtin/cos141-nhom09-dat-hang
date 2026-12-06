# Nhóm 9 — Xây dựng chức năng đặt hàng, Bài 7.3

Châu Trung Tín — 2410060248  
Nguyễn Minh Tiến — 2410060220

Ứng dụng minh họa lập yêu cầu tham gia bảo hiểm nhân thọ. Module dùng Java 21, Spring Boot 3.3.5, Spring Data JPA, MySQL 8.4 và HTML/CSS/JavaScript.

## Chạy bản nâng cấp

Cần JDK 21, Maven và Docker Desktop. Tại thư mục gốc sau khi clone:

```bash
mvn package
./CHAY_DEMO.command
```

Mở `http://localhost:5108`, đăng nhập tài khoản mẫu `admin / admin123`, chọn **Đăng ký tham gia BHNT**. Có thể mở trực tiếp `http://localhost:5108/thamgia.html` sau khi đăng nhập.

Chạy `./MO_DB.command` trong cửa sổ terminal khác, rồi mở `http://localhost:5109` để xem MySQL, schema và source. Console chỉ cung cấp các truy vấn đọc định sẵn.

Cấu hình `seminar,upgrade` dùng database `nhom09_upgrade_demo`, cổng 5108 và cookie `Nhom09.Upgrade.Auth`. Starter tạo riêng database này trên MySQL của project Docker `nhom09-seminar`. Không đổi database `nhom09_enrollment`, không dừng bản dự phòng 5088/5089. Cổng MySQL gắn với 127.0.0.1:3307. Thông tin đăng nhập cấu hình mặc định chỉ dùng trên máy học tập, có thể thay bằng biến môi trường trong compose.

Nếu đặt `Nhom09_Upgrade_Demo.jar` cạnh thư mục source, starter dùng JAR đó. Nếu không, starter dùng `target/web-1.0.0.jar` sau khi build.

## Hồ sơ bài tập

- [Lược đồ MySQL, dữ liệu mẫu và truy vấn đối chiếu](database/README.md)
- [Hướng dẫn demo](docs/DEMO_NHOM09.md) và [lời đọc 8 phút](docs/LOI_DOC_8_PHUT.txt)
- [Kết quả kiểm thử](docs/KET_QUA_KIEM_THU.md) và [ảnh MySQL trước/sau](docs/minh-chung-v3/15-mysql-table-three-phases.png)

Chỉ dùng trên localhost với dữ liệu giả định. Không đưa tài khoản và mật khẩu mẫu lên môi trường thật.

## Luồng nghiệp vụ

Năm bước: người tham gia, phương án bảo vệ, sức khỏe/người thụ hưởng, kiểm tra tờ khai, xác nhận phí và gửi. Bên mua đồng thời là người được bảo hiểm thành niên trong phạm vi demo. Một sản phẩm chính, các bổ trợ tương thích, quantity=1 cho mỗi quyền lợi. Người dùng điều chỉnh số tiền bảo hiểm thay vì số lượng người.

Server kiểm tra từng bước, tính phí bằng BigDecimal từ cấu hình MySQL và giữ quote trong session. Sửa giỏ hoặc tờ khai làm mất hiệu lực quote. Lần gửi chỉ dùng quoteId trong phiên, server kiểm tra và tính lại trước khi lưu. Quote có thời hạn 15 phút.

OrderService lưu đầu yêu cầu, chi tiết, người thụ hưởng và nhật ký trong cùng transaction. Gây lỗi sau khi flush đầu yêu cầu/chi tiết giúp kiểm chứng rollback. Controller chỉ dọn giỏ và nháp sau commit. UNIQUE quote_id cùng truy vấn theo người lập bảo vệ việc gửi trùng.

Gửi thành công tạo yêu cầu chờ thẩm định, chưa thu phí hoặc phát hành hợp đồng. Khai có thông tin sức khỏe cần mô tả và thẩm định thêm, không tự động từ chối. Sản phẩm và biểu phí DEMO-V1 là giả định. Không quản lý tồn kho. Trạng thái sản phẩm active cho biết có tiếp nhận sản phẩm trong demo.

## Giao diện

Bước hiện tại và bước tiếp theo hiển thị rõ. Phương án bên phải cập nhật theo dữ liệu, phí chỉ xuất hiện sau khi server tính. Thanh thao tác nằm sau biểu mẫu để không che trường nhập. Hiệu ứng chuyển bước và tương tác tôn trọng prefers-reduced-motion, gồm cả cuộn trang bằng JavaScript. Có liên kết bỏ qua điều hướng và trạng thái bận cho biểu mẫu.

## Source để giải thích

- `EnrollmentController.java`: API giỏ, nháp, validate, quote và submit, dọn phiên sau commit.
- `InsuranceCart.java`: dữ liệu theo session, vô hiệu quote khi thay đổi.
- `PricingService.java`: quy tắc tuổi, mức bảo vệ, bổ trợ, thụ hưởng và BigDecimal.
- `InsuranceOrderDetail.java`, `enrollment-schema.sql`: JPA, khóa ngoại, unique, snapshot.
- `OrderService.java`: annotation transaction, flush, điểm gây lỗi, lưu bốn bảng.
- `EnrollmentIntegrationTest.java`: kiểm chứng commit/rollback thực, gửi trùng và dữ liệu sai.
- `static/thamgia.js`, `thamgia.css`: tương tác và giảm chuyển động.

Các lớp Java thuộc `src/main/java/com/hosobaohiem/web/enrollment`.

## Kiểm thử bản bàn giao

39/39 ca H2, 39/39 ca MySQL, 34/34 điểm E2E trên giao diện cuối. Xem `docs/KET_QUA_KIEM_THU.md` và `docs/minh-chung-v3/verification-final.json`. Hình MySQL ba pha thuộc cùng một lần chạy, định danh trong `mysql-three-phases.json`.

```bash
mvn test
NODE_PATH=/duong/dan/node_modules node scripts/verify-wizard.cjs
```

E2E chỉ chấp nhận cổng 5108, dùng dữ liệu mẫu của database bản nâng cấp. Cần module Playwright và Chrome cài sẵn. Khi chạy MySQL integration test, đặt TEST_DB_URL vào database kiểm thử riêng, TEST_DB_USER và TEST_DB_PASSWORD. Không chạy integration test trên database trình bày vì setup test xóa dữ liệu thử của bốn bảng.

## Giới hạn

Nháp chỉ tồn tại trong session. Chưa triển khai kho session dùng chung cho nhiều node, định danh, chữ ký điện tử, thu phí hoặc quy trình phát hành. synchronized(session) là khóa trong tiến trình, không phải khóa phân tán. Bộ test và dữ liệu mẫu không thay thế đánh giá triển khai thực tế.

Để quay lại bản dự phòng trên máy đã chuẩn bị, mở 5088/5089 và PowerPoint cũ. Hai phiên đăng nhập có tên cookie khác nhau.
