package com.maymac.payroll;

import com.maymac.payroll.domain.entity.*;
import com.maymac.payroll.domain.enums.*;
import com.maymac.payroll.domain.template.*;
import com.maymac.payroll.domain.strategy.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PayrollNumbersTest {
    static final LocalDate DAY=LocalDate.of(2026,12,1);
    BigDecimal money(String value){return new BigDecimal(value);}
    void equal(String expected,BigDecimal actual){assertEquals(0,money(expected).compareTo(actual),actual.toPlainString());}
    KyLuongContext context(List<PhieuSanLuong> production){return context(production,null);}
    KyLuongContext context(List<PhieuSanLuong> production,T4Parameters t4){
        var period=new KyLuong();period.setMaKyLuong("HAND_12");period.setNgayBatDau(DAY);period.setNgayKetThuc(DAY.withDayOfMonth(31));period.setSoNgayCongChuan(money("26"));
        var params=new HashMap<String,BigDecimal>();
        params.put(MaCauHinh.TY_LE_BHXH,money("0.105"));params.put(MaCauHinh.GIAM_TRU_BAN_THAN,money("11000000"));
        params.put(MaCauHinh.GIAM_TRU_NGUOI_PHU_THUOC,money("4400000"));params.put(MaCauHinh.LUONG_DONG_BHXH_TOI_THIEU,money("1000000"));
        params.put(MaCauHinh.TY_LE_THUONG_VUOT_DINH_MUC,money("1.1"));params.put(MaCauHinh.DON_GIA_BOI_THUONG_VAT_TU,money("5000"));
        var definitions = List.of("A", "B", "C").stream().map(code -> phieu(code,2,0).getCongDoanMay()).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        for (var p : production) if (definitions.stream().noneMatch(op -> op.getMaCongDoan().equals(p.getCongDoanMay().getMaCongDoan())))
            definitions.add(p.getCongDoanMay());
        return new KyLuongContext(period,params,new ProgressiveTaxStrategy(),new VuotDinhMucThuongStrategy(),production,t4,definitions);
    }
    T4Parameters t4(){return new T4Parameters("v1",money("500000"),money("1000"),"sản phẩm");}
    @Test void finalDefinitionWithoutOutputIsNotReplacedByEarlierOperationAndAmbiguityFails() {
        var onlyEarlier = context(List.of(phieu("A",1,5000)),t4());
        equal("0", support().tinhT4(onlyEarlier));
        var period = new KyLuong(); period.setMaKyLuong("HAND_12");
        period.setNgayBatDau(DAY); period.setNgayKetThuc(DAY.withDayOfMonth(31)); period.setSoNgayCongChuan(money("26"));
        var op = phieu("A",2,0).getCongDoanMay();
        var duplicate = phieu("A",2,0).getCongDoanMay(); duplicate.setMaCongDoan("OTHER_FINAL");
        var ambiguous = new KyLuongContext(period,Map.of(),new ProgressiveTaxStrategy(),new VuotDinhMucThuongStrategy(),
                List.of(phieu("A",2,1000)),t4(),List.of(op,duplicate));
        assertTrue(assertThrows(IllegalStateException.class, ambiguous::tongSanLuongCuoiKy).getMessage().contains("không duy nhất"));
    }
    PhieuSanLuong phieu(String maHang,int thuTu,int dat,TrangThaiPhieuSanLuong trangThai){
        var hang=new MaHang();hang.setMaHang(maHang);
        var op=new CongDoanMay();op.setMaCongDoan(maHang+"_OP"+thuTu);op.setMaHang(hang);op.setThuTuCongDoan(thuTu);
        var p=new PhieuSanLuong();p.setCongDoanMay(op);p.setNgayLamViec(DAY);p.setSoLuongNhap(dat);p.setSoLuongDat(dat);p.setTrangThai(trangThai);
        return p;
    }
    PhieuSanLuong phieu(String maHang,int thuTu,int dat){return phieu(maHang,thuTu,dat,TrangThaiPhieuSanLuong.DA_XAC_NHAN);}
    CongNhanHoTroKCS support(){
        var n=new CongNhanHoTroKCS();inputs(n);n.setDonGiaNgayCong(money("300000"));n.setPhuCapDocHai(money("100000"));n.setVaiTroHoTro(VaiTroHoTro.KCS);
        return n;
    }
    void themNgayCong(NhanVien n,int tuNgay,int denNgay,TrangThaiCong trangThai){
        for(int day=tuNgay;day<=denNgay;day++){
            var c=new ChamCong();c.setNgayChamCong(DAY.withDayOfMonth(day));c.setSoCongGhiNhan(BigDecimal.ONE);
            c.setSoGioOt(BigDecimal.ZERO);c.setHeSoOt(BigDecimal.ONE);c.setTrangThaiCong(trangThai);n.getChamCongs().add(c);
        }
    }
    BigDecimal t4TrongBangLuong(NhanVien n,KyLuongContext ctx){
        return new BangLuongTemplate().tinh(n,ctx).chiTiets().stream()
                .filter(c->c.getMaKhoanMuc().equals("T4")).findFirst().orElseThrow().getThanhTien();
    }
    void inputs(NhanVien n){
        n.setMaNv("HAND");n.setNgayVaoLam(LocalDate.of(2020,1,1));n.setTrangThai(TrangThaiNhanVien.DANG_LAM);n.setCheDoThaiSan(false);
        for(int i=0;i<2;i++){var c=new ChamCong();c.setNgayChamCong(DAY.plusDays(i));c.setSoCongGhiNhan(BigDecimal.ONE);c.setSoGioOt(i==0?money("2"):BigDecimal.ZERO);c.setHeSoOt(money("1.5"));c.setTrangThaiCong(TrangThaiCong.DU_CONG);n.getChamCongs().add(c);}
        for(var item:Map.of(MaPhuCap.THAM_NIEN,"200000",MaPhuCap.DI_LAI,"300000",MaPhuCap.AN_UONG,"30000").entrySet()){
            var category=new DanhMucPhuCap();category.setMaPhuCap(item.getKey());category.setDonGiaMacDinh(money(item.getValue()));category.setMienThueTncn(item.getKey().equals(MaPhuCap.AN_UONG));
            var grant=new NhanVienPhuCap();grant.setDanhMucPhuCap(category);grant.setMucHuongApDung(money(item.getValue()));grant.setNgayHieuLuc(DAY.minusYears(1));grant.setTrangThai(TrangThaiPhuCap.DANG_HUONG);n.getPhuCaps().add(grant);
        }
    }
    @Test void officeHasHandCheckedD11AndNet(){
        var n=new NhanVienVanPhongKT();inputs(n);n.setLuongCoBan(money("2600000"));n.setHeSoLuong(BigDecimal.ONE);n.setSoNguoiPhuThuoc(0);
        var result=new BangLuongTemplate().tinh(n,context(List.of()));
        // 200000 + 37500 + 200000 + 300000 + 60000 - 273000 = 524500.
        equal("237500",result.tongThuNhap());equal("560000",result.tongPhuCapThuong());equal("273000",result.tongKhauTru());equal("524500",result.luongThucLanh());
        assertEquals(13,result.chiTiets().stream().map(ChiTietPhieuLuong::getMaKhoanMuc).distinct().count());
    }
    @Test void pieceworkerCombinesTwoSlipsWithoutDoubleCounting(){
        var n=new CongNhanMayKhoan();inputs(n);n.setBacTayNghe(5);
        var op=new CongDoanMay();op.setMaCongDoan("HAND_CD");op.setDonGiaCongDoan(money("1000"));op.setHeSoKho(money("1.2"));op.setDinhMucNgay(100);
        for(int i=0;i<2;i++){var p=new PhieuSanLuong();p.setCongDoanMay(op);p.setNgayLamViec(DAY);p.setSoLuongNhap(i==0?82:60);p.setSoLuongDat(i==0?80:60);p.setSoLuongHong(i==0?2:0);p.setSoLuongSuaLai(0);p.setTrangThai(TrangThaiPhieuSanLuong.DA_XAC_NHAN);n.getPhieuSanLuongs().add(p);}
        var result=new BangLuongTemplate().tinh(n,context(n.getPhieuSanLuongs()));
        // T2=140*1000*1.2; T5=(140-100)*1000*0.5; K1=105000; K2=10000.
        equal("188000",result.tongThuNhap());equal("560000",result.tongPhuCapThuong());equal("115000",result.tongKhauTru());equal("633000",result.luongThucLanh());
    }
    @Test void leaderCommissionUsesConfirmedLineOnly(){
        var n=new ToTruongChuyen();inputs(n);n.setLuongCoBan(money("2600000"));n.setTyLeHoaHongChuyen(money("0.02"));n.setNguongLoiChoPhep(money("2"));
        var line=new PhongBanChuyen();line.setMaDonVi("HAND_LINE");n.setDonVi(line);
        var op=new CongDoanMay();op.setDonGiaCongDoan(money("1000"));op.setHeSoKho(money("1.2"));
        var p=new PhieuSanLuong();p.setDonVi(line);p.setCongDoanMay(op);p.setSoLuongNhap(120);p.setSoLuongDat(120);p.setSoLuongSuaLai(0);p.setSoLuongHong(0);p.setTrangThai(TrangThaiPhieuSanLuong.DA_XAC_NHAN);
        var result=new BangLuongTemplate().tinh(n,context(List.of(p)));
        equal("202400",result.tongThuNhap());equal("560000",result.tongPhuCapThuong());equal("273000",result.tongKhauTru());equal("489400",result.luongThucLanh());
    }
    @Test void supportComponentsAreKeptAndT4IsComputedFromFactoryOutput(){
        var n=support();
        var ctx=context(List.of(),t4());
        equal("600000",n.tinhT1(ctx));equal("112500",n.tinhT3(ctx));equal("0",n.tinhT9(ctx));
        n.setVaiTroHoTro(VaiTroHoTro.TO_CAT);equal("100000",n.tinhT9(ctx));
        // Q=0 < D=1000 nên T4=0 nhưng không còn chặn cả bảng lương.
        var result=new BangLuongTemplate().tinh(n,ctx);
        equal("0",t4TrongBangLuong(n,ctx));
        assertEquals(13,result.chiTiets().stream().map(ChiTietPhieuLuong::getMaKhoanMuc).distinct().count());
    }
    @Test void t4BelowTargetIsZeroAndAtOrAboveTargetPaysRatio(){
        var n=support();
        equal("0",t4TrongBangLuong(n,context(List.of(phieu("A",2,999)),t4())));
        // Q=1000=D, C=2/26: 500000 × 2/26 = 38461.538... → làm tròn 38461.54.
        equal("38461.54",t4TrongBangLuong(n,context(List.of(phieu("A",2,1000)),t4())));
        // C=13/26=0.5 → 250000.
        themNgayCong(n,3,13,TrangThaiCong.DU_CONG);
        equal("250000.00",t4TrongBangLuong(n,context(List.of(phieu("A",2,1000)),t4())));
        // C vượt chuẩn (30 > 26) bị chặn ở 1 → 500000.
        themNgayCong(n,14,31,TrangThaiCong.DU_CONG);
        equal("500000.00",t4TrongBangLuong(n,context(List.of(phieu("A",2,1000)),t4())));
    }
    @Test void t4ZeroAttendancePaysZeroAndInvalidStandardFails(){
        var n=support();n.getChamCongs().clear();
        equal("0",t4TrongBangLuong(n,context(List.of(phieu("A",2,1000)),t4())));
        n.getChamCongs().clear();n.getChamCongs().addAll(support().getChamCongs());
        var period=new KyLuong();period.setMaKyLuong("ZERO");period.setNgayBatDau(DAY);period.setNgayKetThuc(DAY.withDayOfMonth(31));period.setSoNgayCongChuan(BigDecimal.ZERO);
        var params=new HashMap<String,BigDecimal>();params.put(MaCauHinh.TY_LE_BHXH,money("0.105"));
        var ctxInvalid=new KyLuongContext(period,params,new ProgressiveTaxStrategy(),new VuotDinhMucThuongStrategy(),List.of(phieu("A",2,1000)),t4());
        var e=assertThrows(IllegalStateException.class,()->n.tinhT4(ctxInvalid));
        assertTrue(e.getMessage().contains("Ngày công chuẩn"));
    }
    @Test void t4CountsOnlyFinalOperationPerGoodsAndRecountsSameSlip(){
        var n=support();
        // Công đoạn trước có sản lượng lớn nhưng công đoạn cuối chỉ 999 < D → T4=0.
        var truoc=phieu("A",1,9999);var cuoi=phieu("A",2,999);
        equal("0",t4TrongBangLuong(n,context(List.of(truoc,cuoi),t4())));
        // Kiểm lại cùng một phiếu làm giảm số đạt → tính lại từ đầu, không cộng dồn.
        var p=phieu("A",2,1000);
        equal("38461.54",t4TrongBangLuong(n,context(List.of(p),t4())));
        p.setSoLuongDat(500);
        equal("0",t4TrongBangLuong(n,context(List.of(p),t4())));
        // Nhiều mã hàng: lấy công đoạn cuối của từng mã, bỏ công đoạn trước (A:600, B:400 ⇒ Q=1000).
        var a1=phieu("A",1,9000);var a2=phieu("A",2,600);var b1=phieu("B",1,400);var b2=phieu("B",2,400);var c2=phieu("C",2,500);
        equal("38461.54",t4TrongBangLuong(n,context(List.of(a1,a2,b1,b2,c2),t4())));
        // Phiếu trả lại sửa không được tính.
        equal("0",t4TrongBangLuong(n,context(List.of(phieu("A",2,1000,TrangThaiPhieuSanLuong.TRA_LAI_SUA)),t4())));
    }
    @Test void t4MissingOrInvalidConfigurationFailsClearly(){
        var n=support();
        var missing=assertThrows(IllegalStateException.class,()->n.tinhT4(context(List.of(phieu("A",2,1000)))));
        assertTrue(missing.getMessage().contains("Thiếu cấu hình T4"));
        assertThrows(IllegalArgumentException.class,()->new T4Parameters("v1",money("-1"),money("1000"),"sản phẩm"));
        assertThrows(IllegalArgumentException.class,()->new T4Parameters("v1",money("500000"),money("0"),"sản phẩm"));
        assertThrows(IllegalArgumentException.class,()->new T4Parameters(" ",money("500000"),money("1000"),"sản phẩm"));
        assertThrows(IllegalArgumentException.class,()->new T4Parameters("v1",money("500000"),money("1000")," "));
        assertThrows(IllegalArgumentException.class,()->new T4Parameters("v1",null,money("1000"),"sản phẩm"));
    }
    @Test void allowanceMustCoverWholePeriodWithoutOverlapOrProration(){
        var n=new NhanVienVanPhongKT();inputs(n);n.setLuongCoBan(money("2600000"));n.setHeSoLuong(BigDecimal.ONE);n.setSoNguoiPhuThuoc(0);
        var anUong=n.getPhuCaps().stream().filter(p->p.getDanhMucPhuCap().getMaPhuCap().equals(MaPhuCap.AN_UONG)).findFirst().orElseThrow();
        var ctx=context(List.of());
        // Ăn ca theo ngày công thực tế hợp lệ: 2 ngày × 30000; nghỉ có phép không tính.
        equal("60000",n.tinhT8(ctx));
        themNgayCong(n,3,3,TrangThaiCong.NGHI_CO_PHEP);equal("60000",n.tinhT8(ctx));
        themNgayCong(n,4,4,TrangThaiCong.DI_MUON);equal("90000",n.tinhT8(ctx));
        // Phụ cấp cố định tháng không chia tỷ lệ theo ngày công.
        equal("200000",n.tinhT6(ctx));
        // Open-ended phủ từ đầu kỳ vẫn hợp lệ.
        anUong.setNgayHieuLuc(DAY);anUong.setNgayHetHan(null);equal("90000",n.tinhT8(ctx));
        // Bắt đầu giữa kỳ → lỗi nêu rõ nhân viên/phụ cấp/kỳ.
        anUong.setNgayHieuLuc(DAY.plusDays(5));
        var startMid=assertThrows(IllegalStateException.class,()->n.tinhT8(ctx));
        assertTrue(startMid.getMessage().contains("HAND") && startMid.getMessage().contains("AN_UONG") && startMid.getMessage().contains("HAND_12"));
        // Kết thúc giữa kỳ → lỗi.
        anUong.setNgayHieuLuc(DAY);anUong.setNgayHetHan(DAY.plusDays(10));
        assertThrows(IllegalStateException.class,()->n.tinhT8(ctx));
        // Hết hạn đúng ngày kết thúc kỳ → hợp lệ.
        anUong.setNgayHetHan(DAY.withDayOfMonth(31));equal("90000",n.tinhT8(ctx));
        // Hai bản ghi đang hưởng chồng lấn → lỗi, không tự chọn một bản ghi.
        var trung=new NhanVienPhuCap();trung.setDanhMucPhuCap(anUong.getDanhMucPhuCap());trung.setMucHuongApDung(money("50000"));
        trung.setNgayHieuLuc(DAY);trung.setTrangThai(TrangThaiPhuCap.DANG_HUONG);n.getPhuCaps().add(trung);
        var overlap=assertThrows(IllegalStateException.class,()->n.tinhT8(ctx));
        assertTrue(overlap.getMessage().contains("chồng lấn"));
        // Bản ghi TAM_DUNG bị bỏ qua, không gây chồng lấn và không hưởng.
        n.getPhuCaps().forEach(p->{if(p.getDanhMucPhuCap().getMaPhuCap().equals(MaPhuCap.AN_UONG))p.setTrangThai(TrangThaiPhuCap.TAM_DUNG);});
        equal("0",n.tinhT8(ctx));
    }
    @Test void travelAllowanceRequiresAttendanceAndIsNotProrated(){
        var n=new NhanVienVanPhongKT();inputs(n);n.setLuongCoBan(money("2600000"));n.setHeSoLuong(BigDecimal.ONE);
        var ctx=context(List.of());
        equal("300000",n.tinhT7(ctx));
        n.getChamCongs().clear();
        equal("0",n.tinhT7(ctx));
    }
    @Test void approvedNetClampIsKept(){
        var n=new NhanVienVanPhongKT();inputs(n);n.getPhuCaps().clear();n.setLuongCoBan(money("13000000"));n.setHeSoLuong(BigDecimal.ONE);n.setSoNguoiPhuThuoc(0);
        n.getChamCongs().remove(1);n.getChamCongs().get(0).setSoGioOt(BigDecimal.ZERO);
        equal("0",new BangLuongTemplate().tinh(n,context(List.of())).luongThucLanh());
    }
}
