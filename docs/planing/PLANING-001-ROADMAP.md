# LỘ TRÌNH TRIỂN KHAI DỰ ÁN

Cập nhật 29/12/2026: tiếp tục Phase04–06 theo D20–D22; chủ dự án đã xác nhận đăng nhập hosted. Tái tính/so bản nháp thay dấu nguồn, T4 test-only, phụ cấp trọn kỳ; SQL/DB đóng băng. Kết quả hiện hành REPORTS-013, checklist37/48 gồm28 mock lịch sử/9 local, chưa phải tỷ lệ sẵn sàng vận hành. Chưa Phase07.

Cập nhật 26/12/2026. Kế hoạch chi tiết duy nhất là PLANING-002; bằng chứng mới ở REPORTS-009 và TESTING-002. Chủ dự án đã cho phép hoàn thiện Phase 04–06, dừng trước Phase 07. Mốc dừng Phase 03 chỉ còn là lịch sử đợt mock.

## Kiến trúc có hiệu lực

| Thành phần | Triển khai |
|---|---|
| Frontend | PHP render + Bootstrap 3.4.1/jQuery + JavaScript, InfinityFree htdocs/maymac/ |
| API | Java 17, Spring Boot 3.3.5, Maven, Docker trên Render |
| CSDL | PostgreSQL trên Supabase; kiểm thử cô lập bằng PostgreSQL 17 |
| Xác thực | BCrypt, session server, CSRF, exact-origin CORS, cookie HttpOnly/Secure/SameSite=None |
| Nghiệp vụ | 6 vai trò, nhập công thủ công, 4 lớp nhân viên, 13 khoản lương BigDecimal |

PHP không kết nối CSDL, không xử lý nghiệp vụ/tính lương. Client chỉ gọi Java; không fallback mock hoặc lưu nghiệp vụ vào localStorage.

## Tám giai đoạn

| Phase | Trạng thái/phạm vi |
|---|---|
| 00–02 | Lịch sử: chuẩn bị, giao diện 15 trang, nghiệm thu mock nội bộ; không phải nghiệm thu API thật |
| 03 | Lịch sử kiểm thử mock giữ nguyên; MM-028 chờ kiểm chứng website tích hợp đã upload |
| 04 | Schema 21 bảng, seed 6 vai trò, ràng buộc/snapshot, kiểm chứng PostgreSQL thật; điểm mở xem D15–D16 |
| 05 | Đã triển khai auth, DTO/resource/workspace, workflow KCS/công/đơn/lương; T4 Hỗ trợ/KCS hoãn theo chủ dự án |
| 06 | Tích hợp client API và kiểm thử local; live Render/Supabase/InfinityFree còn cần truy cập và bằng chứng |
| 07 | PENDING: chủ dự án rà soát/nghiệm thu, chưa thực hiện |

## Thứ tự hoàn tất còn lại

1. Hoàn tất kiểm chứng bản sửa hiện tại trên PostgreSQL cô lập; giữ nguyên dữ liệu live.
2. Push bản đã review được; build Docker Java 17, kiểm tra Render health/JDBC/TLS/log.
3. Xác minh endpoint và cookie cross-site trong trình duyệt thật rồi mới điền API_BASE_URL production, upload các tệp frontend cần thiết vào /maymac/.
4. Kiểm thử hosted E2E đủ sáu vai trò. T4 HO_TRO_KCS và quy tắc phụ cấp đổi giữa kỳ cần phiên sau; không chốt kỳ có nhóm bị hoãn.
5. Chỉ chuyển sang Phase 07 khi chủ dự án xem kết quả và cho phép.

## Rủi ro và giới hạn

Cookie bên thứ ba có thể bị chặn. Supabase cần kiểm tra đúng Connect/Session pooler, không đoán hostname hoặc hạ TLS. Cùng origin InfinityFree chứa các web khác: chúng phải đáng tin cậy. Danh sách/workspace hiện phù hợp bộ dữ liệu đồ án nhỏ, chưa phân trang server. Giới hạn login/khóa ghi hiện trong một instance; cần thiết kế mở rộng khi tải tăng. Không chứng nhận tuân thủ pháp luật tiền lương.

## 5. Lịch sử thay đổi

- **2.0 — 09/12/2026:** Viết lại theo 8 phase của checklist; chuyển giao diện sang PHP thuần + Bootstrap 3, CSDL MySQL, backend Java REST; bỏ Thymeleaf, Bootstrap 5, Supabase/PostgreSQL khỏi kế hoạch hiện hành. Nội dung chi tiết của phiên bản 1.0 vẫn được tham chiếu qua các tài liệu thiết kế gốc trong `docs/designs/` và `docs/specifications/`.
- **1.0 — 26/11/2026:** Đề xuất ban đầu 6 giai đoạn, Spring Boot + Thymeleaf + Bootstrap 5, Supabase/PostgreSQL. Không còn hiệu lực.

- **3.0 — 24–26/12/2026:** Chủ dự án chốt lại PHP/Bootstrap 3 → Java Render Docker → PostgreSQL Supabase; cho phép Phase 04–06. Tái sử dụng mã Java hiện có và lịch sử mock, không quay lại MySQL/PHP nghiệp vụ.
