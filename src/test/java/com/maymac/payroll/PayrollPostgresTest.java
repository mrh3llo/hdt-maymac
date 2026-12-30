package com.maymac.payroll;

import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import com.maymac.payroll.domain.enums.MaCauHinh;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest @AutoConfigureMockMvc
@ActiveProfiles("frozen-payroll-test")
@EnabledIfSystemProperty(named="maymac.postgres.tests",matches="true")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PayrollPostgresTest extends ApiTestSupport {
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry)throws Exception{
        ApiTestSupport.databaseFrozen(registry,false);
    }
    @BeforeAll void scenario()throws Exception{
        db.update("insert into phong_ban_chuyen(ma_don_vi,ten_don_vi,loai_don_vi) values ('WF_LINE','Chuyền scenario','CHUYEN_MAY'),('WF_VP','Văn phòng scenario','VAN_PHONG')");
        for(String id:List.of("HR","KT","KCS","TT","CN","HO")){
            String kind=id.equals("TT")?"TO_TRUONG":id.equals("CN")?"MAY_KHOAN":id.equals("HO")?"HO_TRO_KCS":"VAN_PHONG";
            db.update("insert into nhan_vien(ma_nv,ma_don_vi,ho_ten,ngay_sinh,gioi_tinh,so_cccd,so_dien_thoai,ngay_vao_lam,loai_nhan_vien,trang_thai) values (?,?,?,'1990-01-01','NAM',?,'0000000000','2020-01-01',?,?)",
                "WF_"+id,kind.equals("VAN_PHONG")?"WF_VP":"WF_LINE","Scenario "+id,"WF_CCCD_"+id,kind,id.equals("HO")?"DA_NGHI_VIEC":"DANG_LAM");
            switch(kind){
                case "VAN_PHONG" -> db.update("insert into nv_van_phong_ky_thuat(ma_nv,luong_co_ban,he_so_luong,chuc_danh) values (?,2600000,1,'Scenario')","WF_"+id);
                case "TO_TRUONG" -> db.update("insert into to_truong_chuyen(ma_nv,luong_co_ban,ty_le_hoa_hong_chuyen) values (?,2600000,0.02)","WF_"+id);
                case "MAY_KHOAN" -> db.update("insert into cong_nhan_may_khoan(ma_nv,bac_tay_nghe) values (?,5)","WF_"+id);
                default -> db.update("insert into cong_nhan_ho_tro_kcs(ma_nv,vai_tro_ho_tro,don_gia_ngay_cong) values (?,'KCS',300000)","WF_"+id);
            }
        }
        String hash=new BCryptPasswordEncoder(12).encode("MayMac@Test2026!");
        for(var entry:Map.of("admin","ADMIN","hr","HR","kt","KE_TOAN","tt","TO_TRUONG","kcs","KCS","cn","NHAN_VIEN").entrySet())
            db.update("insert into tai_khoan(ma_nv,ten_dang_nhap,mat_khau_hash,vai_tro) values (?,?,?,?)",
                entry.getKey().equals("admin")?null:"WF_"+entry.getKey().toUpperCase(),"wf_"+entry.getKey(),hash,entry.getValue());
        Map<String,String> params=Map.of("TY_LE_BHXH_NLD","0.105","GIAM_TRU_BAN_THAN","11000000","GIAM_TRU_NGUOI_PHU_THUOC","4400000","LUONG_DONG_BHXH_TOI_THIEU","1000000","TY_LE_THUONG_VUOT_DINH_MUC","1.1","NGUONG_DI_TRE","3");
        for(var f:MaCauHinh.class.getDeclaredFields())if(f.getType()==String.class){
            String key=(String)f.get(null);String value=params.getOrDefault(key,"0");
            db.update("insert into cau_hinh_chinh_sach values (?,?,?::numeric,?,'2026-01-01')",key,key,value,key.startsWith("TY_LE")?"PHAN_TRAM":"VND");
        }
        db.update("insert into ca_lam_viec values ('WF_CA','Ca scenario','08:00','17:00',1)");
        // Chỉ là đầu vào scenario cô lập; không dùng fixture phiếu tháng 11.
        for(int day=1;day<=2;day++)db.update("insert into cham_cong(ma_nv,ma_ca,ngay_cham_cong,so_cong_ghi_nhan,so_gio_ot,he_so_ot,trang_thai_cong) values ('WF_HO','WF_CA',?::date,1,0,1,'DU_CONG')","2026-12-0"+day);
    }
    @Test void decemberWorkflowConcurrencyRollbackAndFinalization()throws Exception{
        var hr=login("wf_hr");var kt=login("wf_kt");var tt=login("wf_tt");var kcs=login("wf_kcs");var employee=login("wf_cn");
        success(call(kt,"POST","/api/v1/payrollPeriods",Map.of("ma_ky_luong","WF_2026_12","thang",12,"nam",2026,"ngay_bat_dau","2026-12-01","ngay_ket_thuc","2026-12-31","so_ngay_cong_chuan",26,"trang_thai","DANG_MO"),null),201);
        success(call(kt,"POST","/api/v1/products",Map.of("ma_hang","WF_ITEM","ten_san_pham","Scenario","khach_hang","Hư cấu","so_luong_dat_hang",100,"ngan_sach_don_gia",2000,"ngay_bat_dau","2026-12-01","han_giao_hang","2026-12-31"),null),201);
        success(call(kt,"POST","/api/v1/operations",Map.of("ma_cong_doan","WF_OP","ma_hang","WF_ITEM","ten_cong_doan","Scenario","thu_tu_cong_doan",1,"don_gia_cong_doan",1000,"dinh_muc_ngay",100,"he_so_kho",1),null),201);
        for(var item:Map.of("PC_THAM_NIEN",200000,"TC_DI_LAI",300000,"TC_AN_UONG",30000).entrySet()){
            success(call(hr,"POST","/api/v1/allowances",Map.of("ma_phu_cap",item.getKey(),"ten_phu_cap",item.getKey(),"phuong_thuc_tinh",item.getKey().equals("TC_AN_UONG")?"THEO_NGAY_CONG":"CO_DINH_THANG","don_gia_mac_dinh",item.getValue(),"mien_thue_tncn",item.getKey().equals("TC_AN_UONG")),null),201);
            for(String id:List.of("WF_HR","WF_KT","WF_KCS","WF_TT","WF_CN"))
                success(call(hr,"POST","/api/v1/employeeAllowances",Map.of("ma_nv",id,"ma_phu_cap",item.getKey(),"muc_huong_ap_dung",item.getValue(),"ngay_hieu_luc","2026-01-01","trang_thai","DANG_HUONG"),null),201);
        }
        for(String id:List.of("WF_HR","WF_KT","WF_KCS","WF_TT","WF_CN"))for(int day=1;day<=2;day++)
            success(call(hr,"POST","/api/v1/attendance",Map.of("ma_nv",id,"ma_ca","WF_CA","ngay_cham_cong","2026-12-0"+day,"so_cong_ghi_nhan",1,"so_gio_ot",0,"he_so_ot",1,"trang_thai_cong","DU_CONG"),null),201);
        var slip=success(call(tt,"POST","/api/v1/productionSlips",Map.of("ma_nv","WF_CN","ma_cong_doan","WF_OP","ma_don_vi","WF_LINE","ngay_lam_viec","2026-12-01","so_luong_nhap",100),null),201);
        slip=success(call(tt,"PUT","/api/v1/productionSlips/"+slip.get("ma_phieu"),Map.of("trang_thai","CHO_KCS"),slip.get("_version").asText()),200);
        assertEquals(409,call(kt,"POST","/api/v1/payrollPeriods/WF_2026_12/calculate",null,null).getResponse().getStatus());
        slip=success(call(kcs,"PUT","/api/v1/productionSlips/"+slip.get("ma_phieu"),Map.of("so_luong_dat",100,"so_luong_sua_lai",0,"so_luong_hong",0,"trang_thai","DA_XAC_NHAN"),slip.get("_version").asText()),200);
        var request=success(call(employee,"POST","/api/v1/requests",Map.of("ma_nv","WF_CN","loai_don","NGHI_PHEP_NAM","tu_thoi_gian","2026-12-03T08:00","den_thoi_gian","2026-12-03T17:00","ly_do","Scenario"),null),201);
        success(call(hr,"PUT","/api/v1/requests/"+request.get("ma_don"),Map.of("trang_thai","DA_DUYET"),request.get("_version").asText()),200);
        success(call(hr,"POST","/api/v1/attendance",Map.of("ma_nv","WF_CN","ma_ca","WF_CA","ngay_cham_cong","2026-12-03","so_cong_ghi_nhan",0,"so_gio_ot",0,"he_so_ot",1,"trang_thai_cong","NGHI_CO_PHEP"),null),201);
        var lock=success(call(hr,"GET","/api/v1/attendanceLocks/WF_2026_12",null,null),200);
        success(call(hr,"PUT","/api/v1/attendanceLocks/WF_2026_12",Map.of("locked",true),lock.get("_version").asText()),200);
        db.update("update phieu_san_luong set trang_thai='MOI_NHAP' where ma_phieu=?",slip.get("ma_phieu").asInt());
        var draftBlocked=call(kt,"POST","/api/v1/payrollPeriods/WF_2026_12/calculate",null,null);
        assertEquals(409,draftBlocked.getResponse().getStatus());
        assertTrue(draftBlocked.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8).contains("nháp"));
        db.update("update phieu_san_luong set trang_thai='DA_XAC_NHAN' where ma_phieu=?",slip.get("ma_phieu").asInt());
        var kt2=login("wf_kt");
        var workers=Executors.newFixedThreadPool(2);
        try{
            var one=workers.submit(()->call(kt,"POST","/api/v1/payrollPeriods/WF_2026_12/calculate",null,null).getResponse().getStatus());
            var two=workers.submit(()->call(kt2,"POST","/api/v1/payrollPeriods/WF_2026_12/calculate",null,null).getResponse().getStatus());
            assertEquals(Set.of(200,409),Set.of(one.get(30,TimeUnit.SECONDS),two.get(30,TimeUnit.SECONDS)));
        }finally{workers.shutdownNow();}
        assertEquals(5,db.queryForObject("select count(*) from phieu_luong",Integer.class));
        assertEquals(65,db.queryForObject("select count(*) from chi_tiet_phieu_luong",Integer.class));
        // Oracle tính tay: VP 200000+560000-273000; TT thêm 2000; CN 100000+560000-105000.
        for(String id:List.of("WF_HR","WF_KT","WF_KCS"))
            assertEquals(0,new java.math.BigDecimal("487000").compareTo(db.queryForObject("select luong_thuc_lanh from phieu_luong where ma_nv=?",java.math.BigDecimal.class,id)));
        assertEquals(0,new java.math.BigDecimal("489000").compareTo(db.queryForObject("select luong_thuc_lanh from phieu_luong where ma_nv='WF_TT'",java.math.BigDecimal.class)));
        assertEquals(0,new java.math.BigDecimal("555000").compareTo(db.queryForObject("select luong_thuc_lanh from phieu_luong where ma_nv='WF_CN'",java.math.BigDecimal.class)));
        success(call(kt,"POST","/api/v1/payrollPeriods/WF_2026_12/calculate",Map.of("confirm",true),null),200);
        assertEquals(5,db.queryForObject("select count(*) from phieu_luong",Integer.class));
        // Đổi tập đủ điều kiện sau nháp: thêm WF_HO (Hỗ trợ/KCS) đang làm → tính lại có 6 phiếu, T4=0 vì Q=100<D=1000.
        db.update("update nhan_vien set trang_thai='DANG_LAM' where ma_nv='WF_HO'");
        success(call(kt,"POST","/api/v1/payrollPeriods/WF_2026_12/calculate",Map.of("confirm",true),null),200);
        assertEquals(6,db.queryForObject("select count(*) from phieu_luong",Integer.class));
        assertEquals(78,db.queryForObject("select count(*) from chi_tiet_phieu_luong",Integer.class));
        assertEquals(0,new java.math.BigDecimal("495000").compareTo(db.queryForObject("select luong_thuc_lanh from phieu_luong where ma_nv='WF_HO'",java.math.BigDecimal.class)));
        // Trả WF_HO về nghỉ việc: bản nháp 6 phiếu không còn khớp → chốt bị từ chối và bản nháp giữ nguyên.
        db.update("update nhan_vien set trang_thai='DA_NGHI_VIEC' where ma_nv='WF_HO'");
        var staleSet=call(kt,"POST","/api/v1/payrollPeriods/WF_2026_12/close",null,null);
        assertEquals(409,staleSet.getResponse().getStatus());
        String staleSetBody=staleSet.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(staleSetBody.contains("WF_HO")&&staleSetBody.contains("tính lại"));
        assertEquals(6,db.queryForObject("select count(*) from phieu_luong where trang_thai='BAN_NHAP'",Integer.class));
        assertEquals(0,db.queryForObject("select count(*) from phieu_luong where trang_thai='DA_CHOT'",Integer.class));
        success(call(kt,"POST","/api/v1/payrollPeriods/WF_2026_12/calculate",Map.of("confirm",true),null),200);
        assertEquals(5,db.queryForObject("select count(*) from phieu_luong",Integer.class));
        // Đổi chính sách sau nháp làm output khác (K1) → chốt 409, bản nháp không bị âm thầm thay số.
        var policy=success(call(kt,"GET","/api/v1/policy/TY_LE_BHXH_NLD",null,null),200);
        success(call(kt,"PUT","/api/v1/policy/TY_LE_BHXH_NLD",Map.of("gia_tri_tham_so",0.12),policy.get("_version").asText()),200);
        var stalePolicy=call(kt,"POST","/api/v1/payrollPeriods/WF_2026_12/close",null,null);
        assertEquals(409,stalePolicy.getResponse().getStatus());
        assertTrue(stalePolicy.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8).contains("K1"));
        assertEquals(0,new java.math.BigDecimal("105000").compareTo(db.queryForObject("select thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong='WF_2026_12_WF_CN' and ma_khoan_muc='K1'",java.math.BigDecimal.class)));
        assertEquals(5,db.queryForObject("select count(*) from phieu_luong where trang_thai='BAN_NHAP'",Integer.class));
        success(call(kt,"POST","/api/v1/payrollPeriods/WF_2026_12/calculate",Map.of("confirm",true),null),200);
        assertEquals(0,new java.math.BigDecimal("540000").compareTo(db.queryForObject("select luong_thuc_lanh from phieu_luong where ma_nv='WF_CN'",java.math.BigDecimal.class)));
        // Trả chính sách về giá trị gốc rồi tính lại để kiểm tra oracle và luồng chốt.
        policy=success(call(kt,"GET","/api/v1/policy/TY_LE_BHXH_NLD",null,null),200);
        success(call(kt,"PUT","/api/v1/policy/TY_LE_BHXH_NLD",Map.of("gia_tri_tham_so",0.105),policy.get("_version").asText()),200);
        success(call(kt,"POST","/api/v1/payrollPeriods/WF_2026_12/calculate",Map.of("confirm",true),null),200);
        assertEquals(0,new java.math.BigDecimal("555000").compareTo(db.queryForObject("select luong_thuc_lanh from phieu_luong where ma_nv='WF_CN'",java.math.BigDecimal.class)));
        workers=Executors.newFixedThreadPool(2);
        try{
            var one=workers.submit(()->call(kt,"POST","/api/v1/payrollPeriods/WF_2026_12/close",null,null).getResponse().getStatus());
            var two=workers.submit(()->call(kt2,"POST","/api/v1/payrollPeriods/WF_2026_12/close",null,null).getResponse().getStatus());
            assertEquals(Set.of(204,409),Set.of(one.get(30,TimeUnit.SECONDS),two.get(30,TimeUnit.SECONDS)));
        }finally{workers.shutdownNow();}
        assertEquals(5,db.queryForObject("select count(*) from phieu_luong where trang_thai='DA_CHOT'",Integer.class));
        assertThrows(org.springframework.dao.DataAccessException.class,()->db.update("update chi_tiet_phieu_luong set thanh_tien=0 where ma_khoan_muc='T1'"));
        assertEquals(409,call(kt,"POST","/api/v1/payrollPeriods/WF_2026_12/calculate",Map.of("confirm",true),null).getResponse().getStatus());
        var own=success(call(employee,"GET","/api/v1/payslips",null,null),200);
        assertEquals(1,own.size());assertEquals("WF_CN",own.get(0).get("ma_nv").asText());assertEquals(13,own.get(0).get("items").size());
        assertEquals(404,call(employee,"GET","/api/v1/payslips/WF_2026_12_WF_KT",null,null).getResponse().getStatus());
    }
}
