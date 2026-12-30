package com.maymac.payroll.config;

import com.maymac.payroll.domain.enums.TrangThaiKyLuong;
import com.maymac.payroll.domain.template.T4Parameters;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cấu hình T4 phía server, có phiên bản và khóa theo mã kỳ lương.
 * Không đặt giá trị mặc định cho kỳ live; thiếu/sai tham số phải báo lỗi rõ.
 */
@Component
@ConfigurationProperties(prefix = "maymac.payroll.t4")
public class T4Config {

    private String version;
    private Map<String, PeriodConfig> periods = new LinkedHashMap<>();

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public Map<String, PeriodConfig> getPeriods() {
        return periods;
    }

    public void setPeriods(Map<String, PeriodConfig> periods) {
        this.periods = periods == null ? new LinkedHashMap<>() : periods;
    }

    public T4Parameters requireFor(String maKyLuong, TrangThaiKyLuong trangThai) {
        if (trangThai == TrangThaiKyLuong.DA_KHOA) {
            throw new IllegalStateException("Kỳ lương " + maKyLuong + " đã chốt; không thể thay đổi hoặc áp dụng cấu hình T4.");
        }
        if (version == null || version.isBlank()) {
            throw new IllegalStateException("Thiếu phiên bản cấu hình T4 (maymac.payroll.t4.version).");
        }
        PeriodConfig period = periodFor(maKyLuong);
        if (period == null) {
            throw new IllegalStateException("Thiếu cấu hình T4 cho kỳ lương " + maKyLuong
                    + " (maymac.payroll.t4.periods[" + maKyLuong + "].*).");
        }
        if (period.getMucThuong() == null || period.getMucThuong().signum() < 0) {
            throw new IllegalStateException("Cấu hình T4 kỳ " + maKyLuong
                    + " thiếu hoặc sai mức thưởng M (phải lớn hơn hoặc bằng 0).");
        }
        if (period.getMucTieuSanLuong() == null || period.getMucTieuSanLuong().signum() <= 0) {
            throw new IllegalStateException("Cấu hình T4 kỳ " + maKyLuong
                    + " thiếu hoặc sai mục tiêu sản lượng D (phải lớn hơn 0).");
        }
        if (period.getDonVi() == null || period.getDonVi().isBlank()) {
            throw new IllegalStateException("Cấu hình T4 kỳ " + maKyLuong + " thiếu đơn vị sản lượng.");
        }
        return new T4Parameters(version, period.getMucThuong(), period.getMucTieuSanLuong(), period.getDonVi());
    }

    /** Spring Boot có thể chuẩn hóa khóa Map khi bind từ property; tra đúng mã kỳ trước, sau đó không phân biệt hoa thường. */
    private PeriodConfig periodFor(String maKyLuong) {
        PeriodConfig exact = periods.get(maKyLuong);
        if (exact != null) {
            return exact;
        }
        for (Map.Entry<String, PeriodConfig> entry : periods.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(maKyLuong)) {
                return entry.getValue();
            }
        }
        return null;
    }

    public static class PeriodConfig {
        private BigDecimal mucThuong;
        private BigDecimal mucTieuSanLuong;
        private String donVi;

        public BigDecimal getMucThuong() {
            return mucThuong;
        }

        public void setMucThuong(BigDecimal mucThuong) {
            this.mucThuong = mucThuong;
        }

        public BigDecimal getMucTieuSanLuong() {
            return mucTieuSanLuong;
        }

        public void setMucTieuSanLuong(BigDecimal mucTieuSanLuong) {
            this.mucTieuSanLuong = mucTieuSanLuong;
        }

        public String getDonVi() {
            return donVi;
        }

        public void setDonVi(String donVi) {
            this.donVi = donVi;
        }
    }
}
