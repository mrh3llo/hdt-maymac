# SỬA LỖI BUILD RENDER — 25/12/2026

## Chẩn đoán

hdv-maymac-deploy.log ghi build thất bại ở Dockerfile: RUN mvn -B clean verify. 8 test chạy, 2 lỗi trong DatabaseConfigurationTest; 5 test payroll đạt. Chưa đến giai đoạn khởi động/JDBC.

1. Test SPRING_DATASOURCE_* dùng Map thường với key uppercase nên không mô phỏng đúng môi trường Render. Fallback lồng nhau trong application.properties còn khiến Spring cố phân giải DB_HOST khi đọc thuộc tính. .env riêng ở gốc dự án đã che tình huống thiếu DB_* trên máy local.
2. POM dùng scripts/CheckDatabase.java làm test resource nhưng Dockerfile chưa copy scripts/. Resource null dẫn đến NullPointerException ở Files.copy.

## Bản sửa

- Dockerfile: COPY scripts ./scripts trước verify, giữ nguyên bước chạy test.
- application.properties: DB_* là cấu hình cơ sở; biến môi trường SPRING_DATASOURCE_* ghi đè trực tiếp theo Spring, bỏ fallback lồng nhau.
- DatabaseConfigurationTest: mô phỏng SystemEnvironmentPropertySource, kiểm tra cả URL/user/password, không phụ thuộc biến DB của máy; thêm trường hợp thiếu cấu hình vẫn phải báo lỗi; resource thiếu có thông báo kiểm tra rõ ràng.
- Maven Surefire chạy trong target/ để không nhập .env riêng ở gốc.
- README, GUIDES-003 và GUIDES-004 cập nhật cách cấu hình và deploy lại. Không sửa .env, schema, dữ liệu hoặc nghiệp vụ lương.

## Kiểm chứng

- Maven offline test trên Java 27, release 17: 9 test đạt, 0 lỗi/skip (4 cấu hình + 5 payroll).
- git diff --check không có lỗi whitespace.
- Maven verify đã chạy qua 9 test nhưng dừng ở maven-jar-plugin: thiếu org/codehaus/plexus/archiver/FileSet trong runtime/cache Maven lấy từ Eclipse. Không sửa dependency dự án để lách thiếu hụt của môi trường này.
- Không chạy được Docker build vì Docker daemon chưa hoạt động; chưa xác minh image Java 17 hoặc Render runtime.
- Chưa thử JDBC/DB thật trong phiên sửa build này; log người dùng cung cấp chỉ thể hiện lỗi build/test.

## Triển khai

Hướng dẫn: docs/guides/GUIDES-004-RENDER-BUILD-TROUBLESHOOTING.md. Push bản sửa, Render Deploy latest commit; kiểm tra 9 test/BUILD SUCCESS rồi kiểm tra JDBC và Hibernate ở runtime.

Repository đích: https://github.com/mrh3llo/web-hdt-maymac.git. Kết nối Git HTTPS hiện thất bại; môi trường trước đó chặn ghi .git/index.lock. Không xác nhận push hay deploy thành công nếu chưa có kết quả từ Git/Render.
