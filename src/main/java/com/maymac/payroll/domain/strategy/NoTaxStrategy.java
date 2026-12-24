package com.maymac.payroll.domain.strategy;

import java.math.BigDecimal;

/** Không khấu trừ thuế (lao động chưa đến mức phải nộp). */
public class NoTaxStrategy implements ITaxStrategy {

    @Override
    public BigDecimal tinhThue(BigDecimal tongThuNhap,
                               BigDecimal thuNhapMienThue,
                               BigDecimal baoHiemBatBuoc,
                               int soNguoiPhuThuoc,
                               BigDecimal giamTruBanThan,
                               BigDecimal giamTruNguoiPhuThuoc) {
        return BigDecimal.ZERO;
    }
}
