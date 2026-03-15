package com.example.myapplication.model

data class ChannelInfoResponse(
    val code: Int,
    val msg: String?,
    val data: List<ChannelInfoData>?,
    val timestamp: Long?
)

data class ChannelInfoData(
    val id: Int?,
    val no: String?,
    val name: String?,
    val total_order: Int?,
    val total_commission: String?
)