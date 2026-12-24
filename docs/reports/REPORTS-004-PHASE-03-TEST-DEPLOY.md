# BÁO CÁO PHASE 03 — KIỂM THỬ VÀ TRIỂN KHAI WEBSITE DEMO

- Ngày thực hiện: 09/12/2026.
- Phạm vi: Phase 03 trong checklist (MM-025 → MM-029).
- Trạng thái: **Hoàn thành phần kiểm thử và chuẩn bị triển khai**; MM-028 **BLOCKED** vì chưa có quyền hosting.

## 1. Công việc đã thực hiện

| Mã | Nội dung | Kết quả |
| :--- | :--- | :--- |
| MM-025 | Kiểm thử điều hướng, form, lọc, CRUD mô phỏng, KCS, duyệt đơn, khóa công, bảng lương/phiếu lương, đặt lại dữ liệu | Đạt; 108/108 kiểm tra hành vi |
| MM-026 | Kiểm thử menu, phạm vi 6 vai trò, truy cập URL trực tiếp, responsive, tiếng Việt, tiền/ngày | Đạt; 90/90 ma trận vai trò–trang, 12/12 responsive, 3/3 định dạng |
| MM-027 | Kiểm tra cú pháp PHP, console/mạng, đường dẫn tài nguyên; chuẩn bị hướng dẫn upload | Đạt; 21/21 tệp PHP hợp lệ, 15/15 trang không lỗi console/mạng, có hướng dẫn triển khai |
| MM-028 | Deploy InfinityFree qua HTTPS và smoke test | **BLOCKED** — chưa có tài khoản/quyền upload; đã có quy trình và danh sách kiểm tra |
| MM-029 | Báo cáo giai đoạn, lỗi, kết quả test, giới hạn mock, hướng dẫn demo; cập nhật README/checklist | Đạt; báo cáo này, `TESTING-001`, `GUIDES-001`, `GUIDES-002`, README và checklist đã cập nhật |

## 2. Kết quả kiểm thử

Chi tiết tại `docs/testing/TESTING-001-FRONTEND.md`.

| Nhóm kiểm tra | Kết quả |
| :--- | :--- |
| Chức năng và luồng mô phỏng | 108/108 đạt |
| Console/runtime/tài nguyên trên 15 trang | 0 lỗi |
| Responsive 390 px và 768 px | 12/12 đạt |
| Định dạng tiếng Việt, ngày, tiền | 3/3 đạt |
| Cú pháp PHP | 21/21 tệp hợp lệ |

Các luồng chính đã xác minh trên trình duyệt thật (Edge headless):

1. Chưa đăng nhập bị chuyển về `login.php`.
2. 6 vai trò đăng nhập được, menu và trang bị chặn đúng ma trận.
3. KCS xác nhận phiếu đạt với `đạt = nhập` 145 = 145, trạng thái `DA_XAC_NHAN`.
4. HR khóa bảng công 11/2026 và duyệt 3 đơn chờ.
5. Không còn phiếu chặn; tính lương tạo 16 phiếu nháp; chốt kỳ chuyển 16 phiếu sang `DA_CHOT`.
6. Nhân viên chỉ thấy phiếu của mình; phiếu đủ 13 khoản mục và 4 tổng.
7. Đặt lại dữ liệu demo hoạt động, trang đăng nhập nạp lại 6 tài khoản.

## 3. Lỗi và xử lý

| Lỗi | Mức độ | Xử lý | Trạng thái |
| :--- | :--- | :--- | :--- |
| `production.php` lần đầu ghi sai thư mục ngoài dự án | Trung bình | Đã chuyển về `frontend/pages/production.php`, xóa thư mục thừa | Đã sửa |
| Script smoke so sánh số lượng tài khoản demo với `true` | Thấp (chỉ ảnh hưởng script test) | Sửa điều kiện kiểm tra trong script | Đã sửa |
| Không phát hiện lỗi giao diện/chức năng khác | — | — | — |

Không có báo lỗi nào cần mở tệp `docs/bugs/`.

## 4. Triển khai

- Hướng dẫn local: `docs/guides/GUIDES-001-LOCAL-SETUP.md`.
- Hướng dẫn InfinityFree: `docs/guides/GUIDES-002-INFINITYFREE-DEPLOY.md`.
- Đã xác định rõ danh sách tệp được upload (`frontend/`), danh sách cấm upload (backend, SQL, docs, logs, `.env`, `.git`).
- Chưa upload và chưa có URL công khai. **Không tuyên bố đã deploy.**

## 5. Giới hạn của bản demo

- Đăng nhập, phân quyền và dữ liệu là mô phỏng phía trình duyệt; không phải bảo mật thật.
- Không có backend Java, không có MySQL, không có xác thực server.
- Không có công thức lương trong PHP/JS; số liệu lương là fixture cố định.
- Không có chấm công tự động, máy chấm công, GPS, QR hoặc nhập Excel.
- Thay đổi chỉ lưu trong `localStorage` của từng trình duyệt.
- Chưa kiểm thử trên Firefox, Safari hoặc thiết bị di động thật.
- Chưa kiểm thử khả năng chịu tải và dữ liệu đồng thời.

## 6. Việc cần chủ dự án quyết định

1. Cung cấp tài khoản InfinityFree, tên miền và quyền upload để hoàn tất MM-028.
2. Xác nhận cách cộng tổng D11 (`tong_thu_nhap` = T1–T5, `tong_phu_cap_thuong` = T6–T9) trước Phase 04.
3. Quyết định xử lý skeleton Java/Supabase cũ ở thư mục gốc (D10).
4. Duyệt mốc dừng để chuyển sang Phase 04.

## 7. Kết luận

Phase 03 đạt mục tiêu kiểm thử và chuẩn bị triển khai. Website có thể trình diễn đầy đủ 6 vai trò, 15 trang, 4 nhóm nhân sự và phiếu lương 13 khoản mục trên máy local. Phần deploy công khai chưa thực hiện và được ghi nhận BLOCKED, không báo cáo sai trạng thái.
