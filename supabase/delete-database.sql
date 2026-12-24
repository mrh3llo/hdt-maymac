-- MAYMAC: XÓA TOÀN BỘ BẢNG VÀ DỮ LIỆU CỦA ỨNG DỤNG, KHÔNG PHÂN BIỆT DEMO/THẬT.
-- Chỉ chạy thủ công sau khi sao lưu và xác nhận đúng project/database.
-- Không xóa schema public, auth, storage, extension hoặc role payroll_backend.
-- RESTRICT: nếu web khác phụ thuộc các bảng này, dừng và rollback thay vì xóa lan.
-- Sau khi chạy thành công, cài lại bằng supabase/schema.sql. Không tự động chạy khi deploy.
begin;
set local lock_timeout = '5s';

drop table if exists
    public.chi_tiet_phieu_luong,
    public.phieu_luong,
    public.khoa_bang_cong,
    public.ky_luong,
    public.cau_hinh_chinh_sach,
    public.cham_cong,
    public.don_tu,
    public.ca_lam_viec,
    public.phieu_san_luong,
    public.cong_doan_may,
    public.ma_hang,
    public.tai_khoan,
    public.lich_su_thay_doi_luong,
    public.nhan_vien_phu_cap,
    public.danh_muc_phu_cap,
    public.cong_nhan_may_khoan,
    public.cong_nhan_ho_tro_kcs,
    public.to_truong_chuyen,
    public.nv_van_phong_ky_thuat,
    public.nhan_vien,
    public.phong_ban_chuyen
restrict;

drop function if exists
    public.fn_kiem_tra_ngan_sach_cong_doan(),
    public.fn_bao_ve_phieu_luong(),
    public.fn_bao_ve_chi_tiet_luong(),
    public.fn_doi_soat_phieu_luong()
restrict;

-- Serial thông thường tự xóa theo bảng; dọn cả sequence tên cũ còn sót, không cascade.
drop sequence if exists
    public.nhan_vien_phu_cap_id_seq,
    public.lich_su_thay_doi_luong_id_seq,
    public.phieu_san_luong_ma_phieu_seq,
    public.cham_cong_id_seq,
    public.don_tu_ma_don_seq,
    public.chi_tiet_phieu_luong_id_seq,
    public.tai_khoan_id_seq
restrict;
commit;
