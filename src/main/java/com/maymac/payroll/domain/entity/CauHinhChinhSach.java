package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.DonViTinh;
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
@Table(name = "cau_hinh_chinh_sach")
@Getter
@Setter
@NoArgsConstructor
public class CauHinhChinhSach {

    @Id
    private String maCauHinh;

    private String tenChinhSach;

    private BigDecimal giaTriThamSo;

    @Enumerated(EnumType.STRING)
    private DonViTinh donViTinh;

    private LocalDate ngayApDung;
}
