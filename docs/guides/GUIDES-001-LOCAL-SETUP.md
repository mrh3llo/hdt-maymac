# CHẠY LOCAL

Frontend PHP 8+, chạy từ gốc dự án:

~~~powershell
php -S 127.0.0.1:8080 -t frontend
~~~

Mở http://127.0.0.1:8080/login.php. Đã bỏ mock và tài khoản mẫu; cần API thật để đăng nhập. frontend/config/config.js cần URL API HTTPS.

Backend: Java 17, Maven, PostgreSQL. Cài supabase/schema.sql trên database trống; điền các khóa DB_* theo .env.example vào .env ở gốc, rồi chạy mvn test, mvn spring-boot:run. Spring Boot tự đọc .env tại thư mục chạy; biến môi trường được ưu tiên. Giữ nguyên .env riêng hiện có.

Tích hợp cloud và giới hạn API: [GUIDES-003](GUIDES-003-RENDER-SUPABASE-DEPLOY.md). CORS cần cho phép đúng origin local khi thử local; không thay origin production bằng wildcard.
