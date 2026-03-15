package com.example.myapplication.model

// 消息列表数据结构
data class NoticeListData(
    val list: List<NoticeItem>? = null
)

// 单条消息数据结构
data class NoticeItem(
    val no: String? = null,
    val title: String? = null,
    val content: String? = null,
    val create_time: String? = null,
    val type_str: String? = null,
    val type: Int? = null
)