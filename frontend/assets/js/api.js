/* Một điểm truy cập Java REST API; không lưu dữ liệu nghiệp vụ trên trình duyệt. */
(function (global) {
    'use strict';
    var cfg = global.APP_CONFIG || {};
    var versions = {};
    var keys = {departments:"ma_don_vi",employees:"ma_nv",salaryHistory:"id",allowances:"ma_phu_cap",employeeAllowances:"id",products:"ma_hang",operations:"ma_cong_doan",productionSlips:"ma_phieu",shifts:"ma_ca",attendance:"id",attendanceLocks:"ma_ky_luong",requests:"ma_don",payrollPeriods:"ma_ky_luong",policy:"ma_cau_hinh",payslips:"ma_phieu_luong",accounts:"id"};
    function remember(resource, data) {
        (Array.isArray(data) ? data : [data]).forEach(function (row) {
            if (row && row._version && keys[resource]) { versions[resource + "/" + row[keys[resource]]] = row._version; }
        });
        return data;
    }

    function http(method, route, body, etag) {
        if (!/^(https:\/\/[^/]+|http:\/\/(?:127\.0\.0\.1|localhost):[0-9]+)\/api\/v1$/.test(cfg.API_BASE_URL || '')) {
            return Promise.reject(new Error('Chưa cấu hình URL API HTTPS. Vui lòng liên hệ quản trị hệ thống.'));
        }
        var options = {
            method: method,
            headers: { 'Content-Type': 'application/json' },
            credentials: 'include',
            cache: 'no-store'
        };
        // API cấp CSRF token trong phiên; token chỉ giữ trong bộ nhớ.
        if (method !== 'GET' && global.MM && global.MM.session && global.MM.session.csrf_token) {
            options.headers['X-CSRF-TOKEN'] = global.MM.session.csrf_token;
        }
        if (etag) { options.headers["If-Match"] = etag; }
        if (body !== undefined) { options.body = JSON.stringify(body); }
        var abort = new AbortController();
        options.signal = abort.signal;
        var timer = setTimeout(function () { abort.abort(); }, 90000);
        return fetch(cfg.API_BASE_URL + route, options).catch(function (error) {
            throw new Error(error.name === 'AbortError' ? 'API phản hồi quá lâu. Vui lòng thử lại.' : 'Không kết nối được API. Vui lòng kiểm tra mạng và thử lại.');
        }).then(function (response) {
            return response.text().then(function (text) {
                var data;
                try { data = text ? JSON.parse(text) : null; }
                catch (error) { throw new Error('API trả về dữ liệu không hợp lệ (HTTP ' + response.status + ').'); }
                if (!response.ok) {
                    var failure = new Error((data && data.message) || ('Yêu cầu thất bại (HTTP ' + response.status + ').'));
                    failure.status = response.status;
                    if (response.status === 401 && document.body.getAttribute("data-public") !== "1" && global.location) {
                        global.location.replace((global.MM_BASE || "") + "/login.php");
                    }
                    throw failure;
                }
                return data;
            });
        }).finally(function () { clearTimeout(timer); });
    }

    function resourcePath(resource, id) {
        return '/' + encodeURIComponent(resource) + (id === undefined ? '' : '/' + encodeURIComponent(id));
    }

    global.MM_API = {
        mode: function () { return 'API'; },
        request: http,
        get: function (resource, id) { return http('GET', resourcePath(resource, id)).then(function (data) { return remember(resource, data); }); },
        post: function (resource, body) { return http('POST', resourcePath(resource), body).then(function (data) { return remember(resource, data); }); },
        put: function (resource, id, body) { return http('PUT', resourcePath(resource, id), body, versions[resource + '/' + id]).then(function (data) { return remember(resource, data); }); },
        remove: function (resource, id) { return http('DELETE', resourcePath(resource, id), undefined, versions[resource + '/' + id]); },
        // Backend phải lọc cả bản ghi và trường dữ liệu theo người dùng trước khi trả về.
        snapshot: function () {
            return http('GET', '/workspace?page=' + encodeURIComponent(document.body.getAttribute('data-page') || '')).then(function (data) {
                Object.keys(data).forEach(function (resource) { if (Array.isArray(data[resource])) { remember(resource, data[resource]); } });
                return data;
            });
        }
    };
})(window);
