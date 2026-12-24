package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.PhuongThucTinhPhuCap;
import com.maymac.payroll.domain.enums.TrangThaiDanhMucPhuCap;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "danh_muc_phu_cap")
@Getter
@Setter
@NoArgsConstructor
public class DanhMucPhuCap {

    @Id
    private String maPhuCap;

    private String tenPhuCap;

    @Enumerated(EnumType.STRING)
    private PhuongThucTinhPhuCap phuongThucTinh;

    private BigDecimal donGiaMacDinh;

    private Boolean mienThueTncn;

    @Enumerated(EnumType.STRING)
    private TrangThaiDanhMucPhuCap trangThai;
}
