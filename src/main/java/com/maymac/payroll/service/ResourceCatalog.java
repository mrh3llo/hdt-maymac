package com.maymac.payroll.service;

import java.util.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

/** Danh sách bảng/cột cố định; không lấy định danh SQL từ request. */
public final class ResourceCatalog {
    public record Resource(String table,String key,List<String> fields,Set<String> required,boolean generated) {}
    private static final Map<String,Resource> ALL=new LinkedHashMap<>();
    static {
        add("departments","phong_ban_chuyen","ma_don_vi",false,"ten_don_vi loai_don_vi dinh_muc_san_luong_ngay trang_thai","ten_don_vi loai_don_vi");
        add("employees","nhan_vien","ma_nv",false,"ma_don_vi ho_ten ngay_sinh gioi_tinh so_cccd so_dien_thoai ngay_vao_lam loai_nhan_vien che_do_thai_san trang_thai","ma_don_vi ho_ten ngay_sinh gioi_tinh so_cccd so_dien_thoai ngay_vao_lam loai_nhan_vien");
        add("salaryHistory","lich_su_thay_doi_luong","id",true,"ma_nv loai_dieu_chinh gia_tri_cu gia_tri_moi ngay_hieu_luc ly_do nguoi_duyet","ma_nv loai_dieu_chinh gia_tri_cu gia_tri_moi ngay_hieu_luc ly_do");
        add("allowances","danh_muc_phu_cap","ma_phu_cap",false,"ten_phu_cap phuong_thuc_tinh don_gia_mac_dinh mien_thue_tncn trang_thai","ten_phu_cap phuong_thuc_tinh don_gia_mac_dinh");
        add("employeeAllowances","nhan_vien_phu_cap","id",true,"ma_nv ma_phu_cap muc_huong_ap_dung ngay_hieu_luc ngay_het_han trang_thai","ma_nv ma_phu_cap ngay_hieu_luc");
        add("products","ma_hang","ma_hang",false,"ten_san_pham khach_hang so_luong_dat_hang ngan_sach_don_gia ngay_bat_dau han_giao_hang trang_thai","ten_san_pham khach_hang so_luong_dat_hang ngan_sach_don_gia ngay_bat_dau han_giao_hang");
        add("operations","cong_doan_may","ma_cong_doan",false,"ma_hang ten_cong_doan thu_tu_cong_doan don_gia_cong_doan dinh_muc_ngay he_so_kho","ma_hang ten_cong_doan thu_tu_cong_doan don_gia_cong_doan dinh_muc_ngay he_so_kho");
        add("productionSlips","phieu_san_luong","ma_phieu",true,"ma_nv ma_cong_doan ma_don_vi ngay_lam_viec so_luong_nhap so_luong_dat so_luong_sua_lai so_luong_hong trang_thai nguoi_nhap nguoi_kiem_kcs ghi_chu_kcs","ma_nv ma_cong_doan ma_don_vi ngay_lam_viec so_luong_nhap");
        add("shifts","ca_lam_viec","ma_ca",false,"ten_ca gio_bat_dau gio_ket_thuc he_so_ca","ten_ca gio_bat_dau gio_ket_thuc he_so_ca");
        add("attendance","cham_cong","id",true,"ma_nv ma_ca ngay_cham_cong so_cong_ghi_nhan so_gio_ot he_so_ot trang_thai_cong ghi_chu","ma_nv ma_ca ngay_cham_cong so_cong_ghi_nhan so_gio_ot he_so_ot trang_thai_cong");
        add("attendanceLocks","khoa_bang_cong","ma_ky_luong",false,"locked locked_at locked_by","locked");
        add("requests","don_tu","ma_don",true,"ma_nv loai_don tu_thoi_gian den_thoi_gian ly_do trang_thai nguoi_duyet ngay_duyet nguoi_duyet_tai_khoan","ma_nv loai_don tu_thoi_gian den_thoi_gian ly_do");
        add("payrollPeriods","ky_luong","ma_ky_luong",false,"thang nam ngay_bat_dau ngay_ket_thuc so_ngay_cong_chuan trang_thai","thang nam ngay_bat_dau ngay_ket_thuc so_ngay_cong_chuan");
        add("policy","cau_hinh_chinh_sach","ma_cau_hinh",false,"ten_chinh_sach gia_tri_tham_so don_vi_tinh ngay_ap_dung","ten_chinh_sach gia_tri_tham_so don_vi_tinh ngay_ap_dung");
        add("payslips","phieu_luong","ma_phieu_luong",false,"ma_ky_luong ma_nv loai_nv_tai_thoi_diem tong_thu_nhap tong_phu_cap_thuong tong_khau_tru luong_thuc_lanh trang_thai ngay_tao","");
        add("accounts","tai_khoan","id",true,"ma_nv ten_dang_nhap vai_tro trang_thai_hoat_dong","ten_dang_nhap vai_tro");
    }
    private static void add(String name,String table,String key,boolean generated,String fields,String required) {
        var all=new ArrayList<>(List.of(key));all.addAll(List.of(fields.split(" ")));
        ALL.put(name,new Resource(table,key,List.copyOf(all),required.isEmpty()?Set.of():Set.of(required.split(" ")),generated));
    }
    public static Resource get(String name) {
        var result=ALL.get(name);
        if(result==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Tài nguyên không tồn tại.");
        return result;
    }
    public static Set<String> names(){return Collections.unmodifiableSet(ALL.keySet());}
    private ResourceCatalog(){}
}
