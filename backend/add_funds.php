<?php
include 'koneksi.php';
header('Content-Type: application/json');

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $user_id = $_POST['user_id'];
    $provider = $_POST['provider_name'];
    $balance = $_POST['balance'];

    // Cek apakah provider sudah ada (Opsional, agar tidak duplikat)
    $cek = "SELECT * FROM user_funds WHERE user_id = '$user_id' AND provider_name = '$provider'";
    if (mysqli_num_rows(mysqli_query($con, $cek)) > 0) {
        echo json_encode(['success' => false, 'message' => 'Sumber dana ini sudah ada!']);
        exit();
    }

    $sql = "INSERT INTO user_funds (user_id, provider_name, balance) VALUES ('$user_id', '$provider', '$balance')";
    
    if (mysqli_query($con, $sql)) {
        echo json_encode(['success' => true, 'message' => 'Berhasil ditambahkan']);
    } else {
        echo json_encode(['success' => false, 'message' => 'Gagal menambah data']);
    }
}
?>