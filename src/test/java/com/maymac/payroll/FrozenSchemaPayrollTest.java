package com.maymac.payroll;

import com.fasterxml.jackson.databind.JsonNode;
import com.maymac.payroll.config.T4Config;
import com.maymac.payroll.domain.enums.MaCauHinh;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Kịch bản ghi trên PostgreSQL cô lập dùng đúng schema live đóng băng (d214d39, 145 cột).
 * Bao gồm khởi động lại Spring context giữa bước tính nháp và bước chốt để chắc chắn
 * không có trạng thái xác thực nào chỉ nằm trong RAM/session.
 */
@SpringBootTest
@org.springframework.test.context.ActiveProfiles("frozen-payroll-test")
@AutoConfigureMockMvc
@EnabledIfSystemProperty(named = "maymac.postgres.tests", matches = "true")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FrozenSchemaPayrollTest extends ApiTestSupport {

    static boolean initialized = false;
    static final String KY = "WF_2026_12";

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) throws Exception {
        if (!initialized) {
            databaseFrozen(registry, false);
            initialized = true;
        } else {
            useExisting(registry);
        }
    }

    @Autowired
    T4Config t4Config;

    static void assertMoney(String expected, String sql, Object... args) {
        BigDecimal actual = jdbc().queryForObject(sql, BigDecimal.class, args);
        assertNotNull(actual, "Không có giá trị tiền cho: " + sql);
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "Mong đợi " + expected + " nhưng thực tế " + actual);
    }

    static org.springframework.jdbc.core.JdbcTemplate jdbc() {
        return SpringJdbcHolder.jdbc;
    }

    static class SpringJdbcHolder {
        static org.springframework.jdbc.core.JdbcTemplate jdbc;
    }

    @Autowired
    void setJdbc(org.springframework.jdbc.core.JdbcTemplate template) {
        SpringJdbcHolder.jdbc = template;
    }

    T4Config.PeriodConfig t4Period() {
        return t4Config.getPeriods().entrySet().stream()
                .filter(e -> e.getKey().equalsIgnoreCase(KY))
                .findFirst().orElseThrow().getValue();
    }

    void setPolicy(Client kt, String key, String value) throws Exception {
        var row = success(call(kt, "GET", "/api/v1/policy/" + key, null, null), 200);
        success(call(kt, "PUT", "/api/v1/policy/" + key,
                Map.of("gia_tri_tham_so", new BigDecimal(value)), row.get("_version").asText()), 200);
    }

    void setupScenario() throws Exception {
        db.update("insert into phong_ban_chuyen(ma_don_vi,ten_don_vi,loai_don_vi) values ('WF_LINE','Chuyền scenario','CHUYEN_MAY'),('WF_VP','Văn phòng scenario','VAN_PHONG')");
        for (String id : List.of("HR", "KT", "KCS", "TT", "CN", "HO")) {
            String kind = id.equals("TT") ? "TO_TRUONG" : id.equals("CN") ? "MAY_KHOAN" : id.equals("HO") ? "HO_TRO_KCS" : "VAN_PHONG";
            db.update("insert into nhan_vien(ma_nv,ma_don_vi,ho_ten,ngay_sinh,gioi_tinh,so_cccd,so_dien_thoai,ngay_vao_lam,loai_nhan_vien,trang_thai) values (?,?,?,'1990-01-01','NAM',?,'0000000000','2020-01-01',?,'DANG_LAM')",
                    "WF_" + id, kind.equals("VAN_PHONG") ? "WF_VP" : "WF_LINE", "Scenario " + id, "WF_CCCD_" + id, kind);
            switch (kind) {
                case "VAN_PHONG" -> db.update("insert into nv_van_phong_ky_thuat(ma_nv,luong_co_ban,he_so_luong,chuc_danh) values (?,2600000,1,'Scenario')", "WF_" + id);
                case "TO_TRUONG" -> db.update("insert into to_truong_chuyen(ma_nv,luong_co_ban,ty_le_hoa_hong_chuyen) values (?,2600000,0.02)", "WF_" + id);
                case "MAY_KHOAN" -> db.update("insert into cong_nhan_may_khoan(ma_nv,bac_tay_nghe) values (?,5)", "WF_" + id);
                default -> db.update("insert into cong_nhan_ho_tro_kcs(ma_nv,vai_tro_ho_tro,don_gia_ngay_cong) values (?,'KCS',300000)", "WF_" + id);
            }
        }
        String hash = new BCryptPasswordEncoder(12).encode("MayMac@Test2026!");
        for (var entry : Map.of("admin", "ADMIN", "hr", "HR", "kt", "KE_TOAN", "tt", "TO_TRUONG", "kcs", "KCS", "cn", "NHAN_VIEN").entrySet())
            db.update("insert into tai_khoan(ma_nv,ten_dang_nhap,mat_khau_hash,vai_tro) values (?,?,?,?)",
                    entry.getKey().equals("admin") ? null : "WF_" + entry.getKey().toUpperCase(), "wf_" + entry.getKey(), hash, entry.getValue());
        Map<String, String> params = Map.of("TY_LE_BHXH_NLD", "0.105", "GIAM_TRU_BAN_THAN", "11000000", "GIAM_TRU_NGUOI_PHU_THUOC", "4400000",
                "LUONG_DONG_BHXH_TOI_THIEU", "1000000", "TY_LE_THUONG_VUOT_DINH_MUC", "1.1", "NGUONG_DI_TRE", "3", "DON_GIA_BOI_THUONG_VAT_TU", "5000");
        for (var f : MaCauHinh.class.getDeclaredFields()) if (f.getType() == String.class) {
            String key = (String) f.get(null);
            String value = params.getOrDefault(key, "0");
            db.update("insert into cau_hinh_chinh_sach values (?,?,?::numeric,?,'2026-01-01')", key, key, value, key.startsWith("TY_LE") ? "PHAN_TRAM" : "VND");
        }
        db.update("insert into ca_lam_viec values ('WF_CA','Ca scenario','08:00','17:00',1)");
        // Đủ 26 ngày công cho cả 6 nhân viên (ngày 1..26) để C = C_standard.
        db.update("""
            insert into cham_cong(ma_nv,ma_ca,ngay_cham_cong,so_cong_ghi_nhan,so_gio_ot,he_so_ot,trang_thai_cong)
            select n.ma_nv,'WF_CA',d::date,1,0,1,'DU_CONG'
            from nhan_vien n cross join generate_series('2026-12-01'::date,'2026-12-26'::date,'1 day') d
            where n.ma_nv like 'WF_%'
            """);
    }

    void setupInputsViaApi() throws Exception {
        var hr = login("wf_hr");
        var kt = login("wf_kt");
        var tt = login("wf_tt");
        var kcs = login("wf_kcs");
        success(call(kt, "POST", "/api/v1/payrollPeriods", Map.of("ma_ky_luong", KY, "thang", 12, "nam", 2026,
                "ngay_bat_dau", "2026-12-01", "ngay_ket_thuc", "2026-12-31", "so_ngay_cong_chuan", 26, "trang_thai", "DANG_MO"), null), 201);
        success(call(kt, "POST", "/api/v1/products", Map.of("ma_hang", "WF_ITEM", "ten_san_pham", "Scenario", "khach_hang", "Hư cấu",
                "so_luong_dat_hang", 2000, "ngan_sach_don_gia", 2000, "ngay_bat_dau", "2026-12-01", "han_giao_hang", "2026-12-31"), null), 201);
        // Hai công đoạn, công đoạn cuối là WF_OP2 (thứ tự 2). Phiếu chỉ nhập ở công đoạn cuối.
        success(call(kt, "POST", "/api/v1/operations", Map.of("ma_cong_doan", "WF_OP1", "ma_hang", "WF_ITEM", "ten_cong_doan", "Bước 1",
                "thu_tu_cong_doan", 1, "don_gia_cong_doan", 1000, "dinh_muc_ngay", 1000, "he_so_kho", 1), null), 201);
        success(call(kt, "POST", "/api/v1/operations", Map.of("ma_cong_doan", "WF_OP2", "ma_hang", "WF_ITEM", "ten_cong_doan", "Bước 2 (cuối)",
                "thu_tu_cong_doan", 2, "don_gia_cong_doan", 1000, "dinh_muc_ngay", 1000, "he_so_kho", 1), null), 201);
        for (var item : Map.of("PC_THAM_NIEN", 200000, "TC_DI_LAI", 300000, "TC_AN_UONG", 30000).entrySet()) {
            success(call(hr, "POST", "/api/v1/allowances", Map.of("ma_phu_cap", item.getKey(), "ten_phu_cap", item.getKey(),
                    "phuong_thuc_tinh", item.getKey().equals("TC_AN_UONG") ? "THEO_NGAY_CONG" : "CO_DINH_THANG",
                    "don_gia_mac_dinh", item.getValue(), "mien_thue_tncn", item.getKey().equals("TC_AN_UONG")), null), 201);
            for (String id : List.of("WF_HR", "WF_KT", "WF_KCS", "WF_TT", "WF_CN", "WF_HO"))
                success(call(hr, "POST", "/api/v1/employeeAllowances", Map.of("ma_nv", id, "ma_phu_cap", item.getKey(),
                        "muc_huong_ap_dung", item.getValue(), "ngay_hieu_luc", "2026-01-01", "trang_thai", "DANG_HUONG"), null), 201);
        }
        var slip = success(call(tt, "POST", "/api/v1/productionSlips", Map.of("ma_nv", "WF_CN", "ma_cong_doan", "WF_OP2",
                "ma_don_vi", "WF_LINE", "ngay_lam_viec", "2026-12-01", "so_luong_nhap", 1000), null), 201);
        slip = success(call(tt, "PUT", "/api/v1/productionSlips/" + slip.get("ma_phieu"),
                Map.of("trang_thai", "CHO_KCS"), slip.get("_version").asText()), 200);
        success(call(kcs, "PUT", "/api/v1/productionSlips/" + slip.get("ma_phieu"),
                Map.of("so_luong_dat", 1000, "so_luong_sua_lai", 0, "so_luong_hong", 0, "trang_thai", "DA_XAC_NHAN"),
                slip.get("_version").asText()), 200);
        var lock = success(call(hr, "GET", "/api/v1/attendanceLocks/" + KY, null, null), 200);
        success(call(hr, "PUT", "/api/v1/attendanceLocks/" + KY, Map.of("locked", true), lock.get("_version").asText()), 200);
    }

    @Test
    @Order(1)
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void draftIsCalculatedOnFrozenLiveSchemaAndSurvivesApplicationRestart() throws Exception {
        assertEquals(145, db.queryForObject("select count(*) from information_schema.columns where table_schema='public'", Integer.class));
        assertEquals(0, db.queryForObject("select count(*) from information_schema.columns where table_name='ky_luong' and column_name='nguon_du_lieu'", Integer.class));
        setupScenario();
        setupInputsViaApi();

        var kt = login("wf_kt");
        // Chưa khóa công đã không tính được hay chưa? Ta đã khóa công; kiểm tra chưa chốt thì không có phiếu.
        assertEquals(0, db.queryForObject("select count(*) from phieu_luong", Integer.class));
        var draft = success(call(kt, "POST", "/api/v1/payrollPeriods/" + KY + "/calculate", null, null), 200);
        assertEquals(6, draft.size());
        assertEquals(6, db.queryForObject("select count(*) from phieu_luong where trang_thai='BAN_NHAP'", Integer.class));
        assertEquals(78, db.queryForObject("select count(*) from chi_tiet_phieu_luong", Integer.class));
        // Mỗi phiếu đúng 13 mã duy nhất.
        for (String nv : List.of("WF_HR", "WF_KT", "WF_KCS", "WF_TT", "WF_CN", "WF_HO")) {
            assertEquals(13, db.queryForObject("select count(*) from chi_tiet_phieu_luong where ma_phieu_luong=?", Integer.class, KY + "_" + nv));
            assertEquals(13, db.queryForObject("select count(distinct ma_khoan_muc) from chi_tiet_phieu_luong where ma_phieu_luong=?", Integer.class, KY + "_" + nv));
        }
        // Oracle độc lập cho 4 nhóm lương:
        // VP (HR, KT, KCS): T1=2.600.000; T6=200.000; T7=300.000; T8=30.000×26=780.000; K1=2.600.000×10,5%=273.000; net=3.607.000.
        for (String nv : List.of("WF_HR", "WF_KT", "WF_KCS")) {
            assertMoney("2600000", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='T1'", KY + "_" + nv);
            assertMoney("273000", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='K1'", KY + "_" + nv);
            assertMoney("3607000", "select luong_thuc_lanh from phieu_luong where ma_nv=?", nv);
        }
        // Tổ trưởng: T1=2.600.000; T4 hoa hồng 2% × (1000×1000)=20.000; K1=273.000; net=3.627.000.
        assertMoney("20000", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='T4'", KY + "_WF_TT");
        assertMoney("3627000", "select luong_thuc_lanh from phieu_luong where ma_nv='WF_TT'");
        // Công nhân may khoán: T2=1000×1000×1=1.000.000; T5=0; K2=0; K1=105.000; phụ cấp=1.280.000; net=2.175.000.
        assertMoney("1000000", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='T2'", KY + "_WF_CN");
        assertMoney("0", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='T5'", KY + "_WF_CN");
        assertMoney("105000", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='K1'", KY + "_WF_CN");
        assertMoney("2175000", "select luong_thuc_lanh from phieu_luong where ma_nv='WF_CN'");
        // Hỗ trợ/KCS: T1=300.000×26=7.800.000; Q=1000=D tại công đoạn cuối; C/C_standard=1 → T4=500.000;
        // T6=200.000; T7=300.000; T8=780.000; K1=105.000; net=9.475.000.
        assertMoney("7800000", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='T1'", KY + "_WF_HO");
        assertMoney("500000", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='T4'", KY + "_WF_HO");
        assertMoney("780000", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='T8'", KY + "_WF_HO");
        assertMoney("9475000", "select luong_thuc_lanh from phieu_luong where ma_nv='WF_HO'");
        assertEquals(0, db.queryForObject("select count(*) from phieu_luong where trang_thai='DA_CHOT'", Integer.class));
        assertEquals("DANG_MO", db.queryForObject("select trang_thai from ky_luong where ma_ky_luong=?", String.class, KY));
        // Context Spring sẽ bị đóng ngay sau test này; bước chốt chạy trên context mới, cùng CSDL.
    }

    @Test
    @Order(2)
    void afterRestartStaleDraftIsRejectedUntilRecalculatedAndFinalizationIsAtomic() throws Exception {
        assertEquals(6, db.queryForObject("select count(*) from phieu_luong where trang_thai='BAN_NHAP'", Integer.class));
        var kt = login("wf_kt");
        var hr = login("wf_hr");

        // 1) Đổi tham số T4 sau nháp (M 500.000 → 600.000) → chốt 409, bản nháp giữ nguyên.
        t4Period().setMucThuong(new BigDecimal("600000"));
        var changedM = call(kt, "POST", "/api/v1/payrollPeriods/" + KY + "/close", null, null);
        assertEquals(409, changedM.getResponse().getStatus());
        String changedMBody = changedM.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(changedMBody.contains("T4") && changedMBody.contains("WF_HO") && changedMBody.contains("tính lại"), changedMBody);
        assertEquals(0, db.queryForObject("select count(*) from phieu_luong where trang_thai='DA_CHOT'", Integer.class));
        assertMoney("500000", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='T4'", KY + "_WF_HO");
        t4Period().setMucThuong(new BigDecimal("500000"));

        // 2) Đổi mục tiêu D lên 1500 (Q=1000 < D) → T4 về 0, chốt 409.
        t4Period().setMucTieuSanLuong(new BigDecimal("1500"));
        var changedD = call(kt, "POST", "/api/v1/payrollPeriods/" + KY + "/close", null, null);
        assertEquals(409, changedD.getResponse().getStatus());
        assertTrue(changedD.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("T4"));
        t4Period().setMucTieuSanLuong(new BigDecimal("1000"));

        // 3) Cấu hình T4 sai khi tính lại không được xóa bản nháp cũ.
        t4Period().setMucThuong(new BigDecimal("-1"));
        var invalidConfig = call(kt, "POST", "/api/v1/payrollPeriods/" + KY + "/calculate", Map.of("confirm", true), null);
        assertEquals(409, invalidConfig.getResponse().getStatus());
        assertTrue(invalidConfig.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("mức thưởng"));
        assertEquals(6, db.queryForObject("select count(*) from phieu_luong where trang_thai='BAN_NHAP'", Integer.class));
        assertEquals(78, db.queryForObject("select count(*) from chi_tiet_phieu_luong", Integer.class));
        t4Period().setMucThuong(new BigDecimal("500000"));

        // 4) Đổi chính sách (K1 thay đổi) sau nháp → 409, không sửa bản nháp; trả lại thì khớp lại.
        setPolicy(kt, "TY_LE_BHXH_NLD", "0.12");
        var stalePolicy = call(kt, "POST", "/api/v1/payrollPeriods/" + KY + "/close", null, null);
        assertEquals(409, stalePolicy.getResponse().getStatus());
        String stalePolicyBody = stalePolicy.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(stalePolicyBody.contains("K1") && stalePolicyBody.contains("tính lại"), stalePolicyBody);
        assertMoney("105000", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='K1'", KY + "_WF_HO");
        assertEquals(0, db.queryForObject("select count(*) from phieu_luong where trang_thai='DA_CHOT'", Integer.class));
        setPolicy(kt, "TY_LE_BHXH_NLD", "0.105");

        // Hai khoản thay đổi bù nhau, các tổng và thực lãnh giữ nguyên vẫn phải bị từ chối.
        db.update("update chi_tiet_phieu_luong set thanh_tien=thanh_tien+case when ma_khoan_muc='T1' then -1 else 1 end where ma_phieu_luong=? and ma_khoan_muc in ('T1','T2')", KY + "_WF_HR");
        var sameNet = call(kt, "POST", "/api/v1/payrollPeriods/" + KY + "/close", null, null);
        assertEquals(409, sameNet.getResponse().getStatus());
        assertTrue(sameNet.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("T1"));
        db.update("update chi_tiet_phieu_luong set thanh_tien=thanh_tien+case when ma_khoan_muc='T1' then 1 else -1 end where ma_phieu_luong=? and ma_khoan_muc in ('T1','T2')", KY + "_WF_HR");

        // 5) Đổi tập đủ điều kiện (WF_HO nghỉ việc) sau nháp → 409 nêu nhân viên, không âm thầm bỏ phiếu.
        db.update("update nhan_vien set trang_thai='DA_NGHI_VIEC' where ma_nv='WF_HO'");
        var staleSet = call(kt, "POST", "/api/v1/payrollPeriods/" + KY + "/close", null, null);
        assertEquals(409, staleSet.getResponse().getStatus());
        assertTrue(staleSet.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("WF_HO"));
        assertEquals(6, db.queryForObject("select count(*) from phieu_luong where trang_thai='BAN_NHAP'", Integer.class));
        db.update("update nhan_vien set trang_thai='DANG_LAM' where ma_nv='WF_HO'");

        // 6) Race: một luồng chốt, một luồng đổi chính sách làm K1 khác đi.
        // Nhờ khóa CSDL ứng dụng-wide, hoặc chốt thấy bản nháp cũ còn khớp (204) rồi chính sách đổi sau,
        // hoặc chính sách đổi trước rồi chốt bị từ chối 409 và bản nháp không bị sửa.
        var kt2 = login("wf_kt");
        var policyRow = success(call(kt2, "GET", "/api/v1/policy/TY_LE_BHXH_NLD", null, null), 200);
        var workers = Executors.newFixedThreadPool(2);
        int closeStatus, policyStatus;
        try {
            var closeTask = workers.submit(() -> call(kt, "POST", "/api/v1/payrollPeriods/" + KY + "/close", null, null).getResponse().getStatus());
            var policyTask = workers.submit(() -> call(kt2, "PUT", "/api/v1/policy/TY_LE_BHXH_NLD",
                    Map.of("gia_tri_tham_so", new BigDecimal("0.11")), policyRow.get("_version").asText()).getResponse().getStatus());
            closeStatus = closeTask.get(30, TimeUnit.SECONDS);
            policyStatus = policyTask.get(30, TimeUnit.SECONDS);
        } finally {
            workers.shutdownNow();
        }
        assertEquals(200, policyStatus);
        assertTrue(closeStatus == 204 || closeStatus == 409, "closeStatus=" + closeStatus);
        if (closeStatus == 409) {
            assertEquals(0, db.queryForObject("select count(*) from phieu_luong where trang_thai='DA_CHOT'", Integer.class));
            assertEquals(6, db.queryForObject("select count(*) from phieu_luong where trang_thai='BAN_NHAP'", Integer.class));
            assertMoney("105000", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='K1'", KY + "_WF_HO");
            // Tính lại theo chính sách mới rồi chốt.
            success(call(kt, "POST", "/api/v1/payrollPeriods/" + KY + "/calculate", Map.of("confirm", true), null), 200);
            assertMoney("110000", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='K1'", KY + "_WF_HO");
            success(call(kt, "POST", "/api/v1/payrollPeriods/" + KY + "/close", null, null), 204);
        } else {
            // Chốt thắng race: bản chốt giữ đúng K1 theo chính sách tại thời điểm chốt (0,105), không bị ghi đè sau đó.
            assertMoney("105000", "select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? and ma_khoan_muc='K1'", KY + "_WF_HO");
        }

        // Bản chốt bất biến và không thể chốt/tính lại lần nữa.
        assertEquals(6, db.queryForObject("select count(*) from phieu_luong where trang_thai='DA_CHOT'", Integer.class));
        assertEquals("DA_KHOA", db.queryForObject("select trang_thai from ky_luong where ma_ky_luong=?", String.class, KY));
        assertEquals(409, call(kt, "POST", "/api/v1/payrollPeriods/" + KY + "/close", null, null).getResponse().getStatus());
        assertEquals(409, call(kt, "POST", "/api/v1/payrollPeriods/" + KY + "/calculate", Map.of("confirm", true), null).getResponse().getStatus());
        assertThrows(org.springframework.dao.DataAccessException.class,
                () -> db.update("update chi_tiet_phieu_luong set thanh_tien=0 where ma_khoan_muc='T1'"));
        assertThrows(org.springframework.dao.DataAccessException.class,
                () -> db.update("delete from chi_tiet_phieu_luong where ma_khoan_muc='T4'"));
        assertThrows(org.springframework.dao.DataAccessException.class,
                () -> db.update("update phieu_luong set trang_thai='BAN_NHAP' where ma_nv='WF_HO'"));
        assertThrows(org.springframework.dao.DataAccessException.class,
                () -> db.update("insert into phieu_luong(ma_phieu_luong,ma_ky_luong,ma_nv,loai_nv_tai_thoi_diem,tong_thu_nhap,tong_phu_cap_thuong,tong_khau_tru,luong_thuc_lanh,trang_thai) values ('WF_EXTRA','" + KY + "','WF_HR','VAN_PHONG',0,0,0,0,'BAN_NHAP')"));
        // Chức năng tự xem phiếu của nhân viên vẫn đúng phạm vi.
        var employee = login("wf_cn");
        var own = success(call(employee, "GET", "/api/v1/payslips", null, null), 200);
        assertEquals(1, own.size());
        assertEquals(13, own.get(0).get("items").size());
        assertEquals(404, call(employee, "GET", "/api/v1/payslips/" + KY + "_WF_HO", null, null).getResponse().getStatus());
    }

    @Test
    @Order(3)
    void allowancePeriodRulesAdminActorAndFrozenSchemaPermissions() throws Exception {
        var kt = login("wf_kt");
        var hr = login("wf_hr");
        var admin = login("wf_admin");
        var adminId = db.queryForObject("select id from tai_khoan where ten_dang_nhap='wf_admin'", Integer.class);

        // Phụ cấp không được ghi vào kỳ đã chốt (WF_2026_12 DA_KHOA).
        var catalog = success(call(hr, "POST", "/api/v1/allowances", Map.of("ma_phu_cap", "PC_TEST", "ten_phu_cap", "Phụ cấp kiểm thử",
                "phuong_thuc_tinh", "CO_DINH_THANG", "don_gia_mac_dinh", 50000, "mien_thue_tncn", false), null), 201);
        assertEquals("PC_TEST", catalog.get("ma_phu_cap").asText());
        var vaoKyChot = call(hr, "POST", "/api/v1/employeeAllowances", Map.of("ma_nv", "WF_KCS", "ma_phu_cap", "PC_TEST",
                "muc_huong_ap_dung", 50000, "ngay_hieu_luc", "2026-01-01", "trang_thai", "DANG_HUONG"), null);
        assertEquals(409, vaoKyChot.getResponse().getStatus());
        assertTrue(vaoKyChot.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("đã khóa/chốt"));
        assertEquals(0, db.queryForObject("select count(*) from nhan_vien_phu_cap where ma_phu_cap='PC_TEST'", Integer.class));

        // Tạo kỳ mở mới 01/2027 để kiểm tra biên kỳ và khóa công.
        success(call(kt, "POST", "/api/v1/payrollPeriods", Map.of("ma_ky_luong", "WF_2027_01", "thang", 1, "nam", 2027,
                "ngay_bat_dau", "2027-01-01", "ngay_ket_thuc", "2027-01-31", "so_ngay_cong_chuan", 26, "trang_thai", "DANG_MO"), null), 201);

        // Bắt đầu giữa kỳ → 400 nêu tên kỳ; không tự sửa assignment.
        var giuaKy = call(hr, "POST", "/api/v1/employeeAllowances", Map.of("ma_nv", "WF_HR", "ma_phu_cap", "PC_TEST",
                "muc_huong_ap_dung", 50000, "ngay_hieu_luc", "2027-01-15", "trang_thai", "DANG_HUONG"), null);
        assertEquals(400, giuaKy.getResponse().getStatus());
        assertTrue(giuaKy.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("WF_2027_01"));
        // Kết thúc giữa kỳ → 400.
        var ketThucGiuaKy = call(hr, "POST", "/api/v1/employeeAllowances", Map.of("ma_nv", "WF_HR", "ma_phu_cap", "PC_TEST",
                "muc_huong_ap_dung", 50000, "ngay_hieu_luc", "2027-01-01", "ngay_het_han", "2027-01-20", "trang_thai", "DANG_HUONG"), null);
        assertEquals(400, ketThucGiuaKy.getResponse().getStatus());
        assertTrue(ketThucGiuaKy.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("giữa kỳ"));
        // Hết hạn bằng ngày hiệu lực → 400.
        var bangNgay = call(hr, "POST", "/api/v1/employeeAllowances", Map.of("ma_nv", "WF_HR", "ma_phu_cap", "PC_TEST",
                "muc_huong_ap_dung", 50000, "ngay_hieu_luc", "2027-01-01", "ngay_het_han", "2027-01-01", "trang_thai", "DANG_HUONG"), null);
        assertEquals(400, bangNgay.getResponse().getStatus());
        assertEquals(0, db.queryForObject("select count(*) from nhan_vien_phu_cap where ma_phu_cap='PC_TEST'", Integer.class));
        // Hết hạn đúng cuối kỳ hoặc open-ended từ đầu kỳ → hợp lệ; chồng lấn → 409.
        var ok = success(call(hr, "POST", "/api/v1/employeeAllowances", Map.of("ma_nv", "WF_HR", "ma_phu_cap", "PC_TEST",
                "muc_huong_ap_dung", 50000, "ngay_hieu_luc", "2027-01-01", "ngay_het_han", "2027-01-31", "trang_thai", "DANG_HUONG"), null), 201);
        var overlap = call(hr, "POST", "/api/v1/employeeAllowances", Map.of("ma_nv", "WF_HR", "ma_phu_cap", "PC_TEST",
                "muc_huong_ap_dung", 60000, "ngay_hieu_luc", "2027-01-01", "trang_thai", "DANG_HUONG"), null);
        assertEquals(409, overlap.getResponse().getStatus());
        assertTrue(overlap.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("chồng lấn"));
        var nextAssignment = call(hr,"POST","/api/v1/employeeAllowances",Map.of("ma_nv","WF_HR","ma_phu_cap","PC_TEST",
                "muc_huong_ap_dung",60000,"ngay_hieu_luc","2027-02-01","trang_thai","DANG_HUONG"),null);
        assertEquals(409,nextAssignment.getResponse().getStatus());
        assertTrue(nextAssignment.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("một phân bổ DANG_HUONG"));

        // ADMIN không gắn hồ sơ nhân viên: bị chặn rõ ràng ở thao tác cần actor nhân viên.
        var history = Map.<String, Object>of("ma_nv", "WF_CN", "loai_dieu_chinh", "BAC_TAY_NGHE", "gia_tri_cu", 5, "gia_tri_moi", 6,
                "ngay_hieu_luc", "2027-01-02", "ly_do", "Kiểm thử");
        var adminHistory = call(admin, "POST", "/api/v1/salaryHistory", history, null);
        assertEquals(409, adminHistory.getResponse().getStatus());
        assertTrue(adminHistory.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("hồ sơ nhân viên"));
        success(call(hr, "POST", "/api/v1/salaryHistory", history, null), 201);
        var adminSlip = call(admin, "POST", "/api/v1/productionSlips", Map.of("ma_nv", "WF_CN", "ma_cong_doan", "WF_OP2",
                "ma_don_vi", "WF_LINE", "ngay_lam_viec", "2027-01-05", "so_luong_nhap", 10), null);
        assertEquals(409, adminSlip.getResponse().getStatus());
        assertTrue(adminSlip.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("hồ sơ nhân viên"));

        // ADMIN vẫn làm được chức năng quản trị: tạo tài khoản (không cần hồ sơ NV).
        var newAccount = success(call(admin, "POST", "/api/v1/accounts", Map.of("ten_dang_nhap", "wf_new_admin", "password", "MayMac@Test2026!",
                "vai_tro", "ADMIN", "trang_thai_hoat_dong", true), null), 201);
        assertEquals("wf_new_admin", newAccount.get("ten_dang_nhap").asText());

        // ADMIN khóa bảng công kỳ mở: locked_by lưu đúng id tài khoản (không phải ma_nv/username).
        var lock = success(call(admin, "GET", "/api/v1/attendanceLocks/WF_2027_01", null, null), 200);
        var locked = success(call(admin, "PUT", "/api/v1/attendanceLocks/WF_2027_01", Map.of("locked", true), lock.get("_version").asText()), 200);
        assertEquals(true, locked.get("locked").asBoolean());
        assertEquals(adminId, locked.get("locked_by").asInt());
        assertNotNull(locked.get("locked_at").textValue());

        // Khi kỳ đã khóa công, không được sửa phụ cấp chạm kỳ đó (kể cả bản ghi cũ).
        var assignment = success(call(hr, "GET", "/api/v1/employeeAllowances", null, null), 200);
        JsonNode target = null;
        for (JsonNode node : assignment) if (node.get("ma_nv").asText().equals("WF_CN") && node.get("ma_phu_cap").asText().equals("PC_THAM_NIEN")) target = node;
        assertNotNull(target);
        var blockedUpdate = call(hr, "PUT", "/api/v1/employeeAllowances/" + target.get("id").asInt(),
                Map.of("muc_huong_ap_dung", 250000), target.get("_version").asText());
        assertEquals(409, blockedUpdate.getResponse().getStatus());
        var moveScope = call(hr,"PUT","/api/v1/employeeAllowances/"+target.get("id").asInt(),
                Map.of("ngay_hieu_luc","2027-02-01"),target.get("_version").asText());
        assertEquals(409,moveScope.getResponse().getStatus());
        assertMoney("200000", "select muc_huong_ap_dung from nhan_vien_phu_cap where id=?", target.get("id").asInt());
        assertNotNull(ok);
    }
}
