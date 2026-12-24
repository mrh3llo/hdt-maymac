package com.maymac.payroll.repository;

import com.maymac.payroll.domain.entity.PhieuLuong;
import com.maymac.payroll.domain.entity.KyLuong;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PhieuLuongRepository extends JpaRepository<PhieuLuong, String> {

    List<PhieuLuong> findByKyLuong(KyLuong kyLuong);
}
