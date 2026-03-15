package com.example.myapplication.ui.home

import android.graphics.Bitmap
import android.graphics.Color as AndroidGraphicsColor
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.R
import com.example.myapplication.ui.AppIcons
import com.example.myapplication.ui.IconFont
import com.example.myapplication.ui.navigation.LocalNavController
import com.example.myapplication.utils.AuthManager
import com.example.myapplication.utils.AppStateManager // 【新增】：引入全局状态管理器

import com.example.myapplication.model.RechargeData
import com.example.myapplication.model.TodayInfoData
import com.example.myapplication.model.UserInfoData
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.SignUtils
import com.example.myapplication.ui.orders.OrderItemCard
import com.example.myapplication.ui.orders.OrderUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

// ----------------------------------------------------------------
// 高级浅色系配色
// ----------------------------------------------------------------
object HomeColors {
    val Background = Color(0xFFF4F6F9) // 订单列表的灰蓝底色
    val HeaderSurface = Color.White    // 顶部沉浸式纯白

    val TextPrimary = Color(0xFF1E293B)
    val TextSecondary = Color(0xFF64748B)
    val BrandColor = Color(0xFF3B82F6)

    val WarningRed = Color(0xFFEF4444)
    val SuccessGreen = Color(0xFF10B981)
}

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val navController = LocalNavController.current

    var todayInfo by remember { mutableStateOf<TodayInfoData?>(null) }
    var userInfo by remember { mutableStateOf<UserInfoData?>(null) }

    var showRechargeDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var isCheckingTransfer by remember { mutableStateOf(false) }

    fun fetchUserData() {
        coroutineScope.launch {
            try {
                val response = ApiClient.api.getUserInfo(SignUtils.signParams(mutableMapOf()))
                if (response.code == 200) {
                    userInfo = response.data
                    // 【核心修改 1】：拉取到用户信息后，同步接单状态到全局管理器
                    val isReceiving = response.data?.receive_order == 1
                    AppStateManager.updateReceivingState(isReceiving)
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    LaunchedEffect(Unit) {
        fetchUserData()
        while (true) {
            try {
                val response = ApiClient.api.getTodayInfo(SignUtils.signParams(mutableMapOf()))
                if (response.code == 200) todayInfo = response.data
                else if (response.code == 401) {
                    AuthManager.logout()
                    navController.navigate("login") { popUpTo(navController.graph.id) { inclusive = true } }
                    break
                }
            } catch (e: Exception) { e.printStackTrace() }
            delay(1000)
        }
    }

    if (showRechargeDialog) RechargeDialog(currentBalance = todayInfo?.user_money ?: "0.00") { showRechargeDialog = false }
    if (showTransferDialog) TransferDialog(transCode = userInfo?.trans_code ?: "") { showTransferDialog = false }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeColors.Background)
    ) {
        // 1. 顶部一体化沉浸式白底区域
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = HomeColors.HeaderSurface,
            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
            shadowElevation = 1.5.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // 干掉 statusBarsPadding()，让组件打破强制留白，直接顶上去
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp)
            ) {
                // 欢迎语与消息按钮
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "欢迎，${userInfo?.nickname ?: "加载中..."}",
                        color = HomeColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillButton(icon = "${AppIcons.Home}", text = "官方消息") {
                            navController.navigate("notice_list") { launchSingleTop = true }
                        }
                        PillButton(icon = "${AppIcons.Profile}", text = "24H客服") {}
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 黑白拼接数据卡片
                JoinedDataCard(todayInfo = todayInfo, userInfo = userInfo, onRefreshUserInfo = { fetchUserData() })

                Spacer(modifier = Modifier.height(12.dp))

                // 四大金刚
                ActionGridSection(
                    onRechargeClick = { showRechargeDialog = true },
                    onTransferClick = {
                        if (userInfo?.trans_code.isNullOrEmpty()) {
                            Toast.makeText(context, "正在获取收款码", Toast.LENGTH_SHORT).show()
                        } else {
                            if (isCheckingTransfer) return@ActionGridSection
                            isCheckingTransfer = true
                            coroutineScope.launch {
                                try {
                                    val response = ApiClient.api.checkAllowTransfer(SignUtils.signParams(mutableMapOf()))
                                    if (response.code == 200) showTransferDialog = true
                                    else Toast.makeText(context, response.msg ?: "不可转账", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show()
                                } finally { isCheckingTransfer = false }
                            }
                        }
                    },
                    isCheckingTransfer = isCheckingTransfer
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2. 订单列表区域
        OrderCardArea(modifier = Modifier.fillMaxWidth().weight(1f))
    }
}

// ----------------------------------------------------------------
// 辅助组件：胶囊按钮
// ----------------------------------------------------------------
@Composable
private fun PillButton(icon: String, text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF1F5F9))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = icon, fontFamily = IconFont, fontSize = 11.sp, color = HomeColors.TextPrimary)
        Spacer(Modifier.width(3.dp))
        Text(text = text, color = HomeColors.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

// ----------------------------------------------------------------
// 拼接数据卡片
// ----------------------------------------------------------------
@Composable
fun JoinedDataCard(todayInfo: TodayInfoData?, userInfo: UserInfoData?, onRefreshUserInfo: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val navController = LocalNavController.current

    var isSwitching by remember { mutableStateOf(false) }
    var showNoticeDialog by remember { mutableStateOf(false) }

    // 【核心修改 2】：收集全局接单状态作为唯一真理源，不再使用单独的 localSwitchChecked
    val isAcceptingOrder by AppStateManager.isReceivingOrders.collectAsState()

    fun toggleReceiveOrderState(targetState: Int) {
        if (isSwitching) return
        isSwitching = true
        coroutineScope.launch {
            try {
                val params = mutableMapOf("receive_order" to targetState.toString())
                val response = ApiClient.api.changeReceiveOrder(SignUtils.signParams(params))

                if (response.code == 200) {
                    Toast.makeText(context, "操作成功", Toast.LENGTH_SHORT).show()
                    // 【核心修改 3】：接口修改成功，同步更新全局状态
                    AppStateManager.updateReceivingState(targetState == 1)
                    onRefreshUserInfo()
                    if (targetState == 1) navController.navigate("receive_management") { launchSingleTop = true }
                } else {
                    Toast.makeText(context, response.msg ?: "操作失败", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show()
            } finally { isSwitching = false }
        }
    }

    if (showNoticeDialog) {
        ReceiveOrderNoticeDialog(
            onCancel = { showNoticeDialog = false },
            onConfirm = { showNoticeDialog = false; toggleReceiveOrderState(1) }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 上半部分：黑卡
            Box(modifier = Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF2C2F3D), Color(0xFF161823)))).padding(horizontal = 14.dp, vertical = 12.dp)) {
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("当前余额", color = Color.White.copy(0.7f), fontSize = 11.sp)
                        Spacer(modifier = Modifier.weight(1f))
                        SuperCustomSwitch(
                            checked = isAcceptingOrder, // 【核心修改 4】：直接绑定全局状态
                            onCheckedChange = { isChecked ->
                                if (isChecked) { showNoticeDialog = true }
                                else { toggleReceiveOrderState(-1) }
                            }
                        )
                    }
                    Text(
                        text = todayInfo?.user_money ?: "0.00",
                        color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatItemVerticalDark(value = todayInfo?.user_total_money ?: "0.00", label = "总余额")
                        StatItemVerticalDark(value = "${todayInfo?.progress_order ?: 0} 单", label = "交易中")
                        StatItemVerticalDark(value = todayInfo?.user_money ?: "0.00", label = "可用余额")
                    }
                }
            }

            // 下半部分：浅灰底色返佣区
            Row(
                modifier = Modifier.fillMaxWidth().background(Color(0xFFF8FAFC)).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatItemLight(value = todayInfo?.today_total_commission ?: "0.00", label = "今日总返佣")
                Box(modifier = Modifier.width(1.dp).height(18.dp).background(Color(0xFFE2E8F0)).align(Alignment.CenterVertically))
                StatItemLight(value = todayInfo?.today_payment_commission ?: "0.00", label = "今日我的返佣")
                Box(modifier = Modifier.width(1.dp).height(18.dp).background(Color(0xFFE2E8F0)).align(Alignment.CenterVertically))
                StatItemLight(value = todayInfo?.today_sub_commission ?: "0.00", label = "今日下级返佣")
            }
        }
    }
}

// 放大版接单开关
@Composable
fun SuperCustomSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val bgColor = if (checked) HomeColors.SuccessGreen.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.15f)
    val thumbColor = if (checked) HomeColors.SuccessGreen else Color(0xFF999999)
    val text = if (checked) "接单中" else "已关闭"

    Box(
        modifier = Modifier
            .width(96.dp).height(34.dp) // 宽度加到96，高度加到34
            .background(color = bgColor, shape = RoundedCornerShape(17.dp))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        // 总宽96 - 边距4 - 滑块54 = 滑动距离38
        val thumbOffsetX by animateDpAsState(targetValue = if (checked) 38.dp else 0.dp, animationSpec = spring(stiffness = 240f), label = "thumbOffset")
        Box(
            modifier = Modifier
                .offset(x = thumbOffsetX).size(width = 54.dp, height = 30.dp) // 滑块变大
                .background(color = thumbColor, shape = RoundedCornerShape(15.dp))
                .shadow(1.dp, RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) // 字体加大
        }
    }
}

@Composable
fun StatItemVerticalDark(value: String, label: String) {
    Column {
        Text(label, color = Color.White.copy(0.6f), fontSize = 10.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun StatItemLight(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = 60.dp)) {
        Text(value, color = HomeColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, color = HomeColors.TextSecondary, fontSize = 10.sp)
    }
}

// ----------------------------------------------------------------
// 四大入口
// ----------------------------------------------------------------
@Composable
private fun ActionGridSection(onRechargeClick: () -> Unit, onTransferClick: () -> Unit, isCheckingTransfer: Boolean) {
    val navController = LocalNavController.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        ActionIconItem(icon = "${AppIcons.Home}", label = "充值", color = Color(0xFF3B82F6), onClick = onRechargeClick)
        ActionIconItem(icon = "${AppIcons.Orders}", label = if(isCheckingTransfer) "检查中" else "转账", color = Color(0xFF10B981), onClick = onTransferClick)
        ActionIconItem(icon = "${AppIcons.Distribute}", label = "收款管理", color = Color(0xFFF59E0B)) { navController.navigate("receive_management") { launchSingleTop = true } }
        ActionIconItem(icon = "${AppIcons.Profile}", label = "新手教学", color = Color(0xFF8B5CF6)) { navController.navigate("tutorial_screen") { launchSingleTop = true } }
    }
}

@Composable
fun ActionIconItem(icon: String, label: String, color: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onClick() }
    ) {
        Box(
            modifier = Modifier.size(36.dp).background(color.copy(alpha = 0.08f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, fontFamily = IconFont, color = color, fontSize = 18.sp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, color = HomeColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

// ----------------------------------------------------------------
// 订单列表 & TabBar (下划线 85% 宽度对齐)
// ----------------------------------------------------------------
@Composable
fun OrderCardArea(modifier: Modifier = Modifier) {
    var selectedIndex by remember { mutableStateOf(0) }
    // 接口参数映射：全部(0), 交易中(-1), 暂停中(3), 已取消(2)
    val currentStatusParam = when (selectedIndex) { 0 -> "0"; 1 -> "-1"; 2 -> "3"; 3 -> "2"; else -> "0" }

    Column(modifier = modifier) {
        OrderTabBar(selectedIndex = selectedIndex, onTabSelected = { selectedIndex = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp))
        Crossfade(targetState = currentStatusParam, animationSpec = tween(300), label = "list_fade") { statusParam ->
            RealOrderListPage(statusParam = statusParam)
        }
    }
}

data class TabLayoutInfo(val startX: Dp, val width: Dp)

@Composable
fun OrderTabBar(selectedIndex: Int, onTabSelected: (Int) -> Unit, modifier: Modifier = Modifier) {
    val tabs = listOf("全部订单", "交易中", "暂停中", "已取消")
    val density = LocalDensity.current
    val tabLayoutInfos = remember { mutableStateListOf<TabLayoutInfo>().apply { addAll(List(tabs.size) { TabLayoutInfo(0.dp, 0.dp) }) } }

    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedIndex == index
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = if (isSelected) 14.sp else 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) HomeColors.BrandColor else HomeColors.TextSecondary
                    ),
                    modifier = Modifier
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onTabSelected(index) }
                        .padding(vertical = 8.dp)
                        .onPlaced { coordinates ->
                            val x = with(density) { coordinates.positionInParent().x.toDp() }
                            val width = with(density) { coordinates.size.width.toDp() }
                            if (index < tabLayoutInfos.size) tabLayoutInfos[index] = TabLayoutInfo(x, width)
                        }
                )
            }
        }

        val selectedInfo = tabLayoutInfos.getOrNull(selectedIndex)
        if (selectedInfo != null && selectedInfo.width > 0.dp) {
            val targetWidth = selectedInfo.width * 0.85f
            val targetOffset = selectedInfo.startX + (selectedInfo.width * 0.075f)

            val animatedOffsetX by animateDpAsState(targetValue = targetOffset, animationSpec = spring(stiffness = 400f), label = "indicator_x")
            val animatedWidth by animateDpAsState(targetValue = targetWidth, animationSpec = spring(stiffness = 400f), label = "indicator_width")

            Box(
                modifier = Modifier
                    .offset(x = animatedOffsetX)
                    .width(animatedWidth)
                    .height(3.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(HomeColors.BrandColor)
            )
        }
    }
}

// ----------------------------------------------------------------
// 接入真实 API 的订单列表组件
// ----------------------------------------------------------------
@Composable
private fun RealOrderListPage(statusParam: String) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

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
                val response = ApiClient.api.pauseOrder(SignUtils.signParams(mutableMapOf("no" to (uiState.order.no ?: ""))))
                if (response.code == 200) {
                    Toast.makeText(context, "暂停成功!", Toast.LENGTH_SHORT).show()
                    com.example.myapplication.utils.AudioManager.stopAudio(uiState.order.order_no ?: "")
                    uiState.currentStatus = -2; uiState.currentStatusStr = "暂停中"
                } else Toast.makeText(context, response.msg ?: "暂停失败", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) { Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show() } finally { isActionLoading = false }
        }
    }

    fun performConfirmOrder(uiState: OrderUiState) {
        if (isActionLoading) return
        isActionLoading = true
        coroutineScope.launch {
            try {
                val response = ApiClient.api.comfirmOrder(SignUtils.signParams(mutableMapOf("no" to (uiState.order.no ?: ""))))
                if (response.code == 200) {
                    Toast.makeText(context, "已确认收款!", Toast.LENGTH_SHORT).show()
                    com.example.myapplication.utils.AudioManager.stopAudio(uiState.order.order_no ?: "")
                    uiState.currentStatus = 1; uiState.currentStatusStr = "已确认"
                } else Toast.makeText(context, response.msg ?: "确认失败", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) { Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show() } finally { isActionLoading = false; orderToConfirm = null }
        }
    }

    if (orderToConfirm != null) {
        AlertDialog(
            onDismissRequest = { if(!isActionLoading) orderToConfirm = null },
            title = { Text("确认收款", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = HomeColors.TextPrimary) },
            text = { Text("确定已经收到款后，点击确认", fontSize = 14.sp, color = HomeColors.TextSecondary) },
            confirmButton = { TextButton(onClick = { performConfirmOrder(orderToConfirm!!) }, enabled = !isActionLoading) { Text(if (isActionLoading) "处理中..." else "确认", color = HomeColors.BrandColor, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { orderToConfirm = null }, enabled = !isActionLoading) { Text("取消", color = HomeColors.TextSecondary) } },
            containerColor = Color.White
        )
    }

    fun loadData(isRefresh: Boolean = false) {
        if (isLoading) return
        isLoading = true
        coroutineScope.launch {
            try {
                if (isRefresh) { currentPage = 1; hasMoreData = true; orderList.clear() } else delay(800)
                if (!hasMoreData) { isLoading = false; return@launch }

                // 【核心修复】：time_range 改为 0 (查全部时间)，防止因今天没数据导致列表为空
                val response = ApiClient.api.getOrderList(SignUtils.signParams(mutableMapOf("status" to statusParam, "time_range" to "0", "page" to currentPage.toString(), "limit" to limit.toString())))

                if (response.code == 200) {
                    val list = response.data?.list ?: emptyList()
                    val now = System.currentTimeMillis()
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("GMT+08:00") }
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
                                if (createTimeMs > 0 && allowTimeMs > createTimeMs) duration = (allowTimeMs - createTimeMs) / 1000
                                val diffSeconds = (allowTimeMs - now) / 1000
                                if (diffSeconds > 0) initialRemaining = diffSeconds else {
                                    initialRemaining = 0; currentStatus = -3; currentStatusStr = "已取消"
                                    com.example.myapplication.utils.AudioManager.stopAudio(order.order_no ?: "")
                                }
                            } catch (e: Exception) { e.printStackTrace() }
                        }
                        OrderUiState(order, initialRemaining, currentStatus, currentStatusStr, duration, threshold)
                    }
                    orderList.addAll(mappedList)
                    if (list.size < limit) hasMoreData = false else currentPage++
                } else Toast.makeText(context, response.msg ?: "获取失败", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) { e.printStackTrace() } finally { isLoading = false }
        }
    }

    LaunchedEffect(statusParam) { loadData(isRefresh = true) }
    LaunchedEffect(Unit) { com.example.myapplication.utils.OrderEventBus.refreshEvent.collect { loadData(isRefresh = true) } }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            val now = System.currentTimeMillis()
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("GMT+08:00") }
            for (uiState in orderList.toList()) {
                if (uiState.currentStatus == -1 && !uiState.order.allow_time.isNullOrEmpty()) {
                    try {
                        val allowTimeMs = dateFormat.parse(uiState.order.allow_time)?.time ?: 0L
                        val diffSeconds = (allowTimeMs - now) / 1000
                        if (diffSeconds > 0) {
                            uiState.remainingTime = diffSeconds; uiState.currentStatusStr = "待确认"
                            if (diffSeconds < uiState.warningThreshold) com.example.myapplication.utils.AudioManager.requestAudioPlayback(context, uiState.order.order_no ?: "")
                        } else {
                            uiState.remainingTime = 0; uiState.currentStatus = -3; uiState.currentStatusStr = "已取消"
                            com.example.myapplication.utils.AudioManager.stopAudio(uiState.order.order_no ?: "")
                        }
                    } catch (e: Exception) { e.printStackTrace() }
                }
            }
        }
    }

    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItemsNumber = layoutInfo.totalItemsCount
            val lastVisibleItemIndex = (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1
            totalItemsNumber > 0 && lastVisibleItemIndex >= (totalItemsNumber - 2) && !isLoading && hasMoreData
        }
    }

    LaunchedEffect(shouldLoadMore) { if (shouldLoadMore) loadData(isRefresh = false) }

    LazyColumn(
        state = listState, modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(orderList, key = { it.order.no ?: it.hashCode() }) { uiState ->
            Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                OrderItemCard(uiState = uiState, onPauseClick = { onPauseOrder(uiState) }, onConfirmClick = { orderToConfirm = uiState })
            }
        }
        item {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (isLoading && orderList.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = HomeColors.TextSecondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("加载中...", fontSize = 12.sp, color = HomeColors.TextSecondary)
                    }
                } else if (isLoading && orderList.isEmpty()) {
                    CircularProgressIndicator(modifier = Modifier.padding(top = 40.dp).size(30.dp), color = HomeColors.BrandColor)
                } else if (!hasMoreData && orderList.isNotEmpty()) {
                    Text("--- 到底啦 ---", fontSize = 12.sp, color = HomeColors.TextSecondary, modifier = Modifier.padding(16.dp))
                } else if (!hasMoreData && orderList.isEmpty()) {
                    Image(
                        painter = painterResource(id = R.drawable.kuaisu), contentDescription = "暂无数据", contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp)
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------------------
// 弹窗组件
// ----------------------------------------------------------------
@Composable
fun ReceiveOrderNoticeDialog(onCancel: () -> Unit, onConfirm: () -> Unit) {
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(
            modifier = Modifier.fillMaxWidth(0.85f).wrapContentHeight(),
            shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("接单必看 避免损失", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = HomeColors.TextPrimary, modifier = Modifier.padding(top = 24.dp, bottom = 16.dp))
                Text("倒计时结束前如收到该笔转账则点击已收到按钮，如果未收到则点击未收到按钮。", fontSize = 14.sp, color = HomeColors.TextSecondary, textAlign = TextAlign.Start, modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Text("注意：如果未作出操作将扣除分数，自行承担损失。", fontSize = 13.sp, color = Color(0xFFEF4444), textAlign = TextAlign.Start, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).fillMaxWidth())
                HorizontalDivider(color = Color(0xFFF1F5F9))
                Row(modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().clickable { onCancel() }, contentAlignment = Alignment.Center) { Text("取消", fontSize = 16.sp, color = HomeColors.TextSecondary) }
                    VerticalDivider(color = Color(0xFFF1F5F9))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().clickable { onConfirm() }, contentAlignment = Alignment.Center) { Text("我知道了", fontSize = 16.sp, color = HomeColors.BrandColor, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

fun generateQrCode(text: String, size: Int): Bitmap? {
    if (text.isEmpty()) return null
    try {
        val hints = java.util.Hashtable<com.google.zxing.EncodeHintType, String>()
        hints[com.google.zxing.EncodeHintType.CHARACTER_SET] = "utf-8"
        val bitMatrix = com.google.zxing.qrcode.QRCodeWriter().encode(text, com.google.zxing.BarcodeFormat.QR_CODE, size, size, hints)
        val pixels = IntArray(size * size)
        for (y in 0 until size) for (x in 0 until size) pixels[y * size + x] = if (bitMatrix.get(x, y)) AndroidGraphicsColor.BLACK else AndroidGraphicsColor.WHITE
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
        return bitmap
    } catch (e: Exception) { return null }
}

@Composable
fun TransferDialog(transCode: String, onDismiss: () -> Unit) {
    var targetAddress by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    Dialog(onDismissRequest = { onDismiss() }) {
        Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text("资金转账", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = HomeColors.TextPrimary, modifier = Modifier.align(Alignment.Center))
                    Icon(Icons.Default.Close, "关闭", tint = HomeColors.TextSecondary, modifier = Modifier.align(Alignment.CenterEnd).clickable { onDismiss() })
                }
                Spacer(modifier = Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(HomeColors.Background).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("我的收款地址: $transCode", color = HomeColors.TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "复制", tint = HomeColors.BrandColor, modifier = Modifier.size(18.dp).clickable { clipboardManager.setText(AnnotatedString(transCode)); Toast.makeText(context, "复制成功", Toast.LENGTH_SHORT).show() })
                }
                Spacer(modifier = Modifier.height(20.dp))
                OutlinedTextField(value = targetAddress, onValueChange = { targetAddress = it }, placeholder = { Text("对方收款地址", color = HomeColors.TextSecondary, fontSize = 14.sp) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HomeColors.BrandColor, unfocusedBorderColor = Color(0xFFE2E8F0)), modifier = Modifier.fillMaxWidth().height(52.dp))
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(value = amount, onValueChange = { amount = it }, placeholder = { Text("转账金额", color = HomeColors.TextSecondary, fontSize = 14.sp) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HomeColors.BrandColor, unfocusedBorderColor = Color(0xFFE2E8F0)), modifier = Modifier.fillMaxWidth().height(52.dp))
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(value = password, onValueChange = { password = it }, placeholder = { Text("交易密码", color = HomeColors.TextSecondary, fontSize = 14.sp) }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HomeColors.BrandColor, unfocusedBorderColor = Color(0xFFE2E8F0)), modifier = Modifier.fillMaxWidth().height(52.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text("密码输错3次冻结24小时", color = Color(0xFFEF4444), fontSize = 11.sp, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        if (isLoading) return@Button
                        if (targetAddress.isEmpty() || amount.isEmpty() || password.isEmpty()) { Toast.makeText(context, "请填写完整信息", Toast.LENGTH_SHORT).show(); return@Button }
                        isLoading = true
                        coroutineScope.launch {
                            try {
                                val response = ApiClient.api.transferMoney(SignUtils.signParams(mutableMapOf("amount" to amount, "trans_code" to targetAddress, "trans_pass" to password)))
                                if (response.code == 200) { Toast.makeText(context, "转账成功", Toast.LENGTH_SHORT).show(); onDismiss() } else Toast.makeText(context, response.msg ?: "转账失败", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) { Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show() } finally { isLoading = false }
                        }
                    },
                    enabled = !isLoading, colors = ButtonDefaults.buttonColors(containerColor = HomeColors.BrandColor, contentColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { if (isLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp) else Text("确认转账", fontSize = 15.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun RechargeDialog(currentBalance: String, onDismiss: () -> Unit) {
    var step by remember { mutableIntStateOf(1) }
    var amount by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var rechargeResult by remember { mutableStateOf<RechargeData?>(null) }
    var balanceWhenSubmitted by remember { mutableStateOf<String?>(null) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(currentBalance) {
        if (step == 2 && balanceWhenSubmitted != null && currentBalance != balanceWhenSubmitted) {
            Toast.makeText(context, "充值已到账！", Toast.LENGTH_SHORT).show()
            onDismiss()
        }
    }

    Dialog(onDismissRequest = { onDismiss() }) {
        Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text("余额充值", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = HomeColors.TextPrimary, modifier = Modifier.align(Alignment.Center))
                    Icon(Icons.Default.Close, "关闭", tint = HomeColors.TextSecondary, modifier = Modifier.align(Alignment.CenterEnd).clickable { onDismiss() })
                }
                Spacer(modifier = Modifier.height(30.dp))
                if (step == 1) {
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, placeholder = { Text("输入充值金额 (元)", color = HomeColors.TextSecondary, fontSize = 14.sp) }, trailingIcon = { Text("¥", color = HomeColors.BrandColor, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end=10.dp)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HomeColors.BrandColor, unfocusedBorderColor = Color(0xFFE2E8F0)), modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            if (isLoading) return@Button
                            if (amount.isEmpty()) { Toast.makeText(context, "请输入金额", Toast.LENGTH_SHORT).show(); return@Button }
                            isLoading = true
                            coroutineScope.launch {
                                try {
                                    val response = ApiClient.api.recharge(SignUtils.signParams(mutableMapOf("amount" to amount)))
                                    if (response.code == 200 && response.data != null) {
                                        rechargeResult = response.data; balanceWhenSubmitted = currentBalance
                                        val address = response.data.usdt_address ?: ""
                                        if (address.isNotEmpty()) qrBitmap = generateQrCode(address, 400)
                                        step = 2
                                    } else Toast.makeText(context, response.msg ?: "提交失败", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) { Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show() } finally { isLoading = false }
                            }
                        },
                        enabled = !isLoading, colors = ButtonDefaults.buttonColors(containerColor = HomeColors.BrandColor, contentColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { if (isLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp) else Text("获取充值地址", fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                } else {
                    Text(text = "订单金额: ${rechargeResult?.usdt_amount ?: "0.00"} 元", color = HomeColors.BrandColor, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(20.dp))
                    if (qrBitmap != null) Image(bitmap = qrBitmap!!.asImageBitmap(), "二维码", modifier = Modifier.size(160.dp)) else Box(modifier = Modifier.size(160.dp).background(Color(0xFFEEEEEE), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) { Text("暂无二维码", color = Color.Gray) }
                    Spacer(modifier = Modifier.height(20.dp))
                    Text("请扫码或复制链接后进行充值", color = HomeColors.TextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            val address = rechargeResult?.usdt_address ?: ""
                            if (address.isNotEmpty()) { clipboardManager.setText(AnnotatedString(address)); Toast.makeText(context, "地址已复制", Toast.LENGTH_SHORT).show() } else Toast.makeText(context, "暂无地址", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HomeColors.BrandColor, contentColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("复制充值地址", fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}