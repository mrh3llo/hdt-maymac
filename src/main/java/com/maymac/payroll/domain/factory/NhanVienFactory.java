package com.maymac.payroll.domain.factory;

import com.maymac.payroll.domain.entity.CongNhanHoTroKCS;
import com.maymac.payroll.domain.entity.CongNhanMayKhoan;
import com.maymac.payroll.domain.entity.NhanVien;
import com.maymac.payroll.domain.entity.NhanVienVanPhongKT;
import com.maymac.payroll.domain.entity.PhongBanChuyen;
import com.maymac.payroll.domain.entity.ToTruongChuyen;
import com.maymac.payroll.domain.enums.LoaiNhanVien;
import org.springframework.stereotype.Component;

/** Factory Pattern – chọn đúng lớp con khi HR tạo hồ sơ nhân sự mới. */
@Component
public class NhanVienFactory {

    public NhanVien taoMoi(LoaiNhanVien loai, String maNv, PhongBanChuyen donVi) {
        NhanVien nhanVien = switch (loai) {
            case MAY_KHOAN -> new CongNhanMayKhoan();
            case HO_TRO_KCS -> new CongNhanHoTroKCS();
            case TO_TRUONG -> new ToTruongChuyen();
            case VAN_PHONG -> new NhanVienVanPhongKT();
        };
        nhanVien.setMaNv(maNv);
        nhanVien.setDonVi(donVi);
        nhanVien.setLoaiNhanVien(loai);
        return nhanVien;
    }
}
