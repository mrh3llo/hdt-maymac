package com.maymac.payroll.service;

import com.maymac.payroll.domain.entity.NhanVien;
import com.maymac.payroll.domain.entity.PhieuSanLuong;
import com.maymac.payroll.domain.observer.SanLuongVuotNguongEvent;
import com.maymac.payroll.repository.NhanVienRepository;
import com.maymac.payroll.repository.PhieuSanLuongRepository;
import com.maymac.payroll.repository.ToTruongChuyenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Điều phối vòng đời phiếu sản lượng (State Pattern) và phát cảnh báo vượt ngưỡng lỗi. */
@Service
@RequiredArgsConstructor
public class SanLuongService {

    private static final double NGUONG_LOI_MAC_DINH = 2.0;

    private final PhieuSanLuongRepository phieuSanLuongRepository;
    private final NhanVienRepository nhanVienRepository;
    private final ToTruongChuyenRepository toTruongChuyenRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public PhieuSanLuong chuyenGiaoKcs(Integer maPhieu) {
        PhieuSanLuong phieu = layPhieu(maPhieu);
        phieu.chuyenGiaoKcs();
        return phieu;
    }

    @Transactional
    public PhieuSanLuong xacNhanKcs(Integer maPhieu, String maKcs, int dat, int suaLai, int hong) {
        PhieuSanLuong phieu = layPhieu(maPhieu);
        phieu.xacNhanKcs(layNhanVien(maKcs), dat, suaLai, hong);

        double tyLeLoi = phieu.tyLeLoi().doubleValue();
        double nguong = toTruongChuyenRepository.timTheoChuyen(phieu.getDonVi().getMaDonVi())
                .map(t -> t.getNguongLoiChoPhep().doubleValue())
                .orElse(NGUONG_LOI_MAC_DINH);
        if (tyLeLoi > nguong) {
            eventPublisher.publishEvent(new SanLuongVuotNguongEvent(phieu, tyLeLoi, nguong));
        }
        return phieu;
    }

    @Transactional
    public PhieuSanLuong traLaiSua(Integer maPhieu, String maKcs, String ghiChu) {
        PhieuSanLuong phieu = layPhieu(maPhieu);
        phieu.traLaiSua(layNhanVien(maKcs), ghiChu);
        return phieu;
    }

    @Transactional
    public PhieuSanLuong nopLai(Integer maPhieu) {
        PhieuSanLuong phieu = layPhieu(maPhieu);
        phieu.nopLai();
        return phieu;
    }

    private PhieuSanLuong layPhieu(Integer maPhieu) {
        return phieuSanLuongRepository.findById(maPhieu)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu sản lượng #" + maPhieu));
    }

    private NhanVien layNhanVien(String maNv) {
        return nhanVienRepository.findById(maNv)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy nhân viên " + maNv));
    }
}
