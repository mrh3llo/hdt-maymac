package com.maymac.payroll.domain.template;

import com.maymac.payroll.domain.entity.ChiTietPhieuLuong;

import java.math.BigDecimal;
import java.util.List;

/** Kết quả tính lương của một nhân viên: 13 dòng chi tiết + 4 con số tổng hợp. */
public record KetQuaTinhLuong(
        List<ChiTietPhieuLuong> chiTiets,
        BigDecimal tongThuNhap,
        BigDecimal tongPhuCapThuong,
        BigDecimal tongKhauTru,
        BigDecimal luongThucLanh) {
}
