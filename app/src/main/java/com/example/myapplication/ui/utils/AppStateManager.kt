package com.example.myapplication.utils

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AppStateManager {
    // 核心状态：当前是否处于接单中 (默认 false)
    private val _isReceivingOrders = MutableStateFlow(false)
    val isReceivingOrders: StateFlow<Boolean> = _isReceivingOrders.asStateFlow()

    // 提供一个方法来更新状态
    fun updateReceivingState(isReceiving: Boolean) {
        _isReceivingOrders.value = isReceiving
    }
}