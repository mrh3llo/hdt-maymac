# THIẾT KẾ CSDL — POSTGRESQL CÓ HIỆU LỰC

Cập nhật 29/12/2026 — baseline live cuối được ghi nhận 26/12 ở logs/supabase-readonly-catalog.tsv/functions.tsv: 21 bảng/145 cột. Chưa đọc live lại trong phiên này. Artifact local 151 cột (hoặc schema(1).sql được cung cấp) không chứng minh cấu trúc live. Replica test lấy git d214d39:supabase/schema.sql, không chạy SQL lên live. D18 giữ nguyên 8 hash ở REPORTS-010.

Live thiếu cham_cong.ghi_chu, ky_luong.nguon_du_lieu và bốn cột audit tài khoản; ứng dụng nhận diện read-only, không map các cột đó làm bắt buộc. Hibernate validate, không update/create. Payroll D20 dùng bản nháp và tái tính/so sánh, không còn cần dấu nguồn. Actor NV bắt buộc trên live; ghi chú không hỗ trợ bị từ chối. Không có schema/migration/quyền mới.

Phần ERD/artifact giàu cột bên dưới giữ làm tham chiếu thiết kế lịch sử; các cột bổ sung chưa có trên baseline live, không phải hướng dẫn nâng cấp.

> D18 (26/12/2026): CSDL live đã chốt21 bảng/145 cột; SQL tham chiếu local21 bảng/151 cột giữ nguyên hash, không nâng cấp live. Sáu cột tùy chọn/audit/dấu nguồn và ràng buộc khác biệt được liệt kê chính xác ở REPORTS-010. Phần ERD/artifact151 bên dưới là tham chiếu, không chỉ dẫn sửa DB đã đóng băng.

Lịch sử trước D18: artifact supabase/schema.sql (21 bảng) từng dùng để cài mới/nâng cấp DB local. Không thực hiện hướng dẫn nâng cấp này trên live đã đóng băng; baseline hiện hành là catalog145 cột nêu trên. Seed chỉ dành DB kiểm thử trống, không upsert, không bỏ guard. Các thiết kế MySQL/20 bảng/5 vai trò bên dưới nằm trong lịch sử, không dùng làm tiêu chí hiện hành.

## Kiểu và ràng buộc

PostgreSQL UTF-8; tiền NUMERIC/DECIMAL ↔ BigDecimal; ngày DATE, giờ TIME, timestamp giờ nghiệp vụ Việt Nam; identity/sequence thay AUTO_INCREMENT. Enum varchar có CHECK, FK/UNIQUE rõ; nhân viên JOINED với đúng một trong bốn bảng con (trigger kiểm tra). Vai trò tách khỏi nhóm lương: ADMIN, HR, KE_TOAN, TO_TRUONG, KCS, NHAN_VIEN. ADMIN có thể không gắn nhân viên.

Công là nhập thủ công; gio_vao/gio_ra cũ giữ tương thích, không có máy chấm công. UNIQUE nhân viên/ngày/ca và tổng công <=1 do service kiểm tra. KCS đối soát số lượng, phiếu sửa cùng bản ghi. UNIQUE nhân viên/kỳ; deferred trigger đảm bảo đúng 13 mục duy nhất, tổng D11 khớp; trigger cấm đổi snapshot khi đã chốt. Chính sách chỉ lấy ngày áp dụng <= cuối kỳ; phụ cấp kiểm tra khoảng hiệu lực, chồng lấn/đổi giữa kỳ không tự phân bổ.

## Lịch sử artifact giàu cột, vẫn 21 bảng — không áp dụng live

| Bảng/cột | Kiểu / ý nghĩa |
|---|---|
| cham_cong.ghi_chu | varchar(255), ghi chú nhập công từ giao diện |
| ky_luong.nguon_du_lieu | text, dấu nguồn đầu vào để phát hiện thay đổi trước chốt |
| don_tu.nguoi_duyet_tai_khoan | integer FK tai_khoan, audit cả Admin không gắn nhân viên |
| phieu_san_luong.nguoi_nhap_tai_khoan / nguoi_kiem_tai_khoan | integer FK tai_khoan; nguồn nhập/kiểm server |
| lich_su_thay_doi_luong.nguoi_duyet_tai_khoan | integer FK tai_khoan |

nguoi_nhap và người duyệt lịch sử được phép NULL nếu có audit tài khoản; CHECK vẫn yêu cầu ít nhất một actor. Không gán Admin giả vào hồ sơ nhân viên. Bốn cột FK actor có index. _version không thêm cột: DTO dùng xmin của PostgreSQL, không coi đây là audit lâu dài hoặc mã phiên bản di chuyển qua backup.

## ERD hiện hành

~~~mermaid
erDiagram
    phong_ban_chuyen ||--o{ nhan_vien : thuoc
    nhan_vien ||--o| cong_nhan_may_khoan : ke_thua
    nhan_vien ||--o| cong_nhan_ho_tro_kcs : ke_thua
    nhan_vien ||--o| to_truong_chuyen : ke_thua
    nhan_vien ||--o| nv_van_phong_ky_thuat : ke_thua
    nhan_vien ||--o{ nhan_vien_phu_cap : huong
    danh_muc_phu_cap ||--o{ nhan_vien_phu_cap : phan_bo
    nhan_vien ||--o{ lich_su_thay_doi_luong : lich_su
    tai_khoan o|--o{ lich_su_thay_doi_luong : duyet
    ma_hang ||--o{ cong_doan_may : gom
    cong_doan_may ||--o{ phieu_san_luong : san_luong
    nhan_vien ||--o{ phieu_san_luong : thuc_hien
    phong_ban_chuyen ||--o{ phieu_san_luong : chuyen
    tai_khoan o|--o{ phieu_san_luong : nhap_kiem
    nhan_vien ||--o{ cham_cong : cong
    ca_lam_viec ||--o{ cham_cong : ca
    nhan_vien ||--o{ don_tu : gui
    tai_khoan o|--o{ don_tu : duyet
    ky_luong ||--o{ phieu_luong : ky
    nhan_vien ||--o{ phieu_luong : nhan
    phieu_luong ||--|{ chi_tiet_phieu_luong : muoi_ba_muc
    ky_luong ||--o| khoa_bang_cong : khoa
    tai_khoan o|--o{ khoa_bang_cong : nguoi_khoa
    nhan_vien o|--o| tai_khoan : dang_nhap
    cau_hinh_chinh_sach {
        varchar ma_cau_hinh PK
        numeric gia_tri_tham_so
        date ngay_ap_dung
    }
~~~

Sơ đồ chỉ thể hiện quan hệ chính; CHECK, trường, độ dài và index chi tiết nằm trong schema.sql. Các quan hệ người nhập/người duyệt với nhan_vien vẫn giữ để tương thích dữ liệu cũ.

## Quyền DB và bằng chứng

RLS bật trên 21 bảng, không policy mở anon/authenticated; revoke quyền truy cập browser. Java dùng payroll_backend có quyền bảng/sequence cần thiết, không dùng Data API ở frontend. Role backend là NOSUPERUSER/NOBYPASSRLS, được policy backend_only cho phép CRUD; phải giữ kín vì role này đọc/ghi được dữ liệu nghiệp vụ. Mọi authorization theo người dùng thực hiện ở Java. Cần kiểm chứng lại grants/RLS trên Supabase thật sau deploy, kết quả local không tự chứng minh live an toàn.

Bằng chứng thực thi và kiểm tra import lặp ở TESTING-002; giới hạn T4 Hỗ trợ/KCS theo quyết định D15. Snapshot tháng 11 trong seed là minh họa, không oracle cho engine. Backup/restore và upgrade: GUIDES-003.

## Lịch sử thiết kế nguồn — không dùng để cài đặt hiện tại

# THIẾT KẾ CƠ SỞ DỮ LIỆU CHI TIẾT

> Cập nhật được chủ dự án chốt ngày 24/12/2026: frontend đã upload tại https://kquoc-project.free.je/maymac/; API dùng Render/Docker, CSDL dùng Supabase/PostgreSQL, thay thế định hướng MySQL/InfinityFree cũ. Công thức theo SPECIFICATIONS-001, tổng D11 (T1–T5, T6–T9, K1–K4) và ma trận quyền được chấp thuận cho đồ án. Trạng thái hiện tại xem README và REPORTS-005; nội dung cũ bên dưới được giữ để truy vết, không dùng nhãn mock hoặc MySQL làm cấu hình triển khai mới.


**Đề tài:** Hệ thống Quản lý Nhân sự & Tính lương Đa hình cho Công ty May mặc

**Hệ quản trị CSDL đề xuất:** MySQL 8.0+ / PostgreSQL 15+ / SQL Server

**Chuẩn thiết kế:** Đạt chuẩn chuẩn hóa 3NF (Third Normal Form)

## 1. Chiến lược Ánh xạ Hướng đối tượng (OOP) sang CSDL Quan hệ

Để giải quyết bài toán kế thừa từ lớp trừu tượng `NhanVien` sang 4 nhóm lao động đặc thù của xưởng may (`CongNhanMayKhoan`, `CongNhanHoTro_KCS`, `ToTruongChuyen`, `NhanVienVanPhong_KyThuat`), hệ thống áp dụng chiến lược **Class Table Inheritance (Tách bảng cha – con / Table Per Type)**:

* **Bảng cha (`nhan_vien`):** Lưu trữ toàn bộ các thuộc tính chung (mã nhân viên, họ tên, CCCD, đơn vị trực thuộc, chế độ thai sản, trạng thái làm việc) kèm một cột phân loại (`loai_nhan_vien`).
* **Các bảng con (`cong_nhan_may_khoan`, `cong_nhan_ho_tro_kcs`, `to_truong_chuyen`, `nv_van_phong_ky_thuat`):** Mỗi bảng con lưu trữ các thuộc tính nghiệp vụ riêng biệt và sử dụng chính khóa ngoại `ma_nv` trỏ về bảng `nhan_vien` làm **Khóa chính chia sẻ (Shared Primary Key)** theo quan hệ $1 - 1$.
* **Tách danh mục Phụ cấp động (Composition & Strategy Pattern):** Thay vì thêm cứng các cột phụ cấp vào bảng `nhan_vien` (vi phạm nguyên lý *Open/Closed* khi doanh nghiệp phát sinh khoản trợ cấp mới), hệ thống tách thành 2 bảng `danh_muc_phu_cap` và `nhan_vien_phu_cap` theo quan hệ $N - N$. Thiết kế này hỗ trợ linh hoạt cả 3 nhóm chế độ đặc thù: **Phụ cấp thâm niên** (tính lũy tiến theo năm làm việc), **Trợ cấp đi lại** (khoán cố định theo tháng/vùng) và **Trợ cấp ăn uống** (tính theo ngày công đi làm thực tế).

## 2. Sơ đồ Thực thể Kết hợp Tổng thể (ERD)

```mermaid
erDiagram
    PHONG_BAN_CHUYEN ||--o{ NHAN_VIEN : "quan_ly"
    PHONG_BAN_CHUYEN ||--o{ PHIEU_SAN_LUONG : "ghi_nhan_tai"
    
    NHAN_VIEN ||--|| TAI_KHOAN : "so_huu"
    NHAN_VIEN ||--o| CONG_NHAN_MAY_KHOAN : "ke_thua"
    NHAN_VIEN ||--o| CONG_NHAN_HO_TRO_KCS : "ke_thua"
    NHAN_VIEN ||--o| TO_TRUONG_CHUYEN : "ke_thua"
    NHAN_VIEN ||--o| NV_VAN_PHONG_KY_THUAT : "ke_thua"
    NHAN_VIEN ||--o{ LICH_SU_THAY_DOI_LUONG : "co_lich_su"
    
    NHAN_VIEN ||--o{ NHAN_VIEN_PHU_CAP : "duoc_huong"
    DANH_MUC_PHU_CAP ||--o{ NHAN_VIEN_PHU_CAP : "quy_dinh_cho"
    
    MA_HANG ||--|{ CONG_DOAN_MAY : "cau_thanh_boi"
    CONG_DOAN_MAY ||--o{ PHIEU_SAN_LUONG : "thuoc_cong_doan"
    NHAN_VIEN ||--o{ PHIEU_SAN_LUONG : "thuc_hien"
    
    CA_LAM_VIEC ||--o{ CHAM_CONG : "ap_dung"
    NHAN_VIEN ||--o{ CHAM_CONG : "duoc_cham_cong"
    NHAN_VIEN ||--o{ DON_TU : "gui_don"
    
    KY_LUONG ||--o{ PHIEU_LUONG : "tong_hop_trong"
    NHAN_VIEN ||--o{ PHIEU_LUONG : "nhan_luong"
    PHIEU_LUONG ||--|{ CHI_TIET_PHIEU_LUONG : "bao_gom"

    PHONG_BAN_CHUYEN {
        varchar ma_don_vi PK
        varchar ten_don_vi
        varchar loai_don_vi
        int dinh_muc_san_luong_ngay
        varchar trang_thai
    }

    NHAN_VIEN {
        varchar ma_nv PK
        varchar ma_don_vi FK
        varchar ho_ten
        date ngay_sinh
        varchar gioi_tinh
        varchar so_cccd
        varchar so_dien_thoai
        date ngay_vao_lam
        varchar loai_nhan_vien
        boolean che_do_thai_san
        varchar trang_thai
    }

    CONG_NHAN_MAY_KHOAN {
        varchar ma_nv PK, FK
        int bac_tay_nghe
        varchar chuyen_mon_chinh
    }

    CONG_NHAN_HO_TRO_KCS {
        varchar ma_nv PK, FK
        varchar vai_tro_ho_tro
        decimal don_gia_ngay_cong
        decimal phu_cap_doc_hai
    }

    TO_TRUONG_CHUYEN {
        varchar ma_nv PK, FK
        decimal luong_co_ban
        decimal ty_le_hoa_hong_chuyen
        decimal nguong_loi_cho_phep
    }

    NV_VAN_PHONG_KY_THUAT {
        varchar ma_nv PK, FK
        decimal luong_co_ban
        decimal he_so_luong
        int so_nguoi_phu_thuoc
        varchar chuc_danh
    }

    DANH_MUC_PHU_CAP {
        varchar ma_phu_cap PK
        varchar ten_phu_cap
        varchar phuong_thuc_tinh
        decimal don_gia_mac_dinh
        boolean mien_thue_tncn
        varchar trang_thai
    }

    NHAN_VIEN_PHU_CAP {
        int id PK
        varchar ma_nv FK
        varchar ma_phu_cap FK
        decimal muc_huong_ap_dung
        date ngay_hieu_luc
        date ngay_het_han
        varchar trang_thai
    }

    LICH_SU_THAY_DOI_LUONG {
        int id PK
        varchar ma_nv FK
        varchar loai_dieu_chinh
        decimal gia_tri_cu
        decimal gia_tri_moi
        date ngay_hieu_luc
        varchar ly_do
        varchar nguoi_duyet FK
    }

    MA_HANG {
        varchar ma_hang PK
        varchar ten_san_pham
        varchar khach_hang
        int so_luong_dat_hang
        decimal ngan_sach_don_gia
        date ngay_bat_dau
        date han_giao_hang
        varchar trang_thai
    }

    CONG_DOAN_MAY {
        varchar ma_cong_doan PK
        varchar ma_hang FK
        varchar ten_cong_doan
        int thu_tu_cong_doan
        decimal don_gia_cong_doan
        int dinh_muc_ngay
        decimal he_so_kho
    }

    PHIEU_SAN_LUONG {
        int ma_phieu PK
        varchar ma_nv FK
        varchar ma_cong_doan FK
        varchar ma_don_vi FK
        date ngay_lam_viec
        int so_luong_nhap
        int so_luong_dat
        int so_luong_sua_lai
        int so_luong_hong
        varchar trang_thai
        varchar nguoi_nhap FK
        varchar nguoi_kiem_kcs FK
        varchar ghi_chu_kcs
    }

    CA_LAM_VIEC {
        varchar ma_ca PK
        varchar ten_ca
        time gio_bat_dau
        time gio_ket_thuc
        decimal he_so_ca
    }

    CHAM_CONG {
        int id PK
        varchar ma_nv FK
        varchar ma_ca FK
        date ngay_cham_cong
        datetime gio_vao
        datetime gio_ra
        decimal so_cong_ghi_nhan
        decimal so_gio_ot
        decimal he_so_ot
        varchar trang_thai_cong
    }

    DON_TU {
        int ma_don PK
        varchar ma_nv FK
        varchar loai_don
        datetime tu_thoi_gian
        datetime den_thoi_gian
        varchar ly_do
        varchar trang_thai
        varchar nguoi_duyet FK
        datetime ngay_duyet
    }

    KY_LUONG {
        varchar ma_ky_luong PK
        int thang
        int nam
        date ngay_bat_dau
        date ngay_ket_thuc
        decimal so_ngay_cong_chuan
        varchar trang_thai
    }

    CAU_HINH_CHINH_SACH {
        varchar ma_cau_hinh PK
        varchar ten_chinh_sach
        decimal gia_tri_tham_so
        varchar don_vi_tinh
        date ngay_ap_dung
    }

    PHIEU_LUONG {
        varchar ma_phieu_luong PK
        varchar ma_ky_luong FK
        varchar ma_nv FK
        varchar loai_nv_tai_thoi_diem
        decimal tong_thu_nhap
        decimal tong_phu_cap_thuong
        decimal tong_khau_tru
        decimal luong_thuc_lanh
        varchar trang_thai
        datetime ngay_tao
    }

    CHI_TIET_PHIEU_LUONG {
        int id PK
        varchar ma_phieu_luong FK
        varchar nhom_khoan_muc
        varchar dien_giai
        decimal so_luong_hoac_ty_le
        decimal don_gia
        decimal thanh_tien
    }

    TAI_KHOAN {
        int id PK
        varchar ma_nv FK
        varchar ten_dang_nhap
        varchar mat_khau_hash
        varchar vai_tro
        boolean trang_thai_hoat_dong
    }
```

## 3. Sơ đồ Ánh xạ Kế thừa, Phụ cấp & Vòng đời Dữ liệu

### 3.1. Sơ đồ Ánh xạ Kế thừa & Phụ cấp Động

Minh họa cách `PayrollService` truy xuất dữ liệu từ bảng cha `nhan_vien`, kết nối $1 - 1$ với các bảng con chuyên biệt và kết hợp $1 - N$ với các chế độ phụ cấp đang có hiệu lực:

```mermaid
flowchart TD
    NV["<b>NHAN_VIEN (Bảng Cha)</b><br/>PK: ma_nv | loai_nhan_vien | ngay_vao_lam | che_do_thai_san"]
    
    CNM["<b>CONG_NHAN_MAY_KHOAN</b><br/>PK, FK: ma_nv<br/>bac_tay_nghe | chuyen_mon_chinh"]
    CNHT["<b>CONG_NHAN_HO_TRO_KCS</b><br/>PK, FK: ma_nv<br/>vai_tro_ho_tro | don_gia_ngay_cong | phu_cap_doc_hai"]
    TTC["<b>TO_TRUONG_CHUYEN</b><br/>PK, FK: ma_nv<br/>luong_co_ban | ty_le_hoa_hong_chuyen | nguong_loi_cho_phep"]
    NVVP["<b>NV_VAN_PHONG_KY_THUAT</b><br/>PK, FK: ma_nv<br/>luong_co_ban | he_so_luong | so_nguoi_phu_thuoc"]

    NVPC["<b>NHAN_VIEN_PHU_CAP (Phân bổ)</b><br/>PK: id | FK: ma_nv, ma_phu_cap<br/>muc_huong_ap_dung | ngay_hieu_luc"]
    DMPC["<b>DANH_MUC_PHU_CAP (Chính sách)</b><br/>PK: ma_phu_cap (PC_THAM_NIEN, TC_DI_LAI, TC_AN_UONG)<br/>phuong_thuc_tinh | don_gia_mac_dinh | mien_thue_tncn"]

    NV -- "loai = 'MAY_KHOAN' (1:1)" --> CNM
    NV -- "loai = 'HO_TRO_KCS' (1:1)" --> CNHT
    NV -- "loai = 'TO_TRUONG' (1:1)" --> TTC
    NV -- "loai = 'VAN_PHONG' (1:1)" --> NVVP

    NV -- "hưởng nhiều phụ cấp (1:N)" --> NVPC
    DMPC -- "định nghĩa quy tắc (1:N)" --> NVPC
```

### 3.2. Sơ đồ Trạng thái Phiếu Sản Lượng (`phieu_san_luong`)

Áp dụng **State Pattern** kiểm soát dữ liệu đầu vào cho hàm tính lương sản phẩm của công nhân may:

```mermaid
stateDiagram-v2
    [*] --> MOI_NHAP : Thư ký chuyền nhập cuối ca
    MOI_NHAP --> CHO_KCS : Chuyển giao KCS kiểm đếm
    CHO_KCS --> DA_XAC_NHAN : Đạt chuẩn chất lượng (Được tính lương)
    CHO_KCS --> TRA_LAI_SUA : Phát hiện hàng lỗi (Rework)
    TRA_LAI_SUA --> CHO_KCS : Công nhân sửa xong & nộp lại
    DA_XAC_NHAN --> [*]
```

## 4. Từ điển Dữ liệu Chi tiết (Data Dictionary)

### Phân hệ 1: Tổ chức, Kế thừa Nhân sự & Chế độ Phụ cấp

#### Bảng 1.1: `phong_ban_chuyen` (Phòng ban & Dây chuyền sản xuất)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_don_vi` | `VARCHAR(20)` | `PK` | Mã định danh đơn vị (VD: `CHUYEN_01`, `PHONG_KT`) | 
| `ten_don_vi` | `VARCHAR(100)` | `NOT NULL` | Tên đầy đủ của chuyền may hoặc phòng ban | 
| `loai_don_vi` | `VARCHAR(20)` | `NOT NULL` | Phân loại: `CHUYEN_MAY`, `TO_HO_TRO`, `VAN_PHONG` | 
| `dinh_muc_san_luong_ngay` | `INT` | `DEFAULT 0` | Chỉ tiêu sản lượng chung của chuyền/ngày (áp dụng cho chuyền may) | 
| `trang_thai` | `VARCHAR(20)` | `DEFAULT 'HOAT_DONG'` | Trạng thái hoạt động: `HOAT_DONG`, `TAM_NGUNG` | 

#### Bảng 1.2: `nhan_vien` (Bảng cha - Lớp trừu tượng `NhanVien`)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_nv` | `VARCHAR(20)` | `PK` | Mã nhân viên/công nhân duy nhất (VD: `CN00125`) | 
| `ma_don_vi` | `VARCHAR(20)` | `FK, NOT NULL` | Tham chiếu `phong_ban_chuyen(ma_don_vi)` | 
| `ho_ten` | `VARCHAR(100)` | `NOT NULL` | Họ và tên đầy đủ | 
| `ngay_sinh` | `DATE` | `NOT NULL` | Ngày tháng năm sinh | 
| `gioi_tinh` | `VARCHAR(10)` | `NOT NULL` | Giá trị: `NAM`, `NU` | 
| `so_cccd` | `VARCHAR(20)` | `UNIQUE, NOT NULL` | Số Căn cước công dân (dùng kê khai BHXH & Thuế) | 
| `so_dien_thoai` | `VARCHAR(15)` | `NOT NULL` | Số điện thoại liên hệ | 
| `ngay_vao_lam` | `DATE` | `NOT NULL` | Ngày bắt đầu ký hợp đồng lao động (căn cứ tính **Phụ cấp thâm niên**) | 
| `loai_nhan_vien` | `VARCHAR(25)` | `NOT NULL` | Cột phân loại kế thừa: `MAY_KHOAN`, `HO_TRO_KCS`, `TO_TRUONG`, `VAN_PHONG` | 
| `che_do_thai_san` | `BOOLEAN` | `DEFAULT FALSE` | `TRUE` nếu đang mang thai từ tháng thứ 7 hoặc nuôi con nhỏ $< 12$ tháng (hưởng đặc quyền về sớm 1h nguyên lương) | 
| `trang_thai` | `VARCHAR(20)` | `DEFAULT 'DANG_LAM'` | Trạng thái: `DANG_LAM`, `NGHI_THAI_SAN`, `DA_NGHI_VIEC` | 

#### Bảng 1.3: `cong_nhan_may_khoan` (Bảng con 1 - Công nhân may trực tiếp)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_nv` | `VARCHAR(20)` | `PK, FK` | Tham chiếu `nhan_vien(ma_nv)` (Quan hệ $1 - 1$) | 
| `bac_tay_nghe` | `INT` | `CHECK (1..7)` | Bậc thợ may từ bậc 1 đến bậc 7 (ảnh hưởng hệ số thưởng tay nghề) | 
| `chuyen_mon_chinh` | `VARCHAR(100)` | `NULL` | Nhóm máy/công đoạn sở trường (VD: *Máy 1 kim, Vắt sổ, Tra cổ*) | 

#### Bảng 1.4: `cong_nhan_ho_tro_kcs` (Bảng con 2 - Tổ cắt, ủi, đóng gói, KCS)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_nv` | `VARCHAR(20)` | `PK, FK` | Tham chiếu `nhan_vien(ma_nv)` (Quan hệ $1 - 1$) | 
| `vai_tro_ho_tro` | `VARCHAR(30)` | `NOT NULL` | Phân nhóm: `KCS`, `TO_CAT`, `TO_UI`, `DONG_GOI` | 
| `don_gia_ngay_cong` | `DECIMAL(15,2)` | `NOT NULL` | Mức lương khoán theo 1 ngày công chuẩn (VNĐ) | 
| `phu_cap_doc_hai` | `DECIMAL(15,2)` | `DEFAULT 0` | Phụ cấp môi trường nhiệt/bụi vải đặc thù theo vị trí công việc (tổ Ủi, Cắt) | 

#### Bảng 1.5: `to_truong_chuyen` (Bảng con 3 - Tổ trưởng quản lý chuyền)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_nv` | `VARCHAR(20)` | `PK, FK` | Tham chiếu `nhan_vien(ma_nv)` (Quan hệ $1 - 1$) | 
| `luong_co_ban` | `DECIMAL(15,2)` | `NOT NULL` | Lương cứng cơ bản hàng tháng (VNĐ) | 
| `ty_le_hoa_hong_chuyen` | `DECIMAL(5,4)` | `NOT NULL` | Tỷ lệ % hoa hồng trích trên tổng giá trị gia công của chuyền (VD: `0.0150` tức $1.5\%$) | 
| `nguong_loi_cho_phep` | `DECIMAL(5,2)` | `DEFAULT 2.00` | Tỷ lệ lỗi KCS tối đa cho phép (%) để được nhận thưởng quản lý | 

#### Bảng 1.6: `nv_van_phong_ky_thuat` (Bảng con 4 - Khối văn phòng, thiết kế rập)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_nv` | `VARCHAR(20)` | `PK, FK` | Tham chiếu `nhan_vien(ma_nv)` (Quan hệ $1 - 1$) | 
| `luong_co_ban` | `DECIMAL(15,2)` | `NOT NULL` | Mức lương cơ bản làm căn cứ đóng BHXH và tính lương thời gian | 
| `he_so_luong` | `DECIMAL(4,2)` | `DEFAULT 1.00` | Hệ số lương theo ngạch bậc chuyên môn | 
| `so_nguoi_phu_thuoc` | `INT` | `DEFAULT 0` | Số người phụ thuộc đăng ký giảm trừ gia cảnh thuế TNCN | 
| `chuc_danh` | `VARCHAR(100)` | `NOT NULL` | Chức danh công việc (VD: *Kế toán tiền lương, Kỹ thuật thiết kế rập*) | 

#### Bảng 1.7: `danh_muc_phu_cap` (Danh mục chính sách Phụ cấp & Trợ cấp)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_phu_cap` | `VARCHAR(30)` | `PK` | Mã loại phụ cấp chuẩn hóa: `PC_THAM_NIEN` (Phụ cấp thâm niên), `TC_DI_LAI` (Trợ cấp đi lại), `TC_AN_UONG` (Trợ cấp ăn uống) | 
| `ten_phu_cap` | `VARCHAR(100)` | `NOT NULL` | Tên hiển thị trên phiếu lương (VD: *Phụ cấp thâm niên*, *Trợ cấp đi lại*, *Trợ cấp ăn uống*) | 
| `phuong_thuc_tinh` | `VARCHAR(30)` | `NOT NULL` | Chiến lược tính toán (`Strategy Pattern`):<br>• `THEO_THAM_NIEN`: Tự động tính bậc theo số năm công tác từ `ngay_vao_lam`<br>• `CO_DINH_THANG`: Hưởng trọn gói hàng tháng (áp dụng cho **Trợ cấp đi lại**)<br>• `THEO_NGAY_CONG`: Nhân đơn giá suất với số ngày đi làm thực tế (áp dụng cho **Trợ cấp ăn uống**) | 
| `don_gia_mac_dinh` | `DECIMAL(15,2)` | `DEFAULT 0` | Mức chi chuẩn mặc định (VD: `25000` VNĐ/ngày cho ăn uống, `300000` VNĐ/tháng cho đi lại) | 
| `mien_thue_tncn` | `BOOLEAN` | `DEFAULT FALSE` | `TRUE` nếu khoản trợ cấp được miễn thuế TNCN theo quy định (VD: **Trợ cấp ăn uống** được miễn thuế) | 
| `trang_thai` | `VARCHAR(20)` | `DEFAULT 'HOAT_DONG'` | Trạng thái áp dụng: `HOAT_DONG`, `NGUNG_AP_DUNG` | 

#### Bảng 1.8: `nhan_vien_phu_cap` (Phân bổ Phụ cấp theo từng Nhân viên)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `id` | `INT` | `PK, AUTO_INCREMENT` | Khóa chính tự tăng | 
| `ma_nv` | `VARCHAR(20)` | `FK, NOT NULL` | Tham chiếu `nhan_vien(ma_nv)` | 
| `ma_phu_cap` | `VARCHAR(30)` | `FK, NOT NULL` | Tham chiếu `danh_muc_phu_cap(ma_phu_cap)` | 
| `muc_huong_ap_dung` | `DECIMAL(15,2)` | `NULL` | Mức hưởng riêng cho cá nhân (VD: công nhân ở xa được hỗ trợ đi lại `500000` VNĐ/tháng). Nếu `NULL`, hệ thống tự động lấy `don_gia_mac_dinh` hoặc tính theo công thức thâm niên | 
| `ngay_hieu_luc` | `DATE` | `NOT NULL` | Ngày bắt đầu được hưởng chế độ phụ cấp | 
| `ngay_het_han` | `DATE` | `NULL` | Ngày kết thúc hưởng (`NULL` nếu áp dụng vô thời hạn trong suốt quá trình làm việc) | 
| `trang_thai` | `VARCHAR(20)` | `DEFAULT 'DANG_HUONG'` | Trạng thái: `DANG_HUONG`, `TAM_DUNG`, `HET_HIEU_LUC` | 

#### Bảng 1.9: `lich_su_thay_doi_luong` (Nhật ký kiểm soát tính Đóng gói)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `id` | `INT` | `PK, AUTO_INCREMENT` | Khóa chính tự tăng | 
| `ma_nv` | `VARCHAR(20)` | `FK, NOT NULL` | Tham chiếu `nhan_vien(ma_nv)` | 
| `loai_dieu_chinh` | `VARCHAR(50)` | `NOT NULL` | Loại tham số thay đổi (`LUONG_CO_BAN`, `DON_GIA_NGAY`, `BAC_TAY_NGHE`, `MUC_PHU_CAP`) | 
| `gia_tri_cu` | `DECIMAL(15,2)` | `NOT NULL` | Giá trị trước khi cập nhật | 
| `gia_tri_moi` | `DECIMAL(15,2)` | `NOT NULL` | Giá trị sau khi cập nhật | 
| `ngay_hieu_luc` | `DATE` | `NOT NULL` | Ngày bắt đầu áp dụng mức mới | 
| `ly_do` | `VARCHAR(255)` | `NOT NULL` | Lý do điều chỉnh (VD: *Nâng bậc thợ định kỳ năm 2026*) | 
| `nguoi_duyet` | `VARCHAR(20)` | `FK, NOT NULL` | Mã nhân sự quản lý thực hiện thao tác thay đổi | 

### Phân hệ 2: Sản xuất, Mã hàng & Phiếu sản lượng (Composite & State Pattern)

#### Bảng 2.1: `ma_hang` (Đơn hàng / Mẫu sản phẩm gia công)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_hang` | `VARCHAR(30)` | `PK` | Mã đơn hàng sản xuất (VD: `POLO_XK_2026A`) | 
| `ten_san_pham` | `VARCHAR(150)` | `NOT NULL` | Tên sản phẩm (VD: *Áo Polo Nam xuất khẩu*) | 
| `khach_hang` | `VARCHAR(100)` | `NOT NULL` | Tên đối tác đặt gia công | 
| `so_luong_dat_hang` | `INT` | `NOT NULL` | Tổng số lượng sản phẩm cần hoàn thành | 
| `ngan_sach_don_gia` | `DECIMAL(15,2)` | `NOT NULL` | Trần tổng đơn giá nhân công tối đa cho 1 sản phẩm hoàn chỉnh | 
| `ngay_bat_dau` | `DATE` | `NOT NULL` | Ngày triển khai xuống chuyền | 
| `han_giao_hang` | `DATE` | `NOT NULL` | Hạn chót xuất xưởng | 
| `trang_thai` | `VARCHAR(20)` | `DEFAULT 'DANG_SAN_XUAT'` | Trạng thái: `CHUAN_BI`, `DANG_SAN_XUAT`, `HOAN_THANH` | 

#### Bảng 2.2: `cong_doan_may` (Chi tiết từng bước may của một Mã hàng)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_cong_doan` | `VARCHAR(30)` | `PK` | Mã công đoạn (VD: `POLO_CD01_TRACO`) | 
| `ma_hang` | `VARCHAR(30)` | `FK, NOT NULL` | Tham chiếu `ma_hang(ma_hang)` | 
| `ten_cong_doan` | `VARCHAR(100)` | `NOT NULL` | Tên thao tác may (VD: *Tra cổ áo, Vắt sổ sườn, Đính nút*) | 
| `thu_tu_cong_doan` | `INT` | `NOT NULL` | Thứ tự bước thực hiện trên dây chuyền | 
| `don_gia_cong_doan` | `DECIMAL(12,2)` | `NOT NULL` | Đơn giá trả cho công nhân trên 1 sản phẩm đạt chuẩn (VNĐ/cái) | 
| `dinh_muc_ngay` | `INT` | `NOT NULL` | Sản lượng định mức 1 công nhân phải đạt trong 8 tiếng | 
| `he_so_kho` | `DECIMAL(3,2)` | `DEFAULT 1.00` | Hệ số độ khó kỹ thuật của công đoạn | 

#### Bảng 2.3: `phieu_san_luong` (Ghi nhận sản lượng hằng ngày & Kiểm soát KCS)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_phieu` | `INT` | `PK, AUTO_INCREMENT` | Mã phiếu sản lượng tự tăng | 
| `ma_nv` | `VARCHAR(20)` | `FK, NOT NULL` | Công nhân thực hiện (`nhan_vien(ma_nv)`) | 
| `ma_cong_doan` | `VARCHAR(30)` | `FK, NOT NULL` | Công đoạn thực hiện (`cong_doan_may(ma_cong_doan)`) | 
| `ma_don_vi` | `VARCHAR(20)` | `FK, NOT NULL` | Chuyền may nơi công nhân làm việc ngày hôm đó (hỗ trợ điều động chuyền) | 
| `ngay_lam_viec` | `DATE` | `NOT NULL` | Ngày ghi nhận sản lượng | 
| `so_luong_nhap` | `INT` | `NOT NULL` | Tổng số lượng thư ký chuyền đếm được cuối ca | 
| `so_luong_dat` | `INT` | `DEFAULT 0` | Số lượng KCS nghiệm thu đạt chuẩn (dùng để nhân đơn giá tính lương) | 
| `so_luong_sua_lai` | `INT` | `DEFAULT 0` | Số lượng hàng lỗi nhẹ (Rework) trả lại chuyền sửa | 
| `so_luong_hong` | `INT` | `DEFAULT 0` | Số lượng hàng hỏng không thể khắc phục (Fail) | 
| `trang_thai` | `VARCHAR(20)` | `DEFAULT 'MOI_NHAP'` | Trạng thái State Pattern: `MOI_NHAP`, `CHO_KCS`, `DA_XAC_NHAN`, `TRA_LAI_SUA` | 
| `nguoi_nhap` | `VARCHAR(20)` | `FK, NOT NULL` | Mã thư ký chuyền lập phiếu | 
| `nguoi_kiem_kcs` | `VARCHAR(20)` | `FK, NULL` | Mã nhân viên KCS xác nhận chất lượng | 
| `ghi_chu_kcs` | `VARCHAR(255)` | `NULL` | Mô tả lỗi kỹ thuật nếu có hàng sửa lại hoặc hàng hỏng | 

### Phân hệ 3: Chấm công & Quản lý Đơn từ

#### Bảng 3.1: `ca_lam_viec` (Danh mục ca sản xuất)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_ca` | `VARCHAR(20)` | `PK` | Mã ca làm việc (VD: `CA_HANH_CHINH`, `CA_TANG_CA_TOI`) | 
| `ten_ca` | `VARCHAR(50)` | `NOT NULL` | Tên ca làm việc | 
| `gio_bat_dau` | `TIME` | `NOT NULL` | Giờ bắt đầu ca chuẩn (VD: `07:30:00`) | 
| `gio_ket_thuc` | `TIME` | `NOT NULL` | Giờ kết thúc ca chuẩn (VD: `16:30:00`) | 
| `he_so_ca` | `DECIMAL(3,2)` | `DEFAULT 1.00` | Hệ số phụ cấp ca (VD: `1.30` cho ca đêm) | 

#### Bảng 3.2: `cham_cong` (Dữ liệu chuyên cần hàng ngày)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `id` | `INT` | `PK, AUTO_INCREMENT` | Khóa chính tự tăng | 
| `ma_nv` | `VARCHAR(20)` | `FK, NOT NULL` | Tham chiếu `nhan_vien(ma_nv)` | 
| `ma_ca` | `VARCHAR(20)` | `FK, NOT NULL` | Tham chiếu `ca_lam_viec(ma_ca)` | 
| `ngay_cham_cong` | `DATE` | `NOT NULL` | Ngày làm việc | 
| `gio_vao` | `DATETIME` | `NULL` | Thời điểm quẹt thẻ Check-in thực tế | 
| `gio_ra` | `DATETIME` | `NULL` | Thời điểm quẹt thẻ Check-out thực tế | 
| `so_cong_ghi_nhan` | `DECIMAL(3,2)` | `DEFAULT 1.00` | Số ngày công quy đổi (VD: `1.00`, `0.50`, `0.00`) — căn cứ tính **Trợ cấp ăn uống** | 
| `so_gio_ot` | `DECIMAL(4,2)` | `DEFAULT 0.00` | Số giờ làm thêm được duyệt trong ngày | 
| `he_so_ot` | `DECIMAL(3,2)` | `DEFAULT 1.50` | Hệ số tăng ca (`1.50` ngày thường, `2.00` cuối tuần, `3.00` ngày lễ) | 
| `trang_thai_cong` | `VARCHAR(25)` | `NOT NULL` | Trạng thái: `DU_CONG`, `DI_MUON`, `NGHI_CO_PHEP`, `NGHI_KHONG_PHEP`, `THAI_SAN_VE_SOM` | 

#### Bảng 3.3: `don_tu` (Đơn xin nghỉ phép, tăng ca, giải trình)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_don` | `INT` | `PK, AUTO_INCREMENT` | Mã đơn từ tự tăng | 
| `ma_nv` | `VARCHAR(20)` | `FK, NOT NULL` | Người gửi đơn (`nhan_vien(ma_nv)`) | 
| `loai_don` | `VARCHAR(25)` | `NOT NULL` | Loại đơn: `NGHI_PHEP_NAM`, `NGHI_OM`, `DANG_KY_OT`, `GIAI_TRINH_CONG` | 
| `tu_thoi_gian` | `DATETIME` | `NOT NULL` | Thời điểm bắt đầu áp dụng đơn | 
| `den_thoi_gian` | `DATETIME` | `NOT NULL` | Thời điểm kết thúc áp dụng đơn | 
| `ly_do` | `VARCHAR(255)` | `NOT NULL` | Nội dung giải trình | 
| `trang_thai` | `VARCHAR(20)` | `DEFAULT 'CHO_DUYET'` | State Pattern: `CHO_DUYET`, `DA_DUYET`, `TU_CHOI`, `DA_HUY` | 
| `nguoi_duyet` | `VARCHAR(20)` | `FK, NULL` | Mã Tổ trưởng hoặc Quản lý bộ phận phê duyệt | 
| `ngay_duyet` | `DATETIME` | `NULL` | Thời điểm xử lý đơn | 

### Phân hệ 4: Tính lương Đa hình & Snapshot Phiếu lương

#### Bảng 4.1: `ky_luong` (Kỳ chốt lương hàng tháng)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_ky_luong` | `VARCHAR(15)` | `PK` | Mã kỳ lương (VD: `KL_2026_11`) | 
| `thang` | `INT` | `CHECK (1..12)` | Tháng tính lương | 
| `nam` | `INT` | `NOT NULL` | Năm tính lương | 
| `ngay_bat_dau` | `DATE` | `NOT NULL` | Ngày đầu tiên của kỳ công | 
| `ngay_ket_thuc` | `DATE` | `NOT NULL` | Ngày khóa sổ kỳ công | 
| `so_ngay_cong_chuan` | `DECIMAL(4,2)` | `NOT NULL` | Số ngày công chuẩn của tháng (VD: `26.00` ngày) | 
| `trang_thai` | `VARCHAR(20)` | `DEFAULT 'DANG_MO'` | Trạng thái: `DANG_MO`, `CHO_CHOT`, `DA_KHOA` | 

#### Bảng 4.2: `cau_hinh_chinh_sach` (Tham số cho Strategy Pattern)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_cau_hinh` | `VARCHAR(50)` | `PK` | Mã tham số (VD: `TY_LE_BHXH_NLD`, `GIAM_TRU_BAN_THAN`, `THAM_NIEN_BAC_1`) | 
| `ten_chinh_sach` | `VARCHAR(100)` | `NOT NULL` | Tên hiển thị của chính sách | 
| `gia_tri_tham_so` | `DECIMAL(15,4)` | `NOT NULL` | Giá trị cấu hình (VD: `0.1050` cho $10.5\%$ BHXH, `200000` VNĐ cho mốc thâm niên năm đầu) | 
| `don_vi_tinh` | `VARCHAR(20)` | `NOT NULL` | Đơn vị (`PHAN_TRAM`, `VND`, `NGAY`, `NAM`) | 
| `ngay_ap_dung` | `DATE` | `NOT NULL` | Ngày chính sách có hiệu lực | 

#### Bảng 4.3: `phieu_luong` (Bản chụp Snapshot kết quả tính lương tháng)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `ma_phieu_luong` | `VARCHAR(30)` | `PK` | Mã phiếu lương (VD: `PL_202611_CN00125`) | 
| `ma_ky_luong` | `VARCHAR(15)` | `FK, NOT NULL` | Tham chiếu `ky_luong(ma_ky_luong)` | 
| `ma_nv` | `VARCHAR(20)` | `FK, NOT NULL` | Tham chiếu `nhan_vien(ma_nv)` | 
| `loai_nv_tai_thoi_diem` | `VARCHAR(25)` | `NOT NULL` | Lưu cứng loại hợp đồng tại thời điểm tính để bảo toàn lịch sử | 
| `tong_thu_nhap` | `DECIMAL(15,2)` | `NOT NULL` | Tổng lương sản phẩm / lương thời gian / hoa hồng chuyền | 
| `tong_phu_cap_thuong` | `DECIMAL(15,2)` | `DEFAULT 0` | Tổng **Phụ cấp thâm niên**, **Trợ cấp đi lại**, **Trợ cấp ăn uống**, phụ cấp độc hại và thưởng vượt định mức | 
| `tong_khau_tru` | `DECIMAL(15,2)` | `DEFAULT 0` | Tổng BHXH ($10.5\%$), Thuế TNCN, khấu trừ hàng hỏng | 
| `luong_thuc_lanh` | `DECIMAL(15,2)` | `NOT NULL` | Số tiền thực tế chuyển khoản: $\text{Thu nhập} + \text{Phụ cấp/Thưởng} - \text{Khấu trừ}$ | 
| `trang_thai` | `VARCHAR(20)` | `DEFAULT 'BAN_NHAP'` | Trạng thái: `BAN_NHAP`, `DA_CHOT` | 
| `ngay_tao` | `DATETIME` | `DEFAULT CURRENT_TIMESTAMP` | Thời điểm hệ thống chạy hàm `tinhLuongThucLanh()` | 

#### Bảng 4.4: `chi_tiet_phieu_luong` (Diễn giải từng khoản mục thu nhập & khấu trừ)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `id` | `INT` | `PK, AUTO_INCREMENT` | Khóa chính tự tăng | 
| `ma_phieu_luong` | `VARCHAR(30)` | `FK, NOT NULL` | Tham chiếu `phieu_luong(ma_phieu_luong)` | 
| `nhom_khoan_muc` | `VARCHAR(30)` | `NOT NULL` | Phân nhóm: `LUONG_CHINH`, `SAN_LUONG`, `TANG_CA`, `PHU_CAP`, `THUONG`, `BAO_HIEM`, `THUE_TNCN`, `KHAC` | 
| `dien_giai` | `VARCHAR(200)` | `NOT NULL` | Mô tả chi tiết (VD: *Phụ cấp thâm niên (3 năm)*, *Trợ cấp ăn uống (26 ngày)*, *Trợ cấp đi lại*) | 
| `so_luong_hoac_ty_le` | `DECIMAL(10,2)` | `NOT NULL` | Số lượng sản phẩm, số ngày công được hưởng trợ cấp hoặc số năm thâm niên | 
| `don_gia` | `DECIMAL(15,2)` | `NOT NULL` | Đơn giá áp dụng tại kỳ lương | 
| `thanh_tien` | `DECIMAL(15,2)` | `NOT NULL` | Giá trị thành tiền của dòng khoản mục | 

### Phân hệ 5: Tài khoản & Phân quyền Hệ thống

#### Bảng 5.1: `tai_khoan` (Xác thực và Phân quyền người dùng)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả nghiệp vụ | 
| :--- | :--- | :--- | :--- | 
| `id` | `INT` | `PK, AUTO_INCREMENT` | Khóa chính tự tăng | 
| `ma_nv` | `VARCHAR(20)` | `UNIQUE, FK, NOT NULL` | Liên kết $1 - 1$ với `nhan_vien(ma_nv)` | 
| `ten_dang_nhap` | `VARCHAR(50)` | `UNIQUE, NOT NULL` | Tên đăng nhập (mặc định là `ma_nv`) | 
| `mat_khau_hash` | `VARCHAR(255)` | `NOT NULL` | Mật khẩu đã mã hóa bằng thuật toán BCrypt/Argon2 | 
| `vai_tro` | `VARCHAR(25)` | `NOT NULL` | Nhóm quyền RBAC: `ADMIN_HR`, `KE_TOAN`, `TO_TRUONG`, `KCS`, `NHAN_VIEN` | 
| `trang_thai_hoat_dong` | `BOOLEAN` | `DEFAULT TRUE` | Khóa tài khoản tự động khi nhân viên chuyển sang trạng thái `DA_NGHI_VIEC` | 

## 5. Các Ràng buộc Toàn vẹn Nghiệp vụ & Chỉ mục Tối ưu

Để đảm bảo dữ liệu không bị sai lệch trong quá trình vận hành xưởng may với tần suất nhập phiếu sản lượng và chấm công lớn mỗi ngày, cần thiết lập các ràng buộc và chỉ mục (Indexes) sau:

1. **Ràng buộc đối soát số lượng kiểm tra KCS (`phieu_san_luong`):**
   Tổng số lượng hàng đạt, hàng sửa lại và hàng hỏng do KCS nghiệm thu phải bằng đúng số lượng thư ký chuyền đã nhập ban đầu:
   $$\text{so\_luong\_dat} + \text{so\_luong\_sua\_lai} + \text{so\_luong\_hong} = \text{so\_luong\_nhap}$$
   *(Cài đặt thông qua `CHECK CONSTRAINT` khi `trang_thai = 'DA_XAC_NHAN'`)*.

2. **Ràng buộc chống trùng lặp dữ liệu theo ngày/kỳ:**
   * Trên bảng `cham_cong`: Tạo `UNIQUE INDEX idx_unique_cham_cong ON cham_cong(ma_nv, ngay_cham_cong, ma_ca)` để ngăn việc quẹt thẻ hoặc nhập công trùng 2 lần trong cùng một ca.
   * Trên bảng `phieu_luong`: Tạo `UNIQUE INDEX idx_unique_phieu_luong ON phieu_luong(ma_ky_luong, ma_nv)` để đảm bảo mỗi nhân viên chỉ có một phiếu lương chốt duy nhất trong một kỳ lương.
   * Trên bảng `nhan_vien_phu_cap`: Tạo chỉ mục kiểm soát không cho phép gán trùng cùng một loại `ma_phu_cap` đang ở trạng thái `DANG_HUONG` cho một nhân viên.

3. **Quy tắc tính toán 3 khoản Phụ cấp & Trợ cấp trong `PayrollService`:**
   * **Phụ cấp thâm niên (`PC_THAM_NIEN`):** Hệ thống tính số năm công tác $T = \lfloor (\text{ngay\_ket\_thuc\_ky} - \text{ngay\_vao\_lam}) / 365 \rfloor$. Nếu $T \ge 1$, mức hưởng được nội suy tự động theo bậc thâm niên trong `cau_hinh_chinh_sach` (nếu `muc_huong_ap_dung` để `NULL`).
   * **Trợ cấp ăn uống (`TC_AN_UONG`):** Tính dựa trên tổng số ngày thực tế có mặt tại xưởng từ bảng `cham_cong` ($\text{so\_cong\_ghi\_nhan} > 0$, không tính ngày nghỉ phép năm/nghỉ ốm):
     $$\text{TienTroCapAn} = \text{SoNgayDiLamThucTe} \times \text{DonGiaSuatAn}$$
     Khoản này được gắn cờ `mien_thue_tncn = TRUE` nên sẽ được loại trừ khỏi thu nhập chịu thuế khi chạy `ProgressiveTaxStrategy`.
   * **Trợ cấp đi lại (`TC_DI_LAI`):** Chi trả cố định theo tháng (`CO_DINH_THANG`) dựa trên `muc_huong_ap_dung` (nếu có hỗ trợ riêng theo khoảng cách địa lý) hoặc `don_gia_mac_dinh`.

4. **Ràng buộc ngân sách đơn giá công đoạn (`Composite Pattern`):**
   Khi thêm hoặc cập nhật `don_gia_cong_doan` trong bảng `cong_doan_may`, sử dụng Trigger kiểm tra tổng đơn giá tất cả công đoạn thuộc cùng một `ma_hang` không được vượt quá trần `ngan_sach_don_gia` của đơn hàng đó:
   $$\sum_{i=1}^{n} \text{don\_gia\_cong\_doan}_i \le \text{ngan\_sach\_don\_gia}$$

5. **Chỉ mục tăng tốc độ truy vấn tính lương (`Performance Indexes`):**
   * Tạo Composite Index trên `phieu_san_luong(ma_nv, trang_thai, ngay_lam_viec)` giúp phương thức `tinhLuongThucLanh()` của `CongNhanMayKhoan` lọc nhanh toàn bộ phiếu đã được KCS xác nhận trong khoảng ngày của kỳ lương.
   * Tạo Index trên `nhan_vien_phu_cap(ma_nv, trang_thai)` để nạp nhanh danh sách phụ cấp đang hiệu lực của từng nhân viên khi chạy chốt lương cuối tháng.
