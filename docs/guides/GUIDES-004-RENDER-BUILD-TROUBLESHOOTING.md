# KHẮC PHỤC BUILD RENDER — MAVEN CENTRAL MIRROR

Cập nhật 27/12/2026. Log mới thực tế tên hdt-maymac-deploy.log: bản retry ở commit 0bb149c đã chạy 4 lần, chờ 30/60/120 giây, tổng 336.2 giây nhưng Central vẫn 429. Retry hoạt động đúng; tăng số lần không giải quyết được giới hạn kéo dài. Build chưa tới compile/test/DB.

## Cấu hình có hiệu lực

Dockerfile copy scripts/maven-retry.sh và scripts/maven-settings.xml trước bước prefetch. Maven settings chỉ mirror repository id central qua HTTPS https://maven-central.storage-download.googleapis.com/maven2/; không chứa credential, không mirror toàn bộ repository, không đổi version/dependency/JDK/TLS. Cấu hình có tác dụng cả khi resolve parent POM và plugin/dependency.

Chủ dự án đã tải parent Spring Boot 3.3.5 qua URL mirror, nhận HTTP 200. SHA-256 trùng bản cache hiện có: 4d5c4a18d7704a44ea43fe9c519f1b32986355fdebeb56a8a1733fb7a65fb402. Đây là kiểm chứng một artifact từ terminal chủ dự án, không chứng minh toàn bộ dependency hoặc mạng Render.

Wrapper dùng mirror cho 3 lần đầu, lần 4 dùng Central gốc; chờ 15/30/60 giây, không vô hạn. Chỉ retry429/5xx hoặc timeout/reset/DNS tạm thời khi tải artifact. HTTP 403/404, lỗi certificate/TLS, checksum, cấu hình không rõ, compile và test dừng ngay. Exit code vẫn là lỗi nếu hết giới hạn; không skip test. Log nguồn in Maven: mirror Google hoặc Maven: Central gốc để phân biệt lần thử.

## Kiểm tra trước deploy

~~~sh
sh tests/maven-retry.test.sh
~~~

13 kịch bản dùng Maven/sleep giả: hai phase thành công, recover429, hết giới hạn, fallback 503/timeout, lỗi403, TLS, checksum, cấu hình không rõ,404, compile và test. Kiểm đúng nguồn/tham số/delay/exit code. XML đã parse, mirrorOf chỉ central và HTTPS; hash 8 SQL frozen không đổi. Không dùng số31 Java cũ để báo pipeline mới đạt.

## Push và redeploy

1. Phải đưa scripts/maven-settings.xml mới vào Git cùng Dockerfile/script/test/docs. Dùng git add -A, review staged và commit/push ở terminal có quyền; công cụ .git chỉ đọc. Không force push.
2. Render Manual Deploy → Deploy latest commit, đối chiếu SHA mới. Docker log phải có COPY scripts/maven-retry.sh scripts/maven-settings.xml ./scripts/ và dòng Maven: mirror Google. Nếu chỉ thấy bản retry Central cũ, kiểm tra commit/branch/root directory.
3. Giữ cache; không clear cache hoặc deploy liên tục khi Central còn giới hạn. Theo dõi source id google-maven-central nếu có lỗi download. Nếu mirror chưa có artifact404 hoặc lỗi certificate/checksum, wrapper dừng để chẩn đoán; không hạ TLS hoặc tự đổi version.
4. Khi tải xong, clean verify vẫn phải compile/test/package trên Java17 và build image. Sau đó kiểm tra runtime/Hibernate validate/JDBC/TLS và /api/v1/health. Docker build mặc định không chạy 13 ca PostgreSQL có flag; không gộp unit tests thành hosted E2E.
5. Không sửa DB/SQL/role để xử lý lỗi build. D18/D19 vẫn có hiệu lực; API_BASE_URL chỉ đặt sau khi endpoint thực sự được xác minh.

Chi tiết kiểm chứng và giới hạn: REPORTS-012. Chưa build/redeploy thật từ công cụ; mirror có thể có giới hạn hoặc độ trễ đồng bộ khác theo mạng Render.

## Lịch sử bản retry trước mirror — không dùng làm cấu hình hiện hành

# KHẮC PHỤC LỖI BUILD RENDER

Cập nhật 26/12/2026. Log mới hdv-maymac-deploy.log dừng ở dependency:go-offline: Maven Central trả HTTP 429 khi tải spring-boot-starter-parent:3.3.5. Chưa biên dịch, chạy test hoặc kết nối PostgreSQL. Thông báo parent.relativePath không trỏ local POM là phần chẩn đoán kèm theo, không phải lý do đổi parent/version.

## Bản sửa hiện hành cho HTTP 429

Dockerfile copy scripts/maven-retry.sh trước bước tải dependency và dùng wrapper cho cả dependency:go-offline lẫn clean verify. Wrapper giữ mvn -B -ntp và toàn bộ tham số, chỉ thử lại khi lỗi tải artifact có status code 429; tối đa 4 lần, chờ 30/60/120 giây. Sau giới hạn vẫn trả exit code lỗi, không biến thất bại thành thành công. Lỗi compile/test hoặc HTTP khác không retry. Không mirror mới, không đổi TLS, không đổi dependency/JDK hoặc bỏ test. .gitattributes giữ shell script LF trên Windows/Linux.

Kiểm thử độc lập, không cần Internet/Maven thật:

~~~sh
sh tests/maven-retry.test.sh
~~~

Bảy kịch bản gồm hai phase Maven, phục hồi sau429, hết giới hạn, HTTP404, compile error và test failure dù có dòng429. sleep/Maven giả giúp không chờ thật; đây không phải build Docker hoặc truy cập Central thật. Không dùng kết quả31 test Java cũ thay kiểm chứng bản sửa build này.

## Deploy lại

1. Commit/push Dockerfile, .gitattributes, scripts/maven-retry.sh, test và tài liệu từ working tree đã review. Không force push. Môi trường công cụ .git chỉ đọc, nên bước này chạy ở terminal chủ dự án nếu chưa có quyền ghi.
2. Render chọn Manual Deploy → Deploy latest commit, kiểm tra đúng SHA. Log phải có COPY scripts/maven-retry.sh và RUN sh scripts/maven-retry.sh dependency:go-offline; nếu vẫn chỉ RUN mvn -B dependency:go-offline thì đang build bản cũ.
3. Giữ cache build, không chọn clear cache chỉ để xử lý429: cache trống làm tải lại nhiều dependency. Không chạy nhiều deploy đồng thời/liên tục. Nếu hết 4 lần vẫn 429, dừng và đợi giới hạn phía Central hạ xuống trước khi deploy lại; kiểm tra thông tin nhà cung cấp/Retry-After nếu có. Backoff không bảo đảm khắc phục giới hạn kéo dài ở IP build dùng chung.
4. Khi resolve thành công, Maven vẫn phải chạy clean verify và tạo JAR/image trên Java17. Test PostgreSQL cần flag maymac.postgres.tests=true và database cô lập riêng; Docker build mặc định không chứng minh toàn bộ31 test PostgreSQL đã chạy. Không skip test để lách build.
5. Chỉ sau build mới kiểm tra runtime Java17, Hibernate validate, JDBC/TLS và /api/v1/health. BUILD SUCCESS hoặc homepage200 riêng không chứng minh frontend đã kết nối API/DB. Giữ quy tắc đóng băng D18/D19; không chạy SQL, nâng cấp DB hoặc đổi role/grant khi xử lý lỗi này.

Hướng dẫn runtime/secret/upload /maymac/: GUIDES-003. Chưa chạy Docker/Render redeploy trong phiên công cụ, nên chưa báo lỗi429 đã hết trên hosting.

## Lịch sử lỗi ngày 25/12 — giữ để truy vết

Nội dung dưới đây mô tả log cũ trước HTTP 429. Số9 test và lệnh Dockerfile cũ không phải tiêu chí hiện hành; không làm theo lời khuyên cấu hình đã bị quyết định mới thay thế.

# KHẮC PHỤC LỖI BUILD RENDER

Ngày 25/12/2026. Nguồn: hdv-maymac-deploy.log.

## 1. Hai nguyên nhân

Build dừng ở RUN mvn -B clean verify; chưa đến bước Java kết nối PostgreSQL.

- Could not resolve placeholder 'DB_HOST': fallback SPRING_DATASOURCE_URL trước đây chứa placeholder DB_HOST lồng nhau. Spring phân giải biểu thức này khi test lấy thuộc tính, kể cả khi test đã cung cấp URL đầy đủ bằng một Map thông thường.
- NullPointerException tại Files.copy: Maven lấy CheckDatabase.java làm test resource từ scripts/, nhưng Dockerfile chỉ copy pom.xml và src/. Trong container, resource không tồn tại.

Đây là lỗi build/configuration; log này không chứng minh mật khẩu hay kết nối Supabase sai.

## 2. Bản sửa

- Dockerfile copy thêm scripts/ trước mvn clean verify.
- application.properties dùng trực tiếp các khóa DB_* cho cấu hình dự phòng. Các biến môi trường chuẩn SPRING_DATASOURCE_* được Spring ưu tiên theo cơ chế sẵn có, không dùng fallback lồng nhau.
- Test mô phỏng SystemEnvironmentPropertySource thật cho biến Render, kiểm tra cả URL, username và password khi thiếu toàn bộ DB_*.
- Test chạy với workingDirectory=target để không đọc .env riêng tại gốc repository; test file .env tự tạo dữ liệu giả trong thư mục tạm.
- Có kiểm tra thiếu cấu hình phải thất bại rõ ràng. Không thêm DB giả vào production, không bỏ qua unit test và không copy .env vào image.

## 3. Chọn một cách cấu hình runtime

Cách đang dùng với .env: DB_HOST, DB_PORT, DB_DATABASE, DB_USERNAME, DB_PASSWORD, DB_SSLMODE.

Hoặc nhập trực tiếp trong Render Environment:

~~~text
SPRING_DATASOURCE_URL=jdbc:postgresql://HOST_TU_SUPABASE_CONNECT:5432/postgres?sslmode=require
SPRING_DATASOURCE_USERNAME=ROLE_TU_SUPABASE_CONNECT
SPRING_DATASOURCE_PASSWORD=MAT_KHAU_RIENG
~~~

Với nhóm SPRING_DATASOURCE_* là biến môi trường thật, không cần lặp lại DB_HOST/DB_USERNAME/DB_PASSWORD.

Local: file .env dùng DB_* như .env.example. Nếu cần URL hoàn chỉnh ngay trong file properties .env, dùng các tên chuẩn có dấu chấm: spring.datasource.url, spring.datasource.username, spring.datasource.password. Không coi key uppercase trong file properties là biến môi trường hệ điều hành.

Thông tin riêng chỉ nhập ở .env/Render Environment. Không ghi vào Dockerfile hoặc Git.

## 4. Kiểm tra và deploy lại

~~~powershell
mvn clean verify
docker build -t maymac-payroll .
~~~

Build/test không cần .env thật hay kết nối DB. Dockerfile phải có COPY scripts ./scripts và giữ RUN mvn -B clean verify.

Sau khi commit được push lên GitHub:

1. Render chọn Manual Deploy → Deploy latest commit.
2. Kiểm tra đúng commit mới trong log.
3. Kỳ vọng 9 test, 0 failures/errors/skipped, BUILD SUCCESS và build được image. Nếu vẫn chỉ có 8 test hoặc không có COPY scripts, kiểm tra nhánh/commit và root directory.
4. Sau build, kiểm tra log runtime kết nối JDBC và Hibernate validate. Khi đó mới xử lý lỗi mạng/credential/schema nếu có; không đổi ddl-auto sang create/update.
5. Giữ frontend ở htdocs/maymac/, API URL trỏ Render/api/v1; bản sửa này không thay đường dẫn hosting PHP.

Cập nhật 26/12: Docker Desktop chạy nhưng danh tính công cụ bị từ chối pipe Docker; PostgreSQL container được chủ dự án khởi động thủ công. Chưa build/run image Java 17 bằng Docker trong phiên. Kết quả Maven và giới hạn kiểm chứng được ghi trong REPORTS-007; chưa coi deploy thành công trước khi xác minh Render runtime.

## Bản API thật 26/12/2026

Dockerfile đã copy scripts/ và supabase/ để có tài nguyên kiểm thử, vẫn mvn clean verify, không bỏ test để lách build. Bộ test PostgreSQL cần flag maymac.postgres.tests=true và container riêng, không chạy lên DB live trong image build. Health mới /api/v1/health kiểm tra SELECT 1; 401/403 trang login không phải health thành công. Không nâng cấp schema theo D18; đối chiếu catalog chỉ đọc, sửa ứng dụng nếu tương thích hoặc BLOCKED, không đổi Hibernate sang create/update. Hướng dẫn chuẩn và giới hạn cookie: GUIDES-003.
