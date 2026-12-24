<?php
$_SERVER['SCRIPT_NAME'] = '/maymac/pages/dashboard.php';
require __DIR__ . '/../frontend/includes/init.php';
if (BASE_URL !== '/maymac') {
    throw new RuntimeException('Sai duong dan thu muc MayMac');
}
echo "PASS: BASE_URL giu nguyen /maymac.\n";
