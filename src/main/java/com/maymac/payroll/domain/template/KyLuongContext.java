package com.maymac.payroll.domain.template;

import com.maymac.payroll.domain.entity.KyLuong;
import com.maymac.payroll.domain.entity.CongDoanMay;
import com.maymac.payroll.domain.entity.PhieuSanLuong;
import com.maymac.payroll.domain.enums.MaCauHinh;
import com.maymac.payroll.domain.enums.TrangThaiPhieuSanLuong;
import com.maymac.payroll.domain.strategy.ITaxStrategy;
import com.maymac.payroll.domain.strategy.IThuongNangSuatStrategy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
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
    private final T4Parameters t4;
    private final List<CongDoanMay> operations;

    public KyLuongContext(KyLuong kyLuong,
                          Map<String, BigDecimal> thamSo,
                          ITaxStrategy taxStrategy,
                          IThuongNangSuatStrategy thuongNangSuatStrategy,
                          List<PhieuSanLuong> phieuTrongKy) {
        this(kyLuong, thamSo, taxStrategy, thuongNangSuatStrategy, phieuTrongKy, null);
    }

    public KyLuongContext(KyLuong kyLuong,
                          Map<String, BigDecimal> thamSo,
                          ITaxStrategy taxStrategy,
                          IThuongNangSuatStrategy thuongNangSuatStrategy,
                          List<PhieuSanLuong> phieuTrongKy,
                          T4Parameters t4) {
        this(kyLuong, thamSo, taxStrategy, thuongNangSuatStrategy, phieuTrongKy, t4, List.of());
    }

    public KyLuongContext(KyLuong kyLuong, Map<String, BigDecimal> thamSo,
                          ITaxStrategy taxStrategy, IThuongNangSuatStrategy thuongNangSuatStrategy,
                          List<PhieuSanLuong> phieuTrongKy, T4Parameters t4, List<CongDoanMay> operations) {
        this.kyLuong = kyLuong;
        this.thamSo = thamSo;
        this.taxStrategy = taxStrategy;
        this.thuongNangSuatStrategy = thuongNangSuatStrategy;
        this.phieuTrongKy = phieuTrongKy;
        this.t4 = t4;
        this.operations = operations;
    }

    public String maKyLuong() {
        return kyLuong == null ? null : kyLuong.getMaKyLuong();
    }

    public LocalDate ngayBatDau() {
        return kyLuong.getNgayBatDau();
    }

    public T4Parameters t4Parameters() {
        if (t4 == null) {
            throw new IllegalStateException("Thiếu cấu hình T4 cho kỳ lương " + maKyLuong() + ".");
        }
        return t4;
    }

    /**
     * Q = tổng số lượng đạt của phiếu DA_XAC_NHAN trong kỳ tại công đoạn cuối cùng
     * (thứ tự công đoạn lớn nhất theo từng mã hàng). Không cộng công đoạn trước;
     * mỗi phiếu chỉ được cộng một lần theo số lượng đạt đã kiểm lại.
     */
    public BigDecimal tongSanLuongCuoiKy() {
        List<PhieuSanLuong> confirmed = phieuTrongKy.stream()
                .filter(p -> p.getTrangThai() == TrangThaiPhieuSanLuong.DA_XAC_NHAN)
                .filter(p -> p.getNgayLamViec() != null
                        && !p.getNgayLamViec().isBefore(ngayBatDau())
                        && !p.getNgayLamViec().isAfter(ngayKetThuc()))
                .toList();
        Map<String, Integer> buocCuoi = new HashMap<>();
        Map<String, String> positions = new HashMap<>();
        for (CongDoanMay operation : operations) {
            if (operation.getMaHang() == null || operation.getMaHang().getMaHang() == null
                    || operation.getThuTuCongDoan() == null || operation.getThuTuCongDoan() <= 0
                    || operation.getMaCongDoan() == null)
                throw new IllegalStateException("Định nghĩa công đoạn thiếu mã hàng, mã hoặc thứ tự hợp lệ để tính T4.");
            String product = operation.getMaHang().getMaHang();
            String position = product + "/" + operation.getThuTuCongDoan();
            if (positions.putIfAbsent(position, operation.getMaCongDoan()) != null)
                throw new IllegalStateException("Thứ tự công đoạn không duy nhất cho mã hàng " + product + ". Hãy kiểm tra trước khi tính T4.");
            buocCuoi.merge(product, operation.getThuTuCongDoan(), Math::max);
        }
        long tong = 0;
        for (PhieuSanLuong p : confirmed) {
            var congDoan = p.getCongDoanMay();
            if (congDoan == null || congDoan.getMaHang() == null || congDoan.getThuTuCongDoan() == null)
                throw new IllegalStateException("Phiếu sản lượng thiếu công đoạn hợp lệ để tính T4.");
            String maHang = congDoan.getMaHang().getMaHang();
            if (!buocCuoi.containsKey(maHang)
                    || !congDoan.getMaCongDoan().equals(positions.get(maHang + "/" + congDoan.getThuTuCongDoan())))
                throw new IllegalStateException("Thiếu định nghĩa công đoạn cho mã hàng " + maHang + " để tính T4.");
            if (congDoan.getThuTuCongDoan().equals(buocCuoi.get(maHang))) {
                tong += p.getSoLuongDat() == null ? 0 : p.getSoLuongDat();
            }
        }
        return BigDecimal.valueOf(tong);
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
