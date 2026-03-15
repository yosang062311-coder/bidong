package com.example.myapplication.model

data class BaseResponse(
    val code: Int,
    val msg: String?,
    val timestamp: Long? = null
)