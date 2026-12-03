<?php
include 'koneksi.php';

header('Content-Type: application/json');

// Pastikan method request adalah POST
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    
    // Ambil user_id dari parameter yang dikirim Android
    $user_id = $_POST['user_id'];

    // Validasi sederhana
    if (empty($user_id)) {
        echo json_encode([
            'success' => false,
            'message' => 'User ID tidak boleh kosong'
        ]);
        exit();
    }

    // Query ambil data wallets
    $sql = "SELECT * FROM wallets WHERE user_id = '$user_id' ORDER BY id DESC";
    $result = mysqli_query($conn, $sql);

    $wallets = array();

    if ($result) {
        while ($row = mysqli_fetch_assoc($result)) {
            $wallets[] = $row;
        }

        echo json_encode([
            'success' => true,
            'message' => 'Data berhasil diambil',
            'data' => $wallets
        ]);
    } else {
        echo json_encode([
            'success' => false,
            'message' => 'Gagal mengambil data'
        ]);
    }

} else {
    echo json_encode([
        'success' => false,
        'message' => 'Method not allowed'
    ]);
}
?>