package com.maymac.payroll.domain.strategy;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Thuế khoán 10% trên thu nhập tính thuế (dùng cho hợp đồng thời vụ nếu cần). */
public class FlatTenPercentTaxStrategy implements ITaxStrategy {

    private static final BigDecimal THUE_SUAT = BigDecimal.valueOf(0.10);

    @Override
    public BigDecimal tinhThue(BigDecimal tongThuNhap,
                               BigDecimal thuNhapMienThue,
                               BigDecimal baoHiemBatBuoc,
                               int soNguoiPhuThuoc,
                               BigDecimal giamTruBanThan,
                               BigDecimal giamTruNguoiPhuThuoc) {
        BigDecimal thuNhapTinhThue = tongThuNhap
                .subtract(thuNhapMienThue)
                .subtract(baoHiemBatBuoc)
                .subtract(giamTruBanThan)
                .subtract(giamTruNguoiPhuThuoc.multiply(BigDecimal.valueOf(soNguoiPhuThuoc)));
        return thuNhapTinhThue.signum() <= 0
                ? BigDecimal.ZERO
                : thuNhapTinhThue.multiply(THUE_SUAT).setScale(2, RoundingMode.HALF_UP);
    }
}
