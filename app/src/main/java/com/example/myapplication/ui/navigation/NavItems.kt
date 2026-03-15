// ui/navigation/NavItems.kt
package com.example.myapplication.ui.navigation

import com.example.myapplication.ui.AppIcons

val bottomNavItems = listOf(
    BottomNavItem("首页", AppIcons.Home, "home"),
    BottomNavItem("订单", AppIcons.Orders, "orders"),
    BottomNavItem("分销", AppIcons.Distribute, "distribute"),
    BottomNavItem("我的", AppIcons.Profile, "profile")
)