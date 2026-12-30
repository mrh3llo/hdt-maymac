package com.maymac.payroll.domain.template;

import java.math.BigDecimal;

/**
 * Tham số T4 (Hỗ trợ/KCS) đã được xác thực từ cấu hình phía server.
 * M = thưởng tối đa cho một nhân viên đủ công chuẩn; D = mục tiêu sản lượng kỳ.
 */
public record T4Parameters(String version, BigDecimal mucThuong, BigDecimal mucTieuSanLuong, String donVi) {

    public T4Parameters {
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("Thiếu phiên bản cấu hình T4.");
        }
        if (mucThuong == null || mucThuong.signum() < 0) {
            throw new IllegalArgumentException("Mức thưởng T4 (M) phải lớn hơn hoặc bằng 0.");
        }
        if (mucTieuSanLuong == null || mucTieuSanLuong.signum() <= 0) {
            throw new IllegalArgumentException("Mục tiêu sản lượng T4 (D) phải lớn hơn 0.");
        }
        if (donVi == null || donVi.isBlank()) {
            throw new IllegalArgumentException("Thiếu đơn vị sản lượng của cấu hình T4.");
        }
    }
}
