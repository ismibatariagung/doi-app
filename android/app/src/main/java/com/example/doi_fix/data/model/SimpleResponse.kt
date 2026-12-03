package com.example.doi_fix.data.model

data class SimpleResponse(
    val success: Boolean,
    val message: String,
    val new_image: String? = null // Menangkap nama file foto baru
)