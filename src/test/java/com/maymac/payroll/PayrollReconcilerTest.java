package com.maymac.payroll;

import com.maymac.payroll.service.PayrollReconciler;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PayrollReconcilerTest {

    static final String KY = "HAND_2026_12";
    static final List<String> CODES = List.of("T1", "T2", "T3", "T4", "T5", "T6", "T7", "T8", "T9", "K1", "K2", "K3", "K4");

    static BigDecimal money(String value) {
        return value == null ? null : new BigDecimal(value);
    }

    static PayrollReconciler.Slip slip(String maPhieu, String maNv, String loai, String thuNhap,
                                       String phuCap, String khauTru, String net, String trangThai) {
        return new PayrollReconciler.Slip(maPhieu, KY, maNv, loai, money(thuNhap), money(phuCap),
                money(khauTru), money(net), trangThai);
    }

    static PayrollReconciler.Detail detail(String maPhieu, String code, String nhom, String dienGiai,
                                           String soLuong, String donGia, String thanhTien) {
        return new PayrollReconciler.Detail(maPhieu, code, nhom, dienGiai, money(soLuong), money(donGia), money(thanhTien));
    }

    static PayrollReconciler.Draft chuan(String maNv, String loai) {
        String phieu = KY + "_" + maNv;
        var slips = new ArrayList<PayrollReconciler.Slip>();
        slips.add(slip(phieu, maNv, loai, "1000", "200", "100", "1100", "BAN_NHAP"));
        var details = new ArrayList<PayrollReconciler.Detail>();
        for (String code : CODES) {
            String nhom = code.startsWith("K") ? "KHAU_TRU" : "THU_NHAP";
            String amount = code.equals("T1") ? "100.00" : "0.00";
            details.add(detail(phieu, code, nhom, "Diễn giải " + code, "0", "0", amount));
        }
        return new PayrollReconciler.Draft(KY, slips, details);
    }

    static PayrollReconciler.Draft copy(PayrollReconciler.Draft d) {
        return new PayrollReconciler.Draft(d.maKyLuong(), new ArrayList<>(d.slips()), new ArrayList<>(d.details()));
    }

    static List<PayrollReconciler.Detail> replaceDetail(List<PayrollReconciler.Detail> details, String code,
                                                       PayrollReconciler.Detail replacement) {
        var result = new ArrayList<PayrollReconciler.Detail>();
        for (var d : details) {
            result.add(d.maKhoanMuc().equals(code) ? replacement : d);
        }
        return result;
    }

    @Test
    void identicalContentIgnoresOrderIdsTimestampAndDecimalScale() {
        var stored = chuan("NV1", "VAN_PHONG");
        var expected = chuan("NV1", "VAN_PHONG");
        // Đảo thứ tự dòng và đổi thang biểu diễn số thập phân (100.00 = 100.0000).
        List<PayrollReconciler.Detail> reverseDetails = new ArrayList<>(expected.details());
        Collections.reverse(reverseDetails);
        reverseDetails = reverseDetails.stream().map(d -> d.maKhoanMuc().equals("T1")
                ? detail(d.maPhieuLuong(), d.maKhoanMuc(), d.nhomKhoanMuc(), d.dienGiai(),
                d.soLuongHoacTyLe().toPlainString(), d.donGia().toPlainString(), "100.0000")
                : d).toList();
        var expectedReordered = new PayrollReconciler.Draft(KY,
                List.of(slip(KY + "_NV1", "NV1", "VAN_PHONG", "1000.000", "200.0", "100.00", "1100", "BAN_NHAP")),
                reverseDetails);
        assertTrue(PayrollReconciler.compare(KY, stored, expectedReordered).isEmpty());
    }

    @Test
    void changingOneItemWhileNetAndTotalsStayEqualIsDetected() {
        var stored = chuan("NV1", "VAN_PHONG");
        var expected = copy(stored);
        List<PayrollReconciler.Detail> details = new ArrayList<>(expected.details());
        details = replaceDetail(details, "T1", detail(KY + "_NV1", "T1", "THU_NHAP", "Diễn giải T1", "0", "0", "100.00"));
        // Cùng thành tiền T1=100, nhưng đổi cơ sở tính (số lượng/đơn giá) phải bị bắt.
        details = replaceDetail(details, "T2", detail(KY + "_NV1", "T2", "THU_NHAP", "Diễn giải T2", "0", "0", "0.00"));
        assertTrue(PayrollReconciler.compare(KY, stored,
                new PayrollReconciler.Draft(KY, expected.slips(), details)).isEmpty());

        var khacSoLuong = replaceDetail(stored.details(), "T3",
                detail(KY + "_NV1", "T3", "THU_NHAP", "Diễn giải T3", "5", "0", "0.00"));
        var diff = PayrollReconciler.compare(KY, stored,
                new PayrollReconciler.Draft(KY, stored.slips(), khacSoLuong));
        assertFalse(diff.isEmpty());
        assertTrue(diff.stream().anyMatch(s -> s.contains("T3") && s.contains("số lượng")));

        var khacDonGia = replaceDetail(stored.details(), "T4",
                detail(KY + "_NV1", "T4", "THU_NHAP", "Diễn giải T4", "0", "123", "0.00"));
        assertTrue(PayrollReconciler.compare(KY, stored,
                new PayrollReconciler.Draft(KY, stored.slips(), khacDonGia)).stream()
                .anyMatch(s -> s.contains("T4") && s.contains("đơn giá")));

        var khacDienGiai = replaceDetail(stored.details(), "T5",
                detail(KY + "_NV1", "T5", "THU_NHAP", "Diễn giải khác", "0", "0", "0.00"));
        assertTrue(PayrollReconciler.compare(KY, stored,
                new PayrollReconciler.Draft(KY, stored.slips(), khacDienGiai)).stream()
                .anyMatch(s -> s.contains("T5") && s.contains("diễn giải")));

        var khacNhom = replaceDetail(stored.details(), "T6",
                detail(KY + "_NV1", "T6", "KHAU_TRU", "Diễn giải T6", "0", "0", "0.00"));
        assertTrue(PayrollReconciler.compare(KY, stored,
                new PayrollReconciler.Draft(KY, stored.slips(), khacNhom)).stream()
                .anyMatch(s -> s.contains("T6") && s.contains("nhóm")));
    }

    @Test
    void differentAmountsWithSameNetAreDetected() {
        var stored = chuan("NV1", "VAN_PHONG");
        var details = replaceDetail(stored.details(), "T1",
                detail(KY + "_NV1", "T1", "THU_NHAP", "Diễn giải T1", "0", "0", "150.00"));
        details = replaceDetail(details, "T2",
                detail(KY + "_NV1", "T2", "THU_NHAP", "Diễn giải T2", "0", "0", "-50.00"));
        var expected = new PayrollReconciler.Draft(KY, stored.slips(), details);
        var diff = PayrollReconciler.compare(KY, stored, expected);
        assertTrue(diff.stream().anyMatch(s -> s.contains("T1")));
        assertTrue(diff.stream().anyMatch(s -> s.contains("T2")));
    }

    @Test
    void totalsMetadataStatusAndIdentityAreCompared() {
        var stored = chuan("NV1", "VAN_PHONG");
        var slips = List.of(slip(KY + "_NV1", "NV1", "VAN_PHONG", "1000", "200", "100", "1100.01", "BAN_NHAP"));
        assertTrue(PayrollReconciler.compare(KY, stored, new PayrollReconciler.Draft(KY, slips, stored.details())).stream()
                .anyMatch(s -> s.contains("lương thực lãnh")));
        slips = List.of(slip(KY + "_NV1", "NV1", "MAY_KHOAN", "1000", "200", "100", "1100", "BAN_NHAP"));
        assertTrue(PayrollReconciler.compare(KY, stored, new PayrollReconciler.Draft(KY, slips, stored.details())).stream()
                .anyMatch(s -> s.contains("loại nhân viên")));
        var closedStored = new PayrollReconciler.Draft(KY,
                List.of(slip(KY + "_NV1", "NV1", "VAN_PHONG", "1000", "200", "100", "1100", "DA_CHOT")), stored.details());
        assertTrue(PayrollReconciler.compare(KY, closedStored, stored).stream()
                .anyMatch(s -> s.contains("bản nháp")));
        slips = List.of(slip("KHAC_PHIEU", "NV1", "VAN_PHONG", "1000", "200", "100", "1100", "BAN_NHAP"));
        var renamedDetails = stored.details().stream().map(d -> new PayrollReconciler.Detail(
                "KHAC_PHIEU", d.maKhoanMuc(), d.nhomKhoanMuc(), d.dienGiai(),
                d.soLuongHoacTyLe(), d.donGia(), d.thanhTien())).toList();
        assertTrue(PayrollReconciler.compare(KY, stored, new PayrollReconciler.Draft(KY, slips, renamedDetails)).isEmpty());
        var wrongPeriod = new PayrollReconciler.Draft("HAND_2026_11", stored.slips(), stored.details());
        assertTrue(PayrollReconciler.compare(KY, wrongPeriod, stored).stream().anyMatch(s -> s.contains("kỳ lương")));
    }

    @Test
    void eligibleEmployeeSetAndThirteenUniqueCodesAreEnforced() {
        var stored = chuan("NV1", "VAN_PHONG");
        var extraSlip = chuan("NV2", "VAN_PHONG");
        var slips = new ArrayList<>(stored.slips());
        slips.addAll(extraSlip.slips());
        var details = new ArrayList<>(stored.details());
        details.addAll(extraSlip.details());
        var thua = PayrollReconciler.compare(KY, stored, new PayrollReconciler.Draft(KY, slips, details));
        assertTrue(thua.stream().anyMatch(s -> s.contains("thiếu phiếu nháp") && s.contains("NV2")));

        var thieu = PayrollReconciler.compare(KY,
                new PayrollReconciler.Draft(KY, slips, details), stored);
        assertTrue(thieu.stream().anyMatch(s -> s.contains("phiếu thừa") && s.contains("NV2")));

        // Thiếu T4 và trùng T1 (vẫn 13 dòng nhưng không đủ 13 mã duy nhất).
        var badDetails = new ArrayList<PayrollReconciler.Detail>();
        for (var d : stored.details()) {
            if (d.maKhoanMuc().equals("T4")) {
                badDetails.add(detail(KY + "_NV1", "T1", "THU_NHAP", "Diễn giải T1", "0", "0", "0.00"));
            } else {
                badDetails.add(d);
            }
        }
        var trung = PayrollReconciler.compare(KY, stored, new PayrollReconciler.Draft(KY, stored.slips(), badDetails));
        assertTrue(trung.stream().anyMatch(s -> s.contains("trùng") && s.contains("T1")));
        assertTrue(trung.stream().anyMatch(s -> s.contains("thiếu khoản mục T4")));

        // Đủ 13 mã nhưng có thêm dòng thứ 14 ngoài danh mục.
        var du = new ArrayList<>(stored.details());
        du.add(detail(KY + "_NV1", "T9", "THU_NHAP", "Trùng mã", "0", "0", "0.00"));
        var duMa = PayrollReconciler.compare(KY, stored, new PayrollReconciler.Draft(KY, stored.slips(), du));
        assertTrue(duMa.stream().anyMatch(s -> s.contains("14 dòng") || s.contains("trùng")));

        var ngoai = new ArrayList<>(stored.details());
        ngoai.add(detail(KY + "_NV1", "T99", "THU_NHAP", "Ngoài danh mục", "0", "0", "0.00"));
        var ngoaiMa = PayrollReconciler.compare(KY, stored, new PayrollReconciler.Draft(KY, stored.slips(), ngoai));
        assertTrue(ngoaiMa.stream().anyMatch(s -> s.contains("ngoài danh mục 13 mã") && s.contains("T99")));
    }

    @Test
    void nullAmountIsNotSilentlyEqualToZero() {
        var stored = chuan("NV1", "VAN_PHONG");
        var details = replaceDetail(stored.details(), "T7",
                detail(KY + "_NV1", "T7", "THU_NHAP", "Diễn giải T7", "0", "0", null));
        var diff = PayrollReconciler.compare(KY, stored, new PayrollReconciler.Draft(KY, stored.slips(), details));
        assertFalse(diff.isEmpty());
        assertTrue(diff.stream().anyMatch(s -> s.contains("T7")));
    }
}
