# BIÊN BẢN KIỂM THỬ GIAO DIỆN — PHASE 03

- Ngày kiểm thử: 09/12/2026.
- Phạm vi: website frontend Phase 01–02 tại `frontend/` (MM-025, MM-026, MM-027).
- Kết quả tổng: **135/135 lượt kiểm tra hành vi đạt, 21/21 tệp PHP hợp lệ, 0 lỗi**.
- Lưu ý: đây là kiểm thử giao diện và luồng mô phỏng phía trình duyệt, **không phải kiểm thử phân quyền hay xác thực phía server**.

## 1. Môi trường

| Thành phần | Thông số |
| :--- | :--- |
| Hệ điều hành | Windows |
| PHP | 8.2.12 (`E:\app\xampp\php\php.exe`) |
| Máy chủ local | `php -S 127.0.0.1:8080 -t frontend` |
| Trình duyệt | Microsoft Edge headless, cửa sổ 1280×900, điều khiển qua Chrome DevTools Protocol |
| Dữ liệu | `frontend/mock/data.json`, chế độ `MOCK`, thay đổi lưu trong `localStorage` |

## 2. Công cụ và phạm vi

| Bộ kiểm tra | Số lượt | Nội dung |
| :--- | :---: | :--- |
| `smoke.js` | 108 | Đăng nhập, chặn truy cập khi chưa đăng nhập, ma trận 15 trang × 6 vai trò, menu, responsive, luồng KCS – công – đơn từ – lương – phiếu lương, đặt lại dữ liệu |
| `console-check.js` | 15 | Lỗi console, lỗi runtime, tài nguyên trả HTTP ≥ 400 trên 15 trang |
| `responsive-check.js` | 12 | Tràn ngang và nút mở menu ở 390 px và 768 px trên 6 trang nhiều bảng |
| `format-check.js` | 3 | Tiếng Việt UTF-8, ngày `dd/MM/yyyy`, tiền `1.234.567 đ` |
| `php -l` | 21 | Cú pháp toàn bộ tệp PHP |
| **Tổng** | **159** | |

Ghi chú: 108 + 15 + 12 = 135 lượt kiểm tra hành vi trình duyệt; cộng 3 lượt định dạng và 21 tệp `php -l` thành 159 lượt của cả đợt.

## 3. Kết quả kiểm thử chức năng (108/108)

### 3.1. Đăng nhập và chặn truy cập

| Kiểm tra | Kết quả |
| :--- | :--- |
| Trang đăng nhập hiển thị đủ 6 tài khoản demo | Đạt |
| Chưa đăng nhập vào trang trong `pages/` bị chuyển về `login.php` | Đạt |

### 3.2. Ma trận quyền theo trang (15 trang × 6 vai trò = 90)

| Vai trò | Trang được phép | Trang bị chặn |
| :--- | :--- | :--- |
| ADMIN | 14 trang (tất cả trừ `profile`) | `profile` |
| HR | dashboard, departments, employees, allowances, attendance, requests, payslips, reports, profile | accounts, products, production, kcs, payroll-periods, payroll |
| KE_TOAN | dashboard, products, requests, payroll-periods, payroll, payslips, reports, profile | accounts, departments, employees, allowances, production, kcs, attendance |
| TO_TRUONG | dashboard, production, attendance, requests, payslips, reports, profile | accounts, departments, employees, allowances, products, kcs, payroll-periods, payroll |
| KCS | dashboard, kcs, requests, payslips, profile | 10 trang còn lại |
| NHAN_VIEN | dashboard, requests, payslips, profile | 11 trang còn lại |

Tất cả 90 lượt đều đạt: trang được phép mở bình thường, trang bị chặn hiển thị thông báo thay vì nội dung. Menu trên thanh bên cũng chỉ còn mục được phép.

### 3.3. Giao diện và tương tác

| Kiểm tra | Kết quả |
| :--- | :--- |
| Menu nhân viên chỉ gồm 4 mục được phép | Đạt |
| Nút mở menu hiển thị trên màn hình hẹp | Đạt (`flex`) |

### 3.4. Luồng nghiệp vụ mô phỏng

| Bước | Kết quả |
| :--- | :--- |
| KCS có 2 phiếu chờ kiểm định | Đạt |
| KCS xác nhận phiếu đạt, `đạt = nhập` (145 = 145), trạng thái `DA_XAC_NHAN` | Đạt |
| Bảng công 11/2026 ban đầu đang mở | Đạt |
| HR khóa được bảng công 11/2026 | Đạt |
| HR duyệt được đơn từ (3 đơn chờ duyệt) | Đạt |
| Sau khi xử lý hết phiếu chặn, không còn phiếu `CHO_KCS`/`TRA_LAI_SUA` | Đạt |
| Nút tính lương bật khi đủ điều kiện | Đạt |
| Tính lương tạo 16 phiếu nháp | Đạt |
| Chốt kỳ chuyển 16 phiếu sang `DA_CHOT` | Đạt |
| Nhân viên chỉ thấy phiếu lương của chính mình | Đạt |
| Phiếu lương hiển thị đủ 13 khoản mục | Đạt |
| Phiếu lương hiển thị đủ 4 tổng | Đạt |
| Đặt lại dữ liệu demo xóa thay đổi cục bộ | Đạt |
| Sau khi đặt lại, trang đăng nhập nạp lại 6 tài khoản | Đạt |

## 4. Kiểm tra console, mạng và tài nguyên (15/15)

Mở lần lượt 15 trang bằng tài khoản ADMIN, bật theo dõi `Runtime` và `Network`:

- 0 lỗi `Runtime.exceptionThrown`.
- 0 lỗi `console.error`.
- 0 yêu cầu mạng thất bại.
- 0 phản hồi HTTP ≥ 400.

## 5. Kiểm tra responsive (12/12)

| Độ rộng | Trang kiểm tra | Tràn ngang | Nút menu |
| :---: | :--- | :---: | :---: |
| 390 px | dashboard, employees, attendance, payroll, payslips, reports | 0 px | Hiển thị |
| 768 px | 6 trang trên | Âm (không tràn) | Hiển thị |

Bảng dài nằm trong vùng cuộn riêng, không làm tràn toàn trang.

## 6. Kiểm tra định dạng và tiếng Việt (3/3)

| Kiểm tra | Kết quả |
| :--- | :--- |
| Giao diện hiển thị tiếng Việt có dấu, mã hóa UTF-8 | Đạt |
| Ngày hiển thị dạng `dd/MM/yyyy` | Đạt |
| Tiền hiển thị dạng `1.234.567 đ` | Đạt |

Dữ liệu trong JSON vẫn dùng ngày ISO `yyyy-MM-dd`; chỉ hiển thị mới chuyển định dạng.

## 7. Cú pháp PHP (21/21)

`php -l` trên toàn bộ 21 tệp PHP trong `frontend/`: 0 lỗi.

## 8. Trạng thái tải / rỗng / lỗi

Đã kiểm tra bằng quan sát giao diện và mã nguồn:

- **Đang tải:** bảng hiển thị skeleton trước khi dữ liệu mock trả về.
- **Rỗng:** bộ lọc không có kết quả hiển thị khối thông báo rỗng, không để bảng trắng.
- **Lỗi:** chế độ `API` khi chưa có backend hiển thị thông báo lỗi rõ ràng, không tự quay về MOCK.
- **Thành công:** thao tác thêm/sửa/duyệt/khóa hiển thị thông báo thành công.

## 9. Lỗi phát hiện và xử lý

| Mã | Mô tả | Trạng thái |
| :--- | :--- | :--- |
| — | Không phát hiện lỗi chức năng trong đợt kiểm thử cuối | — |

Trong quá trình phát triển có sửa hai lỗi nội bộ: sai đường dẫn tệp `production.php` khi tạo lần đầu (đã chuyển về đúng `frontend/pages/`) và điều kiện đếm tài khoản demo trong script kiểm thử (script so sánh số với `true`; đã sửa script, không phải lỗi website).

## 10. Giới hạn của đợt kiểm thử

- Không kiểm thử xác thực, phân quyền, ghi dữ liệu phía server vì chưa có backend.
- Không kiểm thử trên Safari, Firefox, trình duyệt di động thật; chỉ Edge headless và mô phỏng kích thước.
- Không kiểm thử tải đồng thời, vì dữ liệu là mock cục bộ.
- Không kiểm thử upload hosting (xem `GUIDES-002-INFINITYFREE-DEPLOY.md`, MM-028 đang BLOCKED).
