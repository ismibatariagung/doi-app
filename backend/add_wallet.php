<?php
include 'koneksi.php';

header('Content-Type: application/json');

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    
    // Ambil data yang dikirim dari Android
    $user_id = $_POST['user_id'];
    $wallet_name = $_POST['wallet_name'];
    $wallet_type = $_POST['wallet_type']; // 'BANK', 'EWALLET', 'CASH'
    $balance = $_POST['balance'];

    // Validasi input tidak boleh kosong
    if (empty($user_id) || empty($wallet_name) || empty($balance)) {
        echo json_encode([
            'success' => false,
            'message' => 'Semua data harus diisi!'
        ]);
        exit();
    }

    // Mencegah SQL Injection sederhana
    $user_id = mysqli_real_escape_string($conn, $user_id);
    $wallet_name = mysqli_real_escape_string($conn, $wallet_name);
    $wallet_type = mysqli_real_escape_string($conn, $wallet_type);
    $balance = mysqli_real_escape_string($conn, $balance);

    // Cek apakah wallet dengan nama yang sama sudah ada untuk user ini?
    $cek = "SELECT id FROM wallets WHERE user_id = '$user_id' AND wallet_name = '$wallet_name'";
    $result_cek = mysqli_query($conn, $cek);

    if (mysqli_num_rows($result_cek) > 0) {
        echo json_encode([
            'success' => false,
            'message' => 'Nama dompet/bank ini sudah ada!'
        ]);
        exit();
    }

    // Query Insert ke tabel wallets
    $sql = "INSERT INTO wallets (user_id, wallet_name, balance, wallet_type) 
            VALUES ('$user_id', '$wallet_name', '$balance', '$wallet_type')";

    if (mysqli_query($conn, $sql)) {
        echo json_encode([
            'success' => true,
            'message' => 'Sumber dana berhasil ditambahkan'
        ]);
    } else {
        echo json_encode([
            'success' => false,
            'message' => 'Gagal menyimpan ke database'
        ]);
    }

} else {
    echo json_encode([
        'success' => false,
        'message' => 'Method not allowed'
    ]);
}
?>