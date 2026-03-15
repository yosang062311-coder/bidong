package com.example.myapplication.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.IconFont
import com.example.myapplication.ui.navigation.BottomNavItem

@Composable
fun AppBottomNavBar(
    items: List<BottomNavItem>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
) {
    // 1. 设置颜色常量
    val selectedColor = MaterialTheme.colorScheme.primary
    val unselectedColor = LocalContentColor.current.copy(alpha = 0.6f)

    NavigationBar(
        // 2. 这里的 containerColor 负责铺满底部（包括虚拟按键区域）
        containerColor = Color.White,
        tonalElevation = 0.dp,
        // 3. 【关键】使用 windowInsets 处理虚拟按键遮挡，
        // 同时配合 NavigationBarItem 自动处理内部 Padding
        windowInsets = WindowInsets.navigationBars
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = selectedIndex == index

            // 4. 【核心】改用 NavigationBarItem
            // 它能完美解决 "图标浮动" 和 "虚拟按键遮挡" 的双重问题
            NavigationBarItem(
                selected = isSelected,
                onClick = { onItemSelected(index) },
                // 去掉默认的椭圆胶囊背景
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Color.Transparent,
                    selectedIconColor = selectedColor,
                    selectedTextColor = selectedColor,
                    unselectedIconColor = unselectedColor,
                    unselectedTextColor = unselectedColor
                ),
                // 5. 自定义图标部分：使用你的 IconFont
                icon = {
                    Text(
                        text = item.iconChar.toString(),
                        fontFamily = IconFont,
                        fontSize = 24.sp, // 图标大小
                        color = if (isSelected) selectedColor else unselectedColor
                    )
                },
                // 6. 自定义文字部分
                label = {
                    Text(
                        text = item.title,
                        fontSize = 11.sp, // 文字大小
                        color = if (isSelected) selectedColor else unselectedColor
                    )
                },
                // 总是显示文字
                alwaysShowLabel = true
            )
        }
    }
}