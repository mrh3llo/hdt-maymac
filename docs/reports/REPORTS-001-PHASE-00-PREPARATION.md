# BÁO CÁO PHASE 00 — CHUẨN BỊ DỰ ÁN

- Ngày thực hiện: 09/12/2026.
- Phạm vi: Phase 00 trong `PLANING-002-DEVELOPMENT-CHECKLIST.md` (MM-001 → MM-005).
- Người thực hiện: nhóm phát triển đồ án.
- Trạng thái: **Hoàn thành**.

## 1. Mục tiêu

Đọc và thống nhất tài liệu nguồn, tổ chức lại tài liệu theo quy tắc dự án, cập nhật roadmap theo checklist mới, tạo cấu trúc tối giản và ghi nhận các điểm chưa thống nhất trước khi viết giao diện.

## 2. Công việc đã thực hiện

| Mã | Nội dung | Kết quả |
| :--- | :--- | :--- |
| MM-001 | Đọc tài liệu nguồn, checklist, quy tắc; kiểm tra repository hiện có | Đã đọc 6 tài liệu trong `docs/` và các tệp gốc `README.md`, `pom.xml`, `.gitignore`; ghi nhận skeleton Java/Supabase cũ, không xóa |
| MM-002 | Phân loại tài liệu, cập nhật roadmap 8 phase | Đã chuyển 6 tài liệu vào `docs/designs`, `docs/specifications`, `docs/planing`; viết lại `PLANING-001-ROADMAP.md` phiên bản 2.0 |
| MM-003 | Khởi tạo cấu trúc tối giản, README, .gitignore | Đã tạo cây thư mục `docs/*`, `frontend/*`, `logs/`; cập nhật README và .gitignore |
| MM-004 | Bảng đối chiếu UC01–UC13 với trang, vai trò, dữ liệu giả lập | Đã tạo `SPECIFICATIONS-002-SCREEN-MATRIX.md` với 15 trang, 6 vai trò, hợp đồng dữ liệu mock |
| MM-005 | Ghi điểm chưa thống nhất và đề xuất xử lý | Đã tạo `PLANING-004-OPEN-QUESTIONS.md` với D01–D14 và các quyết định demo |

## 3. Tệp đã tạo, sửa, di chuyển

### Di chuyển / đổi tên

- `Thiết kế sơ đồ Use-case.md` → `docs/designs/DESIGNS-001-USE-CASE.md`
- `Thiết kế CSDL.md` → `docs/designs/DESIGNS-002-DATABASE.md`
- `Đặc tả Công thức Tính lương.md` → `docs/specifications/SPECIFICATIONS-001-PAYROLL-FORMULA.md`
- `Roadmap Triển khai.md` → `docs/planing/PLANING-001-ROADMAP.md` (nội dung viết lại theo 8 phase)
- `PLANING-002-DEVELOPMENT-CHECKLIST.md` → `docs/planing/PLANING-002-DEVELOPMENT-CHECKLIST.md`
- `PLANING-003-PROJECT-RULES.md` → `docs/planing/PLANING-003-PROJECT-RULES.md`

### Tạo mới

- `docs/specifications/SPECIFICATIONS-002-SCREEN-MATRIX.md`
- `docs/planing/PLANING-004-OPEN-QUESTIONS.md`
- `docs/{designs,specifications,planing,bugs,reports,guides,testing,assets}/`
- `logs/`
- Cập nhật `README.md`, `.gitignore`.
- Tải thư viện nội bộ: Bootstrap 3.4.1 (CSS/JS/font) và jQuery 1.12.4 vào `frontend/assets/vendor/`.

### Giữ nguyên có chủ đích

- `pom.xml`, `src/`, `supabase/`, `Dockerfile`, `.env` ở thư mục gốc thuộc kế hoạch Spring Boot/Supabase cũ.
- Không xóa, không sửa, không đưa vào phạm vi Phase 00–03; ghi nhận tại D10.

## 4. Kết quả kiểm chứng

- Đủ 6 tài liệu nguồn trong `docs/`, không mất nội dung gốc (các tài liệu đặc tả giữ nguyên nội dung; roadmap được thay thế có ghi chú phiên bản cũ bị thay thế).
- Cây thư mục thống nhất với `PLANING-003-PROJECT-RULES.md`.
- Bảng UC01–UC13 phủ đủ use-case, có ghi chú thay chấm công máy bằng chấm công thủ công và tách nhóm lương khỏi vai trò tài khoản.
- Các điểm chưa thống nhất (D01–D14) có mã, nội dung và hướng xử lý, không tự chốt công thức lương.

## 5. Vấn đề và giới hạn còn lại

- D01 (Render kết nối MySQL InfinityFree) chưa chốt — không thuộc Phase 00–03.
- D11 (cách cộng tổng T1–T5 và T6–T9) đang theo `SPECIFICATIONS-001` mục 2, chờ xác nhận.
- Skeleton backend cũ vẫn nằm ở thư mục gốc; cần quyết định lưu trữ hay xóa ở phase sau.

## 6. Kết luận

Phase 00 đạt tiêu chí nghiệm thu: tài liệu được phân loại, không mất nguồn, phạm vi website và các điểm chưa chốt truy vết được, chưa có nghiệp vụ backend nào được triển khai.
