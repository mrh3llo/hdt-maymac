package com.maymac.payroll.service;

import com.maymac.payroll.security.AccountAccess;
import com.maymac.payroll.domain.entity.PhieuLuong;
import com.maymac.payroll.domain.enums.MaCauHinh;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;

@Service
@Transactional
public class PayrollWorkflow {
    private final JdbcTemplate db;private final AccountAccess access;private final WorkflowLock mutex;
    private final PayrollService payroll;private final BusinessDataService data;private final EntityManager entities;
    public PayrollWorkflow(JdbcTemplate db,AccountAccess access,WorkflowLock mutex,PayrollService payroll,BusinessDataService data,EntityManager entities){
        this.db=db;this.access=access;this.mutex=mutex;this.payroll=payroll;this.data=data;this.entities=entities;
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
    private static String text(Map<String,Object> row,String key){return Objects.toString(row.get(key),"");}
    private static BigDecimal dec(Map<String,Object> row,String key){
        Object value=row.get(key);
        if(value==null)return null;
        if(value instanceof BigDecimal b)return b;
        return new BigDecimal(value.toString());
    }
    private PayrollReconciler.Draft storedDraft(String id) {
        List<PayrollReconciler.Slip> slips=db.queryForList("""
            select ma_phieu_luong,ma_ky_luong,ma_nv,loai_nv_tai_thoi_diem,tong_thu_nhap,
                   tong_phu_cap_thuong,tong_khau_tru,luong_thuc_lanh,trang_thai
            from phieu_luong where ma_ky_luong=? order by ma_nv
            """,id).stream().map(r->new PayrollReconciler.Slip(
                text(r,"ma_phieu_luong"),text(r,"ma_ky_luong"),text(r,"ma_nv"),text(r,"loai_nv_tai_thoi_diem"),
                dec(r,"tong_thu_nhap"),dec(r,"tong_phu_cap_thuong"),dec(r,"tong_khau_tru"),
                dec(r,"luong_thuc_lanh"),text(r,"trang_thai"))).toList();
        List<PayrollReconciler.Detail> details=db.queryForList("""
            select c.ma_phieu_luong,c.ma_khoan_muc,c.nhom_khoan_muc,c.dien_giai,
                   c.so_luong_hoac_ty_le,c.don_gia,c.thanh_tien
            from chi_tiet_phieu_luong c join phieu_luong p on p.ma_phieu_luong=c.ma_phieu_luong
            where p.ma_ky_luong=? order by c.ma_phieu_luong,c.ma_khoan_muc
            """,id).stream().map(r->new PayrollReconciler.Detail(
                text(r,"ma_phieu_luong"),text(r,"ma_khoan_muc"),text(r,"nhom_khoan_muc"),
                text(r,"dien_giai"),dec(r,"so_luong_hoac_ty_le"),dec(r,"don_gia"),dec(r,"thanh_tien"))).toList();
        return new PayrollReconciler.Draft(id,slips,details);
    }
    public List<Map<String,Object>> calculate(String id,boolean confirm){
        mutex.acquire();access.current().require("ADMIN","KE_TOAN");
        db.queryForList("select ma_ky_luong from ky_luong where ma_ky_luong=? for update",id);
        prerequisites(id);
        if(db.queryForObject("select count(*) from phieu_luong where ma_ky_luong=?",Integer.class,id)>0&&!confirm)
            throw new IllegalStateException("Đã có bản nháp; cần xác nhận tính lại.");
        entities.clear();payroll.tinhLuong(id);entities.flush();
        return data.list("payslips").stream().filter(r->id.equals(r.get("ma_ky_luong"))).toList();
    }
    public void close(String id){
        mutex.acquire();access.current().require("ADMIN","KE_TOAN");
        db.queryForList("select ma_ky_luong from ky_luong where ma_ky_luong=? for update",id);
        prerequisites(id);
        var stored=storedDraft(id);
        if(stored.slips().isEmpty())
            throw new IllegalStateException("Chưa có bản nháp lương cho kỳ "+id+". Hãy tính lương và tính lại bản nháp trước khi chốt.");
        entities.clear();
        List<PhieuLuong> ketQua=payroll.tinhKetQua(id);
        if(ketQua.isEmpty())
            throw new IllegalStateException("Chưa có nhân viên đủ điều kiện để chốt kỳ "+id+". Hãy kiểm tra dữ liệu và tính lại bản nháp.");
        var expected=PayrollReconciler.fromEntities(id,ketQua);
        var differences=PayrollReconciler.compare(id,stored,expected);
        if(!differences.isEmpty()){
            String detail=String.join("; ",differences.subList(0,Math.min(5,differences.size())));
            if(differences.size()>5)detail+="; … và "+(differences.size()-5)+" khác biệt khác";
            throw new IllegalStateException("Bản nháp lương kỳ "+id+" không khớp với kết quả tính lại từ dữ liệu đầu vào hiện hành. Hãy tính lại bản nháp và rà soát trước khi chốt. Khác biệt: "+detail);
        }
        int expectedCount=expected.slips().size();
        db.execute("set constraints all immediate");
        int updated=db.update("update phieu_luong set trang_thai='DA_CHOT' where ma_ky_luong=? and trang_thai='BAN_NHAP'",id);
        if(updated!=expectedCount)throw new IllegalStateException("Số phiếu nháp thay đổi trong lúc chốt kỳ "+id+". Hãy tính lại bản nháp.");
        int closed=db.update("update ky_luong set trang_thai='DA_KHOA' where ma_ky_luong=? and trang_thai<>'DA_KHOA'",id);
        if(closed!=1)throw new IllegalStateException("Kỳ lương "+id+" đã chốt hoặc không thể chốt lại.");
    }
}
