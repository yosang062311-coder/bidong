package com.example.myapplication.model


data class CheckTokenResponse(
    val code: Int,
    val msg: String?,
    val timestamp: Long?
)