// 文件路径：ui/components/FanStatsCard.kt
package com.example.myapplication.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FanStatsCard(
    leftItem: FanStatItem,
    centerItem: FanStatItem,
    rightItem: FanStatItem,
    verticalSpacing: Dp = 2.dp,
    sidePadding: Dp = 20.dp,         // 左右贴边距离
    amountColor: Color = Color.White,
    amountSize: TextUnit = 20.sp,
    amountWeight: FontWeight = FontWeight.Bold,
    labelColor: Color = Color.White.copy(alpha = 0.7f),
    labelSize: TextUnit = 12.sp,
    labelWeight: FontWeight = FontWeight.Medium,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
//                .height(80.dp)
                .padding(horizontal = sidePadding, vertical = sidePadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 左列：贴左边，内容左对齐
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = leftItem.amount,
                    color = amountColor,
                    fontSize = amountSize,
                    fontWeight = amountWeight
                )
                Spacer(modifier = Modifier.height(verticalSpacing))
                Text(
                    text = leftItem.label,
                    color = labelColor,
                    fontSize = labelSize,
                    fontWeight = labelWeight
                )
            }

            // 中间：自动占满，内容居中
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = centerItem.amount,
                    color = amountColor,
                    fontSize = amountSize,
                    fontWeight = amountWeight,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(verticalSpacing))
                Text(
                    text = centerItem.label,
                    color = labelColor,
                    fontSize = labelSize,
                    fontWeight = labelWeight,
                    textAlign = TextAlign.Center
                )
            }

            // 右列：贴右边，内容右对齐
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = rightItem.amount,
                    color = amountColor,
                    fontSize = amountSize,
                    fontWeight = amountWeight,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(verticalSpacing))
                Text(
                    text = rightItem.label,
                    color = labelColor,
                    fontSize = labelSize,
                    fontWeight = labelWeight
                )
            }
        }
    }
}

data class FanStatItem(
    val amount: String,
    val label: String
)