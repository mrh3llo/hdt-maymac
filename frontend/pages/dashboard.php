<?php
$PAGE = [
    'title' => 'Bảng điều khiển',
    'heading' => 'Bảng điều khiển',
    'caption' => 'Tổng quan nhân sự, sản xuất và tiền lương theo vai trò của bạn.',
    'active' => 'dashboard',
    'roles' => [],
];
require __DIR__ . '/../includes/header.php';
?>

<div class="card-panel dash-hero">
    <div>
        <p class="dash-greeting" id="greeting">Xin chào</p>
        <h2 id="welcomeName" class="dash-name">Đang tải…</h2>
        <p class="dash-sub" id="welcomeRole"></p>
    </div>
    <div class="dash-period"><span class="dt">Kỳ lương</span><span class="dd" id="dashPeriod">—</span></div>
</div>

<div class="stat-grid" id="dashStats">
    <div class="stat-card"><div class="stat-icon"><span class="glyphicon glyphicon-refresh"></span></div><div><div class="stat-label">Đang tải</div><div class="stat-value">…</div></div></div>
</div>

<div class="row">
    <div class="col-md-7">
        <div class="card-panel">
            <div class="card-head">
                <div>
                    <h2>Việc cần xử lý</h2>
                    <div class="sub">Các mục đang chờ trong phạm vi quyền của bạn</div>
                </div>
            </div>
            <div id="taskList"><div class="skeleton"><span></span><span></span><span></span></div></div>
        </div>
    </div>
    <div class="col-md-5">
        <div class="card-panel">
            <div class="card-head"><div><h2>Lối tắt</h2><div class="sub">Mở nhanh chức năng thường dùng</div></div></div>
            <div class="quick-links" id="quickLinks"></div>

        </div>
    </div>
</div>

<script>
window.MM_PAGE = function (MM) {
    var session = MM.session;
    var role = session.vai_tro;

    var hour = new Date().getHours();
    $('#greeting').text(hour < 11 ? 'Chào buổi sáng' : (hour < 14 ? 'Chào buổi trưa' : (hour < 18 ? 'Chào buổi chiều' : 'Chào buổi tối')));
    $('#welcomeName').text(session.ho_ten);
    $('#welcomeRole').html(MM.escape(MM.roleLabel(role)) + (session.ma_nv ? ' · Mã nhân sự <strong>' + MM.escape(session.ma_nv) + '</strong>' : ' · Không gắn hồ sơ nhân viên'));

    var quick = [];
    if (role === 'ADMIN') {
        quick = [['accounts.php', 'Quản lý tài khoản'], ['employees.php', 'Hồ sơ nhân sự'], ['payroll.php', 'Bảng lương'], ['reports.php', 'Báo cáo']];
    } else if (role === 'HR') {
        quick = [['employees.php', 'Hồ sơ nhân sự'], ['attendance.php', 'Chấm công'], ['requests.php', 'Duyệt đơn từ'], ['allowances.php', 'Phụ cấp']];
    } else if (role === 'KE_TOAN') {
        quick = [['payroll.php', 'Bảng lương'], ['payroll-periods.php', 'Kỳ lương'], ['payslips.php', 'Phiếu lương'], ['products.php', 'Mã hàng']];
    } else if (role === 'TO_TRUONG') {
        quick = [['production.php', 'Phiếu sản lượng'], ['attendance.php', 'Chấm công chuyền'], ['requests.php', 'Đơn từ chuyền'], ['profile.php', 'Hồ sơ cá nhân']];
    } else if (role === 'KCS') {
        quick = [['kcs.php', 'Kiểm định KCS'], ['requests.php', 'Đơn từ'], ['payslips.php', 'Phiếu lương của tôi'], ['profile.php', 'Hồ sơ cá nhân']];
    } else {
        quick = [['profile.php', 'Hồ sơ cá nhân'], ['requests.php', 'Gửi đơn từ'], ['payslips.php', 'Phiếu lương của tôi'], ['payslips.php', 'Phiếu lương']];
    }
    $('#quickLinks').html(quick.map(function (item) {
        return '<a class="quick-link" href="' + MM.base + '/pages/' + item[0] + '"><span>' + MM.escape(item[1]) + '</span><span class="glyphicon glyphicon-chevron-right"></span></a>';
    }).join(''));

    MM.api.snapshot().then(function (data) {
        var employees = data.employees.filter(function (e) { return e.trang_thai === 'DANG_LAM'; });
        var myAttendance = data.attendance.filter(function (a) { return a.ma_nv === session.ma_nv; });
        var pendingKcs = data.productionSlips.filter(function (s) { return s.trang_thai === 'CHO_KCS'; });
        var pendingRequests = data.requests.filter(function (r) { return r.trang_thai === 'CHO_DUYET'; });
        var lastPeriod = data.payrollPeriods.filter(function (p) { return p.trang_thai === 'DANG_MO'; })[0] || data.payrollPeriods[data.payrollPeriods.length - 1];
        var periodLabel = lastPeriod ? lastPeriod.thang + '/' + lastPeriod.nam : 'chưa có kỳ';
        $('#dashPeriod').text(periodLabel);
        var payslips11 = data.payslips.filter(function (p) { return lastPeriod && p.ma_ky_luong === lastPeriod.ma_ky_luong; });
        var myPayslips = data.payslips.filter(function (p) { return p.ma_nv === session.ma_nv && p.trang_thai === 'DA_CHOT'; });
        var mySlips = data.productionSlips.filter(function (s) { return s.ma_nv === session.ma_nv; });

        var stats = [];
        function card(icon, label, value, hint) {
            stats.push('<div class="stat-card"><div class="stat-icon"><span class="glyphicon ' + icon + '"></span></div><div>'
                + '<div class="stat-label">' + MM.escape(label) + '</div><div class="stat-value">' + value + '</div>'
                + (hint ? '<div class="stat-hint">' + MM.escape(hint) + '</div>' : '') + '</div></div>');
        }

        if (role === 'NHAN_VIEN') {
            var cong = MM.sum(myAttendance, function (a) { return a.so_cong_ghi_nhan; });
            var ot = MM.sum(myAttendance, function (a) { return a.so_gio_ot; });
            var dat = MM.sum(mySlips.filter(function (s) { return s.trang_thai === 'DA_XAC_NHAN'; }), function (s) { return s.so_luong_dat; });
            card('glyphicon-time', 'Công đã ghi nhận', MM.number(cong) + ' công', MM.number(ot) + ' giờ OT');
            card('glyphicon-list-alt', 'Sản lượng đạt', MM.number(dat) + ' sản phẩm', 'Chỉ tính phiếu KCS đã xác nhận');
            card('glyphicon-duplicate', 'Phiếu lương đã chốt', myPayslips.length ? MM.money(myPayslips[0].luong_thuc_lanh) : '—', myPayslips.length ? 'Kỳ ' + myPayslips[0].ma_ky_luong : 'Chưa có phiếu');
        } else if (role === 'TO_TRUONG') {
            var line = session.ma_don_vi;
            var lineEmployees = employees.filter(function (e) { return e.ma_don_vi === line; });
            var lineSlips = data.productionSlips.filter(function (s) { return s.ma_don_vi === line; });
            card('glyphicon-user', 'Nhân sự trong chuyền', lineEmployees.length, MM.escape(line));
            card('glyphicon-list-alt', 'Phiếu sản lượng', lineSlips.length, 'Trong 5 ngày gần nhất');
            card('glyphicon-envelope', 'Đơn chờ duyệt', pendingRequests.filter(function (r) {
                var nv = data.employees.filter(function (e) { return e.ma_nv === r.ma_nv; })[0];
                return nv && nv.ma_don_vi === line;
            }).length, 'Thuộc chuyền của bạn');
        } else if (role === 'KCS') {
            card('glyphicon-check', 'Phiếu chờ kiểm định', pendingKcs.length, 'Cần xử lý trước khi tính lương');
            card('glyphicon-list-alt', 'Tổng phiếu sản lượng', data.productionSlips.length, 'Toàn công ty');
            card('glyphicon-alert', 'Phiếu bị trả sửa', data.productionSlips.filter(function (s) { return s.trang_thai === 'TRA_LAI_SUA'; }).length, 'Đang chờ chuyền nộp lại');
        } else if (role === 'KE_TOAN') {
            var totalNet = MM.sum(payslips11, function (p) { return p.luong_thuc_lanh; });
            card('glyphicon-user', 'Nhân sự đang làm', employees.length, 'Theo hồ sơ nhân sự');
            card('glyphicon-refresh', 'Phiếu chờ KCS', pendingKcs.length, 'Cần xử lý trước tính lương');
            card('glyphicon-usd', 'Quỹ lương kỳ đã chọn', payslips11.length ? MM.money(totalNet) : 'Chưa tính', payslips11.length ? payslips11.length + ' phiếu' : 'Kỳ đang mở');
        } else if (role === 'HR') {
            card('glyphicon-user', 'Nhân sự đang làm', employees.length, 'Đủ 4 nhóm lao động');
            card('glyphicon-time', 'Ngày công đã ghi nhận', MM.number(MM.sum(data.attendance, function (a) { return a.so_cong_ghi_nhan; })) + ' công', 'Chấm công thủ công');
            card('glyphicon-envelope', 'Đơn chờ duyệt', pendingRequests.length, 'Toàn công ty');
        } else {
            card('glyphicon-user', 'Nhân sự đang làm', employees.length, 'Theo hồ sơ nhân sự');
            card('glyphicon-th-large', 'Đơn vị hoạt động', data.departments.filter(function (d) { return d.trang_thai === 'HOAT_DONG'; }).length, 'Theo danh mục đơn vị');
            card('glyphicon-refresh', 'Phiếu chờ KCS', pendingKcs.length, 'Toàn công ty');
            card('glyphicon-calendar', 'Kỳ lương đang mở', lastPeriod ? lastPeriod.ma_ky_luong : '—', 'Ngày công chuẩn ' + (lastPeriod ? lastPeriod.so_ngay_cong_chuan : '—'));
        }
        $('#dashStats').html(stats.join(''));

        var tasks = [];
        function task(href, icon, title, meta, tone) {
            tasks.push('<a class="task-item" href="' + MM.base + '/pages/' + href + '">'
                + '<span class="task-icon ' + (tone || '') + '"><span class="glyphicon ' + icon + '"></span></span>'
                + '<span class="task-body"><strong>' + MM.escape(title) + '</strong><small>' + MM.escape(meta) + '</small></span>'
                + '<span class="glyphicon glyphicon-chevron-right task-arrow"></span></a>');
        }

        if (role === 'KCS' || role === 'ADMIN') {
            pendingKcs.slice(0, 3).forEach(function (slip) {
                var emp = data.employees.filter(function (e) { return e.ma_nv === slip.ma_nv; })[0];
                task('kcs.php', 'check', 'Phiếu #' + slip.ma_phieu + ' chờ kiểm định', (emp ? emp.ho_ten : slip.ma_nv) + ' · ' + MM.date(slip.ngay_lam_viec) + ' · ' + slip.so_luong_nhap + ' sản phẩm', 'is-warning');
            });
        }
        if (['ADMIN', 'HR', 'TO_TRUONG'].indexOf(role) >= 0) {
            var visible = pendingRequests.filter(function (r) {
                if (role !== 'TO_TRUONG') { return true; }
                var nv = data.employees.filter(function (e) { return e.ma_nv === r.ma_nv; })[0];
                return nv && nv.ma_don_vi === session.ma_don_vi;
            }).slice(0, 3);
            visible.forEach(function (r) {
                var nv = data.employees.filter(function (e) { return e.ma_nv === r.ma_nv; })[0];
                task('requests.php', 'envelope', 'Đơn ' + MM.requestTypeLabel(r.loai_don) + ' chờ duyệt', (nv ? nv.ho_ten : r.ma_nv) + ' · gửi ' + MM.dateTime(r.ngay_tao), 'is-info');
            });
        }
        if (role === 'KE_TOAN' || role === 'ADMIN') {
            data.attendanceLocks.forEach(function (lock) {
                if (!lock.locked) {
                    task('attendance.php', 'time', 'Bảng công ' + lock.ma_ky_luong + ' chưa khóa', 'Cần khóa công trước khi tính lương', 'is-warning');
                }
            });
        }
        if (role === 'NHAN_VIEN' || role === 'TO_TRUONG' || role === 'KCS') {
            var myPending = data.requests.filter(function (r) { return r.ma_nv === session.ma_nv && r.trang_thai === 'CHO_DUYET'; });
            if (myPending.length) {
                task('requests.php', 'envelope', myPending.length + ' đơn của bạn đang chờ duyệt', 'Theo dõi trạng thái trong mục Đơn từ', 'is-info');
            }
            if (myPayslips.length) {
                task('payslips.php', 'duplicate', 'Phiếu lương kỳ ' + myPayslips[0].ma_ky_luong + ' đã chốt', 'Lương thực lãnh ' + MM.money(myPayslips[0].luong_thuc_lanh), '');
            }
        }

        if (!tasks.length) {
            $('#taskList').html(MM.empty('Không có việc cần xử lý', 'Mọi mục trong phạm vi của bạn đã được xử lý.', 'glyphicon-ok'));
        } else {
            $('#taskList').html('<div class="task-list">' + tasks.join('') + '</div>');
        }
    }).catch(function (error) {
        $('#dashStats').html('<div class="notice notice-danger">' + MM.escape(error.message) + '</div>');
        $('#taskList').html(MM.empty('Không tải được dữ liệu', error.message, 'glyphicon-warning-sign'));
    });
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
