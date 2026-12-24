<?php
$PAGE = [
    'title' => 'Phiếu lương',
    'heading' => 'Phiếu lương',
    'caption' => 'Một mẫu 13 khoản mục T1–T9, K1–K4 cho cả bốn nhóm lao động. In bằng trình duyệt.',
    'active' => 'payslips',
    'roles' => [],
];
require __DIR__ . '/../includes/header.php';
?>

<div class="notice notice-info" id="scopeNotice"></div>

<div class="card-panel">
    <div class="toolbar">
        <select class="form-control" id="psPeriod"></select>
        <select class="form-control" id="psEmployee"></select>
        <select class="form-control" id="psStatus"></select>
        <span class="spacer"></span>
        <span class="text-muted" id="psCount"></span>
    </div>
    <div id="psTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
</div>

<script>
window.MM_PAGE = function (MM) {
    var session = MM.session;
    var canSeeAll = session.vai_tro === 'ADMIN' || session.vai_tro === 'KE_TOAN';
    var payslips = [];
    var periods = [];
    var employees = [];
    var empMap = {};
    var periodMap = {};

    $('#psStatus').html(MM.options({ DA_CHOT: 'Đã chốt', BAN_NHAP: 'Bản nháp' }, '', true, 'Tất cả trạng thái'));

    function visible() {
        return payslips.filter(function (p) { return canSeeAll || p.ma_nv === session.ma_nv; });
    }

    function fillFilters() {
        var mine = visible();
        var pOptions = {};
        periods.forEach(function (p) {
            if (mine.some(function (s) { return s.ma_ky_luong === p.ma_ky_luong; })) {
                pOptions[p.ma_ky_luong] = 'Tháng ' + p.thang + '/' + p.nam;
            }
        });
        $('#psPeriod').html(MM.options(pOptions, $('#psPeriod').val(), true, 'Tất cả kỳ'));

        if (canSeeAll) {
            var eOptions = {};
            employees.forEach(function (e) {
                if (mine.some(function (s) { return s.ma_nv === e.ma_nv; })) { eOptions[e.ma_nv] = e.ma_nv + ' · ' + e.ho_ten; }
            });
            $('#psEmployee').html(MM.options(eOptions, $('#psEmployee').val(), true, 'Tất cả nhân viên')).prop('disabled', false);
        } else {
            var me = empMap[session.ma_nv];
            $('#psEmployee').html('<option value="' + MM.escape(session.ma_nv || '') + '" selected>' + MM.escape(me ? me.ho_ten + ' (' + me.ma_nv + ')' : session.ma_nv || '—') + '</option>').prop('disabled', true);
        }
    }

    function render() {
        var period = $('#psPeriod').val();
        var employee = canSeeAll ? $('#psEmployee').val() : session.ma_nv;
        var status = $('#psStatus').val();
        var rows = visible().filter(function (p) {
            return (!period || p.ma_ky_luong === period) && (!employee || p.ma_nv === employee) && (!status || p.trang_thai === status);
        }).sort(function (a, b) {
            return a.ma_ky_luong === b.ma_ky_luong ? (a.ma_nv < b.ma_nv ? -1 : 1) : (a.ma_ky_luong < b.ma_ky_luong ? 1 : -1);
        });
        $('#psCount').text(rows.length + ' phiếu');

        MM.renderTable('#psTable', {
            rows: rows,
            emptyTitle: 'Chưa có phiếu lương',
            emptyHint: canSeeAll ? 'Kỳ này chưa được tính lương hoặc chưa có phiếu phù hợp.' : 'Phiếu lương sẽ xuất hiện sau khi kế toán chốt kỳ.',
            emptyIcon: 'glyphicon-duplicate',
            columns: [
                { label: 'Mã phiếu', render: function (p) { return '<strong>' + MM.escape(p.ma_phieu_luong) + '</strong>'; } },
                { label: 'Nhân viên', render: function (p) {
                    var e = empMap[p.ma_nv];
                    return e ? MM.escape(e.ho_ten) + '<div class="text-muted small">' + MM.escape(e.ma_nv) + '</div>' : MM.escape(p.ma_nv);
                } },
                { label: 'Kỳ', render: function (p) {
                    var k = periodMap[p.ma_ky_luong];
                    return k ? k.thang + '/' + k.nam : MM.escape(p.ma_ky_luong);
                } },
                { label: 'Nhóm lương', render: function (p) { return '<span class="badge-soft badge-muted">' + MM.escape(MM.groupLabel(p.loai_nv_tai_thoi_diem)) + '</span>'; } },
                { label: 'Tổng thu nhập', cls: 'num', render: function (p) { return MM.money(Number(p.tong_thu_nhap) + Number(p.tong_phu_cap_thuong)); } },
                { label: 'Khấu trừ', cls: 'num', render: function (p) { return MM.money(p.tong_khau_tru); } },
                { label: 'Thực lãnh', cls: 'num', render: function (p) { return '<strong>' + MM.money(p.luong_thuc_lanh) + '</strong>'; } },
                { label: 'Trạng thái', render: function (p) { return MM.badge(p.trang_thai); } },
                { label: 'Thao tác', cls: 'actions', render: function (p) {
                    return '<button class="btn btn-default btn-xs" data-sheet="' + MM.escape(p.ma_phieu_luong) + '">Xem &amp; in</button>';
                } }
            ],
            footer: 'Hiển thị ' + rows.length + ' phiếu.'
        });
    }

    function viewSheet(slip) {
        var emp = empMap[slip.ma_nv];
        var p = periodMap[slip.ma_ky_luong];
        var html = MM.payslipHtml(slip, { employee: emp, periodLabel: p ? p.thang + '/' + p.nam : slip.ma_ky_luong });
        MM.openModal({
            title: 'Phiếu lương ' + slip.ma_nv,
            size: 'modal-lg',
            saveLabel: 'Đóng',
            body: '<div class="no-print" style="text-align:right;margin-bottom:10px"><button type="button" class="btn btn-primary btn-sm" id="printPayslip"><span class="glyphicon glyphicon-print"></span> In phiếu</button></div>' + html,
            onOpen: function ($modal) {
                $modal.find('#printPayslip').on('click', function () { MM.printHtml(html, 'Phiếu lương ' + slip.ma_nv); });
            },
            onSave: function ($modal, close) { close(); }
        });
    }

    function initialLoad() {
        return Promise.all([MM.api.get('payslips'), MM.api.get('payrollPeriods'), MM.api.get('employees')]).then(function (result) {
            payslips = result[0];
            periods = result[1];
            employees = result[2];
            empMap = MM.map(employees, 'ma_nv');
            periodMap = MM.map(periods, 'ma_ky_luong');
            $('#scopeNotice').html(canSeeAll
                ? 'Bạn xem được phiếu lương trong phạm vi được cấp quyền.'
                : 'Bạn chỉ xem được phiếu lương của chính mình (<strong>' + MM.escape(session.ma_nv || '') + '</strong>).');
            fillFilters();
            render();
        }).catch(function (error) {
            $('#psTable').html(MM.empty('Không tải được dữ liệu', error.message, 'glyphicon-warning-sign'));
        });
    }

    $('#psPeriod, #psEmployee, #psStatus').on('change', render);
    $('#psTable').on('click', '[data-sheet]', function () {
        var id = $(this).data('sheet');
        viewSheet(payslips.filter(function (p) { return p.ma_phieu_luong === id; })[0]);
    });

    initialLoad();
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
