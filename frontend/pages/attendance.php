<?php
$PAGE = [
    'title' => 'Chấm công thủ công',
    'heading' => 'Chấm công thủ công',
    'caption' => 'Nhập công theo ngày và ca. Khóa bảng công trước khi tính lương.',
    'active' => 'attendance',
    'roles' => ['ADMIN', 'HR', 'TO_TRUONG'],
];
require __DIR__ . '/../includes/header.php';
?>

<div id="lockNotice"></div>

<div class="stat-grid" id="attStats"></div>

<div class="card-panel">
    <div class="toolbar">
        <select class="form-control" id="fltPeriod"></select>
        <select class="form-control" id="fltLine"></select>
        <select class="form-control" id="fltEmployee"></select>
        <select class="form-control" id="fltStatus"></select>
        <span class="spacer"></span>
        <button type="button" class="btn btn-primary" id="addAttendance"><span class="glyphicon glyphicon-plus"></span> Ghi công</button>
        <button type="button" class="btn btn-default" id="toggleLock"><span class="glyphicon glyphicon-lock"></span> Khóa/Mở khóa</button>
    </div>
    <div id="attTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
</div>

<script>
window.MM_PAGE = function (MM) {
    var session = MM.session;
    var isManager = session.vai_tro === 'ADMIN' || session.vai_tro === 'HR';
    var myLine = session.vai_tro === 'TO_TRUONG' ? session.ma_don_vi : null;
    var attendance = [];
    var supportsNotes = false;
    var employees = [];
    var departments = [];
    var shifts = [];
    var periods = [];
    var locks = [];
    var empMap = {};
    var deptMap = {};
    var limit = 50;

    $('#fltStatus').html(MM.options({
        DU_CONG: 'Đủ công', DI_MUON: 'Đi muộn', NGHI_CO_PHEP: 'Nghỉ có phép',
        NGHI_KHONG_PHEP: 'Nghỉ không phép', THAI_SAN_VE_SOM: 'Thai sản về sớm'
    }, '', true, 'Tất cả trạng thái'));

    function currentPeriod() {
        return periods.filter(function (p) { return p.ma_ky_luong === $('#fltPeriod').val(); })[0];
    }
    function currentLock() {
        var ma = $('#fltPeriod').val();
        return locks.filter(function (l) { return l.ma_ky_luong === ma; })[0] || { ma_ky_luong: ma, locked: false };
    }
    function isLocked() { return !!currentLock().locked; }
    function scopedEmployees() {
        return employees.filter(function (e) { return !myLine || e.ma_don_vi === myLine; });
    }
    function employeeIds() { return scopedEmployees().map(function (e) { return e.ma_nv; }); }
    function periodRecords() {
        var p = currentPeriod();
        if (!p) { return []; }
        var ids = employeeIds();
        return attendance.filter(function (a) {
            return ids.indexOf(a.ma_nv) >= 0 && a.ngay_cham_cong >= p.ngay_bat_dau && a.ngay_cham_cong <= p.ngay_ket_thuc;
        });
    }

    function fillPeriods() {
        var options = {};
        periods.forEach(function (p) { options[p.ma_ky_luong] = 'Tháng ' + p.thang + '/' + p.nam + (p.trang_thai === 'DA_KHOA' ? ' (đã khóa)' : ''); });
        var selected = $('#fltPeriod').val() || (periods.filter(function (p) { return p.trang_thai === 'DANG_MO'; })[0] || periods[periods.length - 1] || {}).ma_ky_luong;
        $('#fltPeriod').html(MM.options(options, selected));
    }

    function fillLineFilter() {
        var options = {};
        departments.filter(function (d) { return d.loai_don_vi !== 'VAN_PHONG'; }).forEach(function (d) { options[d.ma_don_vi] = d.ten_don_vi; });
        if (myLine) {
            $('#fltLine').html('<option value="' + MM.escape(myLine) + '" selected>' + MM.escape(options[myLine] || myLine) + '</option>').prop('disabled', true);
        } else {
            $('#fltLine').html(MM.options(options, $('#fltLine').val(), true, 'Tất cả đơn vị'));
        }
    }

    function fillEmployeeFilter() {
        var line = myLine || $('#fltLine').val();
        var options = {};
        employees.filter(function (e) { return !line || e.ma_don_vi === line; }).forEach(function (e) { options[e.ma_nv] = e.ma_nv + ' · ' + e.ho_ten; });
        $('#fltEmployee').html(MM.options(options, $('#fltEmployee').val(), true, 'Tất cả nhân viên'));
    }

    function renderLock() {
        var lock = currentLock();
        var p = currentPeriod();
        if (!p) { $('#lockNotice').empty(); return; }
        if (lock.locked) {
            $('#lockNotice').html('<div class="notice notice-warning"><strong>Bảng công tháng ' + p.thang + '/' + p.nam + ' đã khóa.</strong> '
                + 'Không thể sửa công của kỳ này. ' + (lock.locked_at ? 'Khóa lúc ' + MM.dateTime(lock.locked_at) + ' bởi ' + MM.escape(lock.locked_by || '—') + '.' : '')
                + (isManager ? ' Bấm "Khóa/Mở khóa" để mở lại nếu cần.' : '') + '</div>');
            $('#toggleLock').prop('disabled', !isManager).text(lock.locked ? 'Mở khóa bảng công' : 'Khóa bảng công');
        } else {
            $('#lockNotice').html('<div class="notice notice-info">Bảng công tháng ' + p.thang + '/' + p.nam + ' đang mở. '
                + 'Cần khóa công trước khi chạy bảng lương kỳ này.</div>');
            $('#toggleLock').prop('disabled', !isManager).text('Khóa bảng công');
        }
        $('#addAttendance').prop('disabled', lock.locked);
    }

    function renderStats() {
        var records = periodRecords();
        var cong = MM.sum(records, function (a) { return a.so_cong_ghi_nhan; });
        var ot = MM.sum(records, function (a) { return a.so_gio_ot; });
        var absent = records.filter(function (a) { return a.trang_thai_cong === 'NGHI_KHONG_PHEP'; }).length;
        var late = records.filter(function (a) { return a.trang_thai_cong === 'DI_MUON'; }).length;
        var cards = [
            ['glyphicon-calendar', 'Bản ghi công', MM.number(records.length), 'Trong kỳ đang chọn'],
            ['glyphicon-time', 'Tổng ngày công', MM.number(cong) + ' công', 'Cộng số công ghi nhận'],
            ['glyphicon-dashboard', 'Giờ làm thêm', MM.number(ot) + ' giờ', 'OT theo bản ghi công'],
            ['glyphicon-warning-sign', 'Đi muộn / vắng', MM.number(late) + ' / ' + MM.number(absent), 'Cần rà soát trước khóa']
        ];
        $('#attStats').html(cards.map(function (c) {
            return '<div class="stat-card"><div class="stat-icon"><span class="glyphicon ' + c[0] + '"></span></div><div>'
                + '<div class="stat-label">' + MM.escape(c[1]) + '</div><div class="stat-value">' + c[2] + '</div>'
                + '<div class="stat-hint">' + MM.escape(c[3]) + '</div></div></div>';
        }).join(''));
    }

    function filtered() {
        var line = myLine || $('#fltLine').val();
        var employee = $('#fltEmployee').val();
        var status = $('#fltStatus').val();
        return periodRecords().filter(function (a) {
            var emp = empMap[a.ma_nv];
            return (!line || (emp && emp.ma_don_vi === line)) && (!employee || a.ma_nv === employee)
                && (!status || a.trang_thai_cong === status);
        }).sort(function (a, b) {
            return a.ngay_cham_cong === b.ngay_cham_cong ? (a.ma_nv < b.ma_nv ? -1 : 1) : (a.ngay_cham_cong < b.ngay_cham_cong ? 1 : -1);
        });
    }

    function render() {
        renderLock();
        renderStats();
        var rows = filtered();
        var page = rows.slice(0, limit);
        var locked = isLocked();

        var columns = [
            { label: 'Ngày', render: function (a) { return MM.date(a.ngay_cham_cong); } },
            { label: 'Nhân viên', render: function (a) {
                var emp = empMap[a.ma_nv];
                return emp ? '<strong>' + MM.escape(emp.ho_ten) + '</strong><div class="text-muted small">' + MM.escape(emp.ma_nv + ' · ' + (deptMap[emp.ma_don_vi] ? deptMap[emp.ma_don_vi].ten_don_vi : emp.ma_don_vi)) + '</div>' : MM.escape(a.ma_nv);
            } },
            { label: 'Ca', render: function (a) {
                var shift = shifts.filter(function (s) { return s.ma_ca === a.ma_ca; })[0];
                return shift ? MM.escape(shift.ten_ca) + '<div class="text-muted small">' + shift.gio_bat_dau + '–' + shift.gio_ket_thuc + '</div>' : MM.escape(a.ma_ca);
            } },
            { label: 'Công', cls: 'num', render: function (a) { return MM.number(a.so_cong_ghi_nhan); } },
            { label: 'OT', cls: 'num', render: function (a) { return a.so_gio_ot ? MM.number(a.so_gio_ot) + ' giờ' : '—'; } },
            { label: 'Trạng thái', render: function (a) { return MM.badge(a.trang_thai_cong); } }
        ];
        if (supportsNotes) {
            columns.push({ label: 'Ghi chú', render: function (a) { return a.ghi_chu ? MM.escape(a.ghi_chu) : '<span class="text-muted">—</span>'; } });
        }
        columns.push({ label: 'Thao tác', cls: 'actions', render: function (a) {
            if (locked) { return '<span class="text-muted">Đã khóa</span>'; }
            return '<button class="btn btn-default btn-xs" data-edit-att="' + a.id + '">Sửa</button>'
                + (isManager ? '<button class="btn btn-default btn-xs" data-del-att="' + a.id + '">Xóa</button>' : '');
        } });
        MM.renderTable('#attTable', {
            rows: page,
            emptyTitle: 'Chưa có bản ghi công',
            emptyHint: 'Thêm bản ghi công cho kỳ này hoặc đổi bộ lọc.',
            columns: columns,
            footer: 'Hiển thị <strong>' + page.length + '</strong> / ' + rows.length + ' bản ghi.'
                + (rows.length > page.length ? ' <button type="button" class="btn btn-default btn-xs" id="loadMore">Xem thêm 50</button>' : '')
        });
    }

    function openForm(record) {
        var isEdit = !!record;
        var p = currentPeriod();
        if (!p) { return MM.flash('Chưa chọn kỳ lương.', 'warning'); }
        var line = myLine || $('#fltLine').val() || (record && empMap[record.ma_nv] ? empMap[record.ma_nv].ma_don_vi : null);
        var scope = employees.filter(function (e) { return (!line || e.ma_don_vi === line) && (!myLine || e.ma_don_vi === myLine); });
        if (!scope.length) { return MM.flash('Không có nhân viên trong phạm vi chọn.', 'warning'); }

        MM.openModal({
            title: isEdit ? 'Sửa bản ghi công' : 'Ghi công thủ công',
            size: 'modal-lg',
            body: MM.modalForm([
                { label: 'Nhân viên', input: '<select class="form-control" id="faEmployee">' + scope.map(function (e) {
                    return '<option value="' + e.ma_nv + '"' + (record && record.ma_nv === e.ma_nv ? ' selected' : '') + '>' + MM.escape(e.ma_nv + ' · ' + e.ho_ten) + '</option>';
                }).join('') + '</select>' },
                { label: 'Ngày', input: '<input type="date" min="' + p.ngay_bat_dau + '" max="' + p.ngay_ket_thuc + '" class="form-control" id="faDate" value="' + (record ? record.ngay_cham_cong : p.ngay_bat_dau) + '">', hint: 'Chỉ trong kỳ ' + p.ngay_bat_dau + ' → ' + p.ngay_ket_thuc + '.' },
                { label: 'Ca', input: '<select class="form-control" id="faShift">' + shifts.map(function (s) {
                    return '<option value="' + s.ma_ca + '"' + (record && record.ma_ca === s.ma_ca ? ' selected' : '') + '>' + MM.escape(s.ten_ca + ' (' + s.gio_bat_dau + '–' + s.gio_ket_thuc + ')') + '</option>';
                }).join('') + '</select>' },
                { label: 'Số công', input: '<input type="number" min="0" max="1" step="0.5" class="form-control" id="faCong" value="' + (record ? record.so_cong_ghi_nhan : 1) + '">' },
                { label: 'Giờ OT', input: '<input type="number" min="0" max="8" step="0.5" class="form-control" id="faOt" value="' + (record ? record.so_gio_ot : 0) + '">' },
                { label: 'Hệ số OT', input: '<select class="form-control" id="faOtFactor">' + MM.options({1.5:'1.5 - Ngày thường',2:'2 - Cuối tuần',3:'3 - Ngày lễ'}, record ? record.he_so_ot : 1.5) + '</select>' },
                { label: 'Trạng thái', input: '<select class="form-control" id="faStatus">' + MM.options({
                    DU_CONG: 'Đủ công', DI_MUON: 'Đi muộn', NGHI_CO_PHEP: 'Nghỉ có phép',
                    NGHI_KHONG_PHEP: 'Nghỉ không phép', THAI_SAN_VE_SOM: 'Thai sản về sớm'
                }, record ? record.trang_thai_cong : 'DU_CONG') + '</select>' },
                { label: 'Ghi chú', input: supportsNotes ? '<textarea class="form-control" rows="2" id="faNote">' + MM.escape(record ? record.ghi_chu : '') + '</textarea>' : '<p class="form-control-static">CSDL hiện tại chưa hỗ trợ lưu ghi chú công.</p>' }
            ]),
            saveLabel: isEdit ? 'Lưu bản ghi' : 'Ghi công',
            onSave: function ($modal, close) {
                var maNv = $('#faEmployee').val();
                var date = $('#faDate').val();
                var ca = $('#faShift').val();
                var cong = Number($('#faCong').val());
                var ot = Number($('#faOt').val());
                var status = $('#faStatus').val();
                var note = supportsNotes ? $('#faNote').val().trim() : '';
                if (!date || date < p.ngay_bat_dau || date > p.ngay_ket_thuc) { return MM.modalError($modal, 'Ngày phải nằm trong kỳ lương đang chọn.'); }
                if (!(cong >= 0 && cong <= 1)) { return MM.modalError($modal, 'Số công phải từ 0 đến 1.'); }
                if (!(ot >= 0 && ot <= 8)) { return MM.modalError($modal, 'Giờ OT phải từ 0 đến 8.'); }
                if (supportsNotes && status !== 'DU_CONG' && status !== 'DI_MUON' && status !== 'THAI_SAN_VE_SOM' && cong > 0 && !note) {
                    return MM.modalError($modal, 'Vui lòng ghi chú cho trường hợp nghỉ hoặc đi muộn.');
                }
                var duplicate = attendance.some(function (a) {
                    return a.ma_nv === maNv && a.ngay_cham_cong === date && a.ma_ca === ca && (!record || a.id !== record.id);
                });
                if (duplicate) { return MM.modalError($modal, 'Nhân viên đã có bản ghi công ngày này với ca đã chọn.'); }

                var shift = shifts.filter(function (s) { return s.ma_ca === ca; })[0];
                var payload = {
                    ma_nv: maNv,
                    ma_ca: ca,
                    ngay_cham_cong: date,
                    so_cong_ghi_nhan: cong,
                    so_gio_ot: ot,
                    he_so_ot: ot > 0 ? Number($('#faOtFactor').val()) : 1.0,
                    trang_thai_cong: status
                };
                // Chỉ gửi ghi chú khi CSDL thực sự hỗ trợ cột này; nếu không, bỏ hẳn trường khỏi payload.
                if (supportsNotes) { payload.ghi_chu = note; }
                var action = isEdit ? MM.api.put('attendance', record.id, payload) : MM.api.post('attendance', payload);
                action.then(function () { close(); MM.flash(isEdit ? 'Đã cập nhật bản ghi công.' : 'Đã ghi công.'); return reload(); })
                    .catch(function (error) { MM.modalError($modal, error.message); });
            }
        });
    }

    function reload() {
        return MM.api.get('attendance').then(function (rows) {
            attendance = rows;
            render();
        });
    }

    function initialLoad() {
        return Promise.all([MM.api.get('attendance'), MM.api.get('employees'), MM.api.get('departments'), MM.api.get('shifts'), MM.api.get('payrollPeriods'), MM.api.get('attendanceLocks'), MM.api.get('capabilities')]).then(function (result) {
            attendance = result[0];
            employees = result[1];
            departments = result[2];
            shifts = result[3];
            periods = result[4];
            locks = result[5];
            supportsNotes = result[6].attendance_notes === true;
            empMap = MM.map(employees, 'ma_nv');
            deptMap = MM.map(departments, 'ma_don_vi');
            fillPeriods();
            fillLineFilter();
            fillEmployeeFilter();
            render();
        }).catch(function (error) {
            $('#attTable').html(MM.empty('Không tải được dữ liệu', error.message, 'glyphicon-warning-sign'));
        });
    }

    $('#fltPeriod').on('change', function () {
        limit = 50;
        fillEmployeeFilter();
        render();
    });
    $('#fltLine').on('change', function () { limit = 50; fillEmployeeFilter(); render(); });
    $('#fltEmployee, #fltStatus').on('change', function () { limit = 50; render(); });
    $('#addAttendance').on('click', function () { openForm(null); });
    $('#attTable').on('click', '#loadMore', function () { limit += 50; render(); });
    $('#attTable').on('click', '[data-edit-att]', function () {
        var id = Number($(this).data('edit-att'));
        openForm(attendance.filter(function (a) { return a.id === id; })[0]);
    });
    $('#attTable').on('click', '[data-del-att]', function () {
        var id = Number($(this).data('del-att'));
        if (!window.confirm('Xóa bản ghi công này?')) { return; }
        MM.api.remove('attendance', id).then(function () { MM.flash('Đã xóa bản ghi công.'); return reload(); })
            .catch(function (error) { MM.flash(error.message, 'danger'); });
    });
    $('#toggleLock').on('click', function () {
        if (!isManager) { return MM.flash('Chỉ quản trị hoặc nhân sự được khóa bảng công.', 'warning'); }
        var lock = currentLock();
        var p = currentPeriod();
        var next = !lock.locked;
        if (!window.confirm((next ? 'Khóa' : 'Mở khóa') + ' bảng công tháng ' + p.thang + '/' + p.nam + '?')) { return; }
        MM.api.put('attendanceLocks', p.ma_ky_luong, {
            locked: next
        }).then(function () {
            return MM.api.get('attendanceLocks').then(function (rows) { locks = rows; });
        }).then(function () {
            MM.flash(next ? 'Đã khóa bảng công.' : 'Đã mở khóa bảng công.');
            render();
        }).catch(function (error) { MM.flash(error.message, 'danger'); });
    });

    initialLoad();
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
