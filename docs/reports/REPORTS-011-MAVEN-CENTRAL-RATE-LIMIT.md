# KHẮC PHỤC MAVEN CENTRAL HTTP 429 KHI BUILD RENDER

Ngày 26/12/2026. Đọc log hdv-maymac-deploy.log mới; giữ CSDL/SQL đóng băng D18/D19. Git lúc bắt đầu sạch, main ở e4e3a48 (Complete MayMac API and frozen database integration). Không sửa nghiệp vụ, cấu hình DB, secret hoặc SQL.

## Nguyên nhân

Build dừng tại Dockerfile bước RUN mvn -B dependency:go-offline, trước biên dịch/test/runtime. Maven Central trả429 Too Many Requests khi tải parent org.springframework.boot:spring-boot-starter-parent:3.3.5 từ repo.maven.apache.org. Dòng parent.relativePath chỉ là chẩn đoán kèm lỗi resolve; không đổi parent/version, JDK, Lombok hoặc Supabase để xử lý. Log không chứng minh DB/password sai. Bản sao log trong logs/render-maven429.log, không commit log.

## Bản sửa

Dockerfile copy scripts/maven-retry.sh trước prefetch và gọi wrapper ở cả dependency:go-offline và clean verify. Giữ mvn -B -ntp cùng toàn bộ phase/options. Chỉ retry lỗi Could not transfer artifact có status code 429, tối đa 4 lần; khoảng chờ 30/60/120 giây. Lỗi compiler/test bị chặn retry; HTTP khác dừng ngay. Nếu vẫn429 sau giới hạn, trả nguyên exit code lỗi. Không mirror mới, hạ TLS, skip test hoặc chuyển DB. .gitattributes giữ LF cho shell script.

Đây là xử lý lỗi tải tạm thời, không bảo đảm Central hết giới hạn kéo dài ở IP build dùng chung. Không redeploy liên tục hoặc xóa cache để xử lý429. Khi hết giới hạn, kiểm tra thông tin Central/Retry-After nếu có và đợi trước khi thử lại. GUIDES-004 đã cập nhật quy trình và đánh dấu lỗi25/12/số test cũ là lịch sử.

## Kiểm chứng thực tế

- sh tests/maven-retry.test.sh: **7 kịch bản PASS**, dùng Maven/sleep giả, không Internet và không chờ thật: thành công ở từng phase, phục hồi sau429, hết 4 lần, HTTP404, compile error và test failure dù có429.
- Các ca kiểm đúng số lần, delay, tham số clean verify/dependency:go-offline, bảo toàn exit code. Không skip bước verify.
- Bộ nhận diện khớp lỗi artifact429 trong log deploy thật đã cung cấp.
- Shell syntax check PASS. Hash 8 SQL frozen không đổi. git diff --check PASS sau chuẩn hóa EOF tài liệu.
- Không chạy lại31 test Java vì không thay mã Java/nghiệp vụ/SQL; không dùng số đó làm bằng chứng cho wrapper mới. Không build Docker, tải parent Central thật hoặc redeploy Render trong môi trường công cụ; chưa chứng minh lỗi429 trên hosting đã hết. Tra cứu tài liệu web cũng bị lỗi mạng, không suy luận trạng thái Central hiện tại từ đó.

## Tệp và bước triển khai

Thay Dockerfile; thêm scripts/maven-retry.sh, tests/maven-retry.test.sh, .gitattributes; cập nhật GUIDES-004, README, checklist và báo cáo này. .git trong môi trường công cụ chỉ đọc, thay đổi mới chưa commit/push; không đổi quyền hoặc force push. Chủ dự án push các thay đổi rồi Render Manual Deploy → Deploy latest commit, kiểm SHA/log có wrapper mới.

Build vẫn phải compile/test/package trên Java17 và tạo image, sau đó runtime/Hibernate validate/JDBC/TLS/health mới được kiểm chứng. Không sửa/nâng cấp DB để làm startup đạt. Chỉ sau API thật được xác minh mới xử lý API_BASE_URL/hosted browser. MM-042 vẫn BLOCKED/chờ build/runtime; MM-028/041/043/044 và các blocker T4/nguồn nháp giữ nguyên. Không sang Phase07.
