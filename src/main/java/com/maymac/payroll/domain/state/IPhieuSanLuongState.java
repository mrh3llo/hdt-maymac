package com.maymac.payroll.domain.state;

import com.maymac.payroll.domain.entity.NhanVien;
import com.maymac.payroll.domain.entity.PhieuSanLuong;

/**
 * State Pattern – vòng đời phiếu sản lượng KCS.
 * Mặc định mọi chuyển trạng thái đều bị từ chối; mỗi trạng thái chỉ mở đúng hành động hợp lệ.
 */
public interface IPhieuSanLuongState {

    default void chuyenGiaoKcs(PhieuSanLuong phieu) {
        khongHopLe(phieu, "chuyển giao KCS");
    }

    default void xacNhan(PhieuSanLuong phieu, NhanVien nguoiKiem, int dat, int suaLai, int hong) {
        khongHopLe(phieu, "xác nhận KCS");
    }

    default void traLaiSua(PhieuSanLuong phieu, NhanVien nguoiKiem, String ghiChu) {
        khongHopLe(phieu, "trả lại sửa");
    }

    default void nopLai(PhieuSanLuong phieu) {
        khongHopLe(phieu, "nộp lại");
    }

    private static void khongHopLe(PhieuSanLuong phieu, String hanhDong) {
        throw new IllegalStateException(
                "Không thể " + hanhDong + " khi phiếu #" + phieu.getMaPhieu()
                        + " đang ở trạng thái " + phieu.getTrangThai());
    }
}
