package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.TrangThaiMaHang;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "ma_hang")
@Getter
@Setter
@NoArgsConstructor
public class MaHang {

    @Id
    private String maHang;

    private String tenSanPham;

    private String khachHang;

    private Integer soLuongDatHang;

    private BigDecimal nganSachDonGia;

    private LocalDate ngayBatDau;

    private LocalDate hanGiaoHang;

    @Enumerated(EnumType.STRING)
    private TrangThaiMaHang trangThai;
}
