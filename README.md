# MayMac — Quản lý nhân sự và tiền lương

> Build Render vẫn 429 sau 4 lần retry; đã kiểm chứng POM mirror HTTP 200/hash trùng cache và hoàn thiện cấu hình mirror central. Chưa xác minh build/runtime Render. Xem [REPORTS-012](docs/reports/REPORTS-012-MAVEN-CENTRAL-MIRROR.md) và GUIDES-004. CSDL đóng băng giữ nguyên.

> **D18 — Đóng băng CSDL:** SQL hiện có là tham chiếu nguyên trạng; không upgrade/reset/seed/migration/grant lên live. Kiểm tra chỉ đọc và hash baseline ở [REPORTS-010](docs/reports/REPORTS-010-DATABASE-FREEZE-HOSTED-INTEGRATION.md). Thông báo đăng nhập trong ảnh do API_BASE_URL trống, chưa gửi yêu cầu xác thực; chỉ cấu hình sau khi API thật được xác minh.

Cập nhật 26/12/2026. **Website chưa hoàn thành triển khai thật và chưa sẵn sàng nghiệm thu Phase 07.** Đã có API Java dùng PostgreSQL, xác thực/phân quyền server và kiểm thử tích hợp local. T4 Hỗ trợ/KCS hoãn theo chủ dự án; Supabase đã đọc catalog, nhưng Render/InfinityFree/cookie cross-site chưa kiểm chứng. Live thiếu dấu nguồn nháp nên hiện khóa toàn bộ tính/chốt, không chỉ nhóm hỗ trợ.

Kiến trúc đã chốt: frontend PHP/Bootstrap 3/JavaScript tại InfinityFree htdocs/maymac/; Java 17/Spring Boot 3.3.5/Maven đóng gói Docker tại Render; PostgreSQL tại Supabase. Giữ sáu vai trò, chấm công thủ công, bốn lớp nhân viên và 13 khoản lương. PHP không xử lý nghiệp vụ hoặc truy cập DB.

## Kết quả hiện tại

- 31 test Java PASS, 0 lỗi, 0 skip với flag PostgreSQL: hai cấu trúc 151/145 cột ở DB cô lập; code tương thích live được kiểm tra, runtime vẫn JDK27.
- Lịch sử trước D18: test nâng cấp/import lặp local đạt. Hiện SQL/DB đóng băng, không upgrade/reset/seed live. Catalog live 21 bảng/145 cột đã được đối chiếu chỉ đọc.
- Lịch sử HTTP local trước D18 qua chính api.js: sáu vai trò, BCrypt/session/CSRF/CORS, đổi session/token, logout vô hiệu hóa quyền; 15 trang HTTP /maymac/ đạt. 21 PHP file lint đạt; test client/base-path đạt.
- Scenario tháng 12 tạo công/sản lượng/KCS/đơn/khóa, tính lại/chốt đồng thời/rollback/snapshot và phiếu cá nhân đạt cho ba nhóm. HO_TRO_KCS từ chối T4 rõ ràng, giữ nháp khi rollback; không sửa demo để test đạt.
- Checklist **36/48**: 28 PASS lịch sử mock + 8 PASS local thật; 5 BLOCKED, 3 IN_PROGRESS, 4 PENDING. Phạm vi được phép tiếp tục Phase 04–06; Phase 07 chưa bắt đầu.

Báo cáo hiện hành [REPORTS-010](docs/reports/REPORTS-010-DATABASE-FREEZE-HOSTED-INTEGRATION.md). Chi tiết lịch sử bằng chứng, giới hạn test và MM IDs: [TESTING-002](docs/testing/TESTING-002-REAL-API-POSTGRES.md), [REPORTS-009](docs/reports/REPORTS-009-PHASE-04-06-REAL-API.md), [checklist](docs/planing/PLANING-002-DEVELOPMENT-CHECKLIST.md).

## Mã nguồn và chạy thử

- frontend/: 15 trang PHP, API client tập trung; cấu hình production API_BASE_URL vẫn trống tới khi endpoint được xác minh. Không mock fallback hoặc lưu nghiệp vụ vào localStorage.
- src/: domain OOP, controller/security/service/repository; scripts/: kiểm tra JDBC chỉ đọc và kiểm chứng PostgreSQL cô lập.
- supabase/schema.sql: 21 bảng; seed.sql: tài khoản/dữ liệu kiểm thử một lần trên DB trống; upgrade-api.sql: nâng cấp giữ dữ liệu từ bản schema trước API; tests/: kiểm chứng ràng buộc và seed.
- Dockerfile: build Maven verify bằng Java 17; runtime JRE 17. .env.example chỉ placeholder; .env riêng/logs/target không đưa vào Git hoặc frontend.

[GUIDES-001](docs/guides/GUIDES-001-LOCAL-SETUP.md) có lệnh tạo container PostgreSQL, chạy mvn -Dmaymac.postgres.tests=true test và frontend local /maymac/. Khi API/PHP local đã chạy với seed kiểm thử, chạy node tests/frontend-http.test.cjs. Tài khoản test ở [GUIDES-005](docs/guides/GUIDES-005-SEED-TEST-DATA.md); không dùng bộ này vận hành thật.

Xác thực: BCrypt, session server, cookie HttpOnly/Secure/SameSite=None production, CSRF cho login/ghi/logout và CORS exact-origin. Vai trò/phạm vi/trường do server lọc; If-Match chống ghi đè. Danh sách hiện phục vụ dữ liệu đồ án nhỏ, chưa phân trang server. Không tuyên bố ứng dụng tuân thủ pháp luật tiền lương.

## Triển khai và URL

URL chủ dự án cung cấp: https://maymac.onrender.com và https://kquoc-project.free.je/maymac/ — **chưa xác minh bản mới hoặc hosted E2E**. Local đã xác minh HTTP health http://127.0.0.1:8081/api/v1/health và frontend http://127.0.0.1:8080/maymac/login.php trong phiên kiểm thử; đây là server tạm thời, không cam kết luôn bật.

[GUIDES-003](docs/guides/GUIDES-003-RENDER-SUPABASE-DEPLOY.md): backup, nâng cấp không reset, .env, Render, upload frontend, kiểm tra cookie/HTTPS/RLS. [GUIDES-004](docs/guides/GUIDES-004-RENDER-BUILD-TROUBLESHOOTING.md): lỗi build cũ và deploy lại. Chưa build image mới do công cụ bị từ chối Docker pipe; chưa commit/push do .git chỉ đọc trong môi trường công cụ. Không đưa .env, SQL, backend hoặc logs lên htdocs.

.env hỗ trợ DB_* hoặc SPRING_DATASOURCE_* trong file/biến môi trường. JDBC qua terminal chủ dự án đã đọc được catalog/functions live; công cụ riêng bị hạn chế mạng. RLS/quyền/trigger đã đối chiếu; TLS/runtime Render/project Dashboard chưa xác minh độc lập. Không đoán endpoint hoặc tắt SSL. Không tự chạy delete-database.sql/seed/upgrade khi build hoặc khởi động.

Lịch sử giao diện mock và phát hiện trước khi có API được giữ ở REPORTS-001–008; không dùng số test cũ để nghiệm thu hệ thống hiện tại. Quyết định còn mở ở [PLANING-004](docs/planing/PLANING-004-OPEN-QUESTIONS.md).

Ứng dụng nhận diện schema qua SchemaCompatibility; GET /api/v1/capabilities cần đăng nhập. Trên live 145 cột: không lưu ghi chú công; audit dùng nhân viên hiện hữu và chặn Admin chưa gắn NV ở nghiệp vụ cần actor; tính/chốt trả lỗi rõ do thiếu nguon_du_lieu. Không tự nâng cấp CSDL hoặc làm mất nội dung người dùng.
