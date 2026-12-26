# CHẠY LOCAL VÀ KIỂM THỬ POSTGRESQL

> D18: CSDL live đã đóng băng; mọi schema/seed/cấp role trong hướng dẫn này CHỈ cho container test riêng đã xác nhận. Không chạy upgrade-check hoặc init lên live. Không sửa SQL tham chiếu. Cấu hình Java17/runtime và catalog mới xem REPORTS-010/GUIDES-003.

Cập nhật 26/12/2026. Dùng JDK 17, Maven và PHP 8+. PostgreSQL 17 chạy cô lập bằng Docker Desktop. Không dùng .env live cho bộ test tự động.

## 1. Chuẩn bị database kiểm thử

Các lệnh PowerShell chạy tại gốc repository. Nếu đã có container maymac-api-test và tệp logs/postgres-test.env thì giữ mật khẩu cũ, chỉ docker start maymac-api-test; không tạo lại/reset database. Nếu chưa có cả hai:

~~~powershell
New-Item -ItemType Directory -Force logs,target | Out-Null
$testPassword = [guid]::NewGuid().ToString('N')
@("POSTGRES_DB=payroll_test", "POSTGRES_USER=postgres", "POSTGRES_PASSWORD=$testPassword") | Set-Content logs/postgres-test.env -Encoding ascii
docker run --name maymac-api-test -p 127.0.0.1:55432:5432 --env-file logs/postgres-test.env -d postgres:17
~~~

Container này chỉ phục vụ test, không nối volume DB live. Không gửi mật khẩu vào chat hoặc commit. Nếu container tồn tại nhưng không truy cập được, đọc docker ps/inspect (chỉ State.Status và NetworkSettings.Ports); không xóa container để ép chạy.

## 2. Chạy bộ kiểm thử

~~~powershell
Copy-Item logs/postgres-test.env target/postgres-test.env
mvn -Dmaymac.postgres.tests=true test
node tests/frontend-api.test.cjs
php tests/frontend-base-path.test.php
~~~

Test API tạo database mới maymac_api_UUID trên đúng localhost:55432, áp schema/seed/check thực tế, chạy bằng role payroll_backend. Không drop database có sẵn. Test payroll dùng database mới riêng và đầu vào tháng 12; fixture tháng 11 không làm oracle. Bộ test có flag để tránh tự chạm DB khi build Docker; mvn test mặc định KHÔNG chứng minh API/PostgreSQL nếu các lớp tích hợp bị skip. Xem TESTING-002.

Kiểm tra schema/seed riêng trên payroll_test TRỐNG:

~~~powershell
java --class-path "DUONG_DAN/postgresql-42.7.4.jar" scripts/VerifyPostgres.java init
~~~

init dừng nếu database có bảng. Muốn chỉ kiểm tra kết nối chạy cùng lệnh không có init. Script không đọc .env live và chặn đường dẫn delete/reset. Upgrade-check yêu cầu target/schema-before-api.sql là bản schema trước API đã đối chiếu từ Git; tạo database riêng, nâng cấp, kiểm chứng và thử guard chạy lại. Không dùng upgrade-check lên live.

## 3. API và frontend local

Để chạy API trên bộ dữ liệu của payroll_test, cài schema/seed bằng init chỉ khi database trống như trên. Trong terminal API đặt SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:55432/payroll_test, SPRING_DATASOURCE_USERNAME=payroll_backend và SPRING_DATASOURCE_PASSWORD riêng của role đó. Role schema ban đầu NOLOGIN; chủ database kiểm thử cần cấp LOGIN/mật khẩu riêng bằng công cụ quản trị trước. Bộ test tự cấp LOGIN cho role trong container kiểm thử bằng mật khẩu tệp test, không áp dụng trên Supabase. Lệnh dưới giả định đã chạy bộ test và init trên payroll_test trống; nếu không, chủ DB kiểm thử phải cấu hình role trước.

~~~powershell
$testSettings=Get-Content logs/postgres-test.env -Raw | ConvertFrom-StringData
$env:SPRING_DATASOURCE_URL='jdbc:postgresql://127.0.0.1:55432/payroll_test'
$env:SPRING_DATASOURCE_USERNAME='payroll_backend'
$env:SPRING_DATASOURCE_PASSWORD=$testSettings.POSTGRES_PASSWORD
$env:SPRING_PROFILES_ACTIVE='local'
$env:PORT='8081'
mvn spring-boot:run
~~~

Profile local chỉ cho origin http://127.0.0.1:8080 và http://localhost:8080; cookie HttpOnly/SameSite=Lax, không Secure để dùng HTTP localhost. Không bật profile này trên Render.

Giữ /maymac/ khi kiểm tra frontend: tạo bản sao frontend trong target/webroot/maymac/, cấu hình API_BASE_URL của BẢN SAO thành http://127.0.0.1:8081/api/v1 sau khi health thực sự UP. Không commit URL local vào cấu hình production.

~~~powershell
New-Item -ItemType Directory -Force target/webroot/maymac | Out-Null
Copy-Item frontend/* target/webroot/maymac/ -Recurse -Force
php -S 127.0.0.1:8080 -t target/webroot
~~~

Mở http://127.0.0.1:8080/maymac/login.php. Dùng tài khoản kiểm thử GUIDES-005. Đăng nhập sai/khóa phải lỗi; kiểm tra logout và truy cập trực tiếp trang/API trái quyền. Local cùng site không thay kiểm thử cookie cross-site HTTPS production.

## 4. Cấu hình riêng và giới hạn

.env hỗ trợ DB_* hoặc đủ SPRING_DATASOURCE_*; bộ ba uppercase được hỗ trợ cả trong file properties và biến môi trường. Biến môi trường tiến trình ưu tiên. Nếu dùng thuộc tính spring.datasource.url/username/password dạng canonical trong file, không khai báo thêm bộ mâu thuẫn. Không thay hostname theo phỏng đoán hoặc tắt TLS cho Supabase. Xem GUIDES-003 về backup, upgrade, JDBC, Render và upload frontend.

Khi cả API và PHP local đang chạy, dùng node tests/frontend-http.test.cjs để kiểm tra HTTP qua client thật với sáu tài khoản seed. Test này dùng cookie jar Node, không thay kiểm thử trình duyệt.
