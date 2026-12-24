package com.maymac.payroll.domain.template;

import com.maymac.payroll.domain.entity.KyLuong;
import com.maymac.payroll.domain.entity.PhieuSanLuong;
import com.maymac.payroll.domain.enums.MaCauHinh;
import com.maymac.payroll.domain.strategy.ITaxStrategy;
import com.maymac.payroll.domain.strategy.IThuongNangSuatStrategy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Ảnh chụp dữ liệu của một kỳ lương: tham số chính sách + phiếu sản lượng đã xác nhận.
 * Nhờ đó tầng entity không phải truy vấn CSDL và có thể kiểm thử thuần Java.
 */
public class KyLuongContext {

    private final KyLuong kyLuong;
    private final Map<String, BigDecimal> thamSo;
    private final ITaxStrategy taxStrategy;
    private final IThuongNangSuatStrategy thuongNangSuatStrategy;
    private final List<PhieuSanLuong> phieuTrongKy;

    public KyLuongContext(KyLuong kyLuong,
                          Map<String, BigDecimal> thamSo,
                          ITaxStrategy taxStrategy,
                          IThuongNangSuatStrategy thuongNangSuatStrategy,
                          List<PhieuSanLuong> phieuTrongKy) {
        this.kyLuong = kyLuong;
        this.thamSo = thamSo;
        this.taxStrategy = taxStrategy;
        this.thuongNangSuatStrategy = thuongNangSuatStrategy;
        this.phieuTrongKy = phieuTrongKy;
    }

    public LocalDate ngayBatDau() {
        return kyLuong.getNgayBatDau();
    }

    public LocalDate ngayKetThuc() {
        return kyLuong.getNgayKetThuc();
    }

    public BigDecimal soNgayCongChuan() {
        return kyLuong.getSoNgayCongChuan();
    }

    public ITaxStrategy taxStrategy() {
        return taxStrategy;
    }

    public IThuongNangSuatStrategy thuongNangSuatStrategy() {
        return thuongNangSuatStrategy;
    }

    public BigDecimal thamSo(String maCauHinh) {
        return thamSo.getOrDefault(maCauHinh, BigDecimal.ZERO);
    }

    public BigDecimal tyLeBhxh() {
        return thamSo(MaCauHinh.TY_LE_BHXH);
    }

    public BigDecimal giamTruBanThan() {
        return thamSo(MaCauHinh.GIAM_TRU_BAN_THAN);
    }

    public BigDecimal giamTruNguoiPhuThuoc() {
        return thamSo(MaCauHinh.GIAM_TRU_NGUOI_PHU_THUOC);
    }

    public BigDecimal thuongChuyenCan() {
        return thamSo(MaCauHinh.THUONG_CHUYEN_CAN);
    }

    public BigDecimal phatDiTre() {
        return thamSo(MaCauHinh.PHAT_DI_TRE);
    }

    public int nguongDiTre() {
        return thamSo(MaCauHinh.NGUONG_DI_TRE).intValue();
    }

    public BigDecimal donGiaBoiThuongVatTu() {
        return thamSo(MaCauHinh.DON_GIA_BOI_THUONG_VAT_TU);
    }

    public BigDecimal tyLeThuongVuotDinhMuc() {
        return thamSo(MaCauHinh.TY_LE_THUONG_VUOT_DINH_MUC);
    }

    public BigDecimal tyLeThuongNangSuat() {
        return thamSo(MaCauHinh.TY_LE_THUONG_NANG_SUAT);
    }

    public BigDecimal luongDongBhxhToiThieu() {
        return thamSo(MaCauHinh.LUONG_DONG_BHXH_TOI_THIEU);
    }

    /** Bậc thâm niên theo số năm công tác, đọc từ 3 mốc cấu hình. */
    public BigDecimal mucThamNien(int soNam) {
        if (soNam >= thamSo(MaCauHinh.THAM_NIEN_MOC_3).intValue()) {
            return thamSo(MaCauHinh.THAM_NIEN_MUC_3);
        }
        if (soNam >= thamSo(MaCauHinh.THAM_NIEN_MOC_2).intValue()) {
            return thamSo(MaCauHinh.THAM_NIEN_MUC_2);
        }
        if (soNam >= thamSo(MaCauHinh.THAM_NIEN_MOC_1).intValue()) {
            return thamSo(MaCauHinh.THAM_NIEN_MUC_1);
        }
        return BigDecimal.ZERO;
    }

    public List<PhieuSanLuong> phieuCuaDonVi(String maDonVi) {
        return phieuTrongKy.stream()
                .filter(p -> p.getDonVi() != null && maDonVi.equals(p.getDonVi().getMaDonVi()))
                .toList();
    }
}
