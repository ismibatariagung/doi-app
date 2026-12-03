package com.example.doi_fix.data.model

data class HistoryResponse(
    val success: Boolean,
    val data: List<Transaction>,
    val page: Int,
    val has_next: Boolean
)