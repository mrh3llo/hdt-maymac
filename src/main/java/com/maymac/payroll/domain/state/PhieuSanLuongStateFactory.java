package com.maymac.payroll.domain.state;

import com.maymac.payroll.domain.enums.TrangThaiPhieuSanLuong;

import java.util.EnumMap;
import java.util.Map;

public final class PhieuSanLuongStateFactory {

    private static final Map<TrangThaiPhieuSanLuong, IPhieuSanLuongState> STATES =
            new EnumMap<>(TrangThaiPhieuSanLuong.class);

    static {
        STATES.put(TrangThaiPhieuSanLuong.MOI_NHAP, new MoiNhapState());
        STATES.put(TrangThaiPhieuSanLuong.CHO_KCS, new ChoKCSKiemTraState());
        STATES.put(TrangThaiPhieuSanLuong.DA_XAC_NHAN, new DaXacNhanState());
        STATES.put(TrangThaiPhieuSanLuong.TRA_LAI_SUA, new TraLaiSuaHangState());
    }

    private PhieuSanLuongStateFactory() {
    }

    public static IPhieuSanLuongState of(TrangThaiPhieuSanLuong trangThai) {
        IPhieuSanLuongState state = STATES.get(trangThai);
        if (state == null) {
            throw new IllegalArgumentException("Trạng thái phiếu sản lượng không hợp lệ: " + trangThai);
        }
        return state;
    }
}
