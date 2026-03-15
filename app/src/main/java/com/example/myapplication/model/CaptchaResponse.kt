package com.example.myapplication.model

data class CaptchaResponse(
    val code: Int,
    val msg: String?,
    val data: CaptchaData?
)

data class CaptchaData(
    val key: String?,
    val code: Int?,
    val img: String? // 注意这里必须叫 img，跟后端返回的 JSON 键名一致
)