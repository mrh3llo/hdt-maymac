-- MAYMAC — BỘ DỮ LIỆU KIỂM THỬ, KHÔNG DÙNG CHO VẬN HÀNH THẬT.
-- Chạy SAU supabase/schema.sql trên database kiểm thử trống, bằng SQL Editor.
-- 6 tài khoản / 6 vai trò; mật khẩu kiểm thử chung: MayMac@Test2026!
-- Chỉ lưu BCrypt cost 12, mỗi tài khoản có salt riêng. Không thêm vào auth.users.
-- Chạy lại hoặc gặp dữ liệu hiện có sẽ dừng/rollback; không UPDATE/UPSERT dữ liệu cũ.
begin;
set local search_path = public, extensions, pg_catalog;
set local lock_timeout = '5s';

do $$
declare
    v_table text;
    v_has_data boolean;
begin
    foreach v_table in array array[
        'phong_ban_chuyen','nhan_vien','cong_nhan_may_khoan','cong_nhan_ho_tro_kcs',
        'to_truong_chuyen','nv_van_phong_ky_thuat','danh_muc_phu_cap','nhan_vien_phu_cap',
        'lich_su_thay_doi_luong','ma_hang','cong_doan_may','phieu_san_luong','ca_lam_viec',
        'cham_cong','don_tu','ky_luong','cau_hinh_chinh_sach','phieu_luong',
        'chi_tiet_phieu_luong','tai_khoan','khoa_bang_cong'
    ] loop
        execute format('lock table public.%I in share row exclusive mode', v_table);
        execute format('select exists (select 1 from public.%I)', v_table) into v_has_data;
        if v_has_data then
            raise exception 'Seed chi danh cho database kiem thu trong; bang % da co du lieu. Khong ghi de.', v_table;
        end if;
    end loop;
end;
$$;

create schema if not exists extensions;
create extension if not exists pgcrypto with schema extensions;

insert into phong_ban_chuyen(ma_don_vi, ten_don_vi, loai_don_vi, dinh_muc_san_luong_ngay) values
('TEST_CM01', 'Chuyền kiểm thử 1', 'CHUYEN_MAY', 200),
('TEST_CM02', 'Chuyền kiểm thử 2', 'CHUYEN_MAY', 180),
('TEST_HT', 'Tổ KCS kiểm thử', 'TO_HO_TRO', 0),
('TEST_VP', 'Văn phòng kiểm thử', 'VAN_PHONG', 0);

insert into nhan_vien(ma_nv, ma_don_vi, ho_ten, ngay_sinh, gioi_tinh, so_cccd,
    so_dien_thoai, ngay_vao_lam, loai_nhan_vien) values
('TEST_HR', 'TEST_VP', 'Nhân sự Kiểm thử', '1990-01-01', 'NU', '000000000001', '0000000001', '2020-01-01', 'VAN_PHONG'),
('TEST_KT', 'TEST_VP', 'Kế toán Kiểm thử', '1991-02-02', 'NAM', '000000000002', '0000000002', '2020-01-01', 'VAN_PHONG'),
('TEST_TT01', 'TEST_CM01', 'Tổ trưởng Kiểm thử 1', '1992-03-03', 'NAM', '000000000003', '0000000003', '2018-01-01', 'TO_TRUONG'),
('TEST_KCS', 'TEST_HT', 'KCS Kiểm thử', '1993-04-04', 'NU', '000000000004', '0000000004', '2022-01-01', 'HO_TRO_KCS'),
('TEST_CN01', 'TEST_CM01', 'Công nhân Kiểm thử 1', '1994-05-05', 'NU', '000000000005', '0000000005', '2023-01-01', 'MAY_KHOAN'),
('TEST_TT02', 'TEST_CM02', 'Tổ trưởng Kiểm thử 2', '1992-06-06', 'NAM', '000000000006', '0000000006', '2021-01-01', 'TO_TRUONG'),
('TEST_CN02', 'TEST_CM02', 'Công nhân Kiểm thử 2', '1995-07-07', 'NAM', '000000000007', '0000000007', '2023-01-01', 'MAY_KHOAN');

insert into nv_van_phong_ky_thuat(ma_nv, luong_co_ban, he_so_luong, so_nguoi_phu_thuoc, chuc_danh) values
('TEST_HR', 10000000, 1, 1, 'Chuyên viên nhân sự'),
('TEST_KT', 12000000, 1, 0, 'Kế toán tiền lương');
insert into to_truong_chuyen(ma_nv, luong_co_ban, ty_le_hoa_hong_chuyen, nguong_loi_cho_phep) values
('TEST_TT01', 9000000, 0.02, 2),
('TEST_TT02', 8500000, 0.02, 2);
insert into cong_nhan_ho_tro_kcs(ma_nv, vai_tro_ho_tro, don_gia_ngay_cong, phu_cap_doc_hai) values
('TEST_KCS', 'KCS', 320000, 300000);
insert into cong_nhan_may_khoan(ma_nv, bac_tay_nghe, chuyen_mon_chinh) values
('TEST_CN01', 4, 'May áo'),
('TEST_CN02', 3, 'May quần');

insert into tai_khoan(ma_nv, ten_dang_nhap, mat_khau_hash, vai_tro)
select ma_nv, username, crypt('MayMac@Test2026!', gen_salt('bf', 12)), role_code
from (values
    (null::varchar, 'test_admin', 'ADMIN'),
    ('TEST_HR', 'test_hr', 'HR'),
    ('TEST_KT', 'test_ketoan', 'KE_TOAN'),
    ('TEST_TT01', 'test_totruong', 'TO_TRUONG'),
    ('TEST_KCS', 'test_kcs', 'KCS'),
    ('TEST_CN01', 'test_nhanvien', 'NHAN_VIEN')
) as accounts(ma_nv, username, role_code);

insert into danh_muc_phu_cap(ma_phu_cap, ten_phu_cap, phuong_thuc_tinh, don_gia_mac_dinh, mien_thue_tncn) values
('PC_THAM_NIEN', 'Thâm niên kiểm thử', 'THEO_THAM_NIEN', 200000, false),
('TC_DI_LAI', 'Đi lại kiểm thử', 'CO_DINH_THANG', 300000, false),
('TC_AN_UONG', 'Ăn uống kiểm thử', 'THEO_NGAY_CONG', 30000, true);
insert into nhan_vien_phu_cap(ma_nv, ma_phu_cap, muc_huong_ap_dung, ngay_hieu_luc)
select n.ma_nv, p.ma_phu_cap,
    case when p.ma_phu_cap = 'PC_THAM_NIEN' then 200000
         when p.ma_phu_cap = 'TC_DI_LAI' and n.loai_nhan_vien = 'TO_TRUONG' then 500000
         else null end,
    date '2026-01-01'
from nhan_vien n cross join danh_muc_phu_cap p;
insert into lich_su_thay_doi_luong(ma_nv, loai_dieu_chinh, gia_tri_cu, gia_tri_moi, ngay_hieu_luc, ly_do, nguoi_duyet) values
('TEST_CN01', 'BAC_TAY_NGHE', 3, 4, '2026-11-01', 'Nâng bậc trong dữ liệu kiểm thử', 'TEST_HR'),
('TEST_KCS', 'DON_GIA_NGAY', 300000, 320000, '2026-11-01', 'Điều chỉnh đơn giá kiểm thử', 'TEST_HR');

insert into ma_hang(ma_hang, ten_san_pham, khach_hang, so_luong_dat_hang, ngan_sach_don_gia, ngay_bat_dau, han_giao_hang) values
('TEST_AO01', 'Áo kiểm thử', 'Khách hàng hư cấu A', 1000, 12000, '2026-11-01', '2026-12-31'),
('TEST_QUAN01', 'Quần kiểm thử', 'Khách hàng hư cấu B', 500, 15000, '2026-11-01', '2026-12-31');
insert into cong_doan_may(ma_cong_doan, ma_hang, ten_cong_doan, thu_tu_cong_doan, don_gia_cong_doan, dinh_muc_ngay, he_so_kho) values
('TEST_CD01', 'TEST_AO01', 'Ráp thân áo', 1, 2000, 200, 1),
('TEST_CD02', 'TEST_AO01', 'May cổ áo', 2, 4000, 150, 1.2),
('TEST_CD03', 'TEST_QUAN01', 'May thân quần', 1, 5000, 180, 1);

insert into ca_lam_viec(ma_ca, ten_ca, gio_bat_dau, gio_ket_thuc, he_so_ca) values
('TEST_CA_NGAY', 'Ca ngày kiểm thử', '08:00', '17:00', 1),
('TEST_CA_CHIEU', 'Ca chiều kiểm thử', '13:00', '21:00', 1);

-- Lịch công: tháng 11 đầy đủ dữ liệu, tháng 12 đến ngày 20, nghỉ Chủ nhật.
with dates as (
    select d::date as ngay
    from generate_series(date '2026-11-01', date '2026-12-20', interval '1 day') d
    where extract(isodow from d) <> 7
)
insert into cham_cong(ma_nv, ma_ca, ngay_cham_cong, gio_vao, gio_ra,
    so_cong_ghi_nhan, so_gio_ot, he_so_ot, trang_thai_cong)
select n.ma_nv, 'TEST_CA_NGAY', d.ngay,
    case when n.ma_nv = 'TEST_CN01' and d.ngay = date '2026-12-12' then null
         when n.ma_nv = 'TEST_HR' and d.ngay = date '2026-12-05' then d.ngay + time '08:15'
         else d.ngay + time '08:00' end,
    case when n.ma_nv = 'TEST_CN01' and d.ngay = date '2026-12-12' then null
         when n.ma_nv = 'TEST_CN01' and d.ngay = date '2026-12-04' then d.ngay + time '19:00'
         else d.ngay + time '17:00' end,
    case when n.ma_nv = 'TEST_CN01' and d.ngay = date '2026-12-12' then 0 else 1 end,
    case when n.ma_nv = 'TEST_CN01' and d.ngay = date '2026-12-04' then 2 else 0 end,
    1.5,
    case when n.ma_nv = 'TEST_CN01' and d.ngay = date '2026-12-12' then 'NGHI_CO_PHEP'
         when n.ma_nv = 'TEST_HR' and d.ngay = date '2026-12-05' then 'DI_MUON'
         else 'DU_CONG' end
from nhan_vien n cross join dates d;

insert into phieu_san_luong(ma_nv, ma_cong_doan, ma_don_vi, ngay_lam_viec,
    so_luong_nhap, so_luong_dat, so_luong_sua_lai, so_luong_hong, trang_thai,
    nguoi_nhap, nguoi_kiem_kcs, ghi_chu_kcs) values
('TEST_CN01', 'TEST_CD01', 'TEST_CM01', '2026-11-27', 200, 200, 0, 0, 'DA_XAC_NHAN', 'TEST_TT01', 'TEST_KCS', 'Lịch sử kỳ đã chốt'),
('TEST_CN02', 'TEST_CD03', 'TEST_CM02', '2026-11-27', 180, 180, 0, 0, 'DA_XAC_NHAN', 'TEST_TT02', 'TEST_KCS', 'Lịch sử chuyền 2'),
('TEST_CN01', 'TEST_CD01', 'TEST_CM01', '2026-12-14', 100, 100, 0, 0, 'DA_XAC_NHAN', 'TEST_TT01', 'TEST_KCS', 'Đã đạt'),
('TEST_CN01', 'TEST_CD02', 'TEST_CM01', '2026-12-15', 120, 0, 0, 0, 'CHO_KCS', 'TEST_TT01', null, null),
('TEST_CN01', 'TEST_CD01', 'TEST_CM01', '2026-12-16', 100, 90, 5, 5, 'TRA_LAI_SUA', 'TEST_TT01', 'TEST_KCS', 'Còn 5 hàng cần sửa, phải gửi kiểm lại'),
('TEST_CN01', 'TEST_CD02', 'TEST_CM01', '2026-12-17', 70, 0, 0, 0, 'MOI_NHAP', 'TEST_TT01', null, null),
('TEST_CN02', 'TEST_CD03', 'TEST_CM02', '2026-12-18', 80, 80, 0, 0, 'DA_XAC_NHAN', 'TEST_TT02', 'TEST_KCS', 'Dùng kiểm tra phạm vi chuyền');

insert into don_tu(ma_nv, loai_don, tu_thoi_gian, den_thoi_gian, ly_do, trang_thai, nguoi_duyet, ngay_duyet) values
('TEST_CN01', 'NGHI_PHEP_NAM', '2026-12-26 08:00', '2026-12-26 17:00', 'Đơn chờ tổ trưởng xử lý', 'CHO_DUYET', null, null),
('TEST_TT01', 'NGHI_PHEP_NAM', '2026-12-28 08:00', '2026-12-28 17:00', 'Đơn tổ trưởng, HR xử lý; không tự duyệt', 'CHO_DUYET', null, null),
('TEST_KCS', 'GIAI_TRINH_CONG', '2026-12-21 08:00', '2026-12-21 17:00', 'Giải trình kiểm thử, HR xử lý', 'CHO_DUYET', null, null),
('TEST_KT', 'DANG_KY_OT', '2026-12-26 17:00', '2026-12-26 19:00', 'Đăng ký OT kiểm thử của kế toán', 'CHO_DUYET', null, null),
('TEST_CN02', 'NGHI_OM', '2026-12-26 08:00', '2026-12-26 17:00', 'Đơn chuyền 2, không thuộc tổ trưởng 1', 'CHO_DUYET', null, null),
('TEST_CN01', 'NGHI_PHEP_NAM', '2026-12-12 08:00', '2026-12-12 17:00', 'Nghỉ phép đã duyệt, có bản ghi công tương ứng', 'DA_DUYET', 'TEST_TT01', '2026-12-11 15:00'),
('TEST_CN01', 'DANG_KY_OT', '2026-12-04 17:00', '2026-12-04 19:00', 'OT đã duyệt, có 2 giờ công OT tương ứng', 'DA_DUYET', 'TEST_TT01', '2026-12-03 15:00'),
('TEST_CN01', 'GIAI_TRINH_CONG', '2026-12-07 08:00', '2026-12-07 09:00', 'Ví dụ đơn đã bị từ chối', 'TU_CHOI', 'TEST_HR', '2026-12-08 10:00'),
('TEST_CN01', 'DANG_KY_OT', '2026-12-29 17:00', '2026-12-29 19:00', 'Ví dụ đơn nhân viên đã hủy', 'DA_HUY', null, null);

insert into ky_luong(ma_ky_luong, thang, nam, ngay_bat_dau, ngay_ket_thuc, so_ngay_cong_chuan) values
('TEST_2026_11', 11, 2026, '2026-11-01', '2026-11-30', 26),
('TEST_2026_12', 12, 2026, '2026-12-01', '2026-12-31', 26);

-- Tham số giả định để thử phần mềm, không phải chính sách pháp luật hoặc dữ liệu lương thật.
-- Các tỷ lệ được model Java đọc dưới dạng hệ số: 0.105 = 10.5%.
insert into cau_hinh_chinh_sach(ma_cau_hinh, ten_chinh_sach, gia_tri_tham_so, don_vi_tinh, ngay_ap_dung) values
('TY_LE_BHXH_NLD', 'BHXH kiểm thử', 0.105, 'PHAN_TRAM', '2026-01-01'),
('GIAM_TRU_BAN_THAN', 'Giảm trừ kiểm thử', 11000000, 'VND', '2026-01-01'),
('GIAM_TRU_NGUOI_PHU_THUOC', 'Giảm trừ NPT kiểm thử', 4400000, 'VND', '2026-01-01'),
('LUONG_DONG_BHXH_TOI_THIEU', 'Căn cứ BHXH kiểm thử', 5500000, 'VND', '2026-01-01'),
('DON_GIA_BOI_THUONG_VAT_TU', 'Bồi thường vật tư kiểm thử - tắt', 0, 'VND', '2026-01-01'),
('THUONG_CHUYEN_CAN', 'Chuyên cần kiểm thử', 300000, 'VND', '2026-01-01'),
('PHAT_DI_TRE', 'Khấu trừ đi trễ kiểm thử - tắt', 0, 'VND', '2026-01-01'),
('NGUONG_DI_TRE', 'Ngưỡng kiểm thử', 3, 'NGAY', '2026-01-01'),
('TY_LE_THUONG_VUOT_DINH_MUC', 'Thưởng vượt kiểm thử', 0.1, 'PHAN_TRAM', '2026-01-01'),
('TY_LE_THUONG_NANG_SUAT', 'Thưởng năng suất kiểm thử', 0.05, 'PHAN_TRAM', '2026-01-01'),
('THAM_NIEN_MOC_1', 'Mốc 1 kiểm thử', 3, 'NAM', '2026-01-01'),
('THAM_NIEN_MUC_1', 'Mức 1 kiểm thử', 200000, 'VND', '2026-01-01'),
('THAM_NIEN_MOC_2', 'Mốc 2 kiểm thử', 5, 'NAM', '2026-01-01'),
('THAM_NIEN_MUC_2', 'Mức 2 kiểm thử', 500000, 'VND', '2026-01-01'),
('THAM_NIEN_MOC_3', 'Mốc 3 kiểm thử', 10, 'NAM', '2026-01-01'),
('THAM_NIEN_MUC_3', 'Mức 3 kiểm thử', 1000000, 'VND', '2026-01-01');

-- Fixture phiếu tháng 11: chỉ phục vụ hiển thị/lịch sử. Không phải oracle tính lương.
create temporary table seed_payroll_fixture(ma_nv varchar(20) primary key, items numeric[] not null)
on commit drop;
insert into seed_payroll_fixture values
('TEST_HR', array[10000000,0,0,0,0,200000,300000,750000,0,1050000,0,0,0]),
('TEST_KT', array[12000000,0,0,0,0,200000,300000,750000,0,1260000,0,0,0]),
('TEST_TT01', array[9000000,0,0,500000,0,500000,500000,750000,300000,945000,0,0,0]),
('TEST_KCS', array[8000000,0,0,300000,0,200000,300000,750000,300000,840000,0,0,0]),
('TEST_CN01', array[0,11000000,0,0,500000,200000,300000,750000,300000,577500,0,0,0]),
('TEST_TT02', array[8500000,0,0,400000,0,200000,500000,750000,300000,892500,0,0,0]),
('TEST_CN02', array[0,10500000,0,0,300000,200000,300000,750000,300000,577500,0,0,0]);

insert into phieu_luong(ma_phieu_luong, ma_ky_luong, ma_nv, loai_nv_tai_thoi_diem,
    tong_thu_nhap, tong_phu_cap_thuong, tong_khau_tru, luong_thuc_lanh, ngay_tao)
select 'TEST_PL11_' || f.ma_nv, 'TEST_2026_11', f.ma_nv, n.loai_nhan_vien,
    s.thu_nhap, s.phu_cap, s.khau_tru, greatest(s.thu_nhap + s.phu_cap - s.khau_tru, 0),
    timestamp '2026-12-01 09:00'
from seed_payroll_fixture f join nhan_vien n using(ma_nv)
cross join lateral (
    select sum(f.items[i]) filter (where i between 1 and 5) as thu_nhap,
           sum(f.items[i]) filter (where i between 6 and 9) as phu_cap,
           sum(f.items[i]) filter (where i between 10 and 13) as khau_tru
    from generate_subscripts(f.items, 1) i
) s;
insert into chi_tiet_phieu_luong(ma_phieu_luong, ma_khoan_muc, nhom_khoan_muc, dien_giai, thanh_tien)
select 'TEST_PL11_' || f.ma_nv,
    case when i <= 9 then 'T' || i else 'K' || (i - 9) end,
    case when i <= 9 then 'THU_NHAP' else 'KHAU_TRU' end,
    (array['Lương thời gian','Lương sản phẩm','Làm thêm giờ','Hoa hồng và năng suất',
           'Thưởng vượt định mức','Phụ cấp thâm niên','Trợ cấp đi lại','Trợ cấp ăn uống',
           'Phụ cấp đặc thù và chuyên cần','Bảo hiểm','Khấu trừ hàng hỏng','Khấu trừ vi phạm','Thuế TNCN'])[i],
    f.items[i]
from seed_payroll_fixture f cross join lateral generate_subscripts(f.items, 1) i;

-- Đối soát đủ 13 dòng và tổng D11 trước khi khóa snapshot.
set constraints all immediate;
update phieu_luong set trang_thai = 'DA_CHOT' where ma_ky_luong = 'TEST_2026_11';
update ky_luong set trang_thai = 'DA_KHOA' where ma_ky_luong = 'TEST_2026_11';
insert into khoa_bang_cong(ma_ky_luong, locked, locked_at, locked_by) values
('TEST_2026_11', true, '2026-12-01 09:00',
    (select id from tai_khoan where ten_dang_nhap = 'test_admin')),
('TEST_2026_12', false, null, null);

do $$
begin
    if (select count(*) from tai_khoan) <> 6
       or (select count(distinct vai_tro) from tai_khoan) <> 6
       or (select count(distinct loai_nhan_vien) from nhan_vien) <> 4
       or (select count(*) from phieu_luong) <> 7
       or (select count(*) from chi_tiet_phieu_luong) <> 91 then
        raise exception 'Seed khong du du lieu vai tro/nhom luong/phieu luong';
    end if;
end;
$$;
commit;
