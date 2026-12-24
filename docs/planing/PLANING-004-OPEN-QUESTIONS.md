# ĐIỂM CHƯA THỐNG NHẤT & PHƯƠNG ÁN ĐỀ XUẤT

> Cập nhật được chủ dự án chốt ngày 24/12/2026: frontend đã upload tại https://kquoc-project.free.je/maymac/; API dùng Render/Docker, CSDL dùng Supabase/PostgreSQL, thay thế định hướng MySQL/InfinityFree cũ. Công thức theo SPECIFICATIONS-001, tổng D11 (T1–T5, T6–T9, K1–K4) và ma trận quyền được chấp thuận cho đồ án. Trạng thái hiện tại xem README và REPORTS-005; nội dung cũ bên dưới được giữ để truy vết, không dùng nhãn mock hoặc MySQL làm cấu hình triển khai mới.


- Lập ngày 09/12/2026, cập nhật trong Phase 00.
- Nguyên tắc: không tự sửa đặc tả nguồn, không tự quyết nội dung ảnh hưởng nghiệp vụ, quyền hoặc dữ liệu.
- Các mã D01–D09 trùng với mục 5 của `PLANING-002-DEVELOPMENT-CHECKLIST.md`; D10 trở đi là phát hiện khi rà soát repository.

## 1. Vấn đề đang mở

| Mã | Vấn đề | Nguồn | Ảnh hưởng | Phương án đề xuất | Trạng thái |
| :---: | :--- | :--- | :--- | :--- | :--- |
| D01 | Backend Render không kết nối được MySQL InfinityFree (gói miễn phí chặn remote MySQL) | Checklist mục 5, quy tắc mục 4 | Không thể triển khai production đúng kiến trúc ban đầu | Giữ nguyên kiến trúc cho đồ án; trước Phase 06 chốt phương án CSDL/hosting khác hoặc chấp nhận demo local. Không dùng PHP làm proxy | Mở — chưa cần cho Phase 00–03 |
| D02 | Chưa chốt JDK, phiên bản Spring Boot, cơ chế xác thực | Checklist mục 5 | Ảnh hưởng Phase 05 | Đề xuất Java 17 + Spring Boot 3.x + JWT; chốt trước Phase 05 | Mở |
| D03 | Enum khác nhau giữa tài liệu (`HIEU_LUC`/`DANG_HUONG`, `DI_TRE`/`DI_MUON`, `DA_CHOT`/`DA_KHOA`) | DESIGNS-002, SPECIFICATIONS-001 | Sai lệch schema/API | Dùng `DANG_HUONG`, `DI_MUON`, kỳ lương `DA_KHOA`, phiếu lương `DA_CHOT`; chốt ở Phase 04 | Mở — UI dùng theo đề xuất |
| D04 | Mã 13 khoản mục và cách nhóm tổng không thống nhất | SPECIFICATIONS-001 mục 2 và mục 3 | Sai tổng lương, sai phiếu lương | Chốt mã `T1..T9`, `K1..K4`; xem D11 | Mở |
| D05 | Thiếu thông tin người phụ thuộc, mức đóng BH, hợp đồng, hiệu lực phụ cấp/chính sách, chuyển chuyền, khóa công | DESIGNS-002 | Thiếu trường dữ liệu | Bổ sung tối thiểu ở Phase 04; UI Phase 02 chỉ hiển thị trường đã có | Mở |
| D06 | Công thức T3, T4, T5, T6, T8, K1–K4 chưa đủ điều kiện, đơn giá giờ, OT may khoán, thâm niên, công hưởng lương | SPECIFICATIONS-001 | Không thể cài công thức thật | Phase 02 dùng fixture có nhãn giả định; Phase 05 chỉ cài phần được duyệt | Mở |
| D07 | Cách giữ lịch sử khi KCS trả sửa, đơn giá thay đổi, dữ liệu kỳ đã chốt | DESIGNS-001 (UC08) | Đếm lặp sản lượng, sai lương kỳ cũ | Chốt quy tắc snapshot và chống đếm lặp ở Phase 04 | Mở |
| D08 | Quyền HR/TT nhập công, duyệt đơn ngoài chuyền, quyền Admin và tài khoản không gắn nhân viên | Checklist mục 5 | Ma trận quyền chưa chốt | Phase 02 mô phỏng theo ma trận đề xuất; xác nhận trước Phase 05 | Mở |
| D09 | Xuất PDF/Excel nâng cao và deadline nộp | Checklist mục 5 | Phạm vi Phase 05 | In bằng trình duyệt ở Phase 02–03; PDF/Excel để sau | Mở |
| D10 | Repository còn mã nguồn Spring Boot + Supabase/PostgreSQL của kế hoạch cũ (`pom.xml`, `src/`, `supabase/`, `Dockerfile`, `.env`) | Hiện trạng repository | Hai bộ công nghệ song song, dễ nhầm phạm vi; `.env` chứa cấu hình kết nối | Không xóa trong đợt này. Phase 04–05 chuyển vào `backend/` hoặc loại bỏ theo quyết định của chủ dự án; `.env` đã nằm trong `.gitignore` | Mở |
| D11 | Tổng thu nhập trong SPECIFICATIONS-001: mục 2 xếp T1–T5 vào `tong_thu_nhap`, T6–T9 vào `tong_phu_cap_thuong`; DESIGNS-002 lại ghi `tong_phu_cap_thuong` gồm cả “thưởng vượt định mức” (T5) | SPECIFICATIONS-001 mục 2, 3; DESIGNS-002 bảng 4.3 | Có thể tính sai tổng và sai phiếu lương | Đề xuất theo mục 2 của SPECIFICATIONS-001: `tong_thu_nhap` = T1–T5, `tong_phu_cap_thuong` = T6–T9; cần chủ dự án xác nhận | Mở |
| D12 | Tài liệu use-case gốc mô tả nhân viên tự chấm công và máy chấm công tự đồng bộ; checklist thay bằng chấm công thủ công do HR/TT nhập | DESIGNS-001 mục 1, 3.3; checklist MM-017 | Use-case và giao diện không khớp | Checklist là nguồn có hiệu lực; cập nhật sơ đồ use-case ở Phase 07 | Đã xử lý trong phạm vi Phase 02 |
| D13 | Số vai trò khác nhau: 5 vai trò (`ADMIN_HR`, `KE_TOAN`, `TO_TRUONG`, `KCS`, `NHAN_VIEN`) trong tài liệu cũ, 6 vai trò trong checklist | DESIGNS-002 bảng 5.1; README cũ; checklist mục 1 | Sai phân quyền | Dùng 6 vai trò: ADMIN, HR, KE_TOAN, TO_TRUONG, KCS, NHAN_VIEN | Đã xử lý trong phạm vi Phase 02 |
| D14 | Thư mục tài liệu trong quy tắc ghi `planing` (một chữ n), repository ban đầu dùng `planning` | PLANING-003 mục 3 | Liên kết tài liệu sai | Đã đổi thành `docs/planing/` theo quy tắc | Đã xử lý |

## Quyết định mới ngày 24/12/2026

- D01: đã chọn PostgreSQL/Supabase; Java Docker trên Render. Không dùng MySQL InfinityFree.
- D04, D06, D08, D11: chủ dự án chốt công thức, tổng D11 và ma trận quyền theo tài liệu. Đây là xác nhận phạm vi đồ án, không thay cho xác minh quy định pháp luật.
- D10: tái sử dụng model Java/PostgreSQL; cập nhật 6 vai trò, mã T1–K4, hai nhóm THU_NHAP/KHAU_TRU. Schema mới ở supabase/schema.sql; migrations cũ chỉ lưu lịch sử.
- Frontend đã upload theo xác nhận chủ dự án. Chưa xác minh bản cập nhật, URL Render và kết nối DB cloud.
- D02: cơ chế xác thực/CORS và API thực tế vẫn cần triển khai; frontend hiện chuẩn bị theo SPECIFICATIONS-003.

## 2. Quyết định tạm thời trong bản demo (có thể thay đổi)

Các mục dưới đây là lựa chọn kỹ thuật nhỏ, không thay đổi yêu cầu nghiệp vụ, được ghi lại để truy vết:

1. Tài khoản ADMIN demo không gắn hồ sơ nhân viên; 5 vai trò còn lại gắn với nhân sự mẫu.
2. Bộ dữ liệu demo dùng 16 nhân sự, 2 chuyền may, 1 tổ hỗ trợ, 1 phòng văn phòng, 2 mã hàng.
3. Tháng dữ liệu demo là 10/2026 (đã chốt lương) và 11/2026 (đang mở) để trình diễn cả hai trạng thái.
4. Nút “Tính lương” chỉ khả dụng khi bảng công của kỳ đã khóa và không còn phiếu sản lượng ở trạng thái `CHO_KCS`/`TRA_LAI_SUA`; phiếu nháp `MOI_NHAP` không chặn tính lương. Quy tắc này cần xác nhận ở Phase 04.
5. Phiếu lương luôn hiển thị đủ 13 dòng, kể cả giá trị 0; số liệu lấy từ fixture, gắn nhãn “dữ liệu minh họa”.
6. Phiếu sản lượng `MOI_NHAP` không được đưa vào tính lương; chỉ `DA_XAC_NHAN` mới có giá trị.
