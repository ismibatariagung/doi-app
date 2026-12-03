<?php
// File: public_html/api_doi/scan_transfer.php

include 'koneksi.php';
include 'helper/gemini.php';

header('Content-Type: application/json');

if ($_SERVER['REQUEST_METHOD'] == 'POST') {

    // Ambil User ID dari Android (PENTING: Android harus kirim user_id)
    $user_id = $_POST['user_id'] ?? 0;
    
    // Ambil Nama User dari Database untuk logika pencocokan
    $user_full_name = "";
    if($user_id != 0){
        $sql = "SELECT full_name FROM users WHERE id = '$user_id'";
        $q = mysqli_query($conn, $sql); // Pastikan variabel koneksi anda $conn atau $con
        if($row = mysqli_fetch_assoc($q)){
            $user_full_name = strtoupper($row['full_name']);
        }
    }

    if (!isset($_FILES['image'])) {
        echo json_encode(["success" => false, "message" => "Gambar tidak ditemukan"]);
        exit();
    }

    $target_dir = "uploads/";
    if (!file_exists($target_dir)) mkdir($target_dir, 0777, true);
    
    $file_name = uniqid() . "_tf.jpg";
    $target_file = $target_dir . $file_name;
    
    if (move_uploaded_file($_FILES["image"]["tmp_name"], $target_file)) {
        
        $base64Image = base64_encode(file_get_contents($target_file));
        
        $prompt = "Analisis bukti transfer ini. Ekstrak JSON: {'sender_name': 'nama pengirim', 'sender_bank': 'nama bank pengirim', 'receiver_name': 'nama penerima', 'receiver_bank': 'nama bank penerima', 'amount': 0 (integer), 'date': 'YYYY-MM-DD'}. Jika nama tidak jelas, kosongkan.";

        $result = callGeminiAPI($base64Image, $prompt);

        if ($result) {
            // LOGIKA PEMECAHAN UANG
            $sender = strtoupper($result['sender_name'] ?? '');
            $receiver = strtoupper($result['receiver_name'] ?? '');
            
            $type = "UNKNOWN";
            
            // Logika Sederhana: Cek apakah nama user ada di pengirim/penerima
            // Pastikan $user_full_name tidak kosong
            if (!empty($user_full_name)) {
                if (strpos($sender, $user_full_name) !== false && strpos($receiver, $user_full_name) !== false) {
                    $type = "TRANSFER"; // Pindah Dompet Sendiri
                } elseif (strpos($receiver, $user_full_name) !== false) {
                    $type = "INCOME"; // Uang Masuk
                } elseif (strpos($sender, $user_full_name) !== false) {
                    $type = "EXPENSE"; // Transfer Keluar
                }
            }
            
            $result['type_suggestion'] = $type;

            echo json_encode([
                "success" => true, 
                "message" => "Analisis Transfer Berhasil",
                "data" => $result
            ]);
        } else {
            echo json_encode(["success" => false, "message" => "AI Gagal membaca gambar"]);
        }
        unlink($target_file); // Hapus gambar
    } else {
        echo json_encode(["success" => false, "message" => "Gagal upload"]);
    }
}
?>