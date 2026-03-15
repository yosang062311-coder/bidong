package com.example.myapplication.model

data class UserInfoResponse(
    val code: Int,
    val msg: String?,
    val data: UserInfoData?,
    val timestamp: Long?
)

data class UserInfoData(
    val nickname: String?,
    val username: String?,
    val phone: String?,
    val money: String?,
    val invite_code: String?,
    val trans_code: String?,
    val allow_order: Int?,
    val allow_trans: Int?,
    val receive_order: Int?,
    val trans_pass: Int?
)