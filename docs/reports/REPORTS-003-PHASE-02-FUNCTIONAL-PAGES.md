# BÁO CÁO PHASE 02 — CÁC TRANG CHỨC NĂNG VỚI DỮ LIỆU GIẢ LẬP

- Ngày thực hiện: 09/12/2026.
- Phạm vi: Phase 02 trong checklist (MM-011 → MM-024).
- Trạng thái: **Hoàn thành**.

## 1. Mục tiêu

Xây dựng đủ trang chức năng theo ma trận UC01–UC13, dùng dữ liệu JSON giả lập, mô phỏng thao tác nghiệp vụ nhưng không triển khai backend, không chạy công thức lương.

## 2. Danh sách trang

| Trang | Vai trò | Chức năng chính |
| :--- | :--- | :--- |
| `dashboard.php` | Cả 6 vai trò | Thẻ tổng quan, việc cần xử lý, lối tắt theo vai trò |
| `accounts.php` | ADMIN | Danh sách, tạo/sửa, khóa/mở, gán một vai trò |
| `departments.php` | ADMIN, HR | Danh mục 2 chuyền may, tổ hỗ trợ, phòng ban; trạng thái hoạt động |
| `employees.php` | ADMIN, HR | 16 hồ sơ 4 nhóm, trường riêng theo nhóm, lịch sử điều chỉnh lương |
| `allowances.php` | ADMIN, HR | Danh mục phụ cấp, phân bổ theo nhân viên, hiệu lực |
| `products.php` | ADMIN, KE_TOAN | 2 mã hàng, công đoạn, đơn giá, định mức, cảnh báo vượt ngân sách |
| `production.php` | ADMIN, TO_TRUONG | Tạo/sửa phiếu nháp, gửi KCS, giới hạn theo chuyền |
| `kcs.php` | ADMIN, KCS | Kiểm định đạt/sửa/hỏng, đối soát tổng, trả lại sửa hoặc xác nhận |
| `attendance.php` | ADMIN, HR, TO_TRUONG | Ghi công thủ công, lọc theo kỳ/chuyền, khóa bảng công |
| `requests.php` | Cả 6 vai trò | Gửi đơn, hủy đơn, duyệt/từ chối theo phạm vi |
| `payroll-periods.php` | ADMIN, KE_TOAN | Kỳ lương, ngày công chuẩn, tham số chính sách mẫu |
| `payroll.php` | ADMIN, KE_TOAN | Kiểm tra điều kiện, tính từ fixture, chốt kỳ |
| `payslips.php` | Cả 6 vai trò (giới hạn dữ liệu) | Danh sách phiếu, xem/in 13 khoản mục |
| `reports.php` | ADMIN, HR, KE_TOAN, TO_TRUONG | Thẻ tổng hợp, biểu đồ CSS, bảng theo đơn vị |
| `profile.php` | 5 vai trò có hồ sơ | Hồ sơ, công, sản lượng, đơn từ, phiếu lương cá nhân |

## 3. Dữ liệu giả lập

`frontend/mock/data.json` (khoảng 106 KB) gồm:

- 4 đơn vị: `CHUYEN_01`, `CHUYEN_02`, `TO_HO_TRO`, `PHONG_KT`.
- 16 nhân sự đủ 4 nhóm: 8 công nhân may, 4 hỗ trợ/KCS, 2 tổ trưởng, 2 văn phòng.
- 6 tài khoản demo, mật khẩu chung `123456`.
- 3 danh mục phụ cấp, 43 phân bổ; 2 mã hàng, 10 công đoạn.
- 40 phiếu sản lượng đủ 4 trạng thái; 336 bản ghi chấm công tháng 11/2026.
- 8 đơn từ đủ 4 trạng thái; 2 kỳ lương (10/2026 đã chốt, 11/2026 đang mở).
- 16 phiếu lương kỳ 10/2026, mỗi phiếu đủ 13 khoản mục.
- Fixture lương cho cả 2 kỳ, đã có tổng thu nhập, phụ cấp, khấu trừ và thực lãnh.

Dữ liệu hư cấu hoàn toàn, không dùng CCCD hay thông tin thật.

## 4. Quy tắc nghiệp vụ đã mô phỏng

- **KCS:** `đạt + sửa + hỏng = nhập`; có sửa → `TRA_LAI_SUA`, không sửa → `DA_XAC_NHAN`; chỉ phiếu đã xác nhận được tính vào sản lượng đạt.
- **Chấm công:** duy nhất theo nhân viên/ngày/ca; kỳ đã khóa không sửa; khóa công là điều kiện tính lương.
- **Bảng lương:** nút tính lương sao chép fixture cố định, không chạy công thức; bị chặn khi công chưa khóa hoặc còn phiếu `CHO_KCS`/`TRA_LAI_SUA`; phiếu nháp không chặn.
- **Chốt kỳ:** chuyển toàn bộ phiếu nháp sang `DA_CHOT`, kỳ sang `DA_KHOA`, khóa bảng công.
- **Đơn từ:** không tự duyệt đơn của mình; tổ trưởng chỉ thấy đơn thuộc chuyền; HR/ADMIN xử lý phần còn lại.
- **Phiếu lương:** luôn 13 dòng T1–T9, K1–K4 kể cả giá trị 0; in bằng cửa sổ trình duyệt.

## 5. Kiểm chứng tiêu biểu

- KCS xác nhận một phiếu: `DA_XAC_NHAN|145|145` (đạt = nhập).
- HR khóa bảng công 11/2026 thành công.
- HR duyệt đơn từ thành công.
- Sau khi xử lý hết phiếu chặn, nút tính lương bật; tính lương tạo 16 phiếu nháp; chốt kỳ chuyển 16 phiếu sang đã chốt.
- Nhân viên chỉ thấy phiếu lương của mình; phiếu hiển thị đủ 13 dòng và 4 tổng.
- Đặt lại dữ liệu demo xóa localStorage và nạp lại 6 tài khoản.

## 6. Giới hạn

- Không có công thức lương nào trong PHP/JS; số liệu lương là fixture cố định.
- Không có xác thực/phân quyền server; mọi kiểm tra nằm ở trình duyệt.
- Không có chấm công tự động, máy chấm công, GPS/QR hoặc nhập Excel.
- Không có xuất PDF/Excel nâng cao; chỉ in qua trình duyệt.
- Dữ liệu thay đổi chỉ lưu trong localStorage của từng trình duyệt.

## 7. Kết luận

UC01–UC13 đều có trang hoặc luồng mô phỏng tương ứng (trừ phần máy chấm công đã thay bằng nhập tay). Có thể trình diễn 6 vai trò, 4 nhóm lương và phiếu 13 khoản. Không có tuyên bố lương đã được Java tính.
