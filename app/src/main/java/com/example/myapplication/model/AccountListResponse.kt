package com.example.myapplication.model

data class AccountListResponse(
    val code: Int,
    val msg: String?,
    val data: List<AccountItemData>?,
    val timestamp: Long?
)

data class AccountItemData(
    val no: String?,
    val name: String?,
    val account: String?,
    val account2: String?,
    val nickname: String?,
    val bank_branch: String?,
    val max_order_num: Int?,
    val channel_id: Int?,
    val channel_name: String?,
    val status_str: String?,
    val status: Int?
)