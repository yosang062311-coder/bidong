package com.example.myapplication.model

data class BaseDataResponse<T>(
    val code: Int,
    val msg: String?,
    val data: T? = null,
    val timestamp: Long? = null
)