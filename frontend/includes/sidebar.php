<?php
/** Menu điều hướng dùng chung. Menu theo vai trò; API kiểm tra quyền trên server. */
$menu = [
    'Tổng quan' => [
        ['dashboard', 'dashboard.php', 'glyphicon-dashboard', '', 'Bảng điều khiển'],
    ],
    'Nhân sự' => [
        ['accounts', 'accounts.php', 'glyphicon-lock', 'ADMIN', 'Tài khoản'],
        ['departments', 'departments.php', 'glyphicon-th-large', 'ADMIN,HR', 'Phòng ban & chuyền'],
        ['employees', 'employees.php', 'glyphicon-user', 'ADMIN,HR', 'Hồ sơ nhân sự'],
        ['allowances', 'allowances.php', 'glyphicon-piggy-bank', 'ADMIN,HR', 'Phụ cấp & trợ cấp'],
    ],
    'Sản xuất' => [
        ['products', 'products.php', 'glyphicon-tags', 'ADMIN,KE_TOAN', 'Mã hàng & công đoạn'],
        ['production', 'production.php', 'glyphicon-list-alt', 'ADMIN,TO_TRUONG', 'Phiếu sản lượng'],
        ['kcs', 'kcs.php', 'glyphicon-check', 'ADMIN,KCS', 'Kiểm định KCS'],
    ],
    'Thời gian' => [
        ['attendance', 'attendance.php', 'glyphicon-time', 'ADMIN,HR,TO_TRUONG', 'Chấm công'],
        ['requests', 'requests.php', 'glyphicon-envelope', '', 'Đơn từ & phê duyệt'],
    ],
    'Tiền lương' => [
        ['payroll-periods', 'payroll-periods.php', 'glyphicon-calendar', 'ADMIN,KE_TOAN', 'Kỳ lương & chính sách'],
        ['payroll', 'payroll.php', 'glyphicon-usd', 'ADMIN,KE_TOAN', 'Bảng lương'],
        ['payslips', 'payslips.php', 'glyphicon-duplicate', '', 'Phiếu lương'],
    ],
    'Khác' => [
        ['reports', 'reports.php', 'glyphicon-stats', 'ADMIN,HR,KE_TOAN,TO_TRUONG', 'Báo cáo & thống kê'],
        ['profile', 'profile.php', 'glyphicon-user', 'HR,KE_TOAN,TO_TRUONG,KCS,NHAN_VIEN', 'Hồ sơ cá nhân'],
    ],
];
?>
<aside class="sidebar" id="sidebar">
    <a class="brand" href="<?= BASE_URL ?>/pages/dashboard.php">
        <span class="brand-mark">M</span>
        <span class="brand-text">
            <strong>MayMac</strong>
            <small>Nhân sự &amp; Tiền lương</small>
        </span>
    </a>
    <nav class="sidebar-nav" aria-label="Menu chính">
        <?php foreach ($menu as $group => $items): ?>
            <div class="nav-group" data-menu-group>
                <span class="nav-group-title"><?= htmlspecialchars($group, ENT_QUOTES, 'UTF-8') ?></span>
                <ul class="nav nav-pills nav-stacked">
                    <?php foreach ($items as $item): ?>
                        <?php [$key, $file, $icon, $roles, $label] = $item; ?>
                        <li class="<?= $PAGE['active'] === $key ? 'active' : '' ?>" data-roles="<?= $roles ?>">
                            <a href="<?= BASE_URL ?>/pages/<?= $file ?>">
                                <span class="glyphicon <?= $icon ?>" aria-hidden="true"></span>
                                <span><?= htmlspecialchars($label, ENT_QUOTES, 'UTF-8') ?></span>
                            </a>
                        </li>
                    <?php endforeach; ?>
                </ul>
            </div>
        <?php endforeach; ?>
    </nav>
    <div class="sidebar-foot">
        <span>Đồ án OOP · 2026</span>
    </div>
</aside>
<div class="sidebar-overlay" id="sidebarOverlay"></div>
