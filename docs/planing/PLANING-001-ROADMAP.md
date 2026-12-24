# LỘ TRÌNH TRIỂN KHAI DỰ ÁN

> Cập nhật được chủ dự án chốt ngày 24/12/2026: frontend đã upload tại https://kquoc-project.free.je/maymac/; API dùng Render/Docker, CSDL dùng Supabase/PostgreSQL, thay thế định hướng MySQL/InfinityFree cũ. Công thức theo SPECIFICATIONS-001, tổng D11 (T1–T5, T6–T9, K1–K4) và ma trận quyền được chấp thuận cho đồ án. Trạng thái hiện tại xem README và REPORTS-005; nội dung cũ bên dưới được giữ để truy vết, không dùng nhãn mock hoặc MySQL làm cấu hình triển khai mới.


- **Đề tài:** Hệ thống Quản lý Nhân sự và Tính lương cho Công ty May mặc.
- **Học phần:** Xây dựng Phần mềm Hướng đối tượng.
- **Phiên bản:** 2.0 — 09/12/2026.
- **Trạng thái:** thay thế phiên bản 1.0 (Spring Boot + Thymeleaf + Bootstrap 5 + PostgreSQL/Supabase). Kế hoạch có hiệu lực là `PLANING-002-DEVELOPMENT-CHECKLIST.md`; quy tắc kỹ thuật là `PLANING-003-PROJECT-RULES.md`.
- **Phạm vi đợt này:** Phase 00 – 03 (website PHP với dữ liệu giả lập). Dừng sau nghiệm thu giao diện.

## 1. Công nghệ đã chốt

| Thành phần | Công nghệ |
| :--- | :--- |
| Giao diện | PHP thuần (chỉ render trang, layout, thành phần UI), HTML5, CSS3, JavaScript |
| UI | Bootstrap 3.4.1 + CSS tự thiết kế; jQuery 1.12.4 đi kèm Bootstrap 3 |
| Backend | Java RESTful API (triển khai ở phase sau) |
| CSDL | MySQL, quản trị bằng phpMyAdmin |
| Hosting | Frontend: InfinityFree; Backend: Render |
| Mã nguồn | Git + GitHub |

PHP **không** chứa truy vấn CSDL, API, xác thực thật hay công thức lương. Toàn bộ dữ liệu giai đoạn 00–03 là giả lập.

## 2. Tổng quan 8 phase

| Phase | Trọng tâm | Sản phẩm đầu ra |
| :--- | :--- | :--- |
| 00 | Chuẩn bị dự án: phân loại tài liệu, cấu trúc thư mục, đối chiếu use-case, ghi điểm chưa thống nhất | Tài liệu được tổ chức, roadmap cập nhật, cấu trúc tối giản, bảng đối chiếu UC–trang–vai trò |
| 01 | Nền tảng giao diện: layout, CSS, đăng nhập mô phỏng, dashboard, menu 6 vai trò, API client MOCK/API | Website chạy local bằng PHP, giao diện thống nhất, responsive |
| 02 | Các trang chức năng với dữ liệu giả lập theo ma trận quyền | Đủ trang cho UC01–UC13, 6 vai trò, 4 nhóm lương, phiếu lương 13 khoản |
| 03 | Kiểm thử giao diện, responsive, trạng thái tải/rỗng/lỗi, chuẩn bị triển khai InfinityFree | Báo cáo kiểm thử, hướng dẫn triển khai, bản demo sẵn sàng |
| 04 | Hoàn thiện thiết kế và CSDL MySQL (chờ duyệt) | ERD, từ điển dữ liệu, `schema.sql`, `seed.sql` |
| 05 | Java RESTful API: xác thực, phân quyền, nghiệp vụ, Payroll Engine, unit test (chờ duyệt) | API `/api/v1` chạy local, bộ test nghiệp vụ |
| 06 | Tích hợp và triển khai (chờ quyết định hosting/CSDL) | Website gọi API thật, kiểm thử end-to-end |
| 07 | Nghiệm thu đồ án: UML, báo cáo, kịch bản demo, bàn giao (chờ duyệt) | Hồ sơ đồ án hoàn chỉnh |

Chi tiết công việc, mã hạng mục (MM-001 … MM-048) và tiêu chí nghiệm thu từng phase nằm trong checklist. Roadmap chỉ giữ bức tranh tổng thể để tránh trùng lặp hai nguồn.

## 3. Nguyên tắc triển khai

1. Đi tuần tự Phase 00 → 03; không mở phase sau khi chưa nghiệm thu.
2. Giữ cấu trúc thư mục trong `PLANING-003-PROJECT-RULES.md`; không tạo tệp rỗng không mục đích.
3. Giao diện và dữ liệu demo dùng tiếng Việt, dữ liệu hư cấu, định dạng VNĐ và `dd/MM/yyyy`.
4. Chỉ một API client (`assets/js/api.js`); chế độ MOCK/API chọn trong `config/config.js`. Không âm thầm chuyển từ API lỗi sang MOCK.
5. Phân quyền phía trình duyệt chỉ để trình diễn; không tuyên bố là bảo mật thật.
6. Nút tính lương chỉ đọc kết quả fixture cố định, không cài công thức lương ở PHP/JS.
7. Không triển khai backend Java, không kết nối CSDL thật, không dùng máy chấm công trong đợt này.
8. Điểm chưa thống nhất ghi tại mục 5 của checklist và `PLANING-004-OPEN-QUESTIONS.md`; không tự sửa đặc tả nguồn.

## 4. Rủi ro và phụ thuộc

| Rủi ro | Ảnh hưởng | Hướng xử lý |
| :--- | :--- | :--- |
| Render không kết nối được MySQL của InfinityFree (gói miễn phí chặn remote MySQL) | Không thể triển khai production theo kiến trúc ban đầu | Chốt phương án CSDL/hosting trước Phase 06; không dùng PHP làm proxy |
| Công thức T3, T4, T5, T6, T8, K1–K4 chưa đủ đặc tả và chưa xác minh pháp lý | Không thể cài công thức thật | Phase 02 chỉ hiển thị fixture; Phase 05 cài phần đã duyệt, phần còn lại ghi BLOCKED |
| Enum và mã khoản mục khác nhau giữa các tài liệu | Sai lệch schema/API về sau | Chốt tại Phase 04 theo mã T1–T9, K1–K4 |
| Mã nguồn Spring Boot + Supabase cũ còn trong repository | Nhầm lẫn phạm vi, hai bộ công nghệ song song | Giữ nguyên, không xóa; xem `PLANING-004-OPEN-QUESTIONS.md` |

## 5. Lịch sử thay đổi

- **2.0 — 09/12/2026:** Viết lại theo 8 phase của checklist; chuyển giao diện sang PHP thuần + Bootstrap 3, CSDL MySQL, backend Java REST; bỏ Thymeleaf, Bootstrap 5, Supabase/PostgreSQL khỏi kế hoạch hiện hành. Nội dung chi tiết của phiên bản 1.0 vẫn được tham chiếu qua các tài liệu thiết kế gốc trong `docs/designs/` và `docs/specifications/`.
- **1.0 — 26/11/2026:** Đề xuất ban đầu 6 giai đoạn, Spring Boot + Thymeleaf + Bootstrap 5, Supabase/PostgreSQL. Không còn hiệu lực.
