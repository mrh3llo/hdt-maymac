# HỢP ĐỒNG TÍCH HỢP API — FRONTEND

Cập nhật 26/12/2026. Endpoint dưới đây đã có mã Java; bằng chứng kiểm thử và giới hạn triển khai xem TESTING-002 và REPORTS-009. URL chủ dự án cung cấp: https://maymac.onrender.com; chưa xác minh phiên bản đang chạy. Chưa điền URL production vào config chỉ dựa trên tên miền.

## Xác thực và vận chuyển

Base path /api/v1. Dùng session server, cookie JSESSIONID HttpOnly/Secure/SameSite=None, hết phiên sau 30 phút không hoạt động. Không JWT/localStorage. BCrypt xác minh hash seed; không có tài khoản Spring mặc định. Login đổi session ID và xoay CSRF token; logout hủy session. Tài khoản bị khóa/đổi vai trò bị từ chối ở request tiếp theo. CORS chỉ chấp nhận origin cấu hình chính xác; production mặc định https://kquoc-project.free.je, không có /maymac.

1. GET /auth/csrf với credentials include để lấy csrf_token và cookie trước login.
2. POST /auth/login với JSON username/password và header X-CSRF-TOKEN từ bước 1.
3. Lưu token mới trong bộ nhớ; GET /auth/session khi tải lại trang.
4. Mọi POST/PUT/DELETE (kể cả logout) phải gửi token và cookie.

Cookie bên thứ ba có thể bị trình duyệt chặn giữa InfinityFree và Render. MockMvc/CORS đạt không chứng minh trình duyệt chấp nhận cookie. Chưa kiểm thử được trình duyệt thật; không hạ CSRF/Secure hoặc tự chuyển token sang localStorage. Nếu trình duyệt chặn, cần bằng chứng và quyết định nhỏ nhất về domain/cơ chế xác thực.

## Endpoint

| Method/path | Request / response |
|---|---|
| GET /health | 200 status UP khi SELECT 1 thành công; 503 DOWN; không lộ cấu hình |
| GET /auth/csrf | 200 csrf_token, public nhưng giới hạn CORS |
| POST /auth/login | 200 identity + csrf_token; sai/khóa 401 chung tiếng Việt |
| GET /auth/session | username, vai_tro, ma_nv, ho_ten, ma_don_vi, csrf_token; hết phiên 401 |
| POST /auth/logout | 204, hủy phiên |
| GET /workspace?page=… | Mảng theo hợp đồng 15 trang, đã lọc bản ghi/trường; sai quyền trang 403 |
| GET /{resource} | Mảng đã lọc quyền, thứ tự khóa |
| GET /{resource}/{id} | DTO + _version và ETag; ngoài phạm vi/không có 404 |
| POST /{resource} | 201 DTO được tạo; validation và vai trò server |
| PUT /{resource}/{id} | If-Match bắt buộc; 200 DTO với phiên bản mới |
| DELETE /{resource}/{id} | If-Match; 204 nếu cho phép xóa, còn lịch sử 409 |
| POST /payrollPeriods/{id}/calculate | Không body hoặc confirm:false khi tạo; confirm:true để thay bản nháp; 200 danh sách phiếu kỳ |
| POST /payrollPeriods/{id}/close | 204 khi đủ điều kiện và nguồn chưa đổi; chốt giao dịch |

Resource: departments, employees, salaryHistory, allowances, employeeAllowances, products, operations, productionSlips, shifts, attendance, attendanceLocks, requests, payrollPeriods, policy, payslips, accounts. GET áp dụng cho tất cả. POST/PUT phụ thuộc ma trận; payslips chỉ đọc, attendanceLocks chỉ PUT theo kỳ đã có. DELETE chỉ operations, employeeAllowances, attendance; các tài nguyên có lịch sử dùng trạng thái. Các route ghi không thuộc ma trận bị chặn server.

Mã khóa: ma_don_vi, ma_nv, ma_phu_cap, ma_hang, ma_cong_doan, ma_ca, ma_ky_luong, ma_cau_hinh, ma_phieu_luong; còn lại id, productionSlips dùng ma_phieu, requests dùng ma_don. Tên và cột whitelist cụ thể trong ResourceCatalog; trường lạ trả 400. ID sinh tự động không nhận từ client. Ngày ISO, timestamp ISO không timezone theo giờ nghiệp vụ Việt Nam, tiền JSON number từ BigDecimal/PostgreSQL NUMERIC.

## Phân quyền và dữ liệu

ADMIN quản trị tài khoản; ADMIN/HR quản trị tổ chức/nhân sự/phụ cấp/ca; ADMIN/KE_TOAN quản trị mã hàng/công đoạn/chính sách/kỳ và tính/chốt. HR/TT nhập công, TT chỉ chuyền mình; chỉ ADMIN/HR khóa công. TT nhập/gửi sản lượng chuyền mình; KCS chỉ kiểm phiếu chưa phân công hoặc giao mình, không đổi dữ liệu gốc. Không tự duyệt đơn; TT duyệt trong chuyền, HR/ADMIN xử lý theo ma trận. Mọi tài khoản gắn nhân viên được gửi/hủy đơn của mình.

Nhân viên chỉ xem hồ sơ/công/đơn/sản lượng của mình; TT xem dữ liệu chuyền. KT chỉ có thông tin nhân viên tối thiểu ngoài hồ sơ cá nhân; KCS không nhận CCCD/lương của công nhân. Phiếu lương người khác chỉ ADMIN/KT; các vai trò còn lại chỉ phiếu DA_CHOT của mình. Hash/mật khẩu không xuất hiện trong DTO; trường audit do Java lấy từ phiên, không tin client. ADMIN không gắn nhân viên vẫn có audit bằng id tài khoản.

Employees có chi_tiet theo lớp con; chỉ ADMIN/HR hoặc chính chủ nhận chi tiết nhạy cảm. Payslips có items đủ T1..T9/K1..K4. Tổng D11: tong_thu_nhap=T1..T5; tong_phu_cap_thuong=T6..T9; tong_khau_tru=K1..K4; net=max(0, hai tổng thu nhập trừ khấu trừ) theo đặc tả được duyệt. Không tính tiền tại PHP/JS.

Accounts nhận password khi tạo/đổi, ít nhất 12 ký tự và tối đa 72 byte UTF-8; bỏ trường khi sửa để giữ nguyên. Không tự khóa/đổi quyền phiên mình; phải còn quản trị viên hoạt động. Các vai trò ngoài ADMIN cần ma_nv.

## Đồng thời, trạng thái và lỗi

Client giữ _version trong RAM, gửi If-Match khi PUT/DELETE; thiếu 428, phiên bản cũ 409, không âm thầm ghi đè. Mọi thao tác ghi chạy trong transaction và khóa advisory PostgreSQL chung cho quy mô đồ án. Tính/chốt còn khóa hàng kỳ lương; tính đồng thời không tạo trùng nhân viên/kỳ. Nguồn thay đổi sau tính làm chốt thất bại; cần xác nhận tính lại. Snapshot chốt có trigger bất biến.

KCS: MOI_NHAP → CHO_KCS → DA_XAC_NHAN hoặc TRA_LAI_SUA → CHO_KCS. Đạt+sửa+hỏng bằng nhập, còn sửa không nghiệm thu. Kiểm lại cập nhật cùng phiếu. Công/kỳ đã khóa không sửa ngoài luồng; chưa có chức năng mở lại sau khi có phiếu lương.

HTTP 429 vượt giới hạn login; 400 nhập sai; 401 thiếu/hết phiên hoặc tài khoản khóa; 403 sai vai trò/CSRF/origin; 404 không thấy trong phạm vi; 409 trùng/đầu vào khóa/trạng thái sai; 428 thiếu phiên bản; 500/503 lỗi hệ thống/DB. Body lỗi {message}, tiếng Việt, không stacktrace. Client timeout 90 giây, lỗi mạng hiển thị rõ, không fallback mock.

Giới hạn: danh sách hiện chưa phân trang server, workspace gom dữ liệu theo phạm vi; cần giới hạn/phân trang trước dữ liệu lớn. Login giới hạn 5 lần thử không thành công theo IP/tài khoản trong 15 phút (429), thành công đặt lại; bộ nhớ tối đa 4096 khóa trong một JVM. Cần giới hạn tại proxy và kho chung khi chạy nhiều instance; không tin X-Forwarded-For tùy ý. T4 HO_TRO_KCS hoãn theo chủ dự án; tính kỳ có nhóm này trả 409 và rollback. Phụ cấp đổi giữa kỳ bị chặn tính để chờ quy tắc phân bổ, không tự suy diễn.

## D18/D19 — tương thích schema đóng băng

Live145 cột khác artifact local151, xem REPORTS-010. GET /capabilities yêu cầu phiên, trả attendance_notes/payroll_source_persistent; không chứa secret hay diagnostic DB. Field ghi_chu và nguoi_duyet_tai_khoan được bỏ khỏi projection khi cột tùy chọn không tồn tại. Ghi chú công có nội dung không lưu được trả409, không âm thầm mất dữ liệu; UI giải thích khi capability false. Actor phê duyệt/nhập/KCS/lịch sử lương dùng ma_nv khi schema yêu cầu: Admin chưa gắn NV bị chặn409 ở các thao tác đó. Không tạo NV giả hoặc bỏ audit.

Nếu thiếu ky_luong.nguon_du_lieu, calculate/close trả409 trước khi ghi. Không chuyển dấu nguồn sang RAM/trường khác hoặc bỏ điều kiện chốt. Đây là blocker trên live kể cả ba nhóm đã có engine; không đổi công thức/D11. SQL frozen giữ nguyên, JPA validate; mọi ghi test chỉ ở database mới cô lập.
