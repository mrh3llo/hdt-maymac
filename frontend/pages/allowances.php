<?php
$PAGE = [
    'title' => 'Phụ cấp & trợ cấp',
    'heading' => 'Phụ cấp & trợ cấp',
    'caption' => 'Danh mục chính sách phụ cấp và phân bổ theo từng nhân viên.',
    'active' => 'allowances',
    'roles' => ['ADMIN', 'HR'],
];
require __DIR__ . '/../includes/header.php';
?>

<div class="card-panel">
    <ul class="nav nav-tabs" role="tablist">
        <li role="presentation" class="active"><a href="#tabCatalog" aria-controls="tabCatalog" role="tab" data-toggle="tab">Danh mục phụ cấp</a></li>
        <li role="presentation"><a href="#tabAssign" aria-controls="tabAssign" role="tab" data-toggle="tab">Phân bổ nhân viên</a></li>
    </ul>

    <div class="tab-content">
        <div role="tabpanel" class="tab-pane active" id="tabCatalog">
            <div class="toolbar">
                <span class="text-muted">Ba nhóm phụ cấp: thâm niên, đi lại, ăn uống.</span>
                <span class="spacer"></span>
                <button type="button" class="btn btn-primary" id="addAllowance"><span class="glyphicon glyphicon-plus"></span> Thêm danh mục</button>
            </div>
            <div id="catalogTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
        </div>

        <div role="tabpanel" class="tab-pane" id="tabAssign">
            <div class="notice notice-info">
                Phụ cấp phải <strong>phủ trọn kỳ lương</strong>: ngày hiệu lực bắt đầu từ đầu kỳ (hoặc trước đó), ngày hết hạn để trống hoặc trùng/sau ngày kết thúc kỳ.
                Không chia tỷ lệ giữa kỳ — mọi thay đổi chỉ áp dụng từ đầu kỳ sau; không ghi đè kỳ đã khóa/chốt.
                Phụ cấp theo ngày công (ăn ca) tính theo ngày công thực tế hợp lệ, không chuyển thành cố định tháng.
            </div>
            <div class="toolbar">
                <input type="search" class="form-control" id="assignSearch" placeholder="Tìm nhân sự…">
                <select class="form-control" id="assignType"></select>
                <select class="form-control" id="assignStatus"></select>
                <span class="spacer"></span>
                <button type="button" class="btn btn-primary" id="addAssign"><span class="glyphicon glyphicon-plus"></span> Gán phụ cấp</button>
            </div>
            <div id="assignTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
        </div>
    </div>
</div>

<script>
window.MM_PAGE = function (MM) {
    var METHOD_LABELS = {
        THEO_THAM_NIEN: 'Theo thâm niên',
        CO_DINH_THANG: 'Cố định theo tháng',
        THEO_NGAY_CONG: 'Theo ngày công'
    };
    var allowances = [];
    var assignments = [];
    var employees = [];
    var employeeMap = {};
    var allowanceMap = {};

    function typeOptions(selected, emptyLabel) {
        return MM.options(allowances.reduce(function (acc, a) { acc[a.ma_phu_cap] = a.ten_phu_cap; return acc; }, {}), selected, true, emptyLabel || 'Tất cả loại');
    }

    function renderCatalog() {
        MM.renderTable('#catalogTable', {
            rows: allowances,
            emptyTitle: 'Chưa có danh mục phụ cấp',
            columns: [
                { label: 'Mã', render: function (a) { return '<strong>' + MM.escape(a.ma_phu_cap) + '</strong>'; } },
                { label: 'Tên phụ cấp', key: 'ten_phu_cap' },
                { label: 'Cách tính', render: function (a) { return MM.escape(METHOD_LABELS[a.phuong_thuc_tinh] || a.phuong_thuc_tinh); } },
                { label: 'Mức mặc định', cls: 'num', render: function (a) { return MM.money(a.don_gia_mac_dinh); } },
                { label: 'Miễn thuế TNCN', render: function (a) { return a.mien_thue_tncn ? '<span class="badge-soft badge-success">Có</span>' : '<span class="badge-soft badge-muted">Không</span>'; } },
                { label: 'Trạng thái', render: function (a) { return MM.badge(a.trang_thai); } },
                { label: 'Thao tác', cls: 'actions', render: function (a) {
                    return '<button class="btn btn-default btn-xs" data-allowance="' + MM.escape(a.ma_phu_cap) + '">Sửa</button>';
                } }
            ]
        });
    }

    function renderAssignments() {
        var term = $('#assignSearch').val().trim().toLowerCase();
        var type = $('#assignType').val();
        var status = $('#assignStatus').val();
        var rows = assignments.filter(function (item) {
            var nv = employeeMap[item.ma_nv];
            var haystack = (item.ma_nv + ' ' + (nv ? nv.ho_ten : '')).toLowerCase();
            return (!term || haystack.indexOf(term) >= 0) && (!type || item.ma_phu_cap === type) && (!status || item.trang_thai === status);
        });

        MM.renderTable('#assignTable', {
            rows: rows,
            emptyTitle: 'Không có phân bổ phù hợp',
            columns: [
                { label: 'Nhân sự', render: function (a) {
                    var nv = employeeMap[a.ma_nv];
                    return nv ? '<strong>' + MM.escape(nv.ho_ten) + '</strong><div class="text-muted small">' + MM.escape(nv.ma_nv) + '</div>' : MM.escape(a.ma_nv);
                } },
                { label: 'Loại phụ cấp', render: function (a) { return MM.escape(allowanceMap[a.ma_phu_cap] ? allowanceMap[a.ma_phu_cap].ten_phu_cap : a.ma_phu_cap); } },
                { label: 'Mức hưởng', cls: 'num', render: function (a) { return MM.money(a.muc_huong_ap_dung); } },
                { label: 'Hiệu lực', render: function (a) { return MM.date(a.ngay_hieu_luc); } },
                { label: 'Hết hạn', render: function (a) { return a.ngay_het_han ? MM.date(a.ngay_het_han) : 'Không thời hạn'; } },
                { label: 'Trạng thái', render: function (a) { return MM.badge(a.trang_thai); } },
                { label: 'Thao tác', cls: 'actions', render: function (a) {
                    return '<button class="btn btn-default btn-xs" data-assign="' + a.id + '">Sửa</button>'
                        + (a.trang_thai === 'DANG_HUONG' ? '<button class="btn btn-default btn-xs" data-stop="' + a.id + '">Ngừng</button>' : '');
                } }
            ],
            footer: 'Hiển thị ' + rows.length + ' / ' + assignments.length + ' phân bổ.'
        });
    }

    function openAllowanceForm(item) {
        var isEdit = !!item;
        MM.openModal({
            title: isEdit ? 'Sửa danh mục phụ cấp' : 'Thêm danh mục phụ cấp',
            body: MM.modalForm([
                { label: 'Mã phụ cấp', input: '<input class="form-control" id="faCode" value="' + MM.escape(item ? item.ma_phu_cap : '') + '"' + (isEdit ? ' readonly' : ' placeholder="VD: PC_XANG_XE"') + '>' },
                { label: 'Tên phụ cấp', input: '<input class="form-control" id="faName" value="' + MM.escape(item ? item.ten_phu_cap : '') + '">' },
                { label: 'Cách tính', input: '<select class="form-control" id="faMethod">' + MM.options(METHOD_LABELS, item ? item.phuong_thuc_tinh : 'CO_DINH_THANG') + '</select>' },
                { label: 'Mức mặc định', input: '<input type="number" min="0" class="form-control" id="faAmount" value="' + (item ? item.don_gia_mac_dinh : 0) + '">' },
                { label: 'Miễn thuế TNCN', input: '<select class="form-control" id="faTax">' + MM.options({ 0: 'Không miễn thuế', 1: 'Miễn thuế TNCN' }, item && item.mien_thue_tncn ? '1' : '0') + '</select>' },
                { label: 'Trạng thái', input: '<select class="form-control" id="faStatus">' + MM.options({ HOAT_DONG: 'Hoạt động', NGUNG_AP_DUNG: 'Ngừng áp dụng' }, item ? item.trang_thai : 'HOAT_DONG') + '</select>' }
            ]),
            onSave: function ($modal, close) {
                var code = $('#faCode').val().trim().toUpperCase();
                var name = $('#faName').val().trim();
                var amount = Number($('#faAmount').val());
                if (!/^[A-Z0-9_]{3,30}$/.test(code)) { return MM.modalError($modal, 'Mã phụ cấp gồm chữ in hoa, số, gạch dưới (3–30 ký tự).'); }
                if (!name) { return MM.modalError($modal, 'Vui lòng nhập tên phụ cấp.'); }
                if (isNaN(amount) || amount < 0) { return MM.modalError($modal, 'Mức mặc định phải là số không âm.'); }
                if (!isEdit && allowances.some(function (a) { return a.ma_phu_cap === code; })) { return MM.modalError($modal, 'Mã phụ cấp đã tồn tại.'); }
                var payload = {
                    ten_phu_cap: name,
                    phuong_thuc_tinh: $('#faMethod').val(),
                    don_gia_mac_dinh: amount,
                    mien_thue_tncn: $('#faTax').val() === '1',
                    trang_thai: $('#faStatus').val()
                };
                var action = isEdit ? MM.api.put('allowances', item.ma_phu_cap, payload) : MM.api.post('allowances', Object.assign({ ma_phu_cap: code }, payload));
                action.then(function () { close(); MM.flash('Đã lưu danh mục phụ cấp.'); return load(); })
                    .catch(function (error) { MM.modalError($modal, error.message); });
            }
        });
    }

    function openAssignForm(item) {
        var isEdit = !!item;
        var employeeOptions = employees.map(function (nv) {
            return '<option value="' + nv.ma_nv + '"' + (item && item.ma_nv === nv.ma_nv ? ' selected' : '') + '>'
                + MM.escape(nv.ma_nv + ' · ' + nv.ho_ten) + '</option>';
        }).join('');
        MM.openModal({
            title: isEdit ? 'Sửa phân bổ phụ cấp' : 'Gán phụ cấp cho nhân viên',
            body: MM.modalForm([
                { label: 'Nhân sự', input: '<select class="form-control" id="fbEmployee">' + employeeOptions + '</select>' },
                { label: 'Loại phụ cấp', input: '<select class="form-control" id="fbType">' + typeOptions(item ? item.ma_phu_cap : '', 'Chọn loại phụ cấp') + '</select>' },
                { label: 'Mức hưởng', input: '<input type="number" min="0" class="form-control" id="fbAmount" value="' + (item ? item.muc_huong_ap_dung : 0) + '">', hint: 'Để 0 nếu muốn dùng mức mặc định của danh mục.' },
                { label: 'Ngày hiệu lực', input: '<input type="date" class="form-control" id="fbFrom" value="' + (item ? item.ngay_hieu_luc : MM.todayISO()) + '"><p class="help-block">Phải từ đầu kỳ lương trở về trước để phủ trọn kỳ; đổi từ kỳ sau thì chọn ngày đầu kỳ sau.</p>' },
                { label: 'Ngày hết hạn', input: '<input type="date" class="form-control" id="fbTo" value="' + (item && item.ngay_het_han ? item.ngay_het_han : '') + '"><p class="help-block">Bỏ trống nếu không thời hạn; nếu có phải sau ngày hiệu lực và không rơi giữa kỳ lương.</p>' },
                { label: 'Trạng thái', input: '<select class="form-control" id="fbStatus">' + MM.options({ DANG_HUONG: 'Đang hưởng', TAM_DUNG: 'Tạm dừng', HET_HIEU_LUC: 'Hết hiệu lực' }, item ? item.trang_thai : 'DANG_HUONG') + '</select>' }
            ]),
            onSave: function ($modal, close) {
                var maNv = $('#fbEmployee').val();
                var type = $('#fbType').val();
                var amount = Number($('#fbAmount').val());
                var from = $('#fbFrom').val();
                var to = $('#fbTo').val();
                if (!type) { return MM.modalError($modal, 'Vui lòng chọn loại phụ cấp.'); }
                if (isNaN(amount) || amount < 0) { return MM.modalError($modal, 'Mức hưởng phải là số không âm.'); }
                if (!from) { return MM.modalError($modal, 'Vui lòng chọn ngày hiệu lực.'); }
                if (to && to < from) { return MM.modalError($modal, 'Ngày hết hạn phải sau ngày hiệu lực.'); }
                var status = $('#fbStatus').val();
                var duplicate = assignments.some(function (a) {
                    return a.ma_nv === maNv && a.ma_phu_cap === type && a.trang_thai === 'DANG_HUONG'
                        && status === 'DANG_HUONG' && (!item || a.id !== item.id);
                });
                if (duplicate) { return MM.modalError($modal, 'Nhân viên đã có phụ cấp này đang hưởng.'); }
                var payload = {
                    ma_nv: maNv,
                    ma_phu_cap: type,
                    muc_huong_ap_dung: amount,
                    ngay_hieu_luc: from,
                    ngay_het_han: to || null,
                    trang_thai: status
                };
                var action = isEdit ? MM.api.put('employeeAllowances', item.id, payload) : MM.api.post('employeeAllowances', payload);
                action.then(function () { close(); MM.flash('Đã lưu phân bổ phụ cấp.'); return load(); })
                    .catch(function (error) { MM.modalError($modal, error.message); });
            }
        });
    }

    function load() {
        return Promise.all([MM.api.get('allowances'), MM.api.get('employeeAllowances'), MM.api.get('employees')]).then(function (result) {
            allowances = result[0];
            assignments = result[1];
            employees = result[2];
            employeeMap = MM.map(employees, 'ma_nv');
            allowanceMap = MM.map(allowances, 'ma_phu_cap');
            $('#assignType').html(typeOptions($('#assignType').val()));
            $('#assignStatus').html(MM.options({ DANG_HUONG: 'Đang hưởng', TAM_DUNG: 'Tạm dừng', HET_HIEU_LUC: 'Hết hiệu lực' }, $('#assignStatus').val(), true, 'Tất cả trạng thái'));
            renderCatalog();
            renderAssignments();
        }).catch(function (error) {
            $('#catalogTable').html(MM.empty('Không tải được dữ liệu', error.message, 'glyphicon-warning-sign'));
        });
    }

    $('#addAllowance').on('click', function () { openAllowanceForm(null); });
    $('#catalogTable').on('click', '[data-allowance]', function () {
        var code = $(this).data('allowance');
        openAllowanceForm(allowances.filter(function (a) { return a.ma_phu_cap === code; })[0]);
    });

    $('#assignSearch').on('input', renderAssignments);
    $('#assignType, #assignStatus').on('change', renderAssignments);
    $('#addAssign').on('click', function () { openAssignForm(null); });
    $('#assignTable').on('click', '[data-assign]', function () {
        var id = Number($(this).data('assign'));
        openAssignForm(assignments.filter(function (a) { return a.id === id; })[0]);
    });
    $('#assignTable').on('click', '[data-stop]', function () {
        var id = Number($(this).data('stop'));
        if (!window.confirm('Ngừng áp dụng phụ cấp này cho nhân viên?')) { return; }
        MM.api.put('employeeAllowances', id, { trang_thai: 'TAM_DUNG' }).then(function () {
            MM.flash('Đã tạm dừng phụ cấp.');
            return load();
        }).catch(function (error) { MM.flash(error.message, 'danger'); });
    });

    load();
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
