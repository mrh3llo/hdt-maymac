package com.maymac.payroll.domain.state;

import com.maymac.payroll.domain.entity.PhieuSanLuong;
import com.maymac.payroll.domain.enums.TrangThaiPhieuSanLuong;

public class TraLaiSuaHangState implements IPhieuSanLuongState {

    @Override
    public void nopLai(PhieuSanLuong phieu) {
        phieu.setTrangThai(TrangThaiPhieuSanLuong.CHO_KCS);
    }
}
