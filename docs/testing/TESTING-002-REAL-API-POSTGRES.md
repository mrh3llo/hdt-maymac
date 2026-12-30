# KIỂM THỬ API THẬT VÀ POSTGRESQL

> Phiên 29/12/2026: xem REPORTS-013 cho mã và bằng chứng mới. 52 test mới PASS (34 không DB +18 PostgreSQL), 0 failure/error/skip; 45 mutation paths chờ khóa, scenario bốn nhóm và restart đạt. HTTP client thật local sáu vai trò/15 trang đạt; không phải browser/Java17. Maven verify chạy52 test đạt nhưng package bị chặn do cache offline thiếu POM/dependency maven-jar-plugin. Các số 26/31 và giới hạn nguồn nháp/T4 bên dưới là lịch sử trước D20–D22, không thay kết quả phiên này. Hosted login đã được chủ dự án xác nhận.

> Báo cáo lịch sử trước đóng băng. Kết quả hiện hành sau sửa tương thích live: 31 test PASS, 0 lỗi/skip, JDK27; xem REPORTS-010. Các ghi nhận upgrade/26 test dưới đây không cấp quyền thay DB live hoặc chứng minh code mới.

Ngày 26/12/2026. Báo cáo mới cho bản API, không tái sử dụng số 9 test cũ hoặc nghiệm thu mock. Java local chạy JDK 27, compiler release 17 (class version 61); chưa chạy image runtime Java 17. PostgreSQL 17 container riêng maymac-api-test tại localhost:55432 do chủ dự án khởi động; công cụ không có quyền Docker pipe.

## 1. Kết quả thực thi

Lệnh chuẩn: mvn -Dmaymac.postgres.tests=true test. Máy công cụ không có Maven trên PATH, đã dùng Maven nhúng của Eclipse cùng cache phụ thuộc, offline. Có lỗi quyền truy cập/đóng JAR khi compile JDK 27, chạy lại các stage bình thường; không skip test hoặc hạ điều kiện kiểm tra. Lần cuối BUILD SUCCESS lúc 07:57 ngày 26/12, **26 test, 0 failure, 0 error, 0 skip**. Log riêng logs/postgres-api-test.log, Surefire trong target/surefire-reports/ (được ignore).

| Lớp test | Số ca đạt | Nội dung chính |
|---|---:|---|
| ApiPostgresTest | 7 | Schema/seed thật, 6 vai trò, auth/logout, CSRF/CORS, object scope, CRUD/persistence, 4 lớp con, khóa tài khoản, If-Match, KCS, đơn/công và 90 tổ hợp trang/vai trò |
| PayrollPostgresTest | 1 scenario nhiều assert | Tháng 12 DB mới, công → sản lượng → KCS → đơn → khóa → tính/recalculate/chốt, đồng thời và rollback |
| PayrollNumbersTest | 5 | Oracle tính tay VP/may khoán/tổ trưởng, thành phần hỗ trợ/T4 hoãn, net max(0) được duyệt |
| DatabaseConfigurationTest | 5 | DB_* file, SPRING_DATASOURCE_* file/OS, ưu tiên môi trường, thiếu cấu hình, script chỉ đọc không in secret |
| LoginAttemptsTest | 3 | 5 lần/IP-tài khoản, reset sau thành công, hết cửa sổ 15 phút |
| TinhLuongTest | 5 | Regression domain đã có, chạy lại trong cùng bản hiện tại |
| Tổng | 26 | Không bỏ qua lớp PostgreSQL |

Mặc định mvn test khi không có flag bỏ qua 8 ca PostgreSQL; không dùng kết quả đó chứng minh tích hợp. Các lỗi SQL bootstrap dollar-quote và cấu hình alias được phát hiện/sửa trước lần chạy đạt; không tính lần lỗi thành PASS.

## 2. Database và nâng cấp

- Đã thực thi schema.sql, seed.sql, tests/schema-check.sql, tests/seed-check.sql trên PostgreSQL thật. 21 bảng, 6 tài khoản, 7 nhân viên đúng nhóm con, 7 phiếu snapshot tháng 11 ×13=91 dòng, D11 khớp.
- Test API tạo database mới maymac_api_UUID, chạy nghiệp vụ bằng payroll_backend NOSUPERUSER/NOBYPASSRLS với policy backend_only. Không dùng owner cho API. Quyền anon/authenticated bị kiểm tra không đọc được bảng; RLS bật. Không dùng engine khác thay PostgreSQL.
- scripts/VerifyPostgres.java upgrade-check tạo database mới từ schema trước API (target/schema-before-api.sql), seed trước nâng cấp, chạy upgrade-api.sql rồi schema-check/seed-check. Tất cả PASS; dữ liệu seed vẫn đủ. Chạy seed và upgrade lần hai đều bị chặn, rollback xong seed-check vẫn PASS. Log logs/postgres-upgrade-check.log.
- Không bỏ guard DB trống, không upsert, không chạy cleanup/reset/drop database có sẵn. Database test mới được để lại; container của chủ dự án không bị xóa/dừng bởi công cụ.
- Phục hồi backup live chưa thử; GUIDES-003 ghi quy trình dump/restore vào đích riêng và kiểm chứng trước thay đổi thật.

## 3. Auth, quyền và ghi dữ liệu

Cả sáu tài khoản seed đăng nhập bằng BCrypt qua Java, session trả đúng identity/role, logout vô hiệu hóa. Sai mật khẩu với CSRF hợp lệ trả 401; thiếu CSRF hoặc origin khác 403. Tài khoản bị khóa không đăng nhập; phiên đang có bị từ chối sau khóa/đổi quyền. Không trả mat_khau_hash. HTTP test riêng xác nhận đổi session ID và xoay token.

Nhân viên không đọc accounts, hồ sơ/phiếu lương người khác; TT không ghi ngoài chuyền, không tự duyệt; chỉ phiếu cá nhân DA_CHOT được trả cho người lao động. Nhân sự mới đủ bốn lớp được ghi/đọc từ bảng con; tài khoản mới/khóa được kiểm tra qua DB. POST dữ liệu thừa/số nguyên sai bị từ chối, version cũ 409; CRUD đã xác nhận bằng SELECT. Test 90 tổ hợp workspace bảo vệ ma trận 15 trang ×6 vai trò, không chỉ ẩn nút.

KCS sai tổng bị từ chối; còn sửa → TRA_LAI_SUA → gửi lại cùng phiếu → DA_XAC_NHAN; không cộng đôi. Admin không gắn nhân viên có actor tài khoản audit. Đơn không tự duyệt và dữ liệu công/kỳ khóa không sửa trái luồng.

## 4. Payroll — phạm vi được chứng minh

Oracle tính tay trong PayrollNumbersTest, độc lập fixture tháng 11:

| Nhóm/scenario | Thu nhập | Phụ cấp/thưởng | Khấu trừ | Thực lãnh |
|---|---:|---:|---:|---:|
| VP có OT | 237500 | 560000 | 273000 | 524500 |
| May khoán, hai phiếu | 188000 | 560000 | 115000 | 633000 |
| Tổ trưởng, hoa hồng không nhân hệ số khó | 202400 | 560000 | 273000 | 489400 |

HO_TRO_KCS: đã kiểm tra T1=600000, T3=112500, T9=0 khi KCS và 100000 khi tổ cắt. T4 phải throw do chủ dự án hoãn; **không có oracle net dương đủ bốn nhóm**. Đây là kiểm thử đường hoãn, không phải nhóm hỗ trợ đã hoàn tất tính lương.

Scenario December database riêng có 5 nhân viên đủ điều kiện thuộc ba nhóm (vai trò KCS gắn VP trong fixture cô lập, không sửa seed triển khai): VP net 487000, TT 489000, may khoán 555000. Qua API tạo công/sản lượng/KCS/đơn/khóa. Tính đồng thời: một 200, một 409; không trùng nhân viên/kỳ, 5 phiếu/65 dòng. Tính lại cần confirm. Phiếu MOI_NHAP cũng chặn tính. Kích hoạt nhân viên hỗ trợ trong fixture riêng làm tính lại 409/T4 và rollback, nháp cũ giữ nguyên. Thay đầu vào sau tính làm chốt 409; tính lại rồi chốt đồng thời chỉ một 204, một 409. Snapshot chốt không sửa được qua trigger; nhân viên chỉ thấy phiếu mình.

Khoản mục T1–T5/T6–T9/K1–K4 và net clamp theo đặc tả được duyệt; không thêm khoản khấu trừ hay chứng nhận pháp lý. Phụ cấp đổi giữa kỳ/chồng lấn bị chặn do chưa có quy tắc phân bổ.

## 5. Frontend và HTTP local

- node tests/frontend-api.test.cjs PASS: route, credentials/CSRF, If-Match RAM, thiếu URL, HTTP không an toàn bị chặn (ngoại lệ localhost), 401, JSON sai, mạng/timeout, không mock/mật khẩu mẫu.
- php tests/frontend-base-path.test.php PASS: giữ /maymac/; lint 21 PHP file không lỗi.
- GET 15 trang dưới /maymac/pages/ đều 200 và asset giữ prefix; 30 inline script parse hợp lệ. Đây không phải thực thi DOM.
- node tests/frontend-http.test.cjs PASS qua api.js hiện có tới Java/PostgreSQL đang chạy: cả 6 vai trò, identity/session, đổi session ID/CSRF, CORS đúng localhost, logout→401, phiếu cá nhân/sai quyền và 15 trang. Cookie jar của test Node chỉ kiểm chứng HTTP, không mô phỏng chính sách cookie browser.
- Health local thực sự 200 status UP tại http://127.0.0.1:8081/api/v1/health. Frontend thử ở http://127.0.0.1:8080/maymac/. Server tạm đã dừng sau kiểm thử; hướng dẫn khởi động lại GUIDES-001. Không commit cấu hình test copy trong target/.

## 6. Hosted và phần chưa kiểm tra

| Hạng mục | Trạng thái / bằng chứng |
|---|---|
| Supabase live | BLOCKED: SELECT chỉ đọc SQLSTATE 08001/SocketException. Host trong SPRING_DATASOURCE_URL phân giải IPv4; DB_HOST cũ không phân giải. Chưa xác minh quyền/mật khẩu/TLS/RLS live, không DDL/seed live |
| Render https://maymac.onrender.com | BLOCKED: URL chủ dự án cung cấp; truy cập mạng không xác minh được health/runtime, chưa quyền deploy/log |
| InfinityFree https://kquoc-project.free.je/maymac/ | BLOCKED: chủ dự án xác nhận đã upload, chưa chứng minh bản API mới; chưa upload thay đổi trong phiên |
| Browser local/cross-site | BLOCKED: native pipe và browser host công cụ không hoạt động. Chưa DOM/responsive, cookie bên thứ ba, expired session UI thực tế |
| Docker Java 17 | BLOCKED: công cụ bị từ chối Docker pipe; chưa build/run image mới. Compiler release 17/local JDK27 không thay chứng cứ runtime17 |
| Git commit/push | BLOCKED: .git chỉ đọc với công cụ; chưa commit/push thay đổi phiên này |
| Đủ bốn nhóm / Phase 07 | T4 hoãn theo chủ dự án; Phase 07 PENDING, chưa nghiệm thu cuối |

Hướng dẫn thực hiện phần còn lại: GUIDES-001/003/005. Không gộp HTTP test, SQL checks và MockMvc thành hosted browser E2E PASS.
