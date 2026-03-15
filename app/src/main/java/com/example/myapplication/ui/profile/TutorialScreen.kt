package com.example.myapplication.ui.profile

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
// 确保导入您的资源配置
import com.example.myapplication.ui.AppIcons
import com.example.myapplication.ui.IconFont
import com.example.myapplication.R

// 颜色定义
val TabTextSelected = Color.Black
val TabTextUnselected = Color(0xFF666666)
val TabIndicatorBlue = Color(0xFF2196F3)

@Composable
fun TutorialScreen() {
    // 获取系统的返回调度器
    val onBackPressedDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    // 状态：0 = 快速上手, 1 = 分销玩法
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // 1. 顶部导航栏 (使用您要求的 TopHeader 样式)
        TopHeader(
            onBackClick = {
                onBackPressedDispatcher?.onBackPressed()
            }
        )

        // 2. Tab 切换栏 (平移动画 + 文字等宽)
        SlidingTabRow(
            selectedIndex = selectedTab,
            onTabSelected = { selectedTab = it }
        )

        // 3. 内容区域
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 16.dp)
                .verticalScroll(rememberScrollState()), // 允许长图滚动
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (selectedTab == 0) {
                // Tab 0: 快速上手 -> kuaisu.png
                Image(
                    painter = painterResource(id = R.drawable.kuaisu),
                    contentDescription = "快速上手",
                    contentScale = ContentScale.FillWidth, // 宽度填满屏幕，高度自适应
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                    // .clip(RoundedCornerShape(12.dp)) // 如果您的切图自带圆角可以去掉这行，如果需要圆角则保留
                )
            } else {
                // Tab 1: 分销玩法 -> fenxiao.png
                Image(
                    painter = painterResource(id = R.drawable.fenxiao),
                    contentDescription = "分销玩法",
                    contentScale = ContentScale.FillWidth, // 宽度填满屏幕，高度自适应
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

// ----------------------------------------------------------------------
// 组件：顶部导航栏 (按照要求实现)
// ----------------------------------------------------------------------
@Composable
fun TopHeader(onBackClick: () -> Unit) {
    Surface(
        shadowElevation = 2.dp,
        color = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp) // 设定高度 50dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 返回按钮
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(50.dp) // 增大点击区域
                    .clickable { onBackClick() },
                contentAlignment = Alignment.Center
            ) {
                // 使用 AppIcons.Home 占位，字体 IconFont
                Text(
                    text = "${AppIcons.Home}", // 转换为 String
                    fontFamily = IconFont,
                    fontSize = 24.sp,
                    color = Color.Black
                )
            }

            // 标题
            Text(
                text = "新手教学", // 修改为当前页面的标题
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

// ----------------------------------------------------------------------
// 组件：Tab 切换栏 (平移动画)
// ----------------------------------------------------------------------
@Composable
fun SlidingTabRow(selectedIndex: Int, onTabSelected: (Int) -> Unit) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth()
    ) {
        val tabWidth = maxWidth / 2 // 每个 Tab 的宽度是屏幕的一半

        Column {
            // 1. Tab 文字层
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                TutorialTabItem(
                    text = "快速上手",
                    isSelected = selectedIndex == 0,
                    onClick = { onTabSelected(0) }
                )
                TutorialTabItem(
                    text = "分销玩法",
                    isSelected = selectedIndex == 1,
                    onClick = { onTabSelected(1) }
                )
            }

            // 2. 指示器层 (平移动画)
            // 计算偏移量：选中第0个偏移0，选中第1个偏移 tabWidth
            val indicatorOffset by animateDpAsState(
                targetValue = if (selectedIndex == 0) 0.dp else tabWidth,
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                label = "IndicatorOffset"
            )

            // 指示器容器 (宽度为一个Tab宽，通过 Offset 移动)
            Box(
                modifier = Modifier
                    .width(tabWidth) // 容器宽度等于 Tab 宽度
                    .offset(x = indicatorOffset), // 平移
                contentAlignment = Alignment.Center // 让内部的横线居中
            ) {
                // 蓝色的横线
                Box(
                    modifier = Modifier
                        .width(66.dp) // 【关键点】宽度设为与4个汉字大致相等
                        .height(3.dp)
                        .background(TabIndicatorBlue, RoundedCornerShape(1.5.dp))
                )
            }
        }
    }
}

@Composable
fun TutorialTabItem(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(100.dp) // 点击区域宽度，不影响文字显示
            .height(44.dp) // 给 Tab 一个固定高度
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) TabTextSelected else TabTextUnselected
        )
    }
}