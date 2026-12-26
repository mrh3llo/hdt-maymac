package com.maymac.payroll.domain.state;

import com.maymac.payroll.domain.entity.NhanVien;
import com.maymac.payroll.domain.entity.PhieuSanLuong;
import com.maymac.payroll.domain.enums.TrangThaiPhieuSanLuong;

public class ChoKCSKiemTraState implements IPhieuSanLuongState {

    @Override
    public void xacNhan(PhieuSanLuong phieu, NhanVien nguoiKiem, int dat, int suaLai, int hong) {
        if (dat < 0 || suaLai < 0 || hong < 0) {
            throw new IllegalArgumentException("Số lượng đạt / sửa lại / hỏng không được âm");
        }
        if (dat + suaLai + hong != phieu.getSoLuongNhap()) {
            throw new IllegalArgumentException(
                    "Đối soát KCS thất bại: đạt + sửa lại + hỏng phải bằng số lượng nhập ("
                            + phieu.getSoLuongNhap() + ")");
        }
        phieu.setSoLuongDat(dat);
        phieu.setSoLuongSuaLai(suaLai);
        phieu.setSoLuongHong(hong);
        phieu.setNguoiKiemKcs(nguoiKiem);
        phieu.setTrangThai(suaLai > 0 ? TrangThaiPhieuSanLuong.TRA_LAI_SUA : TrangThaiPhieuSanLuong.DA_XAC_NHAN);
    }

    @Override
    public void traLaiSua(PhieuSanLuong phieu, NhanVien nguoiKiem, String ghiChu) {
        phieu.setNguoiKiemKcs(nguoiKiem);
        phieu.setGhiChuKcs(ghiChu);
        phieu.setTrangThai(TrangThaiPhieuSanLuong.TRA_LAI_SUA);
    }
}
