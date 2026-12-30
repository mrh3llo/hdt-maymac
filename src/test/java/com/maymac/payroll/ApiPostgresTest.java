package com.maymac.payroll;

import com.fasterxml.jackson.databind.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.*;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfSystemProperty(named="maymac.postgres.tests",matches="true")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ApiPostgresTest extends ApiTestSupport {
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) throws Exception { ApiTestSupport.database(registry,true); }
    @Test @Order(1)
    void schemaSeedAndSixRolesAreRealPostgres() throws Exception {
        assertEquals(21,db.queryForObject("select count(*) from information_schema.tables where table_schema='public'",Integer.class));
        assertEquals(6,db.queryForObject("select count(*) from tai_khoan",Integer.class));
        assertEquals(91,db.queryForObject("select count(*) from chi_tiet_phieu_luong",Integer.class));
        var roles=Map.of("test_admin","ADMIN","test_hr","HR","test_ketoan","KE_TOAN","test_totruong","TO_TRUONG","test_kcs","KCS","test_nhanvien","NHAN_VIEN");
        for(var e:roles.entrySet()){
            var c=login(e.getKey());
            var me=success(call(c,"GET","/api/v1/auth/session",null,null),200);
            assertEquals(e.getValue(),me.get("vai_tro").asText());
            assertFalse(me.has("mat_khau_hash"));
            success(call(c,"POST","/api/v1/auth/logout",null,null),204);
        }
    }
    @Test @Order(2)
    void authenticationCsrfCorsAndObjectAccess()throws Exception{
        var anonymous=mvc.perform(get("/api/v1/employees").secure(true)).andReturn();
        assertEquals(401,anonymous.getResponse().getStatus());
        assertEquals(403,mvc.perform(post("/api/v1/auth/login").secure(true).contentType("application/json")
            .content("{\"username\":\"test_admin\",\"password\":\"wrong\"}")).andReturn().getResponse().getStatus());
        assertEquals(403,mvc.perform(get("/api/v1/auth/csrf").secure(true).header("Origin","https://untrusted.example")).andReturn().getResponse().getStatus());
        var bootstrap=mvc.perform(get("/api/v1/auth/csrf").secure(true).header("Origin",ORIGIN)).andReturn();
        var session=(MockHttpSession)bootstrap.getRequest().getSession(false);
        var token=json.readTree(bootstrap.getResponse().getContentAsString()).get("csrf_token").asText();
        assertEquals(401,mvc.perform(post("/api/v1/auth/login").secure(true).session(session).header("Origin",ORIGIN).header("X-CSRF-TOKEN",token)
            .contentType("application/json").content("{\"username\":\"test_admin\",\"password\":\"SaiMatKhau123!\"}")).andReturn().getResponse().getStatus());
        var c=login("test_nhanvien");
        assertEquals(403,call(c,"GET","/api/v1/accounts",null,null).getResponse().getStatus());
        assertEquals(404,call(c,"GET","/api/v1/payslips/TEST_PL11_TEST_HR",null,null).getResponse().getStatus());
        assertEquals(404,call(c,"GET","/api/v1/employees/TEST_HR",null,null).getResponse().getStatus());
        var own=success(call(c,"GET","/api/v1/payslips",null,null),200);
        assertEquals(1,own.size());assertEquals("TEST_CN01",own.get(0).get("ma_nv").asText());assertEquals(13,own.get(0).get("items").size());
        success(call(c,"POST","/api/v1/auth/logout",null,null),204);
        assertTrue(c.session().isInvalid());
    }
    @Test @Order(3)
    void persistedCrudAndStaleWrites()throws Exception{
        var hr=login("test_hr");
        var created=success(call(hr,"POST","/api/v1/departments",Map.of("ma_don_vi","API_VP","ten_don_vi","Văn phòng API","loai_don_vi","VAN_PHONG","dinh_muc_san_luong_ngay",0,"trang_thai","HOAT_DONG"),null),201);
        assertEquals("Văn phòng API",db.queryForObject("select ten_don_vi from phong_ban_chuyen where ma_don_vi='API_VP'",String.class));
        assertEquals(400,call(hr,"POST","/api/v1/departments",Map.of("ma_don_vi","API_FRACTION","ten_don_vi","Không làm tròn","loai_don_vi","CHUYEN_MAY","dinh_muc_san_luong_ngay",1.5),null).getResponse().getStatus());
        String version=created.get("_version").asText();
        var saved=success(call(hr,"PUT","/api/v1/departments/API_VP",Map.of("ten_don_vi","Đã sửa"),version),200);
        assertEquals("Đã sửa",saved.get("ten_don_vi").asText());
        assertEquals(409,call(hr,"PUT","/api/v1/departments/API_VP",Map.of("ten_don_vi","Ghi đè"),version).getResponse().getStatus());
        assertEquals(400,call(hr,"POST","/api/v1/departments",Map.of("ma_don_vi","API_BAD","password","forbidden"),null).getResponse().getStatus());
        var nv=login("test_nhanvien");
        assertEquals(403,call(nv,"PUT","/api/v1/departments/API_VP",Map.of("ten_don_vi","Không được"),saved.get("_version").asText()).getResponse().getStatus());
    }
    @Test @Order(4)
    void accountsAndFourEmployeeSubclassesPersist()throws Exception{
        var hr=login("test_hr");var admin=login("test_admin");
        var kinds=List.of("MAY_KHOAN","HO_TRO_KCS","TO_TRUONG","VAN_PHONG");
        var children=List.of(
            Map.<String,Object>of("bac_tay_nghe",3,"chuyen_mon_chinh","API"),
            Map.<String,Object>of("vai_tro_ho_tro","TO_CAT","don_gia_ngay_cong",300000,"phu_cap_doc_hai",100000),
            Map.<String,Object>of("luong_co_ban",8000000,"ty_le_hoa_hong_chuyen",0.02,"nguong_loi_cho_phep",2),
            Map.<String,Object>of("luong_co_ban",9000000,"he_so_luong",1,"so_nguoi_phu_thuoc",0,"chuc_danh","API"));
        for(int i=0;i<4;i++){
            Map<String,Object> body=new LinkedHashMap<>();
            body.put("ma_nv","API_NV"+i);body.put("ma_don_vi",i==1?"TEST_HT":i==3?"API_VP":"TEST_CM01");
            body.put("ho_ten","Nhân viên API "+i);body.put("ngay_sinh","1990-01-01");body.put("gioi_tinh","NAM");
            body.put("so_cccd","00000000009"+i);body.put("so_dien_thoai","000000009"+i);body.put("ngay_vao_lam","2026-12-01");
            body.put("loai_nhan_vien",kinds.get(i));body.put("trang_thai","DANG_LAM");body.put("chi_tiet",children.get(i));
            var created=success(call(hr,"POST","/api/v1/employees",body,null),201);
            assertEquals(kinds.get(i),created.get("loai_nhan_vien").asText());
            assertEquals(children.get(i).size(),created.get("chi_tiet").size());
        }
        var account=success(call(admin,"POST","/api/v1/accounts",Map.of("ten_dang_nhap","api_employee","password","MayMac@Test2026!","vai_tro","NHAN_VIEN","ma_nv","API_NV3","trang_thai_hoat_dong",true),null),201);
        assertFalse(account.has("password"));assertFalse(account.has("mat_khau_hash"));
        assertTrue(db.queryForObject("select mat_khau_hash like '$2%' from tai_khoan where ten_dang_nhap='api_employee'",Boolean.class));
        var target=success(call(admin,"GET","/api/v1/accounts",null,null),200);
        JsonNode original=null;for(var item:target)if(item.get("ten_dang_nhap").asText().equals("test_nhanvien"))original=item;
        assertNotNull(original);
        var existing=login("test_nhanvien");
        var locked=success(call(admin,"PUT","/api/v1/accounts/"+original.get("id"),Map.of("trang_thai_hoat_dong",false),original.get("_version").asText()),200);
        assertEquals(401,call(existing,"GET","/api/v1/auth/session",null,null).getResponse().getStatus());
        var bootstrap=mvc.perform(get("/api/v1/auth/csrf").secure(true)).andReturn();
        String token=json.readTree(bootstrap.getResponse().getContentAsString(StandardCharsets.UTF_8)).get("csrf_token").asText();
        assertEquals(401,mvc.perform(post("/api/v1/auth/login").secure(true).session((MockHttpSession)bootstrap.getRequest().getSession(false)).header("X-CSRF-TOKEN",token)
            .contentType("application/json").content("{\"username\":\"test_nhanvien\",\"password\":\"MayMac@Test2026!\"}")).andReturn().getResponse().getStatus());
        success(call(admin,"PUT","/api/v1/accounts/"+original.get("id"),Map.of("trang_thai_hoat_dong",true),locked.get("_version").asText()),200);
        login("test_nhanvien");
    }
    @Test @Order(5)
    void productionReinspectionNeverCountsTwice()throws Exception{
        var tt=login("test_totruong");var kcs=login("test_kcs");
        var body=Map.<String,Object>of("ma_nv","TEST_CN01","ma_cong_doan","TEST_CD01","ma_don_vi","TEST_CM01","ngay_lam_viec","2026-12-22","so_luong_nhap",100);
        var slip=success(call(tt,"POST","/api/v1/productionSlips",body,null),201);String id=slip.get("ma_phieu").asText();
        var invalid=new LinkedHashMap<>(body);invalid.put("ma_nv","TEST_CN02");invalid.put("ma_don_vi","TEST_CM02");
        assertEquals(403,call(tt,"POST","/api/v1/productionSlips",invalid,null).getResponse().getStatus());
        slip=success(call(tt,"PUT","/api/v1/productionSlips/"+id,Map.of("trang_thai","CHO_KCS"),slip.get("_version").asText()),200);
        assertEquals(400,call(kcs,"PUT","/api/v1/productionSlips/"+id,Map.of("so_luong_dat",90,"so_luong_sua_lai",5,"so_luong_hong",4,"trang_thai","TRA_LAI_SUA"),slip.get("_version").asText()).getResponse().getStatus());
        slip=success(call(kcs,"PUT","/api/v1/productionSlips/"+id,Map.of("so_luong_dat",90,"so_luong_sua_lai",5,"so_luong_hong",5,"trang_thai","TRA_LAI_SUA"),slip.get("_version").asText()),200);
        slip=success(call(tt,"PUT","/api/v1/productionSlips/"+id,Map.of("trang_thai","CHO_KCS"),slip.get("_version").asText()),200);
        String oldVersion=slip.get("_version").asText();
        slip=success(call(kcs,"PUT","/api/v1/productionSlips/"+id,Map.of("so_luong_dat",95,"so_luong_sua_lai",0,"so_luong_hong",5,"trang_thai","DA_XAC_NHAN"),oldVersion),200);
        assertEquals("DA_XAC_NHAN",slip.get("trang_thai").asText());
        assertEquals(409,call(kcs,"PUT","/api/v1/productionSlips/"+id,Map.of("trang_thai","DA_XAC_NHAN"),oldVersion).getResponse().getStatus());
        assertEquals(95,db.queryForObject("select so_luong_dat from phieu_san_luong where ma_phieu=?::integer",Integer.class,id));
        assertEquals(1,db.queryForObject("select count(*) from phieu_san_luong where ma_phieu=?::integer",Integer.class,id));
    }
    @Test @Order(6)
    void requestsAttendanceAndPeriodLocks()throws Exception{
        var employee=login("test_nhanvien");var hr=login("test_hr");var tt=login("test_totruong");var admin=login("test_admin");
        var request=success(call(employee,"POST","/api/v1/requests",Map.of("ma_nv","TEST_CN01","loai_don","NGHI_PHEP_NAM","tu_thoi_gian","2026-12-23T08:00","den_thoi_gian","2026-12-23T17:00","ly_do","Kiểm thử API"),null),201);
        var approved=success(call(admin,"PUT","/api/v1/requests/"+request.get("ma_don"),Map.of("trang_thai","DA_DUYET"),request.get("_version").asText()),200);
        assertEquals("DA_DUYET",approved.get("trang_thai").asText());
        assertNotNull(db.queryForObject("select nguoi_duyet_tai_khoan from don_tu where ma_don=?::integer",Integer.class,request.get("ma_don").asText()));
        var ownRequests=success(call(tt,"GET","/api/v1/requests",null,null),200);
        for(var row:ownRequests)if(row.get("ma_nv").asText().equals("TEST_TT01")&&row.get("trang_thai").asText().equals("CHO_DUYET"))
            assertEquals(403,call(tt,"PUT","/api/v1/requests/"+row.get("ma_don"),Map.of("trang_thai","DA_DUYET"),row.get("_version").asText()).getResponse().getStatus());
        var body=Map.<String,Object>of("ma_nv","TEST_CN01","ma_ca","TEST_CA_NGAY","ngay_cham_cong","2026-12-22","so_cong_ghi_nhan",1,"so_gio_ot",0,"he_so_ot",1,"trang_thai_cong","DU_CONG","ghi_chu","API");
        var attendance=success(call(hr,"POST","/api/v1/attendance",body,null),201);
        assertEquals(409,call(hr,"POST","/api/v1/attendance",body,null).getResponse().getStatus());
        assertEquals(403,call(employee,"POST","/api/v1/attendance",body,null).getResponse().getStatus());
        var lock=success(call(hr,"GET","/api/v1/attendanceLocks/TEST_2026_12",null,null),200);
        lock=success(call(hr,"PUT","/api/v1/attendanceLocks/TEST_2026_12",Map.of("locked",true),lock.get("_version").asText()),200);
        assertEquals(409,call(hr,"PUT","/api/v1/attendance/"+attendance.get("id"),Map.of("so_cong_ghi_nhan",0),attendance.get("_version").asText()).getResponse().getStatus());
        assertEquals(409,call(hr,"DELETE","/api/v1/attendance/"+attendance.get("id"),null,attendance.get("_version").asText()).getResponse().getStatus());
        success(call(hr,"PUT","/api/v1/attendanceLocks/TEST_2026_12",Map.of("locked",false),lock.get("_version").asText()),200);
    }
    @Test @Order(7)
    void workspaceFifteenPagesAndSixRoles()throws Exception{
        var allowed=Map.of(
            "test_admin",Set.of("dashboard","accounts","departments","employees","allowances","products","production","kcs","attendance","requests","payroll-periods","payroll","payslips","reports"),
            "test_hr",Set.of("dashboard","departments","employees","allowances","attendance","requests","payslips","reports","profile"),
            "test_ketoan",Set.of("dashboard","products","requests","payroll-periods","payroll","payslips","reports","profile"),
            "test_totruong",Set.of("dashboard","production","attendance","requests","payslips","reports","profile"),
            "test_kcs",Set.of("dashboard","kcs","requests","payslips","profile"),
            "test_nhanvien",Set.of("dashboard","requests","payslips","profile"));
        for(var entry:allowed.entrySet()){
            var client=login(entry.getKey());
            for(String page:List.of("dashboard","accounts","departments","employees","allowances","products","production","kcs","attendance","requests","payroll-periods","payroll","payslips","reports","profile")){
                var result=call(client,"GET","/api/v1/workspace?page="+page,null,null);
                assertEquals(entry.getValue().contains(page)?200:403,result.getResponse().getStatus(),entry.getKey()+"/"+page);
                assertFalse(result.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("mat_khau_hash"));
            }
        }
    }

    @Test @Order(8)
    void catalogInspectionIsReadOnlyAndDoesNotExposeBusinessRows()throws Exception{
        var folder=Files.createTempDirectory("maymac-catalog-");
        try(var source=getClass().getResourceAsStream("/CheckDatabase.java")){
            assertNotNull(source);Files.copy(source,folder.resolve("CheckDatabase.java"));
        }
        String java=Path.of(System.getProperty("java.home"),"bin","java.exe").toString();
        if(!Files.exists(Path.of(java)))java=Path.of(System.getProperty("java.home"),"bin","java").toString();
        String driver=Path.of(org.postgresql.Driver.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        Files.copy(Path.of(driver),folder.resolve("postgresql.jar"));
        driver="postgresql.jar"; // Classpath tương đối tránh lỗi argv đường dẫn có dấu trên JDK Windows.
        var process=new ProcessBuilder(java,"-Xmx96m","-cp",driver,"CheckDatabase.java","--catalog").directory(folder.toFile()).redirectErrorStream(true);
        process.environment().put("SPRING_DATASOURCE_URL","jdbc:postgresql://127.0.0.1:55432/"+database);
        process.environment().put("SPRING_DATASOURCE_USERNAME","payroll_backend");
        process.environment().put("SPRING_DATASOURCE_PASSWORD",password);
        var running=process.start();String output=new String(running.getInputStream().readAllBytes(),StandardCharsets.UTF_8);
        assertEquals(0,running.waitFor(),output);
        assertTrue(output.contains("READ_ONLY\ton"));
        assertTrue(output.contains("TABLE\ttai_khoan\ttrue"));
        assertTrue(output.contains("COLUMN\tky_luong\tnguon_du_lieu\ttext"));
        assertTrue(output.contains("PRIVILEGE\ttai_khoan\tanon\tfalse\tfalse\tfalse\tfalse"));
        assertTrue(output.contains("POLICY\ttai_khoan\tbackend_only"));
        assertFalse(output.contains("MayMac@Test2026!"));assertFalse(output.contains(password));
        assertFalse(output.contains("test_admin"));
        process.command(java,"-Xmx96m","-cp",driver,"CheckDatabase.java","--functions");
        running=process.start();output=new String(running.getInputStream().readAllBytes(),StandardCharsets.UTF_8);
        assertEquals(0,running.waitFor(),output);assertTrue(output.contains("READ_ONLY\ton"));
        assertEquals(4,output.lines().filter(line->line.startsWith("FUNCTION_BODY\t")).count());
    }
}
