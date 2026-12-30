package com.maymac.payroll.service;

import com.maymac.payroll.security.AccountAccess;
import com.maymac.payroll.security.AccountAccess.Actor;
import com.maymac.payroll.domain.entity.PhieuSanLuong;
import com.maymac.payroll.domain.enums.TrangThaiPhieuSanLuong;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
@Transactional
public class BusinessDataService {
    private final JdbcTemplate db;
    private final AccountAccess access;
    private final PasswordEncoder passwords;
    private final WorkflowLock mutex;
    private final SchemaCompatibility schema;
    private final EntityManager entities;
    private final com.maymac.payroll.domain.factory.NhanVienFactory factory;
    public BusinessDataService(JdbcTemplate db,AccountAccess access,PasswordEncoder passwords,WorkflowLock mutex,EntityManager entities,com.maymac.payroll.domain.factory.NhanVienFactory factory,SchemaCompatibility schema) {
        this.db=db;this.access=access;this.passwords=passwords;this.mutex=mutex;this.entities=entities;this.factory=factory;this.schema=schema;
    }
    static final Set<String> NUMBERS=Set.of("id","ma_phieu","ma_don","locked_by","nguoi_duyet_tai_khoan","nguoi_nhap_tai_khoan","nguoi_kiem_tai_khoan","dinh_muc_san_luong_ngay","gia_tri_cu","gia_tri_moi","don_gia_mac_dinh","muc_huong_ap_dung","so_luong_dat_hang","ngan_sach_don_gia","thu_tu_cong_doan","don_gia_cong_doan","dinh_muc_ngay","he_so_kho","so_luong_nhap","so_luong_dat","so_luong_sua_lai","so_luong_hong","he_so_ca","so_cong_ghi_nhan","so_gio_ot","he_so_ot","thang","nam","so_ngay_cong_chuan","gia_tri_tham_so","luong_co_ban","he_so_luong","so_nguoi_phu_thuoc","bac_tay_nghe","don_gia_ngay_cong","phu_cap_doc_hai","ty_le_hoa_hong_chuyen","nguong_loi_cho_phep");
    static final Set<String> BOOLS=Set.of("che_do_thai_san","mien_thue_tncn","trang_thai_hoat_dong","locked");
    static String type(String f) {
        if(Set.of("id","ma_phieu","ma_don","locked_by","nguoi_duyet_tai_khoan","nguoi_nhap_tai_khoan","nguoi_kiem_tai_khoan").contains(f))return "integer";
        if(NUMBERS.contains(f))return "numeric";
        if(BOOLS.contains(f))return "boolean";
        if(Set.of("tu_thoi_gian","den_thoi_gian","ngay_duyet","locked_at","ngay_tao").contains(f))return "timestamp";
        if(f.startsWith("ngay_") || f.equals("han_giao_hang"))return "date";
        if(f.equals("gio_bat_dau")||f.equals("gio_ket_thuc"))return "time";
        return "varchar";
    }
    public static String text(Map<String,Object> m,String key){return Objects.toString(m.get(key),"");}
    public static BigDecimal number(Map<String,Object> m,String key){try{var value=new BigDecimal(text(m,key));if(Set.of("id","ma_phieu","ma_don","thang","nam","so_luong_dat_hang","thu_tu_cong_doan","dinh_muc_ngay","so_luong_nhap","so_luong_dat","so_luong_sua_lai","so_luong_hong","dinh_muc_san_luong_ngay","bac_tay_nghe","so_nguoi_phu_thuoc").contains(key))value.intValueExact();return value;}catch(Exception e){throw new IllegalArgumentException("Trường "+key+" cần là số hợp lệ.");}}
    static LocalDate day(Object value){try{return LocalDate.parse(Objects.toString(value).substring(0,10));}catch(Exception e){throw new IllegalArgumentException("Ngày không hợp lệ.");}}
    static LocalDateTime now(){return LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));}
    static ResponseStatusException missing(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy bản ghi thuộc quyền truy cập.");}
    private Map<String,Object> normalize(Map<String,Object> input){
        var row=new LinkedHashMap<String,Object>(input);
        row.replaceAll((key,value)->value instanceof java.sql.Date d?d.toLocalDate().toString():
            value instanceof java.sql.Timestamp t?t.toLocalDateTime().toString():value instanceof java.sql.Time t?t.toLocalTime().toString():value);
        return row;
    }
    Map<String,Object> raw(String name,String id) {
        var r=ResourceCatalog.get(name);
        var rows=db.queryForList("select "+String.join(",",schema.fields(r))+",xmin::text as _version from "+r.table()+" where "+r.key()+"=?::"+type(r.key()),id);
        if(rows.isEmpty())throw missing();return normalize(rows.get(0));
    }
    @Transactional(readOnly=true)
    // shortcut: dữ liệu đồ án nhỏ; khi dữ liệu lớn cần phân trang và truy vấn theo trang.
    public List<Map<String,Object>> list(String name) {
        var actor=access.current();var r=ResourceCatalog.get(name);
        if(name.equals("accounts"))actor.require("ADMIN");
        String predicate="true";List<Object> args=new ArrayList<>();
        if(Set.of("employees","attendance","productionSlips","requests","salaryHistory","employeeAllowances","payslips").contains(name)){
            if(name.equals("payslips")){
                if(!actor.is("ADMIN","KE_TOAN")){predicate="ma_nv=? and trang_thai='DA_CHOT'";args.add(actor.employee());}
            }else if(name.equals("salaryHistory")||name.equals("employeeAllowances")){
                if(!actor.is("ADMIN","HR")){predicate="ma_nv=?";args.add(actor.employee());}
            }else if(actor.is("TO_TRUONG")){
                predicate="ma_nv in (select ma_nv from nhan_vien where ma_don_vi=?)";args.add(actor.department());
            }else if(name.equals("productionSlips")&&actor.is("KCS")){
                predicate="(nguoi_kiem_kcs is null or nguoi_kiem_kcs=?)";args.add(actor.employee());
            }else if(!actor.is("ADMIN","HR","KE_TOAN")){
                predicate="ma_nv=?";args.add(actor.employee());
            }
        }
        if(name.equals("departments")&&!actor.is("ADMIN","HR","KE_TOAN")){
            predicate="ma_don_vi=?";args.add(actor.department());
        }
        var rows=db.queryForList("select "+String.join(",",schema.fields(r))+",xmin::text as _version from "+r.table()+" where "+predicate+" order by "+r.key(),args.toArray());
        List<Map<String,Object>> result=new ArrayList<>();
        for(var input:rows){
            var row=normalize(input);
            if(name.equals("employees")){
                boolean full=actor.is("ADMIN","HR")||Objects.equals(row.get("ma_nv"),actor.employee());
                if(full){
                    String table=subtype(text(row,"loai_nhan_vien"));
                    var details=db.queryForList("select "+String.join(",",subfields(text(row,"loai_nhan_vien")))+" from "+table+" where ma_nv=?",row.get("ma_nv"));
                    row.put("chi_tiet",details.isEmpty()?Map.of():normalize(details.get(0)));
                }else{
                    row.keySet().retainAll(Set.of("ma_nv","ma_don_vi","ho_ten","loai_nhan_vien","trang_thai","_version"));
                    row.put("chi_tiet",Map.of());
                }
            }
            if(name.equals("products")&&!actor.is("ADMIN","KE_TOAN"))row.keySet().retainAll(Set.of("ma_hang","ten_san_pham","trang_thai","_version"));
            if(name.equals("operations")&&!actor.is("ADMIN","KE_TOAN"))row.keySet().retainAll(Set.of("ma_cong_doan","ma_hang","ten_cong_doan","thu_tu_cong_doan","dinh_muc_ngay","_version"));
            if(name.equals("payslips")){
                var items=new LinkedHashMap<String,Object>();
                db.queryForList("select ma_khoan_muc,thanh_tien from chi_tiet_phieu_luong where ma_phieu_luong=? order by id",row.get(r.key()))
                    .forEach(item->items.put(text(item,"ma_khoan_muc"),item.get("thanh_tien")));
                row.put("items",items);
            }
            result.add(row);
        }
        return result;
    }
    public Map<String,Object> get(String name,String id) {
        var key=ResourceCatalog.get(name).key();
        return list(name).stream().filter(row->Objects.toString(row.get(key),"").equals(id)).findFirst().orElseThrow(BusinessDataService::missing);
    }
    @Transactional(readOnly=true)
    public Map<String,Object> workspace(String page){
        var a=access.current();
        var roles=switch(page){
            case "accounts" -> Set.of("ADMIN");
            case "employees","departments","allowances" -> Set.of("ADMIN","HR");
            case "products","payroll-periods","payroll" -> Set.of("ADMIN","KE_TOAN");
            case "production" -> Set.of("ADMIN","TO_TRUONG");
            case "kcs" -> Set.of("ADMIN","KCS");
            case "attendance" -> Set.of("ADMIN","HR","TO_TRUONG");
            case "reports" -> Set.of("ADMIN","HR","KE_TOAN","TO_TRUONG");
            case "profile" -> Set.of("HR","KE_TOAN","TO_TRUONG","KCS","NHAN_VIEN");
            case "dashboard","requests","payslips" -> Set.of("ADMIN","HR","KE_TOAN","TO_TRUONG","KCS","NHAN_VIEN");
            default -> throw new IllegalArgumentException("Trang không hợp lệ.");
        };
        if(!roles.contains(a.role()))throw new AccessDeniedException("Không đủ quyền.");
        var data=new LinkedHashMap<String,Object>();
        for(String name:ResourceCatalog.names())data.put(name,name.equals("accounts")&&!a.is("ADMIN")?List.of():list(name));
        return data;
    }
    private void writeRole(String name,Actor a) {
        switch(name){
            case "accounts" -> a.require("ADMIN");
            case "departments","employees","salaryHistory","allowances","employeeAllowances","shifts" -> a.require("ADMIN","HR");
            case "products","operations","policy","payrollPeriods" -> a.require("ADMIN","KE_TOAN");
            case "attendance","attendanceLocks" -> a.require("ADMIN","HR","TO_TRUONG");
            case "productionSlips" -> a.require("ADMIN","TO_TRUONG","KCS");
            case "requests" -> {}
            default -> throw new AccessDeniedException("Chỉ được thay đổi phiếu lương qua quy trình tính/chốt.");
        }
    }
    private void employeeScope(Actor actor,String employee){
        var rows=db.queryForList("select ma_don_vi from nhan_vien where ma_nv=?",employee);
        if(rows.isEmpty())throw new IllegalArgumentException("Nhân viên không tồn tại.");
        if(actor.is("TO_TRUONG")&&!Objects.equals(rows.get(0).get("ma_don_vi"),actor.department()))throw new AccessDeniedException("Nhân viên ngoài chuyền được giao.");
    }
    public void writableDate(LocalDate from,LocalDate to){
        Integer blocked=db.queryForObject("""
            select count(*) from ky_luong k left join khoa_bang_cong b using(ma_ky_luong)
            where k.ngay_bat_dau<=?::date and k.ngay_ket_thuc>=?::date
              and (k.trang_thai='DA_KHOA' or coalesce(b.locked,false))
            """,Integer.class,to.toString(),from.toString());
        if(blocked!=null&&blocked>0)throw new IllegalStateException("Bảng công hoặc kỳ lương đã khóa. Không được thay đổi đầu vào.");
    }
    private void validate(String name,Map<String,Object> row,Actor actor,Map<String,Object> old){
        switch(name){
            case "accounts" -> {
                if(!Set.of("ADMIN","HR","KE_TOAN","TO_TRUONG","KCS","NHAN_VIEN").contains(text(row,"vai_tro")))throw new IllegalArgumentException("Vai trò không hợp lệ.");
                String username=text(row,"ten_dang_nhap");
                if(!username.matches("[A-Za-z0-9_.-]{3,50}"))throw new IllegalArgumentException("Tên đăng nhập cần 3–50 ký tự chữ/số/dấu chấm/gạch dưới/gạch ngang.");
                if(actor.username().equals(old==null?"":text(old,"ten_dang_nhap"))&&
                   (!Boolean.TRUE.equals(row.get("trang_thai_hoat_dong"))||!text(row,"vai_tro").equals(actor.role())))
                    throw new IllegalStateException("Không tự khóa hoặc đổi quyền của tài khoản đang đăng nhập.");
                if(old!=null&&text(old,"vai_tro").equals("ADMIN")&&
                   (!text(row,"vai_tro").equals("ADMIN")||!Boolean.TRUE.equals(row.get("trang_thai_hoat_dong")))&&
                   db.queryForObject("select count(*) from tai_khoan where vai_tro='ADMIN' and trang_thai_hoat_dong",Integer.class)<=1)
                    throw new IllegalStateException("Phải còn ít nhất một quản trị viên hoạt động.");
            }
            case "departments" -> {
                if(text(row,"trang_thai").equals("TAM_NGUNG")&&db.queryForObject("select count(*) from nhan_vien where ma_don_vi=? and trang_thai<>'DA_NGHI_VIEC'",Integer.class,row.get("ma_don_vi"))>0)
                    throw new IllegalStateException("Đơn vị còn nhân viên đang làm việc.");
            }
            case "employees" -> {
                if(!text(row,"so_cccd").matches("[0-9]{9,12}")||!text(row,"so_dien_thoai").matches("[0-9]{9,11}"))
                    throw new IllegalArgumentException("CCCD cần 9–12 chữ số, số điện thoại cần 9–11 chữ số.");
                if(day(row.get("ngay_sinh")).isAfter(day(row.get("ngay_vao_lam"))))throw new IllegalArgumentException("Ngày sinh phải trước ngày vào làm.");
            }
            case "attendance" -> {
                employeeScope(actor,text(row,"ma_nv"));var date=day(row.get("ngay_cham_cong"));writableDate(date,date);
                if(old!=null)writableDate(day(old.get("ngay_cham_cong")),day(old.get("ngay_cham_cong")));
                var ot=number(row,"so_gio_ot");var cong=number(row,"so_cong_ghi_nhan");
                if(ot.signum()<0||ot.compareTo(BigDecimal.valueOf(24))>0||cong.signum()<0||cong.compareTo(BigDecimal.ONE)>0)
                    throw new IllegalArgumentException("Công phải từ 0 đến 1; OT phải từ 0 đến 24 giờ.");
                if(ot.signum()>0&&!Set.of("1.5","2","3").contains(number(row,"he_so_ot").stripTrailingZeros().toPlainString()))
                    throw new IllegalArgumentException("Hệ số OT cần là 1.5, 2 hoặc 3 theo loại ngày.");
                var totals=db.queryForMap("select coalesce(sum(so_cong_ghi_nhan),0) cong,coalesce(sum(so_gio_ot),0) ot from cham_cong where ma_nv=? and ngay_cham_cong=?::date and id<>?::integer",
                    row.get("ma_nv"),date.toString(),old==null?0:old.get("id"));
                if(cong.add(new BigDecimal(totals.get("cong").toString())).compareTo(BigDecimal.ONE)>0||
                   ot.add(new BigDecimal(totals.get("ot").toString())).compareTo(BigDecimal.valueOf(24))>0)
                    throw new IllegalStateException("Tổng công hoặc giờ OT trong ngày vượt giới hạn.");
            }
            case "employeeAllowances" -> {
                if(old!=null) guardAllowancePeriods(day(old.get("ngay_hieu_luc")),old.get("ngay_het_han")==null?null:day(old.get("ngay_het_han")));
                LocalDate hieuLuc=day(row.get("ngay_hieu_luc"));
                LocalDate hetHan=row.get("ngay_het_han")==null?null:day(row.get("ngay_het_han"));
                if(hetHan!=null&&!hetHan.isAfter(hieuLuc))
                    throw new IllegalArgumentException("Ngày hết hạn phải sau ngày hiệu lực.");
                guardAllowancePeriods(hieuLuc,hetHan);
                Integer overlaps=db.queryForObject("""
                    select count(*) from nhan_vien_phu_cap where ma_nv=? and ma_phu_cap=? and id<>?::integer
                    and ngay_hieu_luc<=coalesce(?::date,'infinity'::date)
                    and coalesce(ngay_het_han,'infinity'::date)>=?::date and trang_thai<>'TAM_DUNG'
                    """,Integer.class,row.get("ma_nv"),row.get("ma_phu_cap"),old==null?0:old.get("id"),row.get("ngay_het_han"),row.get("ngay_hieu_luc"));
                if(overlaps>0&&!text(row,"trang_thai").equals("TAM_DUNG"))throw new IllegalStateException("Khoảng hiệu lực phụ cấp bị chồng lấn.");
                if(text(row,"trang_thai").equals("DANG_HUONG") && db.queryForObject("select count(*) from nhan_vien_phu_cap where ma_nv=? and ma_phu_cap=? and trang_thai='DANG_HUONG' and id<>?::integer",Integer.class,row.get("ma_nv"),row.get("ma_phu_cap"),old==null?0:old.get("id"))>0)
                    throw new IllegalStateException("Schema đóng băng chỉ cho phép một phân bổ DANG_HUONG cho mỗi nhân viên/loại phụ cấp, kể cả các kỳ không chồng lấn. Không tự ghi đè phân bổ cũ; cần phương án chuyển kỳ được duyệt.");
            }
            case "payrollPeriods" -> {
                if(old!=null&&text(old,"trang_thai").equals("DA_KHOA"))throw new IllegalStateException("Kỳ đã chốt không được sửa.");
                if(text(row,"trang_thai").equals("DA_KHOA"))throw new IllegalStateException("Chỉ được chốt qua endpoint /close.");
                if(number(row,"so_ngay_cong_chuan").signum()<=0)throw new IllegalArgumentException("Ngày công chuẩn phải lớn hơn 0.");
            }
            case "salaryHistory" -> {
                row.put("nguoi_duyet",actor.employee());
                if(schema.accountAudit("lich_su_thay_doi_luong","nguoi_duyet_tai_khoan",actor.employee()))row.put("nguoi_duyet_tai_khoan",actor.id());
            }
        }
    }
    /**
     * Phụ cấp phải phủ trọn kỳ lương: không bắt đầu/kết thúc giữa kỳ (không chia tỷ lệ),
     * thay đổi hiệu lực từ đầu kỳ sau; không ghi đè kỳ đã khóa/chốt.
     */
    private void guardAllowancePeriods(LocalDate hieuLuc,LocalDate hetHan){
        var periods=db.queryForList("""
            select k.ma_ky_luong,k.ngay_bat_dau,k.ngay_ket_thuc,
                   (k.trang_thai='DA_KHOA' or coalesce(b.locked,false)) as khoa
            from ky_luong k left join khoa_bang_cong b using(ma_ky_luong)
            order by k.ngay_bat_dau
            """);
        for(var p:periods){
            LocalDate start=day(p.get("ngay_bat_dau"));LocalDate end=day(p.get("ngay_ket_thuc"));String ma=text(p,"ma_ky_luong");
            boolean overlaps=!hieuLuc.isAfter(end)&&(hetHan==null||!hetHan.isBefore(start));
            if(!overlaps)continue;
            if(Boolean.TRUE.equals(p.get("khoa")))
                throw new IllegalStateException("Phụ cấp thuộc kỳ lương "+ma+" đã khóa/chốt; không được thay đổi. Hãy tạo hiệu lực mới từ kỳ sau.");
            if(hieuLuc.isAfter(start))
                throw new IllegalArgumentException("Ngày hiệu lực phụ cấp phải từ đầu kỳ lương "+ma+" ("+start+") trở về trước hoặc bắt đầu từ kỳ sau; không chia tỷ lệ giữa kỳ.");
            if(hetHan!=null&&hetHan.isBefore(end))
                throw new IllegalArgumentException("Ngày hết hạn phụ cấp không được rơi giữa kỳ lương "+ma+" (kết thúc "+end+"); không chia tỷ lệ giữa kỳ. Hãy đặt hết hạn trùng hoặc sau ngày kết thúc kỳ.");
        }
    }
    private Map<String,Object> clean(String name,Map<String,Object> body,boolean create) {
        var r=ResourceCatalog.get(name);var result=new LinkedHashMap<String,Object>();
        Set<String> special=name.equals("employees")?Set.of("chi_tiet"):name.equals("accounts")?Set.of("password"):Set.of();
        for(var entry:body.entrySet()){
            String f=entry.getKey();
            if(f.equals("_version") || Set.of("nguoi_duyet","ngay_duyet","nguoi_duyet_tai_khoan","nguoi_nhap","nguoi_kiem_kcs","locked_at","locked_by").contains(f))continue;
            if(!r.fields().contains(f)&&!special.contains(f))throw new IllegalArgumentException("Trường không được phép: "+f);
            if(f.equals(r.key())&&r.generated())throw new IllegalArgumentException("Không tự đặt mã bản ghi.");
            if(special.contains(f))continue;
            if(f.equals(r.key())&&!r.generated()&&!Objects.toString(entry.getValue(),"").matches("[A-Za-z0-9_.-]{1,50}"))throw new IllegalArgumentException("Mã chỉ gồm chữ, số, gạch dưới, gạch ngang hoặc dấu chấm.");
            if(name.equals("attendance")&&f.equals("ghi_chu")&&!schema.has("cham_cong","ghi_chu")){
                if(entry.getValue()!=null&&!Objects.toString(entry.getValue()).isBlank())throw new IllegalStateException("CSDL hiện tại chưa hỗ trợ ghi chú công; nội dung chưa được lưu.");
                continue;
            }
            Object value=entry.getValue();
            if(value!=null){
                if(BOOLS.contains(f)){if(!(value instanceof Boolean))throw new IllegalArgumentException("Trường "+f+" cần true/false.");}
                else if(NUMBERS.contains(f)){value=number(body,f);if(((BigDecimal)value).signum()<0)throw new IllegalArgumentException("Trường "+f+" không được âm.");}
                else{if(!(value instanceof String))throw new IllegalArgumentException("Trường "+f+" cần chuỗi.");if(((String)value).length()>255)throw new IllegalArgumentException("Trường "+f+" quá dài.");
                    try { switch(type(f)){case "date"->LocalDate.parse((String)value);case "timestamp"->LocalDateTime.parse((String)value);case "time"->LocalTime.parse((String)value);default->{}} } catch(Exception e){throw new IllegalArgumentException("Trường "+f+" sai định dạng ngày/giờ.");}
                }
            }
            result.put(f,value);
        }
        if(create){
            if(!r.generated()&&(result.get(r.key())==null||text(result,r.key()).isBlank()))throw new IllegalArgumentException("Thiếu mã "+r.key());
            for(String f:r.required())if(result.get(f)==null||text(result,f).isBlank())throw new IllegalArgumentException("Thiếu trường "+f);
        }
        return result;
    }
    private String insert(String name,Map<String,Object> row) {
        var r=ResourceCatalog.get(name);var cols=new ArrayList<>(row.keySet());
        var sql="insert into "+r.table()+" ("+String.join(",",cols)+") values ("+String.join(",",cols.stream().map(f->"?::"+type(f)).toList())+") returning "+r.key();
        return Objects.toString(db.queryForObject(sql,Object.class,cols.stream().map(row::get).toArray()));
    }
    private void update(String name,String id,Map<String,Object> fields){
        var r=ResourceCatalog.get(name);fields.remove(r.key());fields.remove("_version");
        if(fields.isEmpty())return;
        var cols=new ArrayList<>(fields.keySet());var args=new ArrayList<>(cols.stream().map(fields::get).toList());args.add(id);
        db.update("update "+r.table()+" set "+String.join(",",cols.stream().map(f->f+"=?::"+type(f)).toList())+" where "+r.key()+"=?::"+type(r.key()),args.toArray());
    }
    private void version(Map<String,Object> old,String etag) {
        if(etag==null||etag.isBlank())throw new ResponseStatusException(HttpStatus.PRECONDITION_REQUIRED,"Thiếu phiên bản bản ghi. Hãy tải lại dữ liệu.");
        if(!etag.replace("\"","").equals(text(old,"_version")))throw new IllegalStateException("Bản ghi đã thay đổi. Hãy tải lại trước khi lưu.");
    }
    public Map<String,Object> create(String name,Map<String,Object> body){
        mutex.acquire();var actor=access.current();writeRole(name,actor);
        if(name.equals("productionSlips")&&actor.is("KCS"))throw new AccessDeniedException("KCS không được tạo sản lượng.");
        if(name.equals("payslips"))throw new AccessDeniedException("Chỉ tạo qua tính lương.");
        var row=clean(name,body,true);
        if(name.equals("accounts"))row.putIfAbsent("trang_thai_hoat_dong",true);
        if(Set.of("departments","employees","allowances","employeeAllowances","products","payrollPeriods").contains(name))row.putIfAbsent("trang_thai",
            switch(name){case "employees"->"DANG_LAM";case "employeeAllowances"->"DANG_HUONG";case "products"->"DANG_SAN_XUAT";case "payrollPeriods"->"DANG_MO";default->"HOAT_DONG";});
        if(name.equals("requests")){
            if(actor.employee()==null||!Objects.equals(row.get("ma_nv"),actor.employee()))throw new AccessDeniedException("Chỉ gửi đơn của chính mình.");
            row.put("trang_thai","CHO_DUYET");row.remove("nguoi_duyet");row.remove("ngay_duyet");row.remove("nguoi_duyet_tai_khoan");
            if(db.queryForObject("select count(*) from don_tu where ma_nv=? and loai_don=? and tu_thoi_gian=?::timestamp and den_thoi_gian=?::timestamp and trang_thai='CHO_DUYET'",Integer.class,row.get("ma_nv"),row.get("loai_don"),row.get("tu_thoi_gian"),row.get("den_thoi_gian"))>0)throw new IllegalStateException("Đơn trùng với yêu cầu đang chờ.");
            checkRequestDate(row);writableDate(day(row.get("tu_thoi_gian")),day(row.get("den_thoi_gian")));
        }
        if(name.equals("productionSlips")){
            actor.require("ADMIN","TO_TRUONG");employeeScope(actor,text(row,"ma_nv"));
            
            var employee=db.queryForMap("select ma_don_vi,loai_nhan_vien from nhan_vien where ma_nv=?",row.get("ma_nv"));
            if(!Objects.equals(employee.get("ma_don_vi"),row.get("ma_don_vi"))||!employee.get("loai_nhan_vien").equals("MAY_KHOAN"))throw new IllegalArgumentException("Chọn công nhân may đúng chuyền.");
            writableDate(day(row.get("ngay_lam_viec")),day(row.get("ngay_lam_viec")));
            row.put("nguoi_nhap",actor.employee());if(schema.accountAudit("phieu_san_luong","nguoi_nhap_tai_khoan",actor.employee()))row.put("nguoi_nhap_tai_khoan",actor.id());row.put("trang_thai","MOI_NHAP");row.put("so_luong_dat",0);row.put("so_luong_sua_lai",0);row.put("so_luong_hong",0);row.put("nguoi_kiem_kcs",null);
        }
        if(name.equals("attendanceLocks"))throw new AccessDeniedException("Dùng cập nhật khóa công theo kỳ đã có.");
        validate(name,row,actor,null);
        if(name.equals("employees"))return newEmployee(row,body.get("chi_tiet"));
        if(name.equals("accounts"))row.put("mat_khau_hash",encodedPassword(body.get("password")));
        String id=insert(name,row);

        if(name.equals("payrollPeriods"))db.update("insert into khoa_bang_cong(ma_ky_luong,locked) values (?,false)",id);
        return get(name,id);
    }
    public Map<String,Object> change(String name,String id,Map<String,Object> body,String etag){
        mutex.acquire();var actor=access.current();writeRole(name,actor);
        var old=get(name,id);version(old,etag);
        var values=clean(name,body,false);
        if(values.containsKey(ResourceCatalog.get(name).key())&&!Objects.toString(values.get(ResourceCatalog.get(name).key())).equals(id))
            throw new IllegalArgumentException("Không được đổi mã định danh.");
        var merged=new LinkedHashMap<>(old);merged.putAll(values);merged.remove("chi_tiet");merged.remove("items");
        if(name.equals("productionSlips")){production(old,merged,values,actor);return get(name,id);}
        if(name.equals("requests")){request(old,merged,values,actor);return get(name,id);}
        if(name.equals("attendanceLocks")){
            actor.require("ADMIN","HR");var period=raw("payrollPeriods",id);
            if(text(period,"trang_thai").equals("DA_KHOA"))throw new IllegalStateException("Kỳ đã chốt không được mở khóa công.");
            if(!Boolean.TRUE.equals(merged.get("locked"))&&db.queryForObject("select count(*) from phieu_luong where ma_ky_luong=?",Integer.class,id)>0)
                throw new IllegalStateException("Đã có bản nháp lương, không mở khóa công ngoài quy trình.");
            merged.put("locked_at",Boolean.TRUE.equals(merged.get("locked"))?now().toString():null);
            merged.put("locked_by",Boolean.TRUE.equals(merged.get("locked"))?actor.id():null);
        }
        validate(name,merged,actor,old);
        var write=new LinkedHashMap<String,Object>();
        for(String f:ResourceCatalog.get(name).fields())if(merged.containsKey(f))write.put(f,merged.get(f));
        update(name,id,write);
        if(name.equals("accounts"))password(id,body.get("password"),false);
        if(name.equals("employees")&&(body.containsKey("chi_tiet")||!text(old,"loai_nhan_vien").equals(text(merged,"loai_nhan_vien"))))employeeDetails(id,old,body.get("chi_tiet"),merged);
        return get(name,id);
    }
    public void delete(String name,String id,String etag){
        mutex.acquire();var actor=access.current();writeRole(name,actor);var old=get(name,id);version(old,etag);
        if(!Set.of("operations","employeeAllowances","attendance").contains(name))throw new IllegalStateException("Giữ lịch sử: dùng đổi trạng thái thay vì xóa bản ghi này.");
        if(name.equals("employeeAllowances")){
            if(db.queryForObject("select count(*) from phieu_luong where ma_nv=? and trang_thai='DA_CHOT'",Integer.class,old.get("ma_nv"))>0)throw new IllegalStateException("Phụ cấp gắn lịch sử lương; dùng cập nhật trạng thái thay vì xóa.");
            guardAllowancePeriods(day(old.get("ngay_hieu_luc")),old.get("ngay_het_han")==null?null:day(old.get("ngay_het_han")));
        }
        if(name.equals("attendance"))writableDate(day(old.get("ngay_cham_cong")),day(old.get("ngay_cham_cong")));
        var r=ResourceCatalog.get(name);db.update("delete from "+r.table()+" where "+r.key()+"=?::"+type(r.key()),id);
    }
    private void password(String id,Object value,boolean required) {
        if(value==null){if(required)throw new IllegalArgumentException("Cần mật khẩu cho tài khoản mới.");return;}
        if(!(value instanceof String raw)||raw.length()<12||raw.getBytes(StandardCharsets.UTF_8).length>72)throw new IllegalArgumentException("Mật khẩu cần ít nhất 12 ký tự và tối đa 72 byte UTF-8.");
        db.update("update tai_khoan set mat_khau_hash=? where id=?::integer",passwords.encode(raw),id);
    }
    private Map<String,Object> newEmployee(Map<String,Object> row,Object details) {
        if(!(details instanceof Map<?,?> child)||!child.keySet().equals(new HashSet<>(subfields(text(row,"loai_nhan_vien")))))
            throw new IllegalArgumentException("Thiếu hoặc thừa chi tiết nhóm nhân viên.");
        var detail=new LinkedHashMap<String,Object>();
        child.forEach((k,v)->detail.put(Objects.toString(k),v));
        for(String f:subfields(text(row,"loai_nhan_vien")))if(NUMBERS.contains(f)&&number(detail,f).signum()<0)
            throw new IllegalArgumentException("Chi tiết số không được âm.");
        var entity=factory.taoMoi(com.maymac.payroll.domain.enums.LoaiNhanVien.valueOf(text(row,"loai_nhan_vien")),text(row,"ma_nv"),
                entities.getReference(com.maymac.payroll.domain.entity.PhongBanChuyen.class,text(row,"ma_don_vi")));
        entity.setHoTen(text(row,"ho_ten"));entity.setNgaySinh(day(row.get("ngay_sinh")));
        entity.setGioiTinh(com.maymac.payroll.domain.enums.GioiTinh.valueOf(text(row,"gioi_tinh")));
        entity.setSoCccd(text(row,"so_cccd"));entity.setSoDienThoai(text(row,"so_dien_thoai"));entity.setNgayVaoLam(day(row.get("ngay_vao_lam")));
        entity.setTrangThai(com.maymac.payroll.domain.enums.TrangThaiNhanVien.valueOf(text(row,"trang_thai")));
        entity.setCheDoThaiSan(Boolean.TRUE.equals(row.get("che_do_thai_san")));
        if(entity instanceof com.maymac.payroll.domain.entity.CongNhanMayKhoan nv){
            nv.setBacTayNghe(number(detail,"bac_tay_nghe").intValueExact());nv.setChuyenMonChinh(text(detail,"chuyen_mon_chinh"));
        }else if(entity instanceof com.maymac.payroll.domain.entity.CongNhanHoTroKCS nv){
            nv.setVaiTroHoTro(com.maymac.payroll.domain.enums.VaiTroHoTro.valueOf(text(detail,"vai_tro_ho_tro")));
            nv.setDonGiaNgayCong(number(detail,"don_gia_ngay_cong"));nv.setPhuCapDocHai(number(detail,"phu_cap_doc_hai"));
        }else if(entity instanceof com.maymac.payroll.domain.entity.ToTruongChuyen nv){
            nv.setLuongCoBan(number(detail,"luong_co_ban"));nv.setTyLeHoaHongChuyen(number(detail,"ty_le_hoa_hong_chuyen"));nv.setNguongLoiChoPhep(number(detail,"nguong_loi_cho_phep"));
        }else if(entity instanceof com.maymac.payroll.domain.entity.NhanVienVanPhongKT nv){
            nv.setLuongCoBan(number(detail,"luong_co_ban"));nv.setHeSoLuong(number(detail,"he_so_luong"));
            nv.setSoNguoiPhuThuoc(number(detail,"so_nguoi_phu_thuoc").intValueExact());nv.setChucDanh(text(detail,"chuc_danh"));
        }
        entities.persist(entity);entities.flush();return get("employees",entity.getMaNv());
    }
    private String encodedPassword(Object value) {
        if(!(value instanceof String raw)||raw.length()<12||raw.getBytes(StandardCharsets.UTF_8).length>72)
            throw new IllegalArgumentException("Mật khẩu cần ít nhất 12 ký tự và tối đa 72 byte UTF-8.");
        return passwords.encode(raw);
    }
    private static String subtype(String kind){
        return switch(kind){case "MAY_KHOAN"->"cong_nhan_may_khoan";case "HO_TRO_KCS"->"cong_nhan_ho_tro_kcs";case "TO_TRUONG"->"to_truong_chuyen";case "VAN_PHONG"->"nv_van_phong_ky_thuat";default->throw new IllegalArgumentException("Nhóm nhân viên không hợp lệ.");};
    }
    private static List<String> subfields(String kind){
        return switch(kind){case "MAY_KHOAN"->List.of("bac_tay_nghe","chuyen_mon_chinh");case "HO_TRO_KCS"->List.of("vai_tro_ho_tro","don_gia_ngay_cong","phu_cap_doc_hai");case "TO_TRUONG"->List.of("luong_co_ban","ty_le_hoa_hong_chuyen","nguong_loi_cho_phep");case "VAN_PHONG"->List.of("luong_co_ban","he_so_luong","so_nguoi_phu_thuoc","chuc_danh");default->throw new IllegalArgumentException("Nhóm nhân viên không hợp lệ.");};
    }
    private void employeeDetails(String id,Map<String,Object> old,Object data,Map<String,Object> row) {
        if(!(data instanceof Map<?,?> map))throw new IllegalArgumentException("Thiếu chi tiết nhóm nhân viên.");
        String kind=text(row,"loai_nhan_vien");var fields=subfields(kind);var vals=new LinkedHashMap<String,Object>();
        for(var e:map.entrySet()){
            String key=Objects.toString(e.getKey());if(!fields.contains(key))throw new IllegalArgumentException("Trường chi tiết không được phép: "+key);
            vals.put(key,NUMBERS.contains(key)?number((Map)map,key):e.getValue());
        }
        if(!vals.keySet().containsAll(fields))throw new IllegalArgumentException("Thiếu trường chi tiết nhóm nhân viên.");
        if(old!=null&&!text(old,"loai_nhan_vien").equals(kind)&&
           db.queryForObject("select (select count(*) from phieu_luong where ma_nv=?)+(select count(*) from cham_cong where ma_nv=?)+(select count(*) from phieu_san_luong where ma_nv=?)",Integer.class,id,id,id)>0)
            throw new IllegalStateException("Hồ sơ đã có lịch sử, không đổi nhóm lương trực tiếp.");
        if(old!=null&&old.get("chi_tiet") instanceof Map<?,?> before){
            for(String f:List.of("luong_co_ban","don_gia_ngay_cong","bac_tay_nghe","phu_cap_doc_hai")){
                if(before.get(f)!=null&&vals.get(f)!=null&&new BigDecimal(before.get(f).toString()).compareTo(new BigDecimal(vals.get(f).toString()))!=0){
                    String type=switch(f){case "luong_co_ban"->"LUONG_CO_BAN";case "don_gia_ngay_cong"->"DON_GIA_NGAY";case "bac_tay_nghe"->"BAC_TAY_NGHE";default->"MUC_PHU_CAP";};
                    var actor=access.current();
                    var history=new LinkedHashMap<String,Object>();
                    history.put("ma_nv",id);history.put("loai_dieu_chinh",type);history.put("gia_tri_cu",before.get(f));history.put("gia_tri_moi",vals.get(f));
                    history.put("ngay_hieu_luc",now().toLocalDate().toString());history.put("ly_do","Cập nhật hồ sơ qua API");history.put("nguoi_duyet",actor.employee());
                    if(schema.accountAudit("lich_su_thay_doi_luong","nguoi_duyet_tai_khoan",actor.employee()))history.put("nguoi_duyet_tai_khoan",actor.id());
                    insert("salaryHistory",history);
                }
            }
        }
        if(old!=null)db.update("delete from "+subtype(text(old,"loai_nhan_vien"))+" where ma_nv=?",id);
        var args=new ArrayList<Object>();args.add(id);fields.forEach(f->args.add(vals.get(f)));
        db.update("insert into "+subtype(kind)+" (ma_nv,"+String.join(",",fields)+") values (?,"+String.join(",",fields.stream().map(f->"?::"+type(f)).toList())+")",args.toArray());
        entities.clear();
    }
    private void checkRequestDate(Map<String,Object> row){
        try{if(!LocalDateTime.parse(text(row,"tu_thoi_gian")).isBefore(LocalDateTime.parse(text(row,"den_thoi_gian"))))throw new IllegalArgumentException();}
        catch(Exception e){throw new IllegalArgumentException("Khoảng thời gian đơn không hợp lệ.");}
    }
    private void request(Map<String,Object> old,Map<String,Object> merged,Map<String,Object> values,Actor actor){
        if(!text(old,"trang_thai").equals("CHO_DUYET"))throw new IllegalStateException("Chỉ xử lý đơn đang chờ.");
        String next=text(merged,"trang_thai");
        writableDate(day(old.get("tu_thoi_gian")),day(old.get("den_thoi_gian")));
        if(next.equals("DA_HUY")){
            if(!Objects.equals(old.get("ma_nv"),actor.employee()))throw new AccessDeniedException("Chỉ hủy đơn của chính mình.");
            if(values.size()!=1)throw new IllegalArgumentException("Chỉ gửi trạng thái hủy.");
            update("requests",text(old,"ma_don"),new LinkedHashMap<>(Map.of("trang_thai","DA_HUY")));return;
        }
        actor.require("ADMIN","HR","TO_TRUONG");employeeScope(actor,text(old,"ma_nv"));
        if(Objects.equals(old.get("ma_nv"),actor.employee()))throw new AccessDeniedException("Không tự duyệt đơn.");
        if(!Set.of("DA_DUYET","TU_CHOI").contains(next))throw new IllegalStateException("Chỉ duyệt hoặc từ chối đơn chờ.");
        if(values.keySet().stream().anyMatch(k->!Set.of("trang_thai","nguoi_duyet","ngay_duyet").contains(k)))throw new IllegalArgumentException("Không sửa nội dung khi duyệt đơn.");
        var data=new LinkedHashMap<String,Object>();data.put("trang_thai",next);data.put("nguoi_duyet",actor.employee());if(schema.accountAudit("don_tu","nguoi_duyet_tai_khoan",actor.employee()))data.put("nguoi_duyet_tai_khoan",actor.id());data.put("ngay_duyet",now().toString());
        update("requests",text(old,"ma_don"),data);
    }
    private void production(Map<String,Object> old,Map<String,Object> row,Map<String,Object> values,Actor actor){
        writableDate(day(old.get("ngay_lam_viec")),day(old.get("ngay_lam_viec")));
        String state=text(old,"trang_thai"),next=text(row,"trang_thai");String id=text(old,"ma_phieu");
        if(state.equals("DA_XAC_NHAN"))throw new IllegalStateException("Phiếu đã nghiệm thu không được sửa.");
        if(state.equals("CHO_KCS")){
            actor.require("ADMIN","KCS");
            
            if(old.get("nguoi_kiem_kcs")!=null&&!Objects.equals(old.get("nguoi_kiem_kcs"),actor.employee())&&!actor.is("ADMIN"))throw new AccessDeniedException("Phiếu được giao cho KCS khác.");
            if(values.keySet().stream().anyMatch(k->!Set.of("so_luong_dat","so_luong_sua_lai","so_luong_hong","trang_thai","nguoi_kiem_kcs","ghi_chu_kcs").contains(k)))throw new IllegalArgumentException("KCS không sửa số lượng nhập hoặc thông tin gốc.");
            int dat=number(row,"so_luong_dat").intValueExact(),sua=number(row,"so_luong_sua_lai").intValueExact(),hong=number(row,"so_luong_hong").intValueExact();
            if(dat<0||sua<0||hong<0||(long)dat+sua+hong!=number(old,"so_luong_nhap").longValueExact())throw new IllegalArgumentException("Đạt + sửa + hỏng phải bằng số lượng nhập.");
            String expected=sua>0?"TRA_LAI_SUA":"DA_XAC_NHAN";
            if(!next.equals(expected))throw new IllegalArgumentException("Trạng thái KCS không khớp số hàng cần sửa.");
            var p=entities.find(PhieuSanLuong.class,Integer.valueOf(id));
            if(schema.accountAudit("phieu_san_luong","nguoi_kiem_tai_khoan",actor.employee()))db.update("update phieu_san_luong set nguoi_kiem_tai_khoan=? where ma_phieu=?::integer",actor.id(),id);
            var reviewer=actor.employee()==null?null:entities.find(com.maymac.payroll.domain.entity.NhanVien.class,actor.employee());
            p.xacNhanKcs(reviewer,dat,sua,hong);p.setGhiChuKcs(text(row,"ghi_chu_kcs"));entities.flush();entities.clear();
            return;
        }
        actor.require("ADMIN","TO_TRUONG");employeeScope(actor,text(old,"ma_nv"));
        if(next.equals("CHO_KCS")){
            if(values.keySet().stream().anyMatch(k->!Set.of("trang_thai","ghi_chu_kcs").contains(k)))throw new IllegalArgumentException("Không sửa dữ liệu khi gửi kiểm định.");
            var p=entities.find(PhieuSanLuong.class,Integer.valueOf(id));
            if(state.equals("MOI_NHAP"))p.chuyenGiaoKcs();else p.nopLai();
            entities.flush();entities.clear();return;
        }
        if(!state.equals("MOI_NHAP")||!next.equals("MOI_NHAP"))throw new IllegalStateException("Chỉ sửa nội dung phiếu nháp hoặc gửi lại KCS.");
        if(values.keySet().stream().anyMatch(k->!Set.of("ma_nv","ma_cong_doan","ma_don_vi","ngay_lam_viec","so_luong_nhap","trang_thai").contains(k)))throw new IllegalArgumentException("Không sửa kết quả kiểm định.");
        employeeScope(actor,text(row,"ma_nv"));
        var employee=db.queryForMap("select ma_don_vi,loai_nhan_vien from nhan_vien where ma_nv=?",row.get("ma_nv"));
        if(!Objects.equals(employee.get("ma_don_vi"),row.get("ma_don_vi"))||!employee.get("loai_nhan_vien").equals("MAY_KHOAN"))throw new IllegalArgumentException("Chọn công nhân đúng chuyền.");
        writableDate(day(row.get("ngay_lam_viec")),day(row.get("ngay_lam_viec")));
        update("productionSlips",id,new LinkedHashMap<>(values));
    }
}
