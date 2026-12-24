# HỢP ĐỒNG TÍCH HỢP API — FRONTEND

Ngày 24/12/2026. Đây là hợp đồng frontend đã chuẩn bị, **chưa phải các endpoint đã có trên Java**. Trường nghiệp vụ JSON dùng snake_case; tên resource giữ theo client hiện có.

Base URL: https://TEN_DICH_VU.onrender.com/api/v1. Session cookie HttpOnly/Secure/SameSite=None; credentials include. Không trả mật khẩu/hash hoặc bản ghi/trường ngoài quyền.

| Endpoint | Request / response |
|---|---|
| POST /auth/login | { username, password }; kiểm tra server, chống dò mật khẩu, tạo phiên mới, trả 200; sai trả 401 chung |
| GET /auth/session | { username, vai_tro, ma_nv, ho_ten, ma_don_vi, csrf_token }; thiếu/hết phiên trả 401 |
| POST /auth/logout | Hủy phiên server, kiểm tra CSRF, trả 204 |
| GET /workspace?page=… | Các mảng cho trang đã lọc cả bản ghi và trường nhạy cảm theo phiên/page |
| GET /:resource | Mảng bản ghi đã lọc quyền |
| GET /:resource/:id | Bản ghi thuộc quyền hoặc 403/404 |
| POST /:resource | Validation server, trả bản ghi với 201 |
| PUT /:resource/:id | Chỉ sửa các trường cho phép; không mass assignment entity |
| DELETE /:resource/:id | Chỉ khi được phép và không mất lịch sử; 204 hoặc bản ghi |
| POST /payrollPeriods/:id/calculate | Java kiểm tra khóa công, đơn/sản lượng chờ; tính và ghi 13 dòng trong một transaction, không sửa kỳ chốt |
| POST /payrollPeriods/:id/close | Java kiểm tra đủ phiếu, khóa kỳ/phiếu trong một transaction |

Resource: departments, employees, salaryHistory, allowances, employeeAllowances, products, operations, productionSlips, shifts, attendance, attendanceLocks, requests, payrollPeriods, policy, payslips, accounts.

attendanceLocks ánh xạ khoa_bang_cong; locked_by phải do Java xác định từ phiên, không tin username client gửi.

Workspace trả các mảng trên cần cho page. Không trả payrollFixture; accounts chỉ ADMIN. Resource ngoài quyền trả mảng rỗng hoặc chặn trang 403. Các trang hiện nhận mảng chưa phân trang; bổ sung phân trang cần sửa client tương ứng.

Phiếu lương có các tổng D11 và items: { T1, …, T9, K1, …, K4 } từ 13 dòng DB. Tổng thu nhập = T1–T5; phụ cấp/thưởng = T6–T9; khấu trừ = K1–K4. Thực lãnh không âm theo model hiện có, không tính trên JS.

Accounts: request dùng password; bỏ trường khi sửa nghĩa giữ nguyên. Backend hash, kiểm tra tối thiểu 12 ký tự theo form; không trả password, mat_khau_hash hoặc mật khẩu cũ. ADMIN có thể không gắn nhân viên; 5 vai trò còn lại phải gắn.

Lỗi JSON { message }, HTTP 400/401/403/404/409 phù hợp; 5xx không lộ stacktrace. Trước đăng nhập kiểm tra Origin và bảo vệ login; sau đăng nhập kiểm tra X-CSRF-TOKEN cho method ghi. CORS phải cho header này.

Ma trận quyền: PLANING-003 và SPECIFICATIONS-002 đã được chốt. Quyền chi tiết chưa định nghĩa thì từ chối mặc định. Ẩn menu chỉ phục vụ UI.
