package com.maymac.payroll.domain.strategy;

import java.math.BigDecimal;

/** Strategy Pattern – thưởng vượt định mức ngày cho công nhân may khoán (T5). */
public interface IThuongNangSuatStrategy {

    BigDecimal tinhThuong(BigDecimal soLuongVuot, BigDecimal donGiaCongDoan, int bacTayNghe);
}
