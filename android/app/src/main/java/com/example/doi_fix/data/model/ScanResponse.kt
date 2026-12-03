package com.example.doi_fix.data.model

import com.google.gson.annotations.SerializedName

// --- MODEL UNTUK SCAN STRUK (Nota) ---
data class ScanNotaResponse(
    val success: Boolean,
    val message: String,
    val data: ScannedNotaData?
)

// Nama field mengikuti prompt di scan_nota.php (merchant_name, date, total, category, items)
data class ScannedNotaData(
    @SerializedName(value = "merchant_name", alternate = ["merchant"]) val merchant: String?, // Nama Toko
    @SerializedName("total") val total: Double?,       // Total Belanja
    @SerializedName("date") val date: String?,         // Tanggal (YYYY-MM-DD)
    @SerializedName("category") val category: String?, // Kategori saran AI
    @SerializedName("items") val items: List<TransactionItem>? // Daftar Barang
)

// --- MODEL UNTUK SCAN TRANSFER (Bukti TF) ---
// Nama field mengikuti respons scan_transfer.php
data class ScanTransferResponse(
    val success: Boolean,
    val message: String?,
    val data: ScannedTransferData?
)

data class ScannedTransferData(
    @SerializedName("type_suggestion") val typeSuggestion: String?, // INCOME / EXPENSE / TRANSFER / UNKNOWN
    @SerializedName("amount") val amount: Double?,
    @SerializedName("date") val date: String?,
    @SerializedName("sender_name") val senderName: String?,
    @SerializedName(value = "sender_bank", alternate = ["source_bank"]) val senderBank: String?,
    @SerializedName("receiver_name") val receiverName: String?,
    @SerializedName(value = "receiver_bank", alternate = ["dest_bank"]) val receiverBank: String?
)
