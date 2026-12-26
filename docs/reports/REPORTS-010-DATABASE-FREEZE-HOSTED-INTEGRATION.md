# ĐÓNG BĂNG CSDL VÀ TÍCH HỢP HOSTING

Ngày 26/12/2026. Tiếp nối REPORTS-009/TESTING-002, không nghiệm thu Phase 07. Chủ dự án chốt CSDL hiện tại (D18); lịch sử và MM IDs được giữ nguyên. Mọi kết quả dưới đây phân biệt local, metadata live và website hosting.

## 1. Lỗi đăng nhập và kết luận

Ảnh chủ dự án cung cấp hiển thị Chưa cấu hình URL API HTTPS. frontend/config/config.js đang có API_BASE_URL rỗng; api.js từ chối trước khi gọi CSRF/login. Đây chưa phải lỗi mật khẩu hoặc bằng chứng tài khoản seed thiếu. Không điền URL chỉ để làm mất cảnh báo: endpoint Render phải được xác minh trước.

Đã điều chỉnh Java tương thích các khác biệt có thể xử lý an toàn của schema live, thêm kiểm tra metadata chỉ đọc và kiểm thử cô lập. **Website hosting chưa hoạt động được xác minh; API_BASE_URL production vẫn trống.** Render health từ terminal chủ dự án chờ 90 giây, không có HTTP response (curl status 000, timeout 28). Công cụ riêng bị EACCES khi ra Internet; không suy luận Supabase/Render ngừng hoạt động chỉ từ mạng công cụ.

## 2. Quyết định đóng băng và baseline

D18 đã ghi trong Project Rules, checklist, sổ quyết định. Không sửa bảng/cột/kiểu/PK/FK/index/constraint/trigger/function/RLS/policy/quyền; không tạo migration hoặc đổi role/grant để né lỗi. Không chạy schema/seed/upgrade/delete lên live, không reset/truncate/reseed. SQL còn nguyên trạng so với đầu phiên; các diff SQL hiện có trong Git là thay đổi từ trước đóng băng, không phải được sửa trong phiên này. ORM vẫn ddl-auto=validate. Nghiệp vụ bình thường được ủy quyền và test ghi trong database cô lập vẫn cho phép; snapshot chốt bất biến.

SHA-256 theo byte của 8 SQL artifact tại thời điểm đóng băng, đã kiểm lại sau test:

| Artifact local đóng băng | SHA-256 |
|---|---|
| supabase/delete-database.sql | e8eb60ee85546823f07538ad3b358bdd1c6e18d560198ffc16c96cd2160f3d43 |
| supabase/migrations/20261126000000_delete_schema.sql | 9e29fe44c749685213f17c03022a09606dba147f113d99a1d6865ddb3dfd78e5 |
| supabase/migrations/20261126000000_init_schema.sql | d26b4ba69cee3b28307865797f65f7328b0347cc5e8e59b0ecb9f187220b6841 |
| supabase/schema.sql | 2528ddd83558e27a49c16ec98bae15481c5af5c71e45bedad2fc0b9c6f705990 |
| supabase/seed.sql | 5010b48025274c91911376dd8b401a8eb6f845c31ac9278abbaa1655fa543c3d |
| supabase/tests/schema-check.sql | 6c9fa0a69f5a9c93b7406cf8fa368792050d60c3a6b271ea6ca38de65088df46 |
| supabase/tests/seed-check.sql | 2c2252c46875fe3c4a6e6fc13d8281c9d8b9f814aee30c2eaa59b166e16517cd |
| supabase/upgrade-api.sql | b073f7bec6416ec208708b8a672d189f110d1736e1024a271ea041f8da001226 |

Các hash này chứng minh tệp local không đổi, không khẳng định DDL live giống local. Tệp tham chiếu schema local có 151 cột; live đọc được có 145 cột. Schema lịch sử bất biến dùng cho test tương ứng live: Git d214d39:supabase/schema.sql, SHA-256 9b75d8cfa4237f6f598cc68ce66e29a1b8338f61ead4b52c646156d757354788. Không tạo fixture SQL mới hoặc sửa SQL hiện có để ép test.

## 3. Kiểm tra Supabase thật, chỉ đọc

Chủ dự án chạy scripts/CheckDatabase.java --catalog và --functions trong terminal có quyền mạng, sử dụng cấu hình .env riêng đã cung cấp. Script mở transaction READ ONLY, rollback khi kết thúc, chỉ đọc catalog/định nghĩa function; không lấy dữ liệu nhân sự, mật khẩu hoặc phiếu lương. Nhật ký riêng: logs/supabase-readonly-catalog.tsv và logs/supabase-readonly-functions.tsv. Không đưa credential hoặc target riêng vào báo cáo/Git.

Kết nối JDBC đọc thực tế đã thành công từ terminal chủ dự án; lỗi SocketException/EACCES của môi trường công cụ không phải bằng chứng cấu hình Supabase sai. Target được lấy từ cấu hình đã được chủ dự án cung cấp; chưa đối chiếu độc lập Supabase Dashboard/project identity. Chưa xác minh TLS/certificate hay JDBC từ runtime Render, không hạ cấu hình TLS hoặc đổi phương thức kết nối.

| Metadata | Live | Local schema tham chiếu |
|---|---:|---:|
| Bảng | 21 | 21 |
| Cột | 145 | 151 |
| Constraint | 125 | 131 |
| Index | 47 | 51 |
| Trigger | 5 | 5 |
| Function nghiệp vụ | 4 | 4 |
| Policy | 21 | 21 |

Cả 21 bảng live bật RLS; anon/authenticated không có SELECT/INSERT/UPDATE/DELETE. Role payroll_backend hiện có CRUD 21 bảng, USAGE schema public/sequence tương ứng; grants/policies này khớp baseline local. Chỉ kiểm tra quyền sẵn có, không đổi role, LOGIN, mật khẩu hoặc grants trên live. Catalog không tự chứng minh backend role đã được cấu hình đúng trên Render.

Bốn function fn_bao_ve_chi_tiet_luong, fn_bao_ve_phieu_luong, fn_doi_soat_phieu_luong, fn_kiem_tra_ngan_sach_cong_doan có checksum thô khác; sau khi đọc định nghĩa và đối chiếu từng dòng bỏ thụt lề/dòng trắng, nội dung và thứ tự giống nhau. Các trigger tương ứng khớp. Không sửa function/trigger nào. So sánh ghi riêng logs/frozen-functions-comparison.json.

### Khác biệt cấu trúc chính xác

Live thiếu sáu cột so với artifact local:

- cham_cong.ghi_chu.
- ky_luong.nguon_du_lieu.
- don_tu.nguoi_duyet_tai_khoan.
- lich_su_thay_doi_luong.nguoi_duyet_tai_khoan.
- phieu_san_luong.nguoi_nhap_tai_khoan.
- phieu_san_luong.nguoi_kiem_tai_khoan.

Live yêu cầu NOT NULL ở lich_su_thay_doi_luong.nguoi_duyet và phieu_san_luong.nguoi_nhap. Các CHECK duyệt đơn/nghiệm thu yêu cầu actor là nhân viên; không có nhánh actor tài khoản. Thiếu bốn FK/index audit và các CHECK actor bổ sung của bản local. Không có khác biệt bảng/RLS/policy/quyền bảng cần tự sửa. Chi tiết catalog diff riêng logs/frozen-catalog-diff.json; khác biệt checksum function thô được phân loại riêng như trên.

## 4. Điều chỉnh ứng dụng, không thay DB

- SchemaCompatibility chỉ đọc information_schema lúc khởi động, nhận diện đúng các trường tùy chọn đã biết; không DDL hoặc lọc bỏ tùy ý các cột bắt buộc.
- BusinessDataService không SELECT cột ghi chú công/audit tài khoản nếu live không có. Actor nhân viên hiện hữu được dùng đúng FK/CHECK cũ. Tài khoản ADMIN không gắn nhân viên bị chặn 409 ở nghiệp vụ nhập sản lượng/kiểm/duyệt đơn/thay đổi lịch sử lương cần actor; không tạo NV giả hoặc bỏ audit. Các module đọc/cá nhân vẫn hoạt động theo quyền.
- GET /api/v1/capabilities (cần đăng nhập) trả attendance_notes và payroll_source_persistent. Giao diện công nhận biết khả năng CSDL, không mời nhập ghi chú không thể lưu. API từ chối ghi chú có nội dung khi thiếu cột; chuỗi rỗng không bị coi là dữ liệu bị bỏ mất.
- PayrollWorkflow từ chối tính/chốt nếu không có ky_luong.nguon_du_lieu. Theo thiết kế hiện hành, trường này giữ dấu nguồn bền vững để chống chốt nháp cũ sau thay đổi đầu vào. Không tự thay bằng RAM, nhét vào trường khác hoặc bỏ kiểm tra. **Live hiện bị chặn tính/chốt cả ba nhóm đã hoàn thiện**, độc lập với blocker T4. Đọc phiếu đã chốt vẫn được bảo toàn. Muốn mở lại cần chủ dự án quyết định thiết kế kiểm soát nguồn phù hợp CSDL đóng băng; không tự yêu cầu nâng cấp DB.
- Quy tắc T4 HO_TRO_KCS và phụ cấp đổi giữa kỳ vẫn fail rõ/rollback, không thay 0, loại nhân viên hoặc đổi D11/khấu trừ/làm tròn/net.

Tệp code/config thay đổi phiên này: scripts/CheckDatabase.java; service/SchemaCompatibility.java, BusinessDataService.java, PayrollWorkflow.java; api/ResourceController.java; frontend/pages/attendance.php; comment application.properties; ApiTestSupport, ApiPostgresTest và FrozenLiveSchemaTest. Production API_BASE_URL, .env riêng, SQL và quyền live không sửa. Cập nhật tài liệu có hiệu lực và sơ đồ cần thiết, không lập checklist mới.

## 5. Kiểm thử mới

**31 test Java PASS, 0 failure, 0 error, 0 skip**, JDK 27/compiler release 17, lệnh có -Dmaymac.postgres.tests=true. Lần cuối BUILD SUCCESS 08:48:52 ngày 26/12; logs/frozen-postgres-tests.log và Surefire target/surefire-reports. Không dùng 26/27 lần trước để chứng minh code mới. Có lỗi fork JVM do bộ nhớ/pagefile trong một lần chạy; giới hạn heap Maven/test JVM rồi chạy lại bình thường, không skip lớp hoặc điều kiện kiểm thử.

| Lớp | Ca đạt |
|---|---:|
| ApiPostgresTest | 8 |
| FrozenLiveSchemaTest | 4 |
| DatabaseConfigurationTest | 5 |
| PayrollNumbersTest | 5 |
| PayrollPostgresTest | 1 scenario nhiều assert |
| LoginAttemptsTest | 3 |
| TinhLuongTest | 5 |

ApiPostgresTest có ca mới chạy CLI --catalog/--functions trên DB cô lập: READ_ONLY on, RLS/quyền đúng, không xuất credential hoặc dòng tài khoản. FrozenLiveSchemaTest tạo DB mới từ schema Git bất biến tương ứng 145 cột: login/workspace sáu vai trò, capability false, công không ghi chú, từ chối không lưu ghi chú, HR duyệt đơn, TT nhập/KCS nghiệm thu, Admin không NV bị chặn, tính/chốt bị chặn, snapshot vẫn bất biến. Không chạy test ghi trên live.

Scenario ba nhóm và oracle độc lập vẫn PASS trên artifact schema 151 cột trong DB mới riêng: concurrency/recalculation/rollback/finalization. Không gộp kết quả này thành nghiệm thu payroll live hoặc đủ bốn nhóm. Không reset database có sẵn; role bootstrap/test data chỉ thuộc container cô lập.

Frontend hiện tại: node tests/frontend-api.test.cjs PASS; render CLI 15 trang/parse 30 inline JS và lint 21 PHP PASS. Chưa chạy DOM, responsive hoặc cookie browser sau bản sửa. HTTP/browser hosting và JDK17/Docker không được suy ra từ những kết quả này.

## 6. Git, Java17, deployment và URL

Git main, HEAD hiện có d214d39; working tree chứa API và thay đổi chưa commit. .git chỉ đọc với công cụ, không đổi quyền/bypass, chưa commit/push phiên này. Đã review diff; không thấy giá trị password/secret trong .env xuất hiện trong các tệp release; .env/logs/target bị ignore. Giữ xóa frontend/frontend.zip do người dùng thực hiện từ trước.

Chủ dự án trả lời chưa có JDK17 hoặc Docker CLI khả dụng. Công cụ tìm thấy JDK27/JBR25, không có runtime17; không tải/chạy được qua mạng công cụ bị chặn. **Chưa chứng minh Java17, Docker build/run, package verify hoặc Render startup.** Không dùng release17 dưới JDK27 thay bằng chứng runtime17. Cần cung cấp môi trường Java17/Maven hoặc Docker trước khi kiểm chứng; hướng dẫn lệnh ở GUIDES-003.

| URL/môi trường | Kết quả phiên này |
|---|---|
| https://maymac.onrender.com/api/v1/health | Chưa có HTTP response từ kiểm tra chủ dự án 90 giây; status000/timeout28. Không xác nhận UP hoặc revision |
| https://kquoc-project.free.je/maymac/ | Ảnh chủ dự án cho thấy form login/thiếu cấu hình. Công cụ không tự truy cập/kiểm thử browser được; không xác minh bản upload mới |
| Supabase theo .env riêng | JDBC read-only catalog/functions thành công từ terminal chủ dự án; không ghi, không khẳng định project identity/TLS/Render runtime độc lập |
| Local PostgreSQL | Hai cấu trúc 151/145 cột được kiểm thử cô lập với 31 ca; không phải hosted browser E2E |
| Actual browser | Native pipe/browser host không khả dụng; chưa cookie cross-site, CORS thực tế trong browser, expiry/logout/UI sáu vai trò |

Giữ HttpOnly/Secure/SameSite=None và CSRF/exact-origin CORS. Chưa có bằng chứng browser chặn cookie, nên không đổi kiến trúc auth. Nếu có bằng chứng chặn bên thứ ba sau deploy, phương án nhỏ nhất để chủ dự án cân nhắc là API ở domain/subdomain cùng site với frontend; cần xác minh khả năng hosting/domain trước, không tự triển khai hay đổi sang localStorage.

## 7. Checklist và quyết định còn thiếu

Giữ **36/48 PASS: 28 lịch sử mock + 8 local (MM-031–037, MM-039)**; các PASS đó không phải hosted acceptance. MM-037 local có giới hạn audit Admin trên schema live được ghi rõ, chưa cam kết mọi thao tác Admin live.

- BLOCKED: MM-028 (hosted/browser), MM-030 (T4), MM-038 (T4 và nguồn nháp live), MM-041 (đã có catalog nhưng còn thiếu khả năng/kiểm chứng runtime), MM-042 (Java17/Docker/Render).
- IN_PROGRESS: MM-040 (31 ca đạt, thiếu đủ bốn nhóm), MM-043 (client/capability local, chưa cấu hình/upload/verify hosting), MM-044 (chưa hosted browser E2E/đủ bốn nhóm).
- PENDING: MM-045–048, Phase07 chưa bắt đầu.

### T4 và phụ cấp, dùng dữ liệu hiện có

D15 tiếp tục hoãn. Để triển khai cần chủ dự án chốt: (1) nhân viên hỗ trợ gắn chuyền nào và hiệu lực theo kỳ; ma_don_vi hiện có thường là tổ hỗ trợ nên không tự suy ra chuyền; (2) phạm vi sản lượng đạt/công đoạn/mã hàng để tránh đếm nhiều công đoạn như nhiều sản phẩm; (3) mẫu số định mức theo ngày/ca/ngày làm, cách xử lý ngày không có định mức; (4) căn cứ tiền/tỷ lệ, ngưỡng và quan hệ giữa mức hoàn thành với thưởng. Giữ quy tắc làm tròn đã duyệt, không tạo mới.

Các hướng không đổi schema để chủ dự án cân nhắc, chưa cài: dùng ma_don_vi khi nhân sự thực sự thuộc đúng chuyền; hoặc chọn thưởng chung theo tập chuyền xác định rõ từ dữ liệu hiện có; nếu bắt buộc mapping hỗ trợ–chuyền mà DB không biểu diễn được, cần quyết định quản lý mapping ở cấu hình Java. Không tự gán hoặc suy diễn từ tổ hỗ trợ.

D16 giữ chặn phụ cấp thay đổi/chồng lấn giữa kỳ. Cần chọn rõ tiếp tục chỉ áp dụng trọn kỳ, hay phân bổ theo ngày lịch/ngày công với biên hiệu lực đã chốt. Không tự chia tỷ lệ hoặc thay làm tròn. D19 mới: thiết kế hiện hành không giữ được dấu nguồn nháp bền vững trên live; chức năng tính/chốt bị khóa, chờ quyết định không thay schema. Audit Admin không gắn NV cũng cần quyết định vận hành phù hợp FK/CHECK sẵn có; không tự liên kết tài khoản với nhân viên khác.

## 8. Việc còn cần để mở website

1. Chuẩn bị JDK17/Maven hoặc Docker có quyền chạy, Git terminal có quyền; review/commit/push đúng working tree, không force push. Lệnh chính xác và cwd ở GUIDES-003.
2. Kiểm chứng Java17 + test PostgreSQL flag trên container cô lập, rồi package/build/run/health. Không dùng live làm test ghi.
3. Chủ dự án kết nối plugin Render đã được đề xuất (có list_logs/get_deploy/trigger_deploy), hoặc mở Render Dashboard; xác nhận service URL, deploy SHA vừa push; giữ secret hiện có. Kiểm tra log startup/validate/JDBC/TLS, nguyên nhân timeout và /api/v1/health. Không chạy SQL hoặc đổi role để làm startup đạt.
4. Khi API thật được xác minh và đúng revision, điền API_BASE_URL rồi upload file frontend cần thiết vào htdocs/maymac/. Kiểm thử browser CSRF/login/identity/cookie/CORS/logout/expiry, sáu vai trò/quyền theo bản ghi và phiếu đã chốt chỉ đọc.
5. Mọi test KCS/công/đơn/payroll ghi dùng môi trường cô lập. Không tính/chốt/xóa kỳ live để chứng minh deploy. Các blocker T4/nguồn nháp/actor được ghi rõ trước khi mở nghiệp vụ bị ảnh hưởng.

**Chưa sẵn sàng Phase07.** Không thực hiện nghiệm thu cuối hoặc thay CSDL; những thiếu hụt về runtime, hosting và nghiệp vụ vẫn cần giải quyết.

Kết nối Render đang được đề nghị để tiếp tục xem log/revision/deploy; chưa có công cụ Render khả dụng tại thời điểm ghi báo cáo. Quyền Git để đưa revision mới lên remote vẫn cần giải quyết riêng; không trigger deploy nhầm commit d214d39 cũ.
