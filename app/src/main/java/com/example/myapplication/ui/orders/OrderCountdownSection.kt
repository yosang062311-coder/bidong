package com.example.myapplication.ui.orders

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.ui.AppIcons
import com.example.myapplication.ui.IconFont

// =================================================================
// 独立颜色定义
// =================================================================
private val SafeTextPrimary = Color(0xFF1C2433)
private val SafeTextSecondary = Color(0xFF8A93A6)
private val SafeTextGold = Color(0xFFF59E0B)

private val SafeStatusGreen = Color(0xFF10B981)
private val SafeStatusBlue = Color(0xFF2979FF)
private val SafeStatusOrange = Color(0xFFF59E0B)
private val SafeStatusRed = Color(0xFFF56C6C)

// =================================================================
// 获取渠道图标
// =================================================================
private fun getOrderChannelIcon(channelId: Int?): Int {
    return when (channelId) {
        101 -> R.drawable.zfb       // 支付宝
        102 -> R.drawable.wx        // 微信
        103 -> R.drawable.yinl      // 银行卡
        104 -> R.drawable.kuaisu    // 云闪付
        else -> R.drawable.yinl     // 默认兜底
    }
}

// =================================================================
// 订单卡片组件
// =================================================================
@Composable
fun OrderItemCard(
    uiState: OrderUiState,
    onPauseClick: () -> Unit,
    onConfirmClick: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val order = uiState.order

    val showActions = uiState.currentStatus == -1 || uiState.currentStatus == -2
    val isCritical = uiState.currentStatus == -1 && uiState.remainingTime < uiState.warningThreshold

    // 背景色
    val bgColor = if (isCritical) Color(0xFFFFF0F0) else Color.White

    val statusColor = when (uiState.currentStatus) {
        1 -> SafeStatusGreen
        -1 -> SafeStatusBlue
        -2 -> SafeStatusOrange
        -3 -> SafeStatusRed
        else -> SafeTextSecondary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // =========================================================
            // 1. Header: 单号 + 状态
            // =========================================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(
                        text = "单号 ${order.order_no ?: "未知"}",
                        color = SafeTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clickable {
                                clipboardManager.setText(AnnotatedString(order.order_no ?: ""))
                                Toast.makeText(context, "复制成功", Toast.LENGTH_SHORT).show()
                            }
                            .padding(4.dp)
                    ) {
                        Text(text = AppIcons.Home.toString(), fontFamily = IconFont, fontSize = 12.sp, color = SafeTextSecondary)
                    }
                }
                Text(
                    text = uiState.currentStatusStr,
                    color = statusColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // =========================================================
            // 2. 金额区
            // =========================================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                    Text("收款", color = SafeTextSecondary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 2.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = order.pay_amount ?: "0.00",
                        color = SafeTextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace
                    )
                }

                Box(modifier = Modifier.padding(horizontal = 12.dp).width(1.dp).height(16.dp).background(Color(0xFFE2E8F0)))

                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                    Text("返佣", color = SafeTextSecondary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 2.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = order.payment_commission ?: "0.00",
                        color = SafeTextGold, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // =========================================================
            // 3. 详情 (使用真实图标) + 原样时间
            // =========================================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                    // 👈 替换为调大的真实渠道图标
                    Image(
                        painter = painterResource(id = getOrderChannelIcon(order.channel_id)),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp) // 尺寸调大
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = order.account_name ?: "未知",
                        color = SafeTextPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("|", color = Color(0xFFE2E8F0), fontSize = 11.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("昵称:${order.account_nickname ?: ""}", color = SafeTextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                // 👈 直接展示后端返回的时间，不做截取计算
                Text(
                    text = order.create_time ?: "",
                    color = SafeTextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            // =========================================================
            // 4. 操作区与进度条
            // =========================================================
            AnimatedVisibility(
                visible = showActions,
                enter = fadeIn(tween(300)) + expandVertically(tween(300)),
                exit = fadeOut(tween(300)) + shrinkVertically(tween(300))
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))

                    val maxDur = if (uiState.maxDuration > 0) uiState.maxDuration else 120L
                    val progress = (uiState.remainingTime.toFloat() / maxDur.toFloat()).coerceIn(0f, 1f)

                    val animatedColor by animateColorAsState(if (isCritical) SafeStatusRed else SafeStatusBlue, label = "")
                    val animatedProgress by animateFloatAsState(progress, animationSpec = tween(1000, easing = LinearEasing), label = "")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (uiState.currentStatus == -1) {
                            Text(
                                text = buildAnnotatedString {
                                    append("剩余 ")
                                    withStyle(SpanStyle(color = if (isCritical) SafeStatusRed else SafeTextGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)) {
                                        append("${uiState.remainingTime}")
                                    }
                                    append("s")
                                },
                                fontSize = 11.sp,
                                color = SafeTextSecondary
                            )
                        } else {
                            Text("已暂停处理中", fontSize = 11.sp, color = SafeStatusOrange)
                        }

                        Row {
                            if (uiState.currentStatus == -1 && isCritical) {
                                Surface(
                                    onClick = onPauseClick,
                                    shape = RoundedCornerShape(6.dp),
                                    color = SafeStatusRed.copy(alpha = 0.1f),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                        Text("暂停", fontSize = 12.sp, color = SafeStatusRed, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else if (uiState.currentStatus == -2) {
                                Surface(
                                    onClick = { },
                                    shape = RoundedCornerShape(6.dp),
                                    color = SafeStatusRed.copy(alpha = 0.1f),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                        Text("暂停中", fontSize = 12.sp, color = SafeStatusRed.copy(alpha = 0.5f), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Surface(
                                onClick = onConfirmClick,
                                shape = RoundedCornerShape(6.dp),
                                color = SafeStatusBlue,
                                modifier = Modifier.height(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text("已收到", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (uiState.currentStatus == -1) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(Color(0xFFF1F5F9)),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress)
                                    .fillMaxHeight()
                                    .background(animatedColor)
                            )
                        }
                    }
                }
            }
        }
    }
}