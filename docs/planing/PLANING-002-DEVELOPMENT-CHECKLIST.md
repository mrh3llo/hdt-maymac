# MAYMAC — CHECKLIST TRIỂN KHAI DỰ ÁN

> Cập nhật được chủ dự án chốt ngày 24/12/2026: frontend đã upload tại https://kquoc-project.free.je/maymac/; API dùng Render/Docker, CSDL dùng Supabase/PostgreSQL, thay thế định hướng MySQL/InfinityFree cũ. Công thức theo SPECIFICATIONS-001, tổng D11 (T1–T5, T6–T9, K1–K4) và ma trận quyền được chấp thuận cho đồ án. Trạng thái hiện tại xem README và REPORTS-005; nội dung cũ bên dưới được giữ để truy vết, không dùng nhãn mock hoặc MySQL làm cấu hình triển khai mới.

> Cập nhật cấu hình triển khai: REPORTS-006 ghi nhận hỗ trợ DB_* trong .env, script xóa MayMac thủ công, JDBC hiện bị ENOTFOUND ở DB_HOST; GitHub chưa push do quyền .git và kết nối HTTPS.

> MM-028: đã upload theo xác nhận của chủ dự án; không còn BLOCKED vì thiếu quyền. Chờ kiểm chứng HTTPS/smoke test bản mới nên chưa đánh dấu hoàn thành toàn bộ. MM-032: đã soạn schema PostgreSQL, chờ chạy trên Supabase. MM-034–044: chưa nghiệm thu API/tích hợp.


- Đề tài: Hệ thống quản lý nhân sự và tính lương cho công ty may mặc.
- Học phần: Xây dựng Phần mềm Hướng đối tượng.
- Phiên bản kế hoạch: 1.0 — 09/12/2026.
- Trạng thái 24/12/2026: đã có frontend và chủ dự án xác nhận upload; chốt Render/Docker + Supabase/PostgreSQL. Đang chuẩn bị schema/cấu hình; chưa nghiệm thu API và tích hợp.
- Lịch sử 09/12/2026: Phase 00–03 đã hoàn thành và nghiệm thu nội bộ; MM-028 (deploy InfinityFree) **BLOCKED** vì chưa có quyền hosting; Phase 04–07 chưa triển khai.
- Quy tắc đi kèm: `PLANING-003-PROJECT-RULES.md`.

## 1. Mục tiêu và phạm vi

Website PHP thuần, HTML/CSS/JS, Bootstrap 3 và giao diện tiếng Việt; triển khai trên InfinityFree. Java cung cấp RESTful API và là nơi xử lý nghiệp vụ, xác thực, phân quyền, tính lương, truy cập PostgreSQL. Định hướng backend: Spring Boot, Maven, Render; xác nhận phiên bản và hạ tầng trước khi thực hiện. CSDL PostgreSQL, quản trị bằng Supabase Dashboard theo quyết định ngày 24/12/2026. Chấm công nhập thủ công. Sáu vai trò: ADMIN, HR, KE_TOAN, TO_TRUONG, KCS, NHAN_VIEN. Bốn nhóm tính lương và 13 khoản mục theo đặc tả gốc được giữ lại.

Nguồn đối chiếu: `Thiết kế sơ đồ Use-case.md`, `Đặc tả Công thức Tính lương.md`, `Thiết kế CSDL.md`, `Roadmap Triển khai.md`. Giữ nguyên bản gốc khi phân loại; cập nhật có ghi nhận thay đổi. Roadmap cũ là đề xuất, không dùng để khởi tạo Thymeleaf hoặc Bootstrap 5; PostgreSQL đã được chốt ngày 24/12/2026.

## 2. Cách sử dụng checklist

- `[ ]` chưa hoàn thành, `[x]` hoàn thành có minh chứng. Ghi trạng thái IN_PROGRESS hoặc BLOCKED bằng ghi chú nếu cần. Mỗi ID là cố định, không tái sử dụng.
- Hoàn thành từng giai đoạn theo tiêu chí nghiệm thu; ghi báo cáo, kết quả kiểm thử và vướng mắc trong `docs/`. Không đánh dấu đạt khi chỉ mới viết mã hoặc chưa kiểm tra.
- Đợt triển khai đầu chỉ thực hiện Phase 00–03. Dừng ở mốc nghiệm thu website để chủ dự án xem xét; chưa tự triển khai Phase 04–07 hoặc mua/đổi hosting.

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
- [ ] MM-028 Deploy website demo qua HTTPS và smoke test. — **IN_PROGRESS (24/12/2026):** chủ dự án xác nhận đã upload thành công tại https://kquoc-project.free.je/maymac/; chờ xác minh HTTPS và smoke test bản cập nhật API. Không còn vướng quyền hosting; hướng dẫn thủ công tại GUIDES-003.
- [x] MM-029 Lập báo cáo giai đoạn, danh sách lỗi, kết quả kiểm thử, URL nếu đã xác minh, các giới hạn mock, hướng dẫn demo; cập nhật README và checklist.

**Mốc dừng 1:** Chủ dự án nghiệm thu giao diện. Phase 00–03 không yêu cầu Java hoặc MySQL hoạt động. Không tự động chuyển sang phase tiếp theo.

## Phase 04 — Hoàn thiện thiết kế và CSDL (đã chốt hướng, đang chuẩn bị)

- [ ] MM-030 Đối chiếu toàn bộ 20 bảng, Use-case và công thức; chốt các quyết định mở ở mục 5 với chủ dự án.
- [ ] MM-031 Cập nhật ERD/từ điển dữ liệu, kiểu MySQL, UTF-8, PK/FK/UNIQUE, ràng buộc chấm công/sản lượng/phiếu lương, mã T1–K4, chính sách hiệu lực và snapshot.
- [ ] MM-032 Tạo schema.sql và seed theo PostgreSQL/Supabase đã chốt. — **IN_PROGRESS (24/12/2026):** đã có supabase/schema.sql (21 bảng), seed.sql không chứa mẫu, kiểm tra cú pháp SQL/PLpgSQL; chờ nhập mới và chạy supabase/tests/schema-check.sql trên DB kiểm thử. Không coi soạn SQL là bằng chứng Render kết nối thành công.
- [ ] MM-033 Kiểm thử khóa ngoại, dữ liệu trùng, nhập lại theo hướng dẫn; tài liệu hóa sao lưu/phục hồi trước thay đổi dữ liệu.

**Nghiệm thu:** Schema hợp lệ, dữ liệu demo nhất quán, thử được trên MySQL; các nghiệp vụ chưa đủ đặc tả được chốt hoặc ghi rõ BLOCKED.

## Phase 05 — Java RESTful API (chờ duyệt)

- [ ] MM-034 Chốt JDK, Spring Boot, Maven và thư viện; thử kết nối MySQL local. Thiết kế class diagram và hợp đồng API theo giao diện đã nghiệm thu, phiên bản /api/v1 đề xuất.
- [ ] MM-035 Tạo model NhanVien trừu tượng và 4 lớp con, JPA JOINED hoặc phương án tương đương được duyệt; tách vai trò khỏi nhóm lương; model các bảng nghiệp vụ, DTO, repository và service.
- [ ] MM-036 Xác thực, mật khẩu hash, phân quyền backend (6 vai trò, theo bản ghi), kiểm tra tài khoản khóa, xử lý lỗi và validation. Chốt cơ chế token/session trước tích hợp; không expose hash hay secret.
- [ ] MM-037 API tổ chức, nhân sự, tài khoản, phụ cấp và chính sách; API mã hàng, công đoạn, sản lượng, KCS và đơn từ/chấm công thủ công; kiểm soát điều kiện khóa dữ liệu và trạng thái.
- [ ] MM-038 Payroll Engine: Template Method 13 khoản, đa hình 4 nhóm, Factory, Strategy, State; Observer cảnh báo KCS nếu hữu ích. Dùng BigDecimal, làm tròn theo chính sách đã duyệt; không hard-code chính sách chưa xác minh. Chỉ tính khi đủ dữ liệu, không nhân đôi phiếu; ghi bản nháp và 13 dòng trong giao dịch, chốt snapshot bất biến.
- [ ] MM-039 API tra cứu cá nhân, bảng lương, phiếu lương, báo cáo; xuất/in PDF hoặc Excel bổ sung nếu được duyệt.
- [ ] MM-040 Unit test từng công thức đã duyệt, test hỗn hợp 4 nhóm, sai tổng KCS, phiếu chưa nghiệm thu, phụ cấp không hiệu lực, công/OT/đơn chưa duyệt, chạy lặp, khóa kỳ, truy cập trái quyền và lỗi giao dịch; dùng fixture có kết quả kiểm tra độc lập.

**Nghiệm thu:** Backend chạy local và REST API trả dữ liệu đúng; bộ test đạt các trường hợp bắt buộc; không chấp nhận kết quả công thức chưa xác minh như tính lương thật.

## Phase 06 — Tích hợp và triển khai (đã chốt hosting, chưa kiểm thử)

- [ ] MM-041 Xác minh phương án Render/Docker – Supabase/PostgreSQL đã được chủ dự án chốt ngày 24/12/2026. Chờ kết nối JDBC thực tế; không dùng MySQL InfinityFree hoặc PHP proxy.
- [ ] MM-042 Kiểm tra kết nối JDBC/TLS từ backend tới DB đã được duyệt; cấu hình secret bằng biến môi trường, HTTPS, CORS đúng origin website và xử lý xác thực. Deploy Render chỉ khi có quyền; kiểm tra health và log.
- [ ] MM-043 Chuyển API client sang API thật theo module; giữ mock độc lập cho demo, không âm thầm fallback từ API lỗi sang mock. Kiểm tra lỗi 401/403, hết phiên, timeout, lỗi server và dữ liệu thực.
- [ ] MM-044 Kiểm thử end-to-end qua URL website: đăng nhập 6 vai trò, HR/TT nhập công, TT nhập sản lượng, KCS duyệt, kế toán chốt lương, nhân viên xem phiếu cá nhân; kiểm tra tính toàn vẹn DB, không phát sinh dữ liệu trùng.

**Nghiệm thu:** Chỉ báo hoàn thành tích hợp khi đã kiểm thử thực tế qua cả ba tầng; nếu hạ tầng chưa khả thi, ghi giới hạn và không báo hệ thống production hoàn chỉnh.

## Phase 07 — Nghiệm thu đồ án (chờ duyệt)

- [ ] MM-045 Rà soát UC01–UC13 đã cập nhật, ma trận quyền, test nghiệp vụ, bảo mật, giao diện, deploy; xử lý lỗi nghiêm trọng.
- [ ] MM-046 Hoàn thiện UML Use-case, Class, Sequence/State cho KCS và tính lương, ERD, đặc tả API, hướng dẫn setup/deploy/sử dụng, báo cáo test.
- [ ] MM-047 Chuẩn bị kịch bản demo 4 nhóm nhân viên/6 vai trò, 13 khoản mục, bằng chứng kế thừa/đa hình/patterns và các giới hạn mô hình học thuật.
- [ ] MM-048 Cập nhật README, checklist, báo cáo cuối, danh sách lỗi còn mở; bàn giao mã nguồn, schema/seed, hướng dẫn phục hồi và URL đã xác minh nếu có.

**Nghiệm thu:** Chủ dự án xác nhận các chức năng, kiểm thử và tài liệu; công bố rõ nội dung chưa triển khai.

## 5. Quyết định mở — không tự suy diễn

| Mã | Nội dung | Hướng xử lý / thời điểm |
|---|---|---|
| D01 | Render kết nối MySQL InfinityFree | Chưa chốt; giới hạn remote MySQL: https://forum.infinityfree.com/t/connecting-to-mysql-from-an-external-application/49339 ; quyết định trước triển khai cloud |
| D02 | JDK, Spring Boot, Maven, cơ chế xác thực | Đề xuất Spring Boot + Maven; chốt trước Phase 05 |
| D03 | Enum khác nhau: HIEU_LUC/DANG_HUONG, DI_TRE/DI_MUON, DA_CHOT/DA_KHOA | Đề xuất giữ DANG_HUONG, DI_MUON; kỳ lương DA_KHOA, phiếu lương DA_CHOT; cập nhật đồng bộ trước tạo schema |
| D04 | Mã khoản mục, nhóm thu nhập/khấu trừ, phân bổ tổng T5 | Chốt mã T1..T9/K1..K4, hai nhóm và cách cộng tổng; đặc tả công thức và từ điển CSDL không hoàn toàn đồng nhất |
| D05 | Thông tin người phụ thuộc, mức đóng BH, hợp đồng, hiệu lực phụ cấp/chính sách, chuyển chuyền, khóa công | Bổ sung tối thiểu sau rà soát ERD, không giữ cứng số bảng nếu cần thay đổi |
| D06 | T3, T4, T5, T6, T8, K1–K4: công thức chưa đủ, đơn giá giờ, OT may khoán, thâm niên, công thực tế và công hưởng lương | Chốt công thức/nguồn/tham số và làm tròn; kiểm tra quy định áp dụng từng kỳ. Không tự phạt tiền đi trễ, tự khấu trừ hỏng hoặc mặc định miễn thuế/BH. Dùng dữ liệu mẫu có nhãn giả định cho UI |
| D07 | KCS trả sửa, đơn giá thay đổi và dữ liệu kỳ chốt | Chốt cách giữ lịch sử và chống đếm lặp; chỉ phiếu đủ điều kiện mới vào lương |
| D08 | Quyền HR/TT nhập công, duyệt đơn ngoài chuyền, quyền Admin và tài khoản không gắn nhân viên | Ma trận đề xuất trong quy tắc; xác nhận chi tiết trước API, UI mô phỏng trước |
| D09 | PDF/Excel và deadline | In trình duyệt trước; chưa chốt yêu cầu xuất tệp nâng cao và ngày nộp |

## 6. Nguồn và lưu ý

Đặc tả gốc là cơ sở nghiệp vụ, không phải chứng nhận pháp lý. Bảng minh họa 4 nhân viên trong đặc tả công thức là fixture tham khảo, không được dùng làm chuẩn kiểm thử pháp lý khi chưa xác minh độc lập. Giai đoạn đầu không yêu cầu xây dựng code backend, truy cập tài khoản hosting hay thay đổi dữ liệu thật.
