<?php require_once __DIR__ . '/init.php'; ?>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="utf-8">
    <meta http-equiv="X-UA-Compatible" content="IE=edge">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><?= htmlspecialchars($PAGE['title'], ENT_QUOTES, 'UTF-8') ?> · MayMac</title>
    <link rel="stylesheet" href="<?= BASE_URL ?>/assets/vendor/bootstrap/css/bootstrap.min.css">
    <link rel="stylesheet" href="<?= BASE_URL ?>/assets/css/app.css">
</head>
<body
    data-page="<?= htmlspecialchars($PAGE['active'], ENT_QUOTES, 'UTF-8') ?>"
    data-roles="<?= htmlspecialchars(implode(',', $PAGE['roles']), ENT_QUOTES, 'UTF-8') ?>"
    data-public="<?= $PAGE['public'] ? '1' : '0' ?>">

<div class="app-shell">
    <?php require __DIR__ . '/sidebar.php'; ?>
    <div class="app-body">
        <header class="topbar">
            <button type="button" class="topbar-toggle" id="sidebarToggle" aria-label="Mở/đóng menu">
                <span class="glyphicon glyphicon-menu-hamburger"></span>
            </button>
            <div class="topbar-title">
                <span class="topbar-page"><?= htmlspecialchars($PAGE['heading'], ENT_QUOTES, 'UTF-8') ?></span>
            </div>
            <div class="topbar-actions">
                <div class="dropdown user-menu">
                    <button class="btn btn-link dropdown-toggle" type="button" data-toggle="dropdown" aria-haspopup="true" aria-expanded="false">
                        <span class="avatar" id="userAvatar">?</span>
                        <span class="user-meta hidden-xs">
                            <strong id="userName">Khách</strong>
                            <small id="userRole">Chưa đăng nhập</small>
                        </span>
                        <span class="caret"></span>
                    </button>
                    <ul class="dropdown-menu dropdown-menu-right">
                        <li><a href="<?= BASE_URL ?>/pages/profile.php"><span class="glyphicon glyphicon-user"></span> Hồ sơ cá nhân</a></li>
                        <li class="divider"></li>
                        <li><a href="#" id="logoutLink"><span class="glyphicon glyphicon-log-out"></span> Đăng xuất</a></li>
                    </ul>
                </div>
            </div>
        </header>

        <main class="main-content" id="mainContent">
            <div class="page-head">
                <div>
                    <h1><?= htmlspecialchars($PAGE['heading'], ENT_QUOTES, 'UTF-8') ?></h1>
                    <?php if ($PAGE['caption'] !== ''): ?>
                        <p class="page-caption"><?= htmlspecialchars($PAGE['caption'], ENT_QUOTES, 'UTF-8') ?></p>
                    <?php endif; ?>
                </div>
            </div>
            <div id="flashArea"></div>
