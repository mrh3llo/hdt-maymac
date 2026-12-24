package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.template.KyLuongContext;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "cong_nhan_may_khoan")
@PrimaryKeyJoinColumn(name = "ma_nv")
@Getter
@Setter
@NoArgsConstructor
public class CongNhanMayKhoan extends NhanVien {

    private Integer bacTayNghe;

    private String chuyenMonChinh;

    /** T2 – Lương sản phẩm: chỉ phiếu DA_XAC_NHAN, có nhân hệ số kho. */
    @Override
    public BigDecimal tinhT2(KyLuongContext ctx) {
        return giaTriGiaCong(phieuDatTrongKy(ctx));
    }

    /** T5 – Thưởng vượt định mức ngày của từng công đoạn. */
    @Override
    public BigDecimal tinhT5(KyLuongContext ctx) {
        int bac = bacTayNghe == null ? 1 : bacTayNghe;
        BigDecimal nguong = ctx.tyLeThuongVuotDinhMuc();

        // Gom sản lượng đạt theo (công đoạn, ngày) vì một ngày có thể nhập nhiều phiếu.
        var datTheoNgay = new java.util.HashMap<String, java.util.Map<java.time.LocalDate, Integer>>();
        var congDoanTheoMa = new java.util.HashMap<String, CongDoanMay>();
        for (PhieuSanLuong p : phieuDatTrongKy(ctx)) {
            String maCd = p.getCongDoanMay().getMaCongDoan();
            congDoanTheoMa.put(maCd, p.getCongDoanMay());
            datTheoNgay.computeIfAbsent(maCd, k -> new java.util.HashMap<>())
                    .merge(p.getNgayLamViec(), p.getSoLuongDat(), Integer::sum);
        }

        BigDecimal tong = BigDecimal.ZERO;
        for (var entry : datTheoNgay.entrySet()) {
            CongDoanMay cd = congDoanTheoMa.get(entry.getKey());
            BigDecimal dinhMuc = BigDecimal.valueOf(cd.getDinhMucNgay());
            for (int dat : entry.getValue().values()) {
                if (BigDecimal.valueOf(dat).compareTo(dinhMuc.multiply(nguong)) >= 0) {
                    tong = tong.add(ctx.thuongNangSuatStrategy().tinhThuong(
                            BigDecimal.valueOf(dat).subtract(dinhMuc), cd.getDonGiaCongDoan(), bac));
                }
            }
        }
        return tong;
    }

    /** T9 – Chuyên cần cho lao động sản xuất. */
    @Override
    public BigDecimal tinhT9(KyLuongContext ctx) {
        return duDieuKienChuyenCan(ctx) ? ctx.thuongChuyenCan() : BigDecimal.ZERO;
    }

    /** K2 – Bồi thường vật tư cho hàng hỏng không sửa được. */
    @Override
    public BigDecimal tinhK2(KyLuongContext ctx) {
        int hong = phieuDatTrongKy(ctx).stream()
                .mapToInt(p -> p.getSoLuongHong() == null ? 0 : p.getSoLuongHong())
                .sum();
        return BigDecimal.valueOf(hong).multiply(ctx.donGiaBoiThuongVatTu());
    }

    /** May khoán không có cột lương cơ bản: đóng BHXH trên mức tối thiểu vùng. */
    @Override
    protected BigDecimal luongDongBhxh(KyLuongContext ctx) {
        return ctx.luongDongBhxhToiThieu();
    }
}
