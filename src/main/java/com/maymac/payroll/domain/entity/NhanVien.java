package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.GioiTinh;
import com.maymac.payroll.domain.enums.LoaiNhanVien;
import com.maymac.payroll.domain.enums.MaPhuCap;
import com.maymac.payroll.domain.enums.TrangThaiCong;
import com.maymac.payroll.domain.enums.TrangThaiNhanVien;
import com.maymac.payroll.domain.enums.TrangThaiPhieuSanLuong;
import com.maymac.payroll.domain.enums.TrangThaiPhuCap;
import com.maymac.payroll.domain.template.KyLuongContext;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Lớp cha trừu tượng của 4 nhóm lao động (Class Table Inheritance).
 *
 * <p>Template Method: 13 khoản mục lương (T1–T9, K1–K4) được cài đặt sẵn ở đây với giá trị mặc
 * định 0. Lớp con chỉ ghi đè những khoản thuộc diện được hưởng hoặc bị khấu trừ của nhóm mình,
 * nhờ đó phiếu lương luôn đủ 13 dòng mà tầng hiển thị không cần rẽ nhánh theo loại nhân viên.</p>
 */
@Entity
@Table(name = "nhan_vien")
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@Setter
@NoArgsConstructor
public abstract class NhanVien {

    private static final BigDecimal SO_GIO_MOT_NGAY = BigDecimal.valueOf(8);
    private static final BigDecimal MOT_TRAM = BigDecimal.valueOf(100);

    @Id
    private String maNv;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_don_vi")
    private PhongBanChuyen donVi;

    private String hoTen;

    private LocalDate ngaySinh;

    @Enumerated(EnumType.STRING)
    private GioiTinh gioiTinh;

    private String soCccd;

    private String soDienThoai;

    private LocalDate ngayVaoLam;

    @Enumerated(EnumType.STRING)
    private LoaiNhanVien loaiNhanVien;

    private Boolean cheDoThaiSan;

    @Enumerated(EnumType.STRING)
    private TrangThaiNhanVien trangThai;

    @OneToMany(mappedBy = "nhanVien")
    private List<NhanVienPhuCap> phuCaps = new ArrayList<>();

    @OneToMany(mappedBy = "nhanVien")
    private List<ChamCong> chamCongs = new ArrayList<>();

    @OneToMany(mappedBy = "nhanVien")
    private List<PhieuSanLuong> phieuSanLuongs = new ArrayList<>();

    // ------------------------------------------------------------------
    // 9 khoản thu nhập (T1 → T9)
    // ------------------------------------------------------------------

    /** T1 – Lương thời gian / cơ bản. */
    public BigDecimal tinhT1(KyLuongContext ctx) {
        return luongNgay(ctx).multiply(tongNgayCong(ctx));
    }

    /** T2 – Lương sản phẩm (chỉ công nhân may khoán). */
    public BigDecimal tinhT2(KyLuongContext ctx) {
        return BigDecimal.ZERO;
    }

    /** T3 – Lương làm thêm giờ. */
    public BigDecimal tinhT3(KyLuongContext ctx) {
        BigDecimal gioQuyDoi = tongGioOt(ctx);
        if (gioQuyDoi.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return luongNgay(ctx)
                .divide(SO_GIO_MOT_NGAY, 4, RoundingMode.HALF_UP)
                .multiply(gioQuyDoi);
    }

    /** T4 – Hoa hồng chuyền / thưởng năng suất. */
    public BigDecimal tinhT4(KyLuongContext ctx) {
        return BigDecimal.ZERO;
    }

    /** T5 – Thưởng vượt định mức. */
    public BigDecimal tinhT5(KyLuongContext ctx) {
        return BigDecimal.ZERO;
    }

    /** T6 – Phụ cấp thâm niên. */
    public BigDecimal tinhT6(KyLuongContext ctx) {
        return timPhuCap(ctx, MaPhuCap.THAM_NIEN)
                .map(p -> p.getMucHuongApDung() != null
                        ? p.getMucHuongApDung()
                        : ctx.mucThamNien(soNamCongTac(ctx)))
                .orElse(BigDecimal.ZERO);
    }

    /** T7 – Trợ cấp đi lại (chỉ chi khi có đi làm trong tháng). */
    public BigDecimal tinhT7(KyLuongContext ctx) {
        if (tongNgayCong(ctx).signum() == 0) {
            return BigDecimal.ZERO;
        }
        return timPhuCap(ctx, MaPhuCap.DI_LAI)
                .map(p -> p.getMucHuongApDung() != null
                        ? p.getMucHuongApDung()
                        : p.getDanhMucPhuCap().getDonGiaMacDinh())
                .orElse(BigDecimal.ZERO);
    }

    /** T8 – Trợ cấp ăn uống (đơn giá × số ngày có mặt thực tế). */
    public BigDecimal tinhT8(KyLuongContext ctx) {
        BigDecimal donGiaSuatAn = timPhuCap(ctx, MaPhuCap.AN_UONG)
                .map(p -> p.getMucHuongApDung() != null
                        ? p.getMucHuongApDung()
                        : p.getDanhMucPhuCap().getDonGiaMacDinh())
                .orElse(BigDecimal.ZERO);
        return donGiaSuatAn.multiply(soNgayDiLam(ctx));
    }

    /** T9 – Phụ cấp đặc thù & chuyên cần (chỉ nhóm sản xuất ghi đè). */
    public BigDecimal tinhT9(KyLuongContext ctx) {
        return BigDecimal.ZERO;
    }

    // ------------------------------------------------------------------
    // 4 khoản khấu trừ (K1 → K4)
    // ------------------------------------------------------------------

    /** K1 – Bảo hiểm bắt buộc (10.5%). */
    public BigDecimal tinhK1(KyLuongContext ctx) {
        if (trangThai == TrangThaiNhanVien.NGHI_THAI_SAN) {
            return BigDecimal.ZERO;
        }
        return luongDongBhxh(ctx).multiply(ctx.tyLeBhxh());
    }

    /** K2 – Khấu trừ hàng hỏng KCS. */
    public BigDecimal tinhK2(KyLuongContext ctx) {
        return BigDecimal.ZERO;
    }

    /** K3 – Khấu trừ đi trễ (miễn trừ cho lao động đang chế độ thai sản). */
    public BigDecimal tinhK3(KyLuongContext ctx) {
        if (Boolean.TRUE.equals(cheDoThaiSan)) {
            return BigDecimal.ZERO;
        }
        long soBuoiTre = chamCongTrongKy(ctx).stream()
                .filter(c -> c.getTrangThaiCong() == TrangThaiCong.DI_MUON)
                .count();
        long soBuoiVuot = soBuoiTre - ctx.nguongDiTre();
        return soBuoiVuot > 0
                ? ctx.phatDiTre().multiply(BigDecimal.valueOf(soBuoiVuot))
                : BigDecimal.ZERO;
    }

    /** K4 – Thuế TNCN lũy tiến, sau khi trừ phụ cấp miễn thuế và bảo hiểm. */
    public BigDecimal tinhK4(KyLuongContext ctx, BigDecimal tongThuNhapTruocThue,
                             BigDecimal baoHiemBatBuoc, BigDecimal thuNhapMienThue) {
        return ctx.taxStrategy().tinhThue(
                tongThuNhapTruocThue,
                thuNhapMienThue,
                baoHiemBatBuoc,
                soNguoiPhuThuoc(),
                ctx.giamTruBanThan(),
                ctx.giamTruNguoiPhuThuoc());
    }

    /** Phần thu nhập được miễn thuế TNCN (hiện chỉ có trợ cấp ăn uống). */
    public BigDecimal thuNhapMienThue(KyLuongContext ctx) {
        return timPhuCap(ctx, MaPhuCap.AN_UONG)
                .filter(p -> Boolean.TRUE.equals(p.getDanhMucPhuCap().getMienThueTncn()))
                .map(p -> tinhT8(ctx))
                .orElse(BigDecimal.ZERO);
    }

    // ------------------------------------------------------------------
    // Hook cho lớp con
    // ------------------------------------------------------------------

    /** Lương của một ngày công chuẩn, dùng cho T1 và đơn giá giờ của T3. */
    protected BigDecimal luongNgay(KyLuongContext ctx) {
        return BigDecimal.ZERO;
    }

    /** Mức lương làm căn cứ trích bảo hiểm bắt buộc. */
    protected BigDecimal luongDongBhxh(KyLuongContext ctx) {
        return BigDecimal.ZERO;
    }

    public int soNguoiPhuThuoc() {
        return 0;
    }

    // ------------------------------------------------------------------
    // Truy vấn dữ liệu nguồn
    // ------------------------------------------------------------------

    protected boolean trongKy(LocalDate ngay, KyLuongContext ctx) {
        return ngay != null && !ngay.isBefore(ctx.ngayBatDau()) && !ngay.isAfter(ctx.ngayKetThuc());
    }

    protected List<ChamCong> chamCongTrongKy(KyLuongContext ctx) {
        return chamCongs.stream().filter(c -> trongKy(c.getNgayChamCong(), ctx)).toList();
    }

    protected List<PhieuSanLuong> phieuDatTrongKy(KyLuongContext ctx) {
        return phieuSanLuongs.stream()
                .filter(p -> p.getTrangThai() == TrangThaiPhieuSanLuong.DA_XAC_NHAN)
                .filter(p -> trongKy(p.getNgayLamViec(), ctx))
                .toList();
    }

    protected BigDecimal tongNgayCong(KyLuongContext ctx) {
        return chamCongTrongKy(ctx).stream()
                .map(ChamCong::getSoCongGhiNhan)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    protected BigDecimal tongGioOt(KyLuongContext ctx) {
        return chamCongTrongKy(ctx).stream()
                .filter(c -> c.getSoGioOt() != null && c.getHeSoOt() != null)
                .map(c -> c.getSoGioOt().multiply(c.getHeSoOt()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Số ngày có mặt thực tế (không tính ngày nghỉ phép / nghỉ ốm). */
    protected BigDecimal soNgayDiLam(KyLuongContext ctx) {
        long soNgay = chamCongTrongKy(ctx).stream()
                .filter(c -> c.getSoCongGhiNhan() != null && c.getSoCongGhiNhan().signum() > 0)
                .filter(c -> c.getTrangThaiCong() != TrangThaiCong.NGHI_CO_PHEP
                        && c.getTrangThaiCong() != TrangThaiCong.NGHI_KHONG_PHEP)
                .count();
        return BigDecimal.valueOf(soNgay);
    }

    protected boolean duDieuKienChuyenCan(KyLuongContext ctx) {
        boolean duCong = tongNgayCong(ctx).compareTo(ctx.soNgayCongChuan()) >= 0;
        boolean khongDiMuon = chamCongTrongKy(ctx).stream()
                .noneMatch(c -> c.getTrangThaiCong() == TrangThaiCong.DI_MUON);
        return duCong && khongDiMuon;
    }

    protected Optional<NhanVienPhuCap> timPhuCap(KyLuongContext ctx, String maPhuCap) {
        var matches = phuCaps.stream()
                .filter(p -> p.getTrangThai() == TrangThaiPhuCap.DANG_HUONG)
                .filter(p -> p.getDanhMucPhuCap() != null && maPhuCap.equals(p.getDanhMucPhuCap().getMaPhuCap()))
                .filter(p -> p.getNgayHieuLuc() != null && !p.getNgayHieuLuc().isAfter(ctx.ngayKetThuc()))
                .filter(p -> p.getNgayHetHan() == null || !p.getNgayHetHan().isBefore(ctx.ngayBatDau()))
                .toList();
        if (matches.size() > 1) {
            throw new IllegalStateException("Phụ cấp " + maPhuCap + " của nhân viên " + getMaNv()
                    + " trong kỳ " + ctx.maKyLuong()
                    + " có nhiều bản ghi hiệu lực chồng lấn. Cần điều chỉnh để mỗi phụ cấp chỉ có một bản ghi phủ trọn kỳ.");
        }
        if (matches.size() == 1) {
            NhanVienPhuCap p = matches.get(0);
            boolean batDauGiuaKy = p.getNgayHieuLuc().isAfter(ctx.ngayBatDau());
            boolean ketThucGiuaKy = p.getNgayHetHan() != null && p.getNgayHetHan().isBefore(ctx.ngayKetThuc());
            if (batDauGiuaKy || ketThucGiuaKy) {
                throw new IllegalStateException("Phụ cấp " + maPhuCap + " của nhân viên " + getMaNv()
                        + " không phủ trọn kỳ lương " + ctx.maKyLuong()
                        + " (hiệu lực " + p.getNgayHieuLuc() + " → "
                        + (p.getNgayHetHan() == null ? "không thời hạn" : p.getNgayHetHan())
                        + "). Không chia tỷ lệ giữa kỳ; cần điều chỉnh hiệu lực từ đầu kỳ.");
            }
            return Optional.of(p);
        }
        return Optional.empty();
    }

    protected int soNamCongTac(KyLuongContext ctx) {
        if (ngayVaoLam == null) {
            return 0;
        }
        return (int) ChronoUnit.YEARS.between(ngayVaoLam, ctx.ngayKetThuc());
    }

    /** Tỷ lệ lỗi (%) của một tập phiếu sản lượng. */
    protected static BigDecimal tyLeLoi(List<PhieuSanLuong> ds) {
        int nhap = ds.stream().mapToInt(p -> p.getSoLuongNhap() == null ? 0 : p.getSoLuongNhap()).sum();
        if (nhap == 0) {
            return BigDecimal.ZERO;
        }
        int loi = ds.stream().mapToInt(p ->
                (p.getSoLuongSuaLai() == null ? 0 : p.getSoLuongSuaLai())
                        + (p.getSoLuongHong() == null ? 0 : p.getSoLuongHong())).sum();
        return BigDecimal.valueOf(loi * 100L).divide(BigDecimal.valueOf(nhap), 2, RoundingMode.HALF_UP);
    }

    protected static BigDecimal giaTriGiaCong(List<PhieuSanLuong> ds) {
        return ds.stream()
                .map(p -> BigDecimal.valueOf(p.getSoLuongDat() == null ? 0 : p.getSoLuongDat())
                        .multiply(p.getCongDoanMay().getDonGiaCongDoan())
                        .multiply(p.getCongDoanMay().getHeSoKho()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
