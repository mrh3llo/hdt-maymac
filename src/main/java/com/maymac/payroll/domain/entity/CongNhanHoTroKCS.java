package com.maymac.payroll.domain.entity;

import com.maymac.payroll.domain.enums.VaiTroHoTro;
import com.maymac.payroll.domain.template.KyLuongContext;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "cong_nhan_ho_tro_kcs")
@PrimaryKeyJoinColumn(name = "ma_nv")
@Getter
@Setter
@NoArgsConstructor
public class CongNhanHoTroKCS extends NhanVien {

    @Enumerated(EnumType.STRING)
    private VaiTroHoTro vaiTroHoTro;

    private BigDecimal donGiaNgayCong;

    private BigDecimal phuCapDocHai;

    @Override
    protected BigDecimal luongNgay(KyLuongContext ctx) {
        return donGiaNgayCong;
    }

    /** T4 hoãn theo quyết định chủ dự án; không dùng shortcut làm kết quả lương. */
    @Override
    public BigDecimal tinhT4(KyLuongContext ctx) {
        throw new IllegalStateException("T4 Hỗ trợ/KCS đang hoãn; chưa thể tính/chốt lương cho nhóm này.");
    }

    /** T9 – Phụ cấp độc hại (tổ Cắt/Ủi) + chuyên cần. */
    @Override
    public BigDecimal tinhT9(KyLuongContext ctx) {
        BigDecimal docHai = (vaiTroHoTro == VaiTroHoTro.TO_CAT || vaiTroHoTro == VaiTroHoTro.TO_UI) && phuCapDocHai != null ? phuCapDocHai : BigDecimal.ZERO;
        return docHai.add(duDieuKienChuyenCan(ctx) ? ctx.thuongChuyenCan() : BigDecimal.ZERO);
    }

    @Override
    protected BigDecimal luongDongBhxh(KyLuongContext ctx) {
        return ctx.luongDongBhxhToiThieu();
    }
}
