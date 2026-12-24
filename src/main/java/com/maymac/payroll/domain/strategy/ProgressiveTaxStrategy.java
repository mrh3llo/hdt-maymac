package com.maymac.payroll.domain.strategy;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Biểu thuế lũy tiến 7 bậc (Luật Thuế TNCN hiện hành). */
@Component
public class ProgressiveTaxStrategy implements ITaxStrategy {

    private static final BigDecimal[] MOC = {
            trieu(5), trieu(10), trieu(18), trieu(32), trieu(52), trieu(80)
    };
    private static final BigDecimal[] THUE_SUAT = {
            phanTram(5), phanTram(10), phanTram(15), phanTram(20),
            phanTram(25), phanTram(30), phanTram(35)
    };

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

        if (thuNhapTinhThue.signum() <= 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal thue = BigDecimal.ZERO;
        BigDecimal conLai = thuNhapTinhThue;
        BigDecimal mocTruoc = BigDecimal.ZERO;

        for (int i = 0; i < MOC.length && conLai.signum() > 0; i++) {
            BigDecimal doan = MOC[i].subtract(mocTruoc).min(conLai);
            thue = thue.add(doan.multiply(THUE_SUAT[i]));
            conLai = conLai.subtract(doan);
            mocTruoc = MOC[i];
        }
        if (conLai.signum() > 0) {
            thue = thue.add(conLai.multiply(THUE_SUAT[THUE_SUAT.length - 1]));
        }
        return thue.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal trieu(long giaTri) {
        return BigDecimal.valueOf(giaTri).multiply(BigDecimal.valueOf(1_000_000));
    }

    private static BigDecimal phanTram(long giaTri) {
        return BigDecimal.valueOf(giaTri).divide(BigDecimal.valueOf(100));
    }
}
