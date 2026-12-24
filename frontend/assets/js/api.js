/* Một điểm truy cập Java REST API; không lưu dữ liệu nghiệp vụ trên trình duyệt. */
(function (global) {
    'use strict';
    var cfg = global.APP_CONFIG || {};

    function http(method, route, body) {
        if (!/^https:\/\/[^/]+\/api\/v1$/.test(cfg.API_BASE_URL || '')) {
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
        if (body !== undefined) { options.body = JSON.stringify(body); }
        return fetch(cfg.API_BASE_URL + route, options).then(function (response) {
            return response.text().then(function (text) {
                var data;
                try { data = text ? JSON.parse(text) : null; }
                catch (error) { throw new Error('API trả về dữ liệu không hợp lệ (HTTP ' + response.status + ').'); }
                if (!response.ok) {
                    var failure = new Error((data && data.message) || ('Yêu cầu thất bại (HTTP ' + response.status + ').'));
                    failure.status = response.status;
                    throw failure;
                }
                return data;
            });
        });
    }

    function resourcePath(resource, id) {
        return '/' + encodeURIComponent(resource) + (id === undefined ? '' : '/' + encodeURIComponent(id));
    }

    global.MM_API = {
        mode: function () { return 'API'; },
        request: http,
        get: function (resource, id) { return http('GET', resourcePath(resource, id)); },
        post: function (resource, body) { return http('POST', resourcePath(resource), body); },
        put: function (resource, id, body) { return http('PUT', resourcePath(resource, id), body); },
        remove: function (resource, id) { return http('DELETE', resourcePath(resource, id)); },
        // Backend phải lọc cả bản ghi và trường dữ liệu theo người dùng trước khi trả về.
        snapshot: function () {
            return http('GET', '/workspace?page=' + encodeURIComponent(document.body.getAttribute('data-page') || ''));
        }
    };
})(window);
