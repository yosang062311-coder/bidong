package com.example.myapplication.ui.orders

import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.model.OrderItem
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.SignUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// ==========================================
// 1. 配置与枚举
// ==========================================
object OrderColors {
    val TextPrimary = Color(0xFF1E293B)
    val TextSecondary = Color(0xFF64748B)
    val BlueSelected = Color(0xFF3B82F6)
    val BgGray = Color(0xFFF1F5F9)
}

data class TabItem(val name: String, val value: Int)

class OrderUiState(
    val order: OrderItem,
    remainingTimeInit: Long = 0L,
    statusInit: Int = order.status ?: 0,
    statusStrInit: String = order.status_str ?: "未知状态",
    val maxDuration: Long = 120L,
    val warningThreshold: Long = 120L
) {
    var remainingTime by mutableStateOf(remainingTimeInit)
    var currentStatus by mutableStateOf(statusInit)
    var currentStatusStr by mutableStateOf(statusStrInit)
}

// ==========================================
// 2. 主页面
// ==========================================
@Composable
fun OrdersScreen() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var statusFilterIndex by remember { mutableIntStateOf(3) }
    var timeFilterIndex by remember { mutableIntStateOf(3) }

    val statusTabs = listOf(
        TabItem("确认", 1),
        TabItem("取消", 2),
        TabItem("暂停", 3),
        TabItem("全部", 0)
    )
    val dateTabs = listOf(
        TabItem("今日", 1),
        TabItem("本周", 7),
        TabItem("本月", 30),
        TabItem("全部", 0)
    )

    val orderList = remember { mutableStateListOf<OrderUiState>() }
    var isLoading by remember { mutableStateOf(false) }
    var currentPage by remember { mutableIntStateOf(1) }
    var hasMoreData by remember { mutableStateOf(true) }
    val limit = 10

    var orderToConfirm by remember { mutableStateOf<OrderUiState?>(null) }
    var isActionLoading by remember { mutableStateOf(false) }

    fun onPauseOrder(uiState: OrderUiState) {
        if (isActionLoading) return
        isActionLoading = true
        coroutineScope.launch {
            try {
                val rawParams = mutableMapOf("no" to (uiState.order.no ?: ""))
                val signedParams = SignUtils.signParams(rawParams)
                val response = ApiClient.api.pauseOrder(signedParams)
                if (response.code == 200) {
                    Toast.makeText(context, "暂停成功!", Toast.LENGTH_SHORT).show()
                    com.example.myapplication.utils.AudioManager.stopAudio(uiState.order.order_no ?: "")
                    uiState.currentStatus = -2
                    uiState.currentStatusStr = "暂停中"
                } else {
                    Toast.makeText(context, response.msg ?: "暂停失败", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "网络错误，请重试", Toast.LENGTH_SHORT).show()
            } finally {
                isActionLoading = false
            }
        }
    }

    fun performConfirmOrder(uiState: OrderUiState) {
        if (isActionLoading) return
        isActionLoading = true
        coroutineScope.launch {
            try {
                val rawParams = mutableMapOf("no" to (uiState.order.no ?: ""))
                val signedParams = SignUtils.signParams(rawParams)
                val response = ApiClient.api.comfirmOrder(signedParams)
                if (response.code == 200) {
                    Toast.makeText(context, response.msg ?: "已确认收款!", Toast.LENGTH_SHORT).show()
                    com.example.myapplication.utils.AudioManager.stopAudio(uiState.order.order_no ?: "")
                    uiState.currentStatus = 1
                    uiState.currentStatusStr = "已确认"
                } else {
                    Toast.makeText(context, response.msg ?: "确认失败", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "网络错误，请重试", Toast.LENGTH_SHORT).show()
            } finally {
                isActionLoading = false
                orderToConfirm = null
            }
        }
    }

    if (orderToConfirm != null) {
        AlertDialog(
            onDismissRequest = { if(!isActionLoading) orderToConfirm = null },
            title = { Text(text = "确认收款", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = OrderColors.TextPrimary) },
            text = { Text("确定已经收到款后，点击确认", fontSize = 14.sp, color = OrderColors.TextSecondary) },
            confirmButton = {
                TextButton(onClick = { performConfirmOrder(orderToConfirm!!) }, enabled = !isActionLoading) {
                    Text(if (isActionLoading) "处理中..." else "确认", color = OrderColors.BlueSelected, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToConfirm = null }, enabled = !isActionLoading) {
                    Text("取消", color = OrderColors.TextSecondary)
                }
            },
            containerColor = Color.White
        )
    }

    fun loadData(isRefresh: Boolean = false) {
        if (isLoading) return
        isLoading = true

        coroutineScope.launch {
            try {
                if (isRefresh) {
                    currentPage = 1
                    hasMoreData = true
                    orderList.clear()
                } else {
                    delay(1200)
                }

                if (!hasMoreData) {
                    isLoading = false
                    return@launch
                }

                val rawParams = mutableMapOf(
                    "status" to statusTabs[statusFilterIndex].value.toString(),
                    "time_range" to dateTabs[timeFilterIndex].value.toString(),
                    "page" to currentPage.toString(),
                    "limit" to limit.toString()
                )
                val signedParams = SignUtils.signParams(rawParams)
                val response = ApiClient.api.getOrderList(signedParams)

                if (response.code == 200) {
                    val list = response.data?.list ?: emptyList()
                    val now = System.currentTimeMillis()

                    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).apply {
                        timeZone = TimeZone.getTimeZone("GMT+08:00")
                    }

                    val mappedList = list.map { order ->
                        var initialRemaining = 0L
                        var currentStatus = order.status ?: 0
                        var currentStatusStr = order.status_str ?: "未知状态"
                        var duration = 120L
                        val threshold = 120L

                        if (currentStatus == -1) currentStatusStr = "待确认"
                        else if (currentStatus == -3) currentStatusStr = "已取消"
                        else if (currentStatus == 1) currentStatusStr = "已确认"
                        else if (currentStatus == -2) currentStatusStr = "暂停"

                        if (currentStatus == -1 && !order.allow_time.isNullOrEmpty()) {
                            try {
                                val allowTimeMs = dateFormat.parse(order.allow_time)?.time ?: 0L
                                val createTimeMs = if (!order.create_time.isNullOrEmpty()) dateFormat.parse(order.create_time)?.time ?: 0L else 0L

                                if (createTimeMs > 0 && allowTimeMs > createTimeMs) {
                                    duration = (allowTimeMs - createTimeMs) / 1000
                                }

                                val diffSeconds = (allowTimeMs - now) / 1000
                                if (diffSeconds > 0) {
                                    initialRemaining = diffSeconds
                                } else {
                                    initialRemaining = 0
                                    currentStatus = -3
                                    currentStatusStr = "已取消"
                                    com.example.myapplication.utils.AudioManager.stopAudio(order.order_no ?: "")
                                }
                            } catch (e: Exception) { e.printStackTrace() }
                        }

                        OrderUiState(order, initialRemaining, currentStatus, currentStatusStr, duration, threshold)
                    }

                    orderList.addAll(mappedList)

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
                Toast.makeText(context, "网络错误，请稍后重试", Toast.LENGTH_SHORT).show()
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(statusFilterIndex, timeFilterIndex) {
        loadData(isRefresh = true)
    }

    LaunchedEffect(Unit) {
        com.example.myapplication.utils.OrderEventBus.refreshEvent.collect {
            loadData(isRefresh = true)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            val now = System.currentTimeMillis()
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).apply {
                timeZone = TimeZone.getTimeZone("GMT+08:00")
            }

            for (uiState in orderList.toList()) {
                if (uiState.currentStatus == -1 && !uiState.order.allow_time.isNullOrEmpty()) {
                    try {
                        val allowTimeMs = dateFormat.parse(uiState.order.allow_time)?.time ?: 0L
                        val diffSeconds = (allowTimeMs - now) / 1000
                        if (diffSeconds > 0) {
                            uiState.remainingTime = diffSeconds
                            uiState.currentStatusStr = "待确认"

                            if (diffSeconds < uiState.warningThreshold) {
                                com.example.myapplication.utils.AudioManager.requestAudioPlayback(
                                    context = context,
                                    orderNo = uiState.order.order_no ?: ""
                                )
                            }

                        } else {
                            uiState.remainingTime = 0
                            uiState.currentStatus = -3
                            uiState.currentStatusStr = "已取消"
                            com.example.myapplication.utils.AudioManager.stopAudio(uiState.order.order_no ?: "")
                        }
                    } catch (e: Exception) { e.printStackTrace() }
                }
            }
        }
    }

    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "订单管理",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = OrderColors.TextPrimary,
                    modifier = Modifier.align(Alignment.Center)
                )
                Text(
                    text = "在线客服",
                    fontSize = 14.sp,
                    color = OrderColors.TextPrimary,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(OrderColors.BgGray)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(bottom = 8.dp)
            ) {
                AnimatedTabRow(
                    options = statusTabs.map { it.name },
                    selectedIndex = statusFilterIndex,
                    onSelect = { statusFilterIndex = it }
                )
                Spacer(modifier = Modifier.height(12.dp))
                AnimatedTabRow(
                    options = dateTabs.map { it.name },
                    selectedIndex = timeFilterIndex,
                    onSelect = { timeFilterIndex = it }
                )
            }

            OrderPagedList(
                orders = orderList,
                isLoading = isLoading,
                hasMore = hasMoreData,
                onLoadMore = { loadData(isRefresh = false) },
                onPauseClick = { uiState -> onPauseOrder(uiState) },
                onConfirmClick = { uiState -> orderToConfirm = uiState }
            )
        }
    }
}

// ==========================================
// 3. 支持分页的列表组件
// ==========================================
@Composable
fun OrderPagedList(
    orders: List<OrderUiState>,
    isLoading: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    onPauseClick: (OrderUiState) -> Unit,
    onConfirmClick: (OrderUiState) -> Unit
) {
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItemsNumber = layoutInfo.totalItemsCount
            val lastVisibleItemIndex = (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1
            totalItemsNumber > 0 && lastVisibleItemIndex >= (totalItemsNumber - 2) && !isLoading && hasMore
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp), // 留出呼吸感间距
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(orders, key = { it.order.no ?: it.hashCode() }) { uiState ->
            // 这里直接引用独立组件里最好看的那个 OrderItemCard ！
            OrderItemCard(
                uiState = uiState,
                onPauseClick = { onPauseClick(uiState) },
                onConfirmClick = { onConfirmClick(uiState) }
            )
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading && orders.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = OrderColors.TextSecondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("努力加载中...", fontSize = 12.sp, color = OrderColors.TextSecondary)
                    }
                } else if (isLoading && orders.isEmpty()) {
                    CircularProgressIndicator(modifier = Modifier.padding(top = 40.dp).size(30.dp), color = OrderColors.BlueSelected)
                } else if (!hasMore && orders.isNotEmpty()) {
                    Text("--- 没有更多订单了 ---", fontSize = 12.sp, color = Color(0xFF94A3B8))
                } else if (!hasMore && orders.isEmpty()) {
                    Text("暂无数据", fontSize = 14.sp, color = Color(0xFF94A3B8), modifier = Modifier.padding(top = 40.dp))
                }
            }
        }
    }
}

// ==========================================
// 4. 动画 Tab 组件
// ==========================================
@Composable
fun AnimatedTabRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth()
    ) {
        val tabWidth = maxWidth / options.size
        val indicatorWidth = 24.dp
        val indicatorTargetOffset = (tabWidth * selectedIndex) + (tabWidth / 2) - (indicatorWidth / 2)

        val animatedOffset by animateDpAsState(
            targetValue = indicatorTargetOffset,
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
            label = "indicator"
        )

        Column {
            Row(modifier = Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, text ->
                    Box(
                        modifier = Modifier
                            .width(tabWidth)
                            .height(36.dp)
                            .noRippleClickable { onSelect(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = text,
                            fontSize = 14.sp,
                            color = if (selectedIndex == index) OrderColors.BlueSelected else OrderColors.TextSecondary,
                            fontWeight = if (selectedIndex == index) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = animatedOffset)
                        .width(indicatorWidth)
                        .height(3.dp)
                        .background(OrderColors.BlueSelected, RoundedCornerShape(1.5.dp))
                )
            }
        }
    }
}

fun Modifier.noRippleClickable(onClick: () -> Unit): Modifier = composed {
    clickable(
        indication = null,
        interactionSource = remember { MutableInteractionSource() }
    ) {
        onClick()
    }
}