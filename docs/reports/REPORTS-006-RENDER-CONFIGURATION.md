# BÁO CÁO CẤU HÌNH RENDER VÀ RESET DATABASE — 24/12/2026

## Đã thực hiện

- Thêm supabase/delete-database.sql: xóa đúng 21 bảng MayMac, function và sequence liên quan trong transaction. Không xóa schema public, auth, storage, extension hoặc role. Mọi DROP dùng RESTRICT để tránh xóa lan sang web khác.
- Script không phân biệt demo/thật; nếu chạy trên bảng có dữ liệu thật thì dữ liệu đó cũng bị xóa. Chỉ chạy thủ công sau backup. Agent không thực thi xóa.
- Spring Boot đọc .env tại thư mục chạy, ánh xạ DB_HOST/DB_PORT/DB_DATABASE/DB_USERNAME/DB_PASSWORD/DB_SSLMODE; hỗ trợ ưu tiên SPRING_DATASOURCE_* và biến môi trường.
- .env riêng giữ nguyên, .env.example được thay bằng placeholder an toàn. SUPABASE API keys không cần cho JDBC.
- Thêm scripts/CheckDatabase.java: đọc cấu hình và thử SELECT, không thay đổi dữ liệu và không in credential.
- Giữ đường dẫn frontend htdocs/maymac/, BASE_URL=/maymac; CORS origin https://kquoc-project.free.je; URL API dùng Render/api/v1.
- Cập nhật README, hướng dẫn local và GUIDES-003. Dockerfile hiện có đã gồm build/test JAR và runtime Java 17.

## Kết quả kiểm tra

- Maven offline test: BUILD SUCCESS, 8 test đạt, 0 lỗi/bỏ qua (5 payroll + 3 cấu hình/JDBC checker).
- node tests/frontend-api.test.cjs: đạt.
- php tests/frontend-base-path.test.php: đạt.
- PostgreSQL parser: script delete hợp lệ, danh sách bảng bằng chính xác 21 CREATE TABLE trong schema.sql, mọi DROP là RESTRICT và chỉ định bảng public.
- Kiểm tra bí mật trước xuất bản: .env được ignore; không tìm thấy giá trị DB_PASSWORD/SUPABASE_SECRET_KEY trong tập tệp nguồn dự định xuất bản.
- Chưa build lại Docker hoặc chạy SQL trên PostgreSQL thật. Các lần compile đầu gặp giới hạn đọc đường dẫn JAR trong sandbox; chạy lại Maven test đã đạt.

## Kết nối CSDL thực

.env có đủ DB_HOST, DB_PORT, DB_DATABASE, DB_USERNAME, DB_PASSWORD, DB_SSLMODE và các API key đã nhập. Không có biến JDBC bắt buộc bị bỏ trống.

Thử JDBC dùng đúng .env: thất bại, SQLSTATE 08001, nguyên nhân UnknownHostException. DNS bổ sung: SUPABASE_URL và github.com phân giải được; riêng DB_HOST trả ENOTFOUND.

Cần cập nhật DB_HOST/DB_PORT/DB_USERNAME từ Supabase Connect (Session pooler nếu cần). Chưa xác minh được mật khẩu, quyền role, bảng hoặc Hibernate validate. Không ghi giá trị riêng vào báo cáo.

## GitHub

Origin đã có: https://github.com/mrh3llo/web-hdt-maymac.git; nhánh local main chưa có commit.

Đã thử git add và commit nhưng không tạo được .git/index.lock do Permission denied. git ls-remote cũng không kết nối được github.com:443. Vì vậy chưa có commit và chưa push; không báo xuất bản thành công.

Đã đề xuất plugin GitHub có khả năng create_blob/tree/commit/update_ref để tiếp tục qua kênh được kết nối. Cần người dùng kết nối và cấp quyền repository. Không yêu cầu nới quyền hay force push; không sửa .git bằng cách khác.

API xác thực/CRUD/CORS/session vẫn chưa hoàn thiện theo SPECIFICATIONS-003; không coi kết quả unit test hoặc Dockerfile là bằng chứng nghiệp vụ vận hành hoàn chỉnh.
