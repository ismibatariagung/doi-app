package com.example.doi_fix.data.model

// --- MODEL UNTUK SCAN STRUK (Nota) ---
data class ScanNotaResponse(
    val success: Boolean,
    val message: String,
    val data: ScannedNotaData?
)

data class ScannedNotaData(
    val merchant: String?, // Nama Toko
    val total: Double?,    // Total Belanja
    val date: String?,     // Tanggal
    val items: List<TransactionItem>? // Daftar Barang (Reuse model TransactionItem)
)

// --- MODEL UNTUK SCAN TRANSFER (Bukti TF) ---
data class ScanTransferResponse(
    val success: Boolean,
    val message: String,
    val data: ScannedTransferData?
)

data class ScannedTransferData(
    val type_suggestion: String?, // "INCOME" atau "TRANSFER"
    val amount: Double?,
    val date: String?,
    val sender_name: String?,     // Nama Pengirim (Khusus Income)
    val source_bank: String?,     // Keyword Bank Asal (Khusus Transfer)
    val dest_bank: String?,       // Keyword Bank Tujuan (Khusus Transfer)
    val notes: String?            // Catatan
)