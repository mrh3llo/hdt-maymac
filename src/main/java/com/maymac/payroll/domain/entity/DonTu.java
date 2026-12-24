package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.LoaiDonTu;
import com.maymac.payroll.domain.enums.TrangThaiDonTu;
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

import java.time.LocalDateTime;

@Entity
@Table(name = "don_tu")
@Getter
@Setter
@NoArgsConstructor
public class DonTu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maDon;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_nv")
    private NhanVien nhanVien;

    @Enumerated(EnumType.STRING)
    private LoaiDonTu loaiDon;

    private LocalDateTime tuThoiGian;

    private LocalDateTime denThoiGian;

    private String lyDo;

    @Enumerated(EnumType.STRING)
    private TrangThaiDonTu trangThai;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_duyet")
    private NhanVien nguoiDuyet;

    private LocalDateTime ngayDuyet;
}
