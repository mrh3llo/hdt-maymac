<?php
$PAGE = [
    'title' => 'Quản lý tài khoản',
    'heading' => 'Quản lý tài khoản',
    'caption' => 'Quản lý tài khoản, vai trò và trạng thái truy cập.',
    'active' => 'accounts',
    'roles' => ['ADMIN'],
];
require __DIR__ . '/../includes/header.php';
?>

<div class="card-panel">
    <div class="toolbar">
        <input type="search" class="form-control" id="accountSearch" placeholder="Tìm tên đăng nhập hoặc nhân sự…">
        <select class="form-control" id="roleFilter"></select>
        <span class="spacer"></span>
        <button type="button" class="btn btn-primary" id="addAccount">
            <span class="glyphicon glyphicon-plus"></span> Thêm tài khoản
        </button>
    </div>
    <div id="accountTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
</div>

<script>
window.MM_PAGE = function (MM) {
    var accounts = [];
    var employees = [];
    var employeeMap = {};
    $('#roleFilter').html(MM.options(MM.cfg.ROLES, '', true, 'Tất cả vai trò'));

    function render() {
        var term = $('#accountSearch').val().trim().toLowerCase();
        var role = $('#roleFilter').val();
        var rows = accounts.filter(function (account) {
            var nv = account.ma_nv ? employeeMap[account.ma_nv] : null;
            var haystack = (account.ten_dang_nhap + ' ' + (nv ? nv.ho_ten + ' ' + nv.ma_nv : '')).toLowerCase();
            return (!term || haystack.indexOf(term) >= 0) && (!role || account.vai_tro === role);
        });

        MM.renderTable('#accountTable', {
            rows: rows,
            emptyTitle: 'Không có tài khoản phù hợp',
            columns: [
                { label: 'Tên đăng nhập', render: function (a) {
                    return '<strong>' + MM.escape(a.ten_dang_nhap) + '</strong>'
                        + (a.ten_dang_nhap === MM.session.username ? ' <span class="badge-soft badge-info">Bạn</span>' : '');
                } },
                { label: 'Nhân sự', render: function (a) {
                    var nv = a.ma_nv ? employeeMap[a.ma_nv] : null;
                    return nv ? MM.escape(nv.ho_ten) + '<div class="text-muted small">' + MM.escape(nv.ma_nv) + '</div>'
                        : '<span class="text-muted">Không gắn hồ sơ</span>';
                } },
                { label: 'Vai trò', render: function (a) { return '<span class="badge-soft badge-info">' + MM.escape(MM.roleLabel(a.vai_tro)) + '</span>'; } },
                { label: 'Trạng thái', render: function (a) {
                    return a.trang_thai_hoat_dong ? '<span class="badge-soft badge-success">Đang hoạt động</span>' : '<span class="badge-soft badge-danger">Đã khóa</span>';
                } },
                { label: 'Thao tác', cls: 'actions', render: function (a) {
                    return '<button class="btn btn-default btn-xs" data-edit="' + a.id + '"><span class="glyphicon glyphicon-pencil"></span> Sửa</button>'
                        + '<button class="btn btn-default btn-xs" data-toggle="' + a.id + '">' + (a.trang_thai_hoat_dong ? 'Khóa' : 'Mở khóa') + '</button>';
                } }
            ],
            footer: 'Tổng cộng ' + rows.length + ' tài khoản.'
        });
    }

    function openForm(account) {
        var isEdit = !!account;
        var used = accounts.filter(function (a) { return a.ma_nv && (!account || a.id !== account.id); }).map(function (a) { return a.ma_nv; });
        var free = employees.filter(function (nv) { return used.indexOf(nv.ma_nv) < 0; });
        var employeeOptions = '<option value="">— Không gắn hồ sơ —</option>' + free.map(function (nv) {
            return '<option value="' + nv.ma_nv + '"' + (account && account.ma_nv === nv.ma_nv ? ' selected' : '') + '>'
                + MM.escape(nv.ma_nv + ' · ' + nv.ho_ten) + '</option>';
        }).join('');
        if (account && account.ma_nv && !employeeMap[account.ma_nv]) {
            employeeOptions += '<option value="' + account.ma_nv + '" selected>' + account.ma_nv + '</option>';
        }

        MM.openModal({
            title: isEdit ? 'Sửa tài khoản' : 'Thêm tài khoản',
            body: MM.modalForm([
                { label: 'Tên đăng nhập', input: '<input class="form-control" id="fUsername" value="' + MM.escape(account ? account.ten_dang_nhap : '') + '"' + (isEdit ? '' : ' placeholder="Ví dụ: CN009"') + '>' },
                { label: 'Nhân sự', input: '<select class="form-control" id="fEmployee">' + employeeOptions + '</select>', hint: 'Tài khoản quản trị có thể không gắn hồ sơ nhân viên.' },
                { label: 'Vai trò', input: '<select class="form-control" id="fRole">' + MM.options(MM.cfg.ROLES, account ? account.vai_tro : 'NHAN_VIEN') + '</select>' },
                { label: 'Trạng thái', input: '<select class="form-control" id="fActive"><option value="1"' + (!account || account.trang_thai_hoat_dong ? ' selected' : '') + '>Đang hoạt động</option><option value="0"' + (account && !account.trang_thai_hoat_dong ? ' selected' : '') + '>Khóa tài khoản</option></select>' },
                { label: 'Mật khẩu', input: '<input type="password" class="form-control" id="fPassword" autocomplete="new-password">', hint: isEdit ? 'Để trống để giữ mật khẩu hiện tại.' : 'Nhập mật khẩu cho tài khoản mới.' }
            ]),
            saveLabel: isEdit ? 'Cập nhật' : 'Tạo tài khoản',
            onSave: function ($modal, close) {
                var username = $('#fUsername').val().trim();
                var role = $('#fRole').val();
                var password = $('#fPassword').val();
                if (!username) { return MM.modalError($modal, 'Vui lòng nhập tên đăng nhập.'); }
                if (!/^[A-Za-z0-9_.-]{3,50}$/.test(username)) { return MM.modalError($modal, 'Tên đăng nhập chỉ gồm chữ, số, dấu chấm, gạch dưới và dài 3–50 ký tự.'); }
                if (!isEdit && !password) { return MM.modalError($modal, 'Vui lòng nhập mật khẩu.'); }
                if (password && password.length < 12) { return MM.modalError($modal, 'Mật khẩu cần ít nhất 12 ký tự.'); }
                var duplicate = accounts.some(function (a) {
                    return a.ten_dang_nhap.toLowerCase() === username.toLowerCase() && (!account || a.id !== account.id);
                });
                if (duplicate) { return MM.modalError($modal, 'Tên đăng nhập đã tồn tại.'); }

                var payload = {
                    ten_dang_nhap: username,
                    ma_nv: $('#fEmployee').val() || null,
                    vai_tro: role,
                    trang_thai_hoat_dong: $('#fActive').val() === '1'
                };
                if (password) { payload.password = password; }
                var action = isEdit ? MM.api.put('accounts', account.id, payload) : MM.api.post('accounts', payload);
                action.then(function () {
                    close();
                    MM.flash(isEdit ? 'Đã cập nhật tài khoản.' : 'Đã tạo tài khoản mới.');
                    return load();
                }).catch(function (error) { MM.modalError($modal, error.message); });
            }
        });
    }

    function load() {
        return Promise.all([MM.api.get('accounts'), MM.api.get('employees')]).then(function (result) {
            accounts = result[0];
            employees = result[1];
            employeeMap = MM.map(employees, 'ma_nv');
            render();
        }).catch(function (error) {
            $('#accountTable').html(MM.empty('Không tải được dữ liệu', error.message, 'glyphicon-warning-sign'));
        });
    }

    $('#accountSearch').on('input', render);
    $('#roleFilter').on('change', render);
    $('#addAccount').on('click', function () { openForm(null); });

    $(document).on('click', '[data-edit]', function () {
        var id = Number($(this).data('edit'));
        openForm(accounts.filter(function (a) { return a.id === id; })[0]);
    });

    $(document).on('click', '[data-toggle]', function () {
        var id = Number($(this).data('toggle'));
        var account = accounts.filter(function (a) { return a.id === id; })[0];
        if (!account) { return; }
        if (account.ten_dang_nhap === MM.session.username) { MM.flash('Không thể tự khóa tài khoản đang đăng nhập.', 'warning'); return; }
        var next = !account.trang_thai_hoat_dong;
        if (!window.confirm((next ? 'Mở khóa' : 'Khóa') + ' tài khoản "' + account.ten_dang_nhap + '"?')) { return; }
        MM.api.put('accounts', id, { trang_thai_hoat_dong: next }).then(function () {
            MM.flash(next ? 'Đã mở khóa tài khoản.' : 'Đã khóa tài khoản.');
            return load();
        }).catch(function (error) { MM.flash(error.message, 'danger'); });
    });

    load();
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
