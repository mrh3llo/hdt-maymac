package com.maymac.payroll.domain.enums;

/**
 * Mã phụ cấp chuẩn hóa, dùng để tra cứu trong bảng danh_muc_phu_cap.
 * Không dùng enum Java vì danh mục phụ cấp là dữ liệu động (thêm loại mới không cần sửa code).
 */
public final class MaPhuCap {

    public static final String THAM_NIEN = "PC_THAM_NIEN";
    public static final String DI_LAI = "TC_DI_LAI";
    public static final String AN_UONG = "TC_AN_UONG";

    private MaPhuCap() {
    }
}
