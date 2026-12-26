-- ============================================================================
-- HỆ THỐNG QUẢN LÝ NHÂN SỰ & TÍNH LƯƠNG ĐA HÌNH - CÔNG TY MAY MẶC
-- PostgreSQL 15+ (Supabase) - 21 bảng / 5 phân hệ (bổ sung khóa bảng công)
--   (1) Tổ chức, kế thừa nhân sự, phụ cấp   : 9 bảng
--   (2) Sản xuất, mã hàng, phiếu sản lượng  : 3 bảng
--   (3) Chấm công & đơn từ                  : 3 bảng
--   (4) Kỳ lương & phiếu lương              : 4 bảng
--   (5) Tài khoản & phân quyền              : 1 bảng
-- Cài mới duy nhất trên database chưa có bảng MayMac: chạy toàn bộ file trong SQL Editor.
-- Không phải migration cho database cũ. Không xóa hoặc ghi đè dữ liệu đang có.
-- ============================================================================

begin;
set local search_path = public, pg_catalog;

-- Role chỉ được Java backend dùng qua JDBC; chưa cho đăng nhập cho tới khi đặt mật khẩu riêng.
do $$
begin
    if not exists (select 1 from pg_roles where rolname = 'payroll_backend') then
        create role payroll_backend nologin nosuperuser nocreatedb nocreaterole noinherit nobypassrls;
    end if;
end;
$$;
grant payroll_backend to current_user;
grant usage on schema public to payroll_backend;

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
    ma_nv             varchar(20)    primary key references nhan_vien (ma_nv) on delete restrict,
    vai_tro_ho_tro    varchar(30)    not null
                      check (vai_tro_ho_tro in ('KCS', 'TO_CAT', 'TO_UI', 'DONG_GOI')),
    don_gia_ngay_cong numeric(15,2)  not null check (don_gia_ngay_cong >= 0),
    phu_cap_doc_hai   numeric(15,2)  not null default 0 check (phu_cap_doc_hai >= 0)
);

create table to_truong_chuyen (
    ma_nv                  varchar(20)   primary key references nhan_vien (ma_nv) on delete restrict,
    luong_co_ban           numeric(15,2) not null check (luong_co_ban >= 0),
    ty_le_hoa_hong_chuyen  numeric(5,4)  not null
                           check (ty_le_hoa_hong_chuyen between 0 and 1),
    nguong_loi_cho_phep    numeric(5,2)  not null default 2.00
                           check (nguong_loi_cho_phep >= 0)
);

create table nv_van_phong_ky_thuat (
    ma_nv              varchar(20)   primary key references nhan_vien (ma_nv) on delete restrict,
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
    ma_nv             varchar(20)   not null references nhan_vien (ma_nv) on delete restrict,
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
    ma_nv           varchar(20)   not null references nhan_vien (ma_nv) on delete restrict,
    loai_dieu_chinh varchar(50)   not null
                    check (loai_dieu_chinh in ('LUONG_CO_BAN', 'DON_GIA_NGAY', 'BAC_TAY_NGHE', 'MUC_PHU_CAP')),
    gia_tri_cu      numeric(15,2) not null,
    gia_tri_moi     numeric(15,2) not null,
    ngay_hieu_luc   date          not null,
    ly_do           varchar(255)  not null,
    nguoi_duyet     varchar(20)   references nhan_vien (ma_nv),
    nguoi_duyet_tai_khoan integer,
    constraint chk_lstd_actor check (nguoi_duyet is not null or nguoi_duyet_tai_khoan is not null)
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
    ma_hang           varchar(30)   not null references ma_hang (ma_hang) on delete restrict,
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
    nguoi_nhap      varchar(20)   references nhan_vien (ma_nv),
    nguoi_nhap_tai_khoan integer,
    nguoi_kiem_tai_khoan integer,
    nguoi_kiem_kcs  varchar(20)   references nhan_vien (ma_nv),
    ghi_chu_kcs     varchar(255),
    -- Đối soát KCS: đạt + sửa lại + hỏng phải bằng đúng số lượng đã nhập
    constraint chk_psl_nguoi_nhap check (nguoi_nhap is not null or nguoi_nhap_tai_khoan is not null),
    constraint chk_psl_doi_soat_kcs check (
        trang_thai not in ('DA_XAC_NHAN', 'TRA_LAI_SUA')
        or so_luong_dat + so_luong_sua_lai + so_luong_hong = so_luong_nhap
    ),
    constraint chk_psl_xac_nhan check (trang_thai <> 'DA_XAC_NHAN' or (so_luong_sua_lai = 0 and (nguoi_kiem_kcs is not null or nguoi_kiem_tai_khoan is not null)))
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
    ma_nv            varchar(20)   not null references nhan_vien (ma_nv) on delete restrict,
    ma_ca            varchar(20)   not null references ca_lam_viec (ma_ca),
    ngay_cham_cong   date          not null,
    gio_vao          timestamp,
    gio_ra           timestamp,
    so_cong_ghi_nhan numeric(3,2)  not null default 1.00
                     check (so_cong_ghi_nhan between 0 and 1),
    ghi_chu          varchar(255),
    so_gio_ot        numeric(4,2)  not null default 0 check (so_gio_ot >= 0),
    he_so_ot         numeric(3,2)  not null default 1.50 check (he_so_ot > 0),
    trang_thai_cong  varchar(25)   not null
                     check (trang_thai_cong in ('DU_CONG', 'DI_MUON', 'NGHI_CO_PHEP',
                                                'NGHI_KHONG_PHEP', 'THAI_SAN_VE_SOM')),
    constraint chk_cc_gio check (gio_ra is null or gio_vao is null or gio_ra >= gio_vao)
);

-- Chống nhập công thủ công trùng trong cùng một ca
create unique index uq_cc_nv_ngay_ca on cham_cong (ma_nv, ngay_cham_cong, ma_ca);

-- 3.3 Đơn từ
create table don_tu (
    ma_don       serial       primary key,
    ma_nv        varchar(20)  not null references nhan_vien (ma_nv) on delete restrict,
    loai_don     varchar(25)  not null
                 check (loai_don in ('NGHI_PHEP_NAM', 'NGHI_OM', 'DANG_KY_OT', 'GIAI_TRINH_CONG')),
    tu_thoi_gian timestamp    not null,
    den_thoi_gian timestamp   not null,
    ly_do        varchar(255) not null,
    trang_thai   varchar(20)  not null default 'CHO_DUYET'
                 check (trang_thai in ('CHO_DUYET', 'DA_DUYET', 'TU_CHOI', 'DA_HUY')),
    nguoi_duyet  varchar(20)  references nhan_vien (ma_nv),
    ngay_duyet   timestamp,
    nguoi_duyet_tai_khoan integer,
    constraint chk_dt_thoi_gian check (den_thoi_gian > tu_thoi_gian),
    constraint chk_dt_khong_tu_duyet check (nguoi_duyet is null or nguoi_duyet <> ma_nv),
    constraint chk_dt_duyet check (trang_thai not in ('DA_DUYET', 'TU_CHOI') or ((nguoi_duyet is not null or nguoi_duyet_tai_khoan is not null) and ngay_duyet is not null))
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
    nguon_du_lieu text,
    so_ngay_cong_chuan numeric(4,2)  not null check (so_ngay_cong_chuan > 0),
    trang_thai         varchar(20)   not null default 'DANG_MO'
                       check (trang_thai in ('DANG_MO', 'CHO_CHOT', 'DA_KHOA')),
    constraint uq_kl_thang_nam unique (thang, nam),
    constraint chk_kl_thoi_han check (ngay_ket_thuc >= ngay_bat_dau),
    constraint chk_kl_thang check (ngay_bat_dau = make_date(nam, thang, 1) and ngay_ket_thuc = (make_date(nam, thang, 1) + interval '1 month - 1 day')::date)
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
    ngay_tao               timestamp     not null default current_timestamp,
    constraint chk_pl_d11 check (luong_thuc_lanh = greatest(tong_thu_nhap + tong_phu_cap_thuong - tong_khau_tru, 0))
);

-- Mỗi nhân viên chỉ có duy nhất một phiếu lương trong một kỳ
create unique index uq_pl_ky_nv on phieu_luong (ma_ky_luong, ma_nv);

-- 4.4 Chi tiết 13 khoản mục của phiếu lương
create table chi_tiet_phieu_luong (
    id                  serial        primary key,
    ma_phieu_luong      varchar(30)   not null references phieu_luong (ma_phieu_luong) on delete cascade,
    ma_khoan_muc        varchar(2)    not null check (ma_khoan_muc in ('T1','T2','T3','T4','T5','T6','T7','T8','T9','K1','K2','K3','K4')),
    nhom_khoan_muc      varchar(30)   not null
                        check (nhom_khoan_muc in ('THU_NHAP', 'KHAU_TRU')),
    dien_giai           varchar(200)  not null,
    so_luong_hoac_ty_le numeric(12,4) not null default 0,
    don_gia             numeric(15,2) not null default 0,
    thanh_tien          numeric(15,2) not null default 0 check (thanh_tien >= 0),
    constraint uq_ctpl_ma unique (ma_phieu_luong, ma_khoan_muc),
    constraint chk_ctpl_nhom check ((left(ma_khoan_muc, 1) = 'T' and nhom_khoan_muc = 'THU_NHAP') or (left(ma_khoan_muc, 1) = 'K' and nhom_khoan_muc = 'KHAU_TRU'))
);

create index idx_ctpl_phieu on chi_tiet_phieu_luong (ma_phieu_luong);

-- ----------------------------------------------------------------------------
-- PHÂN HỆ 5: TÀI KHOẢN & PHÂN QUYỀN
-- ----------------------------------------------------------------------------

create table tai_khoan (
    id                 serial       primary key,
    ma_nv              varchar(20) unique references nhan_vien (ma_nv) on delete restrict,
    ten_dang_nhap      varchar(50)  not null unique,
    mat_khau_hash      varchar(255) not null,
    vai_tro            varchar(25)  not null
                       check (vai_tro in ('ADMIN', 'HR', 'KE_TOAN', 'TO_TRUONG', 'KCS', 'NHAN_VIEN')),
    trang_thai_hoat_dong boolean    not null default true,
    constraint chk_tk_nhan_vien check (vai_tro = 'ADMIN' or ma_nv is not null)
);

-- ----------------------------------------------------------------------------

alter table don_tu add constraint fk_dt_actor foreign key(nguoi_duyet_tai_khoan) references tai_khoan(id);
alter table phieu_san_luong add constraint fk_psl_nhap_actor foreign key(nguoi_nhap_tai_khoan) references tai_khoan(id);
alter table phieu_san_luong add constraint fk_psl_kcs_actor foreign key(nguoi_kiem_tai_khoan) references tai_khoan(id);
alter table lich_su_thay_doi_luong add constraint fk_lstd_actor foreign key(nguoi_duyet_tai_khoan) references tai_khoan(id);
create index idx_dt_actor on don_tu(nguoi_duyet_tai_khoan);
create index idx_psl_nhap_actor on phieu_san_luong(nguoi_nhap_tai_khoan);
create index idx_psl_kcs_actor on phieu_san_luong(nguoi_kiem_tai_khoan);
create index idx_lstd_actor on lich_su_thay_doi_luong(nguoi_duyet_tai_khoan);

-- TRIGGER: chặn tổng đơn giá công đoạn vượt trần ngân sách của mã hàng
--         (Composite Pattern - ràng buộc toàn vẹn nghiệp vụ)
-- ----------------------------------------------------------------------------
create or replace function fn_kiem_tra_ngan_sach_cong_doan()
returns trigger
language plpgsql
set search_path = pg_catalog, public, pg_temp
as $$
declare
    v_tong numeric(15,2);
    v_tran numeric(15,2);
begin
    select ngan_sach_don_gia into v_tran
    from ma_hang
    where ma_hang = new.ma_hang for update;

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

-- Khóa bảng công theo kỳ; không có dữ liệu/tài khoản mẫu.
create table khoa_bang_cong (
    ma_ky_luong varchar(15) primary key references ky_luong(ma_ky_luong),
    locked boolean not null default false,
    locked_at timestamp,
    locked_by integer references tai_khoan(id),
    constraint chk_kbc_nguoi_khoa check (not locked or (locked_at is not null and locked_by is not null))
);

create unique index uq_tk_ten_khong_phan_biet_hoa on tai_khoan (lower(ten_dang_nhap));
create index idx_nv_don_vi on nhan_vien(ma_don_vi);
create index idx_nvpc_phu_cap on nhan_vien_phu_cap(ma_phu_cap);
create index idx_lstd_nv on lich_su_thay_doi_luong(ma_nv);
create index idx_lstd_duyet on lich_su_thay_doi_luong(nguoi_duyet);
create index idx_psl_cong_doan on phieu_san_luong(ma_cong_doan);
create index idx_psl_don_vi_ngay on phieu_san_luong(ma_don_vi, ngay_lam_viec);
create index idx_psl_nhap on phieu_san_luong(nguoi_nhap);
create index idx_psl_kcs on phieu_san_luong(nguoi_kiem_kcs);
create index idx_cc_ca on cham_cong(ma_ca);
create index idx_dt_nv on don_tu(ma_nv);
create index idx_dt_duyet on don_tu(nguoi_duyet);
create index idx_pl_nv on phieu_luong(ma_nv);
create index idx_kbc_nguoi_khoa on khoa_bang_cong(locked_by);

-- Khóa kỳ dùng chung để các thao tác tính/chốt và cập nhật chi tiết được tuần tự hóa.
create function fn_bao_ve_phieu_luong() returns trigger
language plpgsql set search_path = pg_catalog, public, pg_temp as $$
declare
    v_ky varchar(15);
    v_trang_thai varchar(20);
begin
    v_ky := case when tg_op = 'DELETE' then old.ma_ky_luong else new.ma_ky_luong end;
    select trang_thai into v_trang_thai from ky_luong where ma_ky_luong = v_ky for update;
    if v_trang_thai = 'DA_KHOA' or (tg_op <> 'INSERT' and old.trang_thai = 'DA_CHOT') then
        raise exception 'Khong duoc sua/xoa phieu luong da chot hoac ky da khoa';
    end if;
    if tg_op = 'UPDATE' and (new.ma_ky_luong <> old.ma_ky_luong or new.ma_nv <> old.ma_nv or new.ma_phieu_luong <> old.ma_phieu_luong) then
        raise exception 'Khong duoc doi dinh danh phieu luong';
    end if;
    if tg_op = 'DELETE' then return old; end if;
    return new;
end;
$$;
create trigger trg_bao_ve_phieu_luong before insert or update or delete on phieu_luong
for each row execute function fn_bao_ve_phieu_luong();

create function fn_bao_ve_chi_tiet_luong() returns trigger
language plpgsql set search_path = pg_catalog, public, pg_temp as $$
declare
    v_ma varchar(30);
    v_trang_thai varchar(20);
begin
    if tg_op = 'UPDATE' and new.ma_phieu_luong <> old.ma_phieu_luong then
        raise exception 'Khong duoc chuyen chi tiet sang phieu khac';
    end if;
    v_ma := case when tg_op = 'DELETE' then old.ma_phieu_luong else new.ma_phieu_luong end;
    -- Cùng thứ tự khóa với nghiệp vụ tính/chốt: kỳ trước, phiếu sau.
    perform 1 from ky_luong k join phieu_luong p using(ma_ky_luong)
        where p.ma_phieu_luong = v_ma for update of k;
    select trang_thai into v_trang_thai from phieu_luong where ma_phieu_luong = v_ma for update;
    if v_trang_thai = 'DA_CHOT' then raise exception 'Chi tiet phieu da chot la bat bien'; end if;
    if tg_op = 'DELETE' then return old; end if;
    return new;
end;
$$;
create trigger trg_bao_ve_chi_tiet_luong before insert or update or delete on chi_tiet_phieu_luong
for each row execute function fn_bao_ve_chi_tiet_luong();

-- Kiểm tra ở cuối transaction để Java có thể lưu phiếu và 13 dòng trong cùng giao dịch.
create function fn_doi_soat_phieu_luong() returns trigger
language plpgsql set search_path = pg_catalog, public, pg_temp as $$
declare
    v_ma varchar(30);
    v_phieu phieu_luong%rowtype;
    v_count integer;
    v_t numeric;
    v_pc numeric;
    v_k numeric;
begin
    v_ma := case when tg_op = 'DELETE' then old.ma_phieu_luong else new.ma_phieu_luong end;
    select * into v_phieu from phieu_luong where ma_phieu_luong = v_ma;
    if not found then return null; end if;
    select count(*),
        coalesce(sum(thanh_tien) filter (where ma_khoan_muc in ('T1','T2','T3','T4','T5')),0),
        coalesce(sum(thanh_tien) filter (where ma_khoan_muc in ('T6','T7','T8','T9')),0),
        coalesce(sum(thanh_tien) filter (where left(ma_khoan_muc,1) = 'K'),0)
    into v_count, v_t, v_pc, v_k from chi_tiet_phieu_luong where ma_phieu_luong = v_ma;
    if v_count <> 13 or v_t <> v_phieu.tong_thu_nhap or v_pc <> v_phieu.tong_phu_cap_thuong or v_k <> v_phieu.tong_khau_tru then
        raise exception 'Phieu % phai du 13 khoan va tong D11 phai khop chi tiet', v_ma;
    end if;
    return null;
end;
$$;
create constraint trigger trg_doi_soat_phieu after insert or update on phieu_luong
deferrable initially deferred for each row execute function fn_doi_soat_phieu_luong();
create constraint trigger trg_doi_soat_chi_tiet after insert or update or delete on chi_tiet_phieu_luong
deferrable initially deferred for each row execute function fn_doi_soat_phieu_luong();

-- Chỉ bảo vệ bảng MayMac, không thay đổi các bảng khác đang có trong Supabase.
-- Không có policy cho anon/authenticated. Chỉ role JDBC nội bộ có quyền dữ liệu.
do $$
declare
    v_table text;
begin
    foreach v_table in array array[
        'phong_ban_chuyen','nhan_vien','cong_nhan_may_khoan','cong_nhan_ho_tro_kcs',
        'to_truong_chuyen','nv_van_phong_ky_thuat','danh_muc_phu_cap','nhan_vien_phu_cap',
        'lich_su_thay_doi_luong','ma_hang','cong_doan_may','phieu_san_luong','ca_lam_viec',
        'cham_cong','don_tu','ky_luong','cau_hinh_chinh_sach','phieu_luong',
        'chi_tiet_phieu_luong','tai_khoan','khoa_bang_cong'
    ] loop
        execute format('alter table public.%I enable row level security', v_table);
        execute format('revoke all on public.%I from public, anon, authenticated', v_table);
        execute format('grant select, insert, update, delete on public.%I to payroll_backend', v_table);
        execute format('create policy backend_only on public.%I to payroll_backend using (true) with check (true)', v_table);
    end loop;
    foreach v_table in array array[
        'nhan_vien_phu_cap_id_seq','lich_su_thay_doi_luong_id_seq','phieu_san_luong_ma_phieu_seq',
        'cham_cong_id_seq','don_tu_ma_don_seq','chi_tiet_phieu_luong_id_seq','tai_khoan_id_seq'
    ] loop
        execute format('revoke all on sequence public.%I from public, anon, authenticated', v_table);
        execute format('grant usage, select on sequence public.%I to payroll_backend', v_table);
    end loop;
end;
$$;

revoke all on function fn_kiem_tra_ngan_sach_cong_doan(), fn_bao_ve_phieu_luong(),
    fn_bao_ve_chi_tiet_luong(), fn_doi_soat_phieu_luong() from public, anon, authenticated;
grant execute on function fn_kiem_tra_ngan_sach_cong_doan(), fn_bao_ve_phieu_luong(),
    fn_bao_ve_chi_tiet_luong(), fn_doi_soat_phieu_luong() to payroll_backend;
commit;
