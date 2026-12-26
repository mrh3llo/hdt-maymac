# DỮ LIỆU SEED VÀ KỊCH BẢN KIỂM THỬ

Cập nhật 25/12/2026 theo yêu cầu tạo một tài khoản cho mỗi vai trò.

## 1. Cách nạp

Chỉ dùng một database/project kiểm thử riêng, đã cài supabase/schema.sql và chưa có dữ liệu trong 21 bảng MayMac.

1. Mở Supabase SQL Editor bằng tài khoản quản trị database.
2. Chạy toàn bộ supabase/seed.sql trong một lần. Script khóa ngắn các bảng, kiểm tra trống trước khi ghi và chạy trong transaction.
3. Chạy supabase/tests/seed-check.sql ngay sau seed, trước khi tự sửa dữ liệu. PASS được phát dưới dạng NOTICE; script chỉ đọc rồi rollback transaction kiểm tra.
4. Nếu báo bảng đã có dữ liệu hoặc timeout, dừng và kiểm tra; không sửa guard, không upsert/ghi đè. Nếu SQL Editor còn transaction lỗi, chạy ROLLBACK trước thao tác tiếp theo.

Không tự chạy seed trong Docker/Render startup. Không dùng seed trên DB có dữ liệu thật. Khi cần dựng lại bộ kiểm thử, ưu tiên project/database kiểm thử mới; delete-database.sql xóa cả dữ liệu thật trong các bảng MayMac nếu dùng sai DB.

Seed cần pgcrypto (tự tạo nếu chưa có). Tên hàm crypt/gen_salt được tìm trong public/extensions theo cách cài extension. Không đổi RLS, không cấp quyền anon/authenticated, không thêm user vào Supabase Auth.

## 2. Sáu tài khoản

Mật khẩu chung chỉ dùng kiểm thử: **MayMac@Test2026!**

| Tên đăng nhập | Vai trò | Hồ sơ |
|---|---|---|
| test_admin | ADMIN | Không gắn nhân viên; quản trị chung, là người khóa bảng công tháng 11 |
| test_hr | HR | TEST_HR, văn phòng |
| test_ketoan | KE_TOAN | TEST_KT, văn phòng |
| test_totruong | TO_TRUONG | TEST_TT01, chuyền TEST_CM01 |
| test_kcs | KCS | TEST_KCS, tổ hỗ trợ |
| test_nhanvien | NHAN_VIEN | TEST_CN01, chuyền TEST_CM01 |

Mỗi hash được BCrypt cost 12 với salt riêng. Mật khẩu kiểm thử đã công khai; không dùng cho production. Tài khoản này nằm trong bảng nghiệp vụ tai_khoan, không phải Supabase Auth, tài khoản JDBC hoặc user mặc định của Spring Security.

ADMIN không có trang hồ sơ cá nhân theo ma trận frontend hiện tại. Hai nhân viên TEST_TT02 và TEST_CN02 ở chuyền TEST_CM02 không có tài khoản riêng; dùng làm dữ liệu ngoài phạm vi của test_totruong. Tổng 7 nhân viên đủ 4 nhóm lương.

## 3. Dữ liệu có sẵn

| Nhóm | Số lượng / trạng thái |
|---|---|
| Đơn vị | 2 chuyền, 1 tổ hỗ trợ, 1 văn phòng |
| Nhân viên | 7; mỗi người có đúng một bảng con |
| Phụ cấp | 3 danh mục, 21 phân bổ; 2 lịch sử điều chỉnh |
| Sản xuất | 2 mã hàng, 3 công đoạn, 7 phiếu |
| KCS | Đủ MOI_NHAP, CHO_KCS, TRA_LAI_SUA, DA_XAC_NHAN |
| Chấm công | 2 ca, 294 bản ghi; có đi muộn, nghỉ phép, OT đã duyệt |
| Đơn từ | 9 đơn: 5 chờ, 2 đã duyệt, 1 từ chối, 1 đã hủy |
| Kỳ lương | 11/2026 đã chốt/khóa công; 12/2026 đang mở/chưa khóa công |
| Phiếu lương | 7 phiếu tháng 11 đã chốt, tổng 91 dòng T1–T9/K1–K4; tháng 12 chưa có phiếu |
| Chính sách | Đủ 16 khóa MaCauHinh mà Java đang đọc |

Các tham số và số tiền là giả định để thử phần mềm. Tỷ lệ được Java đọc dạng hệ số, ví dụ 0.105. Khoản phạt đi trễ và bồi thường vật tư được đặt 0 trong bộ seed.

Phiếu tháng 11 là snapshot fixture để kiểm tra tra cứu, 13 khoản và tổng D11. Không dùng số tiền đó làm kết quả kỳ vọng của Payroll Engine hay làm bảng lương thực tế; dữ liệu lịch sử sản lượng chỉ là vài bản ghi minh họa.

## 4. Kịch bản kiểm thử API và website

1. ADMIN: danh sách đúng 6 tài khoản, khóa/mở một tài khoản khác, thay vai trò đúng quyền; không lộ hash hoặc mật khẩu cũ.
2. HR: xem/sửa hồ sơ, phụ cấp và công; duyệt đơn TT/KCS/kế toán/ngoài chuyền; kiểm tra nghỉ phép và OT đã duyệt khớp công; khóa bảng công tháng 12.
3. TO_TRUONG: chỉ thấy TEST_CM01; gửi phiếu MOI_NHAP cho KCS, sửa/nộp lại phiếu TRA_LAI_SUA; duyệt đơn công nhân thuộc chuyền, không tự duyệt đơn của mình và không sửa TEST_CM02.
4. KCS: kiểm định phiếu CHO_KCS, đối soát đạt+sửa+hỏng=nhập; còn sửa phải trả lại. Khi tái kiểm không cộng sản lượng lần hai.
5. KE_TOAN: ban đầu tính tháng 12 phải bị chặn do chưa khóa công và còn đơn/phiếu cần xử lý; xử lý xong mới tính/rà soát/chốt trong transaction. Thử tính lại bản nháp, chống trùng NV/kỳ, không sửa snapshot tháng 11.
6. NHAN_VIEN: xem đúng hồ sơ/công/đơn và phiếu đã chốt của TEST_CN01; thử truy cập ID nhân viên/phiếu khác phải bị server từ chối. Gửi và hủy đơn mới theo điều kiện.
7. Tất cả: sai mật khẩu, tài khoản bị khóa, hết phiên, CSRF và quyền API phải được kiểm tra trên server; ẩn menu không phải bằng chứng phân quyền.

## 5. Trạng thái cập nhật 26/12/2026

Java đã có controller, SecurityFilterChain, BCrypt/session/CSRF và API nghiệp vụ. Schema/seed/check đã được thực thi trên PostgreSQL 17 cô lập; kết quả mới xem TESTING-002 và REPORTS-009, thay kết luận chỉ kiểm tra cú pháp của phiên seed trước. API_BASE_URL production vẫn trống vì endpoint Render chưa được xác minh. Không đưa danh sách mật khẩu kiểm thử vào frontend.

Seed tháng 12 có HO_TRO_KCS; chức năng T4 của nhóm này đã được chủ dự án yêu cầu hoãn. Do đó không kỳ vọng nút tính lương tháng 12 của nguyên bộ seed hoàn tất/chốt đủ bốn nhóm. API phải báo 409 và rollback khi gặp nhóm này, không sửa seed/deactivate nhân viên demo chỉ để test xanh. Scenario tự động dùng database mới riêng; kiểm thử dương ba nhóm và kiểm thử rollback cho nhóm hoãn.

Chưa nạp/nâng cấp Supabase live, chưa nghiệm thu website hosting hoặc cookie cross-site. Cần deploy API đã test, kiểm tra JDBC/TLS/RLS và CORS/session rồi upload frontend theo GUIDES-003. Role PostgreSQL không phải tài khoản website.
