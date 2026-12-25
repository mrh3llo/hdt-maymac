# TRIỂN KHAI THỦ CÔNG — INFINITYFREE, RENDER, SUPABASE

Cập nhật 24/12/2026. Website: https://kquoc-project.free.je/maymac/
Repository đích: https://github.com/mrh3llo/web-hdt-maymac

## 1. Đường dẫn và kiến trúc

- Upload nội dung frontend/ vào **htdocs/maymac/**. Các web khác giữ nguyên thư mục của chúng.
- BASE_URL của giao diện tự nhận /maymac khi chạy trang login hoặc pages/*.php; không cần đổi domain hay di chuyển lên htdocs gốc.
- API Java chạy Docker trên Render, database PostgreSQL nằm ở Supabase.
- API_BASE_URL trong frontend/config/config.js phải là https://TEN_DICH_VU.onrender.com/api/v1, không thêm /maymac.
- Origin CORS là https://kquoc-project.free.je, không chứa đường dẫn. Quyền truy cập API vẫn được Java kiểm tra; origin này bao gồm các web khác trên cùng domain, cần giữ các web cùng origin đáng tin cậy.

API xác thực/CRUD/CORS/session vẫn chưa hoàn thiện theo SPECIFICATIONS-003. Upload mã hoặc container khởi động chưa chứng minh luồng đăng nhập/nghiệp vụ đã chạy.

## 2. Xóa bảng cũ rồi cài schema mới

Nếu database hiện có dữ liệu cần giữ, xuất backup trước và kiểm tra bản sao lưu. **supabase/delete-database.sql xóa cả dữ liệu thật nếu nằm trong các bảng MayMac; không tự nhận biết demo.**

Thực hiện thủ công trong Supabase SQL Editor:

1. Xác nhận đúng project/database.
2. Mở và chạy toàn bộ supabase/delete-database.sql. Script chỉ nêu 21 bảng MayMac và các function/sequence của chúng trong public; không xóa public, auth, storage, extension hoặc role. RESTRICT khiến script dừng/rollback khi có phụ thuộc từ web khác; không đổi sang CASCADE để ép chạy.
3. Nếu có lỗi, rollback transaction còn mở trước khi sửa và chạy lại; không tiếp tục schema trên giao dịch lỗi.
4. Khi xóa thành công, chạy toàn bộ supabase/schema.sql để cài mới.
5. Trên DB kiểm thử, chạy supabase/tests/schema-check.sql; script rollback dữ liệu thử.
6. Kiểm tra có 21 bảng, RLS bật, không có tài khoản/nhân viên/phiếu mẫu.

Không tự chạy script xóa khi ứng dụng khởi động hoặc deploy. Không dùng lại migrations 20261126000000 cũ: giữ để truy vết, không phải lộ trình cài mới.

Schema tạo role payroll_backend ở trạng thái NOLOGIN. Để dùng role dịch vụ riêng, đặt mật khẩu mạnh trong SQL Editor:

~~~sql
alter role payroll_backend login password 'TU_DIEN_MAT_KHAU_RIENG';
grant connect on database postgres to payroll_backend;
~~~

Dùng role dịch vụ giới hạn quyền cho ứng dụng khi vận hành. Không đưa tài khoản quản trị DB, secret key, mật khẩu vào frontend hoặc Git.

## 3. Cấu trúc .env hiện tại đã được hỗ trợ

Java đọc cùng tên biến DB_* bạn đang dùng cho PHP:

| Khóa | Ý nghĩa |
|---|---|
| DB_HOST | Host chính xác lấy từ Supabase Connect |
| DB_PORT | Cổng từ Connect; mặc định 5432 |
| DB_DATABASE | Database; mặc định postgres |
| DB_USERNAME | Role đăng nhập DB; pooler thường có hậu tố .PROJECT_REF |
| DB_PASSWORD | Mật khẩu role DB; bắt buộc |
| DB_SSLMODE | Giữ require hoặc thiết lập SSL đã xác minh; mặc định require |

Spring Boot tạo JDBC URL từ các khóa này. Các biến môi trường thật SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, SPRING_DATASOURCE_PASSWORD được Spring ưu tiên trực tiếp; không cần lặp lại DB_* khi dùng đủ ba biến này. Trong file .env dạng properties, URL tùy chỉnh dùng tên spring.datasource.url, spring.datasource.username, spring.datasource.password.

Local: chạy Java từ gốc repository; application.properties nhập .env bằng tính năng config import của Spring. File dùng cú pháp Java properties: giá trị thô không bọc dấu nháy, không comment cuối dòng; dấu backslash viết thành hai backslash. Biến môi trường tiến trình ưu tiên hơn giá trị trong file. .env riêng được giữ nguyên, không đưa lên Git hay Docker image.

SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY, SUPABASE_SECRET_KEY không cần cho kết nối JDBC. Java hiện không gọi Supabase Auth/Data API bằng các khóa này. Không thêm chúng vào Render nếu backend chưa sử dụng.

Kiểm tra trong phiên: các khóa DB bắt buộc đều có giá trị. JDBC thử SELECT chỉ đọc bị UnknownHostException / SQLSTATE 08001; chưa xác minh được mật khẩu hay quyền. Kiểm tra DNS bổ sung: GitHub và SUPABASE_URL phân giải được, riêng DB_HOST trả ENOTFOUND. Cần kiểm tra/sửa endpoint DB, không kết luận mật khẩu sai. Kiểm tra lại hostname bằng Connect; nếu direct host cần IPv6 mà môi trường không hỗ trợ, dùng **Session pooler** và đúng username/port của project. Không tự chuyển sang transaction pooler 6543 hoặc đoán hostname.

## 4. Kiểm tra JDBC thủ công

Dự án có scripts/CheckDatabase.java, dùng driver PostgreSQL đã có của dự án. Chạy từ gốc với Java 17+ và đường dẫn tới driver JAR:

~~~powershell
java --class-path "DUONG_DAN/postgresql-42.7.4.jar" scripts/CheckDatabase.java
~~~

Script đọc .env và biến môi trường với cùng quy tắc như cấu hình trên, chỉ SELECT thông tin kết nối/số bảng lõi, không tạo/xóa/sửa dữ liệu. Không in mật khẩu/URL/username. Kết quả CONNECTED mới xác nhận kết nối; số bảng 0/3 trước khi cài schema vẫn là kết nối thành công. Không diễn giải lỗi DNS thành mật khẩu sai.

## 5. GitHub và Render

Lỗi build trong hdv-maymac-deploy.log và cách deploy lại: [GUIDES-004](GUIDES-004-RENDER-BUILD-TROUBLESHOOTING.md).

Repository đích đã cấu hình origin. .env, .env.*, logs và target bị ignore; .env.example chỉ chứa placeholder. Nếu push bị chặn, chạy ở máy có kết nối GitHub:

~~~powershell
git status
git add .
git commit -m "Prepare Render deployment and database reset"
git push -u origin main
~~~

Phiên agent hiện không ghi được .git/index.lock nên chưa tạo commit; kết nối Git HTTPS cũng bị lỗi. Thực hiện các lệnh trên trong môi trường máy của bạn hoặc kết nối plugin GitHub có quyền ghi. Nếu Git yêu cầu tên tác giả, đặt git config user.name theo tài khoản của bạn; email đã có cấu hình. Nếu đã có commit cục bộ thì chỉ cần push. Nếu remote đã có lịch sử khác, fetch và hợp nhất có kiểm tra trước; không force push hay ghi đè lịch sử remote.

Render:

1. New Web Service → chọn repository → runtime **Docker**.
2. Dockerfile path: ./Dockerfile. Build context/root directory: thư mục gốc repository.
3. Trong Environment, thêm DB_HOST, DB_PORT, DB_DATABASE, DB_USERNAME, DB_PASSWORD, DB_SSLMODE bằng giá trị đúng từ .env/Connect. Có thể dùng Import from .env nhưng chỉ nhập các biến JDBC cần thiết, không nhập secret API key không dùng.
4. Đặt SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=5 nếu dùng pool nhỏ. Render cấp PORT, Java đọc PORT và mặc định 8080.
5. Không upload file .env. Không chạy delete-database.sql/seed tự động trong build.
6. Deploy. Docker build chạy mvn clean verify; runtime chạy JAR Java 17, Hibernate ddl-auto=validate. Đọc log JDBC/validate, không đổi sang create/update để lách lỗi.
7. Chưa có health endpoint công khai riêng; không cấu hình URL đăng nhập/401 làm health check thành công.
8. Lấy URL Render và hoàn thiện/kiểm thử các endpoint trong SPECIFICATIONS-003 trước khi nối frontend.

CORS cần allow credentials và đúng origin https://kquoc-project.free.je. Với session cross-site, cookie HttpOnly/Secure/SameSite=None và CSRF phải triển khai server; kiểm thử trình duyệt chặn cookie bên thứ ba trước vận hành.

## 6. Upload frontend

Sau khi API tương thích đã hoạt động:

1. Điền URL Render vào frontend/config/config.js.
2. Sao lưu riêng htdocs/maymac/.
3. Upload nội dung frontend/ vào htdocs/maymac/, gồm .htaccess.
4. Xóa riêng htdocs/maymac/mock/ cũ; upload đè không tự xóa file. Giữ nguyên các web khác trong htdocs.
5. Không đưa .env, SQL, backend, docs, logs, target hoặc .git vào hosting PHP.
6. Kiểm tra /maymac/login.php, asset và điều hướng vẫn có tiền tố /maymac; mock/data.json phải 403/404.
7. Kiểm thử API/DB và sáu vai trò trước nghiệm thu. Hiện chưa có tài khoản website mặc định; role DB không dùng để đăng nhập web.

## 7. Tài liệu tham khảo

[Supabase PostgreSQL](https://supabase.com/docs/guides/database/connecting-to-postgres),
[Supabase RLS](https://supabase.com/docs/guides/database/postgres/row-level-security),
[Render Docker](https://render.com/docs/docker).

Phiên này không truy cập được tài liệu web, GitHub hoặc hostname DB từ môi trường hiện tại. Giá trị kết nối thực phải lấy từ project của bạn. Chưa chạy script xóa, chưa deploy Render.
