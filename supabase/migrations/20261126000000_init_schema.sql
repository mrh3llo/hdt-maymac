-- ============================================================================
-- HỆ THỐNG QUẢN LÝ NHÂN SỰ & TÍNH LƯƠNG ĐA HÌNH - CÔNG TY MAY MẶC
-- PostgreSQL 15+ (Supabase) - 20 bảng / 5 phân hệ
--   (1) Tổ chức, kế thừa nhân sự, phụ cấp   : 9 bảng
--   (2) Sản xuất, mã hàng, phiếu sản lượng  : 3 bảng
--   (3) Chấm công & đơn từ                  : 3 bảng
--   (4) Kỳ lương & phiếu lương              : 4 bảng
--   (5) Tài khoản & phân quyền              : 1 bảng
-- Chạy: supabase db push  (hoặc dán vào Supabase SQL Editor)
-- ============================================================================

-- pgcrypto: dùng crypt()/gen_salt() để băm mật khẩu mẫu (BCrypt)
create schema if not exists extensions;
create extension if not exists pgcrypto with schema extensions;

-- ----------------------------------------------------------------------------
-- PHÂN HỆ 1: TỔ CHỨC, KẾ THỪA NHÂN SỰ & PHỤ CẤP
-- ----------------------------------------------------------------------------

-- 1.1 Phòng ban & dây chuyền sản xuất
create table phong_ban_chuyen (
    ma_don_vi               varchar(20)  primary key,
    ten_don_vi              varchar(100) not null,
    loai_don_vi             varchar(20)  not null
                            check (loai_don_vi in ('CHUYEN_MAY', 'TO_HO_TRO', 'VAN_PHONG')),
    dinh_muc_san_luong_ngay int          not null default 0
                            check (dinh_muc_san_luong_ngay >= 0),
    trang_thai              varchar(20)  not null default 'HOAT_DONG'
                            check (trang_thai in ('HOAT_DONG', 'TAM_NGUNG'))
);

-- 1.2 Bảng cha - lớp trừu tượng NhanVien (@Inheritance JOINED)
create table nhan_vien (
    ma_nv          varchar(20)  primary key,
    ma_don_vi      varchar(20)  not null references phong_ban_chuyen (ma_don_vi),
    ho_ten         varchar(100) not null,
    ngay_sinh      date         not null,
    gioi_tinh      varchar(10)  not null check (gioi_tinh in ('NAM', 'NU')),
    so_cccd        varchar(20)  not null unique,
    so_dien_thoai  varchar(15)  not null,
    ngay_vao_lam   date         not null,
    loai_nhan_vien varchar(25)  not null
                   check (loai_nhan_vien in ('MAY_KHOAN', 'HO_TRO_KCS', 'TO_TRUONG', 'VAN_PHONG')),
    che_do_thai_san boolean     not null default false,
    trang_thai     varchar(20)  not null default 'DANG_LAM'
                   check (trang_thai in ('DANG_LAM', 'NGHI_THAI_SAN', 'DA_NGHI_VIEC')),
    constraint chk_nv_ngay_sinh_truoc_vao_lam check (ngay_sinh < ngay_vao_lam)
);

-- 1.3 - 1.6 Bốn bảng con (Shared Primary Key, quan hệ 1-1 với nhan_vien)
create table cong_nhan_may_khoan (
    ma_nv              varchar(20) primary key references nhan_vien (ma_nv) on delete cascade,
    bac_tay_nghe       int         not null check (bac_tay_nghe between 1 and 7),
    chuyen_mon_chinh   varchar(100)
);

create table cong_nhan_ho_tro_kcs (
    ma_nv             varchar(20)    primary key references nhan_vien (ma_nv) on delete cascade,
    vai_tro_ho_tro    varchar(30)    not null
                      check (vai_tro_ho_tro in ('KCS', 'TO_CAT', 'TO_UI', 'DONG_GOI')),
    don_gia_ngay_cong numeric(15,2)  not null check (don_gia_ngay_cong >= 0),
    phu_cap_doc_hai   numeric(15,2)  not null default 0 check (phu_cap_doc_hai >= 0)
);

create table to_truong_chuyen (
    ma_nv                  varchar(20)   primary key references nhan_vien (ma_nv) on delete cascade,
    luong_co_ban           numeric(15,2) not null check (luong_co_ban >= 0),
    ty_le_hoa_hong_chuyen  numeric(5,4)  not null
                           check (ty_le_hoa_hong_chuyen between 0 and 1),
    nguong_loi_cho_phep    numeric(5,2)  not null default 2.00
                           check (nguong_loi_cho_phep >= 0)
);

create table nv_van_phong_ky_thuat (
    ma_nv              varchar(20)   primary key references nhan_vien (ma_nv) on delete cascade,
    luong_co_ban       numeric(15,2) not null check (luong_co_ban >= 0),
    he_so_luong        numeric(4,2)  not null default 1.00 check (he_so_luong > 0),
    so_nguoi_phu_thuoc int           not null default 0 check (so_nguoi_phu_thuoc >= 0),
    chuc_danh          varchar(100)  not null
);

-- 1.7 Danh mục chính sách phụ cấp (Strategy Pattern)
create table danh_muc_phu_cap (
    ma_phu_cap         varchar(30)   primary key,
    ten_phu_cap        varchar(100)  not null,
    phuong_thuc_tinh   varchar(30)   not null
                       check (phuong_thuc_tinh in ('THEO_THAM_NIEN', 'CO_DINH_THANG', 'THEO_NGAY_CONG')),
    don_gia_mac_dinh   numeric(15,2) not null default 0 check (don_gia_mac_dinh >= 0),
    mien_thue_tncn     boolean       not null default false,
    trang_thai         varchar(20)   not null default 'HOAT_DONG'
                       check (trang_thai in ('HOAT_DONG', 'NGUNG_AP_DUNG'))
);

-- 1.8 Phân bổ phụ cấp cho từng nhân viên
create table nhan_vien_phu_cap (
    id                serial        primary key,
    ma_nv             varchar(20)   not null references nhan_vien (ma_nv) on delete cascade,
    ma_phu_cap        varchar(30)   not null references danh_muc_phu_cap (ma_phu_cap),
    muc_huong_ap_dung numeric(15,2) check (muc_huong_ap_dung >= 0),
    ngay_hieu_luc     date          not null,
    ngay_het_han      date,
    trang_thai        varchar(20)   not null default 'DANG_HUONG'
                      check (trang_thai in ('DANG_HUONG', 'TAM_DUNG', 'HET_HIEU_LUC')),
    constraint chk_nvpc_thoi_han check (ngay_het_han is null or ngay_het_han > ngay_hieu_luc)
);

-- Mỗi nhân viên chỉ được hưởng 1 loại phụ cấp tại một thời điểm
create unique index uq_nvpc_dang_huong
    on nhan_vien_phu_cap (ma_nv, ma_phu_cap)
    where trang_thai = 'DANG_HUONG';

create index idx_nvpc_nv_trang_thai on nhan_vien_phu_cap (ma_nv, trang_thai);

-- 1.9 Nhật ký điều chỉnh lương
create table lich_su_thay_doi_luong (
    id              serial        primary key,
    ma_nv           varchar(20)   not null references nhan_vien (ma_nv) on delete cascade,
    loai_dieu_chinh varchar(50)   not null
                    check (loai_dieu_chinh in ('LUONG_CO_BAN', 'DON_GIA_NGAY', 'BAC_TAY_NGHE', 'MUC_PHU_CAP')),
    gia_tri_cu      numeric(15,2) not null,
    gia_tri_moi     numeric(15,2) not null,
    ngay_hieu_luc   date          not null,
    ly_do           varchar(255)  not null,
    nguoi_duyet     varchar(20)   not null references nhan_vien (ma_nv)
);

-- ----------------------------------------------------------------------------
-- PHÂN HỆ 2: SẢN XUẤT, MÃ HÀNG & PHIẾU SẢN LƯỢNG (Composite & State Pattern)
-- ----------------------------------------------------------------------------

-- 2.1 Đơn hàng gia công
create table ma_hang (
    ma_hang            varchar(30)   primary key,
    ten_san_pham       varchar(150)  not null,
    khach_hang         varchar(100)  not null,
    so_luong_dat_hang  int           not null check (so_luong_dat_hang > 0),
    ngan_sach_don_gia  numeric(15,2) not null check (ngan_sach_don_gia >= 0),
    ngay_bat_dau       date          not null,
    han_giao_hang      date          not null,
    trang_thai         varchar(20)   not null default 'DANG_SAN_XUAT'
                       check (trang_thai in ('CHUAN_BI', 'DANG_SAN_XUAT', 'HOAN_THANH')),
    constraint chk_mh_thoi_han check (han_giao_hang >= ngay_bat_dau)
);

-- 2.2 Công đoạn may của mã hàng
create table cong_doan_may (
    ma_cong_doan      varchar(30)   primary key,
    ma_hang           varchar(30)   not null references ma_hang (ma_hang) on delete cascade,
    ten_cong_doan     varchar(100)  not null,
    thu_tu_cong_doan  int           not null check (thu_tu_cong_doan > 0),
    don_gia_cong_doan numeric(12,2) not null check (don_gia_cong_doan >= 0),
    dinh_muc_ngay     int           not null check (dinh_muc_ngay > 0),
    he_so_kho         numeric(3,2)  not null default 1.00 check (he_so_kho > 0),
    constraint uq_cd_thu_tu unique (ma_hang, thu_tu_cong_doan)
);

-- 2.3 Phiếu sản lượng hằng ngày (vòng đời State Pattern)
create table phieu_san_luong (
    ma_phieu        serial        primary key,
    ma_nv           varchar(20)   not null references nhan_vien (ma_nv),
    ma_cong_doan    varchar(30)   not null references cong_doan_may (ma_cong_doan),
    ma_don_vi       varchar(20)   not null references phong_ban_chuyen (ma_don_vi),
    ngay_lam_viec   date          not null,
    so_luong_nhap   int           not null check (so_luong_nhap >= 0),
    so_luong_dat    int           not null default 0 check (so_luong_dat >= 0),
    so_luong_sua_lai int          not null default 0 check (so_luong_sua_lai >= 0),
    so_luong_hong   int           not null default 0 check (so_luong_hong >= 0),
    trang_thai      varchar(20)   not null default 'MOI_NHAP'
                    check (trang_thai in ('MOI_NHAP', 'CHO_KCS', 'DA_XAC_NHAN', 'TRA_LAI_SUA')),
    nguoi_nhap      varchar(20)   not null references nhan_vien (ma_nv),
    nguoi_kiem_kcs  varchar(20)   references nhan_vien (ma_nv),
    ghi_chu_kcs     varchar(255),
    -- Đối soát KCS: đạt + sửa lại + hỏng phải bằng đúng số lượng đã nhập
    constraint chk_psl_doi_soat_kcs check (
        trang_thai <> 'DA_XAC_NHAN'
        or so_luong_dat + so_luong_sua_lai + so_luong_hong = so_luong_nhap
    )
);

create index idx_psl_nv_trang_thai_ngay
    on phieu_san_luong (ma_nv, trang_thai, ngay_lam_viec);

-- ----------------------------------------------------------------------------
-- PHÂN HỆ 3: CHẤM CÔNG & QUẢN LÝ ĐƠN TỪ
-- ----------------------------------------------------------------------------

-- 3.1 Danh mục ca làm việc
create table ca_lam_viec (
    ma_ca        varchar(20)  primary key,
    ten_ca       varchar(50)  not null,
    gio_bat_dau  time         not null,
    gio_ket_thuc time         not null,
    he_so_ca     numeric(3,2) not null default 1.00 check (he_so_ca > 0)
);

-- 3.2 Chấm công hằng ngày
create table cham_cong (
    id               serial        primary key,
    ma_nv            varchar(20)   not null references nhan_vien (ma_nv) on delete cascade,
    ma_ca            varchar(20)   not null references ca_lam_viec (ma_ca),
    ngay_cham_cong   date          not null,
    gio_vao          timestamp,
    gio_ra           timestamp,
    so_cong_ghi_nhan numeric(3,2)  not null default 1.00
                     check (so_cong_ghi_nhan between 0 and 1),
    so_gio_ot        numeric(4,2)  not null default 0 check (so_gio_ot >= 0),
    he_so_ot         numeric(3,2)  not null default 1.50 check (he_so_ot > 0),
    trang_thai_cong  varchar(25)   not null
                     check (trang_thai_cong in ('DU_CONG', 'DI_MUON', 'NGHI_CO_PHEP',
                                                'NGHI_KHONG_PHEP', 'THAI_SAN_VE_SOM')),
    constraint chk_cc_gio check (gio_ra is null or gio_vao is null or gio_ra >= gio_vao)
);

-- Chống quẹt thẻ / nhập công trùng trong cùng một ca
create unique index uq_cc_nv_ngay_ca on cham_cong (ma_nv, ngay_cham_cong, ma_ca);

-- 3.3 Đơn từ
create table don_tu (
    ma_don       serial       primary key,
    ma_nv        varchar(20)  not null references nhan_vien (ma_nv) on delete cascade,
    loai_don     varchar(25)  not null
                 check (loai_don in ('NGHI_PHEP_NAM', 'NGHI_OM', 'DANG_KY_OT', 'GIAI_TRINH_CONG')),
    tu_thoi_gian timestamp    not null,
    den_thoi_gian timestamp   not null,
    ly_do        varchar(255) not null,
    trang_thai   varchar(20)  not null default 'CHO_DUYET'
                 check (trang_thai in ('CHO_DUYET', 'DA_DUYET', 'TU_CHOI', 'DA_HUY')),
    nguoi_duyet  varchar(20)  references nhan_vien (ma_nv),
    ngay_duyet   timestamp,
    constraint chk_dt_thoi_gian check (den_thoi_gian > tu_thoi_gian)
);

-- ----------------------------------------------------------------------------
-- PHÂN HỆ 4: TÍNH LƯƠNG ĐA HÌNH & SNAPSHOT PHIẾU LƯƠNG
-- ----------------------------------------------------------------------------

-- 4.1 Kỳ chốt lương
create table ky_luong (
    ma_ky_luong        varchar(15)   primary key,
    thang              int           not null check (thang between 1 and 12),
    nam                int           not null check (nam between 2000 and 2100),
    ngay_bat_dau       date          not null,
    ngay_ket_thuc      date          not null,
    so_ngay_cong_chuan numeric(4,2)  not null check (so_ngay_cong_chuan > 0),
    trang_thai         varchar(20)   not null default 'DANG_MO'
                       check (trang_thai in ('DANG_MO', 'CHO_CHOT', 'DA_KHOA')),
    constraint uq_kl_thang_nam unique (thang, nam),
    constraint chk_kl_thoi_han check (ngay_ket_thuc >= ngay_bat_dau)
);

-- 4.2 Tham số chính sách cho Strategy Pattern
create table cau_hinh_chinh_sach (
    ma_cau_hinh     varchar(50)   primary key,
    ten_chinh_sach  varchar(100)  not null,
    gia_tri_tham_so numeric(15,4) not null,
    don_vi_tinh     varchar(20)   not null
                    check (don_vi_tinh in ('PHAN_TRAM', 'VND', 'NGAY', 'NAM')),
    ngay_ap_dung    date          not null
);

-- 4.3 Phiếu lương (snapshot kết quả tính lương)
create table phieu_luong (
    ma_phieu_luong         varchar(30)   primary key,
    ma_ky_luong            varchar(15)   not null references ky_luong (ma_ky_luong),
    ma_nv                  varchar(20)   not null references nhan_vien (ma_nv),
    loai_nv_tai_thoi_diem  varchar(25)   not null
                           check (loai_nv_tai_thoi_diem in ('MAY_KHOAN', 'HO_TRO_KCS', 'TO_TRUONG', 'VAN_PHONG')),
    tong_thu_nhap          numeric(15,2) not null default 0 check (tong_thu_nhap >= 0),
    tong_phu_cap_thuong    numeric(15,2) not null default 0 check (tong_phu_cap_thuong >= 0),
    tong_khau_tru          numeric(15,2) not null default 0 check (tong_khau_tru >= 0),
    luong_thuc_lanh        numeric(15,2) not null default 0 check (luong_thuc_lanh >= 0),
    trang_thai             varchar(20)   not null default 'BAN_NHAP'
                           check (trang_thai in ('BAN_NHAP', 'DA_CHOT')),
    ngay_tao               timestamp     not null default current_timestamp
);

-- Mỗi nhân viên chỉ có duy nhất một phiếu lương trong một kỳ
create unique index uq_pl_ky_nv on phieu_luong (ma_ky_luong, ma_nv);

-- 4.4 Chi tiết 13 khoản mục của phiếu lương
create table chi_tiet_phieu_luong (
    id                  serial        primary key,
    ma_phieu_luong      varchar(30)   not null references phieu_luong (ma_phieu_luong) on delete cascade,
    nhom_khoan_muc      varchar(30)   not null
                        check (nhom_khoan_muc in ('LUONG_CHINH', 'SAN_LUONG', 'TANG_CA', 'PHU_CAP',
                                                  'THUONG', 'BAO_HIEM', 'THUE_TNCN', 'KHAC')),
    dien_giai           varchar(200)  not null,
    so_luong_hoac_ty_le numeric(12,4) not null default 0,
    don_gia             numeric(15,2) not null default 0,
    thanh_tien          numeric(15,2) not null default 0
);

create index idx_ctpl_phieu on chi_tiet_phieu_luong (ma_phieu_luong);

-- ----------------------------------------------------------------------------
-- PHÂN HỆ 5: TÀI KHOẢN & PHÂN QUYỀN
-- ----------------------------------------------------------------------------

create table tai_khoan (
    id                 serial       primary key,
    ma_nv              varchar(20)  not null unique references nhan_vien (ma_nv) on delete cascade,
    ten_dang_nhap      varchar(50)  not null unique,
    mat_khau_hash      varchar(255) not null,
    vai_tro            varchar(25)  not null
                       check (vai_tro in ('ADMIN_HR', 'KE_TOAN', 'TO_TRUONG', 'KCS', 'NHAN_VIEN')),
    trang_thai_hoat_dong boolean    not null default true
);

-- ----------------------------------------------------------------------------
-- TRIGGER: chặn tổng đơn giá công đoạn vượt trần ngân sách của mã hàng
--         (Composite Pattern - ràng buộc toàn vẹn nghiệp vụ)
-- ----------------------------------------------------------------------------
create or replace function fn_kiem_tra_ngan_sach_cong_doan()
returns trigger
language plpgsql
as $$
declare
    v_tong numeric(15,2);
    v_tran numeric(15,2);
begin
    select ngan_sach_don_gia into v_tran
    from ma_hang
    where ma_hang = new.ma_hang;

    select coalesce(sum(don_gia_cong_doan), 0) into v_tong
    from cong_doan_may
    where ma_hang = new.ma_hang
      and ma_cong_doan <> new.ma_cong_doan;

    if v_tong + new.don_gia_cong_doan > v_tran then
        raise exception
            'Tong don gia cong doan (%) vuot ngan sach don gia cua ma hang % (%)',
            v_tong + new.don_gia_cong_doan, new.ma_hang, v_tran
            using errcode = 'check_violation';
    end if;

    return new;
end;
$$;

create trigger trg_kiem_tra_ngan_sach_cong_doan
before insert or update of don_gia_cong_doan, ma_hang on cong_doan_may
for each row execute function fn_kiem_tra_ngan_sach_cong_doan();

-- ----------------------------------------------------------------------------
-- BẢO MẬT SUPABASE: bật RLS để chặn truy cập ẩn danh qua PostgREST/anon key.
-- Ứng dụng Spring Boot kết nối bằng role "postgres" (bypass RLS) nên không bị ảnh hưởng.
-- Nếu sau này dùng supabase-js, cần bổ sung policy cho từng bảng.
-- ----------------------------------------------------------------------------
do $$
declare
    r record;
begin
    for r in select tablename from pg_tables where schemaname = 'public'
    loop
        execute format('alter table public.%I enable row level security', r.tablename);
    end loop;
end;
$$;
