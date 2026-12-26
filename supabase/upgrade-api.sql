-- Nâng cấp một lần từ schema 24–25/12/2026 lên API thật; không xóa dữ liệu.
-- Sao lưu trước. Chỉ chạy sau khi đối chiếu GUIDES-003 và đúng database.
begin;
do $$
begin
    if (select count(*) from information_schema.tables where table_schema='public' and table_type='BASE TABLE') <> 21 then
        raise exception 'Schema không có đúng 21 bảng MayMac; dừng để kiểm tra thủ công.';
    end if;
    if exists(select 1 from information_schema.columns where table_schema='public' and table_name='ky_luong' and column_name='nguon_du_lieu') then
        raise exception 'Đã nâng cấp hoặc schema khác phiên bản; không chạy lại.';
    end if;
end $$;
alter table cham_cong add column ghi_chu varchar(255);
alter table ky_luong add column nguon_du_lieu text;
alter table don_tu add column nguoi_duyet_tai_khoan integer references tai_khoan(id);
alter table don_tu drop constraint chk_dt_duyet;
alter table don_tu add constraint chk_dt_duyet check (trang_thai not in ('DA_DUYET','TU_CHOI') or ((nguoi_duyet is not null or nguoi_duyet_tai_khoan is not null) and ngay_duyet is not null));
alter table phieu_san_luong alter column nguoi_nhap drop not null;
alter table phieu_san_luong add column nguoi_nhap_tai_khoan integer references tai_khoan(id);
alter table phieu_san_luong add column nguoi_kiem_tai_khoan integer references tai_khoan(id);
alter table phieu_san_luong add constraint chk_psl_nguoi_nhap check (nguoi_nhap is not null or nguoi_nhap_tai_khoan is not null);
alter table phieu_san_luong drop constraint chk_psl_xac_nhan;
alter table phieu_san_luong add constraint chk_psl_xac_nhan check (trang_thai <> 'DA_XAC_NHAN' or (so_luong_sua_lai=0 and (nguoi_kiem_kcs is not null or nguoi_kiem_tai_khoan is not null)));
alter table lich_su_thay_doi_luong alter column nguoi_duyet drop not null;
alter table lich_su_thay_doi_luong add column nguoi_duyet_tai_khoan integer references tai_khoan(id);
alter table lich_su_thay_doi_luong add constraint chk_lstd_actor check (nguoi_duyet is not null or nguoi_duyet_tai_khoan is not null);
create index idx_dt_actor on don_tu(nguoi_duyet_tai_khoan);
create index idx_psl_nhap_actor on phieu_san_luong(nguoi_nhap_tai_khoan);
create index idx_psl_kcs_actor on phieu_san_luong(nguoi_kiem_tai_khoan);
create index idx_lstd_actor on lich_su_thay_doi_luong(nguoi_duyet_tai_khoan);
commit;
