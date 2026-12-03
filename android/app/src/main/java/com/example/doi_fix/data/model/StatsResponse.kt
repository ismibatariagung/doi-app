package com.example.doi_fix.data.model

data class StatsResponse(
    val success: Boolean,
    val message: String?,
    val data: StatsData?
)

data class StatsData(
    val total_balance: Double,
    val line_income: List<ChartPoint>,
    val line_expense: List<ChartPoint>,
    val pie_income: List<PiePoint>,
    val pie_expense: List<PiePoint>
)

data class ChartPoint(val label: String, val value: Float)
data class PiePoint(val category: String, val value: Float)