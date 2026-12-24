package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.TrangThaiPhieuSanLuong;
import com.maymac.payroll.domain.state.PhieuSanLuongStateFactory;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Entity
@Table(name = "phieu_san_luong")
@Getter
@Setter
@NoArgsConstructor
public class PhieuSanLuong {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maPhieu;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_nv")
    private NhanVien nhanVien;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_cong_doan")
    private CongDoanMay congDoanMay;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_don_vi")
    private PhongBanChuyen donVi;

    private LocalDate ngayLamViec;

    private Integer soLuongNhap;

    private Integer soLuongDat;

    private Integer soLuongSuaLai;

    private Integer soLuongHong;

    @Enumerated(EnumType.STRING)
    private TrangThaiPhieuSanLuong trangThai;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_nhap")
    private NhanVien nguoiNhap;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_kiem_kcs")
    private NhanVien nguoiKiemKcs;

    private String ghiChuKcs;

    // ------------------------------------------------------------------
    // State Pattern: mọi chuyển trạng thái đều đi qua đối tượng trạng thái
    // ------------------------------------------------------------------

    public void chuyenGiaoKcs() {
        PhieuSanLuongStateFactory.of(trangThai).chuyenGiaoKcs(this);
    }

    public void xacNhanKcs(NhanVien nguoiKiem, int dat, int suaLai, int hong) {
        PhieuSanLuongStateFactory.of(trangThai).xacNhan(this, nguoiKiem, dat, suaLai, hong);
    }

    public void traLaiSua(NhanVien nguoiKiem, String ghiChu) {
        PhieuSanLuongStateFactory.of(trangThai).traLaiSua(this, nguoiKiem, ghiChu);
    }

    public void nopLai() {
        PhieuSanLuongStateFactory.of(trangThai).nopLai(this);
    }

    /** Tỷ lệ hàng phải sửa + hỏng trên tổng số lượng nhập (%). */
    public BigDecimal tyLeLoi() {
        if (soLuongNhap == null || soLuongNhap == 0) {
            return BigDecimal.ZERO;
        }
        int loi = (soLuongSuaLai == null ? 0 : soLuongSuaLai) + (soLuongHong == null ? 0 : soLuongHong);
        return BigDecimal.valueOf(loi * 100L)
                .divide(BigDecimal.valueOf(soLuongNhap), 2, RoundingMode.HALF_UP);
    }
}
