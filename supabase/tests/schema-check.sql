-- Chạy SAU schema.sql trên database kiểm thử trống, không chạy trên dữ liệu thật.
-- Mọi dữ liệu kiểm thử được ROLLBACK.
begin;
do $$
begin
    if has_table_privilege('anon','public.tai_khoan','select')
       or has_table_privilege('authenticated','public.phieu_luong','select') then
        raise exception 'Du lieu nhay cam dang bi cap quyen Data API';
    end if;
    if not (select relrowsecurity from pg_class where oid = 'public.tai_khoan'::regclass) then
        raise exception 'Tai khoan chua bat RLS';
    end if;
end;
$$;
insert into phong_ban_chuyen(ma_don_vi,ten_don_vi,loai_don_vi) values ('_TEST_DV','Test','VAN_PHONG');
insert into nhan_vien(ma_nv,ma_don_vi,ho_ten,ngay_sinh,gioi_tinh,so_cccd,so_dien_thoai,ngay_vao_lam,loai_nhan_vien)
values ('_TEST_NV','_TEST_DV','Test','2000-01-01','NAM','_TEST_CCCD','0000000000','2020-01-01','VAN_PHONG');
insert into ky_luong(ma_ky_luong,thang,nam,ngay_bat_dau,ngay_ket_thuc,so_ngay_cong_chuan,trang_thai) values ('_TEST_KY',1,2099,'2099-01-01','2099-01-31',26,'DANG_MO');

-- Role backend có quyền đọc/ghi qua RLS nhưng không sở hữu bảng.
set local role payroll_backend;
insert into phieu_luong(ma_phieu_luong,ma_ky_luong,ma_nv,loai_nv_tai_thoi_diem,tong_thu_nhap,tong_phu_cap_thuong,tong_khau_tru,luong_thuc_lanh)
values ('_TEST_PL','_TEST_KY','_TEST_NV','VAN_PHONG',5,4,4,5);
insert into chi_tiet_phieu_luong(ma_phieu_luong,ma_khoan_muc,nhom_khoan_muc,dien_giai,thanh_tien)
select '_TEST_PL', 'T' || n, 'THU_NHAP', 'Test', 1 from generate_series(1,9) n
union all
select '_TEST_PL', 'K' || n, 'KHAU_TRU', 'Test', 1 from generate_series(1,4) n;
set constraints all immediate;

do $$
begin
    begin
        update phieu_luong set tong_thu_nhap = 6, luong_thuc_lanh = 6 where ma_phieu_luong = '_TEST_PL';
        raise exception 'TEST_FAILED: chap nhan tong D11 sai';
    exception when raise_exception then
        if sqlerrm like 'TEST_FAILED:%' then raise; end if;
    end;
    begin
        delete from chi_tiet_phieu_luong where ma_phieu_luong = '_TEST_PL' and ma_khoan_muc = 'K4';
        raise exception 'TEST_FAILED: chap nhan thieu khoan';
    exception when raise_exception then
        if sqlerrm like 'TEST_FAILED:%' then raise; end if;
    end;
    begin
        insert into chi_tiet_phieu_luong(ma_phieu_luong,ma_khoan_muc,nhom_khoan_muc,dien_giai)
        values ('_TEST_PL','T1','THU_NHAP','Test');
        raise exception 'TEST_FAILED: chap nhan khoan trung';
    exception when unique_violation then null;
    end;
end;
$$;
update phieu_luong set trang_thai = 'DA_CHOT' where ma_phieu_luong = '_TEST_PL';
do $$
begin
    begin
        update chi_tiet_phieu_luong set thanh_tien = 2 where ma_phieu_luong = '_TEST_PL' and ma_khoan_muc = 'T1';
        raise exception 'TEST_FAILED: sua duoc snapshot';
    exception when raise_exception then
        if sqlerrm like 'TEST_FAILED:%' then raise; end if;
    end;
end;
$$;
reset role;
rollback;
-- PASS nếu toàn bộ câu lệnh chạy thành công.
