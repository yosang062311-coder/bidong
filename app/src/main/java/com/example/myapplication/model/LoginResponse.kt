package com.example.myapplication.model

data class LoginResponse(
    val code: Int,
    val msg: String?,
    val data: LoginData?,
    val timestamp: Long?
)

data class LoginData(
    val token: String?
)