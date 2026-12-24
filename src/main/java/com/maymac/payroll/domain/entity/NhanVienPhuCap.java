package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.TrangThaiPhuCap;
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
import java.time.LocalDate;

@Entity
@Table(name = "nhan_vien_phu_cap")
@Getter
@Setter
@NoArgsConstructor
public class NhanVienPhuCap {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_nv")
    private NhanVien nhanVien;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_phu_cap")
    private DanhMucPhuCap danhMucPhuCap;

    /** NULL nghĩa là lấy don_gia_mac_dinh hoặc tính tự động theo thâm niên. */
    private BigDecimal mucHuongApDung;

    private LocalDate ngayHieuLuc;

    private LocalDate ngayHetHan;

    @Enumerated(EnumType.STRING)
    private TrangThaiPhuCap trangThai;
}
