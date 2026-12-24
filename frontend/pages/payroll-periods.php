<?php
$PAGE = [
    'title' => 'Kỳ lương & chính sách',
    'heading' => 'Kỳ lương & chính sách',
    'caption' => 'Chọn tháng, ngày công chuẩn và xem tham số chính sách dùng cho bảng lương.',
    'active' => 'payroll-periods',
    'roles' => ['ADMIN', 'KE_TOAN'],
];
require __DIR__ . '/../includes/header.php';
?>

<ul class="nav nav-tabs" role="tablist">
    <li role="presentation" class="active"><a href="#tabPeriods" role="tab" data-toggle="tab">Kỳ lương</a></li>
    <li role="presentation"><a href="#tabPolicy" role="tab" data-toggle="tab">Tham số chính sách</a></li>
</ul>

<div class="tab-content">
    <div role="tabpanel" class="tab-pane active" id="tabPeriods">
        <div class="card-panel">
            <div class="card-head">
                <div><h2>Danh sách kỳ lương</h2><div class="sub">Quản lý các kỳ lương của công ty.</div></div>
                <button type="button" class="btn btn-primary" id="addPeriod"><span class="glyphicon glyphicon-plus"></span> Tạo kỳ lương</button>
            </div>
            <div id="periodTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
        </div>

        <div class="card-panel" id="periodDetail"></div>
    </div>

    <div role="tabpanel" class="tab-pane" id="tabPolicy">
        <div class="card-panel">
            <div class="card-head"><div><h2>Tham số chính sách mẫu</h2><div class="sub">Chỉ hiển thị, không dùng để tính lương trong trình duyệt.</div></div></div>
            <div id="policyTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
        </div>
    </div>
</div>

<script>
window.MM_PAGE = function (MM) {
    var periods = [];
    var policy = [];
    var payslips = [];
    var locks = [];
    var selected = null;

    function statusOptions() {
        return { DANG_MO: 'Đang mở', CHO_CHOT: 'Chờ chốt', DA_KHOA: 'Đã khóa' };
    }

    function policyValue(p) {
        if (p.don_vi_tinh === 'VND') { return MM.money(p.gia_tri_tham_so); }
        if (p.don_vi_tinh === 'PHAN_TRAM') { return (Number(p.gia_tri_tham_so) * 100).toFixed(1) + ' %'; }
        if (p.don_vi_tinh === 'LAN') { return Number(p.gia_tri_tham_so).toFixed(1) + ' lần'; }
        return MM.number(p.gia_tri_tham_so);
    }

    function renderPeriods() {
        MM.renderTable('#periodTable', {
            rows: periods,
            emptyTitle: 'Chưa có kỳ lương',
            columns: [
                { label: 'Mã kỳ', render: function (p) { return '<strong>' + MM.escape(p.ma_ky_luong) + '</strong>'; } },
                { label: 'Tháng', render: function (p) { return p.thang + '/' + p.nam; } },
                { label: 'Khoảng ngày', render: function (p) { return MM.date(p.ngay_bat_dau) + ' → ' + MM.date(p.ngay_ket_thuc); } },
                { label: 'Ngày công chuẩn', cls: 'num', render: function (p) { return MM.number(p.so_ngay_cong_chuan); } },
                { label: 'Bảng công', render: function (p) {
                    var lock = locks.filter(function (l) { return l.ma_ky_luong === p.ma_ky_luong; })[0];
                    return lock && lock.locked ? '<span class="badge-soft badge-muted">Đã khóa</span>' : '<span class="badge-soft badge-info">Đang mở</span>';
                } },
                { label: 'Phiếu lương', cls: 'num', render: function (p) {
                    return MM.number(payslips.filter(function (s) { return s.ma_ky_luong === p.ma_ky_luong; }).length) + ' phiếu';
                } },
                { label: 'Trạng thái', render: function (p) { return MM.badge(p.trang_thai); } },
                { label: 'Thao tác', cls: 'actions', render: function (p) {
                    return '<button class="btn btn-default btn-xs" data-select="' + MM.escape(p.ma_ky_luong) + '">Chọn</button>'
                        + '<button class="btn btn-default btn-xs" data-edit-period="' + MM.escape(p.ma_ky_luong) + '">Sửa</button>';
                } }
            ],
            footer: 'Tổng ' + periods.length + ' kỳ lương.'
        });
    }

    function renderDetail() {
        if (!selected) { $('#periodDetail').html(MM.empty('Chưa chọn kỳ lương', 'Bấm "Chọn" ở bảng trên để xem chi tiết.', 'glyphicon-calendar')); return; }
        var lock = locks.filter(function (l) { return l.ma_ky_luong === selected.ma_ky_luong; })[0];
        var slips = payslips.filter(function (s) { return s.ma_ky_luong === selected.ma_ky_luong; });
        var net = MM.sum(slips, function (s) { return s.luong_thuc_lanh; });
        $('#periodDetail').html(
            '<div class="card-head"><div><h2>Kỳ ' + selected.thang + '/' + selected.nam + ' · ' + MM.escape(selected.ma_ky_luong) + '</h2>'
            + '<div class="sub">Ngày công chuẩn ' + MM.number(selected.so_ngay_cong_chuan) + ' ngày.</div></div>'
            + '<span>' + MM.badge(selected.trang_thai) + '</span></div>'
            + '<div class="detail-grid">'
            + '<div class="detail-item"><div class="dt">Ngày bắt đầu</div><div class="dd">' + MM.date(selected.ngay_bat_dau) + '</div></div>'
            + '<div class="detail-item"><div class="dt">Ngày kết thúc</div><div class="dd">' + MM.date(selected.ngay_ket_thuc) + '</div></div>'
            + '<div class="detail-item"><div class="dt">Ngày công chuẩn</div><div class="dd">' + MM.number(selected.so_ngay_cong_chuan) + '</div></div>'
            + '<div class="detail-item"><div class="dt">Bảng công</div><div class="dd">' + (lock && lock.locked ? 'Đã khóa' : 'Đang mở') + (lock && lock.locked_at ? ' · ' + MM.dateTime(lock.locked_at) : '') + '</div></div>'
            + '<div class="detail-item"><div class="dt">Phiếu lương đã tạo</div><div class="dd">' + slips.length + ' phiếu</div></div>'
            + '<div class="detail-item"><div class="dt">Tổng thực lãnh</div><div class="dd">' + (slips.length ? MM.money(net) : '—') + '</div></div>'
            + '</div>'
            + '<div class="notice ' + (lock && lock.locked ? 'notice-info' : 'notice-warning') + '" style="margin-top:16px">'
            + (lock && lock.locked
                ? 'Bảng công đã khóa. Có thể sang trang <a href="' + MM.base + '/pages/payroll.php">Bảng lương</a> để tính và chốt kỳ.'
                : 'Bảng công chưa khóa. Cần khóa công ở trang <a href="' + MM.base + '/pages/attendance.php">Chấm công</a> trước khi tính lương.')
            + '</div>'
        );
    }

    function renderPolicy() {
        MM.renderTable('#policyTable', {
            rows: policy,
            emptyTitle: 'Chưa có tham số chính sách',
            columns: [
                { label: 'Mã cấu hình', render: function (p) { return '<code>' + MM.escape(p.ma_cau_hinh) + '</code>'; } },
                { label: 'Nội dung', key: 'ten_chinh_sach' },
                { label: 'Giá trị', cls: 'num', render: function (p) { return '<strong>' + policyValue(p) + '</strong>'; } },
                { label: 'Đơn vị', render: function (p) { return MM.escape(p.don_vi_tinh); } },
                { label: 'Ngày áp dụng', render: function (p) { return MM.date(p.ngay_ap_dung); } }
            ],
            footer: 'Tổng ' + policy.length + ' tham số mẫu. Không phải chính sách pháp lý đã xác minh.'
        });
    }

    function openForm(period) {
        var isEdit = !!period;
        MM.openModal({
            title: isEdit ? 'Sửa kỳ ' + period.ma_ky_luong : 'Tạo kỳ lương',
            size: 'modal-lg',
            body: MM.modalForm([
                { label: 'Tháng', input: '<input type="number" min="1" max="12" class="form-control" id="fpHmonth" value="' + (period ? period.thang : new Date().getMonth() + 1) + '"' + (isEdit ? ' readonly' : '') + '>' },
                { label: 'Năm', input: '<input type="number" min="2020" max="2100" class="form-control" id="fpHyear" value="' + (period ? period.nam : new Date().getFullYear()) + '"' + (isEdit ? ' readonly' : '') + '>' },
                { label: 'Ngày bắt đầu', input: '<input type="date" class="form-control" id="fpHstart" value="' + (period ? period.ngay_bat_dau : '') + '">' },
                { label: 'Ngày kết thúc', input: '<input type="date" class="form-control" id="fpHend" value="' + (period ? period.ngay_ket_thuc : '') + '">' },
                { label: 'Ngày công chuẩn', input: '<input type="number" min="1" max="31" class="form-control" id="fpHdays" value="' + (period ? period.so_ngay_cong_chuan : 26) + '">' },
                { label: 'Trạng thái', input: '<select class="form-control" id="fpHstatus">' + MM.options(statusOptions(), period ? period.trang_thai : 'DANG_MO') + '</select>', hint: 'Đặt "Đã khóa" chỉ là nhãn hiển thị; việc khóa công thực hiện ở trang Chấm công.' }
            ]),
            saveLabel: isEdit ? 'Cập nhật kỳ' : 'Tạo kỳ lương',
            onSave: function ($modal, close) {
                var thang = Number($('#fpHmonth').val());
                var nam = Number($('#fpHyear').val());
                var start = $('#fpHstart').val();
                var end = $('#fpHend').val();
                var days = Number($('#fpHdays').val());
                if (!(thang >= 1 && thang <= 12)) { return MM.modalError($modal, 'Tháng phải từ 1 đến 12.'); }
                if (!(nam >= 2020 && nam <= 2100)) { return MM.modalError($modal, 'Năm không hợp lệ.'); }
                if (!start || !end) { return MM.modalError($modal, 'Vui lòng chọn ngày bắt đầu và kết thúc.'); }
                if (end < start) { return MM.modalError($modal, 'Ngày kết thúc phải sau ngày bắt đầu.'); }
                if (!(days >= 1 && days <= 31)) { return MM.modalError($modal, 'Ngày công chuẩn phải từ 1 đến 31.'); }
                var maKy = 'KL_' + nam + '_' + String(thang).padStart(2, '0');
                if (!isEdit && periods.some(function (p) { return p.ma_ky_luong === maKy; })) { return MM.modalError($modal, 'Kỳ lương tháng này đã tồn tại.'); }

                var payload = {
                    thang: thang,
                    nam: nam,
                    ngay_bat_dau: start,
                    ngay_ket_thuc: end,
                    so_ngay_cong_chuan: days,
                    trang_thai: $('#fpHstatus').val()
                };
                var action = isEdit ? MM.api.put('payrollPeriods', period.ma_ky_luong, payload)
                    : MM.api.post('payrollPeriods', Object.assign({ ma_ky_luong: maKy }, payload));
                action.then(function () { close(); MM.flash('Đã lưu kỳ lương.'); return reload(); })
                    .catch(function (error) { MM.modalError($modal, error.message); });
            }
        });
    }

    function reload() {
        return Promise.all([MM.api.get('payrollPeriods'), MM.api.get('payslips'), MM.api.get('attendanceLocks')]).then(function (result) {
            periods = result[0];
            payslips = result[1];
            locks = result[2];
            if (selected) { selected = periods.filter(function (p) { return p.ma_ky_luong === selected.ma_ky_luong; })[0] || null; }
            renderPeriods();
            renderDetail();
        });
    }

    function initialLoad() {
        return Promise.all([MM.api.get('payrollPeriods'), MM.api.get('policy'), MM.api.get('payslips'), MM.api.get('attendanceLocks')]).then(function (result) {
            periods = result[0];
            policy = result[1];
            payslips = result[2];
            locks = result[3];
            selected = periods.filter(function (p) { return p.trang_thai === 'DANG_MO'; })[0] || periods[0];
            renderPeriods();
            renderDetail();
            renderPolicy();
        }).catch(function (error) {
            $('#periodTable').html(MM.empty('Không tải được dữ liệu', error.message, 'glyphicon-warning-sign'));
        });
    }

    $('#periodTable').on('click', '[data-select]', function () {
        var code = $(this).data('select');
        selected = periods.filter(function (p) { return p.ma_ky_luong === code; })[0];
        renderDetail();
        $('html, body').animate({ scrollTop: $('#periodDetail').offset().top - 80 }, 200);
    });
    $('#periodTable').on('click', '[data-edit-period]', function () {
        var code = $(this).data('edit-period');
        openForm(periods.filter(function (p) { return p.ma_ky_luong === code; })[0]);
    });
    $('#addPeriod').on('click', function () { openForm(null); });

    initialLoad();
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
