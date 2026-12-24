package com.maymac.payroll.repository;

import com.maymac.payroll.domain.entity.ToTruongChuyen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ToTruongChuyenRepository extends JpaRepository<ToTruongChuyen, String> {

    @Query("select t from ToTruongChuyen t where t.donVi.maDonVi = :maDonVi")
    Optional<ToTruongChuyen> timTheoChuyen(@Param("maDonVi") String maDonVi);
}
