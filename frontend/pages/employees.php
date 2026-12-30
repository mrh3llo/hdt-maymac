<?php
$PAGE = [
    'title' => 'Hồ sơ nhân sự',
    'heading' => 'Hồ sơ nhân sự',
    'caption' => 'Bốn nhóm lao động dùng chung bảng hồ sơ, mỗi nhóm có trường nghiệp vụ riêng.',
    'active' => 'employees',
    'roles' => ['ADMIN', 'HR'],
];
require __DIR__ . '/../includes/header.php';
?>

<div class="card-panel">
    <div class="toolbar">
        <input type="search" class="form-control" id="empSearch" placeholder="Tìm mã, họ tên, số điện thoại…">
        <select class="form-control" id="empGroup"></select>
        <select class="form-control" id="empDept"></select>
        <select class="form-control" id="empStatus"></select>
        <span class="spacer"></span>
        <button type="button" class="btn btn-primary" id="addEmployee"><span class="glyphicon glyphicon-plus"></span> Thêm hồ sơ</button>
    </div>
    <div id="empTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
</div>
<div id="empActorNotice"></div>

<script>
window.MM_PAGE = function (MM) {
    var canEditEmployee = !!MM.session.ma_nv;
    var employees = [];
    var departments = [];
    var salaryHistory = [];
    var deptMap = {};

    $('#empGroup').html(MM.options(MM.cfg.LOAI_NHAN_VIEN, '', true, 'Tất cả nhóm lương'));
    $('#empStatus').html(MM.options({ DANG_LAM: 'Đang làm việc', NGHI_THAI_SAN: 'Nghỉ thai sản', DA_NGHI_VIEC: 'Đã nghỉ việc' }, '', true, 'Tất cả trạng thái'));

    function position(emp) {
        var c = emp.chi_tiet || {};
        if (emp.loai_nhan_vien === 'MAY_KHOAN') { return 'Bậc ' + c.bac_tay_nghe + ' · ' + c.chuyen_mon_chinh; }
        if (emp.loai_nhan_vien === 'HO_TRO_KCS') { return 'Tổ ' + c.vai_tro_ho_tro; }
        if (emp.loai_nhan_vien === 'TO_TRUONG') { return 'Tổ trưởng chuyền'; }
        return c.chuc_danh || 'Văn phòng';
    }

    function render() {
        var term = $('#empSearch').val().trim().toLowerCase();
        var group = $('#empGroup').val();
        var dept = $('#empDept').val();
        var status = $('#empStatus').val();
        var rows = employees.filter(function (emp) {
            var haystack = (emp.ma_nv + ' ' + emp.ho_ten + ' ' + emp.so_dien_thoai).toLowerCase();
            return (!term || haystack.indexOf(term) >= 0)
                && (!group || emp.loai_nhan_vien === group)
                && (!dept || emp.ma_don_vi === dept)
                && (!status || emp.trang_thai === status);
        });

        MM.renderTable('#empTable', {
            rows: rows,
            emptyTitle: 'Không tìm thấy hồ sơ phù hợp',
            emptyHint: 'Thử xóa bộ lọc hoặc thêm hồ sơ mới.',
            columns: [
                { label: 'Mã NV', render: function (e) { return '<strong>' + MM.escape(e.ma_nv) + '</strong>'; } },
                { label: 'Họ tên', render: function (e) {
                    return MM.escape(e.ho_ten) + (e.che_do_thai_san ? ' <span class="badge-soft badge-warning">Thai sản</span>' : '');
                } },
                { label: 'Nhóm lương', render: function (e) { return '<span class="badge-soft badge-muted">' + MM.escape(MM.groupLabel(e.loai_nhan_vien)) + '</span>'; } },
                { label: 'Đơn vị', render: function (e) { return MM.escape(deptMap[e.ma_don_vi] ? deptMap[e.ma_don_vi].ten_don_vi : e.ma_don_vi); } },
                { label: 'Vị trí', render: function (e) { return MM.escape(position(e)); } },
                { label: 'Ngày vào', render: function (e) { return MM.date(e.ngay_vao_lam); } },
                { label: 'Trạng thái', render: function (e) { return MM.badge(e.trang_thai); } },
                { label: 'Thao tác', cls: 'actions', render: function (e) {
                    return '<button class="btn btn-default btn-xs" data-view="' + MM.escape(e.ma_nv) + '">Xem</button>'
                        + (canEditEmployee
                            ? '<button class="btn btn-default btn-xs" data-edit="' + MM.escape(e.ma_nv) + '">Sửa</button>'
                            : '<button type="button" class="btn btn-default btn-xs" disabled title="Tài khoản quản trị chưa gắn hồ sơ nhân viên; cần tài khoản HR có hồ sơ để sửa hồ sơ.">Sửa</button>');
                } }
            ],
            footer: 'Hiển thị ' + rows.length + ' / ' + employees.length + ' hồ sơ.'
        });
    }

    function detailItem(label, value) {
        return '<div class="detail-item"><div class="dt">' + MM.escape(label) + '</div><div class="dd">' + value + '</div></div>';
    }

    function viewEmployee(emp) {
        var c = emp.chi_tiet || {};
        var extra = '';
        if (emp.loai_nhan_vien === 'MAY_KHOAN') {
            extra = detailItem('Bậc tay nghề', MM.number(c.bac_tay_nghe)) + detailItem('Chuyên môn chính', MM.escape(c.chuyen_mon_chinh));
        } else if (emp.loai_nhan_vien === 'HO_TRO_KCS') {
            extra = detailItem('Vai trò hỗ trợ', MM.escape(c.vai_tro_ho_tro))
                + detailItem('Đơn giá ngày công', MM.money(c.don_gia_ngay_cong))
                + detailItem('Phụ cấp độc hại', MM.money(c.phu_cap_doc_hai));
        } else if (emp.loai_nhan_vien === 'TO_TRUONG') {
            extra = detailItem('Lương cơ bản', MM.money(c.luong_co_ban))
                + detailItem('Tỷ lệ hoa hồng chuyền', (Number(c.ty_le_hoa_hong_chuyen) * 100).toFixed(2) + ' %')
                + detailItem('Ngưỡng lỗi cho phép', Number(c.nguong_loi_cho_phep).toFixed(2) + ' %');
        } else {
            extra = detailItem('Lương cơ bản', MM.money(c.luong_co_ban))
                + detailItem('Hệ số lương', MM.number(c.he_so_luong))
                + detailItem('Người phụ thuộc', MM.number(c.so_nguoi_phu_thuoc))
                + detailItem('Chức danh', MM.escape(c.chuc_danh));
        }

        var history = salaryHistory.filter(function (h) { return h.ma_nv === emp.ma_nv; });
        var historyHtml = history.length
            ? '<div class="table-responsive"><table class="table table-clean"><thead><tr><th>Loại điều chỉnh</th><th class="num">Giá trị cũ</th><th class="num">Giá trị mới</th><th>Hiệu lực</th><th>Lý do</th></tr></thead><tbody>'
                + history.map(function (h) {
                    return '<tr><td>' + MM.escape(h.loai_dieu_chinh) + '</td><td class="num">' + MM.number(h.gia_tri_cu) + '</td><td class="num">' + MM.number(h.gia_tri_moi) + '</td><td>' + MM.date(h.ngay_hieu_luc) + '</td><td>' + MM.escape(h.ly_do) + '</td></tr>';
                }).join('') + '</tbody></table></div>'
            : '<p class="text-muted">Chưa có lịch sử điều chỉnh lương.</p>';

        MM.openModal({
            title: 'Hồ sơ ' + emp.ma_nv,
            size: 'modal-lg',
            saveLabel: 'Đóng',
            body: '<div class="detail-grid">'
                + detailItem('Họ tên', '<strong>' + MM.escape(emp.ho_ten) + '</strong>')
                + detailItem('Ngày sinh', MM.date(emp.ngay_sinh))
                + detailItem('Giới tính', emp.gioi_tinh === 'NAM' ? 'Nam' : 'Nữ')
                + detailItem('Số CCCD', MM.escape(emp.so_cccd))
                + detailItem('Điện thoại', MM.escape(emp.so_dien_thoai))
                + detailItem('Đơn vị', MM.escape(deptMap[emp.ma_don_vi] ? deptMap[emp.ma_don_vi].ten_don_vi : emp.ma_don_vi))
                + detailItem('Nhóm lương', MM.escape(MM.groupLabel(emp.loai_nhan_vien)))
                + detailItem('Ngày vào làm', MM.date(emp.ngay_vao_lam))
                + detailItem('Trạng thái', MM.badge(emp.trang_thai))
                + detailItem('Chế độ thai sản', emp.che_do_thai_san ? 'Có' : 'Không')
                + extra
                + '</div><h3 class="section-title">Lịch sử thay đổi lương</h3>' + historyHtml,
            onSave: function ($modal, close) { close(); }
        });
    }

    function groupFields(emp) {
        var c = emp ? (emp.chi_tiet || {}) : {};
        return ''
            + '<div class="group-fields" data-group="MAY_KHOAN">'
            + '<div class="form-group"><label class="col-sm-4 control-label">Bậc tay nghề</label><div class="col-sm-8"><input type="number" min="1" max="7" class="form-control" id="mkBac" value="' + (c.bac_tay_nghe || 1) + '"></div></div>'
            + '<div class="form-group"><label class="col-sm-4 control-label">Chuyên môn chính</label><div class="col-sm-8"><input class="form-control" id="mkChuyenMon" value="' + MM.escape(c.chuyen_mon_chinh || '') + '" placeholder="Máy 1 kim, Vắt sổ…"></div></div>'
            + '</div>'
            + '<div class="group-fields" data-group="HO_TRO_KCS">'
            + '<div class="form-group"><label class="col-sm-4 control-label">Vai trò hỗ trợ</label><div class="col-sm-8"><select class="form-control" id="htRole">' + MM.options({ KCS: 'KCS', TO_CAT: 'Tổ cắt', TO_UI: 'Tổ ủi', DONG_GOI: 'Đóng gói' }, c.vai_tro_ho_tro || 'KCS') + '</select></div></div>'
            + '<div class="form-group"><label class="col-sm-4 control-label">Đơn giá ngày công</label><div class="col-sm-8"><input type="number" min="0" class="form-control" id="htRate" value="' + (c.don_gia_ngay_cong || 0) + '"></div></div>'
            + '<div class="form-group"><label class="col-sm-4 control-label">Phụ cấp độc hại</label><div class="col-sm-8"><input type="number" min="0" class="form-control" id="htHazard" value="' + (c.phu_cap_doc_hai || 0) + '"></div></div>'
            + '</div>'
            + '<div class="group-fields" data-group="TO_TRUONG">'
            + '<div class="form-group"><label class="col-sm-4 control-label">Lương cơ bản</label><div class="col-sm-8"><input type="number" min="0" class="form-control" id="ttSalary" value="' + (c.luong_co_ban || 0) + '"></div></div>'
            + '<div class="form-group"><label class="col-sm-4 control-label">Tỷ lệ hoa hồng</label><div class="col-sm-8"><input type="number" min="0" max="1" step="0.0001" class="form-control" id="ttCommission" value="' + (c.ty_le_hoa_hong_chuyen || 0.015) + '"></div></div>'
            + '<div class="form-group"><label class="col-sm-4 control-label">Ngưỡng lỗi (%)</label><div class="col-sm-8"><input type="number" min="0" step="0.1" class="form-control" id="ttThreshold" value="' + (c.nguong_loi_cho_phep || 2) + '"></div></div>'
            + '</div>'
            + '<div class="group-fields" data-group="VAN_PHONG">'
            + '<div class="form-group"><label class="col-sm-4 control-label">Lương cơ bản</label><div class="col-sm-8"><input type="number" min="0" class="form-control" id="vpSalary" value="' + (c.luong_co_ban || 0) + '"></div></div>'
            + '<div class="form-group"><label class="col-sm-4 control-label">Hệ số lương</label><div class="col-sm-8"><input type="number" min="0" step="0.01" class="form-control" id="vpCoeff" value="' + (c.he_so_luong || 1) + '"></div></div>'
            + '<div class="form-group"><label class="col-sm-4 control-label">Người phụ thuộc</label><div class="col-sm-8"><input type="number" min="0" class="form-control" id="vpDependents" value="' + (c.so_nguoi_phu_thuoc || 0) + '"></div></div>'
            + '<div class="form-group"><label class="col-sm-4 control-label">Chức danh</label><div class="col-sm-8"><input class="form-control" id="vpTitle" value="' + MM.escape(c.chuc_danh || '') + '"></div></div>'
            + '</div>';
    }

    function openForm(emp) {
        var isEdit = !!emp;
        if (isEdit && !canEditEmployee) { return MM.flash('Tài khoản quản trị chưa gắn hồ sơ nhân viên nên không thể sửa hồ sơ hiện có (thay đổi lương/đơn giá/bậc/phụ cấp cần ghi nhận người duyệt là nhân viên). Vui lòng dùng tài khoản HR.', 'warning'); }
        var deptOptions = departments.map(function (d) {
            return '<option value="' + d.ma_don_vi + '"' + (emp && emp.ma_don_vi === d.ma_don_vi ? ' selected' : '') + '>' + MM.escape(d.ten_don_vi) + '</option>';
        }).join('');

        MM.openModal({
            title: isEdit ? 'Sửa hồ sơ ' + emp.ma_nv : 'Thêm hồ sơ nhân sự',
            size: 'modal-lg',
            saveLabel: isEdit ? 'Cập nhật hồ sơ' : 'Tạo hồ sơ',
            body: '<div class="form-horizontal">'
                + '<div class="form-group"><label class="col-sm-4 control-label">Mã nhân viên</label><div class="col-sm-8"><input class="form-control" id="feCode" value="' + MM.escape(emp ? emp.ma_nv : '') + '"' + (isEdit ? ' readonly' : ' placeholder="VD: CN009"') + '></div></div>'
                + '<div class="form-group"><label class="col-sm-4 control-label">Họ tên</label><div class="col-sm-8"><input class="form-control" id="feName" value="' + MM.escape(emp ? emp.ho_ten : '') + '"></div></div>'
                + '<div class="form-group"><label class="col-sm-4 control-label">Ngày sinh</label><div class="col-sm-8"><input type="date" class="form-control" id="feDob" value="' + (emp ? emp.ngay_sinh : '') + '"></div></div>'
                + '<div class="form-group"><label class="col-sm-4 control-label">Giới tính</label><div class="col-sm-8"><select class="form-control" id="feGender">' + MM.options({ NAM: 'Nam', NU: 'Nữ' }, emp ? emp.gioi_tinh : 'NAM') + '</select></div></div>'
                + '<div class="form-group"><label class="col-sm-4 control-label">Số CCCD</label><div class="col-sm-8"><input class="form-control" id="feCccd" value="' + MM.escape(emp ? emp.so_cccd : '') + '"><p class="help-block">Nhập số giấy tờ gồm 9–12 chữ số.</p></div></div>'
                + '<div class="form-group"><label class="col-sm-4 control-label">Điện thoại</label><div class="col-sm-8"><input class="form-control" id="fePhone" value="' + MM.escape(emp ? emp.so_dien_thoai : '') + '"></div></div>'
                + '<div class="form-group"><label class="col-sm-4 control-label">Đơn vị</label><div class="col-sm-8"><select class="form-control" id="feDept">' + deptOptions + '</select></div></div>'
                + '<div class="form-group"><label class="col-sm-4 control-label">Nhóm lương</label><div class="col-sm-8"><select class="form-control" id="feGroup">' + MM.options(MM.cfg.LOAI_NHAN_VIEN, emp ? emp.loai_nhan_vien : 'MAY_KHOAN') + '</select></div></div>'
                + '<div class="form-group"><label class="col-sm-4 control-label">Ngày vào làm</label><div class="col-sm-8"><input type="date" class="form-control" id="feJoin" value="' + (emp ? emp.ngay_vao_lam : MM.todayISO()) + '"></div></div>'
                + '<div class="form-group"><label class="col-sm-4 control-label">Trạng thái</label><div class="col-sm-8"><select class="form-control" id="feStatus">' + MM.options({ DANG_LAM: 'Đang làm việc', NGHI_THAI_SAN: 'Nghỉ thai sản', DA_NGHI_VIEC: 'Đã nghỉ việc' }, emp ? emp.trang_thai : 'DANG_LAM') + '</select></div></div>'
                + '<div class="form-group"><label class="col-sm-4 control-label">Chế độ thai sản</label><div class="col-sm-8"><select class="form-control" id="feMaternity">' + MM.options({ 0: 'Không', 1: 'Có' }, emp && emp.che_do_thai_san ? '1' : '0') + '</select></div></div>'
                + groupFields(emp)
                + '</div>',
            onOpen: function ($modal) {
                function syncGroup() {
                    $modal.find('.group-fields').hide();
                    $modal.find('.group-fields[data-group="' + $('#feGroup').val() + '"]').show();
                }
                $('#feGroup').on('change', syncGroup);
                syncGroup();
            },
            onSave: function ($modal, close) {
                var code = $('#feCode').val().trim().toUpperCase();
                var name = $('#feName').val().trim();
                var cccd = $('#feCccd').val().trim();
                var phone = $('#fePhone').val().trim();
                var group = $('#feGroup').val();
                var dob = $('#feDob').val();
                var join = $('#feJoin').val();

                if (!/^[A-Z0-9_]{3,20}$/.test(code)) { return MM.modalError($modal, 'Mã nhân viên gồm chữ in hoa, số, gạch dưới (3–20 ký tự).'); }
                if (!name) { return MM.modalError($modal, 'Vui lòng nhập họ tên.'); }
                if (!dob) { return MM.modalError($modal, 'Vui lòng chọn ngày sinh.'); }
                if (!/^[0-9]{9,12}$/.test(cccd)) { return MM.modalError($modal, 'Số CCCD phải gồm 9–12 chữ số.'); }
                if (employees.some(function (e) { return e.so_cccd === cccd && (!emp || e.ma_nv !== emp.ma_nv); })) {
                    return MM.modalError($modal, 'Số CCCD đã tồn tại trong bộ dữ liệu.');
                }
                if (!/^[0-9]{9,11}$/.test(phone)) { return MM.modalError($modal, 'Số điện thoại phải gồm 9–11 chữ số.'); }
                if (!join) { return MM.modalError($modal, 'Vui lòng chọn ngày vào làm.'); }
                if (!emp && employees.some(function (e) { return e.ma_nv === code; })) { return MM.modalError($modal, 'Mã nhân viên đã tồn tại.'); }

                var chiTiet = {};
                if (group === 'MAY_KHOAN') {
                    chiTiet = { bac_tay_nghe: Number($('#mkBac').val()), chuyen_mon_chinh: $('#mkChuyenMon').val().trim() };
                    if (!(chiTiet.bac_tay_nghe >= 1 && chiTiet.bac_tay_nghe <= 7)) { return MM.modalError($modal, 'Bậc tay nghề phải từ 1 đến 7.'); }
                } else if (group === 'HO_TRO_KCS') {
                    chiTiet = { vai_tro_ho_tro: $('#htRole').val(), don_gia_ngay_cong: Number($('#htRate').val()), phu_cap_doc_hai: Number($('#htHazard').val()) };
                } else if (group === 'TO_TRUONG') {
                    chiTiet = { luong_co_ban: Number($('#ttSalary').val()), ty_le_hoa_hong_chuyen: Number($('#ttCommission').val()), nguong_loi_cho_phep: Number($('#ttThreshold').val()) };
                } else {
                    chiTiet = { luong_co_ban: Number($('#vpSalary').val()), he_so_luong: Number($('#vpCoeff').val()), so_nguoi_phu_thuoc: Number($('#vpDependents').val()), chuc_danh: $('#vpTitle').val().trim() };
                }
                var numericOk = Object.keys(chiTiet).every(function (k) {
                    return typeof chiTiet[k] !== 'number' || (!isNaN(chiTiet[k]) && chiTiet[k] >= 0);
                });
                if (!numericOk) { return MM.modalError($modal, 'Các trường số không được âm hoặc để trống.'); }

                var payload = {
                    ma_don_vi: $('#feDept').val(),
                    ho_ten: name,
                    ngay_sinh: dob,
                    gioi_tinh: $('#feGender').val(),
                    so_cccd: cccd,
                    so_dien_thoai: phone,
                    ngay_vao_lam: join,
                    loai_nhan_vien: group,
                    che_do_thai_san: $('#feMaternity').val() === '1',
                    trang_thai: $('#feStatus').val(),
                    chi_tiet: chiTiet
                };
                var action = isEdit ? MM.api.put('employees', emp.ma_nv, payload) : MM.api.post('employees', Object.assign({ ma_nv: code }, payload));
                action.then(function () {
                    close();
                    MM.flash(isEdit ? 'Đã cập nhật hồ sơ nhân sự.' : 'Đã tạo hồ sơ nhân sự mới.');
                    return load();
                }).catch(function (error) { MM.modalError($modal, error.message); });
            }
        });
    }

    function load() {
        return Promise.all([MM.api.get('employees'), MM.api.get('departments'), MM.api.get('salaryHistory')]).then(function (result) {
            employees = result[0];
            departments = result[1];
            salaryHistory = result[2];
            deptMap = MM.map(departments, 'ma_don_vi');
            if (!canEditEmployee) {
                $('#empActorNotice').html('<div class="notice notice-warning">Tài khoản quản trị chưa gắn hồ sơ nhân viên: có thể xem và thêm hồ sơ nhưng không thể sửa hồ sơ hiện có. '
                    + 'Thay đổi lương, đơn giá, bậc tay nghề hoặc phụ cấp độc hại cần ghi nhận người duyệt là nhân viên. Vui lòng dùng tài khoản HR có hồ sơ nhân viên.</div>');
            }
            $('#empDept').html(MM.options(departments.reduce(function (acc, d) { acc[d.ma_don_vi] = d.ten_don_vi; return acc; }, {}), $('#empDept').val(), true, 'Tất cả đơn vị'));
            render();
        }).catch(function (error) {
            $('#empTable').html(MM.empty('Không tải được dữ liệu', error.message, 'glyphicon-warning-sign'));
        });
    }

    $('#empSearch').on('input', render);
    $('#empGroup, #empDept, #empStatus').on('change', render);
    $('#addEmployee').on('click', function () { openForm(null); });
    $('#empTable').on('click', '[data-view]', function () {
        var code = $(this).data('view');
        viewEmployee(employees.filter(function (e) { return e.ma_nv === code; })[0]);
    });
    $('#empTable').on('click', '[data-edit]', function () {
        var code = $(this).data('edit');
        openForm(employees.filter(function (e) { return e.ma_nv === code; })[0]);
    });

    load();
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
