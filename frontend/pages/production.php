<?php
$PAGE = [
    'title' => 'Phiếu sản lượng',
    'heading' => 'Phiếu sản lượng',
    'caption' => 'Tổ trưởng ghi nhận sản lượng theo ngày. Phiếu chỉ được tính lương sau khi KCS xác nhận.',
    'active' => 'production',
    'roles' => ['ADMIN', 'TO_TRUONG'],
];
require __DIR__ . '/../includes/header.php';
?>

<div class="notice notice-info">
    Quy trình: <strong>Mới nhập → Chờ KCS → Đã xác nhận</strong> hoặc <strong>Trả lại sửa → Chờ KCS</strong>.
    Chỉ phiếu <strong>Đã xác nhận</strong> mới được dùng để tính lương về sau.
</div>
<div id="actorNotice"></div>

<div class="card-panel">
    <div class="toolbar">
        <input type="date" class="form-control" id="fltDate">
        <select class="form-control" id="fltLine"></select>
        <select class="form-control" id="fltEmployee"></select>
        <select class="form-control" id="fltStatus"></select>
        <span class="spacer"></span>
        <button type="button" class="btn btn-primary" id="addSlip"><span class="glyphicon glyphicon-plus"></span> Tạo phiếu</button>
    </div>
    <div id="slipTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
</div>

<script>
window.MM_PAGE = function (MM) {
    var session = MM.session;
    var canCreate = !!session.ma_nv;
    var isAdmin = session.vai_tro === 'ADMIN';
    var myLine = isAdmin ? null : session.ma_don_vi;
    var slips = [];
    var operations = [];
    var employees = [];
    var departments = [];
    var opMap = {};
    var empMap = {};

    $('#fltStatus').html(MM.options({ MOI_NHAP: 'Mới nhập', CHO_KCS: 'Chờ KCS', DA_XAC_NHAN: 'Đã xác nhận', TRA_LAI_SUA: 'Trả lại sửa' }, '', true, 'Tất cả trạng thái'));

    function canEdit(slip) { return slip.trang_thai === 'MOI_NHAP' || slip.trang_thai === 'TRA_LAI_SUA'; }
    function lineProduct(maDonVi) {
        var found = slips.filter(function (s) { return s.ma_don_vi === maDonVi && opMap[s.ma_cong_doan]; })[0];
        if (found) { return opMap[found.ma_cong_doan].ma_hang; }
        return maDonVi === 'CHUYEN_02' ? 'SO_MI_2026B' : 'POLO_XK_2026A';
    }
    function visibleSlips() {
        return slips.filter(function (s) { return isAdmin || s.ma_don_vi === myLine; });
    }

    function fillFilters() {
        var lineOptions = {};
        departments.filter(function (d) { return d.loai_don_vi === 'CHUYEN_MAY'; }).forEach(function (d) { lineOptions[d.ma_don_vi] = d.ten_don_vi; });
        if (myLine) {
            $('#fltLine').html('<option value="' + MM.escape(myLine) + '" selected>' + MM.escape(lineOptions[myLine] || myLine) + '</option>');
            $('#fltLine').prop('disabled', true);
        } else {
            $('#fltLine').html(MM.options(lineOptions, $('#fltLine').val(), true, 'Tất cả chuyền'));
        }
        var scoped = visibleSlips();
        var empOptions = {};
        employees.filter(function (e) { return scoped.some(function (s) { return s.ma_nv === e.ma_nv; }) || (myLine && e.ma_don_vi === myLine); })
            .forEach(function (e) { empOptions[e.ma_nv] = e.ma_nv + ' · ' + e.ho_ten; });
        $('#fltEmployee').html(MM.options(empOptions, $('#fltEmployee').val(), true, 'Tất cả nhân viên'));
    }

    function render() {
        var date = $('#fltDate').val();
        var line = myLine || $('#fltLine').val();
        var employee = $('#fltEmployee').val();
        var status = $('#fltStatus').val();
        var rows = visibleSlips().filter(function (s) {
            return (!date || s.ngay_lam_viec === date) && (!line || s.ma_don_vi === line)
                && (!employee || s.ma_nv === employee) && (!status || s.trang_thai === status);
        }).sort(function (a, b) {
            return a.ngay_lam_viec === b.ngay_lam_viec ? b.ma_phieu - a.ma_phieu : (a.ngay_lam_viec < b.ngay_lam_viec ? 1 : -1);
        });

        MM.renderTable('#slipTable', {
            rows: rows,
            emptyTitle: 'Không có phiếu sản lượng',
            emptyHint: 'Thử đổi bộ lọc hoặc tạo phiếu mới.',
            columns: [
                { label: 'Phiếu', render: function (s) { return '#' + s.ma_phieu; } },
                { label: 'Ngày', render: function (s) { return MM.date(s.ngay_lam_viec); } },
                { label: 'Nhân viên', render: function (s) {
                    var nv = empMap[s.ma_nv];
                    return nv ? '<strong>' + MM.escape(nv.ho_ten) + '</strong><div class="text-muted small">' + MM.escape(nv.ma_nv) + '</div>' : MM.escape(s.ma_nv);
                } },
                { label: 'Công đoạn', render: function (s) {
                    var op = opMap[s.ma_cong_doan];
                    return op ? MM.escape(op.ten_cong_doan) : MM.escape(s.ma_cong_doan);
                } },
                { label: 'Nhập', cls: 'num', render: function (s) { return MM.number(s.so_luong_nhap); } },
                { label: 'KCS (đạt / sửa / hỏng)', cls: 'num', render: function (s) {
                    if (s.trang_thai === 'MOI_NHAP' || s.trang_thai === 'CHO_KCS') { return '<span class="text-muted">Chưa kiểm</span>'; }
                    return MM.number(s.so_luong_dat) + ' / ' + MM.number(s.so_luong_sua_lai) + ' / ' + MM.number(s.so_luong_hong);
                } },
                { label: 'Trạng thái', render: function (s) { return MM.badge(s.trang_thai); } },
                { label: 'Thao tác', cls: 'actions', render: function (s) {
                    var html = '';
                    if (canEdit(s)) { html += '<button class="btn btn-default btn-xs" data-edit="' + s.ma_phieu + '">Sửa</button>'; }
                    if (canEdit(s)) {
                        html += '<button class="btn btn-primary btn-xs" data-submit="' + s.ma_phieu + '">' + (s.trang_thai === 'TRA_LAI_SUA' ? 'Nộp lại KCS' : 'Gửi KCS') + '</button>';
                    }
                    if (s.trang_thai === 'MOI_NHAP') { html += '<button class="btn btn-default btn-xs" data-delete="' + s.ma_phieu + '">Xóa</button>'; }
                    if (s.trang_thai === 'TRA_LAI_SUA' && s.ghi_chu_kcs) {
                        html += '<span class="text-warning small" title="' + MM.escape(s.ghi_chu_kcs) + '"><span class="glyphicon glyphicon-comment"></span></span>';
                    }
                    return html || '<span class="text-muted">—</span>';
                } }
            ],
            footer: 'Hiển thị ' + rows.length + ' phiếu. Tổng nhập: <strong>' + MM.number(MM.sum(rows, function (s) { return s.so_luong_nhap; })) + '</strong> sản phẩm.'
        });
    }

    function openForm(slip) {
        var isEdit = !!slip;
        if (!isEdit && !canCreate) { return MM.flash('Tài khoản quản trị chưa gắn hồ sơ nhân viên nên không thể tạo phiếu sản lượng (cần ghi nhận người nhập là nhân viên). Vui lòng dùng tài khoản Tổ trưởng có hồ sơ nhân viên.', 'warning'); }
        var line = slip ? slip.ma_don_vi : (myLine || $('#fltLine').val() || (departments.filter(function (d) { return d.loai_don_vi === 'CHUYEN_MAY'; })[0] || {}).ma_don_vi);
        if (!line) { return MM.flash('Chưa có chuyền may để tạo phiếu.', 'warning'); }
        var product = lineProduct(line);
        var lineEmployees = employees.filter(function (e) { return e.ma_don_vi === line && e.loai_nhan_vien === 'MAY_KHOAN'; });
        if (!lineEmployees.length) { return MM.flash('Chuyền này chưa có công nhân may.', 'warning'); }
        var lineOps = operations.filter(function (o) { return o.ma_hang === product; });
        if (!lineOps.length) { return MM.flash('Mã hàng của chuyền chưa có công đoạn.', 'warning'); }

        MM.openModal({
            title: isEdit ? 'Sửa phiếu #' + slip.ma_phieu : 'Tạo phiếu sản lượng',
            size: 'modal-lg',
            body: MM.modalForm([
                { label: 'Chuyền', input: '<input class="form-control" value="' + MM.escape(line) + '" readonly>' },
                { label: 'Nhân viên', input: '<select class="form-control" id="fsEmployee">' + lineEmployees.map(function (e) {
                    return '<option value="' + e.ma_nv + '"' + (slip && slip.ma_nv === e.ma_nv ? ' selected' : '') + '>' + MM.escape(e.ma_nv + ' · ' + e.ho_ten) + '</option>';
                }).join('') + '</select>' },
                { label: 'Công đoạn', input: '<select class="form-control" id="fsOperation">' + lineOps.map(function (o) {
                    return '<option value="' + o.ma_cong_doan + '"' + (slip && slip.ma_cong_doan === o.ma_cong_doan ? ' selected' : '') + '>' + MM.escape(o.ten_cong_doan + ' · ' + o.ma_cong_doan) + '</option>';
                }).join('') + '</select>' },
                { label: 'Ngày làm việc', input: '<input type="date" class="form-control" id="fsDate" value="' + (slip ? slip.ngay_lam_viec : (MM.todayISO())) + '">' },
                { label: 'Số lượng nhập', input: '<input type="number" min="1" max="5000" class="form-control" id="fsQty" value="' + (slip ? slip.so_luong_nhap : 0) + '">', hint: 'Số sản phẩm hoàn thành trong ngày, chưa phân loại KCS.' }
            ]),
            saveLabel: isEdit ? 'Lưu phiếu' : 'Tạo phiếu nháp',
            onSave: function ($modal, close) {
                var maNv = $('#fsEmployee').val();
                var maCongDoan = $('#fsOperation').val();
                var date = $('#fsDate').val();
                var qty = Number($('#fsQty').val());
                if (!date) { return MM.modalError($modal, 'Vui lòng chọn ngày làm việc.'); }
                if (!(qty >= 1 && qty <= 5000)) { return MM.modalError($modal, 'Số lượng nhập phải từ 1 đến 5000.'); }
                var duplicate = slips.some(function (s) {
                    return s.ma_nv === maNv && s.ma_cong_doan === maCongDoan && s.ngay_lam_viec === date
                        && (!slip || s.ma_phieu !== slip.ma_phieu) && s.trang_thai !== 'DA_HUY';
                });
                if (duplicate) { return MM.modalError($modal, 'Nhân viên đã có phiếu cho công đoạn này trong ngày. Hãy sửa phiếu cũ.'); }

                if (isEdit) {
                    MM.api.put('productionSlips', slip.ma_phieu, {
                        ma_nv: maNv, ma_cong_doan: maCongDoan, ngay_lam_viec: date, so_luong_nhap: qty,
                        so_luong_dat: 0, so_luong_sua_lai: 0, so_luong_hong: 0
                    }).then(function () { close(); MM.flash('Đã lưu phiếu. Phiếu quay về trạng thái mới nhập.'); return reload(); })
                        .catch(function (error) { MM.modalError($modal, error.message); });
                } else {
                    MM.api.post('productionSlips', {
                        ma_nv: maNv,
                        ma_cong_doan: maCongDoan,
                        ma_don_vi: line,
                        ngay_lam_viec: date,
                        so_luong_nhap: qty,
                        so_luong_dat: 0,
                        so_luong_sua_lai: 0,
                        so_luong_hong: 0,
                        trang_thai: 'MOI_NHAP',
                        nguoi_nhap: session.ma_nv || session.username,
                        nguoi_kiem_kcs: null,
                        ghi_chu_kcs: ''
                    }).then(function () { close(); MM.flash('Đã tạo phiếu nháp.'); return reload(); })
                        .catch(function (error) { MM.modalError($modal, error.message); });
                }
            }
        });
    }

    function submitSlip(slip) {
        if (!window.confirm('Gửi phiếu #' + slip.ma_phieu + ' cho KCS kiểm định?')) { return; }
        MM.api.put('productionSlips', slip.ma_phieu, { trang_thai: 'CHO_KCS', so_luong_dat: 0, so_luong_sua_lai: 0, so_luong_hong: 0, ghi_chu_kcs: '' })
            .then(function () { MM.flash('Đã gửi phiếu #' + slip.ma_phieu + ' cho KCS.'); return reload(); })
            .catch(function (error) { MM.flash(error.message, 'danger'); });
    }

    function reload() {
        return MM.api.get('productionSlips').then(function (rows) {
            slips = rows;
            fillFilters();
            render();
        });
    }

    function initialLoad() {
        return Promise.all([MM.api.get('productionSlips'), MM.api.get('operations'), MM.api.get('employees'), MM.api.get('departments')]).then(function (result) {
            slips = result[0];
            operations = result[1];
            employees = result[2];
            departments = result[3];
            opMap = MM.map(operations, 'ma_cong_doan');
            empMap = MM.map(employees, 'ma_nv');
            if (!canCreate) {
                $('#addSlip').prop('disabled', true).attr('title', 'Cần tài khoản gắn hồ sơ nhân viên để tạo phiếu.');
                $('#actorNotice').html('<div class="notice notice-warning">Tài khoản quản trị chưa gắn hồ sơ nhân viên: có thể xem và sửa phiếu hiện có nhưng không thể tạo phiếu sản lượng mới. '
                    + 'Vui lòng dùng tài khoản Tổ trưởng có hồ sơ nhân viên để nhập sản lượng.</div>');
            }
            fillFilters();
            render();
        }).catch(function (error) {
            $('#slipTable').html(MM.empty('Không tải được dữ liệu', error.message, 'glyphicon-warning-sign'));
        });
    }

    $('#fltDate, #fltLine, #fltEmployee, #fltStatus').on('change', render);
    $('#addSlip').on('click', function () { openForm(null); });
    $('#slipTable').on('click', '[data-edit]', function () {
        var id = Number($(this).data('edit'));
        openForm(slips.filter(function (s) { return s.ma_phieu === id; })[0]);
    });
    $('#slipTable').on('click', '[data-submit]', function () {
        var id = Number($(this).data('submit'));
        submitSlip(slips.filter(function (s) { return s.ma_phieu === id; })[0]);
    });
    $('#slipTable').on('click', '[data-delete]', function () {
        var id = Number($(this).data('delete'));
        if (!window.confirm('Xóa phiếu nháp #' + id + '?')) { return; }
        MM.api.remove('productionSlips', id).then(function () { MM.flash('Đã xóa phiếu nháp.'); return reload(); })
            .catch(function (error) { MM.flash(error.message, 'danger'); });
    });

    initialLoad();
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
