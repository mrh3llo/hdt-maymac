# MAVEN CENTRAL429 KÉO DÀI — CẤU HÌNH MIRROR

Ngày 27/12/2026. Tiếp tục yêu cầu đọc log deploy. Tệp thực tế mới là hdt-maymac-deploy.log, không phải hdv-maymac-deploy.log cũ. Git main ở 0bb149c. Working tree đã có bản mirror/fallback ở Dockerfile, maven-retry.sh, test và maven-settings.xml; giữ lại và hoàn thiện fail-fast/kiểm thử, không ghi đè công việc người dùng.

## Bằng chứng và nguyên nhân

Log cho thấy helper đã retry đủ 4 lần với backoff 30/60/120 giây, cuối cùng 336.2 giây vẫn không lấy được org.springframework.boot:spring-boot-starter-parent:3.3.5 do429 từ repo.maven.apache.org. Không có lỗi compile, test hoặc JDBC trong log này. parent.relativePath không phải nguyên nhân để đổi POM. Bản sao log giữ trong logs/render-maven429-persistent.log.

Từ terminal chủ dự án, URL HTTPS mirror Google trả 200 và file POM 13350 byte. SHA-256 4d5c4a18d7704a44ea43fe9c519f1b32986355fdebeb56a8a1733fb7a65fb402 trùng chính xác bản cache Maven hiện có; tọa độ parent/BOM vẫn Spring Boot 3.3.5. Nguồn bằng chứng: logs/maven-google-status.txt và logs/maven-google-parent.pom. Mạng công cụ không tự tải/xác minh tài liệu web được. Kiểm chứng này không thay chứng cứ Maven resolve toàn bộ project trên Render.

## Bản sửa hiện tại

- scripts/maven-settings.xml chỉ mirror central tới https://maven-central.storage-download.googleapis.com/maven2/. Không credential, wildcard repository, đổi version hoặc hạ TLS.
- Dockerfile copy cả settings/helper trước dependency:go-offline; giữ clean verify và Java17.
- Wrapper dùng mirror ở lần 1–3, Central gốc ở lần 4; chờ 15/30/60 giây. Bảo toàn Maven phases và exit code.
- Chỉ retry lỗi artifact 429/5xx hoặc lỗi mạng tạm thời xác định. Dừng ngay khi403/404, lỗi chứng thư, checksum, cấu hình không rõ, compile hoặc test. Bổ sung log nguồn để xác nhận đúng bản deploy.
- Không đổi Java, pom.xml, .env, SQL, dữ liệu, quyền hoặc nghiệp vụ. Hash 8 SQL đóng băng giữ nguyên.

## Kiểm thử và giới hạn

13 ca tests/maven-retry.test.sh PASS; shell syntax PASS. Các ca xác minh cả dependency:go-offline/clean verify, nguồn mirror/Central, fallback 503/timeout, bounded retry và lỗi không được retry. XML parse PASS, mirrorOf=central, URL HTTPS đúng và không có server credential. SHA-256 POM mirror/cache bằng nhau. git diff --check phải sạch trước bàn giao.

Đây là test shell bằng Maven/sleep giả và một GET thật do chủ dự án chạy. Không chạy lại 31 test Java vì không thay mã Java/SQL; không dùng kết quả cũ làm bằng chứng pipeline này. Chưa Docker build/Java17 compile/runtime/redeploy/health hay browser E2E mới. Nếu mirror có lỗi mạng/giới hạn hoặc chưa đồng bộ artifact, build vẫn có thể dừng; không khẳng định deploy đã thành công.

## Tệp và triển khai

Các tệp bàn giao: Dockerfile, scripts/maven-settings.xml, scripts/maven-retry.sh, tests/maven-retry.test.sh; README, GUIDES-004, checklist và báo cáo này. .git công cụ chỉ đọc nên chưa commit/push; không bypass quyền hoặc force push. Thực hiện git add -A để gồm settings XML mới, review/commit/push, rồi Render Deploy latest commit và xác nhận SHA/log nguồn mirror.

MM-042 vẫn chờ build/runtime thật; tổng checklist 36/48 không đổi. D18/D19, T4 hỗ trợ hoãn, nguồn bản nháp live và các giới hạn hosting/browser giữ nguyên. Không thay DB và không nghiệm thu Phase 07. Hướng dẫn thao tác: GUIDES-004 hiện hành, GUIDES-003 cho runtime/hosting.
