package com.example.myapplication.utils

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object OrderEventBus {
    // 这是一个可以发送“无参数”事件的通道
    private val _refreshEvent = MutableSharedFlow<Unit>()
    val refreshEvent = _refreshEvent.asSharedFlow()

    // 触发刷新事件
    suspend fun triggerRefresh() {
        _refreshEvent.emit(Unit)
    }
}