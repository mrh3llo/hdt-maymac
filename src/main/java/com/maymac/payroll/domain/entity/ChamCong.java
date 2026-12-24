package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.TrangThaiCong;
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
import java.time.LocalDateTime;

@Entity
@Table(name = "cham_cong")
@Getter
@Setter
@NoArgsConstructor
public class ChamCong {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_nv")
    private NhanVien nhanVien;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_ca")
    private CaLamViec caLamViec;

    private LocalDate ngayChamCong;

    private LocalDateTime gioVao;

    private LocalDateTime gioRa;

    private BigDecimal soCongGhiNhan;

    private BigDecimal soGioOt;

    private BigDecimal heSoOt;

    @Enumerated(EnumType.STRING)
    private TrangThaiCong trangThaiCong;
}
