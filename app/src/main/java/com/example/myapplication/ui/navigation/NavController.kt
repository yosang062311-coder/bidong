// compositionlocal/LocalNavController.kt
package com.example.myapplication.ui.navigation

import androidx.navigation.NavController
import androidx.compose.runtime.compositionLocalOf

// 全局 NavController，名字随便你起
val LocalNavController = compositionLocalOf<NavController> {
    error("No NavController provided") // 没提供就直接炸，开发时立刻发现问题
}