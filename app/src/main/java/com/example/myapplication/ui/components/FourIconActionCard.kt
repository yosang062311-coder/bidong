// 文件名：FourIconActionCard.kt
package com.example.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.IconFont

/**
 * 极简 4 等分图标卡（支持静默点击，无任何视觉反馈）
 * - 支持页面跳转、弹窗、事件触发
 * - 完全无水波纹、无高亮、无阴影、无边框
 * - 全参数可自定义
 */
@Composable
fun FourIconActionCard(
    item1: IconLabelData,
    item2: IconLabelData,
    item3: IconLabelData,
    item4: IconLabelData,
    modifier: Modifier = Modifier,
    backgroundBrush: Brush? = null,
    horizontalPadding: Dp = 6.dp,
    verticalPadding: Dp = 6.dp,
    iconSize: Dp = 28.dp,
    iconFontSize: TextUnit = 28.sp,
    labelFontSize: TextUnit = 12.sp,
    labelFontWeight: FontWeight = FontWeight.Medium,
    spacing: Dp = 6.dp,
    iconColor: Color = Color.White,
    labelColor: Color = Color.White
) {
    Box(
        modifier = modifier
            .let { if (backgroundBrush != null) it.background(backgroundBrush) else it }
            .padding(horizontal = horizontalPadding, vertical = verticalPadding)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconLabelVertical(
                data = item1,
                modifier = Modifier.weight(1f),
                iconSize = iconSize,
                iconFontSize = iconFontSize,
                labelFontSize = labelFontSize,
                labelFontWeight = labelFontWeight,
                spacing = spacing,
                iconColor = iconColor,
                labelColor = labelColor
            )
            IconLabelVertical(
                data = item2,
                modifier = Modifier.weight(1f),
                iconSize = iconSize,
                iconFontSize = iconFontSize,
                labelFontSize = labelFontSize,
                labelFontWeight = labelFontWeight,
                spacing = spacing,
                iconColor = iconColor,
                labelColor = labelColor
            )
            IconLabelVertical(
                data = item3,
                modifier = Modifier.weight(1f),
                iconSize = iconSize,
                iconFontSize = iconFontSize,
                labelFontSize = labelFontSize,
                labelFontWeight = labelFontWeight,
                spacing = spacing,
                iconColor = iconColor,
                labelColor = labelColor
            )
            IconLabelVertical(
                data = item4,
                modifier = Modifier.weight(1f),
                iconSize = iconSize,
                iconFontSize = iconFontSize,
                labelFontSize = labelFontSize,
                labelFontWeight = labelFontWeight,
                spacing = spacing,
                iconColor = iconColor,
                labelColor = labelColor
            )
        }
    }
}

/**
 * 数据类（支持点击事件）
 */
data class IconLabelData(
    val iconText: String,
    val label: String,
    val onClick: () -> Unit = {}
)

/**
 * 单项组件（静默点击，无视觉反馈）
 */
@Composable
fun IconLabelVertical(
    data: IconLabelData,
    modifier: Modifier = Modifier,
    iconSize: Dp,
    iconFontSize: TextUnit,
    labelFontSize: TextUnit,
    labelFontWeight: FontWeight,
    spacing: Dp,
    iconColor: Color,
    labelColor: Color
) {
    Column(
        modifier = modifier
            .clickable(
                indication = null,                                    // 关键：无水波纹
                interactionSource = remember { MutableInteractionSource() } // 必须有，但不显示
            ) {
                data.onClick()
            }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .background(
                    color = Color.White,                    // 你的背景色
                    shape = RoundedCornerShape(8.dp)                   // 改成 RoundedCornerShape(12.dp) 就是圆角
                )
                .size(iconSize + 16.dp)                   // 自动比图标大 16dp（留出 padding）
                .wrapContentSize(Alignment.Center)        // 内容居中
        ) {
            Text(
                text = data.iconText,
                fontFamily = IconFont,
                fontSize = iconFontSize,
                color = iconColor
            )
        }

        Spacer(modifier = Modifier.height(spacing))

        Text(
            text = data.label,
            fontSize = labelFontSize,
            fontWeight = labelFontWeight,
            color = labelColor
        )
    }
}