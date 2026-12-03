<?php
// File: public_html/api_doi/register.php
include 'koneksi.php';

header('Content-Type: application/json');

// Pastikan method adalah POST
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    
    // 1. Ambil data input (Gunakan null coalescing operator '??' agar tidak error jika kosong)
    $full_name = $_POST['full_name'] ?? '';
    $email     = $_POST['email'] ?? '';
    $password  = $_POST['password'] ?? '';

    // 2. Validasi: Pastikan tidak ada yang kosong
    if (empty($full_name) || empty($email) || empty($password)) {
        echo json_encode([
            'success' => false,
            'message' => 'Nama lengkap, Email, dan Password wajib diisi!'
        ]);
        exit();
    }

    // 3. Cek Duplikat: Apakah Email ATAU Username sudah ada?
    // Kita cek keduanya agar tidak ada tabrakan data
    $cek_query = "SELECT id FROM users WHERE email = ?";
    $stmt_cek = $conn->prepare($cek_query);
    $stmt_cek->bind_param("s", $email);
    $stmt_cek->execute();
    $stmt_cek->store_result();

    if ($stmt_cek->num_rows > 0) {
        echo json_encode([
            'success' => false,
            'message' => 'Email sudah terdaftar!'
        ]);
        $stmt_cek->close();
    } else {
        $stmt_cek->close();

        // 4. Enkripsi Password (Hashing)
        $hashed_password = password_hash($password, PASSWORD_DEFAULT);

        // 5. Simpan ke Database
        // Sesuai urutan kolom di gambar: full_name, username, email, password_hash
        $sql = "INSERT INTO users (full_name, email, password_hash) VALUES (?, ?, ?)";
        
        $stmt_insert = $conn->prepare($sql);
        // "ssss" artinya ada 4 data bertipe String
        $stmt_insert->bind_param("sss", $full_name, $email, $hashed_password);
        
        if ($stmt_insert->execute()) {
            echo json_encode([
                'success' => true,
                'message' => 'Registrasi Berhasil!'
            ]);
        } else {
            echo json_encode([
                'success' => false,
                'message' => 'Gagal Mendaftar: ' . $conn->error
            ]);
        }
        $stmt_insert->close();
    }
} else {
    echo json_encode([
        'success' => false,
        'message' => 'Method not allowed'
    ]);
}

$conn->close();
?>