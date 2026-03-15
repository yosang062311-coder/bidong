package com.example.myapplication.model

data class RechargeResponse(
    val code: Int,
    val msg: String?,
    val data: RechargeData?,
    val timestamp: Long?
)

data class RechargeData(
    val order_no: String?,
    val post_amount: String?,
    val usdt_amount: String?,
    val usdt_rate: String?,
    val usdt_address: String?
)