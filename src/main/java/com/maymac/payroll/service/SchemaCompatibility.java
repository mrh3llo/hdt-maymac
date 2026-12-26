package com.maymac.payroll.service;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Chỉ đọc khả năng schema đóng băng; không tạo/sửa đối tượng hoặc quyền DB. */
@Component
public class SchemaCompatibility {
    private final Set<String> columns;
    private static final Set<String> OPTIONAL=Set.of("cham_cong.ghi_chu","don_tu.nguoi_duyet_tai_khoan");
    public SchemaCompatibility(JdbcTemplate db){
        columns=new HashSet<>(db.queryForList("select table_name||'.'||column_name from information_schema.columns where table_schema='public'",String.class));
    }
    public boolean has(String table,String column){return columns.contains(table+"."+column);}
    public List<String> fields(ResourceCatalog.Resource resource){
        return resource.fields().stream().filter(f->!OPTIONAL.contains(resource.table()+"."+f)||has(resource.table(),f)).toList();
    }
    public boolean accountAudit(String table,String column,String employee){
        if(has(table,column))return true;
        if(employee==null)throw new IllegalStateException("CSDL hiện tại yêu cầu người nhập/duyệt có hồ sơ nhân viên. Tài khoản này chưa thể thực hiện thao tác đó.");
        return false;
    }
    public void requirePayrollSource(){
        if(!has("ky_luong","nguon_du_lieu"))throw new IllegalStateException("CSDL hiện tại chưa hỗ trợ kiểm soát nguồn bản nháp; chức năng tính/chốt lương tạm khóa. Vui lòng liên hệ quản trị.");
    }
    public Map<String,Boolean> capabilities(){return Map.of("attendance_notes",has("cham_cong","ghi_chu"),"payroll_source_persistent",has("ky_luong","nguon_du_lieu"));}
}
