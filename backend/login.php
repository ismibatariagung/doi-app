<?php
// File: public_html/api_doi/login.php
include 'koneksi.php';

header('Content-Type: application/json');

// Pastikan method adalah POST
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    
    // 1. Ambil data input
    $email = $_POST['email'] ?? '';
    $password = $_POST['password'] ?? '';

    // 2. Validasi input kosong
    if (empty($email) || empty($password)) {
        echo json_encode([
            'success' => false,
            'message' => 'Email dan Password wajib diisi!'
        ]);
        exit();
    }

    // 3. Ambil data user berdasarkan Email (Gunakan Prepared Statement)
    // Kita ambil id, full_name, username, email, dan password_hash
    $sql = "SELECT id, full_name, email, password_hash FROM users WHERE email = ?";
    
    $stmt = $conn->prepare($sql);
    $stmt->bind_param("s", $email);
    $stmt->execute();
    $result = $stmt->get_result();

    if ($result->num_rows > 0) {
        $row = $result->fetch_assoc();
        
        // 4. Verifikasi Password
        // Note: Di database nama kolomnya 'password_hash', bukan 'password'
        if (password_verify($password, $row['password_hash'])) {
            
            // Login Sukses
            echo json_encode([
                'success' => true,
                'message' => 'Login Berhasil',
                'data' => [
                    'user_id'  => $row['id'],
                    'full_name'=> $row['full_name'], // Kirim nama lengkap ke Android
                    'email'    => $row['email']
                ]
            ]);
            
        } else {
            // Password Salah
            echo json_encode([
                'success' => false,
                'message' => 'Password salah!'
            ]);
        }
    } else {
        // Email tidak ditemukan
        echo json_encode([
            'success' => false,
            'message' => 'Email tidak terdaftar!'
        ]);
    }
    
    $stmt->close();
} else {
    echo json_encode([
        'success' => false,
        'message' => 'Method not allowed'
    ]);
}

$conn->close();
?>