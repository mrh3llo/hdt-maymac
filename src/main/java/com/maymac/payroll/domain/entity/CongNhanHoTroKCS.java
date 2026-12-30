package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.VaiTroHoTro;
import com.maymac.payroll.domain.template.KyLuongContext;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import com.maymac.payroll.domain.template.T4Parameters;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "cong_nhan_ho_tro_kcs")
@PrimaryKeyJoinColumn(name = "ma_nv")
@Getter
@Setter
@NoArgsConstructor
public class CongNhanHoTroKCS extends NhanVien {

    @Enumerated(EnumType.STRING)
    private VaiTroHoTro vaiTroHoTro;

    private BigDecimal donGiaNgayCong;

    private BigDecimal phuCapDocHai;

    @Override
    protected BigDecimal luongNgay(KyLuongContext ctx) {
        return donGiaNgayCong;
    }

    /**
     * T4 toàn nhà máy: nếu Q >= D thì M × min(1, C / C_standard), ngược lại 0.
     * Q = sản lượng đạt tại công đoạn cuối; C = ngày công thực tế hợp lệ;
     * C_standard = ngày công chuẩn của kỳ. Tiền được làm tròn ở BangLuongTemplate.
     */
    @Override
    public BigDecimal tinhT4(KyLuongContext ctx) {
        T4Parameters t4 = ctx.t4Parameters();
        BigDecimal chuan = ctx.soNgayCongChuan();
        if (chuan == null || chuan.signum() <= 0) {
            throw new IllegalStateException("Ngày công chuẩn kỳ phải lớn hơn 0 để tính T4.");
        }
        BigDecimal sanLuong = ctx.tongSanLuongCuoiKy();
        if (sanLuong.compareTo(t4.mucTieuSanLuong()) < 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal tyLe = soNgayDiLam(ctx).divide(chuan, 10, RoundingMode.HALF_UP);
        if (tyLe.compareTo(BigDecimal.ONE) > 0) {
            tyLe = BigDecimal.ONE;
        }
        return t4.mucThuong().multiply(tyLe);
    }

    /** T9 – Phụ cấp độc hại (tổ Cắt/Ủi) + chuyên cần. */
    @Override
    public BigDecimal tinhT9(KyLuongContext ctx) {
        BigDecimal docHai = (vaiTroHoTro == VaiTroHoTro.TO_CAT || vaiTroHoTro == VaiTroHoTro.TO_UI) && phuCapDocHai != null ? phuCapDocHai : BigDecimal.ZERO;
        return docHai.add(duDieuKienChuyenCan(ctx) ? ctx.thuongChuyenCan() : BigDecimal.ZERO);
    }

    @Override
    protected BigDecimal luongDongBhxh(KyLuongContext ctx) {
        return ctx.luongDongBhxhToiThieu();
    }
}
