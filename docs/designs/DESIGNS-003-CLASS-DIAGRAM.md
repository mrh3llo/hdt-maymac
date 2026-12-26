# SƠ ĐỒ LỚP VÀ LUỒNG API THỰC TẾ

Cập nhật 26/12/2026, phục vụ Phase 04–06; chưa phải nghiệm thu UML Phase 07. Tái sử dụng các lớp domain hiện có, không chuyển nghiệp vụ sang PHP.

~~~mermaid
classDiagram
    class NhanVien {
        <<abstract>>
        +tinhT1(context) BigDecimal
        +tinhT4(context) BigDecimal
        +tinhT9(context) BigDecimal
    }
    NhanVien <|-- CongNhanMayKhoan
    NhanVien <|-- CongNhanHoTroKCS
    NhanVien <|-- ToTruongChuyen
    NhanVien <|-- NhanVienVanPhongKT
    NhanVienFactory --> NhanVien : taoMoi
    BangLuongTemplate --> NhanVien : da_hinh_13_khoan
    BangLuongTemplate --> ITaxStrategy
    BangLuongTemplate --> IThuongNangSuatStrategy
    PayrollService --> BangLuongTemplate
    PayrollService --> PhieuLuongRepository
    PayrollWorkflow --> PayrollService
    PayrollWorkflow --> WorkflowLock
    PayrollWorkflow --> BusinessDataService
    ResourceController --> PayrollWorkflow
    ResourceController --> BusinessDataService
    BusinessDataService --> NhanVienFactory
    BusinessDataService --> AccountAccess
    BusinessDataService --> SchemaCompatibility
    PayrollWorkflow --> SchemaCompatibility
    ResourceController --> SchemaCompatibility
    BusinessDataService --> ResourceCatalog
    BusinessDataService --> WorkflowLock
    BusinessDataService --> PhieuSanLuong
    PhieuSanLuong --> IPhieuSanLuongState
    IPhieuSanLuongState <|.. MoiNhapState
    IPhieuSanLuongState <|.. ChoKCSKiemTraState
    IPhieuSanLuongState <|.. TraLaiSuaHangState
    IPhieuSanLuongState <|.. DaXacNhanState
    AuthController --> AccountAccess
    AuthController --> LoginAttempts
    SecurityConfig --> AccountAccess
~~~

Controller nhận JSON/DTO whitelist; service chịu transaction/validation/quyền, JPA dùng domain đa hình và JDBC dùng projection không lộ hash. AccountAccess đọc lại trạng thái/vai trò tài khoản từ DB. WorkflowLock dùng advisory lock chung cho dữ liệu đồ án nhỏ. Không expose entity domain trực tiếp. Observer cảnh báo sẵn có không thay điều kiện KCS hoặc phân quyền.

## Login và phiên

~~~mermaid
sequenceDiagram
    participant F as Frontend PHP JS
    participant A as Java API
    participant D as PostgreSQL
    F->>A: GET auth/csrf, credentials include
    A-->>F: cookie phiên và token
    F->>A: POST login, CSRF, username/password
    A->>D: Đọc tài khoản đang hoạt động
    A->>A: Giới hạn thử sai, BCrypt, đổi session ID
    A-->>F: Identity và token mới
    F->>A: GET workspace với cookie
    A->>D: Đọc theo vai trò/phạm vi, bỏ trường nhạy cảm
    A-->>F: DTO
    F->>A: POST logout với CSRF
    A->>A: Hủy phiên
    A-->>F: 204
~~~

## Tính/chốt và rollback

~~~mermaid
flowchart TD
    A[KT hoặc ADMIN yêu cầu tính] --> B[Transaction và khóa kỳ]
    B --> C{Công khóa, đơn xử lý, sản lượng nghiệm thu, chính sách đủ?}
    C -- Không --> X[409 và rollback]
    C -- Có --> D{Nhóm HO_TRO_KCS có trong kỳ?}
    D -- Có --> X
    D -- Không --> E[Factory và đa hình, Template 13 khoản BigDecimal]
    E --> F[Ghi nháp, 13 dòng, dấu nguồn]
    F --> G[Người dùng rà soát và yêu cầu chốt]
    G --> H{Nguồn còn đúng và đủ phiếu?}
    H -- Không --> X
    H -- Có --> I[Chốt phiếu và khóa kỳ cùng giao dịch]
    I --> J[Trigger giữ snapshot, cá nhân chỉ xem phiếu của mình]
~~~

T4 HO_TRO_KCS hoãn theo chủ dự án, không tự tính 0 hoặc shortcut. Nếu lỗi xảy ra giữa kỳ, toàn giao dịch rollback và nháp cũ giữ nguyên. Tính lại cần confirm=true; không tự xóa dữ liệu deploy để làm test đạt. In trình duyệt được giữ; xuất PDF/Excel nâng cao chưa thuộc phạm vi đã giao.

D18/D19: SchemaCompatibility chỉ đọc metadata; trên live thiếu nguon_du_lieu thì tính/chốt dừng409 trước khi ghi. Các trường tùy chọn không có được phản ánh qua capability, actor NV giữ FK/CHECK cũ. Không DDL, không tự đổi role hoặc bỏ kiểm tra snapshot. Báo cáo luồng này ở REPORTS-010.
