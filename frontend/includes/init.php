<?php
/**
 * Cấu hình render dùng chung cho mọi trang.
 * Chỉ tính đường dẫn tĩnh và thông tin hiển thị; không xử lý nghiệp vụ hay xác thực.
 */
$scriptDir = str_replace('\\', '/', dirname($_SERVER['SCRIPT_NAME'] ?? '/'));
$baseUrl = preg_replace('#/pages/?$#', '', $scriptDir);
if ($baseUrl === '/' || $baseUrl === '.') {
    $baseUrl = '';
}
define('BASE_URL', rtrim($baseUrl, '/'));

$PAGE = is_array($PAGE ?? null) ? $PAGE : [];
$PAGE += [
    'title' => 'MayMac',
    'heading' => 'MayMac',
    'caption' => '',
    'active' => '',
    'roles' => [],
    'public' => false,
];
?>
