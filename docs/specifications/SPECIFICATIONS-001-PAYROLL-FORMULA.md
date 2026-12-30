# ĐẶC TẢ CÔNG THỨC TÍNH LƯƠNG ĐA HÌNH & PHIẾU LƯƠNG ĐỒNG NHẤT

> Cập nhật 29/12/2026: D20–D22 thay trạng thái hoãn cũ. Công thức T4 toàn nhà máy: Q >= D thì M × min(1,C/C_standard), ngược lại 0; Q chỉ phiếu DA_XAC_NHAN trong kỳ ở công đoạn có thứ tự lớn nhất theo từng mã hàng trên toàn bộ định nghĩa công đoạn. Thứ tự không duy nhất hoặc thiếu định nghĩa phải báo lỗi. Không cộng công đoạn trước; kiểm lại cập nhật cùng phiếu. Thiếu mã lô/định danh sản phẩm nên hai phiếu khác nhau vẫn có thể ghi trùng sản phẩm vật lý; không tuyên bố chống trùng tuyệt đối.

> M=500000, D=1000 là dữ liệu giả lập chỉ có trong src/test/resources/application-frozen-payroll-test.properties, profile frozen-payroll-test, kỳ WF_2026_12. JAR production không chứa test resources. Thiếu/sai cấu hình T4 của kỳ thật phải báo lỗi có hướng xử lý; cần chủ dự án xác nhận riêng trước áp dụng bất kỳ giá trị nào trên live. Các công thức, D11 và làm tròn đã duyệt giữ nguyên.

> Phụ cấp: assignment và mức hưởng phải phủ toàn bộ kỳ (ngày đầu/ngày cuối tính bao gồm); từ chối chồng lấn hoặc bắt đầu/kết thúc giữa kỳ. Thay đổi từ kỳ sau, không prorate và không tự sửa dữ liệu cũ. Ăn ca = đơn giá trọn kỳ × công đi làm thực tế hợp lệ.

> Chốt: Bản nháp đã lưu khớp với kết quả tính từ đầu vào hợp lệ hiện hành tại thời điểm chốt được kiểm soát. So toàn bộ tập nhân viên/nhóm, 13 mã duy nhất, nhóm khoản mục, diễn giải, số lượng/tỷ lệ, đơn giá, thành tiền và bốn tổng đã lưu. Không so ID phát sinh/timestamp; không ghi đè bản nháp khi chốt. Đầu vào khác nhau vẫn có thể cho cùng dữ liệu đã lưu; đây không phải bằng chứng lịch sử đầu vào bất biến.

> Cập nhật được chủ dự án chốt ngày 24/12/2026: frontend đã upload tại https://kquoc-project.free.je/maymac/; API dùng Render/Docker, CSDL dùng Supabase/PostgreSQL, thay thế định hướng MySQL/InfinityFree cũ. Công thức theo SPECIFICATIONS-001, tổng D11 (T1–T5, T6–T9, K1–K4) và ma trận quyền được chấp thuận cho đồ án. Trạng thái hiện tại xem README và REPORTS-005; nội dung cũ bên dưới được giữ để truy vết, không dùng nhãn mock hoặc MySQL làm cấu hình triển khai mới.


**Đề tài:** Hệ thống Quản lý Nhân sự & Tính lương Đa hình cho Công ty May mặc  
**Cơ sở tham chiếu:** Đồng bộ trực tiếp với lược đồ CSDL `thiet_ke_csdl_nhan_su_tinh_luong_may_mac.md`

---

## 1. Nguyên tắc Thiết kế Phiếu lương Đồng nhất (Unified Payslip)

Để đảm bảo mọi nhân sự trong nhà máy (từ công nhân may khoán, tổ cắt/ủi/KCS, tổ trưởng chuyền đến khối văn phòng/kỹ thuật) đều sử dụng chung một mẫu phiếu lương chuẩn hóa:

1. **Cấu trúc cố định 13 khoản mục:** Mọi phiếu lương (`phieu_luong`) khi xuất ra đều chứa đầy đủ **9 khoản thu nhập** ($T_1 \rightarrow T_9$) và **4 khoản khấu trừ** ($K_1 \rightarrow K_4$) được lưu thành 13 dòng chi tiết trong bảng `chi_tiet_phieu_luong`.
2. **Cơ chế mặc định bằng $0$ (Template Method & Default Hook):**
   * Lớp cha trừu tượng `NhanVien` cài đặt sẵn toàn bộ 13 phương thức tính thành phần với giá trị trả về mặc định là $0$.
   * Các lớp con (`CongNhanMayKhoan`, `CongNhanHoTro_KCS`, `ToTruongChuyen`, `NhanVienVanPhong_KyThuat`) chỉ ghi đè (`@Override`) những phương thức thuộc phạm vi nghiệp vụ của nhóm mình.
   * Nhờ đó, khoản mục nào nhân viên có phát sinh sẽ hiển thị số tiền thực tế; khoản mục nào không thuộc đối tượng hưởng sẽ tự động hiển thị giá trị $0$ mà không cần câu lệnh điều kiện `if/else` rườm rà tại tầng hiển thị.

---

## 2. Phương trình Tính lương Tổng quát Toàn Công ty

Với mọi nhân viên $i$ trong kỳ lương $m$ (tham chiếu bảng `ky_luong`), lương thực lãnh (`luong_thuc_lanh`) được xác định theo công thức duy nhất:

$$L_{\text{Net}}(i, m) = \max\left(0,\ \underbrace{\sum_{a=1}^{9} T_a(i, m)}_{\text{Tổng thu nhập } (I_{\text{Gross}})} - \underbrace{\sum_{b=1}^{4} K_b(i, m)}_{\text{Tổng khấu trừ } (D_{\text{Total}})}\right)$$

Trong đó, các giá trị tổng hợp lưu vào bảng `phieu_luong` được phân tách rõ thành 3 nhóm:

* `tong_thu_nhap` $= T_1 + T_2 + T_3 + T_4 + T_5$
* `tong_phu_cap_thuong` $= T_6 + T_7 + T_8 + T_9$
* `tong_khau_tru` $= K_1 + K_2 + K_3 + K_4$
* `luong_thuc_lanh` $= \max(0,\ (\text{tong\_thu\_nhap} + \text{tong\_phu\_cap\_thuong}) - \text{tong\_khau\_tru})$

---

## 3. Chi tiết Công thức & Ánh xạ CSDL cho Từng Khoản mục

### 3.1. Nhóm Khoản Thu nhập ($T_1 \rightarrow T_9$)

| Mã mục | Tên khoản mục (`dien_giai`) | Bảng & Cột CSDL nguồn | Công thức tính chi tiết & Điều kiện trả về $0$ |
| :---: | :--- | :--- | :--- |
| **$T_1$** | **Lương thời gian / Cơ bản** | `nv_van_phong_ky_thuat`<br>`to_truong_chuyen`<br>`cong_nhan_ho_tro_kcs`<br>`cham_cong`, `ky_luong` | • **NV Văn phòng / Kỹ thuật:**<br>$$T_1 = \frac{\text{luong\_co\_ban} \times \text{he\_so\_luong}}{\text{so\_ngay\_cong\_chuan}} \times \sum \text{so\_cong\_ghi\_nhan}$$<br>• **Tổ trưởng chuyền:**<br>$$T_1 = \frac{\text{luong\_co\_ban}}{\text{so\_ngay\_cong\_chuan}} \times \sum \text{so\_cong\_ghi\_nhan}$$<br>• **Công nhân Hỗ trợ / KCS:**<br>$$T_1 = \text{don\_gia\_ngay\_cong} \times \sum \text{so\_cong\_ghi\_nhan}$$<br>• **Công nhân May khoán (`MAY_KHOAN`):** Trả về $0$. |
| **$T_2$** | **Lương sản phẩm (May khoán)** | `phieu_san_luong`<br>`cong_doan_may` | • **Công nhân May khoán (`MAY_KHOAN`):** Chỉ tổng hợp các phiếu có `trang_thai = 'DA_XAC_NHAN'` trong kỳ:<br>$$T_2 = \sum \left(\text{so\_luong\_dat} \times \text{don\_gia\_cong\_doan} \times \text{he\_so\_kho}\right)$$<br>• **Các nhóm lao động khác:** Trả về $0$. |
| **$T_3$** | **Lương làm thêm giờ (OT)** | `cham_cong`<br>`nv_van_phong_ky_thuat`<br>`cong_nhan_ho_tro_kcs` | • **Nhóm hưởng lương thời gian (khi có `so_gio_ot` $> 0$):**<br>$$T_3 = \text{DonGiaGio} \times \sum \left(\text{so\_gio\_ot} \times \text{he\_so\_ot}\right)$$<br>*(Trong đó `he_so_ot` $= 1.5$ ngày thường, $2.0$ cuối tuần, $3.0$ ngày lễ; riêng CN may khoán hưởng đơn giá sản phẩm trực tiếp trong giờ tăng ca nên $T_3 = 0$)*.<br>• **Không phát sinh giờ OT / May khoán:** Trả về $0$. |
| **$T_4$** | **Hoa hồng chuyền & Năng suất toàn nhà máy** | `to_truong_chuyen`<br>`cong_nhan_ho_tro_kcs`<br>`phieu_san_luong`<br>`cau_hinh_chinh_sach` | • **Tổ trưởng chuyền (`TO_TRUONG`):** Tính trên tổng giá trị gia công đạt chuẩn của toàn bộ chuyền (`ma_don_vi`) mình phụ trách:<br>$$T_4 = \left(\sum_{\text{chuyen}} \text{so\_luong\_dat} \times \text{don\_gia\_cong\_doan}\right) \times \text{ty\_le\_hoa\_hong\_chuyen}$$<br>• **Hỗ trợ / KCS (`HO_TRO_KCS`):** Theo D21: nếu Q >= D thì T4 = M × min(1,C/C_standard), ngược lại 0; Q là sản phẩm đạt tại công đoạn cuối toàn nhà máy trong kỳ. M/D lấy cấu hình server theo kỳ, không lấy định mức ngày của chuyền; tham số giả lập chỉ test profile.<br>• **VP/KT & CN May khoán:** Trả về $0$. |
| **$T_5$** | **Thưởng vượt định mức** | `phieu_san_luong`<br>`cong_doan_may`<br>`cong_nhan_may_khoan`<br>`cau_hinh_chinh_sach` | • **Công nhân May khoán (`MAY_KHOAN`):** Áp dụng `IThuongNangSuatStrategy` khi tổng sản lượng đạt trong ngày vượt `dinh_muc_ngay` của công đoạn (kết hợp hệ số theo `bac_tay_nghe`).<br>• **Không vượt định mức / Nhóm khác:** Trả về $0$. |
| **$T_6$** | **Phụ cấp thâm niên** | `nhan_vien`<br>`danh_muc_phu_cap`<br>`nhan_vien_phu_cap` | • **Toàn công ty:** Truy vấn `nhan_vien_phu_cap` với `ma_phu_cap = 'PC_THAM_NIEN'` và `trang_thai = 'HIEU_LUC'` (được tính tự động dựa trên thâm niên từ `ngay_vao_lam`):<br>$$T_6 = \text{muc\_huong\_ap\_dung}$$<br>• **Chưa đủ thâm niên quy định:** Trả về $0$. |
| **$T_7$** | **Trợ cấp đi lại** | `danh_muc_phu_cap`<br>`nhan_vien_phu_cap`<br>`cham_cong` | • **Toàn công ty:** Truy vấn `nhan_vien_phu_cap` với `ma_phu_cap = 'TC_DI_LAI'` (`phuong_thuc_tinh = 'CO_DINH_THANG'`). Chỉ chi trả khi nhân viên có ngày đi làm thực tế trong tháng ($\sum \text{so\_cong\_ghi\_nhan} > 0$):<br>$$T_7 = \text{muc\_huong\_ap\_dung}$$<br>• **Không được gán trợ cấp / Nghỉ cả tháng:** Trả về $0$. |
| **$T_8$** | **Trợ cấp ăn uống (Ăn ca)** | `danh_muc_phu_cap`<br>`nhan_vien_phu_cap`<br>`cham_cong` | • **Toàn công ty:** Truy vấn `nhan_vien_phu_cap` với `ma_phu_cap = 'TC_AN_UONG'` (`phuong_thuc_tinh = 'THEO_NGAY_CONG'`, cờ `mien_thue_tncn = TRUE`):<br>$$T_8 = \text{muc\_huong\_ap\_dung} \times \text{SoNgayDiLamThucTe}$$<br>• **Nghỉ cả tháng:** Trả về $0$. |
| **$T_9$** | **Phụ cấp đặc thù & Chuyên cần** | `cong_nhan_ho_tro_kcs`<br>`cham_cong`, `ky_luong`<br>`cau_hinh_chinh_sach` | • Cộng `phu_cap_doc_hai` (nếu thuộc `HO_TRO_KCS` tổ Cắt/Ủi) + Thưởng chuyên cần từ `cau_hinh_chinh_sach` (nếu đi làm đủ $100\%$ `so_ngay_cong_chuan` và không có `trang_thai_cong = 'DI_TRE'`).<br>• **Không thuộc diện hưởng:** Trả về $0$. |

---

### 3.2. Nhóm Khoản Khấu trừ ($K_1 \rightarrow K_4$)

| Mã mục | Tên khoản mục (`dien_giai`) | Bảng & Cột CSDL nguồn | Công thức tính chi tiết & Điều kiện trả về $0$ |
| :---: | :--- | :--- | :--- |
| **$K_1$** | **Bảo hiểm bắt buộc ($10.5\%$)** | `nhan_vien`<br>`cau_hinh_chinh_sach` | • **Nhân viên đang làm việc chính thức (`trang_thai = 'DANG_LAM'`):** Trích $8\%$ BHXH $+ 1.5\%$ BHYT $+ 1\%$ BHTN $= 10.5\%$ trên mức lương đóng bảo hiểm:<br>$$K_1 = 0.105 \times \text{LuongDongBHXH}$$<br>• **Nhân viên nghỉ thai sản (`NGHI_THAI_SAN`) / Thử việc:** Trả về $0$. |
| **$K_2$** | **Khấu trừ hàng hỏng KCS** | `phieu_san_luong`<br>`cong_doan_may`<br>`to_truong_chuyen`<br>`cau_hinh_chinh_sach` | • **Công nhân May khoán (`MAY_KHOAN`):** Khấu trừ chi phí vật tư đối với số lượng sản phẩm hỏng không thể sửa (`so_luong_hong > 0`) do lỗi thao tác:<br>$$K_2 = \sum \left(\text{so\_luong\_hong} \times \text{DonGiaBoiThuongVatTu}\right)$$<br>• **Tổ trưởng chuyền (`TO_TRUONG`):** Khấu trừ trách nhiệm quản lý nếu tỷ lệ hàng lỗi của chuyền vượt quá `nguong_loi_cho_phep`.<br>• **Không phát sinh lỗi vượt ngưỡng:** Trả về $0$. |
| **$K_3$** | **Khấu trừ vi phạm / Đi trễ** | `cham_cong`<br>`nhan_vien`<br>`cau_hinh_chinh_sach` | • Đếm số buổi có `trang_thai_cong = 'DI_TRE'` trong kỳ lương. Nếu vượt ngưỡng cho phép, nhân với đơn giá phạt vi phạm nội quy.<br>• **Lưu ý đặc thù:** Nếu `che_do_thai_san = TRUE`, hệ thống tự động miễn trừ đi trễ/về sớm $1$ giờ mỗi ngày theo Luật Lao động $\rightarrow$ Trả về $0$.<br>• **Không vi phạm:** Trả về $0$. |
| **$K_4$** | **Thuế Thu nhập Cá nhân (TNCN)** | `nv_van_phong_ky_thuat`<br>`danh_muc_phu_cap`<br>`cau_hinh_chinh_sach` | • Tính qua `ProgressiveTaxStrategy` (biểu thuế lũy tiến 7 bậc) theo 3 bước:<br>1. **Tổng thu nhập chịu thuế ($TN_{\text{CT}}$):** Lấy tổng thu nhập trừ đi các khoản phụ cấp có cờ `mien_thue_tncn = TRUE` (như trợ cấp ăn uống $T_8$ trong hạn mức quy định) và bảo hiểm bắt buộc $K_1$:<br>$$TN_{\text{CT}} = \left(\sum_{a=1}^{9} T_a\right) - T_8 - K_1$$<br>2. **Thu nhập tính thuế ($TN_{\text{TT}}$):** Trừ giảm trừ bản thân (`11.000.000đ`) và giảm trừ người phụ thuộc (`4.400.000đ` $\times$ `so_nguoi_phu_thuoc`):<br>$$TN_{\text{TT}} = \max\left(0,\ TN_{\text{CT}} - G_{\text{BanThan}} - (\text{so\_nguoi\_phu\_thuoc} \times G_{\text{PhuThuoc}})\right)$$<br>3. Áp biểu thuế lũy tiến trên $TN_{\text{TT}}$. Nếu $TN_{\text{TT}} = 0 \rightarrow$ Trả về $0$. |

---

## 4. Kiến trúc Lưu trữ & Kết xuất Phiếu lương từ CSDL

### 4.1. Luồng xử lý trong `PayrollService` (Backend OOP)

```
flowchart LR
    A["1. Nạp danh sách<br/>NHAN_VIEN"] --> B["2. NhanVienFactory<br/>khởi tạo đúng lớp con"]
    B --> C["3. BangLuongTemplate<br/>gọi 13 hàm T1..T9, K1..K4"]
    C --> D["4. Lưu 1 dòng vào<br/>PHIEU_LUONG"]
    D --> E["5. Lưu đủ 13 dòng vào<br/>CHI_TIET_PHIEU_LUONG"]
```

1. **Khởi tạo đa hình:** `NhanVienFactory` đọc cột `loai_nhan_vien` để khởi tạo thực thể tương ứng (`CongNhanMayKhoan`, `CongNhanHoTro_KCS`, `ToTruongChuyen`, hoặc `NhanVienVanPhong_KyThuat`) và nạp danh sách phụ cấp hiệu lực từ bảng `nhan_vien_phu_cap`.
2. **Đóng gói Snapshot (Chụp nhanh dữ liệu):** Khi chốt kỳ lương (`ky_luong.trang_thai = 'DA_CHOT'`), toàn bộ 13 khoản mục (kể cả các mục bằng $0$) được ghi cứng vào bảng `chi_tiet_phieu_luong` với cột `nhom_khoan_muc` nhận giá trị `'THU_NHAP'` (cho $T_1 \rightarrow T_9$) hoặc `'KHAU_TRU'` (cho $K_1 \rightarrow K_4$).
3. **Truy vấn hiển thị đồng nhất:** Giao diện Web hoặc chức năng xuất PDF phiếu lương chỉ cần thực thi một câu lệnh SQL duy nhất mà không cần phân nhánh theo loại nhân viên:

```sql
SELECT 
    ct.nhom_khoan_muc,
    ct.dien_giai,
    ct.so_luong_hoac_ty_le,
    ct.don_gia,
    ct.thanh_tien
FROM chi_tiet_phieu_luong ct
JOIN phieu_luong pl ON ct.ma_phieu_luong = pl.ma_phieu_luong
WHERE pl.ma_ky_luong = 'KL_2026_11' 
  AND pl.ma_nv = 'CN00125'
ORDER BY ct.id ASC;
```

---

## 5. Bảng Minh họa Kết quả Xuất Phiếu lương Toàn Công ty

Giả định kỳ lương `KL_2026_11` (`so_ngay_cong_chuan = 26`, trợ cấp ăn ca `30.000đ/ngày`, giảm trừ bản thân `11.000.000đ`, giảm trừ mỗi người phụ thuộc `4.400.000đ`):

| Mã | Tên khoản mục trên Phiếu lương | NV1: CN May khoán<br>*(26 công, 1 NPT)* | NV2: CN Hỗ trợ / Ủi<br>*(25 công, 4h OT, 0 NPT)* | NV3: Tổ trưởng chuyền<br>*(26 công, 0 NPT)* | NV4: NV Văn phòng<br>*(26 công, 4h OT, 1 NPT)* |
| :---: | :--- | ---: | ---: | ---: | ---: |
| **$T_1$** | Lương thời gian / Cơ bản | `0` | `8.000.000` | `9.000.000` | `12.480.000` |
| **$T_2$** | Lương sản phẩm (May khoán) | `11.500.000` | `0` | `0` | `0` |
| **$T_3$** | Lương làm thêm giờ (OT) | `0` | `240.000` | `0` | `480.000` |
| **$T_4$** | Hoa hồng & Năng suất chuyền | `0` | `500.000` | `4.500.000` | `0` |
| **$T_5$** | Thưởng vượt định mức | `650.000` | `0` | `0` | `0` |
| **$T_6$** | Phụ cấp thâm niên (`PC_THAM_NIEN`) | `500.000` | `200.000` | `1.000.000` | `0` |
| **$T_7$** | Trợ cấp đi lại (`TC_DI_LAI`) | `300.000` | `300.000` | `500.000` | `500.000` |
| **$T_8$** | Trợ cấp ăn uống (`TC_AN_UONG`) | `780.000` | `750.000` | `780.000` | `780.000` |
| **$T_9$** | Phụ cấp đặc thù & Chuyên cần | `300.000` | `400.000` | `600.000` | `0` |
| | **TỔNG THU NHẬP & PHỤ CẤP** | **`14.030.000`** | **`10.390.000`** | **`16.380.000`** | **`14.240.000`** |
| **$K_1$** | Bảo hiểm bắt buộc ($10.5\%$) | `577.500` | `577.500` | `945.000` | `1.310.400` |
| **$K_2$** | Khấu trừ hàng hỏng KCS | `50.000` | `0` | `0` | `0` |
| **$K_3$** | Khấu trừ vi phạm / Đi trễ | `0` | `0` | `0` | `100.000` |
| **$K_4$** | Thuế Thu nhập Cá nhân (TNCN) | `0` | `0` | `182.750` | `0` |
| | **TỔNG KHẤU TRỪ (`tong_khau_tru`)** | **`627.500`** | **`577.500`** | **`1.127.750`** | **`1.410.400`** |
| | **LƯƠNG THỰC LÃNH (`luong_thuc_lanh`)** | **`13.402.500`** | **`9.812.500`** | **`15.252.250`** | **`12.829.600`** |
Giới hạn phân bổ phụ cấp trên schema đóng băng: uq_nvpc_dang_huong là UNIQUE(ma_nv, ma_phu_cap) WHERE trang_thai='DANG_HUONG', không xét khoảng ngày. Vì vậy không thể lập sẵn hai phân bổ đang hưởng cho hai kỳ kế tiếp chỉ bằng thêm bản ghi. API báo lỗi cụ thể, không tự đổi trạng thái/ghi đè phân bổ cũ, không sửa chỉ mục. Phương án chuyển phân bổ hiện hữu sang kỳ sau còn cần quyết định vận hành; không coi giới hạn này là đã giải quyết bằng việc kiểm tra phủ trọn kỳ.
