# BÁO CÁO PHASE 01 — NỀN TẢNG GIAO DIỆN

- Ngày thực hiện: 09/12/2026.
- Phạm vi: Phase 01 trong checklist (MM-006 → MM-010).
- Trạng thái: **Hoàn thành**.

## 1. Mục tiêu

Dựng nền tảng website PHP thuần với Bootstrap 3, layout dùng chung, đăng nhập mô phỏng, dashboard và menu theo 6 vai trò; chuẩn bị một điểm truy cập dữ liệu MOCK/API duy nhất.

## 2. Công việc đã thực hiện

| Mã | Nội dung | Kết quả |
| :--- | :--- | :--- |
| MM-006 | Khởi tạo frontend PHP, Bootstrap 3.4.1, jQuery, CSS/JS | Có `frontend/index.php`, `login.php`, `.htaccess`; thư viện nội bộ trong `assets/vendor/` (Bootstrap 3.4.1 + font Glyphicon, jQuery 1.12.4) |
| MM-007 | Layout chung: header, sidebar, footer; thành phần UI | `includes/init.php`, `header.php`, `sidebar.php`, `footer.php`; CSS cho bảng, form, modal, badge, empty, skeleton, thông báo |
| MM-008 | UI thống nhất, responsive | Bảng màu navy/xanh dương, nền sáng; breakpoint 991/767/480 px; sidebar thu gọn thành drawer trên màn hình hẹp |
| MM-009 | Đăng nhập, đăng xuất mô phỏng, dashboard, menu 6 vai trò | `login.php` có chọn nhanh 6 tài khoản demo; `main.js` kiểm tra phiên/localStorage, ẩn menu và chặn trang theo vai trò; nhãn "Chế độ trình diễn" |
| MM-010 | `config/config.js`, `assets/js/api.js`, `assets/js/main.js` | Một API client MOCK/API; MOCK đọc `mock/data.json`, ghi thay đổi vào localStorage, có nút đặt lại; không có endpoint PHP hay công thức lương trong JS |

## 3. Cấu trúc giao diện

```text
frontend/
├── assets/
│   ├── css/app.css
│   ├── js/api.js, main.js
│   ├── images/
│   └── vendor/bootstrap, jquery
├── config/config.js
├── includes/init.php, header.php, sidebar.php, footer.php
├── mock/data.json
├── pages/
├── index.php
├── login.php
└── .htaccess
```

## 4. Quy ước giao diện

- Font hệ thống Segoe UI/Roboto, cỡ chữ 14 px, tiếng Việt UTF-8.
- Màu chính: navy `#0f2038`, xanh `#2f6fed`, nền `#f4f6fa`.
- Tiền tệ: `1.234.567 đ`; ngày: `dd/MM/yyyy`; dữ liệu JSON dùng ISO `yyyy-MM-dd`.
- Trạng thái dùng badge màu: xanh lá (hoàn tất), xanh dương (đang chờ/mở), vàng (cảnh báo), đỏ (từ chối/lỗi), xám (đã khóa/hủy).
- Mọi trang đều có trạng thái tải (skeleton), rỗng (empty state), lỗi (thông báo đỏ) và thông báo thành công.

## 5. Điểm truy cập dữ liệu

- `config/config.js`: chế độ `MOCK`/`API`, nhãn 6 vai trò, nhãn trạng thái, 13 khoản mục lương.
- `assets/js/api.js`: `get/post/put/remove/reset/snapshot`; ở MOCK đọc `mock/data.json` và lưu vào khóa `maymac.mock.state.v1`; ở API gọi `/api/v1` (chưa triển khai).
- `assets/js/main.js`: định dạng tiền/ngày, bảng, modal, badge, phiên đăng nhập demo, lọc menu, hiển thị trang bị chặn, mẫu phiếu lương 13 dòng.

## 6. Kiểm chứng

- `php -l` toàn bộ 21 tệp PHP: không lỗi cú pháp.
- Trang đăng nhập tải 200 và hiển thị 6 tài khoản demo.
- Chưa đăng nhập vào `pages/dashboard.php` bị chuyển về `login.php`.
- Menu của tài khoản nhân viên chỉ còn 4 mục được phép.
- Nút mở menu hiển thị trên màn hình 390 px.
- Không có lỗi JavaScript ở 90 lượt mở trang (6 vai trò × 15 trang).

## 7. Giới hạn

- Đăng nhập và phân quyền là mô phỏng phía trình duyệt, **không phải bảo mật thật**.
- Chưa có backend, chưa có CSDL, chưa có xác thực server.
- Chế độ API sẽ báo lỗi vì backend chưa tồn tại; không tự fallback sang MOCK.

## 8. Kết luận

Phase 01 đạt nghiệm thu: website mở được bằng PHP local, không lỗi JS nghiêm trọng, menu 6 vai trò, giao diện thống nhất, có trạng thái tải/rỗng/lỗi và dùng được trên màn hình nhỏ.
