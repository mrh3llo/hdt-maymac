# TRIỂN KHAI THỦ CÔNG — INFINITYFREE, RENDER, SUPABASE

Cập nhật 26/12/2026. Website: https://kquoc-project.free.je/maymac/
Repository đích: https://github.com/mrh3llo/web-hdt-maymac

## 1. Đường dẫn và kiến trúc

- Upload nội dung frontend/ vào **htdocs/maymac/**. Các web khác giữ nguyên thư mục của chúng.
- BASE_URL của giao diện tự nhận /maymac khi chạy trang login hoặc pages/*.php; không cần đổi domain hay di chuyển lên htdocs gốc.
- API Java chạy Docker trên Render, database PostgreSQL nằm ở Supabase.
- API_BASE_URL trong frontend/config/config.js phải là https://TEN_DICH_VU.onrender.com/api/v1, không thêm /maymac.
- Origin CORS là https://kquoc-project.free.je, không chứa đường dẫn. Quyền truy cập API vẫn được Java kiểm tra; origin này bao gồm các web khác trên cùng domain, cần giữ các web cùng origin đáng tin cậy.

API xác thực/CRUD/CORS/session đã có mã và kiểm thử PostgreSQL local theo SPECIFICATIONS-003; xem TESTING-002. T4 toàn nhà máy có cơ chế nhưng tham số live chưa được duyệt; các giá trị test không được đưa lên Render. Chủ dự án đã xác nhận hosted login. Upload mã hoặc container khởi động chưa chứng minh luồng đăng nhập/nghiệp vụ đã chạy.

## 2. CSDL đã đóng băng — chỉ kiểm tra tương thích

Quyết định D18 ngày 26/12/2026 thay hướng dẫn nâng cấp/reset/grant trước đây. Không chạy schema.sql, seed.sql, upgrade-api.sql, delete-database.sql hoặc migration lên live. Không đổi role/quyền/RLS/trigger/function/ràng buộc để làm API khởi động. Giữ Hibernate ddl-auto=validate. Test ghi chỉ chạy trong DB cô lập với các SQL artifact đóng băng; không dùng live làm đích test.

SHA-256 nguyên trạng của 8 SQL artifact được ghi trong REPORTS-010. Đây là baseline mã nguồn local, chưa phải bằng chứng cấu trúc Supabase live giống local. Xác nhận đúng project trong Dashboard/Connect riêng trước kiểm tra; không gửi URL có credential hoặc mật khẩu vào chat.

Chạy từ thư mục gốc, script dùng cấu hình riêng hiện có và không in URL/mật khẩu:

~~~powershell
java -cp "$env:USERPROFILE/.m2/repository/org/postgresql/postgresql/42.7.4/postgresql-42.7.4.jar" scripts/CheckDatabase.java --catalog *> logs/supabase-readonly-catalog.tsv
~~~

--catalog mở transaction READ ONLY, chỉ đọc catalog: bảng/cột/kiểu/nullability/default checksum, constraint/index, trigger/function checksum, RLS/policy, quyền bảng/schema/sequence. Không đọc tài khoản/mật khẩu/CCCD/phiếu lương hay thay đổi DB. Dòng READ_ONLY on phải có. Log lỗi chỉ SQLSTATE/cause. Không diễn giải log trống/thất bại thành cấu trúc tương thích.

Đối chiếu metadata với logs/local-frozen-catalog.tsv từ DB kiểm thử dùng schema đóng băng. Chỉ xác nhận compatible sau khi có dữ liệu cả hai phía và đối chiếu các đối tượng mà API dùng; khác biệt default/function có thể cần đọc định nghĩa riêng trong công cụ quản trị, không tự sửa. Thiếu bảng/cột/constraint/quyền phải ghi chính xác BLOCKED, hoặc sửa Java tương thích nếu không thay nghiệp vụ/bảo mật. Catalog không tự chứng minh danh tính Supabase project; chủ dự án đối chiếu target Connect/Dashboard, không suy ra chỉ từ bảng có tên MayMac.

Nếu lỗi: phân biệt EACCES/mạng công cụ, DNS, TLS, SQLSTATE28 xác thực, 42501 quyền và 42P01/42703 thiếu đối tượng. Không đoán host, tắt TLS hoặc đổi role/grant. Script nâng cấp từng được thử local trước đóng băng chỉ còn là lịch sử ở REPORTS-009/TESTING-002.

## 3. Cấu trúc .env hiện tại đã được hỗ trợ

Java đọc cùng tên biến DB_* bạn đang dùng cho PHP:

| Khóa | Ý nghĩa |
|---|---|
| DB_HOST | Host chính xác lấy từ Supabase Connect |
| DB_PORT | Cổng từ Connect; mặc định 5432 |
| DB_DATABASE | Database; mặc định postgres |
| DB_USERNAME | Role đăng nhập DB; pooler thường có hậu tố .PROJECT_REF |
| DB_PASSWORD | Mật khẩu role DB; bắt buộc |
| DB_SSLMODE | Cấu hình TLS từ Connect; mặc định cũ require chưa chứng minh kiểm tra chứng thư |

Spring Boot tạo JDBC URL từ các khóa này. Các biến môi trường thật SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, SPRING_DATASOURCE_PASSWORD được Spring ưu tiên trực tiếp; không cần lặp lại DB_* khi dùng đủ ba biến này. Trong file .env dạng properties cũng hỗ trợ đủ bộ SPRING_DATASOURCE_* nhờ placeholder đã bổ sung; có thể dùng spring.datasource.url/username/password, nhưng không khai báo hai bộ mâu thuẫn.

Local: chạy Java từ gốc repository; application.properties nhập .env bằng tính năng config import của Spring. File dùng cú pháp Java properties: giá trị thô không bọc dấu nháy, không comment cuối dòng; dấu backslash viết thành hai backslash. Biến môi trường tiến trình ưu tiên hơn giá trị trong file. .env riêng được giữ nguyên, không đưa lên Git hay Docker image.

SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY, SUPABASE_SECRET_KEY không cần cho kết nối JDBC. Java hiện không gọi Supabase Auth/Data API bằng các khóa này. Không thêm chúng vào Render nếu backend chưa sử dụng.

Kiểm tra 26/12: DB_HOST cũ không phân giải; host trong SPRING_DATASOURCE_URL phân giải IPv4. Script JDBC dùng URL thực tế chỉ SELECT bị SQLSTATE 08001/SocketException trong môi trường công cụ. Chưa xác minh được mật khẩu/quyền/TLS. Đây không còn chỉ là lỗi DNS của endpoint đang ưu tiên. Lấy lại thông số chính xác từ Connect; không đoán hostname hoặc tắt SSL để xử lý. Nếu direct cần IPv6 nhưng runtime không hỗ trợ, chọn Session pooler với đúng port/username của project. Không tự đổi sang transaction pooler 6543.

## 4. Kiểm tra JDBC thủ công

Dự án có scripts/CheckDatabase.java, dùng driver PostgreSQL đã có của dự án. Chạy từ gốc với Java 17+ và đường dẫn tới driver JAR:

~~~powershell
java --class-path "DUONG_DAN/postgresql-42.7.4.jar" scripts/CheckDatabase.java
~~~

Script đọc .env và biến môi trường với cùng quy tắc như cấu hình trên, chỉ SELECT thông tin kết nối/số bảng lõi, không tạo/xóa/sửa dữ liệu. Không in mật khẩu/URL/username. Kết quả CONNECTED mới xác nhận kết nối; số bảng 0/3 trước khi cài schema vẫn là kết nối thành công. Không diễn giải lỗi DNS thành mật khẩu sai.

## 5. GitHub và Render

Lỗi build trong hdv-maymac-deploy.log và cách deploy lại: [GUIDES-004](GUIDES-004-RENDER-BUILD-TROUBLESHOOTING.md).

Repository đích đã cấu hình origin; workflow Git hiện hành và working directory chính xác ở mục10. .env/logs/target phải được loại khỏi commit, không force push hoặc đổi quyền .git để né hạn chế công cụ.

Render:

1. New Web Service → chọn repository → runtime **Docker**.
2. Dockerfile path: ./Dockerfile. Build context/root directory: thư mục gốc repository.
3. Trong Environment, thêm DB_HOST, DB_PORT, DB_DATABASE, DB_USERNAME, DB_PASSWORD, DB_SSLMODE bằng giá trị đúng từ .env/Connect. Có thể dùng Import from .env nhưng chỉ nhập các biến JDBC cần thiết, không nhập secret API key không dùng.
4. Đặt SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=5 nếu dùng pool nhỏ. Render cấp PORT, Java đọc PORT và mặc định 8080.
5. Không upload file .env. Không chạy delete-database.sql/seed tự động trong build.
6. Deploy. Docker build chạy mvn clean verify; runtime chạy JAR Java 17, Hibernate ddl-auto=validate. Đọc log JDBC/validate, không đổi sang create/update để lách lỗi.
7. Health Check Path: /api/v1/health. Chỉ 200 khi DB SELECT thành công; 503 khi lỗi. Không có diagnostic endpoint công khai/secret.
8. URL được chủ dự án cung cấp: https://maymac.onrender.com. Chưa xác minh bản triển khai/health; chỉ điền https://maymac.onrender.com/api/v1 vào frontend sau khi health, login/session/logout và quyền đã được kiểm thử thực tế.

Đặt APP_ALLOWED_ORIGINS đúng origin, không bật profile local trên Render. CORS đã triển khai allow credentials và đúng origin https://kquoc-project.free.je. Với session cross-site, cookie HttpOnly/Secure/SameSite=None và CSRF phải triển khai server; kiểm thử trình duyệt chặn cookie bên thứ ba trước vận hành.

## 6. Upload frontend

Sau khi API tương thích đã hoạt động:

1. Điền URL Render vào frontend/config/config.js.
2. Sao lưu riêng htdocs/maymac/.
3. Upload nội dung frontend/ vào htdocs/maymac/, gồm .htaccess.
4. Xóa riêng htdocs/maymac/mock/ cũ; upload đè không tự xóa file. Giữ nguyên các web khác trong htdocs.
5. Không đưa .env, SQL, backend, docs, logs, target hoặc .git vào hosting PHP.
6. Kiểm tra /maymac/login.php, asset và điều hướng vẫn có tiền tố /maymac; mock/data.json phải 403/404.
7. Kiểm thử API/DB và sáu vai trò trước nghiệm thu. Schema không có tài khoản website mặc định; seed.sql bổ sung 6 tài khoản kiểm thử khi được nạp riêng. API xác thực hiện đã triển khai trong mã, nhưng cần deploy đúng bản trước khi đăng nhập; role DB không dùng để đăng nhập web.

## 7. Tài liệu tham khảo

[Supabase PostgreSQL](https://supabase.com/docs/guides/database/connecting-to-postgres),
[Supabase RLS](https://supabase.com/docs/guides/database/postgres/row-level-security),
[Render Docker](https://render.com/docs/docker).

Phiên này không truy cập được tài liệu web, GitHub hoặc hostname DB từ môi trường hiện tại. Giá trị kết nối thực phải lấy từ project của bạn. Chưa chạy script xóa, chưa deploy Render.

## 8. Kiểm tra sau deploy và điều kiện dừng

1. Build Docker Java 17 phải chạy mvn clean verify; log test mặc định không thay kết quả PostgreSQL tích hợp có flag. Nếu build bị thiếu tài nguyên test, Dockerfile hiện copy cả scripts/ và supabase/.
2. Render log phải báo API khởi động, Hibernate validate đúng schema; health 200. Không đổi ddl-auto sang create/update để lách migration.
3. Từ origin InfinityFree: GET /auth/csrf, POST login với X-CSRF-TOKEN, GET session, POST logout. Xem Network xác nhận JSESSIONID Secure/HttpOnly/SameSite=None được gửi lại; CORS exact origin/credentials/header. Sai mật khẩu 401, thiếu CSRF 403, logout mất quyền.
4. Kiểm thử trực tiếp API sáu vai trò: ngoài chuyền/phiếu người khác bị chặn; tài khoản khóa không vào được; If-Match cũ 409. Không chỉ nhìn nút ẩn.
5. Làm kịch bản công → sản lượng → KCS → đơn → khóa → tính → chốt → phiếu cá nhân trên project kiểm thử. T4 dùng profile test riêng; không đưa tham số giả lập lên live. Kết quả phiên mới ở REPORTS-013.
6. Supabase: xác minh 21 bảng bật RLS, anon/authenticated không được SELECT payroll, không có policy mở; backend login role giới hạn. Không đưa service_role hay DB password vào frontend.
7. Nếu trình duyệt chặn cookie bên thứ ba, lưu bằng chứng không chứa cookie/token; không tắt CSRF/Secure và không tự chuyển sang localStorage. Báo chủ dự án để chọn phương án domain/xác thực nhỏ nhất.

Không chạy delete/seed/upgrade lên live, kể cả thủ công hay build/startup theo D18. Chưa có quyền Render/Supabase/InfinityFree trong phiên nên deploy và hosted E2E còn BLOCKED; URL được cung cấp không phải bằng chứng tích hợp thành công. Các kiểm tra trình duyệt/cookie phải thực hiện sau khi công cụ truy cập hoạt động hoặc chủ dự án làm thủ công.

Trước vận hành phải xác minh chứng thư/hostname TLS theo cấu hình Connect thực tế. Nếu dùng verify-full, cấp CA đúng cho driver qua cấu hình JDBC riêng; không đổi xuống require/disable để né lỗi. Phiên này chưa kiểm chứng TLS live, không cam kết require mặc định đã xác thực chứng thư.

## 9. Khắc phục lỗi ảnh đăng nhập

Thông báo Chưa cấu hình URL API HTTPS xuất hiện từ api.js khi API_BASE_URL trống, trước khi gửi login. Không phải bằng chứng mật khẩu sai hoặc tài khoản seed thiếu. Không điền URL để chỉ làm mất cảnh báo. Trước hết xác minh https://maymac.onrender.com/api/v1/health thực sự trả 200 với JSON status UP, sau đó /auth/csrf/session/logout, revision, DB read-only compatibility và browser cookie/CORS. Chỉ khi đạt mới đặt API_BASE_URL=https://maymac.onrender.com/api/v1 trong frontend/config/config.js và upload tệp này vào htdocs/maymac/config/config.js, không đổi prefix /maymac/. Giữ bí mật ngoài frontend.

Nếu health 401/404, kiểm tra Render có đang chạy revision API mới (bản d214d39 trước API chưa đủ) và deploy bản đã review; không sửa CSDL. Nếu 503, kiểm tra DB/TLS/quyền theo catalog, không đổi ddl-auto/create/update. Nếu công cụ không ra Internet thì chủ dự án chạy curl từ terminal có mạng và lưu status/body trong logs/. Đường dẫn health hoặc HTTP200 homepage riêng không chứng minh đủ CORS/session/browser.

## 10. Lệnh thủ công khi công cụ không có quyền Git/mạng/runtime

Working directory bắt buộc:

~~~powershell
Set-Location -LiteralPath 'D:\.system\documents\School\Xây dựng PM HĐT\Báo cáo Kết thúc môn\maymac-payroll'
~~~

Git được chủ dự án ủy quyền; công cụ .git chỉ đọc nên không tự commit/push hoặc đổi quyền. Chạy terminal của chủ dự án, review thay đổi đã có (gồm SQL trước đóng băng được giữ nguyên hash và xóa frontend.zip có trước):

~~~powershell
git status --short
git diff --check
git diff -- README.md pom.xml docs src/main src/test frontend tests/frontend-api.test.cjs
# Chỉ stage phạm vi đã review; không SQL/.env/logs/target/.gitignore.
git add -- README.md pom.xml docs/planing docs/specifications docs/designs docs/guides docs/testing docs/reports/REPORTS-013-FROZEN-SCHEMA-PAYROLL.md src/main src/test frontend tests/frontend-api.test.cjs
git diff --cached --name-only
git diff --cached --check
git commit -m "Complete frozen-schema payroll reconciliation and isolated T4 tests"
git push origin main
git rev-parse HEAD
~~~

Kiểm tra danh sách staged không có .env, logs/, target/ hoặc secret; không force push. Nếu remote có thay đổi mới, fetch/review/hợp nhất có kiểm tra, không ghi đè lịch sử. Lưu SHA mới và đối chiếu với revision Render thực sự deploy, không dùng d214d39 như revision API mới.

### Java17 và kiểm thử PostgreSQL cô lập

Môi trường công cụ chỉ có JDK27; Docker CLI đã có nhưng bị từ chối quyền pipe. Không đổi quyền để bypass. Cần cài/cấp JDK17 và Maven bằng nguồn chính thức, hoặc cung cấp môi trường Docker. Không đổi Dockerfile sang JDK27 để né bước này. Khi JDK17/Maven đã có, chỉnh JAVA_HOME tới đường dẫn thật, xác nhận java -version in 17. Container maymac-api-test tại localhost:55432 phải chạy; mật khẩu test và role giữ từ bộ test riêng, không dùng .env live.

~~~powershell
$env:JAVA_HOME='DUONG_DAN_THAT_TOI_JDK17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
java -version
mvn -version
mvn clean
New-Item -ItemType Directory -Force target | Out-Null
Copy-Item logs/postgres-test.env target/postgres-test.env
mvn -Dmaymac.postgres.tests=true verify *> logs/java17-postgres-verify.log
~~~

Không clean sau khi copy tệp test vì clean xóa target/. Flag phải chạy cả 18 test PostgreSQL (8 API, 4 compatibility145, 3 scenario/restart bốn nhóm, 1 payroll/concurrency, 2 khóa/retry) và 34 test không DB. Schema145 lấy từ Git d214d39 bất biến, cần checkout có lịch sử đó. Test chỉ tạo database mới trên container riêng, không trỏ live hoặc sửa SQL frozen. Không coi package/compile dưới Java27 là Java17 PASS.

### Docker Java17, chỉ nối database test

Nếu đã có Docker CLI/daemon, build từ revision đã review:

~~~powershell
docker build -t maymac-api:freeze-review . *> logs/docker-java17-build.log
docker run --rm --entrypoint java maymac-api:freeze-review -version *> logs/docker-java17-version.log
docker run --name maymac-java17-freeze -p 127.0.0.1:8081:8080 --env-file logs/java17-isolated.env -d maymac-api:freeze-review
docker logs maymac-java17-freeze *> logs/docker-java17-runtime.log
curl.exe --silent --show-error --max-time 30 http://127.0.0.1:8081/api/v1/health
~~~

logs/java17-isolated.env đã được soạn riêng từ mật khẩu test, không in hoặc gửi nó; Git và Docker context loại logs/. Tệp này dùng profile local và host.docker.internal tới container test, tuyệt đối không nhập lên Render. Nếu container tên đó đã tồn tại hoặc cổng bị dùng, kiểm tra trạng thái, không tự xóa/dừng dữ liệu hoặc tiến trình khác. Khi môi trường không hỗ trợ host.docker.internal, cần chọn mạng test đã xác minh, không đổi hostname DB production để thử.

Docker build mặc định chạy Maven verify/unit; các test PostgreSQL không tự chạy trong image build. Kết quả Docker đó không thay thế lệnh Java17 với flag và không chứng minh Supabase live. Runtime dùng payroll_test tham chiếu151 cột; kiểm chứng cấu trúc145 riêng nằm ở bộ Java17 test có flag.

### Render và frontend sau khi runtime đã đạt

1. Render Dashboard: chọn đúng service maymac, deploy SHA mới vừa push, giữ nguyên secret. Dockerfile/root là gốc repository; health path /api/v1/health. Không cấp grant/đổi role hoặc chạy SQL.
2. Kiểm tra log Java17 startup/Hibernate validate/JDBC/TLS. Với timeout chưa có HTTP, kiểm tra trạng thái service/domain/deploy trên Dashboard; không suy đoán mật khẩu sai hoặc DB cần nâng cấp. Lưu log đã bỏ secrets, SHA và health response.
3. Từ terminal có mạng, kiểm tra health chỉ đọc:

~~~powershell
curl.exe --silent --show-error --max-time 90 https://maymac.onrender.com/api/v1/health -o logs/render-health.json -w "%{http_code}" > logs/render-health-status.txt 2> logs/render-health-error.log
~~~

4. Sau khi có health200/statusUP, đúng SHA, CSRF/auth API hoạt động và catalog live đã review, đặt frontend/config/config.js API_BASE_URL thành https://maymac.onrender.com/api/v1. Upload config này và các frontend đã thay đổi theo git diff vào htdocs/maymac/ (attendance.php, api.js/main.js/payroll.php/requests.php nếu hosting chưa có bản trước). Không upload SQL/logs/backend/.env và không ảnh hưởng web khác.
5. Browser thật: theo Network xác minh CSRF trước login, session ID đổi, cookie HttpOnly/Secure/SameSite=None gửi lại giữa hai site, exact-origin CORS/credentials, logout/hết phiên, 6 vai trò và quyền từng bản ghi, đọc phiếu đã chốt. Không dùng Node cookie jar làm bằng chứng browser. Nếu cookie bị chặn, lưu bằng chứng không chứa token/cookie để chủ dự án quyết định domain/auth nhỏ nhất, không hạ bảo vệ.
6. Không tính/chốt/sửa kỳ live để test. D20 đối chiếu bản nháp không cần dấu nguồn; D21 chưa có tham số live được duyệt, D22 từ chối phụ cấp không trọn kỳ. Chỉ test ghi trên DB cô lập. Phase07 còn chờ.

Giới hạn phân bổ phụ cấp trên schema đóng băng: uq_nvpc_dang_huong là UNIQUE(ma_nv, ma_phu_cap) WHERE trang_thai='DANG_HUONG', không xét khoảng ngày. Vì vậy không thể lập sẵn hai phân bổ đang hưởng cho hai kỳ kế tiếp chỉ bằng thêm bản ghi. API báo lỗi cụ thể, không tự đổi trạng thái/ghi đè phân bổ cũ, không sửa chỉ mục. Phương án chuyển phân bổ hiện hữu sang kỳ sau còn cần quyết định vận hành; không coi giới hạn này là đã giải quyết bằng việc kiểm tra phủ trọn kỳ.

## Kết quả và trở ngại phiên 29/12/2026

52 test mới đạt, gồm18 PostgreSQL; HTTP local API thật/6 vai trò/15 trang đạt. Maven verify chạy52 test đạt nhưng package dừng vì cache offline thiếu POM/dependency maven-jar-plugin3.4.2 (FileSet). Không coi đây là lỗi startup Render hoặc sửa dependency/TLS để né; cần môi trường có cache đầy đủ/mạng tải từ mirror đã duyệt. Công cụ không kết nối được mirror. HTTP local dùng classes đã test, không phải JAR/Docker17.

Khi có JDK17 hoặc Docker có quyền, chạy lại các lệnh verify/build/runtime phía trên, xác nhận commit đang deploy, giữ secret và DB nguyên trạng. Không bật frozen-payroll-test trên Render hoặc đưa M/D giả lập lên live. Hosted login đã được chủ dự án xác nhận; các bước health/revision/sáu vai trò/browser còn cần biên bản riêng.
