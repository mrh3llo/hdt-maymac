<?php
$PAGE = [
    'title' => 'Phòng ban & chuyền may',
    'heading' => 'Phòng ban & chuyền may',
    'caption' => 'Danh mục đơn vị sản xuất và phòng ban.',
    'active' => 'departments',
    'roles' => ['ADMIN', 'HR'],
];
require __DIR__ . '/../includes/header.php';
?>

<div class="card-panel">
    <div class="toolbar">
        <input type="search" class="form-control" id="deptSearch" placeholder="Tìm mã hoặc tên đơn vị…">
        <select class="form-control" id="deptType"></select>
        <span class="spacer"></span>
        <button type="button" class="btn btn-primary" id="addDept"><span class="glyphicon glyphicon-plus"></span> Thêm đơn vị</button>
    </div>
    <div id="deptTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
</div>

<script>
window.MM_PAGE = function (MM) {
    var departments = [];
    var employees = [];
    var typeLabels = MM.cfg.LOAI_DON_VI;

    $('#deptType').html(MM.options(typeLabels, '', true, 'Tất cả loại đơn vị'));

    function countEmployees(maDonVi) {
        return employees.filter(function (e) { return e.ma_don_vi === maDonVi && e.trang_thai === 'DANG_LAM'; }).length;
    }

    function render() {
        var term = $('#deptSearch').val().trim().toLowerCase();
        var type = $('#deptType').val();
        var rows = departments.filter(function (d) {
            return (!term || (d.ma_don_vi + ' ' + d.ten_don_vi).toLowerCase().indexOf(term) >= 0) && (!type || d.loai_don_vi === type);
        });

        MM.renderTable('#deptTable', {
            rows: rows,
            emptyTitle: 'Không có đơn vị phù hợp',
            columns: [
                { label: 'Mã đơn vị', render: function (d) { return '<strong>' + MM.escape(d.ma_don_vi) + '</strong>'; } },
                { label: 'Tên đơn vị', key: 'ten_don_vi' },
                { label: 'Loại', render: function (d) { return MM.escape(MM.deptTypeLabel(d.loai_don_vi)); } },
                { label: 'Định mức/ngày', cls: 'num', render: function (d) {
                    return d.dinh_muc_san_luong_ngay ? MM.number(d.dinh_muc_san_luong_ngay) + ' SP' : '—';
                } },
                { label: 'Nhân sự', cls: 'num', render: function (d) { return MM.number(countEmployees(d.ma_don_vi)); } },
                { label: 'Trạng thái', render: function (d) { return MM.badge(d.trang_thai); } },
                { label: 'Thao tác', cls: 'actions', render: function (d) {
                    return '<button class="btn btn-default btn-xs" data-edit="' + MM.escape(d.ma_don_vi) + '">Sửa</button>'
                        + '<button class="btn btn-default btn-xs" data-status="' + MM.escape(d.ma_don_vi) + '">'
                        + (d.trang_thai === 'HOAT_DONG' ? 'Tạm ngưng' : 'Kích hoạt') + '</button>';
                } }
            ],
            footer: 'Tổng cộng ' + rows.length + ' đơn vị.'
        });
    }

    function openForm(dept) {
        var isEdit = !!dept;
        MM.openModal({
            title: isEdit ? 'Sửa đơn vị' : 'Thêm đơn vị',
            body: MM.modalForm([
                { label: 'Mã đơn vị', input: '<input class="form-control" id="fdCode" value="' + MM.escape(dept ? dept.ma_don_vi : '') + '"' + (isEdit ? ' readonly' : ' placeholder="VD: CHUYEN_03"') + '>' },
                { label: 'Tên đơn vị', input: '<input class="form-control" id="fdName" value="' + MM.escape(dept ? dept.ten_don_vi : '') + '">' },
                { label: 'Loại đơn vị', input: '<select class="form-control" id="fdType">' + MM.options(typeLabels, dept ? dept.loai_don_vi : 'CHUYEN_MAY') + '</select>' },
                { label: 'Định mức/ngày', input: '<input type="number" min="0" class="form-control" id="fdTarget" value="' + (dept ? dept.dinh_muc_san_luong_ngay : 0) + '">', hint: 'Sản lượng chung của chuyền trong một ngày; để 0 nếu không áp dụng.' },
                { label: 'Trạng thái', input: '<select class="form-control" id="fdStatus">' + MM.options({ HOAT_DONG: MM.label('HOAT_DONG'), TAM_NGUNG: MM.label('TAM_NGUNG') }, dept ? dept.trang_thai : 'HOAT_DONG') + '</select>' }
            ]),
            saveLabel: isEdit ? 'Cập nhật' : 'Thêm đơn vị',
            onSave: function ($modal, close) {
                var code = $('#fdCode').val().trim().toUpperCase();
                var name = $('#fdName').val().trim();
                var target = Number($('#fdTarget').val());
                if (!/^[A-Z0-9_]{3,20}$/.test(code)) { return MM.modalError($modal, 'Mã đơn vị gồm chữ in hoa, số, gạch dưới (3–20 ký tự).'); }
                if (!name) { return MM.modalError($modal, 'Vui lòng nhập tên đơn vị.'); }
                if (isNaN(target) || target < 0) { return MM.modalError($modal, 'Định mức phải là số không âm.'); }
                if (!isEdit && departments.some(function (d) { return d.ma_don_vi === code; })) {
                    return MM.modalError($modal, 'Mã đơn vị đã tồn tại.');
                }
                var payload = { ten_don_vi: name, loai_don_vi: $('#fdType').val(), dinh_muc_san_luong_ngay: target, trang_thai: $('#fdStatus').val() };
                var action = isEdit ? MM.api.put('departments', dept.ma_don_vi, payload) : MM.api.post('departments', Object.assign({ ma_don_vi: code }, payload));
                action.then(function () {
                    close();
                    MM.flash(isEdit ? 'Đã cập nhật đơn vị.' : 'Đã thêm đơn vị mới.');
                    return load();
                }).catch(function (error) { MM.modalError($modal, error.message); });
            }
        });
    }

    function load() {
        return Promise.all([MM.api.get('departments'), MM.api.get('employees')]).then(function (result) {
            departments = result[0];
            employees = result[1];
            render();
        }).catch(function (error) {
            $('#deptTable').html(MM.empty('Không tải được dữ liệu', error.message, 'glyphicon-warning-sign'));
        });
    }

    $('#deptSearch').on('input', render);
    $('#deptType').on('change', render);
    $('#addDept').on('click', function () { openForm(null); });
    $('#deptTable').on('click', '[data-edit]', function () {
        var code = $(this).data('edit');
        openForm(departments.filter(function (d) { return d.ma_don_vi === code; })[0]);
    });
    $('#deptTable').on('click', '[data-status]', function () {
        var code = $(this).data('status');
        var dept = departments.filter(function (d) { return d.ma_don_vi === code; })[0];
        var next = dept.trang_thai === 'HOAT_DONG' ? 'TAM_NGUNG' : 'HOAT_DONG';
        if (next === 'TAM_NGUNG' && countEmployees(code) > 0) {
            MM.flash('Đơn vị còn ' + countEmployees(code) + ' nhân sự đang làm. Hãy điều chuyển nhân sự trước khi tạm ngưng.', 'warning');
            return;
        }
        MM.api.put('departments', code, { trang_thai: next }).then(function () {
            MM.flash('Đã cập nhật trạng thái đơn vị.');
            return load();
        }).catch(function (error) { MM.flash(error.message, 'danger'); });
    });

    load();
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
