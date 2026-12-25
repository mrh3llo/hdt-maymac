# MayMac — Quản lý Nhân sự & Tính lương

Đồ án Xây dựng Phần mềm Hướng đối tượng. Kiến trúc chốt ngày 24/12/2026:

- PHP, Bootstrap 3 trên InfinityFree — https://kquoc-project.free.je/maymac/ (chủ dự án xác nhận đã upload).
- Java 17 / Spring Boot, Docker trên Render.
- PostgreSQL trên Supabase.

Frontend đã gỡ nhãn trình diễn, tài khoản và dữ liệu mẫu; chỉ gọi API. **API xác thực/CRUD/CORS/session chưa hoàn thiện; chưa có URL Render và chưa kiểm thử tích hợp thật.** Role database không đăng nhập website được.

## Tệp triển khai

- [Xóa bảng MayMac cũ](supabase/delete-database.sql), chỉ chạy thủ công sau backup.
- [Schema cài mới 21 bảng](supabase/schema.sql), không seed tài khoản/dữ liệu mẫu.
- [Mẫu biến môi trường](.env.example). .env hiện có không bị thay đổi; Spring Boot đọc .env tại thư mục chạy và hỗ trợ DB_HOST/DB_PORT/DB_DATABASE/DB_USERNAME/DB_PASSWORD/DB_SSLMODE.
- [Khắc phục lỗi build Render](docs/guides/GUIDES-004-RENDER-BUILD-TROUBLESHOOTING.md).
- [Hướng dẫn upload thủ công](docs/guides/GUIDES-003-RENDER-SUPABASE-DEPLOY.md).
- [Hợp đồng API cần triển khai](docs/specifications/SPECIFICATIONS-003-API-INTEGRATION.md).
- [Checklist](docs/planing/PLANING-002-DEVELOPMENT-CHECKLIST.md).

Giữ frontend tại htdocs/maymac/; origin CORS là https://kquoc-project.free.je, API URL trỏ tới Render.

Chỉ chạy schema trên database chưa có bảng MayMac. Migrations cũ được giữ để truy vết; không dùng cài mới hoặc chạy script delete trên DB thật.

D11: thu nhập T1–T5, phụ cấp/thưởng T6–T9, khấu trừ K1–K4. Java đã đồng bộ mã khoản, nhóm THU_NHAP/KHAU_TRU và 6 vai trò ADMIN, HR, KE_TOAN, TO_TRUONG, KCS, NHAN_VIEN.

## Kiểm tra

~~~powershell
node tests/frontend-api.test.cjs
mvn test
php tests/frontend-base-path.test.php
~~~

Cú pháp PHP: php -l các tệp frontend. Database: supabase/tests/schema-check.sql trên DB kiểm thử sau schema, rollback dữ liệu test.

Biên bản 09/12 thuộc bản mock, không xác nhận bản API hiện tại. Frontend chạy local bằng php -S 127.0.0.1:8080 -t frontend nhưng cần API để đăng nhập. Đọc hướng dẫn trước khi upload thay bản đang phục vụ.
