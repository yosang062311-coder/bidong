// AppIcons.kt
package com.example.myapplication.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.myapplication.R

// 1. 加载自定义字体
val IconFont = FontFamily(
    Font(R.font.my_icons, FontWeight.Normal)
)

// 2. 定义你的 4 个图标（根据你截图顺序）
object AppIcons {
    const val Home     = '\ue903'  // 首页
    const val Orders   = '\ue901'  // 订单管理
    const val Distribute = '\ue902' // 分销
    const val Profile  = '\ue900'  // 我的
}