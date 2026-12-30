# UPLOAD FRONTEND INFINITYFREE

Chủ dự án xác nhận đã upload frontend tại https://kquoc-project.free.je/maymac/ ngày 24/12/2026. Không còn ghi nhận thiếu tài khoản/quyền upload. Chưa kiểm chứng độc lập HTTPS/smoke test bản mới.

Hướng dẫn cập nhật thủ công, xóa file mock cũ, cấu hình Render và kiểm thử: [GUIDES-003](GUIDES-003-RENDER-SUPABASE-DEPLOY.md), mục 6.

Chỉ upload nội dung frontend vào htdocs/maymac/. Không upload .env, backend, SQL, logs, docs, target hay .git. API và Supabase là các bước riêng.

## Sửa thông báo thiếu URL API (27/12/2026)

`API_BASE_URL` phải chứa đầy đủ đường dẫn `/api/v1`, không chỉ domain. Domain Render chủ dự án đã chọn được giữ nguyên: `https://maymac.onrender.com/api/v1`. Đây là sửa cấu hình gọi API; chưa chứng minh dịch vụ đang hoạt động hoặc phiên đăng nhập xuyên site thành công.

Upload đè đúng các tệp sau vào `htdocs/maymac/`, giữ cấu trúc thư mục: `index.php`, `login.php`, `config/config.js`, `includes/footer.php`, `includes/sidebar.php`. Trang gốc chuyển tới `/maymac/login.php`; logo trong ứng dụng về dashboard. Trang đăng nhập và các trang nội bộ thêm phiên bản theo thời gian sửa config để trình duyệt lấy cấu hình mới.

Sau khi upload, tải lại bằng Ctrl+F5. Kiểm tra Network: config phải có URL kết thúc bằng `/api/v1`; đăng nhập bắt đầu bằng GET `https://maymac.onrender.com/api/v1/auth/csrf`. Kiểm tra riêng GET `/api/v1/health` trả HTTP 200 và nội dung trạng thái; lỗi mạng/5xx cần xử lý trên Render trước. Nếu xuất hiện lỗi CORS/cookie, giữ CSRF và CORS theo cấu hình đã duyệt, ghi nhận lỗi để kiểm tra tiếp. Không coi hết thông báo cấu hình là đã nghiệm thu đăng nhập.
