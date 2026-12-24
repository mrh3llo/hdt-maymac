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

import java.math.BigDecimal;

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
     * T4 – Thưởng năng suất chuyền.
     * shortcut: tính theo % lương thời gian của tháng, chưa nhân tỷ lệ hoàn thành định mức
     * của chuyền (cần dữ liệu thành phẩm cuối chuyền); nâng cấp khi dashboard có số liệu đó.
     */
    @Override
    public BigDecimal tinhT4(KyLuongContext ctx) {
        return donGiaNgayCong.multiply(tongNgayCong(ctx)).multiply(ctx.tyLeThuongNangSuat());
    }

    /** T9 – Phụ cấp độc hại (tổ Cắt/Ủi) + chuyên cần. */
    @Override
    public BigDecimal tinhT9(KyLuongContext ctx) {
        BigDecimal docHai = phuCapDocHai == null ? BigDecimal.ZERO : phuCapDocHai;
        return docHai.add(duDieuKienChuyenCan(ctx) ? ctx.thuongChuyenCan() : BigDecimal.ZERO);
    }

    @Override
    protected BigDecimal luongDongBhxh(KyLuongContext ctx) {
        return ctx.luongDongBhxhToiThieu();
    }
}
