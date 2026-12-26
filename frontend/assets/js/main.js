/* Tiện ích giao diện; xác thực và quyền truy cập do Java API kiểm tra. */
(function (global, $) {
    'use strict';

    var CFG = global.APP_CONFIG || {};
    var MM = global.MM = {};
    // Loại bỏ phiên và dữ liệu cục bộ của bản cũ khi nâng cấp.
    try {
        localStorage.removeItem('maymac.session.v1');
        localStorage.removeItem('maymac.mock.state.v1');
    } catch (error) { /* Trình duyệt có thể chặn storage. */ }

    MM.cfg = CFG;
    MM.base = global.MM_BASE || '';
    MM.api = global.MM_API;

    /* ---------- Định dạng ---------- */

    MM.escape = function (value) {
        return String(value === null || value === undefined ? '' : value)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    };

    MM.number = function (value) {
        var n = Number(value);
        return isNaN(n) ? '—' : n.toLocaleString('vi-VN');
    };

    MM.money = function (value) {
        if (value === null || value === undefined || value === '') { return '—'; }
        var n = Number(value);
        return isNaN(n) ? '—' : n.toLocaleString('vi-VN') + ' đ';
    };

    MM.date = function (value) {
        if (!value) { return '—'; }
        var m = /^(\d{4})-(\d{2})-(\d{2})/.exec(String(value));
        return m ? m[3] + '/' + m[2] + '/' + m[1] : String(value);
    };

    MM.dateTime = function (value) {
        if (!value) { return '—'; }
        var m = /^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})/.exec(String(value));
        return m ? m[3] + '/' + m[2] + '/' + m[1] + ' ' + m[4] + ':' + m[5] : MM.date(value);
    };

    MM.todayISO = function () {
        var d = new Date();
        return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
    };

    MM.label = function (code) {
        return (CFG.STATUS && CFG.STATUS[code]) || code || '—';
    };

    MM.roleLabel = function (code) { return (CFG.ROLES && CFG.ROLES[code]) || code || '—'; };
    MM.groupLabel = function (code) { return (CFG.LOAI_NHAN_VIEN && CFG.LOAI_NHAN_VIEN[code]) || code || '—'; };
    MM.deptTypeLabel = function (code) { return (CFG.LOAI_DON_VI && CFG.LOAI_DON_VI[code]) || code || '—'; };
    MM.requestTypeLabel = function (code) { return (CFG.LOAI_DON && CFG.LOAI_DON[code]) || code || '—'; };

    var TONES = {
        success: ['DA_XAC_NHAN', 'DA_DUYET', 'DA_CHOT', 'DANG_LAM', 'HOAT_DONG', 'DANG_HUONG', 'HOAN_THANH', 'DU_CONG', 'DANG_SAN_XUAT'],
        info: ['CHO_KCS', 'CHO_DUYET', 'DANG_MO', 'BAN_NHAP', 'MOI_NHAP', 'CHUAN_BI'],
        warning: ['TRA_LAI_SUA', 'CHO_CHOT', 'TAM_NGUNG', 'TAM_DUNG', 'DI_MUON', 'NGHI_CO_PHEP', 'THAI_SAN_VE_SOM', 'NGHI_THAI_SAN'],
        danger: ['TU_CHOI', 'NGHI_KHONG_PHEP', 'DA_NGHI_VIEC', 'NGUNG_AP_DUNG', 'HET_HIEU_LUC'],
        muted: ['DA_HUY', 'DA_KHOA']
    };

    MM.badge = function (status, text) {
        var tone = 'muted';
        Object.keys(TONES).forEach(function (key) {
            if (TONES[key].indexOf(status) >= 0) { tone = key; }
        });
        return '<span class="badge-soft badge-' + tone + '">' + MM.escape(text || MM.label(status)) + '</span>';
    };

    /* ---------- Thành phần ---------- */

    MM.empty = function (title, hint, icon) {
        return '<div class="empty-state">'
            + '<span class="glyphicon ' + (icon || 'glyphicon-inbox') + '" aria-hidden="true"></span>'
            + '<h4>' + MM.escape(title || 'Chưa có dữ liệu') + '</h4>'
            + '<p>' + MM.escape(hint || 'Thử thay đổi bộ lọc hoặc thêm bản ghi mới.') + '</p>'
            + '</div>';
    };

    MM.skeleton = function () {
        return '<div class="skeleton"><span></span><span></span><span></span></div>';
    };

    MM.renderTable = function (target, opts) {
        var $el = $(target);
        var cols = opts.columns || [];
        var rows = opts.rows || [];
        if (!rows.length) {
            $el.html(MM.empty(opts.emptyTitle, opts.emptyHint, opts.emptyIcon));
            return;
        }
        var head = cols.map(function (c) {
            return '<th class="' + (c.cls || '') + '">' + MM.escape(c.label) + '</th>';
        }).join('');
        var body = rows.map(function (row, index) {
            return '<tr>' + cols.map(function (c) {
                var content = c.render ? c.render(row, index) : MM.escape(row[c.key] === null || row[c.key] === undefined ? '—' : row[c.key]);
                return '<td class="' + (c.cls || '') + '">' + content + '</td>';
            }).join('') + '</tr>';
        }).join('');
        $el.html('<div class="table-responsive"><table class="table table-clean"><thead><tr>' + head + '</tr></thead><tbody>' + body + '</tbody></table></div>'
            + (opts.footer ? '<div class="table-foot">' + opts.footer + '</div>' : ''));
    };

    MM.options = function (map, selected, includeEmpty, emptyLabel) {
        var html = includeEmpty ? '<option value="">' + MM.escape(emptyLabel || 'Tất cả') + '</option>' : '';
        Object.keys(map).forEach(function (key) {
            html += '<option value="' + MM.escape(key) + '"' + (String(key) === String(selected) ? ' selected' : '') + '>'
                + MM.escape(map[key]) + '</option>';
        });
        return html;
    };

    MM.map = function (rows, key) {
        var out = {};
        (rows || []).forEach(function (row) { out[String(row[key])] = row; });
        return out;
    };

    MM.sum = function (rows, getter) {
        return (rows || []).reduce(function (acc, row) { return acc + Number(getter(row) || 0); }, 0);
    };

    MM.flash = function (message, type) {
        var tone = type || 'success';
        var $alert = $('<div class="alert alert-' + tone + ' alert-dismissible" role="alert">'
            + '<button type="button" class="close" data-dismiss="alert" aria-label="Đóng"><span aria-hidden="true">&times;</span></button>'
            + MM.escape(message) + '</div>');
        $('#flashArea').append($alert);
        if (tone === 'success' || tone === 'info') {
            setTimeout(function () { $alert.fadeOut(300, function () { $alert.remove(); }); }, 4500);
        }
        window.scrollTo({ top: 0, behavior: 'smooth' });
    };

    MM.modalError = function ($modal, message) {
        $modal.find('#mmModalSave').prop('disabled', false);
        $modal.find('.mm-modal-error').remove();
        $modal.find('.modal-body').prepend('<div class="alert alert-danger mm-modal-error">' + MM.escape(message) + '</div>');
    };

    MM.openModal = function (opts) {
        var id = 'mmDynamicModal';
        $('#' + id).remove();
        var html = '<div class="modal fade" id="' + id + '" tabindex="-1" role="dialog">'
            + '<div class="modal-dialog ' + (opts.size || '') + '" role="document"><div class="modal-content">'
            + '<div class="modal-header">'
            + '<button type="button" class="close" data-dismiss="modal" aria-label="Đóng"><span aria-hidden="true">&times;</span></button>'
            + '<h4 class="modal-title">' + MM.escape(opts.title || '') + '</h4>'
            + '</div>'
            + '<div class="modal-body">' + (opts.body || '') + '</div>'
            + '<div class="modal-footer">'
            + '<button type="button" class="btn btn-default" data-dismiss="modal">Hủy</button>'
            + '<button type="button" class="btn btn-primary" id="mmModalSave">' + MM.escape(opts.saveLabel || 'Lưu') + '</button>'
            + '</div></div></div></div>';
        $('body').append(html);
        var $modal = $('#' + id);
        $modal.modal({ backdrop: 'static', show: true });
        $modal.on('shown.bs.modal', function () {
            $modal.find('.modal-body input, .modal-body select, .modal-body textarea').filter(':visible').first().focus();
        });
        $modal.on('hidden.bs.modal', function () { $modal.remove(); });
        if (opts.onOpen) { opts.onOpen($modal); }
        $modal.find('#mmModalSave').on('click', function () {
            if (opts.onSave) { $(this).prop('disabled', true); opts.onSave($modal, function () { $modal.modal('hide'); }); }
        });
        return $modal;
    };

    MM.modalForm = function (fields) {
        return '<div class="form-horizontal">' + fields.map(function (f) {
            return '<div class="form-group"><label class="col-sm-4 control-label">' + MM.escape(f.label) + '</label>'
                + '<div class="col-sm-8">' + f.input + (f.hint ? '<p class="help-block">' + MM.escape(f.hint) + '</p>' : '') + '</div></div>';
        }).join('') + '</div>';
    };

    MM.print = function () { window.print(); };

    // Mở cửa sổ in riêng để không lẫn giao diện quản trị.
    MM.printHtml = function (html, title) {
        var win = window.open('', '_blank', 'width=920,height=760');
        if (!win) { MM.flash('Trình duyệt đã chặn cửa sổ in. Hãy cho phép popup rồi thử lại.', 'warning'); return; }
        win.document.open();
        win.document.write('<!DOCTYPE html><html lang="vi"><head><meta charset="utf-8"><title>'
            + MM.escape(title || 'In phiếu lương') + '</title>'
            + '<link rel="stylesheet" href="' + MM.base + '/assets/vendor/bootstrap/css/bootstrap.min.css">'
            + '<link rel="stylesheet" href="' + MM.base + '/assets/css/app.css">'
            + '</head><body style="background:#fff;padding:18px">' + html + '</body></html>');
        win.document.close();
        win.focus();
        setTimeout(function () { win.print(); }, 350);
    };

    /* ---------- Mẫu phiếu lương 13 dòng (chỉ hiển thị) ---------- */

    MM.payslipHtml = function (payslip, opts) {
        opts = opts || {};
        var employee = opts.employee || {};
        var items = payslip.items || {};
        var codes = (CFG.PAYROLL_ITEMS || []).map(function (i) { return i.code; });
        var rows = '';
        var currentGroup = null;
        (CFG.PAYROLL_ITEMS || []).forEach(function (item) {
            if (item.group !== currentGroup) {
                currentGroup = item.group;
                rows += '<tr class="group-row"><td colspan="3">' + (item.group === 'THU_NHAP' ? 'Các khoản thu nhập' : 'Các khoản khấu trừ') + '</td></tr>';
            }
            var value = Number(items[item.code] || 0);
            rows += '<tr class="' + (value === 0 ? 'is-zero' : '') + '">'
                + '<td>' + MM.escape(item.code) + '</td>'
                + '<td>' + MM.escape(item.label) + '</td>'
                + '<td class="num">' + MM.money(value) + '</td>'
                + '</tr>';
        });

        return '<div class="payslip-sheet">'
            + '<div class="payslip-head">'
            + '<div><div class="company">Công ty MayMac</div><h2>Phiếu lương</h2></div>'
            + '<div class="period"><strong>Kỳ ' + MM.escape(opts.periodLabel || payslip.ma_ky_luong) + '</strong><br>'
            + 'Mã phiếu: ' + MM.escape(payslip.ma_phieu_luong) + '<br>'
            + 'Trạng thái: ' + MM.badge(payslip.trang_thai) + '</div>'
            + '</div>'
            + '<div class="payslip-meta">'
            + '<div class="detail-item"><div class="dt">Nhân viên</div><div class="dd"><strong>' + MM.escape(employee.ho_ten || payslip.ma_nv) + '</strong></div></div>'
            + '<div class="detail-item"><div class="dt">Mã nhân viên</div><div class="dd">' + MM.escape(payslip.ma_nv) + '</div></div>'
            + '<div class="detail-item"><div class="dt">Nhóm lương</div><div class="dd">' + MM.escape(MM.groupLabel(payslip.loai_nv_tai_thoi_diem || employee.loai_nhan_vien)) + '</div></div>'
            + '<div class="detail-item"><div class="dt">Ngày tạo</div><div class="dd">' + MM.dateTime(payslip.ngay_tao) + '</div></div>'
            + '</div>'
            + '<table class="payslip-table"><thead><tr><th style="width:70px">Mã</th><th>Khoản mục</th><th style="width:150px" class="num">Số tiền</th></tr></thead><tbody>'
            + rows
            + '</tbody></table>'
            + '<div class="payslip-totals">'
            + '<div class="payslip-total"><div class="t">Tổng thu nhập (T1–T5)</div><div class="v">' + MM.money(payslip.tong_thu_nhap) + '</div></div>'
            + '<div class="payslip-total"><div class="t">Phụ cấp &amp; thưởng (T6–T9)</div><div class="v">' + MM.money(payslip.tong_phu_cap_thuong) + '</div></div>'
            + '<div class="payslip-total"><div class="t">Tổng khấu trừ (K1–K4)</div><div class="v">' + MM.money(payslip.tong_khau_tru) + '</div></div>'
            + '<div class="payslip-total is-net"><div class="t">Lương thực lãnh</div><div class="v">' + MM.money(payslip.luong_thuc_lanh) + '</div></div>'
            + '</div>'
            + '<div class="payslip-sign">'
            + '<div><strong>Người lập phiếu</strong>Kế toán tiền lương</div>'
            + '<div><strong>Người lao động</strong>' + MM.escape(employee.ho_ten || '') + '</div>'
            + '<div><strong>Giám đốc / Đại diện</strong></div>'
            + '</div>'
            + '<div class="payslip-footnote">Phiếu lương gồm ' + codes.length + ' khoản mục, kể cả khoản bằng 0.</div>'
            + '</div>';
    };

    /* ---------- Phiên đăng nhập do API xác thực ---------- */
    MM.auth = {
        current: function () { return MM.session || null; },
        login: function (username, password) {
            return MM.api.request('GET', '/auth/csrf').then(function (token) {
                MM.session = { csrf_token: token.csrf_token };
                return MM.api.request('POST', '/auth/login', { username: username, password: password });
            }).then(function (session) { MM.session = session; return session; });
        },
        logout: function () {
            return MM.api.request('POST', '/auth/logout').then(function () {
                MM.session = null;
                window.location.href = MM.base + '/login.php';
            }).catch(function (error) { MM.flash(error.message, 'danger'); });
        }
    };

    /* ---------- Khởi động ---------- */

    function applySession(session) {
        if (!session) { return; }
        $('#userName').text(session.ho_ten);
        $('#userRole').text(MM.roleLabel(session.vai_tro));
        $('#userAvatar').text(String(session.ho_ten || '?').trim().charAt(0).toUpperCase());
        if (!session.ma_nv) {
            $('.user-menu a[href$="profile.php"]').closest('li').remove();
        }
    }

    function filterMenu(role) {
        $('[data-menu-group] [data-roles]').each(function () {
            var roles = String($(this).data('roles') || '').split(',').filter(Boolean);
            var allowed = !roles.length || roles.indexOf(role) >= 0;
            $(this).toggle(allowed);
        });
        $('[data-menu-group]').each(function () {
            $(this).toggle($(this).find('li:visible').length > 0);
        });
    }

    function showForbidden(session) {
        $('#mainContent').html('<div class="card-panel forbidden-panel">'
            + '<span class="glyphicon glyphicon-ban-circle" aria-hidden="true"></span>'
            + '<h2>Không có quyền truy cập</h2>'
            + '<p>Vai trò <strong>' + MM.escape(MM.roleLabel(session.vai_tro)) + '</strong> không được mở trang này.</p>'
            + '<a class="btn btn-primary" href="' + MM.base + '/pages/dashboard.php">Về bảng điều khiển</a>'
            + '</div>');
    }

    function startPage(session) {
        var body = document.body;
        var isPublic = body.getAttribute('data-public') === '1';
        MM.session = session;

        if (!isPublic) {
            if (!session) {
                window.location.replace(MM.base + '/login.php');
                return;
            }
            var roles = String(body.getAttribute('data-roles') || '').split(',').filter(Boolean);
            if (roles.length && roles.indexOf(session.vai_tro) < 0) {
                applySession(session);
                filterMenu(session.vai_tro);
                showForbidden(session);
                return;
            }
        }

        applySession(session);
        if (session) { filterMenu(session.vai_tro); }

        $('#logoutLink').on('click', function (event) {
            event.preventDefault();
            MM.auth.logout();
        });


        $('#sidebarToggle').on('click', function () {
            $('body').toggleClass('sidebar-open');
        });
        $('#sidebarOverlay').on('click', function () {
            $('body').removeClass('sidebar-open');
        });

        if (typeof window.MM_PAGE === 'function') {
            try {
                window.MM_PAGE(MM);
            } catch (error) {
                console.error(error);
                MM.flash('Trang gặp lỗi khi khởi tạo: ' + error.message, 'danger');
            }
        }
    }

    $(function () {
        if (document.body.getAttribute('data-public') === '1') { return; }
        MM.api.request('GET', '/auth/session').then(function (session) {
            if (!session || !session.username || !CFG.ROLES[session.vai_tro]) {
                throw new Error('Phiên đăng nhập không hợp lệ.');
            }
            startPage(session);
        }).catch(function (error) {
            if (error.status === 401) {
                window.location.replace(MM.base + '/login.php');
                return;
            }
            $('#mainContent').html(MM.empty('Không thể xác thực phiên', error.message, 'glyphicon-warning-sign'));
        });
    });
})(window, window.jQuery);
