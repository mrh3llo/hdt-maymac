package com.maymac.payroll.security;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class AccountAccess {
    private final JdbcTemplate jdbc;
    public AccountAccess(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    public record Actor(int id, String username, String role, String employee, String department, String name) {
        public boolean is(String... roles) { return Arrays.asList(roles).contains(role); }
        public void require(String... roles) { if (!is(roles)) throw new AccessDeniedException("Không đủ quyền."); }
        public Map<String,Object> dto() {
            Map<String,Object> result=new LinkedHashMap<>();
            result.put("username",username); result.put("vai_tro",role); result.put("ma_nv",employee);
            result.put("ma_don_vi",department); result.put("ho_ten",name);
            return result;
        }
    }
    public Actor find(String username) {
        var rows=jdbc.query("""
            select t.id,t.ten_dang_nhap,t.vai_tro,t.ma_nv,n.ma_don_vi,
                   coalesce(n.ho_ten,'Quản trị hệ thống') ho_ten
            from tai_khoan t left join nhan_vien n on n.ma_nv=t.ma_nv
            where t.ten_dang_nhap=? and t.trang_thai_hoat_dong
            """, (rs,i)->new Actor(rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6)),username);
        if (rows.size()!=1) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Phiên đăng nhập không còn hợp lệ.");
        return rows.get(0);
    }
    public Actor current() {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        if (auth==null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Vui lòng đăng nhập.");
        return find(auth.getName());
    }
}
