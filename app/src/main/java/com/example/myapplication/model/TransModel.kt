package com.example.myapplication.model

data class TransListData(
    val list: List<TransItem>?,
    val total: Int?
)

data class TransItem(
    val post_amount: String?,
    val usdt_amount: String?,
    val create_time: String?,
    val success_time: String?,
    val trans_type_str: String?,
    val trans_type: Int?,
    val from_user_nickname: String?,
    val from_user_trans_code: String?,
    val to_user_nickname: String?,
    val to_user_trans_code: String?
)