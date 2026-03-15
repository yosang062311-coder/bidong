package com.example.myapplication.ui.record

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.myapplication.model.TransItem
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.SignUtils
import com.example.myapplication.ui.AppIcons
import com.example.myapplication.ui.IconFont
import com.example.myapplication.ui.navigation.LocalNavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// --- 现代高级主题配色 ---
val BgGray = Color(0xFFF4F6F9) // 页面浅灰底色
val TextPrimary = Color(0xFF1E293B) // 主文字黑色
val TextSecondary = Color(0xFF94A3B8) // 次要文字浅灰色
val BrandBlue = Color(0xFF3B82F6) // 品牌蓝
val AmountGreen = Color(0xFF10B981) // 金额和状态的绿色
val AmountRed = Color(0xFFEF4444) // 支出的红色

@Composable
fun TransactionRecordScreen() {
    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val navController = LocalNavController.current

    // 选中的 Tab 索引 (0: 今日, 1: 七日, 2: 三十日)
    var selectedTabIndex by remember { mutableIntStateOf(1) }
    val timeRangeMap = mapOf(0 to "1", 1 to "7", 2 to "30")

    // 列表数据状态
    val listData = remember { mutableStateListOf<TransItem>() }
    var isLoading by remember { mutableStateOf(false) }
    var currentPage by remember { mutableIntStateOf(1) }
    var hasMoreData by remember { mutableStateOf(true) }
    val limit = 10

    // 加载数据函数
    fun loadData(isRefresh: Boolean = false) {
        if (isLoading) return
        isLoading = true

        coroutineScope.launch {
            try {
                if (isRefresh) {
                    currentPage = 1
                    hasMoreData = true
                    listData.clear()
                } else { delay(400) }

                if (!hasMoreData) {
                    isLoading = false
                    return@launch
                }

                val timeRange = timeRangeMap[selectedTabIndex] ?: "7"
                val rawParams = mutableMapOf(
                    "trans_type" to "0",
                    "time_range" to timeRange,
                    "page" to currentPage.toString(),
                    "limit" to limit.toString()
                )

                val response = ApiClient.api.listTrans(SignUtils.signParams(rawParams))

                if (response.code == 200) {
                    val list = response.data?.list ?: emptyList()
                    listData.addAll(list)
                    if (list.size < limit) {
                        hasMoreData = false
                    } else {
                        currentPage++
                    }
                } else {
                    Toast.makeText(context, response.msg ?: "获取失败", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    // 监听 Tab 切换
    LaunchedEffect(selectedTabIndex) {
        loadData(isRefresh = true)
    }

    // 监听滚动触底
    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisibleIndex = (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1
            totalItems > 0 && lastVisibleIndex >= (totalItems - 2) && !isLoading && hasMoreData
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) loadData(isRefresh = false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgGray)
        // 绝不加 statusBarsPadding，依靠 MainActivity 的统一下放，直接贴顶！
    ) {
        // 1. 顶部导航栏
        RecordTopBar(
            onBackClick = { navController.popBackStack() },
            onServiceClick = { /* TODO 客服跳转 */ }
        )

        // 2. 带动画的自定义 Tab 栏
        RecordTabRow(
            selectedIndex = selectedTabIndex,
            onTabSelected = { selectedTabIndex = it }
        )

        // 3. 列表内容区域
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp, start = 14.dp, end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(listData) { record ->
                // 全新高级紧凑型卡片
                PremiumCompactCard(record)
            }

            // 底部加载状态
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading && listData.isNotEmpty()) {
                        Text("加载中...", fontSize = 12.sp, color = TextSecondary)
                    } else if (isLoading && listData.isEmpty()) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = BrandBlue, strokeWidth = 2.dp)
                    } else if (!hasMoreData && listData.isNotEmpty()) {
                        Text("--- 到底啦 ---", fontSize = 12.sp, color = TextSecondary)
                    } else if (!hasMoreData && listData.isEmpty()) {
                        Text("暂无交易记录", fontSize = 13.sp, color = TextSecondary, modifier = Modifier.padding(top = 40.dp))
                    }
                }
            }
        }
    }
}

// ==========================================
// 顶部导航栏 (高度收紧)
// ==========================================
@Composable
fun RecordTopBar(onBackClick: () -> Unit, onServiceClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp) // 高度适当收紧
            .background(Color.White)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "返回",
            tint = TextPrimary,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 16.dp)
                .size(26.dp)
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onBackClick() }
        )

        Text("交易记录", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.align(Alignment.Center))

        Text(
            text = "客服中心",
            fontSize = 14.sp,
            color = TextPrimary,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp)
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onServiceClick() }
        )
    }
}

// ==========================================
// 带有丝滑平移指示器的 Tab 栏
// ==========================================
@Composable
fun RecordTabRow(selectedIndex: Int, onTabSelected: (Int) -> Unit) {
    val tabs = listOf("今日", "七日", "三十日")

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        val tabWidth = maxWidth / tabs.size
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow), label = ""
        )

        Box(modifier = Modifier.fillMaxWidth().align(Alignment.BottomStart)) {
            Box(
                modifier = Modifier.offset(x = indicatorOffset).width(tabWidth),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.width(20.dp).height(3.dp).background(BrandBlue, RoundedCornerShape(1.5.dp)))
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedIndex == index
                Box(
                    modifier = Modifier
                        .width(tabWidth)
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onTabSelected(index) }
                        .padding(bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        color = if (isSelected) BrandBlue else TextSecondary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ==========================================
// 🚀 终极形态：高级+紧凑型账单卡片
// 结合了支付宝横向排版，高度缩减至原先的4/7，自带订单和复制！
// ==========================================
@Composable
fun PremiumCompactCard(record: TransItem) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    // --- 数据格式化 ---
    val orderNo = record.create_time?.replace(Regex("[^0-9]"), "") ?: "未知" // 从时间提取单号
    val time = record.create_time ?: "--"
    val typeStr = record.trans_type_str ?: "交易"

    val rawAmount = record.post_amount ?: "0.00"
    val isPositive = !rawAmount.startsWith("-") && rawAmount != "0.00"
    val displayAmount = if (isPositive) "+$rawAmount" else rawAmount
    val amountColor = if (isPositive) AmountGreen else AmountRed

    val isSuccess = !record.success_time.isNullOrEmpty()
    val statusStr = if (isSuccess) "交易成功" else "处理中"

    val payee = if (!record.from_user_nickname.isNullOrEmpty()) record.from_user_nickname else record.to_user_nickname
    val link = if (!record.from_user_trans_code.isNullOrEmpty()) record.from_user_trans_code else record.to_user_trans_code

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp) // 极弱阴影
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp)) {

            // --- 第一层：图标 + 类型时间 + 金额状态 (横向紧凑布局) ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. 左侧圆形Icon
                Box(
                    modifier = Modifier.size(38.dp).background(BrandBlue.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "${AppIcons.Orders}", fontFamily = IconFont, fontSize = 18.sp, color = BrandBlue)
                }

                Spacer(modifier = Modifier.width(10.dp))

                // 2. 中间：类型 与 时间
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = typeStr, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = time, fontSize = 12.sp, color = TextSecondary)
                }

                // 3. 右侧：金额 与 状态
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = displayAmount, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = amountColor)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = statusStr, fontSize = 11.sp, color = if (isSuccess) TextSecondary else BrandBlue)
                }
            }

            // --- 第二层：详情展开 (订单号、用户、链接) ---
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = BgGray, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // 订单编号 (带复制)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "订单编号", fontSize = 12.sp, color = TextSecondary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = orderNo, fontSize = 12.sp, color = TextPrimary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${AppIcons.Home}", // 复制图标
                        fontFamily = IconFont, fontSize = 12.sp, color = BrandBlue,
                        modifier = Modifier.clickable {
                            clipboardManager.setText(AnnotatedString(orderNo))
                            Toast.makeText(context, "单号复制成功", Toast.LENGTH_SHORT).show()
                        }.padding(2.dp)
                    )
                }
            }

            // 相关用户
            if (!payee.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "相关用户", fontSize = 12.sp, color = TextSecondary)
                    Text(text = payee, fontSize = 12.sp, color = TextPrimary)
                }
            }

            // 转账码/链接 (带复制)
            if (!link.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "识别单号", fontSize = 12.sp, color = TextSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = link, fontSize = 12.sp, color = TextPrimary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${AppIcons.Home}", // 复制图标
                            fontFamily = IconFont, fontSize = 12.sp, color = BrandBlue,
                            modifier = Modifier.clickable {
                                clipboardManager.setText(AnnotatedString(link))
                                Toast.makeText(context, "识别码复制成功", Toast.LENGTH_SHORT).show()
                            }.padding(2.dp)
                        )
                    }
                }
            }
        }
    }
}