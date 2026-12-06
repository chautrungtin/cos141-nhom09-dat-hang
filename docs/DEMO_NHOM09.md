# Kịch bản trình bày Nhóm 9, phiên bản wizard

Đề tài: **Xây dựng chức năng đặt hàng (Bài 7.3)**. Thành viên: Châu Trung Tín (2410060248), Nguyễn Minh Tiến (2410060220).

## Mở sẵn trước khi trình bày

1. PowerPoint mới, phần Notes có lời nói, giải thích kỹ thuật và kịch bản.
2. Ứng dụng `http://localhost:5108/thamgia.html`, ở bước 2 với dữ liệu mẫu, MAIN 500 triệu và RIDER 100 triệu. Người mẫu 30 tuổi, đóng năm, thời hạn 20 năm, người thụ hưởng 100%. Các xác nhận ở bước 4 để người trình bày tự đánh dấu.
3. Console `http://localhost:5109`. Bấm **Lấy mốc trước demo**. Không cần database trống.
4. VS Code: `OrderService.java` (annotation dòng 48, flush dòng 94/107), `EnrollmentController.java` (submit và clearAfterCommit), `InsuranceOrderDetail.java`, `PricingService.java`, `InsuranceCart.java`, `enrollment-schema.sql` và test.

## 0:00–4:00: kiến thức kỹ thuật

| Thời gian | Slide | Ý chính |
|---|---|---|
| 0:00–0:10 | 1 | Đề tài chính, hai thành viên, ứng dụng minh họa |
| 0:10–0:35 | 2 | Đối chiếu bốn yêu cầu của đề cương |
| 0:35–1:10 | 3 | Checkout, các lớp và REST contract |
| 1:10–1:45 | 4 | Order–OrderDetail, JPA, FK, snapshot |
| 1:45–2:20 | 5 | SessionScope, giỏ, nháp và quote |
| 2:20–2:55 | 6 | Giá từ server, BigDecimal, validation |
| 2:55–3:40 | 7 | Service giao dịch, flush, commit, rollback |
| 3:40–4:00 | 8 | Test chứng minh hành vi, không giảng lại chuyên đề kiểm thử |

## 4:00–7:00: demo

| Thời gian | Thao tác | Nội dung nói |
|---|---|---|
| 4:00–4:35 | Từ bước 2 xem giỏ, tiếp tục bước 3, bước 4, đánh dấu hai xác nhận và tính phí | Giỏ/nháp theo phiên. Server kiểm tra từng bước. Quote tổng 6.200.000 đ/năm |
| 4:35–5:05 | Bước 5 mở công cụ seminar, thử lỗi sau chi tiết đầu tiên | Bốn số đếm trước/sau không tăng. Giữ giỏ và nháp. Sang DB bấm Ghi mốc sau rollback |
| 5:05–5:35 | Sang source OrderService, chỉ annotation và saveAndFlush | SQL đã thực thi, exception thoát ra proxy khiến rollback |
| 5:35–6:10 | Trở lại ứng dụng, gửi bình thường | Tạo mã yêu cầu, chờ thẩm định, chưa thu phí |
| 6:10–6:35 | Sang DB console, Ghi mốc sau commit | Delta +1 order, +2 detail, +1 beneficiary, +1 audit. Kiểm tra order_id |
| 6:35–7:00 | Sang Controller, chỉ orders.submit và clearAfterCommit | Chỉ dọn session sau khi Service proxy commit. UNIQUE quote_id chống ghi trùng |

## 7:00–8:00: hỏi đáp

- **Flush khác commit?** Flush đẩy SQL xuống DB, vẫn thuộc transaction và có thể rollback. Commit hoàn tất giao dịch.
- **Vì sao không xóa giỏ trong Service?** Session không rollback theo DB. Xóa sớm có thể mất dữ liệu nhập khi commit lỗi.
- **Giá giả từ client?** Submit dùng quoteId trong phiên, tính lại từ DB và so sánh. Không dùng tổng client gửi.
- **Rollback làm khuyết ID?** Auto-increment có thể đã cấp ID. Kiểm tra bản ghi và quan hệ, không yêu cầu ID liên tục.
- **Sản phẩm ngừng tiếp nhận hoặc số lượng 2?** Server từ chối. Quyền lợi quantity=1, mức bảo vệ thay đổi bằng sumAssured.
- **Hồ sơ có bệnh sử?** Yêu cầu chi tiết để thẩm định. Không tự động từ chối bảo hiểm.
- **Nháp sau restart?** Chưa có kho lưu bền vững, nháp chỉ trong session. Đây là giới hạn của demo.

## Khi cần dự phòng

Quote quá 15 phút: quay về bước 4 và tính lại. Chỉ đi tiếp sau khi dữ liệu hợp lệ.

Nếu ứng dụng chưa sẵn sàng: dùng ảnh `docs/minh-chung-v3` và báo cáo test, nói rõ là minh chứng đã chạy trước. Không giới thiệu ảnh chụp là kết quả của thao tác live.

Không bấm gửi thật trước lúc bắt đầu demo. Không chạy integration test vào database demo. Không xóa hồ sơ đã có để làm đẹp số liệu.
