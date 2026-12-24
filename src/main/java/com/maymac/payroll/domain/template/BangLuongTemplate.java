package com.maymac.payroll.domain.template;

import com.maymac.payroll.domain.entity.ChiTietPhieuLuong;
import com.maymac.payroll.domain.entity.NhanVien;
import com.maymac.payroll.domain.enums.NhomKhoanMuc;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Template Method – trình tự tính lương cố định cho cả 4 nhóm lao động:
 * 9 khoản thu nhập → 4 khoản khấu trừ → lương thực lãnh → 13 dòng chi tiết.
 */
@Component
public class BangLuongTemplate {

    public KetQuaTinhLuong tinh(NhanVien nhanVien, KyLuongContext ctx) {
        BigDecimal t1 = lamTron(nhanVien.tinhT1(ctx));
        BigDecimal t2 = lamTron(nhanVien.tinhT2(ctx));
        BigDecimal t3 = lamTron(nhanVien.tinhT3(ctx));
        BigDecimal t4 = lamTron(nhanVien.tinhT4(ctx));
        BigDecimal t5 = lamTron(nhanVien.tinhT5(ctx));
        BigDecimal t6 = lamTron(nhanVien.tinhT6(ctx));
        BigDecimal t7 = lamTron(nhanVien.tinhT7(ctx));
        BigDecimal t8 = lamTron(nhanVien.tinhT8(ctx));
        BigDecimal t9 = lamTron(nhanVien.tinhT9(ctx));

        BigDecimal tongThuNhap = t1.add(t2).add(t3).add(t4).add(t5);
        BigDecimal tongPhuCapThuong = t6.add(t7).add(t8).add(t9);

        BigDecimal k1 = lamTron(nhanVien.tinhK1(ctx));
        BigDecimal k2 = lamTron(nhanVien.tinhK2(ctx));
        BigDecimal k3 = lamTron(nhanVien.tinhK3(ctx));
        BigDecimal k4 = lamTron(nhanVien.tinhK4(
                ctx,
                tongThuNhap.add(tongPhuCapThuong),
                k1,
                nhanVien.thuNhapMienThue(ctx)));
        BigDecimal tongKhauTru = k1.add(k2).add(k3).add(k4);

        BigDecimal luongThucLanh = tongThuNhap.add(tongPhuCapThuong)
                .subtract(tongKhauTru)
                .max(BigDecimal.ZERO);

        List<ChiTietPhieuLuong> chiTiets = List.of(
                dong("T1", NhomKhoanMuc.THU_NHAP, "T1 - Lương thời gian / cơ bản", t1),
                dong("T2", NhomKhoanMuc.THU_NHAP, "T2 - Lương sản phẩm (may khoán)", t2),
                dong("T3", NhomKhoanMuc.THU_NHAP, "T3 - Lương làm thêm giờ", t3),
                dong("T4", NhomKhoanMuc.THU_NHAP, "T4 - Hoa hồng chuyền / thưởng năng suất", t4),
                dong("T5", NhomKhoanMuc.THU_NHAP, "T5 - Thưởng vượt định mức", t5),
                dong("T6", NhomKhoanMuc.THU_NHAP, "T6 - Phụ cấp thâm niên", t6),
                dong("T7", NhomKhoanMuc.THU_NHAP, "T7 - Trợ cấp đi lại", t7),
                dong("T8", NhomKhoanMuc.THU_NHAP, "T8 - Trợ cấp ăn uống", t8),
                dong("T9", NhomKhoanMuc.THU_NHAP, "T9 - Phụ cấp đặc thù & chuyên cần", t9),
                dong("K1", NhomKhoanMuc.KHAU_TRU, "K1 - Bảo hiểm bắt buộc (10.5%)", k1),
                dong("K2", NhomKhoanMuc.KHAU_TRU, "K2 - Khấu trừ hàng hỏng KCS", k2),
                dong("K3", NhomKhoanMuc.KHAU_TRU, "K3 - Khấu trừ đi trễ", k3),
                dong("K4", NhomKhoanMuc.KHAU_TRU, "K4 - Thuế thu nhập cá nhân", k4)
        );

        return new KetQuaTinhLuong(chiTiets, tongThuNhap, tongPhuCapThuong, tongKhauTru, luongThucLanh);
    }

    private static ChiTietPhieuLuong dong(String maKhoanMuc, NhomKhoanMuc nhom, String dienGiai, BigDecimal thanhTien) {
        ChiTietPhieuLuong chiTiet = new ChiTietPhieuLuong();
        chiTiet.setMaKhoanMuc(maKhoanMuc);
        chiTiet.setNhomKhoanMuc(nhom);
        chiTiet.setDienGiai(dienGiai);
        chiTiet.setSoLuongHoacTyLe(BigDecimal.ZERO);
        chiTiet.setDonGia(BigDecimal.ZERO);
        chiTiet.setThanhTien(thanhTien);
        return chiTiet;
    }

    private static BigDecimal lamTron(BigDecimal giaTri) {
        return giaTri.setScale(2, RoundingMode.HALF_UP);
    }
}
