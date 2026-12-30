/* Cấu hình giao diện. Không chứa bí mật, token hay dữ liệu thật. */
window.APP_CONFIG = {
    // Điền URL Render, ví dụ https://ten-dich-vu.onrender.com/api/v1 (không có dấu / cuối).
    MODE: 'API',
    API_BASE_URL: 'https://maymac.onrender.com/api/v1',

    ROLES: {
        ADMIN: 'Quản trị hệ thống',
        HR: 'Quản trị nhân sự',
        KE_TOAN: 'Kế toán tiền lương',
        TO_TRUONG: 'Tổ trưởng chuyền',
        KCS: 'Nhân viên KCS',
        NHAN_VIEN: 'Nhân viên'
    },

    LOAI_NHAN_VIEN: {
        MAY_KHOAN: 'Công nhân may khoán',
        HO_TRO_KCS: 'Công nhân hỗ trợ / KCS',
        TO_TRUONG: 'Tổ trưởng chuyền',
        VAN_PHONG: 'Nhân viên văn phòng - kỹ thuật'
    },

    LOAI_DON_VI: {
        CHUYEN_MAY: 'Chuyền may',
        TO_HO_TRO: 'Tổ hỗ trợ',
        VAN_PHONG: 'Phòng ban văn phòng'
    },

    LOAI_DON: {
        NGHI_PHEP_NAM: 'Nghỉ phép năm',
        NGHI_OM: 'Nghỉ ốm',
        DANG_KY_OT: 'Đăng ký làm thêm giờ',
        GIAI_TRINH_CONG: 'Giải trình công'
    },

    // Bộ nhãn trạng thái dùng chung cho badge và bộ lọc.
    STATUS: {
        DANG_LAM: 'Đang làm việc',
        NGHI_THAI_SAN: 'Nghỉ thai sản',
        DA_NGHI_VIEC: 'Đã nghỉ việc',
        HOAT_DONG: 'Hoạt động',
        TAM_NGUNG: 'Tạm ngưng',
        NGUNG_AP_DUNG: 'Ngừng áp dụng',
        DANG_HUONG: 'Đang hưởng',
        TAM_DUNG: 'Tạm dừng',
        HET_HIEU_LUC: 'Hết hiệu lực',
        MOI_NHAP: 'Mới nhập',
        CHO_KCS: 'Chờ KCS',
        DA_XAC_NHAN: 'Đã xác nhận',
        TRA_LAI_SUA: 'Trả lại sửa',
        DU_CONG: 'Đủ công',
        DI_MUON: 'Đi muộn',
        NGHI_CO_PHEP: 'Nghỉ có phép',
        NGHI_KHONG_PHEP: 'Nghỉ không phép',
        THAI_SAN_VE_SOM: 'Thai sản về sớm',
        CHO_DUYET: 'Chờ duyệt',
        DA_DUYET: 'Đã duyệt',
        TU_CHOI: 'Từ chối',
        DA_HUY: 'Đã hủy',
        DANG_MO: 'Đang mở',
        CHO_CHOT: 'Chờ chốt',
        DA_KHOA: 'Đã khóa',
        BAN_NHAP: 'Bản nháp',
        DA_CHOT: 'Đã chốt',
        CHUAN_BI: 'Chuẩn bị',
        DANG_SAN_XUAT: 'Đang sản xuất',
        HOAN_THANH: 'Hoàn thành'
    },

    // 13 khoản mục phiếu lương theo SPECIFICATIONS-001. Thứ tự cố định T1..T9, K1..K4.
    PAYROLL_ITEMS: [
        { code: 'T1', group: 'THU_NHAP', label: 'Lương thời gian / cơ bản' },
        { code: 'T2', group: 'THU_NHAP', label: 'Lương sản phẩm (may khoán)' },
        { code: 'T3', group: 'THU_NHAP', label: 'Lương làm thêm giờ (OT)' },
        { code: 'T4', group: 'THU_NHAP', label: 'Hoa hồng & năng suất chuyền' },
        { code: 'T5', group: 'THU_NHAP', label: 'Thưởng vượt định mức' },
        { code: 'T6', group: 'THU_NHAP', label: 'Phụ cấp thâm niên' },
        { code: 'T7', group: 'THU_NHAP', label: 'Trợ cấp đi lại' },
        { code: 'T8', group: 'THU_NHAP', label: 'Trợ cấp ăn uống' },
        { code: 'T9', group: 'THU_NHAP', label: 'Phụ cấp đặc thù & chuyên cần' },
        { code: 'K1', group: 'KHAU_TRU', label: 'Bảo hiểm bắt buộc (10,5%)' },
        { code: 'K2', group: 'KHAU_TRU', label: 'Khấu trừ hàng hỏng KCS' },
        { code: 'K3', group: 'KHAU_TRU', label: 'Khấu trừ vi phạm / đi trễ' },
        { code: 'K4', group: 'KHAU_TRU', label: 'Thuế thu nhập cá nhân' }
    ]
};
