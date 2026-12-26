# BÁO CÁO PHASE 04–06 — API THẬT VÀ POSTGRESQL

> Lịch sử trước quyết định đóng băng D18. Không thực hiện lời khuyên nâng cấp DB trong báo cáo này; xem REPORTS-010 về live145/local151 cột và code tương thích mới.

Ngày 26/12/2026. Tiếp nối REPORTS-008, thực hiện phạm vi chủ dự án đã ủy quyền; không nghiệm thu Phase 07. Đã đọc checklist/quy tắc/roadmap/quyết định/thiết kế/API/deploy và đối chiếu hiện trạng Git trước chỉnh sửa. Giữ thay đổi người dùng, frontend Bootstrap 3/15 trang/tiền tố /maymac/ và lịch sử triển khai.

## 1. Kết luận về mức hoàn thành website

**Chưa hoàn thành website triển khai thật; chưa sẵn sàng Phase 07.** Đã chuyển phần backend từ tình trạng không controller/custom security thành API dùng PostgreSQL thật, có phân quyền và kiểm thử local. Chưa deploy/xác minh runtime Render–Supabase–InfinityFree và browser cross-site. T4 HO_TRO_KCS được chủ dự án yêu cầu hoãn sang phiên sau; bản hiện tại báo lỗi rõ và rollback khi tính kỳ có nhóm này.

Kiến trúc giữ đúng PHP/Bootstrap 3/JS → Spring Boot REST Docker Render → PostgreSQL Supabase. Không PHP nghiệp vụ, MySQL, proxy PHP, JWT/localStorage hoặc mock fallback. Những đánh giá không có API trong REPORTS-008 là đúng tại thời điểm báo cáo cũ; không còn phản ánh mã hiện tại.

## 2. Đã triển khai

- Schema 21 bảng: ghi chú công, dấu nguồn kỳ, audit bằng tài khoản cho Admin không gắn nhân viên. upgrade-api.sql nâng cấp giữ dữ liệu từ schema trước API; seed sáu vai trò/quan hệ con và guard một lần giữ nguyên.
- Auth database-backed, BCrypt, login/current-user/logout. Session server, đổi session ID/token, HttpOnly/Secure/SameSite=None production; CSRF cả login/ghi/logout, CORS exact origin. Tài khoản khóa/đổi quyền bị loại phiên; 401/403 JSON tiếng Việt. Giới hạn 5 lần thử sai/IP-tài khoản/15 phút trong một JVM.
- DTO whitelist/projection, không entity/hash/CCCD/lương ngoài quyền. API tài khoản/nhân viên/đơn vị/phụ cấp/chính sách; mã hàng/công đoạn/sản lượng/KCS; công/khóa/đơn; kỳ/bảng/phiếu lương và workspace dashboard/báo cáo/profile.
- Transaction, khóa advisory/khóa kỳ, If-Match/xmin chống ghi đè cũ, xử lý trùng/trạng thái sai; không tự duyệt, TT đúng chuyền, NV chỉ phiếu của mình đã chốt, KCS đối soát và kiểm lại cùng phiếu, không sửa công/kỳ khóa trái luồng.
- Payroll tái sử dụng lớp trừu tượng và bốn lớp con/Factory/Template/Strategy/State, BigDecimal. Điều kiện đủ đầu vào, đúng 13 mục, tính lại có xác nhận, không trùng phiếu, kiểm dấu nguồn trước chốt, snapshot bất biến và rollback. Sửa T4 tổ trưởng theo đặc tả không nhân hệ số khó; bỏ shortcut T4 hỗ trợ theo chỉ đạo hoãn.
- Frontend dùng client tập trung, CSRF trước login, token/phiên bản trong RAM, lỗi mạng/timeout/401/403, không lưu nghiệp vụ localStorage. Điều chỉnh OT factor, payload đơn và xác nhận tính lại. .env hỗ trợ DB_* và SPRING_DATASOURCE_* cả file/OS, giữ nguyên .env riêng.

## 3. Endpoint hiện có

Base /api/v1: GET health; GET auth/csrf; POST auth/login; GET auth/session; POST auth/logout; GET workspace?page=…; GET/POST {resource}; GET/PUT/DELETE {resource}/{id}; POST payrollPeriods/{id}/calculate và /close. Method ghi chỉ mở theo ma trận và loại tài nguyên; không tạo/sửa payslips trực tiếp. Chi tiết DTO/status/role/version ở SPECIFICATIONS-003.

Resource gồm accounts, employees, departments, salaryHistory, allowances, employeeAllowances, products, operations, productionSlips, shifts, attendance, attendanceLocks, requests, payrollPeriods, policy, payslips. Profile/dashboard/report dùng workspace đã lọc theo phiên, không phải endpoint public trả toàn bộ lương.

## 4. MM IDs và số lượng

| Nhóm | IDs | Số lượng / ý nghĩa |
|---|---|---|
| PASS lịch sử | MM-001–027, MM-029 | 28, nghiệm thu mock trước đây giữ nguyên |
| PASS mới local | MM-031–037, MM-039 | 8, schema/seed/upgrade, thiết kế/hợp đồng, model/auth/module/tra cứu với PostgreSQL thật |
| BLOCKED | MM-028, MM-030, MM-038, MM-041, MM-042 | 5, hosting/DB live hoặc T4 hoãn |
| IN_PROGRESS | MM-040, MM-043, MM-044 | 3, test/tích hợp chưa đủ bốn nhóm và browser/hosted |
| PENDING | MM-045–048 | 4, Phase 07 chưa thực hiện |

**36/48 checkbox PASS**, trong đó 8 mới là local thật; không báo 36 mục đã nghiệm thu production. MM-036 PASS server local không chứng minh cookie cross-site, phần đó nằm MM-043/044. MM-034 chốt/build release 17 nhưng runtime Docker17 còn ở MM-042. MM-030/038 không hoàn tất chỉ vì các nhóm khác tính được.

## 5. Database và kiểm thử thực tế

26 test Java PASS, 0 failure/error/skip với flag PostgreSQL. ApiPostgresTest 7, DatabaseConfigurationTest 5, PayrollNumbersTest 5, PayrollPostgresTest 1 scenario nhiều assert, LoginAttemptsTest 3, TinhLuongTest 5. Bảng/fixture seed thật 21 bảng, 6 tài khoản, 7 nhân viên, 7×13=91 dòng snapshot. Schema/check/seed thực thi ở PostgreSQL17; backend test dùng role NOBYPASSRLS với policy backend_only, không owner.

Nâng cấp schema trước API trên DB mới: seed → upgrade → schema-check/seed-check PASS. Seed/upgrade lần hai bị chặn, rollback rồi seed-check vẫn PASS. Không drop/reset database sẵn có, không áp DDL/seed trên Supabase live. Logs riêng trong logs/, không secret; test report đầy đủ TESTING-002.

Phân quyền kiểm trực tiếp API và 90 tổ hợp workspace, không dựa vào ẩn nút. Có SELECT xác nhận CRUD và bảng con. Payroll scenario tháng 12 DB riêng: ba nhóm, 5 phiếu/65 khoản; đồng thời tính chỉ một 200/một 409, chốt một 204/một 409; thay nguồn chặn chốt; HO T4 gây rollback giữ nháp, trigger chặn đổi snapshot. Oracle độc lập fixture tháng 11: VP net 524500, may khoán 633000, tổ trưởng 489400 trong unit case; scenario API không OT net tương ứng VP487000/TT489000/may555000. Chưa có oracle/net đủ bốn nhóm do T4 hoãn.

HTTP local qua api.js thật đạt sáu vai trò, session/CSRF đổi sau login, CORS, logout→401, quyền cá nhân. 15 trang trả 200 dưới /maymac/, 30 inline JS parse hợp lệ; PHP lint 21 tệp và frontend client/base-path tests đạt. Không gọi đây là browser E2E: chưa thực thi DOM/responsive/cookie bên thứ ba. Server API/PHP thử nghiệm đã dừng sau test; container DB của chủ dự án giữ nguyên.

## 6. Local so với hosting và URL

| Môi trường | Kết quả |
|---|---|
| Local API http://127.0.0.1:8081/api/v1/health | Đã thực sự 200 status UP; chỉ server tạm trong phiên |
| Local frontend http://127.0.0.1:8080/maymac/ | HTTP/client integration đạt, giữ prefix 15 trang; browser DOM chưa kiểm |
| https://maymac.onrender.com | URL chủ dự án cung cấp; chưa xác minh endpoint/version/health, chưa deploy bản này |
| https://kquoc-project.free.je/maymac/ | Chủ dự án đã upload theo xác nhận; chưa kiểm chứng bản mới và kết nối Java |
| Supabase live | Chỉ thử SELECT theo .env, lỗi SQLSTATE08001/SocketException. Host trong URL ưu tiên phân giải IPv4; DB_HOST cũ không phân giải. Chưa xác minh target, quyền/mật khẩu/TLS/RLS; không ghi dữ liệu |

Công cụ browser không có native pipe/browser host, nên không kiểm thử được cookie production giữa hai site. Truy cập web từ công cụ lỗi mạng; không suy luận website lỗi chỉ từ hạn chế công cụ. API_BASE_URL production vẫn trống, không điền URL chưa được kiểm chứng. Docker pipe bị từ chối với danh tính công cụ; chưa build/run image Java17. Java local27/compiler release17 không thay kiểm chứng runtime17.

## 7. Tệp thay đổi và bàn giao

| Nhóm | Tệp/thư mục chính |
|---|---|
| API/security | src/main/java/com/maymac/payroll/api/, security/; service/BusinessDataService.java, ResourceCatalog.java, WorkflowLock.java, PayrollWorkflow.java |
| Domain/payroll | NhanVien, CongNhanHoTroKCS, ToTruongChuyen, PhieuSanLuong, ChoKCSKiemTraState, PayrollService |
| Cấu hình/build | application.properties, application-local.properties, META-INF/spring.factories, pom.xml, Dockerfile, .dockerignore, .env.example; scripts/CheckDatabase.java và VerifyPostgres.java |
| PostgreSQL | supabase/schema.sql, seed.sql, upgrade-api.sql, tests/schema-check.sql, tests/seed-check.sql |
| Frontend/tests | api.js/main.js, attendance.php/payroll.php/requests.php, Java API/payroll/config/rate tests, tests/frontend-api.test.cjs và frontend-http.test.cjs |
| Tài liệu | README; PLANING-001–004; DESIGNS-002/003; SPECIFICATIONS-001/003; GUIDES-001/003/004/005; TESTING-002; liên kết cập nhật trong REPORTS-008 |

Tệp frontend/frontend.zip đã bị người dùng xóa từ trước; giữ nguyên thay đổi đó. Không thay .env riêng, không khôi phục/ghi đè công việc người dùng. .env/logs/target được ignore. Git nhánh main, commit hiện có d214d39 (build fix trước đó); thay đổi API phiên này chưa commit/push do .git chỉ đọc với công cụ. Quyền push của chủ dự án đã được ghi nhận, không cần phê duyệt lại; hướng dẫn thao tác Git ở GUIDES-003 khi chạy trong terminal có quyền. Không force push.

## 8. Việc tiếp theo, quyết định và Phase 07

1. Trong terminal có quyền, review diff/secrets, commit/push, build Docker Java17 và deploy Render đúng bản; đọc log và health với JDBC/TLS thật.
2. Xác minh Supabase Connect/role/RLS, backup và chỉ nâng cấp thủ công nếu đúng schema cũ; không reset DB để deploy.
3. Sau khi endpoint thực sự hoạt động, điền API_BASE_URL, cập nhật file frontend cần thiết dưới htdocs/maymac/, kiểm thử 6 vai trò qua browser và cookie bên thứ ba. Nếu bị chặn, báo bằng chứng để chủ dự án chọn thay đổi domain/xác thực nhỏ nhất, không tự tắt bảo vệ.
4. Phiên sau chốt T4 HO_TRO_KCS, cách gán chuyền/định mức; thêm oracle và scenario đủ bốn nhóm. Phụ cấp đổi giữa kỳ cần quy tắc phân bổ nếu dùng; hiện bị chặn an toàn thay vì tính đoán.
5. Danh sách chưa phân trang server, giới hạn login/khóa ghi phù hợp quy mô đồ án nhỏ; cần kiểm tra tải/proxy/giới hạn tập trung trước vận hành lớn. Chưa xác minh tuân thủ pháp luật lương/thuế/BH.

Chưa làm Phase 07 cuối; chủ dự án cần xem kết quả sau khi các blocker trên được giải quyết. Hướng dẫn triển khai/backup/kiểm chứng cụ thể ở GUIDES-001, GUIDES-003 và GUIDES-005.
