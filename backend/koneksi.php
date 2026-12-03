<?php
// Kredensial dibaca dari config.php (salin dari config.example.php)
require_once __DIR__ . '/config.php';

$con = mysqli_connect(DB_HOST, DB_USER, DB_PASS, DB_NAME);

if (!$con) {
    header('Content-Type: application/json');
    die(json_encode(['success' => false, 'message' => 'Koneksi Database Gagal']));
}

// Sebagian endpoint memakai $conn, sebagian $con
$conn = $con;
