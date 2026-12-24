# MAYMAC — QUY TẮC PHÁT TRIỂN DỰ ÁN

> Cập nhật được chủ dự án chốt ngày 24/12/2026: frontend đã upload tại https://kquoc-project.free.je/maymac/; API dùng Render/Docker, CSDL dùng Supabase/PostgreSQL, thay thế định hướng MySQL/InfinityFree cũ. Công thức theo SPECIFICATIONS-001, tổng D11 (T1–T5, T6–T9, K1–K4) và ma trận quyền được chấp thuận cho đồ án. Trạng thái hiện tại xem README và REPORTS-005; nội dung cũ bên dưới được giữ để truy vết, không dùng nhãn mock hoặc MySQL làm cấu hình triển khai mới.


Phiên bản 1.0 — 09/12/2026. Áp dụng cùng `PLANING-002-DEVELOPMENT-CHECKLIST.md`. Phạm vi được thống nhất: website PHP thuần, Bootstrap 3 + CSS tự thiết kế, tiếng Việt, 6 vai trò, chấm công thủ công; Java RESTful API và MySQL triển khai sau. Những chi tiết kỹ thuật đánh dấu đề xuất hoặc chưa chốt không phải quyết định cuối cùng.

## 1. Quy tắc làm việc của agent

1. Đọc bốn tài liệu gốc, checklist, quy tắc và báo cáo gần nhất trước khi làm việc; kiểm tra hiện trạng Git, không ghi đè thay đổi của người dùng.
2. Chỉ triển khai các công việc thuộc phase được giao. Đợt đầu giới hạn Phase 00–03; dừng sau nghiệm thu website. Không tự thay hosting, công nghệ, công thức, phạm vi hoặc phát sinh chi phí.
3. Khi phát hiện mâu thuẫn giữa các đặc tả, ghi vấn đề, nguồn và đề xuất; hỏi chủ dự án nếu ảnh hưởng nghiệp vụ, quyền hoặc dữ liệu. Không sửa nguồn âm thầm. Quyết định mới đã duyệt được cập nhật vào đặc tả và checklist.
4. Ưu tiên đơn giản, rõ ràng, có thể trình diễn và giải thích cho môn OOP. Không microservices, Redis, message broker, SPA framework, Laravel, Thymeleaf, Bootstrap 5 hay thiết bị chấm công thật nếu chưa được yêu cầu.
5. Không báo hoàn thành khi chưa có bằng chứng kiểm thử. Không giả mạo log, kết quả, URL, quyền truy cập hoặc trạng thái deploy. Khi bị chặn ghi BLOCKED, nguyên nhân, phương án và phần có thể tiếp tục.

## 2. Cấu trúc thư mục

```text
MayMac/
├── frontend/
│   ├── assets/
│   │   ├── css/
│   │   ├── js/          # api.js, main.js
│   │   ├── images/
│   │   └── vendor/      # bootstrap, jquery; chartjs nếu cần
│   ├── includes/        # header, navbar, sidebar, footer
│   ├── pages/           # trang nhóm theo nghiệp vụ
│   ├── mock/            # JSON dữ liệu giả lập
│   ├── config/          # config.js (không có bí mật)
│   ├── index.php
│   ├── login.php
│   └── .htaccess
├── backend/             # chỉ khởi tạo khi được giao
│   ├── src/             # main/java/com/maymac, resources, test
│   ├── pom.xml          # nếu chốt Maven
│   └── Dockerfile       # nếu cần deploy Render
├── database/
│   ├── schema.sql
│   ├── seed.sql
│   └── migrations/
├── docs/
│   ├── designs/
│   ├── specifications/
│   ├── planing/
│   ├── bugs/
│   ├── reports/
│   ├── guides/
│   ├── testing/
│   └── assets/
├── logs/
├── .gitignore
└── README.md
```

Chỉ tạo thư mục/tệp khi cần; không tạo tệp placeholder hàng loạt. README ở gốc là ngoại lệ cho quy tắc tài liệu. Backend khi được duyệt có thể chia gói `controller`, `model`, `dto`, `service`, `repository`, `security`, `patterns`, `config`, `exception` theo nhu cầu; không ép mỗi chức năng thành một lớp/gói riêng.

## 3. Quản lý tài liệu

Mọi tài liệu dự án ngoài README lưu trong `docs/`. Tên Markdown: `<THƯ MỤC CHA>-<MÃ SỐ>-<TÊN TỆP TIN>.md`, tiền tố và tên bằng tiếng Anh in hoa không dấu, gạch ngang; mã 001, 002… tăng độc lập theo từng thư mục, không tái sử dụng. Giữ cách viết `planing` đúng theo yêu cầu. Nội dung tiếng Việt. Không đặt tên mã nguồn/test theo số phase mà theo trách nhiệm thực tế. Ảnh/sơ đồ nguồn có thể đặt tên mô tả trong `docs/assets/`.

| Tài liệu gốc | Đường dẫn đích dự kiến |
|---|---|
| Thiết kế sơ đồ Use-case.md | docs/designs/DESIGNS-001-USE-CASE.md |
| Thiết kế CSDL.md | docs/designs/DESIGNS-002-DATABASE.md |
| Đặc tả Công thức Tính lương.md | docs/specifications/SPECIFICATIONS-001-PAYROLL-FORMULA.md |
| Roadmap Triển khai.md | docs/planing/PLANING-001-ROADMAP.md |
| Checklist | docs/planing/PLANING-002-DEVELOPMENT-CHECKLIST.md |
| Quy tắc | docs/planing/PLANING-003-PROJECT-RULES.md |

Nếu repository đã dùng mã, kiểm tra trước để tránh trùng và cập nhật liên kết; không đổi mã đã cấp vô cớ. Tài liệu API dự kiến `SPECIFICATIONS-002-API.md`, Class Diagram `DESIGNS-003-CLASS-DIAGRAM.md`. Ví dụ lỗi `BUGS-001-LOGIN-ERROR.md`; sau khi sửa và retest đạt, thêm `-FIXED` vào cuối tên, giữ ID và lịch sử. Báo cáo có mục tiêu, thay đổi, minh chứng, test, lỗi, trạng thái và việc tiếp theo; không sao chép log dài thay cho phân tích.

## 4. Công nghệ và phân tách trách nhiệm

- PHP chỉ render trang, include layout/thành phần; không SQL, không API PHP, không proxy backend, không xác thực thật hoặc tính lương trong PHP.
- JavaScript xử lý UI, kiểm tra định dạng nhập, giao tiếp API qua `api.js`. Chỉ giả lập thao tác/đọc fixture trong MOCK; không triển khai công thức tiền lương hoặc bảo mật thực sự phía client.
- Java RESTful API là nơi xác thực, kiểm tra quyền, validation, nghiệp vụ và truy cập MySQL. Không để trình duyệt truy cập trực tiếp DB. Framework đề xuất Spring Boot + Maven, phiên bản chốt sau.
- Website InfinityFree, backend Render, MySQL và phpMyAdmin InfinityFree là định hướng ban đầu; chưa chốt đường kết nối. Tài liệu InfinityFree: https://forum.infinityfree.com/t/connecting-to-mysql-from-an-external-application/49339 . Gói miễn phí không hỗ trợ remote MySQL; không dùng PHP làm cầu nối trái yêu cầu. Chỉ quyết định phương án thay thế khi chủ dự án đồng ý.

## 5. Giao diện và mock

Bootstrap 3 (đề xuất 3.4.1) + CSS tự thiết kế, không AdminLTE hoặc framework UI khác. Toàn bộ nhãn, lỗi, menu, tiêu đề tiếng Việt. Đề xuất màu chủ đạo navy/xanh dương, nền sáng trung tính, bảng rõ ràng, sidebar trái, topbar và nội dung; không cần animation cầu kỳ. Thống nhất nút, spacing, trạng thái, form, bảng, modal. Tiền VNĐ, ngày hiển thị dd/MM/yyyy, dữ liệu API dùng ngày ISO. Responsive, label rõ, thao tác bằng bàn phím, độ tương phản đủ. Dùng lại thành phần, không copy layout giữa trang. Kiểm tra đường dẫn asset khi deploy htdocs.

Mock JSON theo hợp đồng dữ liệu được ghi nhận; ID, khóa liên kết, Enum nhất quán. Một API client duy nhất, config chọn MOCK hoặc API. Cho phép reset dữ liệu giả lập; mọi màn hình demo có thông báo rõ. Không dùng dữ liệu hoặc mật khẩu thật, không lưu token thật trong localStorage; mock login chỉ mô phỏng vai trò. API mode lỗi phải báo lỗi, không âm thầm hiện mock. Các nút tính lương chỉ lấy fixture kết quả cố định, không tính lại ở frontend. In qua trình duyệt là phạm vi ưu tiên; PDF/Excel nâng cao chưa chốt.

## 6. Phân quyền — ma trận nghiệp vụ đề xuất

Một tài khoản một vai trò (đề xuất đơn giản hóa); vai trò không đồng nghĩa với nhóm tính lương. Tên quyền nghiệp vụ dùng ADMIN, HR, KE_TOAN, TO_TRUONG, KCS, NHAN_VIEN; backend có thể ánh xạ ROLE_ tương ứng, không dùng ADMIN_HR lẫn với ADMIN. Phải cập nhật ERD và Use-case khi chốt. Ma trận này là đề xuất để thiết kế mock, quyền chi tiết được xác nhận trước API.

| Vai trò | Quyền chính | Giới hạn |
|---|---|---|
| ADMIN | Quản trị tài khoản, phân quyền, toàn bộ module | Không bỏ qua ràng buộc khóa/chốt, kiểm định, nhật ký hoặc truy cập dữ liệu ngoài nhiệm vụ quản trị |
| HR | Tổ chức, hồ sơ, phụ cấp, công thủ công, khóa bảng công, xử lý đơn theo phạm vi | Quản lý tài khoản nhân viên thông thường nếu được cấp; không cấp Admin, không chốt lương |
| KE_TOAN | Mã hàng/đơn giá, tham số, kỳ lương, tính/rà soát/chốt, báo cáo và phiếu lương | Chỉ đọc dữ liệu nhân sự/công/sản lượng cần cho lương; không tự sửa công hoặc nghiệm thu KCS |
| TO_TRUONG | Nhập sản lượng, gửi KCS, nhập công và duyệt đơn trong chuyền được giao | Không quản lý chuyền khác, không tự duyệt đơn, không chốt lương hoặc xem lương người khác |
| KCS | Kiểm định phiếu được giao, trả sửa/xác nhận, xem dữ liệu cần thiết | Không sửa số lượng nhập gốc, không tự tạo phiếu thay tổ trưởng, không xem lương người khác |
| NHAN_VIEN | Hồ sơ cá nhân, công, sản lượng nếu phù hợp, gửi/xem đơn, phiếu lương đã chốt của mình | Không xem hoặc chỉnh dữ liệu người khác, không tự nhập công |

Mọi vai trò có hồ sơ nhân viên được xem thông tin và phiếu lương cá nhân. Dashboard chỉ hiển thị dữ liệu thuộc quyền. HR có thể đọc thông tin lương cơ bản phục vụ hồ sơ, không mặc định được xem toàn bộ phiếu lương chi tiết. Mặc định từ chối quyền chưa định nghĩa. Menu ẩn không thay thế kiểm tra quyền tại Java; kiểm tra cả ID đối tượng và phạm vi chuyền. Chưa chốt tài khoản Admin có bắt buộc gắn nhân viên; không tự đổi khóa ngoại trước duyệt.

## 7. Nghiệp vụ và OOP

Giữ 4 nhóm: MAY_KHOAN, HO_TRO_KCS, TO_TRUONG, VAN_PHONG. Lớp `NhanVien` trừu tượng và các lớp con `CongNhanMayKhoan`, `CongNhanHoTroKCS`, `ToTruongChuyen`, `NhanVienVanPhongKT` (tên Java đề xuất chuẩn hóa). Ánh xạ bảng cha–con 1:1 theo đặc tả. Tên lớp nghiệp vụ tiếng Việt không dấu và lớp kỹ thuật tiếng Anh là đề xuất; package/file kỹ thuật nhất quán. Không chọn công thức bằng chuỗi if/else dài theo loại nhân viên trong PayrollService; Factory có thể phân loại để tạo đúng đối tượng.

Template Method điều phối 13 khoản, hook mặc định 0; Strategy cho chính sách/thuế/thưởng đã duyệt; State kiểm soát phiếu KCS; Factory tạo đúng đối tượng; Observer cho cảnh báo nếu cần. Không tạo pattern chỉ để có tên. Controller mỏng, DTO tách entity, service quản lý transaction, repository truy xuất dữ liệu.

Quy tắc cốt lõi:
- Phiếu KCS: số lượng không âm; đạt + sửa + hỏng = số lượng nhập khi kiểm định; còn hàng sửa thì trả lại; chỉ DA_XAC_NHAN mới được tính lương sản phẩm. Không đếm lặp sản lượng khi kiểm lần hai.
- Chấm công nhập thủ công theo nhân viên/ngày/ca, chống trùng; số công và giờ OT hợp lệ, không tự check-in/out. Tách công thực tế và công hưởng lương khi cần. OT/đơn từ phải duyệt theo quy tắc. Khóa công trước tính lương; không sửa dữ liệu đã khóa trái quy trình.
- Phiếu lương đúng 13 khoản (T1–T9, K1–K4), có mã ổn định, mục không áp dụng bằng 0. Tổng hợp nhất quán với công thức đã duyệt; tiền dùng BigDecimal/DECIMAL, quy tắc làm tròn thống nhất. Mỗi NV/kỳ chỉ một phiếu, bản nháp có thể tính lại có xác nhận, kỳ đã chốt và snapshot không bị sửa trực tiếp. Lưu tổng và chi tiết trong transaction, tránh tính trùng và lưu dở.
- Công thức trong tài liệu nguồn còn mâu thuẫn/thiếu; không mặc định chính sách năm 2026 đã đúng pháp luật. Xác minh thuế, bảo hiểm, thai sản, OT và căn cứ khấu trừ theo kỳ; không tự động phạt tiền đi trễ hay khấu trừ hàng hỏng. Trong mock dùng kết quả minh họa và nhãn giả định; Phase 05 chỉ cài công thức đã được duyệt, các mục khác ghi BLOCKED.

## 8. Cơ sở dữ liệu, API và bảo mật (khi được giao)

MySQL UTF-8 (`utf8mb4`), SQL tương thích môi trường đã kiểm tra. Giữ tên bảng/cột tiếng Việt không dấu snake_case theo đặc tả. Có PK/FK, UNIQUE, ràng buộc và index cần thiết; không xóa vật lý hồ sơ đang có lịch sử nghiệp vụ. Mỗi thay đổi schema cập nhật migration và schema.sql tổng hợp; cài mới dùng schema + seed, không chạy lại migrations đã gộp. Sao lưu trước thay đổi DB đang có dữ liệu. Seed chỉ chứa dữ liệu giả lập. Không dùng ORM tự động sửa schema production. Dùng truy vấn tham số hóa/JPA.

RESTful API đề xuất `/api/v1`, JSON, HTTP method/status phù hợp; thống nhất DTO, lỗi và phân trang nếu cần. Không trả hash, secret hoặc thuộc tính nhạy cảm không cần thiết. Hash mật khẩu BCrypt/Argon2 theo cấu hình đã duyệt; xác thực/ủy quyền server, HTTPS, CORS giới hạn đúng origin; chống XSS/CSRF theo cơ chế xác thực, validation backend, không lộ stacktrace. Không dùng `SELECT *`/entity trực tiếp để lộ trường riêng tư. Secret chỉ ở môi trường backend, không ghi vào config.js, mock, log, Git hoặc htdocs. Không tự upload dữ liệu thật lên hosting.

## 9. Kiểm thử và quản lý mã nguồn

Kiểm tra syntax PHP/JS và chức năng trong trình duyệt ở Phase 01–03; Java dùng JUnit và integration test khi được giao. Mỗi lỗi có bước tái hiện, mong đợi/thực tế, nguyên nhân, sửa và retest; chỉ đánh dấu FIXED nếu retest đạt. Test nghiệp vụ gồm 4 nhóm lương, 6 vai trò, truy cập trái quyền, KCS sai tổng, dữ liệu trùng, chốt kỳ, rollback và trường hợp biên theo checklist. Không bỏ test để báo build đạt. Ghi rõ kiểm thử local, mock hay production.

Git: commit theo nội dung có ý nghĩa, không chứa secret hoặc dữ liệu thật; không xóa thay đổi người dùng, không force push hoặc deploy nếu chưa được cho phép. Log lưu `logs/` và ignore khỏi Git; ignore `.env`, build output (`target/`), cache, file tạm và cấu hình IDE cá nhân. Không thêm framework/tool mới nếu không giải quyết nhu cầu cụ thể. Khi upload frontend, chỉ đưa nội dung frontend cần phục vụ website; kiểm tra `.htaccess`, quyền truy cập và HTTPS. Không upload `.git`, tài liệu riêng, SQL, log hay backend vào htdocs.

## 10. Điểm kiểm soát

- Sau Phase 03: trình diễn website mock, báo cáo và chờ chủ dự án chấp thuận chuyển tiếp.
- Trước Phase 04–05: chốt đặc tả đã điều chỉnh, quyền, công thức và mô hình dữ liệu.
- Trước deploy tích hợp: giải quyết D01 trong checklist, xác minh kết nối thật; không tuyên bố hoàn thành nếu MySQL không truy cập được từ Render.
- Cuối mỗi phase: cập nhật README khi cần, checklist, báo cáo, lỗi và hướng dẫn tương ứng. Không tự đặt deadline khi chưa có thời hạn nộp.
