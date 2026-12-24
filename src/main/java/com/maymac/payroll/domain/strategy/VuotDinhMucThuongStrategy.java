package com.maymac.payroll.domain.strategy;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Thưởng phần vượt định mức theo giá trị gia công, nhân hệ số tay nghề = bậc / 10.
 * Bậc 5 → hưởng 50% giá trị phần vượt.
 */
@Component
public class VuotDinhMucThuongStrategy implements IThuongNangSuatStrategy {

    @Override
    public BigDecimal tinhThuong(BigDecimal soLuongVuot, BigDecimal donGiaCongDoan, int bacTayNghe) {
        if (soLuongVuot.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal heSoTayNghe = BigDecimal.valueOf(bacTayNghe).divide(BigDecimal.TEN);
        return soLuongVuot.multiply(donGiaCongDoan).multiply(heSoTayNghe)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
