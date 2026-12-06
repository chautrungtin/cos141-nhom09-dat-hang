# ERD và giao dịch

```mermaid
erDiagram
    NB_ORDER ||--|{ NB_ORDER_DETAIL : contains
    NB_PRODUCT ||--o{ NB_ORDER_DETAIL : snapshots
    NB_ORDER ||--|{ NB_BENEFICIARY : designates
    NB_ORDER ||--|{ NB_ORDER_AUDIT : records
    NB_ORDER {
      bigint id PK
      string quote_id UK
      string application_number UK
      string created_by
      string status
      string payment_status
      decimal installment_premium
    }
    NB_ORDER_DETAIL {
      bigint id PK
      bigint order_id FK
      string product_code FK
      int quantity
      decimal sum_assured
      decimal annual_premium
      decimal installment_premium
      string tariff_version
    }
```

`InsuranceOrder` và `InsuranceOrderDetail` tương ứng Order–OrderDetail của đề cương. UI dùng thuật ngữ yêu cầu tham gia và quyền lợi để đúng bối cảnh BHNT. Quan hệ được ánh xạ `@ManyToOne` tại chi tiết; không cần serialize quan hệ hai chiều.

```mermaid
sequenceDiagram
    actor U as Người lập
    participant C as EnrollmentController
    participant P as PricingService
    participant S as OrderService proxy
    participant D as MySQL
    U->>C: Chọn quyền lợi (session)
    U->>C: Kê khai, yêu cầu tính phí
    C->>P: Kiểm tra và tính từ DB
    P-->>C: Quote lưu server, hạn 15 phút
    C-->>U: Xem phí và điều kiện
    U->>C: Xác nhận quoteId
    C->>S: submit(quote, actor, failurePoint)
    S->>D: BEGIN + kiểm tra lại biểu phí
    S->>D: INSERT nb_order + flush
    S->>D: INSERT nb_order_detail + flush
    alt Lỗi sau đầu yêu cầu hoặc chi tiết đầu tiên
      S->>D: ROLLBACK
      S-->>C: Exception
      C-->>U: Báo lỗi; giữ phương án/quote
    else Hợp lệ
      S->>D: INSERT người thụ hưởng + audit
      S->>D: COMMIT
      S-->>C: Receipt chờ thẩm định
      C->>C: Xóa giỏ sau khi service proxy đã commit
      C-->>U: Đã nhận yêu cầu; chưa thu phí/phát hành
    end
```

Service có `@Transactional(rollbackFor=Exception.class)`. `saveAndFlush` bảo đảm đã thực hiện SQL trước khi phát sinh lỗi demo; không chỉ tạo object trong RAM. Các bảng MySQL dùng InnoDB, khóa ngoại và UNIQUE quote_id. Giá trị auto-increment có thể có khoảng trống sau rollback, đó không phải bản ghi bị lưu dở.

Giỏ là bean `@SessionScope`. Controller đồng bộ thao tác trên HttpSession để hai request cùng phiên không làm thay đổi giỏ trong lúc gửi; database vẫn có UNIQUE chống ghi lặp. Không xóa giỏ trong phương thức giao dịch vì commit có thể thất bại sau khi phương thức trả về. Xóa ở controller chỉ sau khi lời gọi qua proxy hoàn tất.

Thay đổi biểu mẫu tại trình duyệt ẩn bản xác nhận cũ; yêu cầu gửi chỉ chứa quoteId. Dữ liệu nghiệp vụ và phí gửi đi là snapshot đã kiểm tra lưu server. Không nhận số tiền phí, trạng thái, người lập hoặc mã hợp đồng từ client.

Để nâng cấp đa instance cần shared HttpSession hoặc sticky session; bản demo dùng session trong một JVM. `quote_id` unique vẫn bảo vệ ghi trùng ở DB. DDL và seed chỉ phục vụ project seminar; hệ thống thực tế cần migration có version và danh mục/biểu phí được kiểm soát.
