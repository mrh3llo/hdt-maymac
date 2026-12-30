# PAYROLL TRÊN SCHEMA ĐÓNG BĂNG VÀ KIỂM CHỨNG TRIỂN KHAI

Ngày 29/12/2026. Tiếp nối REPORTS-009–012. Chủ dự án đã xác nhận đăng nhập hosted và đang kiểm thử chức năng; không lặp kết luận cũ rằng chưa đăng nhập được. Giữ Phase04–06, không nghiệm thu Phase07.

## 1. Baseline và phạm vi

- Git HEAD kiểm tra: `9513bf0` (Use Maven Central mirror for Render builds). Working tree đã có thay đổi frontend/API/payroll chưa commit khi bắt đầu; giữ chúng và hoàn thiện tại chỗ, không reset hoặc tổ chức lại repository.
- Baseline live cuối được ghi nhận ngày 26/12/2026: `logs/supabase-readonly-catalog.tsv` và `logs/supabase-readonly-functions.tsv`, mô tả ở REPORTS-010: 21 bảng, 145 cột, 125 constraint, 47 index, 5 trigger, 4 function và 21 policy. Không phải kết quả live mới của phiên này.
- Artifact local `supabase/schema.sql` có 151 cột. Nội dung được cung cấp dưới tên schema(1).sql không chứng minh cấu trúc live; không có tệp cùng tên trong workspace ở lần tìm hiện tại, không chạy hoặc tái sinh SQL này.
- Live thiếu `cham_cong.ghi_chu`, `ky_luong.nguon_du_lieu` và bốn cột audit tài khoản ở đơn, lịch sử lương, người nhập/kiểm sản lượng. Replica test lấy nguyên schema lịch sử bất biến `git d214d39:supabase/schema.sql`; không tạo deployment migration. Các mapping domain/repository không yêu cầu sáu cột này; projection JDBC chọn cột tùy khả năng. Hibernate vẫn `ddl-auto=validate`.
- Đọc lại Supabase bằng CheckDatabase --catalog bị `SQLSTATE=08001 / SocketException` trong môi trường công cụ. Không suy ra Supabase ngừng hoạt động hoặc thông tin owner sai; không retry hostname khác, hạ TLS hoặc đổi quyền. Log riêng `logs/supabase-readonly-current.tsv` không có credential/dòng nhân sự.

## 2. Chốt lương không cần dấu nguồn — D20

Tính nháp vẫn kiểm tra khóa công, đơn/phiếu chưa xử lý và chính sách; dùng đa hình bốn lớp/Factory/Template/Strategy và BigDecimal. Hoàn tất tính toàn bộ trước khi thay nháp cũ để rollback không làm mất nháp.

Khi chốt, xác thực/quyền rồi lấy global transaction advisory lock PostgreSQL, khóa hàng kỳ, kiểm tra lại điều kiện và đọc nháp đã lưu. PayrollService tính kết quả hiện hành thành entity transient, không persist/xóa nháp. PayrollReconciler so:

- Tập nhân viên, kỳ và nhóm nhân viên tại thời điểm tính; trạng thái nháp.
- Đúng 13 mã T1–T9/K1–K4 duy nhất, không thiếu/thừa/trùng.
- Nhóm khoản mục, diễn giải, số lượng/tỷ lệ, đơn giá và thành tiền đang lưu.
- Tổng thu nhập, phụ cấp/thưởng, khấu trừ, thực lãnh; BigDecimal.compareTo không coi khác scale là khác tiền.

Không so ID phát sinh/timestamp hoặc thứ tự dòng; detail được ghép qua phiếu của cùng nhân viên. Khác bất kỳ nội dung liên quan thì 409 yêu cầu tính lại và rà soát, không thay bản nháp. Khớp thì đổi phiếu DA_CHOT và kỳ DA_KHOA atomically, giữ các trigger snapshot hiện có.

**Bảo đảm:** “Bản nháp đã lưu khớp với kết quả tính từ đầu vào hợp lệ hiện hành tại thời điểm chốt được kiểm soát.” Đây không phải bằng chứng đầu vào chưa từng thay đổi. Hai tập đầu vào khác nhau vẫn có thể tạo cùng kết quả và cơ sở đã lưu. Không giả mạo fingerprint bằng trường khác, RAM, HTTP session hoặc tệp tạm. Nháp sống qua restart vì bằng chứng nằm trong DB.

## 3. Concurrency

Tất cả create/update/delete qua BusinessDataService, tính nháp trực tiếp qua PayrollService và chốt qua PayrollWorkflow tham gia cùng khóa `pg_advisory_xact_lock(7152026)` trong cùng database. Áp dụng cả insert/delete/đổi phạm vi cho công, sản lượng/KCS, nhân viên đủ điều kiện, phân bổ/danh mục phụ cấp, chính sách, định nghĩa công đoạn và kỳ/nháp.

Thứ tự: global advisory lock → hàng kỳ khi cần → đọc/kiểm tra/ghi. WorkflowTransactions bao toàn transaction, READ COMMITTED, lock timeout 5 giây, tối đa 3 lần chỉ cho TransientDataAccessException; lỗi nghiệp vụ/validation/quyền không retry. Không dựa synchronized hoặc một JVM. Mỗi retry rollback toàn giao dịch. Không có endpoint ghi chi tiết/phiếu lương tùy ý. Công/kỳ đã khóa và snapshot chốt giữ bảo vệ.

Giới hạn: thao tác SQL thủ công ngoài giao thức khóa không được bảo đảm bởi khóa ứng dụng; không đổi grants theo D18. Nhiều instance phải triển khai cùng mã và cấu hình chính sách server được duyệt. Khóa global ưu tiên đúng cho quy mô đồ án, giảm throughput ghi; chưa chuyển sang khóa phân mảnh vì chưa cần.

## 4. T4 toàn nhà máy — D21

Nếu Q >= D: T4 = M × min(1,C/C_standard); ngược lại 0. Ngày công chuẩn phải dương, cấu hình thiếu/sai báo lỗi có hướng xử lý. Không tự áp dụng zero khi thiếu cấu hình.

Q chỉ tổng số lượng đạt từ phiếu DA_XAC_NHAN có ngày làm trong kỳ, ở công đoạn có thu_tu_cong_doan lớn nhất theo từng mã hàng trong **toàn bộ định nghĩa công đoạn**, kể cả khi công đoạn cuối chưa có sản lượng. Kiểm tra định nghĩa thiếu hoặc thứ tự trùng rõ ràng; schema hiện có UNIQUE(ma_hang,thu_tu_cong_doan). Kiểm lại cập nhật chính phiếu cũ, không cộng công đoạn trước. Không có mã lô/định danh sản phẩm nên các phiếu khác nhau vẫn có thể khai cùng sản phẩm vật lý; không tuyên bố chống trùng tuyệt đối.

M=500000 VND, D=1000 sản phẩm chỉ trong `src/test/resources/application-frozen-payroll-test.properties`, profile `frozen-payroll-test`, kỳ `WF_2026_12` ở DB cô lập. Maven copy test resources qua cấu hình pom mới; không đưa vào JAR production. Không cấu hình, mở hoặc tính/chốt kỳ live. Tham số live cần chủ dự án xác nhận riêng. Giữ nguyên .env và cấu hình hiện có.

Lỗi phát hiện trong kiểm thử: sau khi tải nháp cũ, Hibernate có thể trả proxy NhanVien khiến instanceof lớp hỗ trợ sai. Nhận diện nhóm bằng enum đã lưu để không bỏ cấu hình T4 khi tính lại.

## 5. Phụ cấp/actor — D22

Assignment/mức hưởng phải phủ trọn kỳ, biên đầu/cuối bao gồm; từ chối chồng lấn hoặc bắt đầu/kết thúc giữa kỳ, không prorate/làm tròn mới. Meal theo công đi làm hợp lệ × đơn giá trọn kỳ. Khi sửa kiểm tra cả phạm vi cũ để không di chuyển một phân bổ khỏi kỳ khóa rồi né bảo vệ. Không sửa dữ liệu cũ tự động.

**Giới hạn còn BLOCKED:** UNIQUE uq_nvpc_dang_huong chỉ cho một DANG_HUONG/NV/loại, không xét ngày. Vì vậy lập sẵn hai phân bổ DANG_HUONG cho hai kỳ kế tiếp vẫn không được; API trả lỗi cụ thể. Thay đổi một phân bổ hiện hữu liên quan kỳ khóa cũng bị chặn. Cần phương án vận hành chuyển kỳ được duyệt; không đổi index/status/ghi đè dữ liệu tự động để né giới hạn.

Mức hưởng trong mô hình hiện tại là giá trị của assignment hoặc giá danh mục hiện hành, không có lịch sử đơn giá theo kỳ. Kiểm tra phủ trọn kỳ không chứng minh mức giá chưa từng đổi. Sửa đầu vào trước khóa được tính theo giá hiện hành cho toàn kỳ và bị đối chiếu lại khi chốt; chưa phải cơ chế tự áp giá mới từ kỳ sau trong khi giữ nguyên phân bổ cũ. Phần chuẩn bị/chuyển mức phụ cấp sang kỳ kế tiếp còn BLOCKED trong phạm vi D22; không công bố đã hoàn thiện bằng kiểm tra biên ngày.

Schema live yêu cầu actor là NV ở nghiệp vụ nhập/kiểm/duyệt/lịch sử lương: Admin không gắn NV bị 409, dùng HR/TT/KCS liên kết đúng. Tài khoản Admin vẫn quản trị được chức năng không cần actor NV. Actor bằng tài khoản trong richer schema chỉ là khả năng lịch sử được giữ để regression, không giả định live có cột đó. Ghi chú công bị vô hiệu hóa khi không hỗ trợ; nội dung gửi lên bị từ chối, không âm thầm bỏ.

## 6. Bằng chứng mới

| Phạm vi | Kết quả |
|---|---|
| Java không DB | 34 test PASS, 0 failure/error/skip; logs/frozen-payroll-unit.log |
| Payroll replica145 riêng | 3 test PASS, 0 failure/error/skip; logs/frozen-payroll-scenario.log; gồm restart Spring context giữa nháp/chốt |
| Toàn bộ Java/PostgreSQL | **52/52 PASS**, 0 failure/error/skip: 34 không DB +18 PostgreSQL. logs/frozen-payroll-postgres.log (BUILD SUCCESS) và logs/frozen-payroll-verify.log (test đạt, package bị chặn riêng) |
| HTTP local với API thật | **PASS**: startup/health/JDBC bằng classes đã test trên JDK27 và DB cô lập; api.js thật, 6 vai trò/session rotation/CSRF/logout/CORS, 15 trang /maymac/. logs/frozen-local-http-smoke.log. Không phải JAR/Java17/browser |
| Frontend local | 21 PHP lint, 15 trang chức năng + login render, 32 inline JS + 3 JS dùng chung parse PASS; API client và base-path PASS |
| Maven helper | 13 shell test mới PASS, Maven/sleep giả, không thay Docker build hoặc tải đủ dependencies |
| Java17/Docker | BLOCKED kiểm chứng: chỉ JDK27; Docker CLI có nhưng pipe bị từ chối. Không dùng compiler release17 làm bằng chứng runtime17 |
| Supabase live mới | BLOCKED mạng công cụ; chỉ dùng catalog lịch sử26/12, không ghi live |
| Hosted browser | Owner xác nhận login; chưa độc lập kiểm thử sáu vai trò/cookie/reload/logout/expiry/15 trang/responsive |

Oracle độc lập trong scenario bốn nhóm (6 nhân viên, 78 detail): VP net 3607000; tổ trưởng net 3627000, T4=20000; may khoán net 2175000; hỗ trợ net 9475000, T4=500000. Đây là dữ liệu tổng hợp test, không phải payroll live hoặc chính sách được duyệt cho dữ liệu thật.

Sau bộ52 test, chạy lại riêng2 test khóa/retry với assert bổ sung: transient lỗi cả3 lần phải dừng ở lần3 và không lưu bất kỳ increment nào, lỗi nghiệp vụ chỉ chạy1 lần. 2/2 PASS, BUILD SUCCESS tại logs/frozen-lock-retry-final.log; không cộng trùng thành54 test khác nhau.

Các lần chạy lỗi không tính PASS: container dừng exit255/OOMKilled=false gây Connection refused; profile chưa copy, fixture dùng mat_khau thay password và tạo HR không NV vi phạm CHECK được sửa; CLI JAR path có dấu được copy vào thư mục test tạm; JDK27 Mockito self-attach dùng agent có sẵn khi khởi chạy. Cache Maven ngoài workspace bị hạn chế ghi được sao sang target/maven-cache, không đổi quyền/dependency. Giới hạn heap/processor, tách fork để giảm bộ nhớ, không bỏ test. Log riêng không commit.

## 7. Release, SQL và checklist

Mirror central-only HTTPS Google, helper retry/fallback, Docker Java17 và clean verify giữ nguyên. HEAD9513bf0 chứa fix; chưa kiểm chứng SHA trên Render. .git chỉ đọc với công cụ, không commit/push hoặc bypass quyền. Bản thay đổi vẫn local; chưa deploy hoặc upload frontend phiên này.

Bước package của Maven verify bị chặn: cache offline thiếu POM của maven-jar-plugin:3.4.2 và dependency org/codehaus/plexus/archiver/FileSet; curl mirror được duyệt cũng không kết nối được từ công cụ. Không đổi plugin/dependency, tạo POM giả hoặc skip test. Cả52 test ở lần verify vẫn đạt, nhưng **không công bố BUILD SUCCESS/package/JAR/runtime17 cho lần verify này**. HTTP local được chạy từ classes và classpath đã test, không tráo thành bằng chứng JAR.

8 SQL artifact giữ hash nguyên trạng theo logs/database-frozen-baseline.json và REPORTS-010; kiểm trước/sau, không sửa schema/seed/upgrade/migration/constraint/function/RLS/quyền. Chỉ test bootstrap trong DB/container cô lập.

Kiểm tra release cuối: 8/8 hash SHA-256 khớp; git diff --check exit0 theo cấu hình Git dự án. So các giá trị password/secret đã cung cấp với53 tệp thay đổi không thấy xuất hiện (không phải chứng nhận phát hiện mọi dạng secret). .env, logs/postgres-test.env và target/postgres-test.env đều bị ignore. Mirror/helper/Dockerfile không có diff, hai tệp helper/settings có trong HEAD9513bf0; chưa xác minh SHA được deploy trên Render. Các server API/PHP local do phiên này khởi chạy đã dừng; không dừng/reset container PostgreSQL hoặc DB khác.

Checklist hiện **37/48 PASS (28 mock lịch sử +9 local), 3 BLOCKED (030/038/042), 4 IN_PROGRESS (028/041/043/044), 4 PENDING (045–048)**. MM-040 tăng sau bộ52 test mới đạt, không dựa old tests. T4/nguồn nháp không còn bị hoãn toàn bộ ở mức cơ chế; tham số live và kiểm chứng release/browser còn thiếu. Chưa Phase07.

Tệp chính: PayrollWorkflow, PayrollService, PayrollReconciler, WorkflowLock, WorkflowTransactions, KyLuongContext, T4Config/T4Parameters, CongNhanHoTroKCS, NhanVien, BusinessDataService/SchemaCompatibility, ResourceController/ApiErrors; pom/test profile và các test PostgreSQL/unit. Giữ frontend/config/login/index cùng thay đổi giao diện actor/phụ cấp/ghi chú hiện có. Đồng bộ README, checklist/roadmap/rules/decisions, đặc tả lương/API, thiết kế DB/lớp, guides/testing. Danh sách máy đọc riêng logs/frozen-release-files.json sau review không chứa secret; .gitignore thay đổi từ trước giữ nguyên, không tự stage.

## 8. Thao tác còn cần

1. Bộ PostgreSQL bản mới đã đạt; không chạy live làm đích test ghi. Java17 còn cần chạy `mvn clean`, tạo target/copy tệp test riêng, sau đó `mvn -Dmaymac.postgres.tests=true verify` theo GUIDES-003 (không clean sau khi copy vì sẽ mất tệp test). Không nhập profile test vào Render.
2. Review diff và commit/push trong terminal có quyền; scoped paths ở GUIDES-003, không git add -A/force push. Không stage .env/logs/target/SQL hoặc .gitignore ngoài ý định.
3. Docker build/run Java17 theo GUIDES-003, lưu version/build/runtime/health log; không coi shell helper/POM200 là deploy thành công.
4. Render Dashboard đúng service: xác nhận SHA, startup Java17/Hibernate validate/JDBC/TLS và health statusUP; giữ secret. Công cụ chưa có Render connection và không truy cập mạng độc lập. Không gửi credential/token/log chứa secret vào chat.
5. Kiểm browser tại https://kquoc-project.free.je/maymac/ với API https://maymac.onrender.com: giữ login hiện hoạt động; kiểm sáu vai trò/quyền theo bản ghi, CSRF/CORS/cross-site cookie, reload/logout/expiry, 15 trang/error/responsive. Test ghi full payroll chỉ staging/DB riêng có schema đóng băng.
6. Chủ dự án quyết định tham số T4 live theo từng kỳ và phương án chuyển phân bổ phụ cấp trong giới hạn UNIQUE hiện tại. Không áp dụng các giá trị giả lập hoặc sửa DB. Dừng trước nghiệm thu Phase07.
