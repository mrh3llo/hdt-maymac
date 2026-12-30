# MAYMAC — QUY TẮC PHÁT TRIỂN DỰ ÁN

Cập nhật 29/12/2026: chủ dự án xác nhận đăng nhập hosting thành công. Giữ PHP/Bootstrap 3/JS tại InfinityFree /maymac/, Java 17/Spring Boot 3.3.5/Maven/Docker tại Render và PostgreSQL Supabase. Không nghiệm thu Phase 07. Kết quả phiên này ở REPORTS-013; các báo cáo 009–012 là bằng chứng theo ngày, không dùng trạng thái cũ thay kết quả hiện tại.

Quyết định D20 thay D19 về nguồn nháp: tính lại không ghi khi chốt, đối chiếu tập nhân viên/nhóm, đúng 13 mã khoản mục, nhóm/diễn giải/cơ sở tính/đơn giá/số tiền và bốn tổng; không phụ thuộc nguon_du_lieu. Bản nháp đã lưu khớp với kết quả tính từ đầu vào hợp lệ hiện hành tại thời điểm chốt được kiểm soát. Không khẳng định đầu vào chưa từng thay đổi. Mọi đường ghi dùng khóa advisory transaction PostgreSQL chung, trước khóa hàng kỳ; READ COMMITTED, timeout khóa 5 giây, tối đa 3 transaction cho lỗi transient. Không retry lỗi nghiệp vụ. D18 giữ nguyên toàn bộ.

D21: T4 toàn nhà máy được triển khai theo Q >= D thì M × min(1,C/C_standard), dưới định mức là 0. M=500000 và D=1000 chỉ dành profile kiểm thử frozen-payroll-test/kỳ WF_2026_12; không áp dụng live hoặc tự mở kỳ. Thiếu cấu hình live báo lỗi. D22: phụ cấp và mức hưởng phải phủ trọn kỳ; thay đổi từ kỳ sau, không chia tỷ lệ giữa kỳ hoặc sửa dữ liệu cũ tự động. Trên schema live, Admin không NV không được làm nghiệp vụ cần actor NV; ghi chú công không được lưu phải bị từ chối rõ.

## Quyết định mới — đóng băng CSDL (26/12/2026)

Chủ dự án chốt CSDL hiện tại. Không sửa bảng/cột/kiểu/khóa/index/ràng buộc/trigger/function/RLS/policy/quyền DB; không tạo migration, không đổi role/grant để né lỗi. Không sửa hoặc chạy schema.sql, seed.sql, upgrade-api.sql lên live, không reset/truncate/reseed/ghi đè dữ liệu. SQL hiện có là artifact tham chiếu đóng băng; hash ở REPORTS-010. Chỉ kiểm tra live bằng transaction read-only/catalog; nghiệp vụ bình thường đã được ủy quyền vẫn cho phép, snapshot chốt giữ bất biến. ORM chỉ validate, không create/update. Test ghi chỉ ở database cô lập dùng schema đóng băng. Nếu code cần đối tượng/schema chưa có: BLOCKED, nêu khác biệt và thích nghi code khi đủ an toàn; không tự thay DB. Quyết định này thay mọi hướng dẫn nâng cấp/reset/grant trước đây. Phase 07 chưa được bắt đầu.


> Cập nhật được chủ dự án chốt ngày 24/12/2026: frontend đã upload tại https://kquoc-project.free.je/maymac/; API dùng Render/Docker, CSDL dùng Supabase/PostgreSQL, thay thế định hướng MySQL/InfinityFree cũ. Công thức theo SPECIFICATIONS-001, tổng D11 (T1–T5, T6–T9, K1–K4) và ma trận quyền được chấp thuận cho đồ án. Trạng thái hiện tại xem README và REPORTS-005; nội dung cũ bên dưới được giữ để truy vết, không dùng nhãn mock hoặc MySQL làm cấu hình triển khai mới.


Phiên bản 1.0 — 09/12/2026. Áp dụng cùng `PLANING-002-DEVELOPMENT-CHECKLIST.md`. Phạm vi được thống nhất: website PHP thuần, Bootstrap 3 + CSS tự thiết kế, tiếng Việt, 6 vai trò, chấm công thủ công; Java RESTful API Spring Boot 3.3.5/JDK 17/Maven và PostgreSQL Supabase được triển khai trong Phase 04–06. Những chi tiết kỹ thuật đánh dấu đề xuất hoặc chưa chốt không phải quyết định cuối cùng.

## 1. Quy tắc làm việc của agent

1. Đọc bốn tài liệu gốc, checklist, quy tắc và báo cáo gần nhất trước khi làm việc; kiểm tra hiện trạng Git, không ghi đè thay đổi của người dùng.
2. Chỉ triển khai các công việc thuộc phase được giao. Đợt mock trước giới hạn Phase 00–03 (lịch sử). Theo ủy quyền mới tiếp tục Phase 04–06; dừng trước Phase 07 để chủ dự án nghiệm thu. Không tự thay hosting, công nghệ, công thức, phạm vi hoặc phát sinh chi phí.
3. Khi phát hiện mâu thuẫn giữa các đặc tả, ghi vấn đề, nguồn và đề xuất; hỏi chủ dự án nếu ảnh hưởng nghiệp vụ, quyền hoặc dữ liệu. Không sửa nguồn âm thầm. Quyết định mới đã duyệt được cập nhật vào đặc tả và checklist.
4. Ưu tiên đơn giản, rõ ràng, có thể trình diễn và giải thích cho môn OOP. Không microservices, Redis, message broker, SPA framework, Laravel, Thymeleaf, Bootstrap 5 hay thiết bị chấm công thật nếu chưa được yêu cầu.
5. Không báo hoàn thành khi chưa có bằng chứng kiểm thử. Không giả mạo log, kết quả, URL, quyền truy cập hoặc trạng thái deploy. Khi bị chặn ghi BLOCKED, nguyên nhân, phương án và phần có thể tiếp tục.

## 2. Cấu trúc thư mục thực tế

Frontend ở frontend/ (assets, includes, config, pages). Java ở src/main và src/test, pom.xml/Dockerfile tại gốc; scripts/ chứa kiểm tra kết nối. PostgreSQL ở supabase/ (schema.sql, seed.sql, upgrade-api.sql, tests); migrations cũ chỉ giữ lịch sử. Tài liệu ở docs/ theo quy ước, log/tệp riêng ở logs/ và output ở target/ được ignore. Không chuyển Java sang backend/ hay SQL sang database/ như sơ đồ đề xuất 09/12. Không tạo mock runtime mới hoặc placeholder hàng loạt.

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

Nếu repository đã dùng mã, kiểm tra trước để tránh trùng và cập nhật liên kết; không đổi mã đã cấp vô cớ. Tài liệu API hiện tại `SPECIFICATIONS-003-API-INTEGRATION.md`, Class Diagram `DESIGNS-003-CLASS-DIAGRAM.md`. Ví dụ lỗi `BUGS-001-LOGIN-ERROR.md`; sau khi sửa và retest đạt, thêm `-FIXED` vào cuối tên, giữ ID và lịch sử. Báo cáo có mục tiêu, thay đổi, minh chứng, test, lỗi, trạng thái và việc tiếp theo; không sao chép log dài thay cho phân tích.

## 4. Công nghệ và phân tách trách nhiệm

- PHP chỉ render trang, include layout/thành phần; không SQL, không API PHP, không proxy backend, không xác thực thật hoặc tính lương trong PHP.
- JavaScript xử lý UI, kiểm tra định dạng nhập, giao tiếp API qua `api.js`. Lịch sử mock chỉ phục vụ truy vết; chế độ vận hành hiện tại gọi Java API, không triển khai công thức tiền lương hoặc bảo mật thực sự phía client.
- Java RESTful API là nơi xác thực, kiểm tra quyền, validation, nghiệp vụ và truy cập PostgreSQL. Không để trình duyệt truy cập trực tiếp DB. Framework Spring Boot 3.3.5 + Maven, Java 17.
- Website InfinityFree /maymac/, Java Docker trên Render, PostgreSQL trên Supabase đã được chủ dự án chốt. Không dùng PHP proxy hoặc MySQL InfinityFree.

## 5. Giao diện hiện hành và lịch sử mock

Bootstrap 3 (đề xuất 3.4.1) + CSS tự thiết kế, không AdminLTE hoặc framework UI khác. Toàn bộ nhãn, lỗi, menu, tiêu đề tiếng Việt. Đề xuất màu chủ đạo navy/xanh dương, nền sáng trung tính, bảng rõ ràng, sidebar trái, topbar và nội dung; không cần animation cầu kỳ. Thống nhất nút, spacing, trạng thái, form, bảng, modal. Tiền VNĐ, ngày hiển thị dd/MM/yyyy, dữ liệu API dùng ngày ISO. Responsive, label rõ, thao tác bằng bàn phím, độ tương phản đủ. Dùng lại thành phần, không copy layout giữa trang. Kiểm tra đường dẫn asset khi deploy htdocs.

Frontend vận hành chỉ gọi API tập trung; không có tài khoản/mật khẩu mẫu hoặc nhãn trình diễn. Không mock fallback và không lưu token/nghiệp vụ vào localStorage. Mô phỏng MOCK và nút fixture là lịch sử Phase 01–03, không phải tiêu chí API hiện tại. Nút tính/chốt gọi Java; in trình duyệt giữ nguyên, PDF/Excel nâng cao chưa yêu cầu.

## 6. Phân quyền — ma trận nghiệp vụ đã chốt

Một tài khoản một vai trò; vai trò không đồng nghĩa với nhóm tính lương. Tên quyền nghiệp vụ dùng ADMIN, HR, KE_TOAN, TO_TRUONG, KCS, NHAN_VIEN; backend có thể ánh xạ ROLE_ tương ứng, không dùng ADMIN_HR lẫn với ADMIN. Ma trận đã được chủ dự án chốt; API kiểm tra ở server, giao diện chỉ hỗ trợ sử dụng.

| Vai trò | Quyền chính | Giới hạn |
|---|---|---|
| ADMIN | Quản trị tài khoản, phân quyền, toàn bộ module | Không bỏ qua ràng buộc khóa/chốt, kiểm định, nhật ký hoặc truy cập dữ liệu ngoài nhiệm vụ quản trị |
| HR | Tổ chức, hồ sơ, phụ cấp, công thủ công, khóa bảng công, xử lý đơn theo phạm vi | Không quản trị tài khoản hoặc cấp Admin, không chốt lương |
| KE_TOAN | Mã hàng/đơn giá, tham số, kỳ lương, tính/rà soát/chốt, báo cáo và phiếu lương | Chỉ đọc dữ liệu nhân sự/công/sản lượng cần cho lương; không tự sửa công hoặc nghiệm thu KCS |
| TO_TRUONG | Nhập sản lượng, gửi KCS, nhập công và duyệt đơn trong chuyền được giao | Không quản lý chuyền khác, không tự duyệt đơn, không chốt lương hoặc xem lương người khác |
| KCS | Kiểm định phiếu được giao, trả sửa/xác nhận, xem dữ liệu cần thiết | Không sửa số lượng nhập gốc, không tự tạo phiếu thay tổ trưởng, không xem lương người khác |
| NHAN_VIEN | Hồ sơ cá nhân, công, sản lượng nếu phù hợp, gửi/xem đơn, phiếu lương đã chốt của mình | Không xem hoặc chỉnh dữ liệu người khác, không tự nhập công |

Mọi vai trò có hồ sơ nhân viên được xem thông tin và phiếu lương cá nhân. Dashboard chỉ hiển thị dữ liệu thuộc quyền. HR có thể đọc thông tin lương cơ bản phục vụ hồ sơ, không mặc định được xem toàn bộ phiếu lương chi tiết. Mặc định từ chối quyền chưa định nghĩa. Menu ẩn không thay thế kiểm tra quyền tại Java; kiểm tra cả ID đối tượng và phạm vi chuyền. ADMIN có thể không gắn nhân viên; audit dùng id tài khoản, không tạo nhân viên giả.

## 7. Nghiệp vụ và OOP

Giữ 4 nhóm: MAY_KHOAN, HO_TRO_KCS, TO_TRUONG, VAN_PHONG. Lớp `NhanVien` trừu tượng và các lớp con `CongNhanMayKhoan`, `CongNhanHoTroKCS`, `ToTruongChuyen`, `NhanVienVanPhongKT` (tên Java đề xuất chuẩn hóa). Ánh xạ bảng cha–con 1:1 theo đặc tả. Tên lớp nghiệp vụ tiếng Việt không dấu và lớp kỹ thuật tiếng Anh là đề xuất; package/file kỹ thuật nhất quán. Không chọn công thức bằng chuỗi if/else dài theo loại nhân viên trong PayrollService; Factory có thể phân loại để tạo đúng đối tượng.

Template Method điều phối 13 khoản, hook mặc định 0; Strategy cho chính sách/thuế/thưởng đã duyệt; State kiểm soát phiếu KCS; Factory tạo đúng đối tượng; Observer cho cảnh báo nếu cần. Không tạo pattern chỉ để có tên. Controller mỏng, DTO tách entity, service quản lý transaction, repository truy xuất dữ liệu.

Quy tắc cốt lõi:
- Phiếu KCS: số lượng không âm; đạt + sửa + hỏng = số lượng nhập khi kiểm định; còn hàng sửa thì trả lại; chỉ DA_XAC_NHAN mới được tính lương sản phẩm. Không đếm lặp sản lượng khi kiểm lần hai.
- Chấm công nhập thủ công theo nhân viên/ngày/ca, chống trùng; số công và giờ OT hợp lệ, không tự check-in/out. Tách công thực tế và công hưởng lương khi cần. OT/đơn từ phải duyệt theo quy tắc. Khóa công trước tính lương; không sửa dữ liệu đã khóa trái quy trình.
- Phiếu lương đúng 13 khoản (T1–T9, K1–K4), có mã ổn định, mục không áp dụng bằng 0. Tổng hợp nhất quán với công thức đã duyệt; tiền dùng BigDecimal/DECIMAL, quy tắc làm tròn thống nhất. Mỗi NV/kỳ chỉ một phiếu, bản nháp có thể tính lại có xác nhận, kỳ đã chốt và snapshot không bị sửa trực tiếp. Lưu tổng và chi tiết trong transaction, tránh tính trùng và lưu dở.
- Công thức trong tài liệu nguồn còn mâu thuẫn/thiếu; không mặc định chính sách năm 2026 đã đúng pháp luật. Xác minh thuế, bảo hiểm, thai sản, OT và căn cứ khấu trừ theo kỳ; không tự động phạt tiền đi trễ hay khấu trừ hàng hỏng. Trong mock dùng kết quả minh họa và nhãn giả định; Phase 05 chỉ cài công thức đã được duyệt, các mục khác ghi BLOCKED.

## 8. Cơ sở dữ liệu, API và bảo mật hiện hành

PostgreSQL UTF-8 (NUMERIC, DATE/TIMESTAMP, identity/sequence), SQL tương thích môi trường đã kiểm tra. Giữ tên bảng/cột tiếng Việt không dấu snake_case theo đặc tả. Có PK/FK, UNIQUE, ràng buộc và index cần thiết; không xóa vật lý hồ sơ đang có lịch sử nghiệp vụ. Lịch sử trước đóng băng từng dùng migration/schema + seed; hiện không sửa SQL hoặc chạy các artifact đó lên live. Sao lưu trước thay đổi DB đang có dữ liệu. Seed chỉ chứa dữ liệu giả lập. Không dùng ORM tự động sửa schema production. Dùng truy vấn tham số hóa/JPA.

RESTful API `/api/v1`, JSON, HTTP method/status phù hợp; thống nhất DTO, lỗi và phân trang nếu cần. Không trả hash, secret hoặc thuộc tính nhạy cảm không cần thiết. Hash mật khẩu BCrypt theo cấu hình; xác thực/ủy quyền server, HTTPS, CORS giới hạn đúng origin; chống XSS/CSRF theo cơ chế xác thực, validation backend, không lộ stacktrace. Không dùng `SELECT *`/entity trực tiếp để lộ trường riêng tư. Secret chỉ ở môi trường backend, không ghi vào config.js, mock, log, Git hoặc htdocs. Không tự upload dữ liệu thật lên hosting.

## 9. Kiểm thử và quản lý mã nguồn

Kiểm tra syntax PHP/JS và chức năng trong trình duyệt ở Phase 01–03; Java dùng JUnit và integration test khi được giao. Mỗi lỗi có bước tái hiện, mong đợi/thực tế, nguyên nhân, sửa và retest; chỉ đánh dấu FIXED nếu retest đạt. Test nghiệp vụ gồm 4 nhóm lương, 6 vai trò, truy cập trái quyền, KCS sai tổng, dữ liệu trùng, chốt kỳ, rollback và trường hợp biên theo checklist. Không bỏ test để báo build đạt. Ghi rõ kiểm thử local, mock hay production.

Git: commit theo nội dung có ý nghĩa, không chứa secret hoặc dữ liệu thật; không xóa thay đổi người dùng, không force push hoặc deploy nếu chưa được cho phép. Log lưu `logs/` và ignore khỏi Git; ignore `.env`, build output (`target/`), cache, file tạm và cấu hình IDE cá nhân. Không thêm framework/tool mới nếu không giải quyết nhu cầu cụ thể. Khi upload frontend, chỉ đưa nội dung frontend cần phục vụ website; kiểm tra `.htaccess`, quyền truy cập và HTTPS. Không upload `.git`, tài liệu riêng, SQL, log hay backend vào htdocs.

## 10. Điểm kiểm soát

- Lịch sử sau Phase 03: đã trình diễn mock. Phạm vi mới đã cho phép Phase 04–06; không yêu cầu lại phê duyệt cũ. Phase 07 chờ chủ dự án.
- Trước Phase 04–05: chốt đặc tả đã điều chỉnh, quyền, công thức và mô hình dữ liệu.
- Trước deploy tích hợp: giải quyết D01 trong checklist, xác minh kết nối thật; không tuyên bố hoàn thành nếu PostgreSQL/Supabase chưa truy cập được từ Render.
- Cuối mỗi phase: cập nhật README khi cần, checklist, báo cáo, lỗi và hướng dẫn tương ứng. Không tự đặt deadline khi chưa có thời hạn nộp.

## Bổ sung có hiệu lực 26/12/2026

Cấu trúc thật: pom.xml, Dockerfile, src/ và scripts/ ở gốc; supabase/ chứa schema, seed, upgrade-api.sql và tests/. Không di chuyển sang backend/ hoặc database/ như sơ đồ đề xuất cũ. Frontend không còn mock runtime; lịch sử mock chỉ giữ trong tài liệu/báo cáo. API dùng session/CSRF, không token localStorage. T4 toàn nhà máy theo D21; tham số giả lập chỉ test, live cần duyệt riêng. Không xóa/reset/nâng cấp DB theo D18; chỉ nghiệp vụ được ủy quyền hoặc kiểm tra read-only. .env và log riêng không commit.
