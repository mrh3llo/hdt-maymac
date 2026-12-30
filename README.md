# MayMac — Quản lý nhân sự và tiền lương

Cập nhật 29/12/2026: chủ dự án xác nhận đăng nhập hosting thành công. Giữ PHP/Bootstrap 3/JS tại InfinityFree /maymac/, Java 17/Spring Boot 3.3.5/Maven/Docker tại Render và PostgreSQL Supabase. Không nghiệm thu Phase 07. Kết quả phiên này ở REPORTS-013; các báo cáo 009–012 là bằng chứng theo ngày, không dùng trạng thái cũ thay kết quả hiện tại.

- Frontend: 15 trang PHP/Bootstrap 3/JavaScript tại https://kquoc-project.free.je/maymac/. API client dùng https://maymac.onrender.com/api/v1; không lưu nghiệp vụ/auth vào localStorage, không fallback mock.
- Backend: Java 17/Spring Boot 3.3.5, BCrypt/session/CSRF/CORS chính xác, sáu vai trò/phạm vi; Factory, Template Method, Strategy, KCS State và BigDecimal.
- CSDL: PostgreSQL Supabase; giữ nguyên D18. Catalog live cuối 26/12: 21 bảng/145 cột; artifact local 151 cột không phải bằng chứng live. Không chạy schema/seed/upgrade/reset live.
- Payroll: D20 so bản nháp bền vững với tái tính không ghi, không cần nguon_du_lieu. So tập NV/nhóm, 13 khoản/cơ sở tính và tổng, không chỉ net; không ghi đè bản nháp khi chốt. Bản nháp đã lưu khớp với kết quả tính từ đầu vào hợp lệ hiện hành tại thời điểm chốt được kiểm soát. Không chứng minh lịch sử đầu vào chưa đổi.
- T4: Q >= D thì M × min(1,C/C_standard), Q chỉ công đoạn cuối từ định nghĩa đầy đủ và phiếu đạt trong kỳ. M=500000/D=1000 chỉ test profile/kỳ WF_2026_12; không có chính sách T4 live mặc định. Thiếu cấu hình trả lỗi, không tự thay 0.
- Phụ cấp: trọn kỳ, không prorate; meal theo công hợp lệ. Live không lưu ghi chú công; Admin không NV bị chặn ở thao tác cần actor NV.
- Concurrency: khóa advisory transaction chung các đường ghi, trước khóa hàng kỳ; READ COMMITTED, lock timeout 5s, tối đa 3 transaction transient, không retry lỗi nghiệp vụ. Snapshot đã chốt giữ bất biến.

Kết quả mới: **52/52 test Java PASS (18 PostgreSQL), 0 lỗi/skip; HTTP local API thật sáu vai trò và15 trang PASS; checklist37/48 gồm28 mock lịch sử/9 local.** Maven verify test đạt nhưng package bị chặn vì cache offline thiếu POM/dependency jar plugin; chưa JAR/Java17/Docker/browser hosted. Kết quả, số lượng và giới hạn xem [REPORTS-013](docs/reports/REPORTS-013-FROZEN-SCHEMA-PAYROLL.md). Các số 26/31 test và 36/48 task trong REPORTS-009–012 là lịch sử theo ngày; không dùng làm bằng chứng mã mới. Login hosted đã được chủ dự án xác nhận, không đồng nghĩa toàn bộ browser E2E/sáu vai trò/runtime/revision được nghiệm thu.

Dockerfile Java17 và mirror HTTPS central-only/helper retry của REPORTS-012 được giữ. Test shell cũ không thay bằng chứng build Docker, dependency resolution hoặc runtime thật. Chưa đổi công nghệ, không PHP nghiệp vụ/MySQL.

Hướng dẫn: [local](docs/guides/GUIDES-001-LOCAL-SETUP.md), [deploy](docs/guides/GUIDES-003-RENDER-SUPABASE-DEPLOY.md), [build Render](docs/guides/GUIDES-004-RENDER-BUILD-TROUBLESHOOTING.md), [dữ liệu test](docs/guides/GUIDES-005-SEED-TEST-DATA.md). Chỉ upload frontend vào htdocs/maymac/; không upload .env/SQL/backend/logs.

[Checklist](docs/planing/PLANING-002-DEVELOPMENT-CHECKLIST.md), [quyết định](docs/planing/PLANING-004-OPEN-QUESTIONS.md), [đặc tả lương](docs/specifications/SPECIFICATIONS-001-PAYROLL-FORMULA.md), [API](docs/specifications/SPECIFICATIONS-003-API-INTEGRATION.md). Dừng trước Phase 07; mô hình học thuật, không tuyên bố chứng nhận pháp lý tiền lương.
