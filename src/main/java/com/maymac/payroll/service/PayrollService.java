package com.maymac.payroll.service;

import com.maymac.payroll.domain.entity.CauHinhChinhSach;
import com.maymac.payroll.domain.entity.KyLuong;
import com.maymac.payroll.domain.entity.NhanVien;
import com.maymac.payroll.domain.entity.PhieuLuong;
import com.maymac.payroll.domain.entity.PhieuSanLuong;
import com.maymac.payroll.domain.enums.TrangThaiKyLuong;
import com.maymac.payroll.domain.enums.TrangThaiNhanVien;
import com.maymac.payroll.domain.enums.TrangThaiPhieuLuong;
import com.maymac.payroll.domain.enums.TrangThaiPhieuSanLuong;
import com.maymac.payroll.domain.strategy.ProgressiveTaxStrategy;
import com.maymac.payroll.domain.strategy.VuotDinhMucThuongStrategy;
import com.maymac.payroll.domain.template.BangLuongTemplate;
import com.maymac.payroll.domain.template.KetQuaTinhLuong;
import com.maymac.payroll.domain.template.KyLuongContext;
import com.maymac.payroll.repository.CauHinhChinhSachRepository;
import com.maymac.payroll.repository.KyLuongRepository;
import com.maymac.payroll.repository.NhanVienRepository;
import com.maymac.payroll.repository.PhieuLuongRepository;
import com.maymac.payroll.repository.PhieuSanLuongRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Chạy tính lương đa hình cho toàn bộ nhân sự trong một kỳ. */
@Service
@RequiredArgsConstructor
public class PayrollService {

    private final KyLuongRepository kyLuongRepository;
    private final NhanVienRepository nhanVienRepository;
    private final CauHinhChinhSachRepository cauHinhChinhSachRepository;
    private final PhieuSanLuongRepository phieuSanLuongRepository;
    private final PhieuLuongRepository phieuLuongRepository;
    private final BangLuongTemplate bangLuongTemplate;
    private final ProgressiveTaxStrategy taxStrategy;
    private final VuotDinhMucThuongStrategy thuongNangSuatStrategy;

    @Transactional
    public List<PhieuLuong> tinhLuong(String maKyLuong) {
        KyLuong kyLuong = kyLuongRepository.findById(maKyLuong)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy kỳ lương " + maKyLuong));
        if (kyLuong.getTrangThai() == TrangThaiKyLuong.DA_KHOA) {
            throw new IllegalStateException("Kỳ lương " + maKyLuong + " đã khóa, không thể tính lại");
        }

        List<PhieuLuong> phieuCu = phieuLuongRepository.findByKyLuong(kyLuong);
        if (phieuCu.stream().anyMatch(p -> p.getTrangThai() == TrangThaiPhieuLuong.DA_CHOT)) {
            throw new IllegalStateException("Kỳ lương " + maKyLuong + " đã có phiếu chốt, không thể tính lại");
        }
        phieuLuongRepository.deleteAll(phieuCu);
        // Flush để DELETE chạy trước INSERT, tránh vi phạm unique (ma_ky_luong, ma_nv) khi tính lại.
        phieuLuongRepository.flush();

        Map<String, BigDecimal> thamSo = cauHinhChinhSachRepository.findAll().stream()
                .filter(c -> !c.getNgayApDung().isAfter(kyLuong.getNgayKetThuc()))
                .collect(Collectors.toMap(CauHinhChinhSach::getMaCauHinh, CauHinhChinhSach::getGiaTriThamSo));

        List<PhieuSanLuong> phieuSanLuong = phieuSanLuongRepository
                .findByNgayLamViecBetweenAndTrangThai(
                        kyLuong.getNgayBatDau(), kyLuong.getNgayKetThuc(),
                        TrangThaiPhieuSanLuong.DA_XAC_NHAN);

        KyLuongContext ctx = new KyLuongContext(
                kyLuong, thamSo, taxStrategy, thuongNangSuatStrategy, phieuSanLuong);

        List<PhieuLuong> ketQua = new ArrayList<>();
        for (NhanVien nhanVien : nhanVienRepository.findAll()) {
            if (nhanVien.getTrangThai() == TrangThaiNhanVien.DA_NGHI_VIEC || nhanVien.getNgayVaoLam().isAfter(kyLuong.getNgayKetThuc())) {
                continue;
            }
            ketQua.add(taoPhieuLuong(maKyLuong, kyLuong, nhanVien, ctx));
        }
        return phieuLuongRepository.saveAll(ketQua);
    }

    private PhieuLuong taoPhieuLuong(String maKyLuong, KyLuong kyLuong,
                                     NhanVien nhanVien, KyLuongContext ctx) {
        KetQuaTinhLuong kq = bangLuongTemplate.tinh(nhanVien, ctx);

        PhieuLuong phieu = new PhieuLuong();
        phieu.setMaPhieuLuong(maKyLuong + "_" + nhanVien.getMaNv());
        phieu.setKyLuong(kyLuong);
        phieu.setNhanVien(nhanVien);
        phieu.setLoaiNvTaiThoiDiem(nhanVien.getLoaiNhanVien());
        phieu.setTongThuNhap(kq.tongThuNhap());
        phieu.setTongPhuCapThuong(kq.tongPhuCapThuong());
        phieu.setTongKhauTru(kq.tongKhauTru());
        phieu.setLuongThucLanh(kq.luongThucLanh());
        phieu.setTrangThai(TrangThaiPhieuLuong.BAN_NHAP);
        phieu.setNgayTao(LocalDateTime.now());
        kq.chiTiets().forEach(phieu::themChiTiet);
        return phieu;
    }
}
