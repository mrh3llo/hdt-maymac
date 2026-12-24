-- Xóa toàn bộ 20 bảng theo thứ tự từ bảng con đến bảng cha để tránh xung đột khóa ngoại

-- Phân hệ 4: Tính lương & Phiếu lương
DROP TABLE IF EXISTS chi_tiet_phieu_luong CASCADE;
DROP TABLE IF EXISTS phieu_luong CASCADE;
DROP TABLE IF EXISTS ky_luong CASCADE;
DROP TABLE IF EXISTS cau_hinh_chinh_sach CASCADE;

-- Phân hệ 3: Chấm công & Quản lý đơn từ
DROP TABLE IF EXISTS cham_cong CASCADE;
DROP TABLE IF EXISTS don_tu CASCADE;
DROP TABLE IF EXISTS ca_lam_viec CASCADE;

-- Phân hệ 2: Sản xuất, Mã hàng & Phiếu sản lượng
DROP TABLE IF EXISTS phieu_san_luong CASCADE;
DROP TABLE IF EXISTS cong_doan_may CASCADE;
DROP TABLE IF EXISTS ma_hang CASCADE;

-- Phân hệ 5: Tài khoản & Phân quyền
DROP TABLE IF EXISTS tai_khoan CASCADE;

-- Phân hệ 1: Nhân sự, Kế thừa & Phụ cấp
DROP TABLE IF EXISTS lich_su_thay_doi_luong CASCADE;
DROP TABLE IF EXISTS nhan_vien_phu_cap CASCADE;
DROP TABLE IF EXISTS danh_muc_phu_cap CASCADE;
DROP TABLE IF EXISTS cong_nhan_may_khoan CASCADE;
DROP TABLE IF EXISTS cong_nhan_ho_tro_kcs CASCADE;
DROP TABLE IF EXISTS to_truong_chuyen CASCADE;
DROP TABLE IF EXISTS nv_van_phong_ky_thuat CASCADE;
DROP TABLE IF EXISTS nhan_vien CASCADE;
DROP TABLE IF EXISTS phong_ban_chuyen CASCADE;