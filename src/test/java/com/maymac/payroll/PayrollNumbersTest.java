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
    KyLuongContext context(List<PhieuSanLuong> production){
        var period=new KyLuong();period.setMaKyLuong("HAND_12");period.setNgayBatDau(DAY);period.setNgayKetThuc(DAY.withDayOfMonth(31));period.setSoNgayCongChuan(money("26"));
        var params=new HashMap<String,BigDecimal>();
        params.put(MaCauHinh.TY_LE_BHXH,money("0.105"));params.put(MaCauHinh.GIAM_TRU_BAN_THAN,money("11000000"));
        params.put(MaCauHinh.GIAM_TRU_NGUOI_PHU_THUOC,money("4400000"));params.put(MaCauHinh.LUONG_DONG_BHXH_TOI_THIEU,money("1000000"));
        params.put(MaCauHinh.TY_LE_THUONG_VUOT_DINH_MUC,money("1.1"));params.put(MaCauHinh.DON_GIA_BOI_THUONG_VAT_TU,money("5000"));
        return new KyLuongContext(period,params,new ProgressiveTaxStrategy(),new VuotDinhMucThuongStrategy(),production);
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
    @Test void supportComponentsAreCheckedButT4RemainsExplicitlyDeferred(){
        var n=new CongNhanHoTroKCS();inputs(n);n.setDonGiaNgayCong(money("300000"));n.setPhuCapDocHai(money("100000"));n.setVaiTroHoTro(VaiTroHoTro.KCS);
        var ctx=context(List.of());equal("600000",n.tinhT1(ctx));equal("112500",n.tinhT3(ctx));equal("0",n.tinhT9(ctx));
        n.setVaiTroHoTro(VaiTroHoTro.TO_CAT);equal("100000",n.tinhT9(ctx));
        assertThrows(IllegalStateException.class,()->new BangLuongTemplate().tinh(n,ctx));
    }
    @Test void approvedNetClampIsKept(){
        var n=new NhanVienVanPhongKT();inputs(n);n.getPhuCaps().clear();n.setLuongCoBan(money("13000000"));n.setHeSoLuong(BigDecimal.ONE);n.setSoNguoiPhuThuoc(0);
        n.getChamCongs().remove(1);n.getChamCongs().get(0).setSoGioOt(BigDecimal.ZERO);
        equal("0",new BangLuongTemplate().tinh(n,context(List.of())).luongThucLanh());
    }
}
