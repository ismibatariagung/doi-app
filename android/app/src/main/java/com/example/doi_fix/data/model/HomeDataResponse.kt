package com.example.doi_fix.data.model

data class HomeDataResponse(
    val success: Boolean,
    val message: String,
    val data: HomeData?
)
// Pastikan model Transaction (jika belum ada)
data class Transaction(
    val id: String,
    val type: String,
    val amount: Double,
    val category: String,
    val transaction_date: String,
    val wallet_name: String?,
    val merchant_name: String?,
    val description: String?, // notes
    val image_path: String?    // <--- TAMBAHKAN INI
)

data class HomeData(
    val total_balance: Double,
    val recent_transactions: List<Transaction>,
    val chart_data: List<ChartData> // Tambahkan ini
)

// Buat class baru di bawahnya
data class ChartData(
    val date: String,
    val income: Float,  // Pakai Float agar cocok dgn MPAndroidChart
    val expense: Float
)