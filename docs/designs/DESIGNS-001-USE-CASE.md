# THIẾT KẾ SƠ ĐỒ USE-CASE & ĐẶC TẢ CHỨC NĂNG

**Đề tài:** Hệ thống Quản lý Nhân sự & Tính lương Đa hình cho Công ty May mặc

**Phạm vi:** Mô hình hóa tác nhân, phân cấp kế thừa quyền hạn, sơ đồ Use-case tổng quát, sơ đồ phân rã theo 4 phân hệ nghiệp vụ và đặc tả các ca sử dụng trọng tâm.

---

## 1. Xác định Tác nhân & Phân cấp Kế thừa Tác nhân (Actors)

Để thể hiện tư duy hướng đối tượng ngay từ giai đoạn phân tích yêu cầu, hệ thống áp dụng quan hệ **Tổng quát hóa (Generalization)** cho các tác nhân nội bộ:

| STT | Tên Tác nhân | Loại tác nhân | Vai trò & Trách nhiệm chính trong Nhà máy May |
| :---: | :--- | :--- | :--- |
| **1** | **Nhân viên (Employee)** | Tác nhân cơ sở *(Base Actor)* | Đại diện cho toàn bộ người lao động trong công ty. Thực hiện các tác vụ tự phục vụ: đăng nhập, chấm công hằng ngày, gửi đơn từ (nghỉ phép, tăng ca, giải trình), xem lịch sử chuyên cần và tra cứu/tải phiếu lương cá nhân. |
| **2** | **Công nhân May khoán** | Tác nhân kế thừa *(kế thừa Nhân viên)* | Ngoài quyền của `Nhân viên`, có quyền theo dõi sản lượng may hằng ngày của bản thân theo từng mã hàng, công đoạn và tỷ lệ đạt/sửa lại sau kiểm định KCS. |
| **3** | **Thư ký chuyền / Tổ trưởng** | Tác nhân kế thừa *(kế thừa Nhân viên)* | Quản lý trực tiếp dây chuyền may (`CHUYEN_MAY`): nhập phiếu sản lượng cuối ca cho công nhân trong chuyền, theo dõi tiến độ mã hàng và duyệt đơn nghỉ phép/OT cấp tổ. |
| **4** | **Nhân viên KCS / QC** | Tác nhân kế thừa *(kế thừa Nhân viên)* | Kiểm soát chất lượng sản phẩm trên từng phiếu sản lượng: xác nhận số lượng đạt chuẩn (`DA_XAC_NHAN`), ghi nhận hàng hỏng hoặc trả lại chuyền sửa (`TRA_LAI_SUA`). |
| **5** | **Quản trị Nhân sự (HR Manager)** | Tác nhân chính *(Primary Actor)* | Quản lý cơ cấu phòng ban/chuyền may, hồ sơ nhân sự 4 loại hình hợp đồng, phân bổ chế độ phụ cấp (thâm niên, đi lại, ăn uống), theo dõi chế độ thai sản và cấp tài khoản. |
| **6** | **Kế toán Tiền lương (Payroll Officer)** | Tác nhân chính *(Primary Actor)* | Thiết lập mã hàng, bảng đơn giá công đoạn may, tham số bảo hiểm/thuế; thực thi tiến trình tính lương đa hình cuối tháng, rà soát, chốt kỳ lương và xuất phiếu lương đồng nhất. |
| **7** | **Máy chấm công / Hệ thống nền** | Tác nhân phụ *(Secondary Actor)* | Tự động đồng bộ dữ liệu quẹt thẻ/vân tay vào bảng `cham_cong` và tự động cập nhật thâm niên/cảnh báo tỷ lệ lỗi KCS vượt ngưỡng. |

---

## 2. Sơ đồ Use-case Tổng quát (Overall Use-case Diagram)

Sơ đồ dưới đây thể hiện bức tranh toàn cảnh ranh giới hệ thống (**System Boundary**) cùng mối quan hệ giữa các nhóm tác nhân với các cụm chức năng chính:

```mermaid
flowchart LR
    %% Định nghĩa các Tác nhân bên ngoài
    NV(["👤 Nhân viên<br/>(Base Actor)"])
    CNM(["👤 Công nhân<br/>May khoán"])
    TTC(["👤 Tổ trưởng /<br/>Thư ký chuyền"])
    KCS(["👤 Nhân viên<br/>KCS / QC"])
    HR(["👤 Quản trị<br/>Nhân sự (HR)"])
    KT(["👤 Kế toán<br/>Tiền lương"])
    SYS(["⚙️ Hệ thống /<br/>Máy chấm công"])

    %% Quan hệ kế thừa tác nhân
    CNM -. "Kế thừa" .-> NV
    TTC -. "Kế thừa" .-> NV
    KCS -. "Kế thừa" .-> NV

    %% Ranh giới hệ thống
    subgraph SYSTEM ["HỆ THỐNG QUẢN LÝ NHÂN SỰ & TÍNH LƯƠNG ĐA HÌNH (CÔNG TY MAY MẶC)"]
        direction TB
        
        %% Nhóm 1: Chung
        UC_AUTH(("UC01: Đăng nhập &<br/>Phân quyền hệ thống"))
        UC_SELF(("UC02: Xem chuyên cần,<br/>sản lượng & Phiếu lương"))
        UC_LEAVE(("UC03: Gửi đơn nghỉ phép,<br/>OT & giải trình công"))

        %% Nhóm 2: HR
        UC_DEPT(("UC04: Quản lý Phòng ban<br/>& Dây chuyền may"))
        UC_EMP(("UC05: Quản lý Hồ sơ Nhân sự<br/>đa hình (4 loại hình)"))
        UC_ALLOW(("UC06: Thiết lập & Phân bổ<br/>Phụ cấp / Trợ cấp"))

        %% Nhóm 3: Sản xuất & KCS
        UC_PROD(("UC07: Ghi nhận Phiếu<br/>sản lượng theo công đoạn"))
        UC_QC(("UC08: Kiểm định KCS &<br/>Phân loại hàng đạt/lỗi"))
        UC_APPR(("UC09: Phê duyệt đơn từ<br/>cấp chuyền/bộ phận"))

        %% Nhóm 4: Kế toán & Tính lương
        UC_STYLE(("UC10: Quản lý Mã hàng &<br/>Đơn giá công đoạn may"))
        UC_CONF(("UC11: Cấu hình Kỳ lương,<br/>Thuế & Bảo hiểm"))
        UC_PAY(("UC12: Chạy Tính lương<br/>Đa hình toàn công ty"))
        UC_EXPORT(("UC13: Chốt sổ & Xuất<br/>Phiếu lương đồng nhất"))
    end

    %% Liên kết Tác nhân - Use Case
    NV --> UC_AUTH
    NV --> UC_SELF
    NV --> UC_LEAVE

    TTC --> UC_PROD
    TTC --> UC_APPR

    KCS --> UC_QC

    HR --> UC_DEPT
    HR --> UC_EMP
    HR --> UC_ALLOW

    KT --> UC_STYLE
    KT --> UC_CONF
    KT --> UC_PAY
    KT --> UC_EXPORT

    SYS --> UC_SELF
    SYS --> UC_QC

    %% Quan hệ Include / Extend
    UC_EMP -. "<<include>>" .-> UC_ALLOW
    UC_PAY -. "<<include>>" .-> UC_EXPORT
```

---

## 3. Sơ đồ Use-case Phân rã theo 4 Phân hệ Nghiệp vụ

### 3.1. Phân hệ 1: Quản lý Hồ sơ Nhân sự, Phân chuyền & Chế độ Phụ cấp

Tập trung vào việc khởi tạo các đối tượng nhân viên thuộc 4 lớp con kế thừa từ `NhanVien` và gán các chính sách phụ cấp động (`PC_THAM_NIEN`, `TC_DI_LAI`, `TC_AN_UONG`).

```mermaid
flowchart LR
    HR(["👤 Quản trị Nhân sự (HR)"])
    SYS(["⚙️ Tác vụ tự động"])

    subgraph SUB_HR ["PHÂN HỆ QUẢN LÝ NHÂN SỰ & PHỤ CẤP"]
        UC1_1(("Quản lý danh mục<br/>Phòng ban & Chuyền may"))
        UC1_2(("Thêm mới / Cập nhật<br/>Hồ sơ Nhân viên"))
        UC1_3(("Phân loại nhóm lương<br/>(May khoán / KCS / Tổ trưởng / VP)"))
        UC1_4(("Cập nhật chế độ<br/>Thai sản & Nuôi con nhỏ"))
        UC1_5(("Quản lý Danh mục<br/>Phụ cấp & Trợ cấp"))
        UC1_6(("Gán Phụ cấp thâm niên,<br/>đi lại, ăn uống cho NV"))
        UC1_7(("Điều chỉnh lương &<br/>Ghi nhận lịch sử thay đổi"))
        UC1_8(("Cấp & Khóa tài khoản<br/>đăng nhập hệ thống"))
    end

    HR --> UC1_1
    HR --> UC1_2
    HR --> UC1_4
    HR --> UC1_5
    HR --> UC1_6
    HR --> UC1_7
    HR --> UC1_8

    UC1_2 -. "<<include>>" .-> UC1_3
    UC1_2 -. "<<include>>" .-> UC1_8
    UC1_6 -. "<<include>>" .-> UC1_5
    SYS -. "Cập nhật bậc thâm niên hằng năm" .-> UC1_6
```

---

### 3.2. Phân hệ 2: Quản lý Định mức Mã hàng, Sản lượng & Kiểm định KCS

Mô hình hóa luồng nghiệp vụ đặc thù của xưởng may: từ lúc Kế toán chiết tính đơn giá công đoạn cho đến khi Thư ký chuyền nhập sản lượng và KCS nghiệm thu.

```mermaid
flowchart LR
    KT(["👤 Kế toán Tiền lương"])
    TTC(["👤 Tổ trưởng / Thư ký chuyền"])
    KCS(["👤 Nhân viên KCS / QC"])
    CNM(["👤 Công nhân May khoán"])

    subgraph SUB_PROD ["PHÂN HỆ SẢN XUẤT MAY MẶC & KIỂM ĐỊNH KCS"]
        UC2_1(("Khai báo Mã hàng<br/>đơn hàng gia công"))
        UC2_2(("Thiết lập Công đoạn may<br/>& Đơn giá từng bước"))
        UC2_3(("Lập Phiếu sản lượng<br/>cuối ca làm việc"))
        UC2_4(("Kiểm đếm KCS & Xác nhận<br/>số lượng đạt chuẩn"))
        UC2_5(("Trả lại hàng lỗi<br/>yêu cầu sửa (Rework)"))
        UC2_6(("Ghi nhận hàng hỏng<br/>khấu trừ vật tư"))
        UC2_7(("Cảnh báo tỷ lệ lỗi<br/>vượt ngưỡng trên chuyền"))
        UC2_8(("Tra cứu sản lượng &<br/>thu nhập tạm tính trong tháng"))
    end

    KT --> UC2_1
    KT --> UC2_2
    UC2_1 -. "<<include>>" .-> UC2_2

    TTC --> UC2_3
    KCS --> UC2_4
    CNM --> UC2_8

    UC2_5 -. "<<extend>>" .-> UC2_4
    UC2_6 -. "<<extend>>" .-> UC2_4
    UC2_7 -. "<<extend>>" .-> UC2_4
```

---

### 3.3. Phân hệ 3: Chấm công & Quản lý Đơn từ

Quản lý thời gian làm việc thực tế, giờ tăng ca (OT) và tự động miễn trừ quy định đi muộn/về sớm cho lao động nữ đang hưởng chế độ thai sản.

```mermaid
flowchart LR
    NV(["👤 Nhân viên"])
    TTC(["👤 Tổ trưởng / Quản lý"])
    HR(["👤 Quản trị Nhân sự"])
    MCC(["⚙️ Máy chấm công"])

    subgraph SUB_ATT ["PHÂN HỆ CHẤM CÔNG & ĐƠN TỪ"]
        UC3_1(("Đồng bộ dữ liệu<br/>quẹt thẻ / vân tay"))
        UC3_2(("Tự động tính ngày công<br/>& giờ tăng ca (OT)"))
        UC3_3(("Áp dụng quy tắc ưu tiên<br/>về sớm 1h thai sản"))
        UC3_4(("Gửi đơn xin nghỉ phép<br/>(có lương / không lương)"))
        UC3_5(("Gửi đơn đăng ký làm<br/>thêm giờ (OT) / Giải trình"))
        UC3_6(("Phê duyệt / Từ chối<br/>đơn từ của nhân viên"))
        UC3_7(("Tổng hợp & Khóa bảng<br/>chấm công cuối tháng"))
    end

    MCC --> UC3_1
    UC3_1 -. "<<include>>" .-> UC3_2
    UC3_2 -. "<<extend>>" .-> UC3_3

    NV --> UC3_4
    NV --> UC3_5
    TTC --> UC3_6
    HR --> UC3_7
```

---

### 3.4. Phân hệ 4: Tính lương Đa hình & Xuất Phiếu lương Đồng nhất

Thể hiện quá trình vận hành **Template Method Pattern** và **Strategy Pattern** để tổng hợp $13$ khoản mục ($T_1 \rightarrow T_9$ và $K_1 \rightarrow K_4$) cho toàn bộ nhân sự.

```mermaid
flowchart LR
    KT(["👤 Kế toán Tiền lương"])
    NV(["👤 Nhân viên"])

    subgraph SUB_PAY ["PHÂN HỆ TÍNH LƯƠNG ĐA HÌNH & PHIẾU LƯƠNG"]
        UC4_1(("Khởi tạo Kỳ lương tháng<br/>& Ngày công chuẩn"))
        UC4_2(("Cấu hình tham số BHXH,<br/>Giảm trừ & Thuế TNCN"))
        UC4_3(("Kích hoạt Tính lương<br/>Đa hình toàn công ty"))
        UC4_4(("Tính thu nhập chính<br/>theo từng lớp đối tượng"))
        UC4_5(("Tính Phụ cấp thâm niên,<br/>đi lại, ăn uống"))
        UC4_6(("Tính Khấu trừ BHXH,<br/>hàng hỏng & Thuế TNCN"))
        UC4_7(("Rà soát bảng lương nháp<br/>& Điều chỉnh thưởng/phạt"))
        UC4_8(("Chốt sổ Kỳ lương &<br/>Lưu Snapshot 13 khoản mục"))
        UC4_9(("Xuất & In Phiếu lương<br/>đồng nhất (PDF / Web)"))
        UC4_10(("Xem chi tiết Phiếu lương<br/>cá nhân hằng tháng"))
    end

    KT --> UC4_1
    KT --> UC4_2
    KT --> UC4_3
    KT --> UC4_7
    KT --> UC4_8
    KT --> UC4_9
    NV --> UC4_10

    UC4_3 -. "<<include>>" .-> UC4_4
    UC4_3 -. "<<include>>" .-> UC4_5
    UC4_3 -. "<<include>>" .-> UC4_6
    UC4_8 -. "<<include>>" .-> UC4_9
```

---

## 4. Đặc tả Chi tiết Các Use-case Trọng tâm

### 4.1. Đặc tả UC08: Kiểm định KCS & Phân loại Hàng đạt/lỗi

| Thuộc tính | Nội dung chi tiết |
| :--- | :--- |
| **Mã & Tên Use-case** | **UC08:** Kiểm định KCS & Phân loại hàng đạt/lỗi |
| **Tác nhân chính** | Nhân viên KCS / QC |
| **Tác nhân phụ** | Hệ thống thông báo (Observer Pattern) |
| **Mô tả tóm tắt** | Nhân viên KCS kiểm tra chất lượng lô sản phẩm trên phiếu sản lượng do thư ký chuyền nhập, xác nhận số lượng đạt chuẩn để làm căn cứ tính lương khoán cho công nhân. |
| **Điều kiện tiên quyết** | Nhân viên KCS đã đăng nhập; tồn tại `phieu_san_luong` đang ở trạng thái `CHO_KCS`. |
| **Luồng sự kiện chính (Basic Flow)** | 1. Nhân viên KCS mở danh sách các phiếu sản lượng đang chờ kiểm định theo từng chuyền may.<br>2. Chọn một phiếu sản lượng cụ thể để xem thông tin công nhân, mã hàng, công đoạn và `so_luong_nhap`.<br>3. Nhập kết quả kiểm tra thực tế gồm: `so_luong_dat`, `so_luong_sua_lai` (Rework) và `so_luong_hong`.<br>4. Hệ thống kiểm tra ràng buộc toàn vẹn: $\text{so\_luong\_dat} + \text{so\_luong\_sua\_lai} + \text{so\_luong\_hong} = \text{so\_luong\_nhap}$.<br>5. KCS nhấn **Xác nhận nghiệm thu**. Hệ thống cập nhật `nguoi_kiem_kcs`, chuyển trạng thái phiếu sang `DA_XAC_NHAN` (nếu không còn hàng cần sửa) và lưu dữ liệu. |
| **Luồng rẽ nhánh / Ngoại lệ** | **• Ngoại lệ 4a (Sai lệch tổng số lượng):** Hệ thống báo lỗi *"Tổng số lượng phân loại không khớp với số lượng nhập ban đầu"* và yêu cầu nhập lại.<br>**• Rẽ nhánh 5a (Phát hiện hàng cần sửa lại - `so_luong_sua_lai > 0`):** Trạng thái phiếu chuyển sang `TRA_LAI_SUA`. Công nhân may sửa xong sẽ nộp lại để KCS kiểm tra lần 2.<br>**• Rẽ nhánh 5b (Tỷ lệ lỗi vượt ngưỡng cho phép của chuyền):** Hệ thống kích hoạt sự kiện cảnh báo tự động gửi thông báo đến Tổ trưởng chuyền. |
| **Hậu điều kiện** | Số lượng sản phẩm đạt (`so_luong_dat`) được ghi nhận hợp lệ để đưa vào công thức tính lương sản phẩm ($T_2$) và khấu trừ hàng hỏng ($K_2$). |

---

### 4.2. Đặc tả UC12: Chạy Tính lương Đa hình Toàn Công ty

| Thuộc tính | Nội dung chi tiết |
| :--- | :--- |
| **Mã & Tên Use-case** | **UC12:** Chạy Tính lương Đa hình toàn công ty |
| **Tác nhân chính** | Kế toán Tiền lương (Payroll Officer) |
| **Mô tả tóm tắt** | Hệ thống tự động tính toán đồng loạt thu nhập, phụ cấp, khấu trừ và lương thực lãnh cho toàn bộ nhân viên thuộc 4 nhóm đối tượng khác nhau, xuất ra cấu trúc phiếu lương đồng nhất gồm $13$ khoản mục. |
| **Điều kiện tiên quyết** | Kỳ lương (`ky_luong`) đã được khởi tạo ở trạng thái `DANG_MO`; bảng chấm công tháng đã được khóa; các phiếu sản lượng trong kỳ đã được KCS xác nhận. |
| **Luồng sự kiện chính (Basic Flow)** | 1. Kế toán chọn kỳ lương cần tính (VD: *Tháng 11/2026*) và nhấn nút **Tính lương tự động**.<br>2. Hệ thống nạp các tham số chính sách từ bảng `cau_hinh_chinh_sach` (tỷ lệ BHXH $10.5\%$, giảm trừ bản thân $11.000.000\text{đ}$, giảm trừ người phụ thuộc $4.400.000\text{đ}$).<br>3. `PayrollService` truy vấn toàn bộ nhân viên đang làm việc (`DANG_LAM`) và dùng `NhanVienFactory` khởi tạo đúng thực thể lớp con tương ứng (`CongNhanMayKhoan`, `CongNhanHoTro_KCS`, `ToTruongChuyen`, `NhanVienVanPhong_KyThuat`).<br>4. Với từng nhân viên, hệ thống thực thi khung quy trình `BangLuongTemplate` để tính đầy đủ $9$ khoản thu nhập ($T_1 \rightarrow T_9$, bao gồm phụ cấp thâm niên, trợ cấp đi lại, trợ cấp ăn uống) và $4$ khoản khấu trừ ($K_1 \rightarrow K_4$). Các khoản mục không áp dụng tự động trả về giá trị $0$.<br>5. Hệ thống lưu bản ghi tổng hợp vào bảng `phieu_luong` (trạng thái `BAN_NHAP`) và chèn đủ $13$ dòng chi tiết vào bảng `chi_tiet_phieu_luong`.<br>6. Hiển thị bảng tổng hợp quỹ lương toàn công ty trên màn hình để kế toán rà soát. |
| **Luồng rẽ nhánh / Ngoại lệ** | **• Ngoại lệ 1a (Còn đơn từ hoặc phiếu sản lượng chưa duyệt):** Hệ thống hiển thị danh sách cảnh báo các phiếu chưa chốt và yêu cầu hoàn tất trước khi khóa sổ.<br>**• Rẽ nhánh 5a (Đã tồn tại bảng lương nháp trước đó):** Hệ thống hỏi xác nhận ghi đè dữ liệu nháp cũ bằng kết quả tính toán mới nhất. |
| **Hậu điều kiện** | Toàn bộ nhân viên trong kỳ đều có phiếu lương nháp với cấu trúc $13$ khoản mục chuẩn hóa, sẵn sàng cho bước rà soát và chốt sổ chính thức (`DA_CHOT`). |