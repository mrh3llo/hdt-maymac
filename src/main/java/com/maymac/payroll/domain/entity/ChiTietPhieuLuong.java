package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.NhomKhoanMuc;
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

@Entity
@Table(name = "chi_tiet_phieu_luong")
@Getter
@Setter
@NoArgsConstructor
public class ChiTietPhieuLuong {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_phieu_luong")
    private PhieuLuong phieuLuong;

    private String maKhoanMuc;

    @Enumerated(EnumType.STRING)
    private NhomKhoanMuc nhomKhoanMuc;

    private String dienGiai;

    private BigDecimal soLuongHoacTyLe;

    private BigDecimal donGia;

    private BigDecimal thanhTien;
}
