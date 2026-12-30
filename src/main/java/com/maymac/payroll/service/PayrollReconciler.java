package com.maymac.payroll.service;

import com.maymac.payroll.domain.entity.ChiTietPhieuLuong;
import com.maymac.payroll.domain.entity.PhieuLuong;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * So khớp bản nháp lương đã lưu với kết quả tính lại tại thời điểm chốt.
 * Chỉ so nội dung nghiệp vụ (tập nhân viên, loại NV/kỳ, 13 mã khoản mục duy nhất,
 * mọi số tiền/cơ sở tính và 4 tổng); bỏ qua id, thứ tự dòng và timestamp.
 * Số tiền so bằng BigDecimal.compareTo nên độ chính xác số học được giữ nguyên.
 */
public final class PayrollReconciler {

    private static final List<String> REQUIRED_CODES = List.of(
            "T1", "T2", "T3", "T4", "T5", "T6", "T7", "T8", "T9", "K1", "K2", "K3", "K4");

    public record Slip(String maPhieuLuong, String maKyLuong, String maNv, String loaiNv,
                       BigDecimal tongThuNhap, BigDecimal tongPhuCapThuong,
                       BigDecimal tongKhauTru, BigDecimal luongThucLanh, String trangThai) {}

    public record Detail(String maPhieuLuong, String maKhoanMuc, String nhomKhoanMuc,
                         String dienGiai, BigDecimal soLuongHoacTyLe,
                         BigDecimal donGia, BigDecimal thanhTien) {}

    public record Draft(String maKyLuong, List<Slip> slips, List<Detail> details) {}

    private PayrollReconciler() {}

    public static Draft fromEntities(String maKyLuong, List<PhieuLuong> phieuLuongs) {
        List<Slip> slips = new ArrayList<>();
        List<Detail> details = new ArrayList<>();
        for (PhieuLuong p : phieuLuongs) {
            slips.add(new Slip(p.getMaPhieuLuong(), p.getKyLuong() == null ? maKyLuong : p.getKyLuong().getMaKyLuong(),
                    p.getNhanVien().getMaNv(), p.getLoaiNvTaiThoiDiem() == null ? null : p.getLoaiNvTaiThoiDiem().name(),
                    p.getTongThuNhap(), p.getTongPhuCapThuong(), p.getTongKhauTru(), p.getLuongThucLanh(),
                    p.getTrangThai() == null ? null : p.getTrangThai().name()));
            for (ChiTietPhieuLuong c : p.getChiTiets()) {
                details.add(new Detail(p.getMaPhieuLuong(), c.getMaKhoanMuc(),
                        c.getNhomKhoanMuc() == null ? null : c.getNhomKhoanMuc().name(),
                        c.getDienGiai(), c.getSoLuongHoacTyLe(), c.getDonGia(), c.getThanhTien()));
            }
        }
        return new Draft(maKyLuong, slips, details);
    }

    public static List<String> compare(String maKyLuong, Draft stored, Draft expected) {
        List<String> khac = new ArrayList<>();
        if (!Objects.equals(maKyLuong, stored.maKyLuong())) {
            khac.add("kỳ lương bản nháp (" + stored.maKyLuong() + ") khác kỳ yêu cầu (" + maKyLuong + ")");
        }
        if (!Objects.equals(maKyLuong, expected.maKyLuong())) {
            khac.add("kết quả tính lại thuộc kỳ (" + expected.maKyLuong() + ") khác kỳ yêu cầu (" + maKyLuong + ")");
        }

        Map<String, Slip> storedByNv = new LinkedHashMap<>();
        for (Slip s : stored.slips()) {
            if (storedByNv.putIfAbsent(s.maNv(), s) != null) {
                khac.add("bản nháp có nhiều phiếu cho nhân viên " + s.maNv());
            }
        }
        Map<String, Slip> expectedByNv = new LinkedHashMap<>();
        for (Slip s : expected.slips()) {
            if (expectedByNv.putIfAbsent(s.maNv(), s) != null) {
                khac.add("kết quả tính lại có nhiều phiếu cho nhân viên " + s.maNv());
            }
        }
        for (String nv : expectedByNv.keySet()) {
            if (!storedByNv.containsKey(nv)) {
                khac.add("thiếu phiếu nháp cho nhân viên " + nv);
            }
        }
        for (String nv : storedByNv.keySet()) {
            if (!expectedByNv.containsKey(nv)) {
                khac.add("bản nháp có phiếu thừa cho nhân viên " + nv);
            }
        }

        Map<String, List<Detail>> storedDetailsBySlip = groupDetails(stored.details());
        Map<String, List<Detail>> expectedDetailsBySlip = groupDetails(expected.details());
        for (Map.Entry<String, List<Detail>> entry : storedDetailsBySlip.entrySet()) {
            if (stored.slips().stream().noneMatch(s -> s.maPhieuLuong().equals(entry.getKey()))) {
                khac.add("bản nháp có chi tiết thừa cho phiếu " + entry.getKey());
            }
        }

        for (Map.Entry<String, Slip> entry : expectedByNv.entrySet()) {
            Slip e = entry.getValue();
            Slip s = storedByNv.get(entry.getKey());
            if (s == null) {
                continue;
            }
            String nv = e.maNv();
            if (!Objects.equals(maKyLuong, s.maKyLuong())) {
                khac.add("kỳ lương của phiếu " + nv + " khác (" + s.maKyLuong() + ")");
            }
            if (!Objects.equals(e.loaiNv(), s.loaiNv())) {
                khac.add("loại nhân viên tại thời điểm tính của " + nv + " khác (" + s.loaiNv() + " ≠ " + e.loaiNv() + ")");
            }
            if (!Objects.equals("BAN_NHAP", s.trangThai())) {
                khac.add("phiếu " + nv + " không ở trạng thái bản nháp (" + s.trangThai() + ")");
            }
            compareMoney(khac, "tổng thu nhập của " + nv, s.tongThuNhap(), e.tongThuNhap());
            compareMoney(khac, "tổng phụ cấp/thưởng của " + nv, s.tongPhuCapThuong(), e.tongPhuCapThuong());
            compareMoney(khac, "tổng khấu trừ của " + nv, s.tongKhauTru(), e.tongKhauTru());
            compareMoney(khac, "lương thực lãnh của " + nv, s.luongThucLanh(), e.luongThucLanh());

            List<Detail> expectedDetails = expectedDetailsBySlip.getOrDefault(e.maPhieuLuong(), List.of());
            List<Detail> storedDetails = storedDetailsBySlip.getOrDefault(s.maPhieuLuong(), List.of());
            Map<String, Detail> expectedByCode = indexDetails(khac, nv, "tính lại", expectedDetails);
            Map<String, Detail> storedByCode = indexDetails(khac, nv, "bản nháp", storedDetails);
            if (storedDetails.size() != 13) {
                khac.add("phiếu " + nv + " có " + storedDetails.size() + " dòng chi tiết thay vì 13");
            }
            if (expectedDetails.size() != 13) {
                khac.add("tính lại có " + expectedDetails.size() + " dòng chi tiết cho " + nv + " thay vì 13");
            }
            for (String code : REQUIRED_CODES) {
                if (!storedByCode.containsKey(code)) {
                    khac.add("phiếu " + nv + " thiếu khoản mục " + code);
                }
                if (!expectedByCode.containsKey(code)) {
                    khac.add("tính lại thiếu khoản mục " + code + " cho " + nv);
                }
            }
            for (String code : storedByCode.keySet()) {
                if (!REQUIRED_CODES.contains(code)) {
                    khac.add("phiếu " + nv + " có khoản mục ngoài danh mục 13 mã: " + code);
                }
            }
            for (String code : expectedByCode.keySet()) {
                if (!REQUIRED_CODES.contains(code)) {
                    khac.add("tính lại có khoản mục ngoài danh mục 13 mã cho " + nv + ": " + code);
                }
            }
            for (String code : REQUIRED_CODES) {
                Detail tinhLai = expectedByCode.get(code);
                Detail banNhap = storedByCode.get(code);
                if (tinhLai == null || banNhap == null) {
                    continue;
                }
                String nhan = "khoản mục " + code + " của " + nv;
                if (!Objects.equals(tinhLai.nhomKhoanMuc(), banNhap.nhomKhoanMuc())) {
                    khac.add(nhan + " khác nhóm (" + banNhap.nhomKhoanMuc() + " ≠ " + tinhLai.nhomKhoanMuc() + ")");
                }
                if (!Objects.equals(tinhLai.dienGiai(), banNhap.dienGiai())) {
                    khac.add(nhan + " khác diễn giải");
                }
                compareMoney(khac, nhan + " khác số lượng/tỷ lệ", banNhap.soLuongHoacTyLe(), tinhLai.soLuongHoacTyLe());
                compareMoney(khac, nhan + " khác đơn giá", banNhap.donGia(), tinhLai.donGia());
                compareMoney(khac, nhan + " khác thành tiền", banNhap.thanhTien(), tinhLai.thanhTien());
            }
        }
        return khac;
    }

    private static Map<String, List<Detail>> groupDetails(List<Detail> details) {
        Map<String, List<Detail>> result = new LinkedHashMap<>();
        for (Detail d : details) {
            result.computeIfAbsent(d.maPhieuLuong(), k -> new ArrayList<>()).add(d);
        }
        return result;
    }

    private static Map<String, Detail> indexDetails(List<String> khac, String nv, String nguon, List<Detail> details) {
        Map<String, Detail> byCode = new LinkedHashMap<>();
        for (Detail d : details) {
            String code = d.maKhoanMuc();
            if (code == null) {
                khac.add(nguon + " có dòng chi tiết thiếu mã khoản mục cho " + nv);
                continue;
            }
            if (byCode.putIfAbsent(code, d) != null) {
                khac.add(nguon + " có khoản mục " + code + " trùng cho " + nv);
            }
        }
        return byCode;
    }

    private static void compareMoney(List<String> khac, String nhan, BigDecimal stored, BigDecimal expected) {
        if (stored == null && expected == null) {
            return;
        }
        if (stored == null || expected == null) {
            khac.add(nhan + " khác (bản nháp=" + (stored == null ? "null" : stored.toPlainString())
                    + ", tính lại=" + (expected == null ? "null" : expected.toPlainString()) + ")");
            return;
        }
        if (stored.compareTo(expected) != 0) {
            khac.add(nhan + " khác (" + stored.toPlainString() + " ≠ " + expected.toPlainString() + ")");
        }
    }
}
