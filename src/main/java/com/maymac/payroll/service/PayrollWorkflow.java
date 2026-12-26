package com.maymac.payroll.service;

import com.maymac.payroll.security.AccountAccess;
import com.maymac.payroll.domain.enums.MaCauHinh;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;

@Service
@Transactional
public class PayrollWorkflow {
    private final JdbcTemplate db;private final AccountAccess access;private final WorkflowLock mutex;
    private final SchemaCompatibility schema;
    private final PayrollService payroll;private final BusinessDataService data;private final EntityManager entities;
    public PayrollWorkflow(JdbcTemplate db,AccountAccess access,WorkflowLock mutex,PayrollService payroll,BusinessDataService data,EntityManager entities,SchemaCompatibility schema){
        this.db=db;this.access=access;this.mutex=mutex;this.payroll=payroll;this.data=data;this.entities=entities;this.schema=schema;
    }
    private void prerequisites(String id) {
        var period=data.raw("payrollPeriods",id);
        if(BusinessDataService.text(period,"trang_thai").equals("DA_KHOA"))throw new IllegalStateException("Kỳ lương đã chốt.");
        if(!Boolean.TRUE.equals(db.queryForObject("select coalesce((select locked from khoa_bang_cong where ma_ky_luong=?),false)",Boolean.class,id)))
            throw new IllegalStateException("Phải khóa bảng công trước khi tính/chốt lương.");
        var from=period.get("ngay_bat_dau");var to=period.get("ngay_ket_thuc");
        if(db.queryForObject("select count(*) from phieu_san_luong where ngay_lam_viec between ?::date and ?::date and trang_thai in ('MOI_NHAP','CHO_KCS','TRA_LAI_SUA')",Integer.class,from,to)>0)
            throw new IllegalStateException("Còn phiếu sản lượng nháp, chờ KCS hoặc trả lại sửa.");
        if(db.queryForObject("select count(*) from don_tu where tu_thoi_gian::date<=?::date and den_thoi_gian::date>=?::date and trang_thai='CHO_DUYET'",Integer.class,to,from)>0)
            throw new IllegalStateException("Còn đơn từ chưa xử lý trong kỳ.");
        if(db.queryForObject("""
            select count(*) from nhan_vien n where n.trang_thai='DANG_LAM'
            and n.ngay_vao_lam<=?::date and not exists
            (select 1 from cham_cong c where c.ma_nv=n.ma_nv and c.ngay_cham_cong between ?::date and ?::date)
            """,Integer.class,to,from,to)>0)throw new IllegalStateException("Còn nhân viên đang làm việc chưa có dữ liệu công trong kỳ.");
        if(db.queryForObject("""
            select count(*) from cham_cong c where c.ngay_cham_cong between ?::date and ?::date and c.so_gio_ot>0
            and not exists (select 1 from don_tu d where d.ma_nv=c.ma_nv and d.loai_don='DANG_KY_OT' and d.trang_thai='DA_DUYET'
                and c.ngay_cham_cong between d.tu_thoi_gian::date and d.den_thoi_gian::date
                and extract(epoch from d.den_thoi_gian-d.tu_thoi_gian)/3600>=c.so_gio_ot)
            """,Integer.class,from,to)>0)throw new IllegalStateException("Có giờ OT chưa có đơn được duyệt phù hợp.");
        if(db.queryForObject("""
            select count(*) from cham_cong c where c.ngay_cham_cong between ?::date and ?::date and c.trang_thai_cong='NGHI_CO_PHEP'
            and not exists (select 1 from don_tu d where d.ma_nv=c.ma_nv and d.loai_don in ('NGHI_PHEP_NAM','NGHI_OM') and d.trang_thai='DA_DUYET'
                and c.ngay_cham_cong between d.tu_thoi_gian::date and d.den_thoi_gian::date)
            """,Integer.class,from,to)>0)throw new IllegalStateException("Có ngày nghỉ phép chưa có đơn được duyệt.");
        Set<String> present=new HashSet<>(db.queryForList("select ma_cau_hinh from cau_hinh_chinh_sach where ngay_ap_dung<=?::date",String.class,to));
        try{for(var field:MaCauHinh.class.getDeclaredFields())if(field.getType()==String.class&&!present.contains((String)field.get(null)))
            throw new IllegalStateException("Thiếu chính sách có hiệu lực: "+field.getName());}catch(IllegalAccessException e){throw new IllegalStateException("Không đọc được chính sách.");}
    }
    private String stamp() {
        // shortcut: dữ liệu trường học nhỏ; khi tải tăng chỉ băm các hàng đầu vào thuộc kỳ.
        List<String> tables=List.of("nhan_vien","cong_nhan_may_khoan","cong_nhan_ho_tro_kcs","to_truong_chuyen","nv_van_phong_ky_thuat",
            "nhan_vien_phu_cap","danh_muc_phu_cap","cau_hinh_chinh_sach","cham_cong","don_tu","phieu_san_luong","cong_doan_may","ma_hang","phong_ban_chuyen","khoa_bang_cong");
        String union=String.join(" union all ",tables.stream().map(t->"select '"+t+":'||to_jsonb(t)::text value from "+t+" t").toList());
        return db.queryForObject("select md5(coalesce(string_agg(value,'|' order by value),'')) from ("+union+") inputs",String.class);
    }
    public List<Map<String,Object>> calculate(String id,boolean confirm){
        mutex.acquire();access.current().require("ADMIN","KE_TOAN");schema.requirePayrollSource();
        db.queryForList("select ma_ky_luong from ky_luong where ma_ky_luong=? for update",id);
        prerequisites(id);
        if(db.queryForObject("select count(*) from phieu_luong where ma_ky_luong=?",Integer.class,id)>0&&!confirm)
            throw new IllegalStateException("Đã có bản nháp; cần xác nhận tính lại.");
        entities.clear();payroll.tinhLuong(id);entities.flush();
        db.update("update ky_luong set nguon_du_lieu=? where ma_ky_luong=?",stamp(),id);
        return data.list("payslips").stream().filter(r->id.equals(r.get("ma_ky_luong"))).toList();
    }
    public void close(String id){
        mutex.acquire();access.current().require("ADMIN","KE_TOAN");schema.requirePayrollSource();
        db.queryForList("select ma_ky_luong from ky_luong where ma_ky_luong=? for update",id);prerequisites(id);
        String previous=db.queryForObject("select nguon_du_lieu from ky_luong where ma_ky_luong=?",String.class,id);
        if(previous==null||!previous.equals(stamp()))throw new IllegalStateException("Dữ liệu đầu vào đã đổi hoặc chưa tính lương. Cần tính lại bản nháp.");
        int expected=db.queryForObject("select count(*) from nhan_vien where trang_thai<>'DA_NGHI_VIEC' and ngay_vao_lam<=(select ngay_ket_thuc from ky_luong where ma_ky_luong=?)",Integer.class,id);
        int actual=db.queryForObject("select count(*) from phieu_luong where ma_ky_luong=? and trang_thai='BAN_NHAP'",Integer.class,id);
        if(expected==0||actual!=expected)throw new IllegalStateException("Chưa có đủ phiếu nháp để chốt kỳ.");
        db.execute("set constraints all immediate");
        db.update("update phieu_luong set trang_thai='DA_CHOT' where ma_ky_luong=?",id);
        db.update("update ky_luong set trang_thai='DA_KHOA' where ma_ky_luong=?",id);
    }
}
