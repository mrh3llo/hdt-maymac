package com.maymac.payroll;

import com.maymac.payroll.config.T4Config;
import com.maymac.payroll.domain.enums.TrangThaiKyLuong;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;

import static org.junit.jupiter.api.Assertions.*;

class T4ConfigTest {

    static T4Config.PeriodConfig period(String m, String d, String unit) {
        var p = new T4Config.PeriodConfig();
        p.setMucThuong(m == null ? null : new BigDecimal(m));
        p.setMucTieuSanLuong(d == null ? null : new BigDecimal(d));
        p.setDonVi(unit);
        return p;
    }

    static T4Config config(String version, String ky, T4Config.PeriodConfig period) {
        var c = new T4Config();
        c.setVersion(version);
        var map = new LinkedHashMap<String, T4Config.PeriodConfig>();
        if (ky != null) map.put(ky, period);
        c.setPeriods(map);
        return c;
    }

    @Test
    void validPeriodReturnsParameters() {
        var cfg = config("v1", "WF_2026_12", period("500000", "1000", "sản phẩm"));
        var params = cfg.requireFor("WF_2026_12", TrangThaiKyLuong.DANG_MO);
        assertEquals("v1", params.version());
        assertEquals(0, new BigDecimal("500000").compareTo(params.mucThuong()));
        assertEquals(0, new BigDecimal("1000").compareTo(params.mucTieuSanLuong()));
        assertEquals("sản phẩm", params.donVi());
    }

    @Test
    void closedPeriodIsNeverReconfigured() {
        var cfg = config("v1", "WF_2026_12", period("500000", "1000", "sản phẩm"));
        var error = assertThrows(IllegalStateException.class,
                () -> cfg.requireFor("WF_2026_12", TrangThaiKyLuong.DA_KHOA));
        assertTrue(error.getMessage().contains("đã chốt"));
    }

    @Test
    void missingOrInvalidParametersFailWithClearVietnameseMessages() {
        var target = TrangThaiKyLuong.DANG_MO;
        assertTrue(assertThrows(IllegalStateException.class,
                () -> config(null, "WF_2026_12", period("1", "1", "sp")).requireFor("WF_2026_12", target))
                .getMessage().contains("phiên bản"));
        assertTrue(assertThrows(IllegalStateException.class,
                () -> config("v1", null, null).requireFor("WF_2026_12", target))
                .getMessage().contains("WF_2026_12"));
        assertTrue(assertThrows(IllegalStateException.class,
                () -> config("v1", "WF_2026_12", period("-1", "1000", "sp")).requireFor("WF_2026_12", target))
                .getMessage().contains("mức thưởng"));
        assertTrue(assertThrows(IllegalStateException.class,
                () -> config("v1", "WF_2026_12", period(null, "1000", "sp")).requireFor("WF_2026_12", target))
                .getMessage().contains("mức thưởng"));
        assertTrue(assertThrows(IllegalStateException.class,
                () -> config("v1", "WF_2026_12", period("1", "0", "sp")).requireFor("WF_2026_12", target))
                .getMessage().contains("mục tiêu"));
        assertTrue(assertThrows(IllegalStateException.class,
                () -> config("v1", "WF_2026_12", period("1", null, "sp")).requireFor("WF_2026_12", target))
                .getMessage().contains("mục tiêu"));
        assertTrue(assertThrows(IllegalStateException.class,
                () -> config("v1", "WF_2026_12", period("1", "1000", " ")).requireFor("WF_2026_12", target))
                .getMessage().contains("đơn vị"));
    }
}
