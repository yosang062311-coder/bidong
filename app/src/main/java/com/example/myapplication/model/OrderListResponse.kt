package com.example.myapplication.model

data class OrderListResponse(
    val code: Int,
    val msg: String?,
    val data: OrderListData?,
    val timestamp: Long?
)

data class OrderListData(
    val list: List<OrderItem>?
)

data class OrderItem(
    val no: String?,
    val order_no: String?,
    val out_trade_no: String?,
    val account_title: String?,
    val account_name: String?,
    val account_nickname: String?,
    val account: String?,
    val account_sub: String?,
    val pay_amount: String?,
    val payment_commission: String?,
    val create_time: String?,
    val allow_time: String?, // 用于计算倒计时
    val expire_time: String?,
    val success_time: String?,
    val channel_id: Int?,
    val channel_name: String?,
    val status_str: String?,
    val status: Int?
)