package com.maymac.payroll;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfSystemProperty(named="maymac.postgres.tests",matches="true")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FrozenLiveSchemaTest extends ApiTestSupport {
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry)throws Exception{
        ApiTestSupport.database(registry,true,ApiTestSupport.frozenSchema());
    }
    @Test @Order(1) void sixRolesCanReadWithoutMissingOptionalColumns()throws Exception{
        assertEquals(145,db.queryForObject("select count(*) from information_schema.columns where table_schema='public'",Integer.class));
        for(String name:List.of("test_admin","test_hr","test_ketoan","test_totruong","test_kcs","test_nhanvien")){
            var c=login(name);success(call(c,"GET","/api/v1/workspace?page=dashboard",null,null),200);
            var caps=success(call(c,"GET","/api/v1/capabilities",null,null),200);
            assertFalse(caps.get("attendance_notes").asBoolean());
            assertFalse(caps.has("payroll_source_persistent"));
            assertEquals(1,caps.size());
        }
    }
    @Test @Order(2) void attendanceRejectsUnsupportedNoteInsteadOfLosingIt()throws Exception{
        var hr=login("test_hr");String shift=db.queryForObject("select min(ma_ca) from ca_lam_viec",String.class);
        var body=new LinkedHashMap<String,Object>(Map.of("ma_nv","TEST_HR","ma_ca",shift,"ngay_cham_cong","2026-12-20","so_cong_ghi_nhan",1,"so_gio_ot",0,"he_so_ot",1,"trang_thai_cong","DU_CONG","ghi_chu","Không được mất nội dung"));
        assertEquals(409,call(hr,"POST","/api/v1/attendance",body,null).getResponse().getStatus());
        body.put("ghi_chu","");var row=success(call(hr,"POST","/api/v1/attendance",body,null),201);
        assertFalse(row.has("ghi_chu"));assertEquals(1,db.queryForObject("select count(*) from cham_cong where id=?",Integer.class,row.get("id").asInt()));
    }
    @Test @Order(3) void legacyActorAuditPreservesApprovalAndKcsConstraints()throws Exception{
        var employee=login("test_nhanvien");var hr=login("test_hr");var admin=login("test_admin");var tt=login("test_totruong");var kcs=login("test_kcs");
        var request=success(call(employee,"POST","/api/v1/requests",Map.of("ma_nv","TEST_CN01","loai_don","NGHI_PHEP_NAM","tu_thoi_gian","2026-12-21T08:00","den_thoi_gian","2026-12-21T17:00","ly_do","Kiểm thử riêng"),null),201);
        assertEquals(409,call(admin,"PUT","/api/v1/requests/"+request.get("ma_don"),Map.of("trang_thai","DA_DUYET"),request.get("_version").asText()).getResponse().getStatus());
        var approved=success(call(hr,"PUT","/api/v1/requests/"+request.get("ma_don"),Map.of("trang_thai","DA_DUYET"),request.get("_version").asText()),200);
        assertEquals("TEST_HR",approved.get("nguoi_duyet").asText());assertFalse(approved.has("nguoi_duyet_tai_khoan"));
        String op=db.queryForObject("select min(ma_cong_doan) from cong_doan_may",String.class);
        var body=Map.<String,Object>of("ma_nv","TEST_CN01","ma_cong_doan",op,"ma_don_vi","TEST_CM01","ngay_lam_viec","2026-12-20","so_luong_nhap",10);
        assertEquals(409,call(admin,"POST","/api/v1/productionSlips",body,null).getResponse().getStatus());
        var slip=success(call(tt,"POST","/api/v1/productionSlips",body,null),201);
        slip=success(call(tt,"PUT","/api/v1/productionSlips/"+slip.get("ma_phieu"),Map.of("trang_thai","CHO_KCS"),slip.get("_version").asText()),200);
        slip=success(call(kcs,"PUT","/api/v1/productionSlips/"+slip.get("ma_phieu"),Map.of("so_luong_dat",10,"so_luong_sua_lai",0,"so_luong_hong",0,"trang_thai","DA_XAC_NHAN"),slip.get("_version").asText()),200);
        assertEquals("TEST_KCS",slip.get("nguoi_kiem_kcs").asText());
    }
    @Test @Order(4) void payrollNoLongerNeedsSourceColumnAndUnlinkedAdminAuditIsBlocked()throws Exception{
        var kt=login("test_ketoan");int count=db.queryForObject("select count(*) from phieu_luong",Integer.class);
        String period=db.queryForObject("select ma_ky_luong from ky_luong where trang_thai='DANG_MO' limit 1",String.class);
        // Schema live không có ky_luong.nguon_du_lieu: lỗi (nếu còn) phải là điều kiện nghiệp vụ, không phải vì thiếu cột nguồn.
        for(String operation:List.of("calculate","close")){
            var response=call(kt,"POST","/api/v1/payrollPeriods/"+period+"/"+operation,null,null);
            assertEquals(409,response.getResponse().getStatus());
            String body=response.getResponse().getContentAsString(StandardCharsets.UTF_8);
            assertFalse(body.contains("nguồn bản nháp"));
            assertFalse(body.contains("nguon_du_lieu"));
        }
        assertEquals(count,db.queryForObject("select count(*) from phieu_luong",Integer.class));
        var history=Map.<String,Object>of("ma_nv","TEST_CN01","loai_dieu_chinh","BAC_TAY_NGHE","gia_tri_cu",3,"gia_tri_moi",4,"ngay_hieu_luc","2026-12-20","ly_do","Test riêng");
        var adminDenied=call(login("test_admin"),"POST","/api/v1/salaryHistory",history,null);
        assertEquals(409,adminDenied.getResponse().getStatus());
        assertTrue(adminDenied.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("hồ sơ nhân viên"));
        success(call(login("test_hr"),"POST","/api/v1/salaryHistory",history,null),201);
        assertThrows(org.springframework.dao.DataAccessException.class,()->db.update("update chi_tiet_phieu_luong set thanh_tien=0 where ma_khoan_muc='T1'"));
    }
}
