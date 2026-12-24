package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.LoaiDonVi;
import com.maymac.payroll.domain.enums.TrangThaiDonVi;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "phong_ban_chuyen")
@Getter
@Setter
@NoArgsConstructor
public class PhongBanChuyen {

    @Id
    private String maDonVi;

    private String tenDonVi;

    @Enumerated(EnumType.STRING)
    private LoaiDonVi loaiDonVi;

    private Integer dinhMucSanLuongNgay;

    @Enumerated(EnumType.STRING)
    private TrangThaiDonVi trangThai;

    @OneToMany(mappedBy = "donVi")
    private List<NhanVien> nhanViens = new ArrayList<>();

    @OneToMany(mappedBy = "donVi")
    private List<PhieuSanLuong> phieuSanLuongs = new ArrayList<>();
}
