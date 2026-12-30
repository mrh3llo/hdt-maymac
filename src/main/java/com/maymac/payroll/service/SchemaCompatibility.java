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
    /**
     * Trên schema live đóng băng, audit người nhập/duyệt yêu cầu hồ sơ nhân viên hợp lệ.
     * Tài khoản không gắn hồ sơ nhân viên (thường là ADMIN hệ thống) không được thực hiện
     * thao tác cần actor nhân viên trên schema live đóng băng; không giả mạo hay thay bằng username.
     */
    public boolean accountAudit(String table,String column,String employee){
        if (has(table,column)) return true; // Chỉ schema lịch sử giàu cột hỗ trợ audit tài khoản.
        if(employee==null||employee.isBlank())
            throw new IllegalStateException("Tài khoản này chưa gắn hồ sơ nhân viên (ma_nv) nên không thể thực hiện thao tác cần người nhập/duyệt là nhân viên. Vui lòng dùng tài khoản HR/Tổ trưởng/KCS có hồ sơ nhân viên.");
        return has(table,column);
    }
    public Map<String,Boolean> capabilities(){return Map.of("attendance_notes",has("cham_cong","ghi_chu"));}
}
