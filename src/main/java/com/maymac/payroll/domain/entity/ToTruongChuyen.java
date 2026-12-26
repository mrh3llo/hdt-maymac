package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.template.KyLuongContext;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Entity
@Table(name = "to_truong_chuyen")
@PrimaryKeyJoinColumn(name = "ma_nv")
@Getter
@Setter
@NoArgsConstructor
public class ToTruongChuyen extends NhanVien {

    private BigDecimal luongCoBan;

    private BigDecimal tyLeHoaHongChuyen;

    private BigDecimal nguongLoiChoPhep;

    @Override
    protected BigDecimal luongNgay(KyLuongContext ctx) {
        return luongCoBan.divide(ctx.soNgayCongChuan(), 4, RoundingMode.HALF_UP);
    }

    /** Tổ trưởng hưởng lương thời gian, không có OT theo đặc tả. */
    @Override
    public BigDecimal tinhT3(KyLuongContext ctx) {
        return BigDecimal.ZERO;
    }

    /** T4 – Hoa hồng trên tổng giá trị gia công đạt của chuyền. */
    @Override
    public BigDecimal tinhT4(KyLuongContext ctx) {
        return ctx.phieuCuaDonVi(getDonVi().getMaDonVi()).stream()
                .map(p -> BigDecimal.valueOf(p.getSoLuongDat()).multiply(p.getCongDoanMay().getDonGiaCongDoan()))
                .reduce(BigDecimal.ZERO, BigDecimal::add).multiply(tyLeHoaHongChuyen);
    }

    /** T9 – Chuyên cần cho lao động sản xuất. */
    @Override
    public BigDecimal tinhT9(KyLuongContext ctx) {
        return duDieuKienChuyenCan(ctx) ? ctx.thuongChuyenCan() : BigDecimal.ZERO;
    }

    /** K2 – Trách nhiệm quản lý khi tỷ lệ lỗi chuyền vượt ngưỡng cho phép. */
    @Override
    public BigDecimal tinhK2(KyLuongContext ctx) {
        List<PhieuSanLuong> ds = ctx.phieuCuaDonVi(getDonVi().getMaDonVi());
        if (ds.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal nguong = nguongLoiChoPhep == null ? BigDecimal.valueOf(2) : nguongLoiChoPhep;
        BigDecimal tyLe = tyLeLoi(ds);
        if (tyLe.compareTo(nguong) <= 0) {
            return BigDecimal.ZERO;
        }
        int nhap = ds.stream().mapToInt(p -> p.getSoLuongNhap() == null ? 0 : p.getSoLuongNhap()).sum();
        BigDecimal loiVuot = tyLe.subtract(nguong)
                .multiply(BigDecimal.valueOf(nhap))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.CEILING);
        return loiVuot.multiply(ctx.donGiaBoiThuongVatTu());
    }

    @Override
    protected BigDecimal luongDongBhxh(KyLuongContext ctx) {
        return luongCoBan;
    }
}
