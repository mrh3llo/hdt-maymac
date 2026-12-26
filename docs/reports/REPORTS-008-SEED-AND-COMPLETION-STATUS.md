# BÁO CÁO SEED KIỂM THỬ VÀ TIẾN ĐỘ WEBSITE

> Báo cáo lịch sử tại thời điểm cập nhật seed. Phát hiện chưa có API trong báo cáo này đã được xử lý tiếp ở REPORTS-009; bằng chứng thực thi PostgreSQL/API mới xem TESTING-002. Không dùng số test cũ để nghiệm thu bản mới.

Ngày 25/12/2026. Đối chiếu checklist, README, báo cáo Phase 00–03/REPORTS-005–007, đặc tả API, ma trận trang–vai trò và mã nguồn hiện có.

**Kết luận: website chưa hoàn thành để vận hành/kiểm thử xuyên suốt bằng dữ liệu thật.** Giao diện đã có, nhưng đăng nhập và thao tác còn phụ thuộc Java API chưa triển khai đủ. Nạp seed không thay thế phần backend này.

## 1. Công việc hoàn thành trong phiên

- supabase/seed.sql được thay bằng bộ dữ liệu kiểm thử cho cả 21 bảng: đúng một tài khoản mỗi vai trò ADMIN, HR, KE_TOAN, TO_TRUONG, KCS, NHAN_VIEN.
- Có 7 hồ sơ đủ 4 nhóm nhân viên; 2 chuyền, tổ hỗ trợ, văn phòng; 3 phụ cấp/21 phân bổ; 2 lịch sử; 2 mã hàng/3 công đoạn.
- Có 294 bản ghi công, 7 phiếu sản lượng đủ bốn trạng thái KCS và 9 đơn từ.
- Hai kỳ 11/2026 đã chốt và 12/2026 mở. Có 7 phiếu lương tháng 11 với 91 dòng, tổng D11 đúng theo fixture. Tháng 12 chưa có phiếu để thử quy trình tính/chốt.
- Mật khẩu kiểm thử chung được BCrypt cost 12 với salt riêng. Không đưa mật khẩu/hash vào frontend, không mở quyền anon/authenticated, không tạo Supabase Auth user.
- Seed chỉ chạy một lần trên DB kiểm thử trống; kiểm tra cả 21 bảng và giữ khóa trong transaction trước khi ghi. Gặp dữ liệu hiện có sẽ rollback, không xóa/upsert dữ liệu.
- Thêm supabase/tests/seed-check.sql và GUIDES-005; cập nhật README, hướng dẫn deploy và ghi chú checklist. Không sửa API, schema hay file frontend/frontend.zip của người dùng.

## 2. Kiểm tra đã thực hiện

- PostgreSQL parser pglast: seed.sql và seed-check.sql qua cả parse_sql và parse_plpgsql.
- Assert trên AST dữ liệu: đủ 21 bảng đích; 6 vai trò; 7 nhân viên đúng bảng con; FK dữ liệu tĩnh; ngân sách công đoạn; đối soát KCS/phạm vi chuyền; 9 đơn không tự duyệt; đủ 16 khóa MaCauHinh; 7 fixture x 13 khoản; không có DELETE/TRUNCATE/DROP.
- Kiểm tra lịch sinh công: 42 ngày không phải Chủ nhật x 7 người = 294 bản ghi.
- Đã soạn SQL kiểm tra BCrypt, salt riêng, counts, nhóm nhân viên, 13 mã/D11, trạng thái kỳ và quyền Data API để chạy sau khi nạp.
- **Chưa chạy seed/check trên PostgreSQL hoặc Supabase thật.** Không có PostgreSQL local sẵn và Docker daemon không hoạt động. Các assert SQL/bcrypt/trigger còn cần xác minh bằng SQL Editor; không coi parse là kiểm thử DB.
- Không chạy lại Java vì không đổi Java trong phiên này. Biên bản Surefire gần nhất có 9/9 test đạt (4 cấu hình, 5 payroll), không phải kiểm thử API/DB/E2E.
- Không truy cập được tài liệu Supabase trực tuyến trong phiên này; không xác minh thay đổi dashboard.

## 3. Tiến độ theo checklist

28/48 đầu việc đang đánh dấu [x], tương đương 58,3% số đầu việc. Đây là số checkbox, không phải tỷ lệ website thật đã hoàn thành; nhiều mục [x] được nghiệm thu trên bản mock ngày 09/12/2026.

| Giai đoạn | Bằng chứng hiện có | Phần chưa hoàn thành |
|---|---|---|
| Phase 00–02 | Tài liệu, 15 trang nghiệp vụ, bộ giao diện và luồng mock cũ | Các kết quả mock không chứng minh API thật hoạt động |
| Phase 03 | Chủ dự án xác nhận đã upload frontend /maymac/ | Chưa có smoke test bản API qua HTTPS; MM-028 vẫn IN_PROGRESS |
| Phase 04 | Schema PostgreSQL 21 bảng, seed và SQL kiểm tra đã soạn | Chạy DB thật, kiểm tra constraints/RLS, đồng bộ đầy đủ thiết kế/UML và backup/restore; MM-032 chưa đủ điều kiện đánh dấu x |
| Phase 05 | Entity, repository, service/OOP và unit test | Chưa có controller auth/CRUD, xác thực BCrypt, phiên/CSRF, phân quyền theo bản ghi và đầy đủ kiểm tra nghiệp vụ |
| Phase 06 | Dockerfile và cấu hình DB_*; đã sửa hai lỗi build từ log | API_BASE_URL vẫn trống; chưa xác minh Render runtime, JDBC, CORS/session và E2E cả ba tầng |
| Phase 07 | Có hướng dẫn/báo cáo từng phần | Chưa đủ tài liệu nghiệm thu, kiểm thử bảo mật/nghiệp vụ, demo tích hợp và bàn giao cuối |

Bằng chứng mã nguồn: không có @Controller/@RestController hoặc SecurityFilterChain/PasswordEncoder tùy chỉnh; frontend/config/config.js vẫn để API_BASE_URL rỗng. SPECIFICATIONS-003 mô tả endpoint cần có, không phải endpoint đã triển khai.

PayrollService hiện có tính/chống sửa phiếu chốt, nhưng chưa đủ toàn bộ luồng khóa công/đơn chờ/phân quyền/giao dịch tích hợp trong checklist. Không báo Payroll Engine hay hệ thống production đã nghiệm thu.

## 4. Các bước tiếp theo để hoàn thành website

1. Hoàn thiện API auth/session/logout, tra tài khoản DB và BCrypt; xác thực 6 vai trò, phạm vi nhân viên/chuyền, CSRF và xử lý lỗi.
2. Hoàn thiện endpoint CRUD/workspace và các thao tác KCS/công/đơn/tính–chốt lương theo SPECIFICATIONS-003; kiểm tra điều kiện trên server trong transaction.
3. Xác minh Supabase schema/seed/DB role, deploy bản Java mới trên Render, điền URL API và cấu hình CORS/session đúng origin. Giữ frontend trong htdocs/maymac/.
4. Chạy GUIDES-005 trên sáu tài khoản; kiểm tra trực tiếp API và DB, chống xem lương người khác, chốt kỳ bất biến, rollback khi lỗi.
5. Hoàn thiện UML, đặc tả triển khai thực tế và nghiệm thu checklist bằng bằng chứng mới.

Tài khoản và cách nạp: docs/guides/GUIDES-005-SEED-TEST-DATA.md. Trước khi có API xác thực, các tài khoản trong tai_khoan chưa tự đăng nhập được website và không thay thế user mặc định Spring Security.
