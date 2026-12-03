<?php
// File: public_html/api_doi/scan_nota.php

// 1. Panggil koneksi (karena sejajar, langsung panggil nama file)
include 'koneksi.php'; 
// 2. Panggil helper (karena ada di dalam folder helper, pakai path ini)
include 'helper/gemini.php';

header('Content-Type: application/json');

if ($_SERVER['REQUEST_METHOD'] == 'POST') {

    // Validasi Gambar
    if (!isset($_FILES['image'])) {
        echo json_encode(["success" => false, "message" => "Gambar tidak ditemukan"]);
        exit();
    }

    // Simpan sementara ke folder uploads (Opsional, tapi bagus untuk debug)
    $target_dir = "uploads/";
    // Pastikan folder uploads ada, jika tidak buat dulu
    if (!file_exists($target_dir)) {
        mkdir($target_dir, 0777, true);
    }
    
    $file_name = uniqid() . ".jpg";
    $target_file = $target_dir . $file_name;
    
    if (move_uploaded_file($_FILES["image"]["tmp_name"], $target_file)) {
        
        // Baca file untuk dikirim ke AI
        $imageData = file_get_contents($target_file);
        $base64Image = base64_encode($imageData);

        // Prompt Gemini
        $prompt = "Analisis struk belanja ini. Ekstrak data JSON: {'merchant_name': 'nama toko', 'date': 'YYYY-MM-DD', 'total': 0 (integer), 'category': 'Makanan/Transport/Belanja', 'items': [{'name': 'item', 'qty': 1, 'price': 0}]}. Pastikan format JSON valid.";

        // Panggil Fungsi dari helper/gemini.php
        $result = callGeminiAPI($base64Image, $prompt);

        if ($result) {
            echo json_encode([
                "success" => true, 
                "message" => "Scan Berhasil",
                "data" => $result
            ]);
        } else {
            echo json_encode(["success" => false, "message" => "Gagal membaca nota"]);
        }

        // Hapus file gambar setelah selesai (Hemat penyimpanan)
        unlink($target_file);

    } else {
        echo json_encode(["success" => false, "message" => "Gagal upload gambar ke server"]);
    }
} else {
    echo json_encode(["success" => false, "message" => "Method not allowed"]);
}
?>