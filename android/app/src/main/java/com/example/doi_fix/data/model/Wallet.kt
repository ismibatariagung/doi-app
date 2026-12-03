package com.example.doi_fix.data.model

// File: data/model/Wallet.kt
import com.google.gson.annotations.SerializedName

data class Wallet(
    val id: String,
    @SerializedName("wallet_name") val walletName: String, // Menggantikan provider_name
    @SerializedName("wallet_type") val walletType: String, // BARU: 'BANK', 'EWALLET', 'CASH'
    val balance: String
)

// Jangan lupa update Response-nya juga
data class WalletResponse(
    val success: Boolean,
    val data: List<Wallet>
)