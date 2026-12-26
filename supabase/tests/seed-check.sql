-- Chạy SAU schema.sql + seed.sql trên DB kiểm thử, trước khi tự thay đổi dữ liệu.
-- Chỉ kiểm tra/đọc. ROLLBACK kết thúc transaction, không xóa dữ liệu seed.
begin;
set local search_path = public, extensions, pg_catalog;
do $$
declare
    v_table text;
    v_count integer;
begin
    if (select count(*) from tai_khoan) <> 6
       or (select count(distinct vai_tro) from tai_khoan) <> 6
       or exists (select 1 from tai_khoan group by vai_tro having count(*) <> 1) then
        raise exception 'FAIL: phai co dung mot tai khoan moi vai tro';
    end if;
    if exists (select 1 from tai_khoan
               where not trang_thai_hoat_dong
                  or mat_khau_hash !~ '^\$2[aby]\$12\$'
                  or crypt('MayMac@Test2026!', mat_khau_hash) <> mat_khau_hash)
       or (select count(distinct mat_khau_hash) from tai_khoan) <> 6 then
        raise exception 'FAIL: BCrypt/password/salt khong dung';
    end if;
    if (select ma_nv from tai_khoan where vai_tro = 'ADMIN') is not null
       or (select count(*) from tai_khoan where vai_tro <> 'ADMIN' and ma_nv is not null) <> 5 then
        raise exception 'FAIL: lien ket ho so cua tai khoan';
    end if;
    if (select count(*) from nhan_vien) <> 7
       or (select count(distinct loai_nhan_vien) from nhan_vien) <> 4
       or exists (
           select 1 from nhan_vien n
           left join cong_nhan_may_khoan mk using(ma_nv)
           left join cong_nhan_ho_tro_kcs kcs using(ma_nv)
           left join to_truong_chuyen tt using(ma_nv)
           left join nv_van_phong_ky_thuat vp using(ma_nv)
           where (case when mk.ma_nv is null then 0 else 1 end
                + case when kcs.ma_nv is null then 0 else 1 end
                + case when tt.ma_nv is null then 0 else 1 end
                + case when vp.ma_nv is null then 0 else 1 end) <> 1
              or (n.loai_nhan_vien = 'MAY_KHOAN' and mk.ma_nv is null)
              or (n.loai_nhan_vien = 'HO_TRO_KCS' and kcs.ma_nv is null)
              or (n.loai_nhan_vien = 'TO_TRUONG' and tt.ma_nv is null)
              or (n.loai_nhan_vien = 'VAN_PHONG' and vp.ma_nv is null)
       ) then raise exception 'FAIL: ke thua 4 nhom nhan vien'; end if;

    if (select count(*) from cham_cong) <> 294
       or (select count(*) from nhan_vien_phu_cap) <> 21
       or (select count(*) from phieu_san_luong) <> 7
       or (select count(distinct trang_thai) from phieu_san_luong) <> 4
       or (select count(*) from don_tu) <> 9 then
        raise exception 'FAIL: du lieu cong/phu cap/KCS/don tu';
    end if;
    if exists (select 1 from phieu_san_luong p join nhan_vien n on n.ma_nv = p.ma_nv
               join nhan_vien tt on tt.ma_nv = p.nguoi_nhap
               where n.ma_don_vi <> p.ma_don_vi or tt.ma_don_vi <> p.ma_don_vi)
       or exists (select 1 from don_tu where ma_nv = nguoi_duyet) then
        raise exception 'FAIL: sai chuyen hoac tu duyet don';
    end if;
    if (select count(*) from phieu_luong) <> 7
       or (select count(*) from chi_tiet_phieu_luong) <> 91
       or exists (
           select 1 from phieu_luong p
           left join chi_tiet_phieu_luong c using(ma_phieu_luong)
           group by p.ma_phieu_luong
           having count(c.id) <> 13
              or sum(c.thanh_tien) filter(where c.ma_khoan_muc in ('T1','T2','T3','T4','T5')) <> p.tong_thu_nhap
              or sum(c.thanh_tien) filter(where c.ma_khoan_muc in ('T6','T7','T8','T9')) <> p.tong_phu_cap_thuong
              or sum(c.thanh_tien) filter(where left(c.ma_khoan_muc,1) = 'K') <> p.tong_khau_tru
       )
       or exists (select 1 from phieu_luong where trang_thai <> 'DA_CHOT'
                  or luong_thuc_lanh <> greatest(tong_thu_nhap + tong_phu_cap_thuong - tong_khau_tru,0)) then
        raise exception 'FAIL: 13 khoan/tong D11/snapshot';
    end if;
    if not exists (select 1 from ky_luong k join khoa_bang_cong b using(ma_ky_luong)
                   where k.ma_ky_luong = 'TEST_2026_11' and k.trang_thai = 'DA_KHOA' and b.locked)
       or not exists (select 1 from ky_luong k join khoa_bang_cong b using(ma_ky_luong)
                      where k.ma_ky_luong = 'TEST_2026_12' and k.trang_thai = 'DANG_MO' and not b.locked)
       or exists (select 1 from phieu_luong where ma_ky_luong = 'TEST_2026_12') then
        raise exception 'FAIL: trang thai ky luong';
    end if;
    foreach v_table in array array[
        'phong_ban_chuyen','nhan_vien','cong_nhan_may_khoan','cong_nhan_ho_tro_kcs',
        'to_truong_chuyen','nv_van_phong_ky_thuat','danh_muc_phu_cap','nhan_vien_phu_cap',
        'lich_su_thay_doi_luong','ma_hang','cong_doan_may','phieu_san_luong','ca_lam_viec',
        'cham_cong','don_tu','ky_luong','cau_hinh_chinh_sach','phieu_luong',
        'chi_tiet_phieu_luong','tai_khoan','khoa_bang_cong'
    ] loop
        execute format('select count(*) from public.%I', v_table) into v_count;
        if v_count = 0 then raise exception 'FAIL: bang % chua co du lieu', v_table; end if;
        if has_table_privilege('anon', 'public.' || v_table, 'select')
           or has_table_privilege('authenticated', 'public.' || v_table, 'select') then
            raise exception 'FAIL: quyen Data API bi mo o %', v_table;
        end if;
    end loop;
    raise notice 'PASS: 6 roles, 7 employees, 21 populated tables, 7 snapshots x 13 items, D11 and RLS grants.';
end;
$$;
rollback;
