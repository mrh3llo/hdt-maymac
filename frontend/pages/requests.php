<?php
$PAGE = [
    'title' => 'Đơn từ & phê duyệt',
    'heading' => 'Đơn từ & phê duyệt',
    'caption' => 'Gửi đơn nghỉ phép, làm thêm giờ hoặc giải trình công; duyệt theo phạm vi vai trò.',
    'active' => 'requests',
    'roles' => [],
];
require __DIR__ . '/../includes/header.php';
?>

<ul class="nav nav-tabs" role="tablist">
    <li role="presentation" class="active"><a href="#tabMine" role="tab" data-toggle="tab">Đơn của tôi <span class="badge-soft badge-info" id="mineCount">0</span></a></li>
    <li role="presentation" id="approveTab"><a href="#tabApprove" role="tab" data-toggle="tab">Duyệt đơn <span class="badge-soft badge-warning" id="approveCount">0</span></a></li>
</ul>

<div class="tab-content">
    <div role="tabpanel" class="tab-pane active" id="tabMine">
        <div class="card-panel">
            <div class="card-head">
                <div><h2>Đơn của tôi</h2><div class="sub">Chỉ hiển thị đơn do tài khoản đang đăng nhập gửi.</div></div>
                <button type="button" class="btn btn-primary" id="addRequest"><span class="glyphicon glyphicon-plus"></span> Gửi đơn mới</button>
            </div>
            <div class="toolbar">
                <select class="form-control" id="mineStatus"></select>
                <select class="form-control" id="mineType"></select>
            </div>
            <div id="mineTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
        </div>
    </div>

    <div role="tabpanel" class="tab-pane" id="tabApprove">
        <div class="card-panel">
            <div class="card-head">
                <div><h2>Đơn cần duyệt</h2><div class="sub" id="approveScope">Theo phạm vi quyền của bạn.</div></div>
            </div>
            <div class="toolbar">
                <select class="form-control" id="apStatus"></select>
                <select class="form-control" id="apType"></select>
                <input type="search" class="form-control" id="apSearch" placeholder="Tìm nhân viên…">
            </div>
            <div class="notice notice-info">
                Không thể tự duyệt đơn của chính mình. Duyệt đơn <strong>không tự động</strong> ghi công —
                nhân sự cập nhật bảng công ở bước riêng.
            </div>
            <div id="actorNotice"></div>
            <div id="approveTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
        </div>
    </div>
</div>

<script>
window.MM_PAGE = function (MM) {
    var session = MM.session;
    var role = session.vai_tro;
    var canApprove = ['ADMIN', 'HR', 'TO_TRUONG'].indexOf(role) >= 0;
    var canApproveAsEmployee = canApprove && !!session.ma_nv;
    var requests = [];
    var employees = [];
    var empMap = {};

    var statusOptions = { CHO_DUYET: 'Chờ duyệt', DA_DUYET: 'Đã duyệt', TU_CHOI: 'Từ chối', DA_HUY: 'Đã hủy' };
    var typeOptions = MM.cfg.LOAI_DON;
    $('#mineStatus').html(MM.options(statusOptions, '', true, 'Tất cả trạng thái'));
    $('#mineType').html(MM.options(typeOptions, '', true, 'Tất cả loại đơn'));
    $('#apStatus').html(MM.options(statusOptions, 'CHO_DUYET', true, 'Tất cả trạng thái'));
    $('#apType').html(MM.options(typeOptions, '', true, 'Tất cả loại đơn'));

    if (!canApprove) { $('#approveTab').hide(); }

    function isMine(r) { return r.ma_nv === session.ma_nv; }
    function inScope(r) {
        if (role === 'ADMIN' || role === 'HR') { return true; }
        if (role === 'TO_TRUONG') {
            var nv = empMap[r.ma_nv];
            return nv && nv.ma_don_vi === session.ma_don_vi && !isMine(r);
        }
        return false;
    }

    function nameOf(maNv) {
        var nv = empMap[maNv];
        return nv ? nv.ho_ten + ' (' + nv.ma_nv + ')' : maNv;
    }

    function renderMine() {
        var status = $('#mineStatus').val();
        var type = $('#mineType').val();
        var rows = requests.filter(function (r) {
            return isMine(r) && (!status || r.trang_thai === status) && (!type || r.loai_don === type);
        }).sort(function (a, b) { return b.ngay_tao < a.ngay_tao ? -1 : 1; });
        $('#mineCount').text(rows.filter(function (r) { return r.trang_thai === 'CHO_DUYET'; }).length);

        MM.renderTable('#mineTable', {
            rows: rows,
            emptyTitle: 'Bạn chưa gửi đơn nào',
            emptyHint: 'Bấm "Gửi đơn mới" để tạo đơn nghỉ phép, OT hoặc giải trình.',
            emptyIcon: 'glyphicon-envelope',
            columns: [
                { label: 'Loại đơn', render: function (r) { return '<strong>' + MM.escape(MM.requestTypeLabel(r.loai_don)) + '</strong>'; } },
                { label: 'Từ', render: function (r) { return MM.dateTime(r.tu_thoi_gian); } },
                { label: 'Đến', render: function (r) { return MM.dateTime(r.den_thoi_gian); } },
                { label: 'Lý do', render: function (r) { return MM.escape(r.ly_do); } },
                { label: 'Gửi lúc', render: function (r) { return MM.dateTime(r.ngay_tao); } },
                { label: 'Trạng thái', render: function (r) { return MM.badge(r.trang_thai); } },
                { label: 'Người duyệt', render: function (r) { return r.nguoi_duyet ? MM.escape(nameOf(r.nguoi_duyet)) : '<span class="text-muted">—</span>'; } },
                { label: 'Thao tác', cls: 'actions', render: function (r) {
                    if (r.trang_thai !== 'CHO_DUYET') { return '<span class="text-muted">—</span>'; }
                    return '<button class="btn btn-default btn-xs" data-cancel="' + r.ma_don + '">Hủy đơn</button>';
                } }
            ],
            footer: 'Tổng ' + rows.length + ' đơn.'
        });
    }

    function renderApprove() {
        if (!canApprove) { return; }
        var status = $('#apStatus').val();
        var type = $('#apType').val();
        var term = $('#apSearch').val().trim().toLowerCase();
        var rows = requests.filter(function (r) {
            if (!inScope(r)) { return false; }
            var nv = empMap[r.ma_nv];
            var haystack = (r.ma_nv + ' ' + (nv ? nv.ho_ten : '') + ' ' + r.ly_do).toLowerCase();
            return (!status || r.trang_thai === status) && (!type || r.loai_don === type) && (!term || haystack.indexOf(term) >= 0);
        }).sort(function (a, b) {
            if (a.trang_thai === 'CHO_DUYET' && b.trang_thai !== 'CHO_DUYET') { return -1; }
            if (b.trang_thai === 'CHO_DUYET' && a.trang_thai !== 'CHO_DUYET') { return 1; }
            return b.ngay_tao < a.ngay_tao ? -1 : 1;
        });
        $('#approveCount').text(rows.filter(function (r) { return r.trang_thai === 'CHO_DUYET'; }).length);
        $('#approveScope').text(role === 'TO_TRUONG' ? 'Chỉ đơn của nhân sự thuộc chuyền ' + (session.ma_don_vi || '') + '.' : 'Toàn bộ đơn trong công ty (trừ đơn của chính bạn).');

        MM.renderTable('#approveTable', {
            rows: rows,
            emptyTitle: 'Không có đơn cần duyệt',
            emptyHint: 'Mọi đơn trong phạm vi của bạn đã được xử lý.',
            emptyIcon: 'glyphicon-ok',
            columns: [
                { label: 'Nhân viên', render: function (r) {
                    var nv = empMap[r.ma_nv];
                    return nv ? '<strong>' + MM.escape(nv.ho_ten) + '</strong><div class="text-muted small">' + MM.escape(nv.ma_nv) + '</div>' : MM.escape(r.ma_nv);
                } },
                { label: 'Loại đơn', render: function (r) { return MM.escape(MM.requestTypeLabel(r.loai_don)); } },
                { label: 'Thời gian', render: function (r) { return MM.dateTime(r.tu_thoi_gian) + '<div class="text-muted small">đến ' + MM.dateTime(r.den_thoi_gian) + '</div>'; } },
                { label: 'Lý do', render: function (r) { return MM.escape(r.ly_do); } },
                { label: 'Gửi lúc', render: function (r) { return MM.dateTime(r.ngay_tao); } },
                { label: 'Trạng thái', render: function (r) { return MM.badge(r.trang_thai); } },
                { label: 'Thao tác', cls: 'actions', render: function (r) {
                    if (r.trang_thai !== 'CHO_DUYET') {
                        return r.nguoi_duyet ? '<span class="text-muted small">' + MM.escape(nameOf(r.nguoi_duyet)) + '</span>' : '<span class="text-muted">—</span>';
                    }
                    if (!canApproveAsEmployee) {
                        return '<span class="text-muted small">Cần tài khoản gắn hồ sơ nhân viên để duyệt đơn</span>';
                    }
                    return '<button class="btn btn-primary btn-xs" data-approve="' + r.ma_don + '">Duyệt</button>'
                        + '<button class="btn btn-default btn-xs" data-reject="' + r.ma_don + '">Từ chối</button>';
                } }
            ],
            footer: 'Tổng ' + rows.length + ' đơn trong phạm vi.'
        });
    }

    function openCreate() {
        MM.openModal({
            title: 'Gửi đơn mới',
            size: 'modal-lg',
            body: MM.modalForm([
                { label: 'Loại đơn', input: '<select class="form-control" id="frType">' + MM.options(typeOptions, 'NGHI_PHEP_NAM') + '</select>' },
                { label: 'Từ thời gian', input: '<input type="datetime-local" class="form-control" id="frFrom" value="' + MM.todayISO() + 'T07:30">' },
                { label: 'Đến thời gian', input: '<input type="datetime-local" class="form-control" id="frTo" value="' + MM.todayISO() + 'T16:30">' },
                { label: 'Lý do', input: '<textarea class="form-control" rows="3" id="frReason" placeholder="Mô tả ngắn gọn lý do"></textarea>' }
            ]),
            saveLabel: 'Gửi đơn',
            onSave: function ($modal, close) {
                var from = $('#frFrom').val();
                var to = $('#frTo').val();
                var reason = $('#frReason').val().trim();
                if (!from || !to) { return MM.modalError($modal, 'Vui lòng chọn thời gian bắt đầu và kết thúc.'); }
                if (to <= from) { return MM.modalError($modal, 'Thời gian kết thúc phải sau thời gian bắt đầu.'); }
                if (!reason) { return MM.modalError($modal, 'Vui lòng nhập lý do.'); }
                MM.api.post('requests', {
                    ma_nv: session.ma_nv,
                    loai_don: $('#frType').val(),
                    tu_thoi_gian: from,
                    den_thoi_gian: to,
                    ly_do: reason,
                    trang_thai: 'CHO_DUYET',
                    nguoi_duyet: null,
                    ngay_duyet: null
                }).then(function () { close(); MM.flash('Đã gửi đơn. Đơn đang chờ duyệt.'); return reload(); })
                    .catch(function (error) { MM.modalError($modal, error.message); });
            }
        });
    }

    function decide(request, approve) {
        if (!canApproveAsEmployee) { return MM.flash('Tài khoản quản trị chưa gắn hồ sơ nhân viên nên không thể duyệt đơn. Vui lòng dùng tài khoản HR/Tổ trưởng có hồ sơ nhân viên.', 'warning'); }
        if (isMine(request)) { return MM.flash('Không thể tự duyệt đơn của chính mình.', 'warning'); }
        var verb = approve ? 'duyệt' : 'từ chối';
        if (!window.confirm('Bạn chắc chắn muốn ' + verb + ' đơn ' + MM.requestTypeLabel(request.loai_don) + ' của ' + nameOf(request.ma_nv) + '?')) { return; }
        MM.api.put('requests', request.ma_don, {
            trang_thai: approve ? 'DA_DUYET' : 'TU_CHOI',
            nguoi_duyet: session.ma_nv || session.username,
            ngay_duyet: new Date().toISOString()
        }).then(function () { MM.flash('Đã ' + verb + ' đơn.'); return reload(); })
            .catch(function (error) { MM.flash(error.message, 'danger'); });
    }

    function reload() {
        return MM.api.get('requests').then(function (rows) {
            requests = rows;
            renderMine();
            renderApprove();
        });
    }

    function initialLoad() {
        return Promise.all([MM.api.get('requests'), MM.api.get('employees')]).then(function (result) {
            requests = result[0];
            employees = result[1];
            empMap = MM.map(employees, 'ma_nv');
            if (!session.ma_nv) {
                $('#addRequest').prop('disabled', true).attr('title', 'Tài khoản quản trị không gắn hồ sơ nhân viên.');
                $('#actorNotice').html('<div class="notice notice-warning">Tài khoản quản trị chưa gắn hồ sơ nhân viên: không thể gửi hoặc duyệt đơn với tư cách nhân viên. '
                    + 'Bạn vẫn quản trị tài khoản, kỳ lương, chính sách và khóa bảng công. Vui lòng dùng tài khoản HR hoặc Tổ trưởng có hồ sơ nhân viên để duyệt đơn.</div>');
            }
            renderMine();
            renderApprove();
        }).catch(function (error) {
            $('#mineTable').html(MM.empty('Không tải được dữ liệu', error.message, 'glyphicon-warning-sign'));
        });
    }

    $('#mineStatus, #mineType').on('change', renderMine);
    $('#apStatus, #apType').on('change', renderApprove);
    $('#apSearch').on('input', renderApprove);
    $('#addRequest').on('click', function () { openCreate(); });
    $('#mineTable').on('click', '[data-cancel]', function () {
        var id = Number($(this).data('cancel'));
        if (!window.confirm('Hủy đơn này?')) { return; }
        MM.api.put('requests', id, { trang_thai: 'DA_HUY' }).then(function () { MM.flash('Đã hủy đơn.'); return reload(); })
            .catch(function (error) { MM.flash(error.message, 'danger'); });
    });
    $('#approveTable').on('click', '[data-approve]', function () {
        var id = Number($(this).data('approve'));
        decide(requests.filter(function (r) { return r.ma_don === id; })[0], true);
    });
    $('#approveTable').on('click', '[data-reject]', function () {
        var id = Number($(this).data('reject'));
        decide(requests.filter(function (r) { return r.ma_don === id; })[0], false);
    });

    initialLoad();
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
