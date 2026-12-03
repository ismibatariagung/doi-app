# DOI — Aplikasi Pencatat Keuangan Pribadi

DOI adalah aplikasi Android untuk mencatat pemasukan, pengeluaran, dan transfer antar dompet (bank, e-wallet, tunai). Struk belanja cukup difoto, lalu AI (Google Gemini) membaca nama toko, tanggal, total, dan daftar barangnya secara otomatis.

Project ini dibuat sebagai **Project Based Learning mata kuliah Aplikasi Mobile, Semester 5** (Kelompok 6).

## Fitur

- **Autentikasi**: registrasi dan login (password di-hash dengan `password_hash`)
- **Dashboard**: total saldo, grafik batang pemasukan/pengeluaran, 5 transaksi terakhir
- **Sumber Dana**: kelola dompet (Bank BRI/BCA/Mandiri/BNI/BTN, DANA, GoPay, OVO, ShopeePay, LinkAja, Tunai)
- **Input Transaksi**: pengeluaran, pemasukan, dan transfer, dengan lampiran foto
- **Scan Struk dengan AI**: foto dari kamera atau galeri, diekstrak oleh Gemini
- **Scan Bukti Transfer dengan AI**: jenis transaksi (masuk/keluar/pindah dompet), nominal, tanggal, dan dompet terisi otomatis
- **Grafik**: line chart dan pie chart per kategori, filter mingguan/bulanan/tahunan
- **Riwayat**: infinite scroll, pencarian, filter tanggal, detail transaksi
- **Chatbot "Doi"**: asisten konsultasi keuangan
- **Profil**: edit nama dan foto profil, logout

## Teknologi

| Bagian | Teknologi |
|---|---|
| Android | Kotlin, XML Views, Material Components, ViewPager2, RecyclerView |
| Networking | Retrofit 2 + Gson, OkHttp |
| Grafik | MPAndroidChart |
| Gambar | Glide |
| Backend | PHP (mysqli), MySQL |
| AI | Google Gemini API |

Min SDK 29 (Android 10), target SDK 36.

## Struktur Repository

```
.
├── android/          # Project Android Studio
│   └── app/src/main/java/com/example/doi_fix/
│       ├── data/     # ApiClient, ApiService, model, SessionManager
│       └── ui/       # Fragment, Activity, Adapter
└── backend/          # REST API PHP
    ├── helper/gemini.php
    ├── config.example.php
    └── *.php         # endpoint
```

## Menjalankan Aplikasi

### Backend
1. Upload isi folder `backend/` ke hosting (misalnya `public_html/api_doi/`).
2. Salin `config.example.php` menjadi `config.php`, lalu isi kredensial database dan API key Gemini.
3. Buat database MySQL dengan tabel `users`, `wallets`, dan `transactions`.
4. Pastikan folder `uploads/` bisa ditulis oleh server.

### Android
1. Buka folder `android/` di Android Studio.
2. Ubah `BASE_URL` di `app/src/main/java/com/example/doi_fix/data/api/ApiClient.kt` ke alamat backend kamu.
3. Sync Gradle, lalu jalankan di emulator atau HP (Android 10 ke atas).

## Endpoint API

| Endpoint | Fungsi | Ada di repo |
|---|---|---|
| `register.php`, `login.php` | Autentikasi | ✅ |
| `get_wallets.php`, `add_wallet.php` | Sumber dana | ✅ |
| `add_transaction.php`, `add_transaction_with_image.php` | Simpan transaksi | ✅ |
| `scan_nota.php`, `scan_transfer.php` | Scan struk / bukti transfer (Gemini) | ✅ |
| `get_home_data.php`, `get_statistics.php`, `get_history.php` | Dashboard, grafik, riwayat | ❌ hanya di server |
| `chat_consultant.php`, `update_profile.php` | Chatbot, edit profil | ❌ hanya di server |

## Catatan Pengembangan

- Daftar barang hasil scan belum ikut disimpan ke database.
- Sebagian query backend masih menyusun SQL dari input langsung. Untuk produksi, sebaiknya semua diganti ke prepared statement.
