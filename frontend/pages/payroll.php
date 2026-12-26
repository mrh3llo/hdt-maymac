<?php
$PAGE = [
    'title' => 'Bảng lương',
    'heading' => 'Bảng lương',
    'caption' => 'Tính lương, rà soát và chốt kỳ theo chính sách đã duyệt.',
    'active' => 'payroll',
    'roles' => ['ADMIN', 'KE_TOAN'],
];
require __DIR__ . '/../includes/header.php';
?>

<div class="card-panel">
    <div class="toolbar">
        <select class="form-control" id="payPeriod"></select>
        <span class="spacer"></span>
        <button type="button" class="btn btn-primary" id="calcPayroll"><span class="glyphicon glyphicon-flash"></span> Tính lương</button>
        <button type="button" class="btn btn-default" id="closePeriod"><span class="glyphicon glyphicon-lock"></span> Chốt kỳ</button>
    </div>
    <div id="prereq"></div>
    <div class="stat-grid" id="paySummary"></div>
    <div id="payrollTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
</div>

<script>
window.MM_PAGE = function (MM) {
    var periods = [];
    var payslips = [];
    var employees = [];
    var departments = [];
    var productionSlips = [];
    var locks = [];
    var empMap = {};
    var deptMap = {};

    function period() { return periods.filter(function (p) { return p.ma_ky_luong === $('#payPeriod').val(); })[0]; }
    function lockOf(maKy) { return locks.filter(function (l) { return l.ma_ky_luong === maKy; })[0] || { locked: false }; }
    function slipsOf(maKy) { return payslips.filter(function (p) { return p.ma_ky_luong === maKy; }); }

    function blockers(p) {
        var pending = productionSlips.filter(function (s) {
            return s.ngay_lam_viec >= p.ngay_bat_dau && s.ngay_lam_viec <= p.ngay_ket_thuc
                && (s.trang_thai === 'CHO_KCS' || s.trang_thai === 'TRA_LAI_SUA');
        });
        var drafts = productionSlips.filter(function (s) {
            return s.ngay_lam_viec >= p.ngay_bat_dau && s.ngay_lam_viec <= p.ngay_ket_thuc && s.trang_thai === 'MOI_NHAP';
        });
        return { pending: pending, drafts: drafts, locked: lockOf(p.ma_ky_luong).locked };
    }

    function renderPrereq() {
        var p = period();
        if (!p) { $('#prereq').empty(); return; }
        var b = blockers(p);
        var html = '';
        if (p.trang_thai === 'DA_KHOA') {
            html += '<div class="notice notice-info"><strong>Kỳ ' + p.thang + '/' + p.nam + ' đã chốt.</strong> Phiếu lương là bản ghi đã khóa, không thể tính lại.</div>';
        } else {
            var items = [];
            items.push(b.locked
                ? '<li><span class="text-success glyphicon glyphicon-ok"></span> Bảng công đã khóa.</li>'
                : '<li><span class="text-danger glyphicon glyphicon-remove"></span> Bảng công <strong>chưa khóa</strong> — vào trang Chấm công để khóa.</li>');
            items.push(b.pending.length
                ? '<li><span class="text-danger glyphicon glyphicon-remove"></span> Còn <strong>' + b.pending.length + '</strong> phiếu sản lượng chờ KCS hoặc trả lại sửa — chặn tính lương.</li>'
                : '<li><span class="text-success glyphicon glyphicon-ok"></span> Không còn phiếu chờ KCS hay trả lại sửa.</li>');
            if (b.drafts.length) {
                items.push('<li><span class="text-muted glyphicon glyphicon-info-sign"></span> Có ' + b.drafts.length + ' phiếu nháp sản lượng — không chặn tính lương nhưng nên rà soát.</li>');
            }
            html += '<div class="notice ' + (b.locked && !b.pending.length ? 'notice-info' : 'notice-danger') + '">'
                + '<strong>Điều kiện tính lương kỳ ' + p.thang + '/' + p.nam + ':</strong><ul style="margin:8px 0 0;padding-left:20px">' + items.join('') + '</ul></div>';
        }
        $('#prereq').html(html);
    }

    function renderSummary() {
        var p = period();
        var slips = p ? slipsOf(p.ma_ky_luong) : [];
        var net = MM.sum(slips, function (s) { return s.luong_thuc_lanh; });
        var deductions = MM.sum(slips, function (s) { return s.tong_khau_tru; });
        var status = slips.length ? slips[0].trang_thai : 'CHUA_TINH';
        var cards = [
            ['glyphicon-duplicate', 'Số phiếu lương', MM.number(slips.length), slips.length ? 'Đủ ' + MM.number(employees.length) + ' nhân sự?' : 'Chưa tính'],
            ['glyphicon-usd', 'Tổng lương thực lãnh', slips.length ? MM.money(net) : '—', 'Theo kết quả tính lương'],
            ['glyphicon-minus-sign', 'Tổng khấu trừ', slips.length ? MM.money(deductions) : '—', 'Bảo hiểm, KCS, vi phạm, thuế'],
            ['glyphicon-info-sign', 'Trạng thái phiếu', status === 'DA_CHOT' ? 'Đã chốt' : (status === 'BAN_NHAP' ? 'Bản nháp' : 'Chưa tính'), status === 'DA_CHOT' ? 'Phiếu lương đã khóa' : 'Cần xác nhận trước khi chốt']
        ];
        $('#paySummary').html(cards.map(function (c) {
            return '<div class="stat-card"><div class="stat-icon"><span class="glyphicon ' + c[0] + '"></span></div><div>'
                + '<div class="stat-label">' + MM.escape(c[1]) + '</div><div class="stat-value">' + c[2] + '</div>'
                + '<div class="stat-hint">' + MM.escape(c[3]) + '</div></div></div>';
        }).join(''));
    }

    function renderTable() {
        var p = period();
        var slips = p ? slipsOf(p.ma_ky_luong) : [];
        slips = slips.slice().sort(function (a, b) { return a.ma_nv < b.ma_nv ? -1 : 1; });

        MM.renderTable('#payrollTable', {
            rows: slips,
            emptyTitle: 'Chưa có bảng lương cho kỳ này',
            emptyHint: 'Kiểm tra điều kiện rồi bấm "Tính lương".',
            emptyIcon: 'glyphicon-usd',
            columns: [
                { label: 'Nhân viên', render: function (s) {
                    var e = empMap[s.ma_nv];
                    return e ? '<strong>' + MM.escape(e.ho_ten) + '</strong><div class="text-muted small">' + MM.escape(e.ma_nv) + '</div>' : MM.escape(s.ma_nv);
                } },
                { label: 'Nhóm lương', render: function (s) { return '<span class="badge-soft badge-muted">' + MM.escape(MM.groupLabel(s.loai_nv_tai_thoi_diem)) + '</span>'; } },
                { label: 'Đơn vị', render: function (s) {
                    var e = empMap[s.ma_nv];
                    return e && deptMap[e.ma_don_vi] ? MM.escape(deptMap[e.ma_don_vi].ten_don_vi) : '—';
                } },
                { label: 'Thu nhập', cls: 'num', render: function (s) { return MM.money(s.tong_thu_nhap); } },
                { label: 'Phụ cấp', cls: 'num', render: function (s) { return MM.money(s.tong_phu_cap_thuong); } },
                { label: 'Khấu trừ', cls: 'num', render: function (s) { return MM.money(s.tong_khau_tru); } },
                { label: 'Thực lãnh', cls: 'num', render: function (s) { return '<strong>' + MM.money(s.luong_thuc_lanh) + '</strong>'; } },
                { label: 'Trạng thái', render: function (s) { return MM.badge(s.trang_thai); } },
                { label: 'Thao tác', cls: 'actions', render: function (s) {
                    return '<button class="btn btn-default btn-xs" data-sheet="' + MM.escape(s.ma_phieu_luong) + '">Xem phiếu</button>';
                } }
            ],
            footer: 'Tổng ' + slips.length + ' phiếu. Tổng thực lãnh: <strong>' + (slips.length ? MM.money(MM.sum(slips, function (s) { return s.luong_thuc_lanh; })) : '—') + '</strong>.'
        });
    }

    function render() {
        renderPrereq();
        renderSummary();
        renderTable();
        var p = period();
        var slips = p ? slipsOf(p.ma_ky_luong) : [];
        var b = p ? blockers(p) : { locked: false, pending: [] };
        var closed = p && p.trang_thai === 'DA_KHOA';
        var canCalc = p && !closed && b.locked && !b.pending.length;
        $('#calcPayroll').prop('disabled', !canCalc)
            .attr('title', canCalc ? '' : 'Cần khóa công và xử lý hết phiếu chờ KCS/trả lại sửa.')
            .html('<span class="glyphicon glyphicon-flash"></span> ' + (slips.length ? 'Tính lại bản nháp' : 'Tính lương'));
        var canClose = p && !closed && slips.length > 0 && slips.every(function (s) { return s.trang_thai === 'BAN_NHAP'; });
        $('#closePeriod').prop('disabled', !canClose)
            .attr('title', canClose ? '' : 'Cần có đủ phiếu nháp trước khi chốt kỳ.');
    }

    function calculate() {
        var p = period();
        if (!p) { return; }
        var b = blockers(p);
        if (!b.locked || b.pending.length) { return MM.flash('Chưa đủ điều kiện tính lương.', 'warning'); }
        var existing = slipsOf(p.ma_ky_luong);
        if (existing.length && !window.confirm('Kỳ này đã có bản nháp. Tính lại sẽ ghi đè toàn bộ phiếu nháp. Tiếp tục?')) { return; }

        $('#calcPayroll').prop('disabled', true);
        MM.api.request('POST', '/payrollPeriods/' + encodeURIComponent(p.ma_ky_luong) + '/calculate', { confirm: existing.length > 0 })
            .then(function () { MM.flash('Đã tính lương và lưu bản nháp.'); return reload(); })
            .catch(function (error) { MM.flash(error.message, 'danger'); })
            .finally(render);
    }

    function closePeriod() {
        var p = period();
        var slips = slipsOf(p.ma_ky_luong);
        if (!slips.length) { return MM.flash('Chưa có phiếu lương để chốt.', 'warning'); }
        if (!window.confirm('Chốt kỳ ' + p.thang + '/' + p.nam + '? Sau khi chốt, phiếu lương chuyển trạng thái Đã chốt và không thể tính lại.')) { return; }

        $('#closePeriod').prop('disabled', true);
        MM.api.request('POST', '/payrollPeriods/' + encodeURIComponent(p.ma_ky_luong) + '/close')
            .then(function () { MM.flash('Đã chốt kỳ và khóa phiếu lương.'); return reload(); })
            .catch(function (error) { MM.flash(error.message, 'danger'); })
            .finally(render);
    }

    function viewSheet(slip) {
        var emp = empMap[slip.ma_nv];
        var p = periods.filter(function (x) { return x.ma_ky_luong === slip.ma_ky_luong; })[0];
        var html = MM.payslipHtml(slip, { employee: emp, periodLabel: p ? p.thang + '/' + p.nam : slip.ma_ky_luong });
        MM.openModal({
            title: 'Phiếu lương ' + slip.ma_nv,
            size: 'modal-lg',
            saveLabel: 'Đóng',
            body: '<div class="no-print" style="text-align:right;margin-bottom:10px">'
                + '<button type="button" class="btn btn-primary btn-sm" id="printPayslip"><span class="glyphicon glyphicon-print"></span> In phiếu</button></div>'
                + html,
            onOpen: function ($modal) {
                $modal.find('#printPayslip').on('click', function () { MM.printHtml(html, 'Phiếu lương ' + slip.ma_nv); });
            },
            onSave: function ($modal, close) { close(); }
        });
    }

    function reload() {
        return Promise.all([MM.api.get('payslips'), MM.api.get('payrollPeriods'), MM.api.get('attendanceLocks')]).then(function (result) {
            payslips = result[0];
            periods = result[1];
            locks = result[2];
            render();
        });
    }

    function initialLoad() {
        return MM.api.snapshot().then(function (data) {
            periods = data.payrollPeriods;
            payslips = data.payslips;
            employees = data.employees;
            departments = data.departments;
            productionSlips = data.productionSlips;
            locks = data.attendanceLocks;
            empMap = MM.map(employees, 'ma_nv');
            deptMap = MM.map(departments, 'ma_don_vi');
            var open = periods.filter(function (p) { return p.trang_thai !== 'DA_KHOA'; })[0] || periods[periods.length - 1];
            $('#payPeriod').html(MM.options(periods.reduce(function (acc, p) { acc[p.ma_ky_luong] = 'Tháng ' + p.thang + '/' + p.nam + ' · ' + MM.label(p.trang_thai); return acc; }, {}), open ? open.ma_ky_luong : ''));
            render();
        }).catch(function (error) {
            $('#payrollTable').html(MM.empty('Không tải được dữ liệu', error.message, 'glyphicon-warning-sign'));
        });
    }

    $('#payPeriod').on('change', render);
    $('#calcPayroll').on('click', calculate);
    $('#closePeriod').on('click', closePeriod);
    $('#payrollTable').on('click', '[data-sheet]', function () {
        var id = $(this).data('sheet');
        viewSheet(payslips.filter(function (s) { return s.ma_phieu_luong === id; })[0]);
    });

    initialLoad();
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
