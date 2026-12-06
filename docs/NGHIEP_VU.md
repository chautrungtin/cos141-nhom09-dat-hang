# Quy tắc nghiệp vụ yêu cầu tham gia BHNT

## Tại sao không đặt tên luồng là “mua xong, hợp đồng có hiệu lực”?

Trong bảo hiểm nhân thọ, hồ sơ kê khai, việc xác nhận thu phí ban đầu, thẩm định/chấp thuận, phát hành và ngày hiệu lực là những khái niệm khác nhau. Điều kiện phát sinh hiệu lực và bảo hiểm tạm thời phụ thuộc điều khoản sản phẩm. Vì vậy demo chỉ xác nhận đã tiếp nhận một yêu cầu chờ thẩm định; không phát hành hợp đồng.

Nguồn tham khảo chính thức của doanh nghiệp bảo hiểm (đã đối chiếu khi xây dựng ngày 06/12/2026):

1. Manulife Việt Nam, [Mua bảo hiểm nhân thọ như thế nào cho đúng và đủ bước?](https://www.manulife.com.vn/vi/kien-thuc/mua-bao-hiem-nhan-tho-nhu-the-nao-cho-dung-va-du-buoc.html), các bước kê khai, phí ban đầu, thẩm định và phát hành. Lịch sử bệnh không đồng nghĩa tự động bị từ chối; bảo hiểm tạm thời tùy điều khoản.
2. Bảo Việt Nhân thọ, [Quy trình phát hành hồ sơ yêu cầu bảo hiểm eKYC](https://www.baovietnhantho.com.vn/dich-vu-khach-hang/quy-trinh-phat-hanh-ho-so-yeu-cau-bao-hiem-ekyc), phân biệt xác nhận tham gia và định danh với quyết định chấp nhận/phát hành.
3. Spring Framework, [Rolling back a declarative transaction](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/rolling-back.html), rollback khi exception đi ra ngoài phương thức được quản lý giao dịch.

Đây là tham khảo để định hình luồng, không sao chép điều khoản, giới hạn hoặc biểu phí của các doanh nghiệp trên. Hai sản phẩm `DEMO-LIFE`, `DEMO-ACCIDENT` là dữ liệu tự tạo phục vụ học tập, không đại diện cho Bảo Việt, Manulife hoặc một sản phẩm thương mại.

## Quy tắc được thực thi tại server

| Quy tắc | Cách thực hiện |
|---|---|
| Một bên mua = một người được bảo hiểm thành niên | selfInsured phải true; ngày sinh hợp lệ và từ 18 tuổi; không giả định xử lý mua cho trẻ em/người khác |
| Một sản phẩm chính | Phải có đúng một MAIN khi xác nhận; không cho gửi phương án chỉ có bổ trợ |
| Bổ trợ | requiredMainCode phải phù hợp; cùng người được bảo hiểm; số tiền không vượt chính theo cấu hình demo |
| Sản phẩm còn tiếp nhận | active=true, tìm bằng mã từ DB; mã không tồn tại bị từ chối |
| Không có số lượng hàng hóa | quantity phải đúng 1; thay đổi mức bảo vệ bằng sumAssured |
| Điều kiện tuổi | minAge/maxAge và maxMaturityAge kiểm tra từ DB, không áp dụng một giới hạn cho mọi sản phẩm thực tế |
| Thời hạn | 5–30 năm trong demo; đóng phí đều suốt thời hạn, paymentYears=coverageYears |
| Tài chính | Kê khai thu nhập dương, có nghề nghiệp; chưa thẩm định tài chính, không coi khai thu nhập là đã chứng minh khả năng đóng phí |
| Sức khỏe | YES phải có chi tiết; NO vẫn chờ thẩm định; không tự tăng phí/từ chối do bệnh sử |
| Người thụ hưởng | 1–5 người theo phạm vi demo, thông tin hợp lệ, không lặp, tỷ lệ >0, tổng 100%; không phải chính người được bảo hiểm cho quyền lợi tử vong |
| Kê khai và đồng ý | Ba xác nhận bắt buộc; lưu version xác nhận, thời điểm gửi, người lập; không phải bằng chứng eKYC/chữ ký số |
| Phí | Đọc ratePerThousand và version từ DB, BigDecimal, không sử dụng giá client; lưu snapshot tên sản phẩm, mức bảo vệ và phí |
| Xác nhận thay đổi | Quote lưu server trong session, hết hạn sau 15 phút; đổi giỏ làm mất quote, đổi biểu phí/điều kiện phải xác nhận lại |
| Lỗi lưu | Rollback toàn bộ đầu yêu cầu, chi tiết, người thụ hưởng và nhật ký; không xóa giỏ khi lỗi |
| Gửi lặp | quote_id UNIQUE và kiểm tra người lập; gửi lại cùng quote trả mã yêu cầu ban đầu |
| Quyền truy cập | Chỉ tài khoản có vai trò được phép; danh sách/chi tiết theo người lập; CSRF token cho API thay đổi dữ liệu |
| Hoàn tất | SUBMITTED_PENDING_REVIEW + NOT_COLLECTED; không ghi số hợp đồng, ngày hiệu lực, biên lai hoặc chấp thuận bảo hiểm |

## Biểu phí minh họa

Phí năm = số tiền bảo hiểm / 1.000 × hệ số sản phẩm × [1 + 0,02 × max(0, tuổi − 30)]. Hệ số MAIN=12, RIDER=2; version DEMO-V1. Phí kỳ = phí năm / 1, 2, 4 hoặc 12; từng quyền lợi làm tròn tới đồng trước khi cộng.

Đây là phép tính minh họa kỹ thuật phục vụ tính tiền phía server, không là mô hình định phí được chuyên gia tính toán phê duyệt. Nó chưa mô hình hóa giới tính, nghề nghiệp, sức khỏe, chi phí, dự phòng, thời hạn theo bảng phí thực tế hoặc tái bảo hiểm. Không dùng kết quả này tư vấn hoặc thu phí thật.

## Ranh giới với project cũ

Luồng mới hoạt động độc lập trên MySQL; không viết SQLite trong cùng transaction. Các chức năng báo giá, hợp đồng, thu phí cũ chưa được cải tạo toàn bộ. Việc bổ sung module này không xác nhận toàn bộ project cũ đáp ứng quy trình nghiệp vụ của một doanh nghiệp bảo hiểm. Muốn triển khai thực tế cần tích hợp sản phẩm/biểu phí được phê duyệt, định danh, bằng chứng đồng ý, thẩm định, phát hành, đối soát phí và kiểm soát truy cập theo phân công thực tế.
