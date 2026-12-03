<?php
// FILE: api_doi/add_transaction.php
include 'koneksi.php';

header('Content-Type: application/json');

// Cek method request
if ($_SERVER['REQUEST_METHOD'] != 'POST') {
    echo json_encode(['success' => false, 'message' => 'Method not allowed']);
    exit();
}

// Ambil data yang dikirim dari Android
$user_id = $_POST['user_id'];
$amount = $_POST['amount'];
$type = $_POST['type']; // INCOME, EXPENSE, atau TRANSFER
$category = $_POST['category'];
$description = $_POST['description']; // Judul/Merchant
$date = $_POST['date'];
$wallet_id = $_POST['wallet_id']; // Sumber Dana

// Khusus Transfer
$dest_wallet_id = isset($_POST['dest_wallet_id']) ? $_POST['dest_wallet_id'] : null;

// Validasi dasar
if (empty($user_id) || empty($amount) || empty($wallet_id) || empty($type)) {
    echo json_encode(['success' => false, 'message' => 'Data tidak lengkap']);
    exit();
}

// Mulai Transaksi Database (Agar aman, jika gagal satu, batal semua)
mysqli_begin_transaction($conn);

try {
    // 1. SIMPAN KE TABEL TRANSAKSI
    $sql_trans = "INSERT INTO transactions (user_id, wallet_id, type, amount, category, description, transaction_date, dest_wallet_id) 
                  VALUES ('$user_id', '$wallet_id', '$type', '$amount', '$category', '$description', '$date', " . ($dest_wallet_id ? "'$dest_wallet_id'" : "NULL") . ")";
    
    if (!mysqli_query($conn, $sql_trans)) {
        throw new Exception("Gagal menyimpan riwayat transaksi");
    }

    // 2. UPDATE SALDO DOMPET
    if ($type == 'EXPENSE') {
        // Pengeluaran: Kurangi saldo dompet sumber
        $sql_update = "UPDATE wallets SET balance = balance - $amount WHERE id = '$wallet_id'";
        if (!mysqli_query($conn, $sql_update)) throw new Exception("Gagal update saldo (Expense)");

    } elseif ($type == 'INCOME') {
        // Pemasukan: Tambah saldo dompet sumber
        $sql_update = "UPDATE wallets SET balance = balance + $amount WHERE id = '$wallet_id'";
        if (!mysqli_query($conn, $sql_update)) throw new Exception("Gagal update saldo (Income)");

    } elseif ($type == 'TRANSFER') {
        // Transfer: Kurangi dompet ASAL, Tambah dompet TUJUAN
        if (empty($dest_wallet_id)) throw new Exception("Tujuan transfer belum dipilih");

        // Kurangi Asal
        $sql_source = "UPDATE wallets SET balance = balance - $amount WHERE id = '$wallet_id'";
        if (!mysqli_query($conn, $sql_source)) throw new Exception("Gagal potong saldo sumber");

        // Tambah Tujuan
        $sql_dest = "UPDATE wallets SET balance = balance + $amount WHERE id = '$dest_wallet_id'";
        if (!mysqli_query($conn, $sql_dest)) throw new Exception("Gagal tambah saldo tujuan");
    }

    // Jika semua lancar, COMMIT (Simpan permanen)
    mysqli_commit($conn);
    echo json_encode(['success' => true, 'message' => 'Transaksi Berhasil Disimpan']);

} catch (Exception $e) {
    // Jika ada error, ROLLBACK (Batalkan semua perubahan)
    mysqli_rollback($conn);
    echo json_encode(['success' => false, 'message' => 'Error: ' . $e->getMessage()]);
}
?>