<?php
$PAGE = [
    'title' => 'Hồ sơ cá nhân',
    'heading' => 'Hồ sơ cá nhân',
    'caption' => 'Thông tin của bạn, chuyên cần, sản lượng, đơn từ và phiếu lương đã chốt.',
    'active' => 'profile',
    'roles' => ['HR', 'KE_TOAN', 'TO_TRUONG', 'KCS', 'NHAN_VIEN'],
];
require __DIR__ . '/../includes/header.php';
?>

<div id="profileBody"><div class="skeleton"><span></span><span></span><span></span></div></div>

<script>
window.MM_PAGE = function (MM) {
    var session = MM.session;
    var period = null;
    var employee = null;
    var dept = null;

    function detail(label, value) {
        return '<div class="detail-item"><div class="dt">' + MM.escape(label) + '</div><div class="dd">' + value + '</div></div>';
    }

    function groupExtra(e) {
        var c = e.chi_tiet || {};
        if (e.loai_nhan_vien === 'MAY_KHOAN') {
            return detail('Bậc tay nghề', MM.number(c.bac_tay_nghe)) + detail('Chuyên môn chính', MM.escape(c.chuyen_mon_chinh));
        }
        if (e.loai_nhan_vien === 'HO_TRO_KCS') {
            return detail('Vai trò hỗ trợ', MM.escape(c.vai_tro_ho_tro)) + detail('Đơn giá ngày công', MM.money(c.don_gia_ngay_cong));
        }
        if (e.loai_nhan_vien === 'TO_TRUONG') {
            return detail('Lương cơ bản', MM.money(c.luong_co_ban)) + detail('Tỷ lệ hoa hồng chuyền', (Number(c.ty_le_hoa_hong_chuyen) * 100).toFixed(2) + ' %');
        }
        return detail('Lương cơ bản', MM.money(c.luong_co_ban)) + detail('Hệ số lương', MM.number(c.he_so_luong)) + detail('Chức danh', MM.escape(c.chuc_danh));
    }

    function viewPayslip(slip) {
        var html = MM.payslipHtml(slip, { employee: employee, periodLabel: period ? period.thang + '/' + period.nam : slip.ma_ky_luong });
        MM.openModal({
            title: 'Phiếu lương ' + slip.ma_ky_luong,
            size: 'modal-lg',
            saveLabel: 'Đóng',
            body: '<div class="no-print" style="text-align:right;margin-bottom:10px"><button type="button" class="btn btn-primary btn-sm" id="printPayslip"><span class="glyphicon glyphicon-print"></span> In phiếu</button></div>' + html,
            onOpen: function ($modal) {
                $modal.find('#printPayslip').on('click', function () { MM.printHtml(html, 'Phiếu lương ' + slip.ma_ky_luong); });
            },
            onSave: function ($modal, close) { close(); }
        });
    }

    function render(data) {
        employee = data.employees.filter(function (e) { return e.ma_nv === session.ma_nv; })[0];
        if (!employee) {
            $('#profileBody').html(MM.empty('Tài khoản chưa gắn hồ sơ nhân viên', 'Vai trò hiện tại không có hồ sơ nhân sự trong hệ thống.', 'glyphicon-user'));
            return;
        }
        dept = data.departments.filter(function (d) { return d.ma_don_vi === employee.ma_don_vi; })[0];
        period = data.payrollPeriods.filter(function (p) { return p.trang_thai === 'DANG_MO'; })[0] || data.payrollPeriods[data.payrollPeriods.length - 1];

        var myAtt = data.attendance.filter(function (a) {
            return a.ma_nv === employee.ma_nv && period && a.ngay_cham_cong >= period.ngay_bat_dau && a.ngay_cham_cong <= period.ngay_ket_thuc;
        }).sort(function (a, b) { return a.ngay_cham_cong < b.ngay_cham_cong ? 1 : -1; });
        var mySlips = data.productionSlips.filter(function (s) { return s.ma_nv === employee.ma_nv; })
            .sort(function (a, b) { return a.ngay_lam_viec < b.ngay_lam_viec ? 1 : -1; });
        var myRequests = data.requests.filter(function (r) { return r.ma_nv === employee.ma_nv; })
            .sort(function (a, b) { return b.ngay_tao < a.ngay_tao ? -1 : 1; });
        var myPayslips = data.payslips.filter(function (s) { return s.ma_nv === employee.ma_nv && s.trang_thai === 'DA_CHOT'; })
            .sort(function (a, b) { return a.ma_ky_luong < b.ma_ky_luong ? 1 : -1; });
        var myAllowances = data.employeeAllowances.filter(function (a) { return a.ma_nv === employee.ma_nv && a.trang_thai === 'DANG_HUONG'; });
        var allowanceMap = MM.map(data.allowances, 'ma_phu_cap');

        var cong = MM.sum(myAtt, function (a) { return a.so_cong_ghi_nhan; });
        var ot = MM.sum(myAtt, function (a) { return a.so_gio_ot; });
        var output = MM.sum(mySlips.filter(function (s) { return s.trang_thai === 'DA_XAC_NHAN'; }), function (s) { return s.so_luong_dat; });
        var newestSlip = myPayslips[0];

        var stats = [
            ['glyphicon-user', 'Hồ sơ', MM.escape(employee.ma_nv), MM.groupLabel(employee.loai_nhan_vien)],
            ['glyphicon-calendar', 'Công kỳ ' + (period ? period.thang + '/' + period.nam : ''), MM.number(cong), MM.number(ot) + ' giờ OT'],
            ['glyphicon-list-alt', 'Sản lượng KCS đạt', MM.number(output) + ' SP', 'Chỉ phiếu đã xác nhận'],
            ['glyphicon-duplicate', 'Phiếu lương mới nhất', newestSlip ? MM.money(newestSlip.luong_thuc_lanh) : '—', newestSlip ? 'Kỳ ' + newestSlip.ma_ky_luong : 'Chưa có phiếu đã chốt']
        ];

        var tabs = '<ul class="nav nav-tabs" role="tablist">'
            + '<li role="presentation" class="active"><a href="#pOverview" role="tab" data-toggle="tab">Tổng quan</a></li>'
            + '<li role="presentation"><a href="#pAtt" role="tab" data-toggle="tab">Chấm công (' + myAtt.length + ')</a></li>'
            + '<li role="presentation"><a href="#pProd" role="tab" data-toggle="tab">Sản lượng (' + mySlips.length + ')</a></li>'
            + '<li role="presentation"><a href="#pReq" role="tab" data-toggle="tab">Đơn từ (' + myRequests.length + ')</a></li>'
            + '<li role="presentation"><a href="#pPay" role="tab" data-toggle="tab">Phiếu lương (' + myPayslips.length + ')</a></li>'
            + '</ul>';

        var overview = '<div role="tabpanel" class="tab-pane active" id="pOverview">'
            + '<div class="card-panel"><div class="card-head"><div><h2>' + MM.escape(employee.ho_ten) + '</h2>'
            + '<div class="sub">' + MM.escape(dept ? dept.ten_don_vi : employee.ma_don_vi) + ' · ' + MM.escape(MM.groupLabel(employee.loai_nhan_vien)) + '</div></div>'
            + MM.badge(employee.trang_thai) + '</div>'
            + '<div class="detail-grid">'
            + detail('Mã nhân viên', MM.escape(employee.ma_nv))
            + detail('Ngày sinh', MM.date(employee.ngay_sinh))
            + detail('Giới tính', employee.gioi_tinh === 'NAM' ? 'Nam' : 'Nữ')
            + detail('Điện thoại', MM.escape(employee.so_dien_thoai))
            + detail('Ngày vào làm', MM.date(employee.ngay_vao_lam))
            + detail('Chế độ thai sản', employee.che_do_thai_san ? 'Có' : 'Không')
            + groupExtra(employee)
            + '</div></div>'
            + '<div class="card-panel"><div class="card-head"><div><h2>Phụ cấp đang hưởng</h2><div class="sub">Theo phân bổ trong hệ thống.</div></div></div>'
            + (myAllowances.length
                ? '<div class="table-responsive"><table class="table table-clean"><thead><tr><th>Phụ cấp</th><th class="num">Mức hưởng</th><th>Hiệu lực</th></tr></thead><tbody>'
                    + myAllowances.map(function (a) {
                        var type = allowanceMap[a.ma_phu_cap];
                        return '<tr><td>' + MM.escape(type ? type.ten_phu_cap : a.ma_phu_cap) + '</td><td class="num">' + MM.money(a.muc_huong_ap_dung) + '</td><td>' + MM.date(a.ngay_hieu_luc) + '</td></tr>';
                    }).join('') + '</tbody></table></div>'
                : '<p class="text-muted">Chưa có phụ cấp đang hưởng.</p>')
            + '</div></div>';

        var attHtml = '<div role="tabpanel" class="tab-pane" id="pAtt"><div class="card-panel"><div id="pAttTable"></div></div></div>';
        var prodHtml = '<div role="tabpanel" class="tab-pane" id="pProd"><div class="card-panel"><div id="pProdTable"></div></div></div>';
        var reqHtml = '<div role="tabpanel" class="tab-pane" id="pReq"><div class="card-panel"><div id="pReqTable"></div></div></div>';
        var payHtml = '<div role="tabpanel" class="tab-pane" id="pPay"><div class="card-panel"><div id="pPayTable"></div></div></div>';

        $('#profileBody').html(
            '<div class="stat-grid">' + stats.map(function (c) {
                return '<div class="stat-card"><div class="stat-icon"><span class="glyphicon ' + c[0] + '"></span></div><div>'
                    + '<div class="stat-label">' + MM.escape(c[1]) + '</div><div class="stat-value">' + c[2] + '</div>'
                    + '<div class="stat-hint">' + MM.escape(c[3]) + '</div></div></div>';
            }).join('') + '</div>'
            + tabs
            + '<div class="tab-content">' + overview + attHtml + prodHtml + reqHtml + payHtml + '</div>'
        );

        MM.renderTable('#pAttTable', {
            rows: myAtt,
            emptyTitle: 'Chưa có bản ghi công',
            emptyHint: 'Kỳ này chưa có dữ liệu chấm công của bạn.',
            columns: [
                { label: 'Ngày', render: function (a) { return MM.date(a.ngay_cham_cong); } },
                { label: 'Ca', key: 'ma_ca' },
                { label: 'Công', cls: 'num', render: function (a) { return MM.number(a.so_cong_ghi_nhan); } },
                { label: 'OT', cls: 'num', render: function (a) { return a.so_gio_ot ? MM.number(a.so_gio_ot) + ' giờ' : '—'; } },
                { label: 'Trạng thái', render: function (a) { return MM.badge(a.trang_thai_cong); } },
                { label: 'Ghi chú', render: function (a) { return MM.escape(a.ghi_chu || '—'); } }
            ],
            footer: 'Tổng ' + MM.number(cong) + ' công, ' + MM.number(ot) + ' giờ OT.'
        });

        var opMap = MM.map(data.operations, 'ma_cong_doan');
        MM.renderTable('#pProdTable', {
            rows: mySlips,
            emptyTitle: 'Chưa có phiếu sản lượng',
            emptyHint: 'Sản lượng do tổ trưởng ghi nhận.',
            columns: [
                { label: 'Phiếu', render: function (s) { return '#' + s.ma_phieu; } },
                { label: 'Ngày', render: function (s) { return MM.date(s.ngay_lam_viec); } },
                { label: 'Công đoạn', render: function (s) { return MM.escape(opMap[s.ma_cong_doan] ? opMap[s.ma_cong_doan].ten_cong_doan : s.ma_cong_doan); } },
                { label: 'Nhập', cls: 'num', render: function (s) { return MM.number(s.so_luong_nhap); } },
                { label: 'Đạt', cls: 'num', render: function (s) { return s.trang_thai === 'DA_XAC_NHAN' ? MM.number(s.so_luong_dat) : '—'; } },
                { label: 'Trạng thái', render: function (s) { return MM.badge(s.trang_thai); } }
            ],
            footer: 'Sản lượng đạt: <strong>' + MM.number(output) + '</strong> sản phẩm.'
        });

        MM.renderTable('#pReqTable', {
            rows: myRequests,
            emptyTitle: 'Bạn chưa gửi đơn nào',
            emptyHint: 'Vào mục Đơn từ để gửi đơn nghỉ phép, OT hoặc giải trình.',
            columns: [
                { label: 'Loại', render: function (r) { return MM.escape(MM.requestTypeLabel(r.loai_don)); } },
                { label: 'Từ', render: function (r) { return MM.dateTime(r.tu_thoi_gian); } },
                { label: 'Đến', render: function (r) { return MM.dateTime(r.den_thoi_gian); } },
                { label: 'Lý do', render: function (r) { return MM.escape(r.ly_do); } },
                { label: 'Trạng thái', render: function (r) { return MM.badge(r.trang_thai); } }
            ],
            footer: 'Tổng ' + myRequests.length + ' đơn.'
        });

        MM.renderTable('#pPayTable', {
            rows: myPayslips,
            emptyTitle: 'Chưa có phiếu lương đã chốt',
            emptyHint: 'Phiếu sẽ hiển thị sau khi kế toán chốt kỳ.',
            columns: [
                { label: 'Mã phiếu', render: function (s) { return '<strong>' + MM.escape(s.ma_phieu_luong) + '</strong>'; } },
                { label: 'Kỳ', key: 'ma_ky_luong' },
                { label: 'Thu nhập', cls: 'num', render: function (s) { return MM.money(Number(s.tong_thu_nhap) + Number(s.tong_phu_cap_thuong)); } },
                { label: 'Khấu trừ', cls: 'num', render: function (s) { return MM.money(s.tong_khau_tru); } },
                { label: 'Thực lãnh', cls: 'num', render: function (s) { return '<strong>' + MM.money(s.luong_thuc_lanh) + '</strong>'; } },
                { label: 'Thao tác', cls: 'actions', render: function (s) {
                    return '<button class="btn btn-default btn-xs" data-my-slip="' + MM.escape(s.ma_phieu_luong) + '">Xem &amp; in</button>';
                } }
            ],
            footer: 'Chỉ hiển thị phiếu đã chốt của chính bạn.'
        });

        $('#pPayTable').on('click', '[data-my-slip]', function () {
            var id = $(this).data('my-slip');
            viewPayslip(myPayslips.filter(function (s) { return s.ma_phieu_luong === id; })[0]);
        });
    }

    MM.api.snapshot().then(render).catch(function (error) {
        $('#profileBody').html(MM.empty('Không tải được hồ sơ', error.message, 'glyphicon-warning-sign'));
    });
};
</script>
<?php require __DIR__ . '/../includes/footer.php'; ?>
