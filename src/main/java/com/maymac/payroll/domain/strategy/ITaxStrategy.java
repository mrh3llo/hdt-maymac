package com.maymac.payroll.domain.strategy;

import java.math.BigDecimal;

/** Strategy Pattern – cách tính thuế TNCN cho K4. */
public interface ITaxStrategy {

    /**
     * @param tongThuNhap        tổng 9 khoản thu nhập T1..T9
     * @param thuNhapMienThue    phần thu nhập miễn thuế (trợ cấp ăn ca)
     * @param baoHiemBatBuoc     K1 đã khấu trừ
     * @param soNguoiPhuThuoc    số người phụ thuộc đăng ký giảm trừ
     * @param giamTruBanThan     giảm trừ gia cảnh bản thân
     * @param giamTruNguoiPhuThuoc giảm trừ mỗi người phụ thuộc
     */
    BigDecimal tinhThue(BigDecimal tongThuNhap,
                        BigDecimal thuNhapMienThue,
                        BigDecimal baoHiemBatBuoc,
                        int soNguoiPhuThuoc,
                        BigDecimal giamTruBanThan,
                        BigDecimal giamTruNguoiPhuThuoc);
}
