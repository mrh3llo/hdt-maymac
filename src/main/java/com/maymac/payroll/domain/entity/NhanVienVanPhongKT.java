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

@Entity
@Table(name = "nv_van_phong_ky_thuat")
@PrimaryKeyJoinColumn(name = "ma_nv")
@Getter
@Setter
@NoArgsConstructor
public class NhanVienVanPhongKT extends NhanVien {

    private BigDecimal luongCoBan;

    private BigDecimal heSoLuong;

    private Integer soNguoiPhuThuoc;

    private String chucDanh;

    @Override
    protected BigDecimal luongNgay(KyLuongContext ctx) {
        return luongCoBan.multiply(heSoLuong).divide(ctx.soNgayCongChuan(), 4, RoundingMode.HALF_UP);
    }

    /** Khối văn phòng không hưởng chuyên cần / phụ cấp đặc thù. */
    @Override
    public BigDecimal tinhT9(KyLuongContext ctx) {
        return BigDecimal.ZERO;
    }

    @Override
    public int soNguoiPhuThuoc() {
        return soNguoiPhuThuoc == null ? 0 : soNguoiPhuThuoc;
    }

    @Override
    protected BigDecimal luongDongBhxh(KyLuongContext ctx) {
        return luongCoBan.multiply(heSoLuong);
    }
}
