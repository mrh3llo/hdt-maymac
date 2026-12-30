<?php
$PAGE = [
    'title' => 'Kiểm định KCS',
    'heading' => 'Kiểm định KCS',
    'caption' => 'Phân loại đạt, sửa lại và hàng hỏng. Tổng ba loại phải bằng số lượng nhập.',
    'active' => 'kcs',
    'roles' => ['ADMIN', 'KCS'],
];
require __DIR__ . '/../includes/header.php';
?>

<div class="stat-grid" id="kcsStats"></div>

<div class="notice notice-warning">
    Quy tắc kiểm định: nếu có hàng sửa lại, phiếu chuyển <strong>Trả lại sửa</strong> và chuyền phải nộp lại.
    Không có hàng sửa thì phiếu <strong>Đã xác nhận</strong>. Phiếu còn hàng sửa không được tính lương.
</div>
<div id="kcsActorNotice"></div>

<div class="card-panel">
    <div class="toolbar">
        <select class="form-control" id="fltStatus"></select>
        <input type="date" class="form-control" id="fltDate">
        <select class="form-control" id="fltLine"></select>
        <input type="search" class="form-control" id="fltSearch" placeholder="Tìm nhân viên, mã phiếu…">
        <span class="spacer"></span>
        <button type="button" class="btn btn-default" id="reloadKcs"><span class="glyphicon glyphicon-refresh"></span> Tải lại</button>
    </div>
    <div id="kcsTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
</div>

<script>
window.MM_PAGE = function (MM) {
    var canInspect = !!MM.session.ma_nv;
    var slips = [];
    var employees = [];
    var departments = [];
    var operations = [];
    var empMap = {};
    var deptMap = {};
    var opMap = {};
    var threshold = 2;

    $('#fltStatus').html(MM.options({ CHO_KCS: 'Chờ KCS', DA_XAC_NHAN: 'Đã xác nhận', TRA_LAI_SUA: 'Trả lại sửa', MOI_NHAP: 'Mới nhập' }, 'CHO_KCS'));
    $('#fltStatus').prepend('<option value="">Tất cả trạng thái</option>');

    function fillLineFilter() {
        var options = {};
        departments.filter(function (d) { return d.loai_don_vi === 'CHUYEN_MAY'; }).forEach(function (d) { options[d.ma_don_vi] = d.ten_don_vi; });
        $('#fltLine').html(MM.options(options, $('#fltLine').val(), true, 'Tất cả chuyền'));
    }

    function errorRate(slip) {
        return slip.so_luong_nhap ? ((slip.so_luong_sua_lai + slip.so_luong_hong) / slip.so_luong_nhap * 100) : 0;
    }

    function renderStats() {
        var pending = slips.filter(function (s) { return s.trang_thai === 'CHO_KCS'; });
        var confirmed = slips.filter(function (s) { return s.trang_thai === 'DA_XAC_NHAN'; });
        var rework = slips.filter(function (s) { return s.trang_thai === 'TRA_LAI_SUA'; });
        var over = slips.filter(function (s) { return s.trang_thai === 'DA_XAC_NHAN' && errorRate(s) > threshold; });
        var cards = [
            ['glyphicon-check', 'Phiếu chờ kiểm định', MM.number(pending.length), 'Cần xử lý trước khi khóa công'],
            ['glyphicon-ok', 'Phiếu đã xác nhận', MM.number(confirmed.length), 'Được dùng để tính lương'],
            ['glyphicon-repeat', 'Phiếu trả lại sửa', MM.number(rework.length), 'Chờ chuyền nộp lại'],
            ['glyphicon-warning-sign', 'Vượt ngưỡng lỗi', MM.number(over.length), 'Ngưỡng ' + threshold.toFixed(1) + '% (giả định)']
        ];
        $('#kcsStats').html(cards.map(function (c) {
            return '<div class="stat-card"><div class="stat-icon"><span class="glyphicon ' + c[0] + '"></span></div><div>'
                + '<div class="stat-label">' + MM.escape(c[1]) + '</div><div class="stat-value">' + c[2] + '</div>'
                + '<div class="stat-hint">' + MM.escape(c[3]) + '</div></div></div>';
        }).join(''));
    }

    function render() {
        var status = $('#fltStatus').val();
        var date = $('#fltDate').val();
        var line = $('#fltLine').val();
        var term = $('#fltSearch').val().trim().toLowerCase();

        var rows = slips.filter(function (s) {
            var nv = empMap[s.ma_nv];
            var haystack = (s.ma_phieu + ' ' + s.ma_nv + ' ' + (nv ? nv.ho_ten : '')).toLowerCase();
            return (!status || s.trang_thai === status) && (!date || s.ngay_lam_viec === date)
                && (!line || s.ma_don_vi === line) && (!term || haystack.indexOf(term) >= 0);
        }).sort(function (a, b) {
            if (a.trang_thai === 'CHO_KCS' && b.trang_thai !== 'CHO_KCS') { return -1; }
            if (b.trang_thai === 'CHO_KCS' && a.trang_thai !== 'CHO_KCS') { return 1; }
            return a.ngay_lam_viec === b.ngay_lam_viec ? b.ma_phieu - a.ma_phieu : (a.ngay_lam_viec < b.ngay_lam_viec ? 1 : -1);
        });

        MM.renderTable('#kcsTable', {
            rows: rows,
            emptyTitle: 'Không có phiếu cần kiểm định',
            emptyHint: 'Chọn trạng thái khác hoặc xóa bộ lọc.',
            columns: [
                { label: 'Phiếu', render: function (s) { return '#' + s.ma_phieu; } },
                { label: 'Ngày', render: function (s) { return MM.date(s.ngay_lam_viec); } },
                { label: 'Nhân viên', render: function (s) {
                    var nv = empMap[s.ma_nv];
                    return nv ? '<strong>' + MM.escape(nv.ho_ten) + '</strong><div class="text-muted small">' + MM.escape(nv.ma_nv + ' · ' + (deptMap[nv.ma_don_vi] ? deptMap[nv.ma_don_vi].ten_don_vi : nv.ma_don_vi)) + '</div>' : MM.escape(s.ma_nv);
                } },
                { label: 'Công đoạn', render: function (s) { return MM.escape(opMap[s.ma_cong_doan] ? opMap[s.ma_cong_doan].ten_cong_doan : s.ma_cong_doan); } },
                { label: 'Nhập', cls: 'num', render: function (s) { return MM.number(s.so_luong_nhap); } },
                { label: 'Đạt', cls: 'num', render: function (s) {
                    return s.trang_thai === 'CHO_KCS' || s.trang_thai === 'MOI_NHAP' ? '<span class="text-muted">—</span>' : MM.number(s.so_luong_dat);
                } },
                { label: 'Sửa / Hỏng', cls: 'num', render: function (s) {
                    if (s.trang_thai === 'CHO_KCS' || s.trang_thai === 'MOI_NHAP') { return '<span class="text-muted">—</span>'; }
                    var rate = errorRate(s);
                    return '<span class="' + (rate > threshold ? 'text-danger' : '') + '">' + MM.number(s.so_luong_sua_lai) + ' / ' + MM.number(s.so_luong_hong)
                        + '</span><div class="text-muted small">' + rate.toFixed(1) + '% lỗi</div>';
                } },
                { label: 'Trạng thái', render: function (s) { return MM.badge(s.trang_thai); } },
                { label: 'Thao tác', cls: 'actions', render: function (s) {
                    if (s.trang_thai === 'CHO_KCS') {
                        if (!canInspect) { return '<span class="text-muted small">Cần tài khoản KCS gắn hồ sơ nhân viên để kiểm định</span>'; }
                        return '<button class="btn btn-primary btn-xs" data-inspect="' + s.ma_phieu + '">Kiểm định</button>';
                    }
                    return '<button class="btn btn-default btn-xs" data-detail="' + s.ma_phieu + '">Chi tiết</button>';
                } }
            ],
            footer: 'Hiển thị ' + rows.length + ' / ' + slips.length + ' phiếu.'
        });
    }

    function inspect(slip) {
        if (!canInspect) { return MM.flash('Tài khoản quản trị chưa gắn hồ sơ nhân viên nên không thể kiểm định KCS. Vui lòng dùng tài khoản KCS có hồ sơ nhân viên.', 'warning'); }
        var nv = empMap[slip.ma_nv];
        MM.openModal({
            title: 'Kiểm định phiếu #' + slip.ma_phieu,
            size: 'modal-lg',
            saveLabel: 'Lưu kết quả KCS',
            body: '<div class="detail-grid">'
                + '<div class="detail-item"><div class="dt">Nhân viên</div><div class="dd"><strong>' + MM.escape(nv ? nv.ho_ten : slip.ma_nv) + '</strong></div></div>'
                + '<div class="detail-item"><div class="dt">Chuyền</div><div class="dd">' + MM.escape(deptMap[slip.ma_don_vi] ? deptMap[slip.ma_don_vi].ten_don_vi : slip.ma_don_vi) + '</div></div>'
                + '<div class="detail-item"><div class="dt">Ngày</div><div class="dd">' + MM.date(slip.ngay_lam_viec) + '</div></div>'
                + '<div class="detail-item"><div class="dt">Số lượng nhập</div><div class="dd"><strong id="kcsNhap">' + MM.number(slip.so_luong_nhap) + '</strong> sản phẩm</div></div>'
                + '</div>'
                + '<div class="form-horizontal" style="margin-top:16px">'
                + '<div class="form-group"><label class="col-sm-4 control-label">Số lượng đạt</label><div class="col-sm-8"><input type="number" min="0" max="' + slip.so_luong_nhap + '" class="form-control" id="kDat" value="0"></div></div>'
                + '<div class="form-group"><label class="col-sm-4 control-label">Số lượng sửa lại</label><div class="col-sm-8"><input type="number" min="0" max="' + slip.so_luong_nhap + '" class="form-control" id="kSua" value="0"></div></div>'
                + '<div class="form-group"><label class="col-sm-4 control-label">Số lượng hỏng</label><div class="col-sm-8"><input type="number" min="0" max="' + slip.so_luong_nhap + '" class="form-control" id="kHong" value="0"></div></div>'
                + '<div class="form-group"><label class="col-sm-4 control-label">Ghi chú KCS</label><div class="col-sm-8"><textarea class="form-control" rows="2" id="kNote" placeholder="Bắt buộc khi có sửa hoặc hỏng"></textarea></div></div>'
                + '</div>'
                + '<div id="kcsSum" class="notice notice-info"></div>',
            onOpen: function ($modal) {
                function update() {
                    var dat = Number($('#kDat').val()) || 0;
                    var sua = Number($('#kSua').val()) || 0;
                    var hong = Number($('#kHong').val()) || 0;
                    var sum = dat + sua + hong;
                    var left = slip.so_luong_nhap - sum;
                    var over = left < 0;
                    $('#kcsSum').removeClass('notice-info notice-danger notice-warning');
                    if (over) {
                        $('#kcsSum').addClass('notice-danger').html('Tổng đạt + sửa + hỏng = <strong>' + MM.number(sum) + '</strong>, vượt quá số lượng nhập <strong>' + MM.number(slip.so_luong_nhap) + '</strong>.');
                    } else if (left > 0) {
                        $('#kcsSum').addClass('notice-warning').html('Còn <strong>' + MM.number(left) + '</strong> sản phẩm chưa phân loại.');
                    } else {
                        $('#kcsSum').addClass('notice-info').html('Đã khớp: ' + MM.number(dat) + ' đạt + ' + MM.number(sua) + ' sửa + ' + MM.number(hong) + ' hỏng = ' + MM.number(sum) + '.');
                    }
                }
                $('#kDat, #kSua, #kHong').on('input', update);
                update();
            },
            onSave: function ($modal, close) {
                var dat = Number($('#kDat').val()) || 0;
                var sua = Number($('#kSua').val()) || 0;
                var hong = Number($('#kHong').val()) || 0;
                var note = $('#kNote').val().trim();
                if ([dat, sua, hong].some(function (v) { return v < 0 || isNaN(v); })) { return MM.modalError($modal, 'Số lượng phải là số không âm.'); }
                if (dat + sua + hong !== slip.so_luong_nhap) {
                    return MM.modalError($modal, 'Tổng đạt + sửa + hỏng phải bằng đúng số lượng nhập (' + MM.number(slip.so_luong_nhap) + ').');
                }
                if (sua > 0 && !note) { return MM.modalError($modal, 'Vui lòng ghi chú lý do khi có hàng sửa lại.'); }
                if ((sua + hong) > 0 && !note) { return MM.modalError($modal, 'Vui lòng ghi chú khi có hàng lỗi.'); }

                var status = sua > 0 ? 'TRA_LAI_SUA' : 'DA_XAC_NHAN';
                var label = sua > 0 ? 'trả lại sửa' : 'xác nhận đạt';
                if (!window.confirm('Lưu kết quả và chuyển phiếu sang "' + label + '"?')) { return; }
                MM.api.put('productionSlips', slip.ma_phieu, {
                    so_luong_dat: dat,
                    so_luong_sua_lai: sua,
                    so_luong_hong: hong,
                    trang_thai: status,
                    nguoi_kiem_kcs: MM.session.ma_nv || MM.session.username,
                    ghi_chu_kcs: note || (status === 'DA_XAC_NHAN' ? 'Đạt kiểm định' : '')
                }).then(function () { close(); MM.flash('Đã lưu kết quả KCS cho phiếu #' + slip.ma_phieu + '.'); return reload(); })
                    .catch(function (error) { MM.modalError($modal, error.message); });
            }
        });
    }

    function detail(slip) {
        var nv = empMap[slip.ma_nv];
        MM.openModal({
            title: 'Chi tiết phiếu #' + slip.ma_phieu,
            saveLabel: 'Đóng',
            body: '<div class="detail-grid">'
                + '<div class="detail-item"><div class="dt">Nhân viên</div><div class="dd">' + MM.escape(nv ? nv.ho_ten + ' (' + nv.ma_nv + ')' : slip.ma_nv) + '</div></div>'
                + '<div class="detail-item"><div class="dt">Chuyền</div><div class="dd">' + MM.escape(deptMap[slip.ma_don_vi] ? deptMap[slip.ma_don_vi].ten_don_vi : slip.ma_don_vi) + '</div></div>'
                + '<div class="detail-item"><div class="dt">Ngày</div><div class="dd">' + MM.date(slip.ngay_lam_viec) + '</div></div>'
                + '<div class="detail-item"><div class="dt">Công đoạn</div><div class="dd">' + MM.escape(opMap[slip.ma_cong_doan] ? opMap[slip.ma_cong_doan].ten_cong_doan : slip.ma_cong_doan) + '</div></div>'
                + '<div class="detail-item"><div class="dt">Số lượng nhập</div><div class="dd">' + MM.number(slip.so_luong_nhap) + '</div></div>'
                + '<div class="detail-item"><div class="dt">Đạt / Sửa / Hỏng</div><div class="dd">' + MM.number(slip.so_luong_dat) + ' / ' + MM.number(slip.so_luong_sua_lai) + ' / ' + MM.number(slip.so_luong_hong) + '</div></div>'
                + '<div class="detail-item"><div class="dt">Tỷ lệ lỗi</div><div class="dd">' + errorRate(slip).toFixed(1) + ' %</div></div>'
                + '<div class="detail-item"><div class="dt">Người kiểm</div><div class="dd">' + MM.escape(slip.nguoi_kiem_kcs || '—') + '</div></div>'
                + '<div class="detail-item"><div class="dt">Trạng thái</div><div class="dd">' + MM.badge(slip.trang_thai) + '</div></div>'
                + '<div class="detail-item"><div class="dt">Ghi chú</div><div class="dd">' + MM.escape(slip.ghi_chu_kcs || '—') + '</div></div>'
                + '</div>',
            onSave: function ($modal, close) { close(); }
        });
    }

    function reload() {
        return MM.api.get('productionSlips').then(function (rows) {
            slips = rows;
            renderStats();
            render();
        });
    }

    function initialLoad() {
        return Promise.all([MM.api.get('productionSlips'), MM.api.get('employees'), MM.api.get('departments'), MM.api.get('operations'), MM.api.get('policy')]).then(function (result) {
            slips = result[0];
            employees = result[1];
            departments = result[2];
            operations = result[3];
            var policy = result[4].filter(function (p) { return p.ma_cau_hinh === 'NGUONG_LOI_CHO_PHEP'; })[0];
            threshold = policy ? Number(policy.gia_tri_tham_so) : 2;
            empMap = MM.map(employees, 'ma_nv');
            deptMap = MM.map(departments, 'ma_don_vi');
            opMap = MM.map(operations, 'ma_cong_doan');
            if (!canInspect) {
                $('#kcsActorNotice').html('<div class="notice notice-warning">Tài khoản quản trị chưa gắn hồ sơ nhân viên: có thể xem phiếu nhưng không thể kiểm định KCS vì cần ghi nhận người kiểm là nhân viên. '
                    + 'Vui lòng dùng tài khoản KCS có hồ sơ nhân viên để xác nhận phiếu.</div>');
            }
            fillLineFilter();
            renderStats();
            render();
        }).catch(function (error) {
            $('#kcsTable').html(MM.empty('Không tải được dữ liệu', error.message, 'glyphicon-warning-sign'));
        });
    }

    $('#fltStatus, #fltDate, #fltLine').on('change', render);
    $('#fltSearch').on('input', render);
    $('#reloadKcs').on('click', function () { reload().then(function () { MM.flash('Đã tải lại danh sách phiếu.'); }); });
    $('#kcsTable').on('click', '[data-inspect]', function () {
        var id = Number($(this).data('inspect'));
        inspect(slips.filter(function (s) { return s.ma_phieu === id; })[0]);
    });
    $('#kcsTable').on('click', '[data-detail]', function () {
        var id = Number($(this).data('detail'));
        detail(slips.filter(function (s) { return s.ma_phieu === id; })[0]);
    });

    initialLoad();
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
