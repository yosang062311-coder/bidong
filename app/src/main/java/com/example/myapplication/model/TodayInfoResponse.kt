package com.example.myapplication.model

data class TodayInfoResponse(
    val code: Int,
    val msg: String?,
    val data: TodayInfoData?,
    val timestamp: Long?
)

data class TodayInfoData(
    val user_money: String?,
    val user_total_money: String?,
    val progress_order: Int?,
    val today_total_commission: String?,
    val today_payment_commission: String?,
    val today_sub_commission: String?
)