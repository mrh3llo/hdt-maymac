<?php
$PAGE = ['title' => 'Đăng nhập', 'public' => true];
require __DIR__ . '/includes/init.php';
?>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="utf-8">
    <meta http-equiv="X-UA-Compatible" content="IE=edge">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Đăng nhập · MayMac</title>
    <link rel="stylesheet" href="<?= BASE_URL ?>/assets/vendor/bootstrap/css/bootstrap.min.css">
    <link rel="stylesheet" href="<?= BASE_URL ?>/assets/css/app.css">
</head>
<body data-public="1" data-page="login">

<div class="login-page">
    <div class="login-wrap">
        <section class="login-intro">
            <div class="brand">
                <span class="brand-mark">M</span>
                <span class="brand-text">
                    <strong>MayMac</strong>
                    <small>Nhân sự &amp; Tiền lương</small>
                </span>
            </div>
            <h1>Quản lý nhân sự và tính lương cho công ty may mặc</h1>
            <p>Theo dõi nhân sự, chấm công, sản lượng và tiền lương trong một hệ thống.</p>
            <ul class="login-points">
                <li><span class="glyphicon glyphicon-ok"></span> Sáu vai trò: quản trị, nhân sự, kế toán, tổ trưởng, KCS, nhân viên</li>
                <li><span class="glyphicon glyphicon-ok"></span> Phiếu lương đồng nhất 13 khoản mục cho bốn nhóm lao động</li>
                <li><span class="glyphicon glyphicon-ok"></span> Quy trình sản lượng, KCS, chấm công thủ công và duyệt đơn</li>
            </ul>
        </section>

        <section class="login-card">
            <h2>Đăng nhập</h2>
            <p class="sub">Sử dụng tài khoản do quản trị viên cấp.</p>

            <div id="loginError"></div>

            <form id="loginForm" autocomplete="off">
                <div class="form-group">
                    <label for="username">Tên đăng nhập</label>
                    <input type="text" class="form-control" id="username" autocomplete="username" required>
                </div>
                <div class="form-group">
                    <label for="password">Mật khẩu</label>
                    <input type="password" class="form-control" id="password" autocomplete="current-password" required>
                </div>
                <button type="submit" class="btn btn-primary" id="loginButton">Đăng nhập</button>
            </form>
        </section>
    </div>
</div>

<script>window.MM_BASE = "<?= BASE_URL ?>";</script>
<script src="<?= BASE_URL ?>/assets/vendor/jquery/jquery.min.js"></script>
<script src="<?= BASE_URL ?>/assets/vendor/bootstrap/js/bootstrap.min.js"></script>
<script src="<?= BASE_URL ?>/config/config.js?v=<?= filemtime(__DIR__ . '/config/config.js') ?>"></script>
<script src="<?= BASE_URL ?>/assets/js/api.js"></script>
<script src="<?= BASE_URL ?>/assets/js/main.js"></script>
<script>
(function ($, MM) {
    $('#loginForm').on('submit', function (event) {
        event.preventDefault();
        var $button = $('#loginButton');
        var username = $('#username').val().trim();
        var password = $('#password').val();

        $('#loginError').empty();
        if (!username || !password) {
            $('#loginError').html('<div class="alert alert-danger login-error">Vui lòng nhập tên đăng nhập và mật khẩu.</div>');
            return;
        }

        $button.prop('disabled', true).text('Đang đăng nhập…');
        MM.auth.login(username, password).then(function (logged) {
            window.location.href = MM.base + '/pages/dashboard.php';
        }).catch(function (error) {
            $('#loginError').html('<div class="alert alert-danger login-error">' + MM.escape(error.message) + '</div>');
            $button.prop('disabled', false).text('Đăng nhập');
        });
    });
})(window.jQuery, window.MM);
</script>
</body>
</html>
