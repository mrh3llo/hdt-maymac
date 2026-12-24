package com.maymac.payroll.domain.observer;

import com.maymac.payroll.domain.entity.PhieuSanLuong;

/** Observer Pattern – sự kiện phiếu sản lượng có tỷ lệ lỗi KCS vượt ngưỡng của tổ trưởng. */
public record SanLuongVuotNguongEvent(PhieuSanLuong phieu, double tyLeLoi, double nguong) {
}
