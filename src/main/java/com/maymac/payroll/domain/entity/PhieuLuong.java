package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.LoaiNhanVien;
import com.maymac.payroll.domain.enums.TrangThaiPhieuLuong;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "phieu_luong")
@Getter
@Setter
@NoArgsConstructor
public class PhieuLuong {

    @Id
    private String maPhieuLuong;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_ky_luong")
    private KyLuong kyLuong;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_nv")
    private NhanVien nhanVien;

    /** Loại hợp đồng tại thời điểm tính, giữ nguyên khi nhân viên đổi loại sau này. */
    @Enumerated(EnumType.STRING)
    private LoaiNhanVien loaiNvTaiThoiDiem;

    private BigDecimal tongThuNhap;

    private BigDecimal tongPhuCapThuong;

    private BigDecimal tongKhauTru;

    private BigDecimal luongThucLanh;

    @Enumerated(EnumType.STRING)
    private TrangThaiPhieuLuong trangThai;

    private LocalDateTime ngayTao;

    @OneToMany(mappedBy = "phieuLuong", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ChiTietPhieuLuong> chiTiets = new ArrayList<>();

    public void themChiTiet(ChiTietPhieuLuong chiTiet) {
        chiTiet.setPhieuLuong(this);
        chiTiets.add(chiTiet);
    }
}
