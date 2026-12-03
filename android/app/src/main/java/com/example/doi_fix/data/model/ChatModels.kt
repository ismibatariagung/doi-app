package com.example.doi_fix.data.model

import com.google.gson.annotations.SerializedName

// 1. Model untuk Bubble Chat di RecyclerView
data class ChatMessage(
    val message: String,
    val isUser: Boolean, // True = User, False = Bot
    val timestamp: Long = System.currentTimeMillis()
)

// 2. Model untuk respon dari Server (PHP)
// Gabungkan semua field di sini agar tidak terjadi redeclaration
data class ChatResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("reply") val reply: String?,   // Jawaban dari AI
    @SerializedName("message") val message: String? // Pesan error jika ada
)