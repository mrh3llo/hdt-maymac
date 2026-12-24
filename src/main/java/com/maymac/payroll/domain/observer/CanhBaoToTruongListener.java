package com.maymac.payroll.domain.observer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Người nghe sự kiện vượt ngưỡng lỗi.
 * Giai đoạn 3 chỉ ghi cảnh báo; khi có bảng thông báo, thay log bằng bản ghi gửi tổ trưởng.
 */
@Component
@Slf4j
public class CanhBaoToTruongListener {

    @EventListener
    public void xuLy(SanLuongVuotNguongEvent event) {
        log.warn("[CẢNH BÁO KCS] Phiếu #{} của {} tại {} vượt ngưỡng lỗi: {}% > {}%",
                event.phieu().getMaPhieu(),
                event.phieu().getNhanVien().getHoTen(),
                event.phieu().getDonVi().getMaDonVi(),
                event.tyLeLoi(),
                event.nguong());
    }
}
