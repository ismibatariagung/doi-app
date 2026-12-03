package com.example.doi_fix.ui

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.doi_fix.R
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

class DetailTransactionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_transaction)

        // 1. Ambil data dari Intent Extras
        val type = intent.getStringExtra("type") ?: ""
        val amount = intent.getDoubleExtra("amount", 0.0)
        val category = intent.getStringExtra("category") ?: ""
        val date = intent.getStringExtra("date") ?: ""
        val wallet = intent.getStringExtra("wallet") ?: "Dompet"
        val merchant = intent.getStringExtra("merchant") ?: "-"
        val notes = intent.getStringExtra("notes") ?: "-"
        val imagePath = intent.getStringExtra("image_path") // Nama file dari DB

        // 2. Inisialisasi Views
        val tvAmount = findViewById<TextView>(R.id.tvDetailAmount)
        val tvType = findViewById<TextView>(R.id.tvDetailType)
        val ivScan = findViewById<ImageView>(R.id.ivDetailScan)
        val layoutManual = findViewById<LinearLayout>(R.id.layoutManual)
        val btnBack = findViewById<ImageView>(R.id.btnBack)

        // 3. Set Tombol Kembali
        btnBack.setOnClickListener { finish() }

        // 4. Format & Set Nominal Rupiah
        val localeID = Locale("in", "ID")
        val formatRp = NumberFormat.getCurrencyInstance(localeID)
        tvAmount.text = formatRp.format(amount).replace("Rp", "Rp ")

        // 5. Atur Warna & Teks berdasarkan Tipe (INCOME/EXPENSE)
        if (type == "INCOME") {
            tvType.text = "PEMASUKAN"
            tvType.setTextColor(Color.parseColor("#4CAF50")) // Hijau
            tvAmount.setTextColor(Color.parseColor("#4CAF50"))
        } else {
            tvType.text = "PENGELUARAN"
            tvType.setTextColor(Color.parseColor("#F44336")) // Merah
            tvAmount.setTextColor(Color.parseColor("#F44336"))
        }

        // 6. Set Rincian Teks
        findViewById<TextView>(R.id.tvDetailCategory).text = category
        findViewById<TextView>(R.id.tvDetailWallet).text = wallet
        findViewById<TextView>(R.id.tvDetailMerchant).text = if (merchant.isNullOrEmpty()) "-" else merchant
        findViewById<TextView>(R.id.tvDetailNotes).text = if (notes.isNullOrEmpty()) "-" else notes
        findViewById<TextView>(R.id.tvDetailDate).text = formatDate(date)

        // 7. LOGIKA TAMPILAN LAMPIRAN (SCAN VS MANUAL)
        if (!imagePath.isNullOrEmpty()) {
            // JIKA ADA GAMBAR: Tampilkan ImageView, sembunyikan layout manual
            ivScan.visibility = View.VISIBLE
            layoutManual.visibility = View.GONE

            // URL Dasar tempat folder uploads berada di hosting Anda
            val baseUrl = "https://begaldetector.com/api_doi/uploads/"

            Glide.with(this)
                .load(baseUrl + imagePath)
                .placeholder(android.R.drawable.ic_menu_report_image) // Gambar loading
                .error(android.R.drawable.ic_menu_gallery) // Jika gagal muat
                .into(ivScan)
        } else {
            // JIKA TIDAK ADA GAMBAR: Sembunyikan ImageView, tampilkan teks manual
            ivScan.visibility = View.GONE
            layoutManual.visibility = View.VISIBLE
        }
    }

    // Fungsi Pembantu untuk Format Tanggal agar lebih cantik (Contoh: 22 Desember 2025)
    private fun formatDate(dateString: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outputFormat = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
            val date = inputFormat.parse(dateString)
            outputFormat.format(date!!)
        } catch (e: Exception) {
            dateString
        }
    }
}