<?php
$PAGE = [
    'title' => 'Báo cáo & thống kê',
    'heading' => 'Báo cáo & thống kê',
    'caption' => 'Tổng hợp nhân sự, công, sản lượng và quỹ lương theo kỳ dữ liệu.',
    'active' => 'reports',
    'roles' => ['ADMIN', 'HR', 'KE_TOAN', 'TO_TRUONG'],
];
require __DIR__ . '/../includes/header.php';
?>

<div class="toolbar no-print">
    <select class="form-control" id="rpPeriod"></select>
    <span class="spacer"></span>
    <button type="button" class="btn btn-default" id="printReport"><span class="glyphicon glyphicon-print"></span> In báo cáo</button>
</div>

<div id="reportScope"></div>
<div class="stat-grid" id="rpStats"></div>

<div class="row">
    <div class="col-md-6">
        <div class="card-panel">
            <div class="card-head"><div><h2>Nhân sự theo nhóm lương</h2><div class="sub">Số người đang làm việc</div></div></div>
            <div class="chart-list" id="chartGroups"></div>
        </div>
    </div>
    <div class="col-md-6">
        <div class="card-panel">
            <div class="card-head"><div><h2>Sản lượng KCS đạt theo chuyền</h2><div class="sub">Chỉ tính phiếu đã xác nhận trong kỳ</div></div></div>
            <div class="chart-list" id="chartOutput"></div>
        </div>
    </div>
</div>

<div class="card-panel">
    <div class="card-head"><div><h2>Tổng hợp theo đơn vị</h2><div class="sub" id="unitCaption">Toàn bộ đơn vị trong phạm vi quyền.</div></div></div>
    <div id="unitTable"></div>
</div>

<div class="card-panel" id="fundPanel">
    <div class="card-head"><div><h2>Quỹ lương theo nhóm</h2><div class="sub">Từ phiếu lương đã tạo của kỳ đang chọn.</div></div></div>
    <div class="chart-list" id="chartFund"></div>
</div>

<script>
window.MM_PAGE = function (MM) {
    var session = MM.session;
    var isPayrollViewer = session.vai_tro === 'ADMIN' || session.vai_tro === 'KE_TOAN';
    var isLineManager = session.vai_tro === 'TO_TRUONG';
    var data = null;

    function period() {
        var code = $('#rpPeriod').val();
        return data.payrollPeriods.filter(function (p) { return p.ma_ky_luong === code; })[0];
    }

    function inScopeEmployee(emp) {
        return !isLineManager || emp.ma_don_vi === session.ma_don_vi;
    }

    function bar(label, value, max, text, tone) {
        var pct = max ? Math.max(2, Math.round(value / max * 100)) : 0;
        return '<div class="chart-row"><div class="chart-meta"><strong>' + MM.escape(label) + '</strong><span>' + MM.escape(text) + '</span></div>'
            + '<div class="progress progress-thin"><div class="progress-bar ' + (tone || '') + '" role="progressbar" style="width:' + pct + '%" aria-valuenow="' + pct + '" aria-valuemin="0" aria-valuemax="100"></div></div></div>';
    }

    function render() {
        var p = period();
        if (!p) { return; }
        var employees = data.employees.filter(function (e) { return e.trang_thai === 'DANG_LAM' && inScopeEmployee(e); });
        var empIds = employees.map(function (e) { return e.ma_nv; });
        var attendance = data.attendance.filter(function (a) {
            return empIds.indexOf(a.ma_nv) >= 0 && a.ngay_cham_cong >= p.ngay_bat_dau && a.ngay_cham_cong <= p.ngay_ket_thuc;
        });
        var slips = data.productionSlips.filter(function (s) {
            return s.ngay_lam_viec >= p.ngay_bat_dau && s.ngay_lam_viec <= p.ngay_ket_thuc
                && (!isLineManager || s.ma_don_vi === session.ma_don_vi);
        });
        var confirmed = slips.filter(function (s) { return s.trang_thai === 'DA_XAC_NHAN'; });
        var payroll = data.payslips.filter(function (s) {
            return s.ma_ky_luong === p.ma_ky_luong && empIds.indexOf(s.ma_nv) >= 0;
        });

        $('#reportScope').html(isLineManager
            ? '<div class="notice notice-info">Bạn chỉ xem báo cáo của chuyền <strong>' + MM.escape(session.ma_don_vi || '') + '</strong>. Báo cáo không hiển thị lương người khác.</div>'
            : '<div class="notice notice-info">Báo cáo tổng hợp từ dữ liệu mock. ' + (isPayrollViewer ? 'Bạn được xem quỹ lương toàn công ty.' : 'Bạn không xem quỹ lương chi tiết.') + '</div>');

        var cong = MM.sum(attendance, function (a) { return a.so_cong_ghi_nhan; });
        var ot = MM.sum(attendance, function (a) { return a.so_gio_ot; });
        var output = MM.sum(confirmed, function (s) { return s.so_luong_dat; });
        var cards = [
            ['glyphicon-user', 'Nhân sự đang làm', MM.number(employees.length), isLineManager ? 'Trong chuyền của bạn' : 'Trong phạm vi báo cáo'],
            ['glyphicon-calendar', 'Ngày công', MM.number(cong), 'Kỳ ' + p.thang + '/' + p.nam],
            ['glyphicon-time', 'Giờ OT', MM.number(ot), 'Chấm công thủ công'],
            ['glyphicon-list-alt', 'Sản lượng KCS đạt', MM.number(output) + ' SP', confirmed.length + ' phiếu đã xác nhận']
        ];
        if (isPayrollViewer) {
            cards.push(['glyphicon-usd', 'Quỹ lương thực lãnh', payroll.length ? MM.money(MM.sum(payroll, function (s) { return s.luong_thuc_lanh; })) : 'Chưa tính', payroll.length + ' phiếu lương']);
        }
        $('#rpStats').html(cards.map(function (c) {
            return '<div class="stat-card"><div class="stat-icon"><span class="glyphicon ' + c[0] + '"></span></div><div>'
                + '<div class="stat-label">' + MM.escape(c[1]) + '</div><div class="stat-value">' + c[2] + '</div>'
                + '<div class="stat-hint">' + MM.escape(c[3]) + '</div></div></div>';
        }).join(''));

        var groupKeys = Object.keys(MM.cfg.LOAI_NHAN_VIEN);
        var groupCounts = groupKeys.map(function (k) {
            return { label: MM.groupLabel(k), value: employees.filter(function (e) { return e.loai_nhan_vien === k; }).length };
        });
        var maxGroup = Math.max.apply(null, groupCounts.map(function (g) { return g.value; }).concat([1]));
        $('#chartGroups').html(groupCounts.map(function (g) {
            return bar(g.label, g.value, maxGroup, g.value + ' người');
        }).join(''));

        var depts = data.departments.filter(function (d) { return d.loai_don_vi === 'CHUYEN_MAY' && (!isLineManager || d.ma_don_vi === session.ma_don_vi); });
        var deptOutput = depts.map(function (d) {
            return { dept: d, value: MM.sum(confirmed.filter(function (s) { return s.ma_don_vi === d.ma_don_vi; }), function (s) { return s.so_luong_dat; }) };
        });
        var maxOutput = Math.max.apply(null, deptOutput.map(function (d) { return d.value; }).concat([1]));
        $('#chartOutput').html(deptOutput.length ? deptOutput.map(function (d) {
            var rate = d.dept.dinh_muc_san_luong_ngay ? Math.round(d.value / (d.dept.dinh_muc_san_luong_ngay * 5) * 100) : 0;
            return bar(d.dept.ten_don_vi, d.value, maxOutput, MM.number(d.value) + ' SP · ' + rate + '% định mức 5 ngày', rate >= 100 ? '' : (rate >= 80 ? 'is-warning' : 'is-danger'));
        }).join('') : MM.empty('Chưa có dữ liệu chuyền', 'Kỳ này chưa có phiếu đã xác nhận.', 'glyphicon-list-alt'));

        var unitRows = depts.map(function (d) {
            var emps = employees.filter(function (e) { return e.ma_don_vi === d.ma_don_vi; });
            var att = attendance.filter(function (a) { return emps.some(function (e) { return e.ma_nv === a.ma_nv; }); });
            var conf = confirmed.filter(function (s) { return s.ma_don_vi === d.ma_don_vi; });
            return {
                ma_don_vi: d.ma_don_vi, ten_don_vi: d.ten_don_vi, headcount: emps.length,
                cong: MM.sum(att, function (a) { return a.so_cong_ghi_nhan; }),
                ot: MM.sum(att, function (a) { return a.so_gio_ot; }),
                output: MM.sum(conf, function (s) { return s.so_luong_dat; }),
                slips: conf.length
            };
        });
        MM.renderTable('#unitTable', {
            rows: unitRows,
            emptyTitle: 'Chưa có dữ liệu đơn vị',
            columns: [
                { label: 'Đơn vị', key: 'ten_don_vi' },
                { label: 'Nhân sự', cls: 'num', key: 'headcount' },
                { label: 'Ngày công', cls: 'num', render: function (r) { return MM.number(r.cong); } },
                { label: 'Giờ OT', cls: 'num', render: function (r) { return MM.number(r.ot); } },
                { label: 'Phiếu KCS đạt', cls: 'num', render: function (r) { return MM.number(r.slips); } },
                { label: 'Sản lượng đạt', cls: 'num', render: function (r) { return MM.number(r.output) + ' SP'; } }
            ],
            footer: isLineManager ? 'Chỉ hiển thị chuyền được giao.' : 'Tổng hợp 2 chuyền may.'
        });

        if (isPayrollViewer) {
            $('#fundPanel').show();
            var byGroup = groupKeys.map(function (k) {
                var ids = employees.filter(function (e) { return e.loai_nhan_vien === k; }).map(function (e) { return e.ma_nv; });
                return { label: MM.groupLabel(k), value: MM.sum(payroll.filter(function (s) { return ids.indexOf(s.ma_nv) >= 0; }), function (s) { return s.luong_thuc_lanh; }) };
            });
            var maxFund = Math.max.apply(null, byGroup.map(function (g) { return g.value; }).concat([1]));
            $('#chartFund').html(payroll.length ? byGroup.map(function (g) {
                return bar(g.label, g.value, maxFund, MM.money(g.value));
            }).join('') : MM.empty('Chưa có phiếu lương cho kỳ này', 'Bảng lương chưa được tính cho kỳ đang chọn.', 'glyphicon-usd'));
        } else {
            $('#fundPanel').hide();
        }
    }

    function initialLoad() {
        return MM.api.snapshot().then(function (snapshot) {
            data = snapshot;
            $('#rpPeriod').html(MM.options(data.payrollPeriods.reduce(function (acc, p) {
                acc[p.ma_ky_luong] = 'Tháng ' + p.thang + '/' + p.nam;
                return acc;
            }, {}), (data.payrollPeriods.filter(function (p) { return p.trang_thai === 'DANG_MO'; })[0] || data.payrollPeriods[0] || {}).ma_ky_luong));
            render();
        }).catch(function (error) {
            $('#rpStats').html('<div class="notice notice-danger">' + MM.escape(error.message) + '</div>');
        });
    }

    $('#rpPeriod').on('change', render);
    $('#printReport').on('click', function () { MM.print(); });

    initialLoad();
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
