# BÁO CÁO CHUẨN BỊ TRIỂN KHAI — 24/12/2026

## Phạm vi và quyết định

Chủ dự án xác nhận frontend đã upload tại https://kquoc-project.free.je/maymac/. Chốt API Java dùng Render/Docker, DB dùng Supabase/PostgreSQL; công thức, D11 và ma trận quyền theo tài liệu. Đây là xác nhận phạm vi đồ án, không thay cho xác minh pháp lý.

## Thay đổi

- Gỡ nhãn trình diễn/minh họa, nút reset, tài khoản/mật khẩu mẫu và JSON mock khỏi frontend. Không đọc lại phiên/dữ liệu mock cũ; xóa hai khóa cũ trên trình duyệt khi nạp bản mới.
- Client chỉ gọi API HTTPS; xác thực phiên từ server, không lưu mật khẩu/token/role vào localStorage. Chưa điền URL Render thì báo lỗi cấu hình, không dùng mock.
- Tính/chốt lương gọi endpoint server, không sao chép fixture hoặc xóa/tạo lại phiếu tuần tự ở client.
- Soạn supabase/schema.sql cài mới: 21 bảng, 6 vai trò, ADMIN không bắt buộc gắn hồ sơ, mã 13 khoản, hai nhóm và đối soát D11, snapshot phiếu chốt, FK/unique/check/index, RLS và role JDBC riêng. seed.sql không tạo mẫu.
- Đồng bộ các enum/model/template Java bị ảnh hưởng; không thay công thức tính tiền.
- Soạn .env.example, giữ nguyên .env riêng hiện có; bắt buộc biến kết nối DB, không còn tài khoản postgres mặc định.
- Docker build chạy verify thay vì bỏ test; cập nhật README, kế hoạch và hướng dẫn upload thủ công.
- Không thay migrations cũ để giữ lịch sử; hướng dẫn cấm chạy script delete/cài bản cũ trên DB mới.

## Kiểm tra

| Kiểm tra | Kết quả |
|---|---|
| PHP lint | 21/21 tệp không lỗi |
| JS chính (config, api, main) | Không lỗi cú pháp |
| Render PHP và phân tích inline JS | 16 trang, 32 script không lỗi cú pháp |
| node tests/frontend-api.test.cjs | Đạt: routing, credentials/CSRF, thiếu cấu hình, 401, JSON lỗi, offline, không còn credential mẫu |
| Maven offline test qua runtime Maven sẵn trong Eclipse | BUILD SUCCESS; 5 test, 0 failure/error/skipped; gồm test mới 13 mã/nhóm/D11 |
| PostgreSQL parser pglast | Schema và SQL test qua parse_sql và parse_plpgsql |
| Chạy schema và test ràng buộc trên DB | Chưa chạy; đã có supabase/tests/schema-check.sql rollback dữ liệu thử |
| Docker build / Render / Supabase cloud / trình duyệt | Chưa kiểm thử |

Maven không có sẵn trên PATH; đã dùng runtime Maven trong Eclipse và cache .m2. Lượt compile đầu gặp AccessDeniedException của sandbox khi javac đóng JAR; lớp main/test đã sinh, kiểm tra có test mới và chạy lại Maven test thành công. Chưa kiểm tra clean build trong container Java 17; không coi kết quả này là bằng chứng Docker deploy đã đạt.

Không truy cập được web tài liệu Supabase/Render trong phiên này, không xác minh được URL hosting bằng mạng hiện có. Host/port/user thực tế phải lấy từ Supabase Connect.

## Trạng thái checklist và bàn giao

- MM-028: đã upload theo xác nhận chủ dự án, bỏ lý do thiếu quyền hosting; IN_PROGRESS vì chưa smoke test bản mới qua HTTPS.
- MM-032: schema đã soạn và kiểm tra cú pháp; IN_PROGRESS, chưa chạy DB thực.
- Chưa đánh dấu hoàn thành MM-034–044. Java vẫn thiếu controller xác thực/CRUD/CORS/session và endpoint nghiệp vụ theo SPECIFICATIONS-003.
- Frontend hiện sẽ không đăng nhập được khi chưa có API tương thích và URL cấu hình. Không gọi đây là hệ thống vận hành hoàn chỉnh.
- Hướng dẫn thao tác: docs/guides/GUIDES-003-RENDER-SUPABASE-DEPLOY.md. Mọi upload do chủ dự án tự làm; chưa thao tác dịch vụ ngoài.
