# MAYMAC — CHECKLIST TRIỂN KHAI DỰ ÁN

> **D18 — ĐÓNG BĂNG CSDL 26/12/2026:** giữ nguyên SQL artifacts và DB hiện tại; chỉ đọc catalog live, không upgrade/reset/seed/grant/migration. MM-041 phải so sánh live với baseline đã hash, không giả định giống DB local. Nếu thiếu đối tượng thì BLOCKED hoặc sửa ứng dụng tương thích mà không đổi DB. Kết quả mới xem REPORTS-010. Các PASS nâng cấp trước đây là lịch sử kiểm thử local, không cho phép nâng cấp live.

Cập nhật 29/12/2026: **37/48 checkbox PASS (28 mock lịch sử + 9 local); 3 BLOCKED, 4 IN_PROGRESS, 4 PENDING.** Các PASS lịch sử được giữ; không tăng số từ mã mới hoặc test cũ. Kết quả hiện hành REPORTS-013, D20–D22 thay trạng thái nguồn nháp/T4/phụ cấp cũ. Hosted login đã được chủ dự án xác nhận. Phase07 chưa bắt đầu.

Kiến trúc có hiệu lực: frontend PHP/Bootstrap 3/JS ở InfinityFree /maymac/; Java 17/Spring Boot/Docker ở Render; PostgreSQL Supabase. Sáu vai trò, công thủ công, bốn lớp lương, 13 mục. Chủ dự án cho phép làm toàn bộ phần không bị chặn Phase 04–06; không còn yêu cầu duyệt lại mốc Phase 03. Chưa làm Phase 07.

## Phase 00 — Chuẩn bị dự án

- [x] MM-001 Đọc đủ bốn tài liệu, checklist và quy tắc; kiểm tra repository hiện có trước khi tạo hay di chuyển tệp.
- [x] MM-002 Phân loại tài liệu theo quy tắc; dùng tên tài liệu dự kiến ở tệp quy tắc, giữ nội dung nguồn và lịch sử. Cập nhật roadmap theo 8 phase của checklist.
- [x] MM-003 Khởi tạo cấu trúc tối giản, README, .gitignore; không tạo hàng loạt tệp rỗng.
- [x] MM-004 Lập bảng đối chiếu UC01–UC13 với trang, vai trò và dữ liệu giả lập. Bổ sung Admin và thay chấm công máy/check-in bằng chấm công thủ công. Tách nhóm lương khỏi vai trò tài khoản.
- [x] MM-005 Ghi các điểm chưa thống nhất trong mục 5; đề xuất tên trường, trạng thái, phạm vi từng vai trò và hợp đồng dữ liệu tối thiểu cho giao diện. Không tự quyết công thức chưa đủ.

**Nghiệm thu:** Tài liệu được phân loại; không mất nguồn; phạm vi web và các điểm chưa chốt có thể truy vết; chưa có nghiệp vụ backend.

## Phase 01 — Nền tảng giao diện

- [x] MM-006 Khởi tạo frontend PHP thuần; Bootstrap 3.4.1 (đề xuất phiên bản), CSS/JS, jQuery tương thích; ưu tiên thư viện nội bộ và ghi nguồn/phiên bản.
- [x] MM-007 Thiết lập layout chung: header, navbar, sidebar, footer; trang lỗi, thông báo, bảng, form, modal, phân trang đơn giản khi cần.
- [x] MM-008 Thiết kế UI thống nhất: màu xanh navy/xanh dương đề xuất, nền sáng, chữ rõ, biểu mẫu dễ nhập; responsive desktop và màn hình hẹp. Ghi quy ước CSS cơ bản, không cần hệ thống thiết kế nặng.
- [x] MM-009 Tạo trang đăng nhập, đăng xuất mô phỏng, dashboard và menu theo sáu vai trò. Gắn nhãn chế độ trình diễn; không coi phân quyền JS là bảo mật thật.
- [x] MM-010 Tạo `config/config.js`, `assets/js/api.js`, `assets/js/main.js`; một điểm truy cập dữ liệu MOCK/API. Mock JSON và thao tác ghi giả lập (localStorage hoặc bộ nhớ, ghi rõ cách reset); không chứa dữ liệu thật. Không tạo endpoint PHP hay tính lương trong JS.

**Nghiệm thu:** Mở website local bằng PHP; không lỗi JS nghiêm trọng; menu sáu vai trò, giao diện thống nhất, trang có trạng thái tải/rỗng/lỗi và dùng được trên màn hình nhỏ.

## Phase 02 — Các trang chức năng với Mock Data

- [x] MM-011 Tài khoản (Admin): danh sách, tạo/sửa, khóa/mở, gán một vai trò; HR chỉ đề xuất quản lý tài khoản nhân viên thông thường, không cấp Admin. Dữ liệu tài khoản chỉ là giả lập.
- [x] MM-012 Tổ chức và nhân sự (UC04–05): phòng ban/chuyền, danh sách/tìm kiếm/lọc, hồ sơ bốn nhóm; trường riêng theo nhóm, trạng thái làm việc, lịch sử thay đổi lương.
- [x] MM-013 Phụ cấp (UC06): danh mục, phân bổ theo nhân viên, hiệu lực; thâm niên, đi lại, ăn uống; thông tin chế độ lao động theo đặc tả.
- [x] MM-014 Mã hàng/công đoạn (UC10): danh sách, chi tiết, đơn giá, định mức và hệ số khó; nhập liệu có kiểm tra cơ bản.
- [x] MM-015 Sản lượng (UC07): tạo phiếu, sửa phiếu nháp, gửi KCS, lọc theo ngày/chuyền/nhân viên; tổ trưởng giới hạn trong chuyền.
- [x] MM-016 KCS (UC08): danh sách chờ kiểm, nhập đạt/sửa/hỏng, đối soát tổng; mô phỏng MOI_NHAP → CHO_KCS → DA_XAC_NHAN hoặc TRA_LAI_SUA → CHO_KCS; không nghiệm thu khi còn hàng cần sửa; không đếm lặp. Cảnh báo đơn giản nếu vượt ngưỡng.
- [x] MM-017 Chấm công thủ công (thay phần máy chấm công): HR nhập/sửa công; tổ trưởng đề xuất nhập công trong chuyền; chọn ngày, ca, số công, giờ OT, trạng thái và ghi chú; lọc theo tháng/chuyền, tổng hợp và mô phỏng khóa bảng công. Không check-in/out tự động, GPS, QR, máy chấm công hay nhập Excel trong đợt đầu.
- [x] MM-018 Đơn từ (UC03, UC09): nhân viên gửi nghỉ phép, OT, giải trình; xem trạng thái; tổ trưởng duyệt trong phạm vi chuyền, HR xử lý phần còn lại theo quy tắc đề xuất. Không tự duyệt đơn của mình; chỉ cập nhật công sau bước duyệt phù hợp.
- [x] MM-019 Kỳ lương/chính sách (UC11): chọn tháng, ngày công chuẩn, trạng thái, hiển thị tham số mẫu; chưa coi tham số trong tài liệu là chính sách pháp luật đã xác minh.
- [x] MM-020 Bảng lương (UC12): mô phỏng điều kiện khóa công, đơn/phiếu sản lượng chưa xử lý; nút tính lương lấy kết quả fixture cố định cho 4 nhóm, không chạy công thức lương trong PHP/JS; rà soát, xác nhận thay kết quả nháp và mô phỏng chốt kỳ.
- [x] MM-021 Phiếu lương (UC02, UC13): dùng một mẫu 13 dòng T1–T9, K1–K4, kể cả mục 0; hiển thị tổng và lương thực lãnh do fixture/API trả về. In qua trình duyệt; PDF/Excel nâng cao để giai đoạn sau nếu cần.
- [x] MM-022 Cổng cá nhân (UC02): hồ sơ, công, sản lượng (nếu phù hợp), đơn từ và phiếu lương đã chốt của chính mình. Mọi tài khoản nội bộ có chức năng cá nhân nếu có hồ sơ nhân viên.
- [x] MM-023 Dashboard/báo cáo: thẻ tổng quan nhân sự, công, sản lượng, quỹ lương tùy vai trò; lọc kỳ, không hiển thị lương người khác cho nhân viên/tổ trưởng/KCS; biểu đồ đơn giản nếu hữu ích.
- [x] MM-024 Chuẩn bị bộ dữ liệu demo đề xuất: 2 chuyền may, 1 phòng văn phòng, 2 mã hàng, 16 nhân sự đủ 4 nhóm, 6 tài khoản demo đại diện vai trò; có trạng thái sản lượng, đơn từ, công và phiếu lương mẫu nhất quán. Dùng dữ liệu hư cấu, không dùng CCCD thật.

**Nghiệm thu:** UC01–UC13 có trang hoặc luồng mô phỏng tương ứng, trừ phần máy chấm công đã thay thế; có thể trình diễn 6 vai trò, 4 nhóm lương, phiếu 13 khoản. Ghi rõ mọi dữ liệu/chức năng giả lập, không tuyên bố lương đã được Java tính.

## Phase 03 — Kiểm thử và triển khai website demo

- [x] MM-025 Kiểm thử điều hướng, form hợp lệ/không hợp lệ, lọc, thao tác CRUD mô phỏng, trạng thái KCS, duyệt đơn, khóa công, bảng lương/phiếu lương; có thể reset dữ liệu demo.
- [x] MM-026 Kiểm thử menu và phạm vi hiển thị của 6 vai trò, link trực tiếp trong mock, responsive, Unicode tiếng Việt, định dạng VNĐ, ngày tháng. Ghi rõ đây không phải kiểm thử phân quyền server.
- [x] MM-027 Kiểm tra PHP syntax, console/network trình duyệt, đường dẫn asset và liên kết trên hosting; chuẩn bị hướng dẫn upload nội dung frontend vào htdocs. Không đưa backend, SQL, log, tài liệu riêng hoặc secret lên htdocs.
- [ ] MM-028 HTTPS và smoke test tích hợp — **IN_PROGRESS**: chủ dự án xác nhận đăng nhập hosted thành công; chưa có biên bản browser sáu vai trò, phiên/logout/expiry và responsive đầy đủ.
- [x] MM-029 Lập báo cáo giai đoạn, danh sách lỗi, kết quả kiểm thử, URL nếu đã xác minh, các giới hạn mock, hướng dẫn demo; cập nhật README và checklist.

**Mốc lịch sử:** nghiệm thu giao diện mock nội bộ; không chứng minh API/DB thật. Ủy quyền mới đã cho phép Phase 04–06, dừng trước Phase 07.


## Phase 04 — Thiết kế và PostgreSQL

- [ ] MM-030 Đối chiếu schema/use-case/công thức — **BLOCKED phần vận hành live**: D21 chốt cơ chế T4 toàn nhà máy cho test; tham số M/D kỳ live cần duyệt riêng. D22 phụ cấp trọn kỳ; schema chỉ cho một DANG_HUONG/NV/loại, lập sẵn phân bổ kế tiếp vẫn cần phương án không sửa DB.
- [x] MM-031 ERD/từ điển PostgreSQL, PK/FK/UNIQUE/CHECK, chính sách hiệu lực/snapshot — **PASS local**: schema 21 bảng; DESIGNS-002 hiện hành và DESIGNS-003.
- [x] MM-032 Schema và seed sáu vai trò — **PASS PostgreSQL cô lập**: thực thi schema.sql, seed.sql, schema-check.sql, seed-check.sql. Supabase live xác minh riêng ở MM-041/042.
- [x] MM-033 Ràng buộc, import lặp, upgrade/backup — **PASS local**: nâng cấp schema cũ trên DB mới, seed/check trước-sau, guard chặn seed/upgrade lần hai. GUIDES-003 có backup/restore thủ công; chưa khôi phục bản backup live.

**Nghiệm thu local:** PostgreSQL thật, không thay bằng parser/MySQL. Không tự reset/drop database có sẵn. Live và dữ liệu thật chưa nghiệm thu.

## Phase 05 — Java REST API được ủy quyền

- [x] MM-034 JDK 17/Spring Boot 3.3.5/Maven, JDBC PostgreSQL, hợp đồng API và sơ đồ lớp — **PASS local**: compiler release 17, JDBC PostgreSQL và hợp đồng/sơ đồ đã đối chiếu; Docker Java 17 runtime xác minh riêng MM-042.
- [x] MM-035 Model trừu tượng/bốn lớp JOINED, Factory, DTO/repository/service — **PASS local**: tạo/đọc đủ bốn lớp qua DB thật trong bộ 52 test mới.
- [x] MM-036 BCrypt/session/CSRF/CORS, sáu vai trò và phạm vi, khóa tài khoản/401/403 — **PASS server local**: 52 test mới đạt, BCrypt, login/logout, khóa, CSRF/CORS và phạm vi; browser cross-site riêng MM-043/044.
- [x] MM-037 API tổ chức/nhân sự/tài khoản/phụ cấp/chính sách, hàng/công đoạn/sản lượng/KCS/công/đơn — **PASS local theo phạm vi test**: validation/persistence, KCS/đơn/công/locking và stale request đạt; frontend/browser nghiệm thu riêng MM-043/044.
- [ ] MM-038 Payroll Engine 13 mục và snapshot — **BLOCKED phần live**: đã bỏ phụ thuộc nguon_du_lieu, tái tính/so sánh bản nháp khi chốt (D20); T4 toàn nhà máy cấu hình test riêng. 52 test mới đạt, trong đó scenario bốn nhóm trên replica145; không áp dụng tham số giả lập live.
- [x] MM-039 Tra cứu cá nhân, bảng/phiếu lương, dashboard/báo cáo qua workspace — **PASS API local**: bộ lọc bản ghi/trường và 90 trường hợp quyền workspace đạt. Giữ in trình duyệt; PDF/Excel nâng cao chưa yêu cầu.
- [x] MM-040 Kiểm thử công thức/quyền/workflow/concurrency/rollback — **PASS local mới**: 52 test Java, 0 failure/error/skip; 18 test PostgreSQL, oracle dương đủ bốn nhóm trên replica145, restart, chi tiết đổi dù net không đổi, set NV, 45 đường ghi chờ khóa, retry/rollback và concurrent tính/chốt. Tham số T4 chỉ test; Java17/build và hosted browser nghiệm thu riêng MM-042–044.

**Nghiệm thu:** Java/DB đã có luồng thật nhưng chỉ đánh dấu đạt theo bằng chứng từng ID. Phần bị hoãn và cookie browser không được gộp thành PASS.

## Phase 06 — Tích hợp và triển khai

- [ ] MM-041 Tương thích DB đóng băng — **IN_PROGRESS**: catalog cuối 26/12/2026 là 21 bảng/145 cột; replica từ Git d214d39 đã chạy test mới đạt, không coi artifact151 cột là live. ORM validate; chưa đọc live mới do SocketException của môi trường công cụ. Không sửa DB/quyền/SQL.
- [ ] MM-042 Java17/Docker/Render revision và runtime — **BLOCKED kiểm chứng độc lập**: mirror/helper giữ nguyên, 13 shell test mới PASS; Docker CLI bị từ chối pipe, chỉ JDK27. Hosted login chủ dự án đã xác nhận; chưa có SHA/log runtime17/JDBC/TLS của bản mới.
- [ ] MM-043 Frontend/API /maymac/ — **IN_PROGRESS**: URL đã cấu hình, chủ dự án đăng nhập được; 21 PHP lint, 15 trang + login render/32 inline JS parse, client/base-path và HTTP client thật sáu vai trò/15 trang mới PASS. Chưa browser DOM/sáu vai trò/logout/expiry hosted.
- [ ] MM-044 E2E đủ bốn nhóm — **IN_PROGRESS**: scenario mới trên replica145 cột đã đạt gồm bốn nhóm, restart, lệch chi tiết dù net bằng nhau, thay tập NV, concurrency và rollback; HTTP local sáu vai trò/15 trang đạt. Không dùng live làm test ghi; browser hosted còn thiếu.

**Nghiệm thu:** HTTP/page render, MockMvc và SQL không tự chứng minh website HTTPS tích hợp. Chỉ công bố URL đã xác minh và tách local với hosted.

## Phase 07 — Nghiệm thu đồ án (chờ duyệt)

- [ ] MM-045 Rà soát UC01–UC13 đã cập nhật, ma trận quyền, test nghiệp vụ, bảo mật, giao diện, deploy; xử lý lỗi nghiêm trọng.
- [ ] MM-046 Hoàn thiện UML Use-case, Class, Sequence/State cho KCS và tính lương, ERD, đặc tả API, hướng dẫn setup/deploy/sử dụng, báo cáo test.
- [ ] MM-047 Chuẩn bị kịch bản demo 4 nhóm nhân viên/6 vai trò, 13 khoản mục, bằng chứng kế thừa/đa hình/patterns và các giới hạn mô hình học thuật.
- [ ] MM-048 Cập nhật README, checklist, báo cáo cuối, danh sách lỗi còn mở; bàn giao mã nguồn, schema/seed, hướng dẫn phục hồi và URL đã xác minh nếu có.

**Nghiệm thu:** Chủ dự án xác nhận các chức năng, kiểm thử và tài liệu; công bố rõ nội dung chưa triển khai.


## 5. Quyết định và nguồn kiểm chứng

PLANING-004 là sổ quyết định hiện hành D01–D19, có phần lịch sử riêng. GUIDES-001 hướng dẫn local, GUIDES-003 deploy/backup/upgrade, GUIDES-005 seed. REPORTS-010 ghi kết quả 31 test và metadata live; TESTING-002/REPORTS-009 giữ lịch sử, số lượng và quyền còn thiếu. Công thức theo SPECIFICATIONS-001 đã được chủ dự án chốt cho đồ án; không tuyên bố chứng nhận pháp lý.

Cập nhật build 26/12 (REPORTS-011): log mới dừng vì Maven Central429 trước compile/DB. Đã thêm bounded retry và 7 ca shell PASS, chưa build/redeploy Docker thật; MM-042 và tổng 36/48 không thay đổi. D18/D19 giữ nguyên.

Cập nhật 27/12 (REPORTS-012): log hdt-maymac-deploy.log vẫn 429 sau 4 lần retry; đã có POM mirror HTTP 200/hash trùng, cấu hình central-only và 13 test shell PASS. Chưa build/redeploy/runtime thật; MM-042 và tổng 36/48 không thay đổi. Không sửa DB/SQL D18/D19.

Cập nhật 29/12 (REPORTS-013): 52 test Java PASS mới, 0 lỗi/skip, gồm18 PostgreSQL trên replica145 và schema tham chiếu; MM-040 đạt local. D20 đối chiếu nháp không cần dấu nguồn, D21 T4 chỉ cấu hình giả lập trong test profile, D22 phụ cấp trọn kỳ. SQL/DB D18 nguyên trạng; login hosted chủ dự án xác nhận, chưa hosted E2E.
