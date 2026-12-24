package com.maymac.payroll.domain.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "cong_doan_may")
@Getter
@Setter
@NoArgsConstructor
public class CongDoanMay {

    @Id
    private String maCongDoan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_hang")
    private MaHang maHang;

    private String tenCongDoan;

    private Integer thuTuCongDoan;

    private BigDecimal donGiaCongDoan;

    private Integer dinhMucNgay;

    private BigDecimal heSoKho;
}
