package com.example.myapplication.ui.record

import android.app.Activity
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.myapplication.model.CommissionItem
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.SignUtils
import com.example.myapplication.ui.AppIcons
import com.example.myapplication.ui.IconFont
import com.example.myapplication.ui.navigation.LocalNavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// --- 专属颜色定义 (加前缀防冲突) ---
private val C_BgGray = Color(0xFFF4F6F9) // 页面浅灰底色
private val C_TextPrimary = Color(0xFF1E293B) // 主文字黑色
private val C_TextSecondary = Color(0xFF94A3B8) // 次要文字灰色
private val C_BrandBlue = Color(0xFF3B82F6) // Tab选中的蓝色
private val C_BrandYellow = Color(0xFFF59E0B) // 金额的金黄色

@Composable
fun CommissionRecordScreen() {
    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val navController = LocalNavController.current

    // --- 筛选状态 ---
    var typeTabIndex by remember { mutableIntStateOf(0) }
    var timeTabIndex by remember { mutableIntStateOf(0) }

    val typeMap = mapOf(0 to "5", 1 to "6")
    val timeRangeMap = mapOf(0 to "1", 1 to "7", 2 to "30")

    // --- 列表数据状态 ---
    val listData = remember { mutableStateListOf<CommissionItem>() }
    var isLoading by remember { mutableStateOf(false) }
    var currentPage by remember { mutableIntStateOf(1) }
    var hasMoreData by remember { mutableStateOf(true) }
    val limit = 10

    // --- 加载数据逻辑 ---
    fun loadData(isRefresh: Boolean = false) {
        if (isLoading) return
        isLoading = true

        coroutineScope.launch {
            try {
                if (isRefresh) {
                    currentPage = 1
                    hasMoreData = true
                    listData.clear()
                } else {
                    delay(400)
                }

                if (!hasMoreData) {
                    isLoading = false
                    return@launch
                }

                val typeParam = typeMap[typeTabIndex] ?: "5"
                val timeRangeParam = timeRangeMap[timeTabIndex] ?: "1"

                val rawParams = mutableMapOf(
                    "type" to typeParam,
                    "time_range" to timeRangeParam,
                    "page" to currentPage.toString(),
                    "limit" to limit.toString()
                )

                val response = ApiClient.api.listCommission(SignUtils.signParams(rawParams))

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

    LaunchedEffect(typeTabIndex, timeTabIndex) {
        loadData(isRefresh = true)
    }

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

    // --- 页面布局 ---
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(C_BgGray)
        // 不加 statusBarsPadding()，完美贴顶
    ) {
        // 1. 顶部导航栏
        RecordTopBar(
            title = "返佣记录",
            onBackClick = { navController.popBackStack() },
            onServiceClick = { /* TODO 跳转客服 */ }
        )

        // 2. 一级 Tab (我的返佣 / 下级返佣)
        TypeTabRow(
            selectedIndex = typeTabIndex,
            onTabSelected = { typeTabIndex = it }
        )

        // 3. 二级 Tab (今日 / 七日 / 三十日)
        TimeTabRow(
            selectedIndex = timeTabIndex,
            onTabSelected = { timeTabIndex = it }
        )

        // 4. 列表内容区域
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp, start = 14.dp, end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(listData) { record ->
                // 全新高级紧凑型卡片
                PremiumCommissionCard(record)
            }

            // 底部加载状态
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading && listData.isNotEmpty()) {
                        Text("加载中...", fontSize = 12.sp, color = C_TextSecondary)
                    } else if (isLoading && listData.isEmpty()) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = C_BrandBlue, strokeWidth = 2.dp)
                    } else if (!hasMoreData && listData.isNotEmpty()) {
                        Text("--- 到底啦 ---", fontSize = 12.sp, color = C_TextSecondary)
                    } else if (!hasMoreData && listData.isEmpty()) {
                        Text("暂无返佣记录", fontSize = 13.sp, color = C_TextSecondary, modifier = Modifier.padding(top = 40.dp))
                    }
                }
            }
        }
    }
}

// ==========================================
// 顶部导航栏
// ==========================================
@Composable
private fun RecordTopBar(title: String, onBackClick: () -> Unit, onServiceClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(Color.White)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "返回",
            tint = C_TextPrimary,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 16.dp)
                .size(26.dp)
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onBackClick() }
        )

        Text(text = title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = C_TextPrimary, modifier = Modifier.align(Alignment.Center))

        Text(
            text = "在线客服",
            fontSize = 14.sp,
            color = C_TextPrimary,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp)
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onServiceClick() }
        )
    }
}

// ==========================================
// 一级 Tab：类型筛选
// ==========================================
@Composable
private fun TypeTabRow(selectedIndex: Int, onTabSelected: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        val tabs = listOf("我的返佣", "下级返佣")
        tabs.forEachIndexed { index, title ->
            val isSelected = selectedIndex == index
            Text(
                text = title,
                fontSize = 15.sp,
                color = if (isSelected) C_TextPrimary else C_TextSecondary,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { onTabSelected(index) }
            )
        }
    }
}

// ==========================================
// 二级 Tab：时间筛选 (带蓝色动画指示器)
// ==========================================
@Composable
private fun TimeTabRow(selectedIndex: Int, onTabSelected: (Int) -> Unit) {
    val tabs = listOf("今日", "七日", "三十日")

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 8.dp)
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
                Box(modifier = Modifier.width(20.dp).height(3.dp).background(C_BrandBlue, RoundedCornerShape(1.5.dp)))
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
                        color = if (isSelected) C_BrandBlue else C_TextSecondary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ==========================================
// 🚀 高级形态：紧凑型返佣卡片
// ==========================================
@Composable
private fun PremiumCommissionCard(item: CommissionItem) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    val orderNo = item.order_no ?: "--"
    val time = item.create_time ?: "--"
    val typeStr = item.type_str ?: "收益"
    val amount = item.money ?: "0.00"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp) // 高级极弱阴影
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp)) {

            // --- 第一层：横向信息区 ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. 左侧Icon (采用醒目的金黄色底)
                Box(
                    modifier = Modifier.size(38.dp).background(C_BrandYellow.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "${AppIcons.Distribute}", fontFamily = IconFont, fontSize = 18.sp, color = C_BrandYellow)
                }

                Spacer(modifier = Modifier.width(10.dp))

                // 2. 中间：佣金类型 与 时间
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = typeStr, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = C_TextPrimary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = time, fontSize = 12.sp, color = C_TextSecondary)
                }

                // 3. 右侧：金额 (醒目的金黄色)
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "+$amount", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = C_BrandYellow)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = "已入账", fontSize = 11.sp, color = C_TextSecondary)
                }
            }

            // --- 第二层：详情展开 (订单号) ---
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = C_BgGray, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // 订单编号 (带复制)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "关联单号", fontSize = 12.sp, color = C_TextSecondary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = orderNo, fontSize = 12.sp, color = C_TextPrimary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${AppIcons.Home}", // 占位复制图标
                        fontFamily = IconFont, fontSize = 12.sp, color = C_BrandBlue,
                        modifier = Modifier.clickable {
                            clipboardManager.setText(AnnotatedString(orderNo))
                            Toast.makeText(context, "单号复制成功", Toast.LENGTH_SHORT).show()
                        }.padding(2.dp)
                    )
                }
            }
        }
    }
}