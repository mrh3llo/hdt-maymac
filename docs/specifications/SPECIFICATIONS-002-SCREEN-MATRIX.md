# ĐỐI CHIẾU USE-CASE – TRANG – VAI TRÒ – DỮ LIỆU GIẢ LẬP

> Bộ seed PostgreSQL cập nhật 25/12/2026 dùng 6 tài khoản/7 nhân viên; xem GUIDES-005 và REPORTS-008. Các tập mock 16 nhân sự và mock/data.json bên dưới là mô tả lịch sử Phase 02, không phải nguồn dữ liệu frontend hiện tại. Ma trận vai trò vẫn là căn cứ thiết kế đã chốt.

> Cập nhật được chủ dự án chốt ngày 24/12/2026: frontend đã upload tại https://kquoc-project.free.je/maymac/; API dùng Render/Docker, CSDL dùng Supabase/PostgreSQL, thay thế định hướng MySQL/InfinityFree cũ. Công thức theo SPECIFICATIONS-001, tổng D11 (T1–T5, T6–T9, K1–K4) và ma trận quyền được chấp thuận cho đồ án. Trạng thái hiện tại xem README và REPORTS-005; nội dung cũ bên dưới được giữ để truy vết, không dùng nhãn mock hoặc MySQL làm cấu hình triển khai mới.


- Tài liệu tham chiếu: `DESIGNS-001-USE-CASE.md`, `PLANING-002-DEVELOPMENT-CHECKLIST.md`, `PLANING-003-PROJECT-RULES.md`.
- Mục đích: xác nhận mỗi use-case có trang hoặc luồng mô phỏng; xác định vai trò truy cập và nguồn dữ liệu giả lập tương ứng.
- Tất cả trang nằm trong `frontend/pages/`, dùng chung layout trong `frontend/includes/` và một API client `frontend/assets/js/api.js` (chế độ MOCK).

## 1. Bảng đối chiếu use-case

| UC | Tên use-case | Trang / luồng | Vai trò sử dụng | Dữ liệu giả lập | Ghi chú |
| :---: | :--- | :--- | :--- | :--- | :--- |
| UC01 | Đăng nhập & phân quyền | `login.php`, kiểm tra quyền trong `main.js` | Tất cả | `mock/data.json` → `accounts` | Chọn tài khoản demo; không phải xác thực thật |
| UC02 | Xem chuyên cần, sản lượng, phiếu lương cá nhân | `pages/profile.php`, `pages/payslips.php` | Tất cả vai trò có hồ sơ | `attendance`, `productionSlips`, `payslips` | Nhân viên chỉ thấy dữ liệu của mình |
| UC03 | Gửi đơn nghỉ phép / OT / giải trình | `pages/requests.php` (tab Gửi đơn) | Tất cả | `requests` | Đơn mới ở trạng thái `CHO_DUYET` |
| UC04 | Quản lý phòng ban & chuyền may | `pages/departments.php` | ADMIN, HR | `departments` | Thêm/sửa/ngừng hoạt động mô phỏng |
| UC05 | Quản lý hồ sơ nhân sự 4 nhóm | `pages/employees.php` | ADMIN, HR | `employees`, `salaryHistory` | Hồ sơ hiển thị trường riêng theo nhóm lương |
| UC06 | Danh mục & phân bổ phụ cấp | `pages/allowances.php` | ADMIN, HR | `allowances`, `employeeAllowances` | Ba loại: thâm niên, đi lại, ăn uống |
| UC07 | Ghi nhận phiếu sản lượng | `pages/production.php` | ADMIN, TO_TRUONG | `productionSlips`, `operations` | Tổ trưởng chỉ thấy chuyền được giao |
| UC08 | Kiểm định KCS & phân loại hàng | `pages/kcs.php` | ADMIN, KCS | `productionSlips` | Đạt + sửa + hỏng = nhập; trả sửa hoặc xác nhận |
| UC09 | Duyệt đơn từ | `pages/requests.php` (tab Duyệt đơn) | TO_TRUONG, HR, ADMIN | `requests` | Không duyệt đơn của chính mình |
| UC10 | Mã hàng & đơn giá công đoạn | `pages/products.php` | ADMIN, KE_TOAN | `products`, `operations` | Cảnh báo khi tổng đơn giá vượt ngân sách |
| UC11 | Cấu hình kỳ lương, thuế, bảo hiểm | `pages/payroll-periods.php` | ADMIN, KE_TOAN | `payrollPeriods`, `policy` | Tham số chỉ để hiển thị, gắn nhãn giả định |
| UC12 | Chạy tính lương đa hình | `pages/payroll.php` | ADMIN, KE_TOAN | `payrollFixture` | Nút tính lương sao chép kết quả fixture, không tính tại trình duyệt |
| UC13 | Chốt sổ & xuất phiếu lương | `pages/payroll.php`, `pages/payslips.php` | ADMIN, KE_TOAN, nhân viên xem phiếu của mình | `payslips` | In bằng trình duyệt |
| — | Chấm công thủ công (thay máy chấm công) | `pages/attendance.php` | ADMIN, HR, TO_TRUONG | `attendance`, `shifts` | Nhập tay theo nhân viên/ngày/ca; mô phỏng khóa bảng công |
| — | Quản trị tài khoản | `pages/accounts.php` | ADMIN | `accounts` | Gán một vai trò; khóa/mở tài khoản |
| — | Dashboard & báo cáo | `pages/dashboard.php`, `pages/reports.php` | Theo vai trò | Tổng hợp từ dữ liệu mock | Nhân viên/TT/KCS không thấy lương người khác |

## 2. Ma trận trang – vai trò

Ký hiệu: ✔ truy cập đầy đủ, ◐ truy cập giới hạn theo dữ liệu của mình, – không truy cập.

| Trang | ADMIN | HR | KE_TOAN | TO_TRUONG | KCS | NHAN_VIEN |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| `dashboard.php` | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |
| `accounts.php` | ✔ | – | – | – | – | – |
| `departments.php` | ✔ | ✔ | – | – | – | – |
| `employees.php` | ✔ | ✔ | – | – | – | – |
| `allowances.php` | ✔ | ✔ | – | – | – | – |
| `products.php` | ✔ | – | ✔ | – | – | – |
| `production.php` | ✔ | – | – | ◐ | – | – |
| `kcs.php` | ✔ | – | – | – | ✔ | – |
| `attendance.php` | ✔ | ✔ | – | ◐ | – | – |
| `requests.php` | ✔ | ✔ | ✔ | ◐ | ✔ | ✔ |
| `payroll-periods.php` | ✔ | – | ✔ | – | – | – |
| `payroll.php` | ✔ | – | ✔ | – | – | – |
| `payslips.php` | ✔ | ◐ | ✔ | ◐ | ◐ | ◐ |
| `reports.php` | ✔ | ✔ | ✔ | ◐ | – | – |
| `profile.php` | – | ✔ | ✔ | ✔ | ✔ | ✔ |

Ghi chú:

- ADMIN không có hồ sơ nhân viên trong bộ dữ liệu demo nên không có trang cá nhân; đây là lựa chọn demo, chưa phải quyết định ràng buộc CSDL.
- HR chỉ xem phiếu lương của chính mình ở trang phiếu lương; thông tin lương cơ bản trong hồ sơ nhân sự vẫn hiển thị.
- KE_TOAN xem phiếu lương toàn công ty nhưng không sửa công, không nghiệm thu KCS.
- TO_TRUONG chỉ thấy sản lượng, công, đơn từ và nhân sự thuộc chuyền được giao.

## 3. Quy ước dữ liệu giả lập

| Tập dữ liệu | Khóa chính | Khóa liên kết | Ghi chú |
| :--- | :--- | :--- | :--- |
| `departments` | `ma_don_vi` | — | 2 chuyền may, 1 tổ hỗ trợ, 1 phòng văn phòng |
| `employees` | `ma_nv` | `ma_don_vi` | 16 nhân sự, đủ 4 nhóm; trường riêng trong `chi_tiet` |
| `accounts` | `id` | `ma_nv` (có thể null) | 6 tài khoản demo, một tài khoản một vai trò |
| `allowances` | `ma_phu_cap` | — | `PC_THAM_NIEN`, `TC_DI_LAI`, `TC_AN_UONG` |
| `employeeAllowances` | `id` | `ma_nv`, `ma_phu_cap` | Trạng thái `DANG_HUONG`, `TAM_DUNG`, `HET_HIEU_LUC` |
| `products` | `ma_hang` | — | 2 mã hàng |
| `operations` | `ma_cong_doan` | `ma_hang` | Đơn giá, định mức, hệ số khó |
| `productionSlips` | `ma_phieu` | `ma_nv`, `ma_cong_doan`, `ma_don_vi` | Bốn trạng thái State Pattern |
| `attendance` | `id` | `ma_nv`, `ma_ca` | Chấm công thủ công theo ngày/ca; có cờ khóa kỳ |
| `requests` | `ma_don` | `ma_nv`, `nguoi_duyet` | `CHO_DUYET`, `DA_DUYET`, `TU_CHOI`, `DA_HUY` |
| `payrollPeriods` | `ma_ky_luong` | — | 10/2026 đã chốt, 11/2026 đang mở |
| `payslips` | `ma_phieu_luong` | `ma_ky_luong`, `ma_nv` | 13 dòng chi tiết lưu trong `items` |
| `payrollFixture` | `ma_ky_luong` | `ma_nv` | Kết quả cố định cho nút tính lương |

Ngày trong dữ liệu dùng ISO `yyyy-MM-dd`; giao diện hiển thị `dd/MM/yyyy`. Tiền hiển thị theo định dạng Việt Nam (dấu chấm phân cách nghìn, hậu tố `đ`).
