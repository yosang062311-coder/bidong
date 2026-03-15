package com.example.myapplication.model

data class CheckNewOrderResponse(
    val code: Int,
    val msg: String?,
    val data: CheckNewOrderData?
)

data class CheckNewOrderData(
    val new_order: Int,
    val list_order: List<OrderItem>?
)