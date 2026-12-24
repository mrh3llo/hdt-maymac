package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.LoaiDieuChinh;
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
@Table(name = "lich_su_thay_doi_luong")
@Getter
@Setter
@NoArgsConstructor
public class LichSuThayDoiLuong {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_nv")
    private NhanVien nhanVien;

    @Enumerated(EnumType.STRING)
    private LoaiDieuChinh loaiDieuChinh;

    private BigDecimal giaTriCu;

    private BigDecimal giaTriMoi;

    private LocalDate ngayHieuLuc;

    private String lyDo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_duyet")
    private NhanVien nguoiDuyet;
}
