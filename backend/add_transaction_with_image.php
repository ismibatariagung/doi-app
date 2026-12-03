<?php
// FILE: api_doi/add_transaction_with_image.php
include 'koneksi.php';
header('Content-Type: application/json');

// 1. Validasi Method POST
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    echo json_encode(['success' => false, 'message' => 'Method tidak diizinkan']);
    exit();
}

// 2. Ambil Data dari Android (Multipart Form Data)
$user_id          = $_POST['user_id'] ?? '';
$wallet_id        = $_POST['source_wallet_id'] ?? '';
$amount           = $_POST['amount'] ?? 0;
$type             = $_POST['type'] ?? ''; // INCOME atau EXPENSE
$category         = $_POST['category'] ?? '';
$merchant_name    = $_POST['merchant_name'] ?? '';
$notes            = $_POST['notes'] ?? ''; // Pastikan di Android key-nya 'notes'
$transaction_date = $_POST['transaction_date'] ?? date('Y-m-d');
$dest_wallet_id   = (int) ($_POST['dest_wallet_id'] ?? 0); // Khusus TRANSFER

// Validasi input wajib
if (empty($user_id) || empty($wallet_id) || empty($amount)) {
    echo json_encode(['success' => false, 'message' => 'Data tidak lengkap']);
    exit();
}

// Validasi khusus transfer antar dompet
if ($type === 'TRANSFER') {
    if ($dest_wallet_id <= 0) {
        echo json_encode(['success' => false, 'message' => 'Dompet tujuan transfer belum dipilih']);
        exit();
    }
    if ($dest_wallet_id == (int) $wallet_id) {
        echo json_encode(['success' => false, 'message' => 'Dompet asal dan tujuan tidak boleh sama']);
        exit();
    }
}

$image_name = null; // Default null jika tidak ada gambar (manual)

try {
    // 3. LOGIKA UPLOAD GAMBAR (Jika Ada)
    if (isset($_FILES['image']) && $_FILES['image']['error'] === UPLOAD_ERR_OK) {
        $target_dir = "uploads/";
        
        // Buat folder jika belum ada
        if (!is_dir($target_dir)) {
            mkdir($target_dir, 0777, true);
        }

        $file_extension = pathinfo($_FILES["image"]["name"], PATHINFO_EXTENSION);
        // Penamaan file unik: img_USERID_TIMESTAMP.jpg
        $image_name = "img_" . $user_id . "_" . time() . "." . $file_extension;
        $target_file = $target_dir . $image_name;

        if (!move_uploaded_file($_FILES["image"]["tmp_name"], $target_file)) {
            throw new Exception("Gagal memindahkan file ke folder uploads.");
        }
    }

    // 4. QUERY SIMPAN KE DATABASE (LENGKAP DENGAN image_path)
    $sql = "INSERT INTO transactions (
                user_id, 
                source_wallet_id, 
                amount, 
                transaction_date, 
                type, 
                category, 
                merchant_name, 
                notes, 
                image_path, 
                created_at
            ) VALUES (
                '$user_id', 
                '$wallet_id', 
                '$amount', 
                '$transaction_date', 
                '$type', 
                '$category', 
                '$merchant_name', 
                '$notes', 
                " . ($image_name ? "'$image_name'" : "NULL") . ", 
                NOW()
            )";

    // Simpan transaksi + update saldo sebagai satu kesatuan (gagal satu, batal semua)
    mysqli_begin_transaction($conn);

    if (mysqli_query($conn, $sql)) {
        // 5. UPDATE SALDO DOMPET SECARA OTOMATIS
        if ($type === 'INCOME') {
            $updates = ["UPDATE wallets SET balance = balance + $amount WHERE id = '$wallet_id'"];
        } elseif ($type === 'TRANSFER') {
            // Pindah dana: kurangi dompet asal, tambah dompet tujuan (milik user yang sama)
            $updates = [
                "UPDATE wallets SET balance = balance - $amount WHERE id = '$wallet_id' AND user_id = '$user_id'",
                "UPDATE wallets SET balance = balance + $amount WHERE id = $dest_wallet_id AND user_id = '$user_id'",
            ];
        } else {
            $updates = ["UPDATE wallets SET balance = balance - $amount WHERE id = '$wallet_id'"];
        }

        foreach ($updates as $update_wallet) {
            if (!mysqli_query($conn, $update_wallet) || mysqli_affected_rows($conn) !== 1) {
                mysqli_rollback($conn);
                if ($image_name) @unlink($target_dir . $image_name);
                throw new Exception("Gagal memperbarui saldo dompet");
            }
        }
        mysqli_commit($conn);

        echo json_encode([
            'success' => true, 
            'message' => 'Transaksi berhasil disimpan',
            'image_saved' => $image_name // Untuk verifikasi di Logcat Android
        ]);
    } else {
        mysqli_rollback($conn);
        throw new Exception("Gagal simpan ke database: " . mysqli_error($conn));
    }

} catch (Exception $e) {
    echo json_encode(['success' => false, 'message' => $e->getMessage()]);
}
?>