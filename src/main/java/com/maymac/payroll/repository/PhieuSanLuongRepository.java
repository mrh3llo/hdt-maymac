package com.maymac.payroll.repository;

import com.maymac.payroll.domain.entity.PhieuSanLuong;
import com.maymac.payroll.domain.enums.TrangThaiPhieuSanLuong;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface PhieuSanLuongRepository extends JpaRepository<PhieuSanLuong, Integer> {

    List<PhieuSanLuong> findByNgayLamViecBetweenAndTrangThai(
            LocalDate tuNgay, LocalDate denNgay, TrangThaiPhieuSanLuong trangThai);
}
