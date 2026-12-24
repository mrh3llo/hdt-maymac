package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.TrangThaiKyLuong;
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
@Table(name = "ky_luong")
@Getter
@Setter
@NoArgsConstructor
public class KyLuong {

    @Id
    private String maKyLuong;

    private Integer thang;

    private Integer nam;

    private LocalDate ngayBatDau;

    private LocalDate ngayKetThuc;

    private BigDecimal soNgayCongChuan;

    @Enumerated(EnumType.STRING)
    private TrangThaiKyLuong trangThai;
}
