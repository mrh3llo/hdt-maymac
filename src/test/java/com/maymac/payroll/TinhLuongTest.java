package com.maymac.payroll;

import com.maymac.payroll.domain.entity.CaLamViec;
import com.maymac.payroll.domain.entity.ChamCong;
import com.maymac.payroll.domain.entity.CongDoanMay;
import com.maymac.payroll.domain.entity.CongNhanMayKhoan;
import com.maymac.payroll.domain.entity.KyLuong;
import com.maymac.payroll.domain.entity.NhanVienVanPhongKT;
import com.maymac.payroll.domain.entity.PhieuSanLuong;
import com.maymac.payroll.domain.enums.MaCauHinh;
import com.maymac.payroll.domain.enums.TrangThaiCong;
import com.maymac.payroll.domain.enums.TrangThaiPhieuSanLuong;
import com.maymac.payroll.domain.strategy.NoTaxStrategy;
import com.maymac.payroll.domain.strategy.ProgressiveTaxStrategy;
import com.maymac.payroll.domain.strategy.VuotDinhMucThuongStrategy;
import com.maymac.payroll.domain.template.BangLuongTemplate;
import com.maymac.payroll.domain.template.KetQuaTinhLuong;
import com.maymac.payroll.domain.template.KyLuongContext;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TinhLuongTest {

    @Test
    void phieuLuongCoDu13MaVaTongD11() {
        NhanVienVanPhongKT nv = new NhanVienVanPhongKT();
        nv.setLuongCoBan(new BigDecimal("10000000"));
        nv.setHeSoLuong(BigDecimal.ONE);
        nv.setSoNguoiPhuThuoc(0);
        nv.setNgayVaoLam(LocalDate.of(2020, 1, 1));
        KyLuong ky = new KyLuong();
        ky.setNgayBatDau(TU);
        ky.setNgayKetThuc(DEN);
        ky.setSoNgayCongChuan(new BigDecimal("26"));
        KyLuongContext ctx = new KyLuongContext(ky, new HashMap<>(), new NoTaxStrategy(),
                new VuotDinhMucThuongStrategy(), List.of());
        KetQuaTinhLuong kq = new BangLuongTemplate().tinh(nv, ctx);
        assertEquals(List.of("T1","T2","T3","T4","T5","T6","T7","T8","T9","K1","K2","K3","K4"),
                kq.chiTiets().stream().map(c -> c.getMaKhoanMuc()).toList());
        for (var c : kq.chiTiets()) {
            assertEquals(c.getMaKhoanMuc().startsWith("T") ? "THU_NHAP" : "KHAU_TRU", c.getNhomKhoanMuc().name());
        }
        assertEquals(kq.tongThuNhap().add(kq.tongPhuCapThuong()).subtract(kq.tongKhauTru())
                .max(BigDecimal.ZERO), kq.luongThucLanh());
    }

    private static final LocalDate TU = LocalDate.of(2026, 11, 1);
    private static final LocalDate DEN = LocalDate.of(2026, 11, 30);

    @Test
    void thueLuyTien_20TrieuChiUuDai_ra2350000() {
        BigDecimal thue = new ProgressiveTaxStrategy().tinhThue(
                new BigDecimal("31000000"), BigDecimal.ZERO, BigDecimal.ZERO, 0,
                new BigDecimal("11000000"), new BigDecimal("4400000"));

        assertEquals(0, new BigDecimal("2350000").compareTo(thue), "Thuế 20 triệu phải là 2.350.000");
    }

    @Test
    void mayKhoan_tinhSanLuongVaThuongVuotDinhMuc() {
        CongNhanMayKhoan nv = new CongNhanMayKhoan();
        nv.setBacTayNghe(5);

        CongDoanMay cd = new CongDoanMay();
        cd.setMaCongDoan("CD1");
        cd.setDonGiaCongDoan(new BigDecimal("1600"));
        cd.setDinhMucNgay(200);
        cd.setHeSoKho(BigDecimal.ONE);

        PhieuSanLuong phieu = new PhieuSanLuong();
        phieu.setCongDoanMay(cd);
        phieu.setNgayLamViec(LocalDate.of(2026, 11, 10));
        phieu.setSoLuongNhap(310);
        phieu.setSoLuongDat(300);
        phieu.setSoLuongSuaLai(5);
        phieu.setSoLuongHong(5);
        phieu.setTrangThai(TrangThaiPhieuSanLuong.DA_XAC_NHAN);
        nv.getPhieuSanLuongs().add(phieu);

        KyLuongContext ctx = ctx(kyLuong(), List.of(phieu), new NoTaxStrategy());

        assertEquals(0, new BigDecimal("480000").compareTo(nv.tinhT2(ctx)));
        assertEquals(0, new BigDecimal("80000").compareTo(nv.tinhT5(ctx)));
        assertEquals(0, new BigDecimal("25000").compareTo(nv.tinhK2(ctx)));
    }

    @Test
    void vanPhong_du13DongVaTruBaoHiem() {
        NhanVienVanPhongKT nv = new NhanVienVanPhongKT();
        nv.setLuongCoBan(new BigDecimal("10000000"));
        nv.setHeSoLuong(new BigDecimal("1.20"));
        nv.setSoNguoiPhuThuoc(1);

        CaLamViec ca = new CaLamViec();
        ca.setMaCa("CA1");
        ca.setGioBatDau(LocalTime.of(7, 30));
        ca.setGioKetThuc(LocalTime.of(16, 30));
        for (int i = 0; i < 25; i++) {
            ChamCong cc = new ChamCong();
            cc.setCaLamViec(ca);
            cc.setNgayChamCong(LocalDate.of(2026, 11, 2 + i));
            cc.setSoCongGhiNhan(BigDecimal.ONE);
            cc.setSoGioOt(BigDecimal.ZERO);
            cc.setHeSoOt(new BigDecimal("1.5"));
            cc.setTrangThaiCong(TrangThaiCong.DU_CONG);
            nv.getChamCongs().add(cc);
        }

        KetQuaTinhLuong kq = new BangLuongTemplate().tinh(nv, ctx(kyLuong(), List.of(), new ProgressiveTaxStrategy()));

        assertEquals(13, kq.chiTiets().size());
        assertEquals(0, new BigDecimal("12000000").compareTo(kq.tongThuNhap()));
        assertEquals(0, new BigDecimal("1260000").compareTo(kq.tongKhauTru()));
        assertEquals(0, new BigDecimal("10740000").compareTo(kq.luongThucLanh()));
    }

    @Test
    void xacNhanKcs_saiTongSoLuong_biTuChoi() {
        PhieuSanLuong phieu = new PhieuSanLuong();
        phieu.setMaPhieu(1);
        phieu.setSoLuongNhap(100);
        phieu.setTrangThai(TrangThaiPhieuSanLuong.CHO_KCS);

        assertThrows(IllegalArgumentException.class,
                () -> phieu.xacNhanKcs(null, 80, 10, 5));
    }

    private static KyLuong kyLuong() {
        KyLuong ky = new KyLuong();
        ky.setMaKyLuong("KL_TEST");
        ky.setNgayBatDau(TU);
        ky.setNgayKetThuc(DEN);
        ky.setSoNgayCongChuan(new BigDecimal("25.00"));
        return ky;
    }

    private static KyLuongContext ctx(KyLuong ky, List<PhieuSanLuong> phieu,
                                      com.maymac.payroll.domain.strategy.ITaxStrategy tax) {
        Map<String, BigDecimal> thamSo = new HashMap<>();
        thamSo.put(MaCauHinh.TY_LE_THUONG_VUOT_DINH_MUC, new BigDecimal("1.1000"));
        thamSo.put(MaCauHinh.DON_GIA_BOI_THUONG_VAT_TU, new BigDecimal("5000"));
        thamSo.put(MaCauHinh.TY_LE_BHXH, new BigDecimal("0.1050"));
        thamSo.put(MaCauHinh.GIAM_TRU_BAN_THAN, new BigDecimal("11000000"));
        thamSo.put(MaCauHinh.GIAM_TRU_NGUOI_PHU_THUOC, new BigDecimal("4400000"));
        thamSo.put(MaCauHinh.THUONG_CHUYEN_CAN, new BigDecimal("300000"));
        thamSo.put(MaCauHinh.PHAT_DI_TRE, new BigDecimal("50000"));
        thamSo.put(MaCauHinh.NGUONG_DI_TRE, new BigDecimal("2"));
        thamSo.put(MaCauHinh.LUONG_DONG_BHXH_TOI_THIEU, new BigDecimal("5500000"));
        return new KyLuongContext(ky, thamSo, tax, new VuotDinhMucThuongStrategy(), phieu);
    }
}
