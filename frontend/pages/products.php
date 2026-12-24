<?php
$PAGE = [
    'title' => 'Mã hàng & công đoạn',
    'heading' => 'Mã hàng & công đoạn',
    'caption' => 'Danh mục sản phẩm, đơn giá công đoạn, định mức và hệ số khó dùng cho phiếu sản lượng.',
    'active' => 'products',
    'roles' => ['ADMIN', 'KE_TOAN'],
];
require __DIR__ . '/../includes/header.php';
?>

<div class="card-panel">
    <ul class="nav nav-tabs" role="tablist">
        <li role="presentation" class="active"><a href="#tabProducts" role="tab" data-toggle="tab">Mã hàng</a></li>
        <li role="presentation"><a href="#tabOperations" role="tab" data-toggle="tab">Công đoạn</a></li>
    </ul>

    <div class="tab-content">
        <div role="tabpanel" class="tab-pane active" id="tabProducts">
            <div class="toolbar">
                <input type="search" class="form-control" id="productSearch" placeholder="Tìm mã hoặc tên sản phẩm…">
                <select class="form-control" id="productStatus"></select>
                <span class="spacer"></span>
                <button type="button" class="btn btn-primary" id="addProduct"><span class="glyphicon glyphicon-plus"></span> Thêm mã hàng</button>
            </div>
            <div id="productTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
        </div>

        <div role="tabpanel" class="tab-pane" id="tabOperations">
            <div class="toolbar">
                <select class="form-control" id="opProduct"></select>
                <input type="search" class="form-control" id="opSearch" placeholder="Tìm công đoạn…">
                <span class="spacer"></span>
                <button type="button" class="btn btn-primary" id="addOperation"><span class="glyphicon glyphicon-plus"></span> Thêm công đoạn</button>
            </div>
            <div id="opBudget"></div>
            <div id="opTable"><div class="skeleton"><span></span><span></span><span></span></div></div>
        </div>
    </div>
</div>

<script>
window.MM_PAGE = function (MM) {
    var products = [];
    var operations = [];
    var productMap = {};

    $('#productStatus').html(MM.options({ CHUAN_BI: 'Chuẩn bị', DANG_SAN_XUAT: 'Đang sản xuất', HOAN_THANH: 'Hoàn thành' }, '', true, 'Tất cả trạng thái'));

    function opSum(maHang) {
        return MM.sum(operations.filter(function (o) { return o.ma_hang === maHang; }), function (o) { return o.don_gia_cong_doan; });
    }

    function renderProducts() {
        var term = $('#productSearch').val().trim().toLowerCase();
        var status = $('#productStatus').val();
        var rows = products.filter(function (p) {
            return (!term || (p.ma_hang + ' ' + p.ten_san_pham + ' ' + p.khach_hang).toLowerCase().indexOf(term) >= 0)
                && (!status || p.trang_thai === status);
        });

        MM.renderTable('#productTable', {
            rows: rows,
            emptyTitle: 'Không có mã hàng phù hợp',
            columns: [
                { label: 'Mã hàng', render: function (p) { return '<strong>' + MM.escape(p.ma_hang) + '</strong>'; } },
                { label: 'Tên sản phẩm', render: function (p) {
                    return MM.escape(p.ten_san_pham) + '<div class="text-muted small">' + MM.escape(p.khach_hang) + '</div>';
                } },
                { label: 'Đặt hàng', cls: 'num', render: function (p) { return MM.number(p.so_luong_dat_hang) + ' SP'; } },
                { label: 'Ngân sách/SP', cls: 'num', render: function (p) { return MM.money(p.ngan_sach_don_gia); } },
                { label: 'Đơn giá công đoạn', cls: 'num', render: function (p) {
                    var sum = opSum(p.ma_hang);
                    var tone = sum > p.ngan_sach_don_gia ? 'text-danger' : '';
                    return '<span class="' + tone + '">' + MM.money(sum) + '</span>';
                } },
                { label: 'Giao hàng', render: function (p) { return MM.date(p.han_giao_hang); } },
                { label: 'Trạng thái', render: function (p) { return MM.badge(p.trang_thai); } },
                { label: 'Thao tác', cls: 'actions', render: function (p) {
                    return '<button class="btn btn-default btn-xs" data-view-product="' + MM.escape(p.ma_hang) + '">Chi tiết</button>'
                        + '<button class="btn btn-default btn-xs" data-edit-product="' + MM.escape(p.ma_hang) + '">Sửa</button>';
                } }
            ],
            footer: 'Tổng cộng ' + rows.length + ' mã hàng.'
        });
    }

    function budgetNotice(product) {
        var sum = opSum(product.ma_hang);
        var left = product.ngan_sach_don_gia - sum;
        var over = sum > product.ngan_sach_don_gia;
        return '<div class="notice ' + (over ? 'notice-danger' : 'notice-info') + '">'
            + 'Mã <strong>' + MM.escape(product.ma_hang) + '</strong>: tổng đơn giá công đoạn '
            + MM.money(sum) + ' / ngân sách ' + MM.money(product.ngan_sach_don_gia)
            + (over ? ' — <strong>vượt ngân sách ' + MM.money(-left) + '</strong>.'
                : ' — còn lại ' + MM.money(left) + '.')
            + '</div>';
    }

    function renderOperations() {
        var maHang = $('#opProduct').val();
        var term = $('#opSearch').val().trim().toLowerCase();
        var product = productMap[maHang];
        if (!product) {
            $('#opTable').html(MM.empty('Chưa chọn mã hàng', 'Chọn một mã hàng để xem công đoạn.', 'glyphicon-tags'));
            $('#opBudget').empty();
            return;
        }
        $('#opBudget').html(budgetNotice(product));
        var rows = operations.filter(function (o) {
            return o.ma_hang === maHang && (!term || (o.ma_cong_doan + ' ' + o.ten_cong_doan).toLowerCase().indexOf(term) >= 0);
        }).sort(function (a, b) { return a.thu_tu_cong_doan - b.thu_tu_cong_doan; });

        MM.renderTable('#opTable', {
            rows: rows,
            emptyTitle: 'Mã hàng chưa có công đoạn',
            columns: [
                { label: 'Thứ tự', cls: 'num', key: 'thu_tu_cong_doan' },
                { label: 'Mã công đoạn', render: function (o) { return '<strong>' + MM.escape(o.ma_cong_doan) + '</strong>'; } },
                { label: 'Tên công đoạn', key: 'ten_cong_doan' },
                { label: 'Đơn giá', cls: 'num', render: function (o) { return MM.money(o.don_gia_cong_doan); } },
                { label: 'Định mức/ngày', cls: 'num', render: function (o) { return MM.number(o.dinh_muc_ngay) + ' SP'; } },
                { label: 'Hệ số khó', cls: 'num', render: function (o) { return MM.number(o.he_so_kho); } },
                { label: 'Thao tác', cls: 'actions', render: function (o) {
                    return '<button class="btn btn-default btn-xs" data-edit-op="' + MM.escape(o.ma_cong_doan) + '">Sửa</button>';
                } }
            ],
            footer: 'Tổng đơn giá công đoạn: <strong>' + MM.money(opSum(maHang)) + '</strong>.'
        });
    }

    function openProductForm(product) {
        var isEdit = !!product;
        MM.openModal({
            title: isEdit ? 'Sửa mã hàng' : 'Thêm mã hàng',
            size: 'modal-lg',
            body: MM.modalForm([
                { label: 'Mã hàng', input: '<input class="form-control" id="fpCode" value="' + MM.escape(product ? product.ma_hang : '') + '"' + (isEdit ? ' readonly' : ' placeholder="VD: POLO_XK_2027A"') + '>' },
                { label: 'Tên sản phẩm', input: '<input class="form-control" id="fpName" value="' + MM.escape(product ? product.ten_san_pham : '') + '">' },
                { label: 'Khách hàng', input: '<input class="form-control" id="fpCustomer" value="' + MM.escape(product ? product.khach_hang : '') + '">' },
                { label: 'Số lượng đặt', input: '<input type="number" min="1" class="form-control" id="fpQty" value="' + (product ? product.so_luong_dat_hang : 1000) + '">' },
                { label: 'Ngân sách/SP', input: '<input type="number" min="0" class="form-control" id="fpBudget" value="' + (product ? product.ngan_sach_don_gia : 0) + '">', hint: 'Đơn giá gia công tối đa cho một sản phẩm.' },
                { label: 'Ngày bắt đầu', input: '<input type="date" class="form-control" id="fpStart" value="' + (product ? product.ngay_bat_dau : MM.todayISO()) + '">' },
                { label: 'Hạn giao hàng', input: '<input type="date" class="form-control" id="fpDue" value="' + (product ? product.han_giao_hang : '') + '">' },
                { label: 'Trạng thái', input: '<select class="form-control" id="fpStatus">' + MM.options({ CHUAN_BI: 'Chuẩn bị', DANG_SAN_XUAT: 'Đang sản xuất', HOAN_THANH: 'Hoàn thành' }, product ? product.trang_thai : 'CHUAN_BI') + '</select>' }
            ]),
            saveLabel: isEdit ? 'Cập nhật' : 'Tạo mã hàng',
            onSave: function ($modal, close) {
                var code = $('#fpCode').val().trim().toUpperCase();
                var name = $('#fpName').val().trim();
                var qty = Number($('#fpQty').val());
                var budget = Number($('#fpBudget').val());
                var start = $('#fpStart').val();
                var due = $('#fpDue').val();
                if (!/^[A-Z0-9_]{4,30}$/.test(code)) { return MM.modalError($modal, 'Mã hàng gồm chữ in hoa, số, gạch dưới (4–30 ký tự).'); }
                if (!name) { return MM.modalError($modal, 'Vui lòng nhập tên sản phẩm.'); }
                if (isNaN(qty) || qty <= 0) { return MM.modalError($modal, 'Số lượng đặt phải lớn hơn 0.'); }
                if (isNaN(budget) || budget < 0) { return MM.modalError($modal, 'Ngân sách/SP phải là số không âm.'); }
                if (!start || !due) { return MM.modalError($modal, 'Vui lòng chọn ngày bắt đầu và hạn giao hàng.'); }
                if (due < start) { return MM.modalError($modal, 'Hạn giao hàng phải sau ngày bắt đầu.'); }
                if (!isEdit && products.some(function (p) { return p.ma_hang === code; })) { return MM.modalError($modal, 'Mã hàng đã tồn tại.'); }
                var payload = {
                    ten_san_pham: name,
                    khach_hang: $('#fpCustomer').val().trim(),
                    so_luong_dat_hang: qty,
                    ngan_sach_don_gia: budget,
                    ngay_bat_dau: start,
                    han_giao_hang: due,
                    trang_thai: $('#fpStatus').val()
                };
                var action = isEdit ? MM.api.put('products', product.ma_hang, payload) : MM.api.post('products', Object.assign({ ma_hang: code }, payload));
                action.then(function () { close(); MM.flash('Đã lưu mã hàng.'); return load(); })
                    .catch(function (error) { MM.modalError($modal, error.message); });
            }
        });
    }

    function openOperationForm(op) {
        var isEdit = !!op;
        var maHang = op ? op.ma_hang : $('#opProduct').val();
        MM.openModal({
            title: isEdit ? 'Sửa công đoạn' : 'Thêm công đoạn',
            size: 'modal-lg',
            body: MM.modalForm([
                { label: 'Mã hàng', input: '<input class="form-control" value="' + MM.escape(maHang) + '" readonly>' },
                { label: 'Mã công đoạn', input: '<input class="form-control" id="foCode" value="' + MM.escape(op ? op.ma_cong_doan : '') + '"' + (isEdit ? ' readonly' : ' placeholder="VD: POLO_CD06_TUI"') + '>' },
                { label: 'Tên công đoạn', input: '<input class="form-control" id="foName" value="' + MM.escape(op ? op.ten_cong_doan : '') + '">' },
                { label: 'Thứ tự', input: '<input type="number" min="1" class="form-control" id="foOrder" value="' + (op ? op.thu_tu_cong_doan : operations.filter(function (o) { return o.ma_hang === maHang; }).length + 1) + '">' },
                { label: 'Đơn giá', input: '<input type="number" min="0" class="form-control" id="foPrice" value="' + (op ? op.don_gia_cong_doan : 0) + '">' },
                { label: 'Định mức/ngày', input: '<input type="number" min="1" class="form-control" id="foRate" value="' + (op ? op.dinh_muc_ngay : 100) + '">' },
                { label: 'Hệ số khó', input: '<input type="number" min="0" step="0.1" class="form-control" id="foFactor" value="' + (op ? op.he_so_kho : 1) + '">' }
            ]),
            saveLabel: isEdit ? 'Cập nhật' : 'Thêm công đoạn',
            onSave: function ($modal, close) {
                var code = $('#foCode').val().trim().toUpperCase();
                var name = $('#foName').val().trim();
                var order = Number($('#foOrder').val());
                var price = Number($('#foPrice').val());
                var rate = Number($('#foRate').val());
                var factor = Number($('#foFactor').val());
                if (!/^[A-Z0-9_]{4,40}$/.test(code)) { return MM.modalError($modal, 'Mã công đoạn gồm chữ in hoa, số, gạch dưới (4–40 ký tự).'); }
                if (!name) { return MM.modalError($modal, 'Vui lòng nhập tên công đoạn.'); }
                if (!(order >= 1)) { return MM.modalError($modal, 'Thứ tự phải từ 1 trở lên.'); }
                if (isNaN(price) || price < 0) { return MM.modalError($modal, 'Đơn giá phải là số không âm.'); }
                if (!(rate >= 1)) { return MM.modalError($modal, 'Định mức/ngày phải lớn hơn 0.'); }
                if (isNaN(factor) || factor < 0) { return MM.modalError($modal, 'Hệ số khó phải là số không âm.'); }
                var duplicate = operations.some(function (o) {
                    return o.ma_hang === maHang && o.ma_cong_doan === code && (!op || o.ma_cong_doan !== op.ma_cong_doan);
                });
                if (!isEdit && operations.some(function (o) { return o.ma_cong_doan === code; })) { return MM.modalError($modal, 'Mã công đoạn đã tồn tại.'); }
                if (duplicate) { return MM.modalError($modal, 'Mã công đoạn đã có trong mã hàng này.'); }

                var payload = {
                    ma_hang: maHang,
                    ten_cong_doan: name,
                    thu_tu_cong_doan: order,
                    don_gia_cong_doan: price,
                    dinh_muc_ngay: rate,
                    he_so_kho: factor
                };
                var action = isEdit ? MM.api.put('operations', op.ma_cong_doan, payload) : MM.api.post('operations', Object.assign({ ma_cong_doan: code }, payload));
                action.then(function () { close(); MM.flash('Đã lưu công đoạn.'); return load(); })
                    .catch(function (error) { MM.modalError($modal, error.message); });
            }
        });
    }

    function viewProduct(product) {
        var ops = operations.filter(function (o) { return o.ma_hang === product.ma_hang; })
            .sort(function (a, b) { return a.thu_tu_cong_doan - b.thu_tu_cong_doan; });
        MM.openModal({
            title: 'Chi tiết ' + product.ma_hang,
            size: 'modal-lg',
            saveLabel: 'Đóng',
            body: '<div class="detail-grid">'
                + '<div class="detail-item"><div class="dt">Tên sản phẩm</div><div class="dd"><strong>' + MM.escape(product.ten_san_pham) + '</strong></div></div>'
                + '<div class="detail-item"><div class="dt">Khách hàng</div><div class="dd">' + MM.escape(product.khach_hang) + '</div></div>'
                + '<div class="detail-item"><div class="dt">Số lượng đặt</div><div class="dd">' + MM.number(product.so_luong_dat_hang) + ' sản phẩm</div></div>'
                + '<div class="detail-item"><div class="dt">Ngân sách/SP</div><div class="dd">' + MM.money(product.ngan_sach_don_gia) + '</div></div>'
                + '<div class="detail-item"><div class="dt">Bắt đầu</div><div class="dd">' + MM.date(product.ngay_bat_dau) + '</div></div>'
                + '<div class="detail-item"><div class="dt">Hạn giao</div><div class="dd">' + MM.date(product.han_giao_hang) + '</div></div>'
                + '<div class="detail-item"><div class="dt">Trạng thái</div><div class="dd">' + MM.badge(product.trang_thai) + '</div></div>'
                + '</div>' + budgetNotice(product)
                + '<h3 class="section-title">Công đoạn (' + ops.length + ')</h3>'
                + (ops.length ? '<div class="table-responsive"><table class="table table-clean"><thead><tr><th>TT</th><th>Mã</th><th>Tên</th><th class="num">Đơn giá</th><th class="num">Định mức</th><th class="num">Hệ số khó</th></tr></thead><tbody>'
                    + ops.map(function (o) {
                        return '<tr><td>' + o.thu_tu_cong_doan + '</td><td>' + MM.escape(o.ma_cong_doan) + '</td><td>' + MM.escape(o.ten_cong_doan)
                            + '</td><td class="num">' + MM.money(o.don_gia_cong_doan) + '</td><td class="num">' + MM.number(o.dinh_muc_ngay)
                            + '</td><td class="num">' + MM.number(o.he_so_kho) + '</td></tr>';
                    }).join('') + '</tbody></table></div>'
                    : '<p class="text-muted">Chưa có công đoạn.</p>'),
            onSave: function ($modal, close) { close(); }
        });
    }

    function load() {
        return Promise.all([MM.api.get('products'), MM.api.get('operations')]).then(function (result) {
            products = result[0];
            operations = result[1];
            productMap = MM.map(products, 'ma_hang');
            $('#opProduct').html(MM.options(products.reduce(function (acc, p) { acc[p.ma_hang] = p.ma_hang + ' · ' + p.ten_san_pham; return acc; }, {}), $('#opProduct').val() || (products[0] ? products[0].ma_hang : '')));
            renderProducts();
            renderOperations();
        }).catch(function (error) {
            $('#productTable').html(MM.empty('Không tải được dữ liệu', error.message, 'glyphicon-warning-sign'));
        });
    }

    $('#productSearch').on('input', renderProducts);
    $('#productStatus').on('change', renderProducts);
    $('#addProduct').on('click', function () { openProductForm(null); });
    $('#productTable').on('click', '[data-view-product]', function () { viewProduct(productMap[$(this).data('view-product')]); });
    $('#productTable').on('click', '[data-edit-product]', function () { openProductForm(productMap[$(this).data('edit-product')]); });

    $('#opProduct').on('change', renderOperations);
    $('#opSearch').on('input', renderOperations);
    $('#addOperation').on('click', function () { openOperationForm(null); });
    $('#opTable').on('click', '[data-edit-op]', function () {
        var code = $(this).data('edit-op');
        openOperationForm(operations.filter(function (o) { return o.ma_cong_doan === code; })[0]);
    });

    load();
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
