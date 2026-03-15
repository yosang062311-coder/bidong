package com.example.myapplication.ui.distribute

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import com.example.myapplication.ui.AppIcons
import com.example.myapplication.ui.IconFont
// 新增导入 NavController
import com.example.myapplication.ui.navigation.LocalNavController

// 网络请求依赖
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.SignUtils
import com.example.myapplication.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ----------------------------------------------------------------
// 颜色定义
// ----------------------------------------------------------------
val DarkRedBgStart = Color(0xFF3E0000)
val DarkRedBgEnd = Color(0xFF8B1A1A)
val GoldText = Color(0xFFFFD700)
val LabelTextRed = Color(0xFFE57373)
val ButtonBlue = Color(0xFF3B82F6)
val ButtonYellow = Color(0xFFF59E0B)
val SelectedBlue = Color(0xFF3B82F6)
val TextGray = Color(0xFF94A3B8)
val TextLabelGray = Color(0xFF64748B)
val TextContentBlack = Color(0xFF1E293B)
val ListBgColor = Color(0xFFF4F6F9)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DistributeScreen() {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val view = LocalView.current
    // 【新增】：获取导航控制器
    val navController = LocalNavController.current

    // UI 交互状态
    var selectedTab by remember { mutableIntStateOf(0) }
    var showMemberSheet by remember { mutableStateOf(false) }
    var showInviteDialog by remember { mutableStateOf(false) }

    // API 业务数据状态
    var commissionInfo by remember { mutableStateOf<CommissionInfoData?>(null) }
    var userInfo by remember { mutableStateOf<UserInfoData?>(null) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        coroutineScope.launch {
            try {
                val resCommission = ApiClient.api.getCommissionInfo(SignUtils.signParams(mutableMapOf()))
                if (resCommission.code == 200) {
                    commissionInfo = resCommission.data
                }
                val resUser = ApiClient.api.getUserInfo(SignUtils.signParams(mutableMapOf()))
                if (resUser.code == 200) {
                    userInfo = resUser.data
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = Brush.verticalGradient(colors = listOf(DarkRedBgStart, DarkRedBgEnd)))
            .statusBarsPadding() // 👈 【核心修复】：加上这句话，避开状态栏文字
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // 头部红色区域内容
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // 1. 顶部总金额 (传入跳转事件)
                TopTotalSection(
                    totalCommission = commissionInfo?.total_commission ?: "0.000",
                    onDetailClick = { navController.navigate("commission_record") } // 【核心修改】：点击跳转
                )

                // 2. 小计金额
                SubTotalSection(
                    myCommission = commissionInfo?.payment_commission ?: "0.000",
                    subCommission = commissionInfo?.sub_commission ?: "0.000"
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 3. 费率表格
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .heightIn(max = 150.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    RateTableSection()
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 4. 按钮区域
                ActionButtonsSection(
                    onMemberClick = { showMemberSheet = true },
                    onInviteClick = { showInviteDialog = true }
                )

                Spacer(modifier = Modifier.height(6.dp))
            }

            // 5. 下半部分 (白色圆角区域)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(ListBgColor)
            ) {
                AnimatedBottomTabSection(
                    selectedIndex = selectedTab,
                    onTabSelected = { selectedTab = it }
                )

                // 列表区域
                CommissionListSection(currentTab = selectedTab)
            }
        }
    }

    // --- 底部弹窗 ModalBottomSheet (下级会员) ---
    if (showMemberSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMemberSheet = false },
            sheetState = sheetState,
            containerColor = ListBgColor,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            dragHandle = { BottomSheetDefaults.DragHandle(color = Color(0xFFDDDDDD), width = 40.dp, height = 4.dp) }
        ) {
            MemberSheetContent()
        }
    }

    // --- 中间弹窗 Dialog (我的邀请码) ---
    if (showInviteDialog) {
        InvitationCodeDialog(
            inviteCode = userInfo?.invite_code ?: "获取中...",
            appUrl = "https://vue.pppay24.com",
            onDismiss = { showInviteDialog = false }
        )
    }
}

// ==================================================================================
//  顶部金额区域组件
// ==================================================================================
@Composable
fun TopTotalSection(totalCommission: String, onDetailClick: () -> Unit) { // 【新增】：接收点击事件
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 0.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "返佣总金额:", color = LabelTextRed, fontSize = 13.sp)
            Text(
                text = "返佣明细",
                color = LabelTextRed,
                fontSize = 13.sp,
                modifier = Modifier.clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { onDetailClick() } // 【绑定点击】
            )
        }
        Text(
            text = totalCommission,
            color = GoldText,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )
    }
}

@Composable
fun SubTotalSection(myCommission: String, subCommission: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = "我的返佣金额:", color = LabelTextRed, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = myCommission, color = GoldText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = "下级返佣金额:", color = LabelTextRed, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subCommission, color = GoldText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ==================================================================================
//  费率表格区
// ==================================================================================
@Composable
fun RateTableSection() {
    Column {
        RateGroup("支付宝收款码", "0.01%", "0.03%", "0.02%", "0.01%")
        Spacer(modifier = Modifier.height(10.dp))
        RateGroup("微信收款码", "0.01%", "0.03%", "0.02%", "0.01%")
        Spacer(modifier = Modifier.height(10.dp))
        RateGroup("银行卡", "0.01%", "0.03%", "0.02%", "0.01%")
        Spacer(modifier = Modifier.height(10.dp))
        RateGroup("云闪付收款码", "0.01%", "0.03%", "0.02%", "0.01%")
    }
}

@Composable
fun RateGroup(title: String, label: String, v1: String, v2: String, v3: String) {
    Column {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Text(text = "$title:", color = LabelTextRed, fontSize = 13.sp, modifier = Modifier.weight(1.4f))
            Text(text = "一级返佣:", color = LabelTextRed, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text(text = "二级返佣:", color = LabelTextRed, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text(text = "三级返佣:", color = LabelTextRed, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(text = label, color = GoldText, fontSize = 15.sp, modifier = Modifier.weight(1.4f), fontWeight = FontWeight.Medium)
            Text(text = v1, color = GoldText, fontSize = 15.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text(text = v2, color = GoldText, fontSize = 15.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text(text = v3, color = GoldText, fontSize = 15.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        }
    }
}

// ==================================================================================
//  操作按钮与 Tab 区
// ==================================================================================
@Composable
fun ActionButtonsSection(onMemberClick: () -> Unit, onInviteClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onMemberClick,
            colors = ButtonDefaults.buttonColors(containerColor = ButtonBlue),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).height(44.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            IconTextButtonContent(icon = "${AppIcons.Profile}", text = "下级会员", textColor = Color.White)
        }

        Button(
            onClick = onInviteClick,
            colors = ButtonDefaults.buttonColors(containerColor = ButtonYellow),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).height(44.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            IconTextButtonContent(icon = "${AppIcons.Distribute}", text = "我的邀请码", textColor = Color.White)
        }
    }
}

@Composable
fun IconTextButtonContent(icon: String, text: String, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Text(text = icon, fontFamily = IconFont, fontSize = 18.sp, color = textColor)
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = text, fontSize = 14.sp, color = textColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun AnimatedBottomTabSection(selectedIndex: Int, onTabSelected: (Int) -> Unit) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().background(Color.White)
    ) {
        val tabWidth = maxWidth / 2
        val indicatorOffset by animateDpAsState(
            targetValue = if (selectedIndex == 0) 0.dp else tabWidth,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow), label = ""
        )
        // 下划线
        Box(
            modifier = Modifier.offset(x = indicatorOffset).width(tabWidth).align(Alignment.BottomStart),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.width(36.dp).height(3.dp).background(SelectedBlue, RoundedCornerShape(1.5.dp)))
        }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp)) {
            Box(modifier = Modifier.weight(1f).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onTabSelected(0) }, contentAlignment = Alignment.Center) {
                Text(text = "我的返佣", color = if (selectedIndex == 0) SelectedBlue else TextLabelGray, fontSize = 15.sp, fontWeight = if (selectedIndex == 0) FontWeight.Bold else FontWeight.Normal)
            }
            Box(modifier = Modifier.weight(1f).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onTabSelected(1) }, contentAlignment = Alignment.Center) {
                Text(text = "下级返佣", color = if (selectedIndex == 1) SelectedBlue else TextLabelGray, fontSize = 15.sp, fontWeight = if (selectedIndex == 1) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

// ==================================================================================
//  动态返佣列表组件
// ==================================================================================
@Composable
fun CommissionListSection(currentTab: Int) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val listData = remember { mutableStateListOf<CommissionItem>() }
    var isLoading by remember { mutableStateOf(false) }
    var currentPage by remember { mutableIntStateOf(1) }
    var hasMoreData by remember { mutableStateOf(true) }
    val limit = 10

    val typeParam = if (currentTab == 0) "5" else "6"

    fun loadData(isRefresh: Boolean = false) {
        if (isLoading) return
        isLoading = true

        coroutineScope.launch {
            try {
                if (isRefresh) {
                    currentPage = 1; hasMoreData = true; listData.clear()
                } else { delay(800) }

                if (!hasMoreData) { isLoading = false; return@launch }

                val rawParams = mutableMapOf("type" to typeParam, "time_range" to "7", "page" to currentPage.toString(), "limit" to limit.toString())
                val response = ApiClient.api.listCommission(SignUtils.signParams(rawParams))

                if (response.code == 200) {
                    val list = response.data?.list ?: emptyList()
                    listData.addAll(list)
                    if (list.size < limit) hasMoreData = false else currentPage++
                } else {
                    Toast.makeText(context, response.msg ?: "获取失败", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) { e.printStackTrace() } finally { isLoading = false }
        }
    }

    LaunchedEffect(currentTab) { loadData(isRefresh = true) }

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
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 90.dp, start = 14.dp, end = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp) // 卡片间距
    ) {
        items(listData) { item ->
            CommissionItemCard(item)
        }

        item {
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                if (isLoading && listData.isNotEmpty()) {
                    Text("加载中...", fontSize = 12.sp, color = TextGray)
                } else if (isLoading && listData.isEmpty()) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = SelectedBlue, strokeWidth = 2.dp)
                } else if (!hasMoreData && listData.isNotEmpty()) {
                    Text("--- 到底啦 ---", fontSize = 12.sp, color = TextGray)
                } else if (!hasMoreData && listData.isEmpty()) {
                    Text("暂无返佣记录", fontSize = 13.sp, color = TextGray, modifier = Modifier.padding(top = 40.dp))
                }
            }
        }
    }
}

// 高级版的返佣卡片
@Composable
fun CommissionItemCard(item: CommissionItem) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(0.5.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "单号：", fontSize = 12.sp, color = TextLabelGray)
                Text(text = item.order_no ?: "未知", fontSize = 12.sp, color = TextContentBlack, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier.clickable {
                        clipboardManager.setText(AnnotatedString(item.order_no ?: ""))
                        Toast.makeText(context, "复制成功", Toast.LENGTH_SHORT).show()
                    }.padding(4.dp)
                ) {
                    Text(text = "${AppIcons.Home}", fontFamily = IconFont, fontSize = 14.sp, color = TextGray)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(text = "返佣", color = TextLabelGray, fontSize = 12.sp, modifier = Modifier.padding(bottom = 2.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.money ?: "0.00",
                    fontSize = 22.sp,
                    color = ButtonYellow,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "类型：", fontSize = 11.sp, color = TextLabelGray)
                    Text(text = item.type_str ?: "", fontSize = 11.sp, color = TextContentBlack)
                }
                Text(text = item.create_time ?: "", fontSize = 11.sp, color = TextGray)
            }
        }
    }
}

// ==================================================================================
//  下级会员弹窗
// ==================================================================================
@Composable
fun MemberSheetContent() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val listData = remember { mutableStateListOf<SubUserItem>() }
    var totalUsers by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var currentPage by remember { mutableIntStateOf(1) }
    var hasMoreData by remember { mutableStateOf(true) }
    val limit = 10

    fun loadData(isRefresh: Boolean = false) {
        if (isLoading) return
        isLoading = true

        coroutineScope.launch {
            try {
                if (isRefresh) { currentPage = 1; hasMoreData = true; listData.clear() } else { delay(800) }
                if (!hasMoreData) { isLoading = false; return@launch }

                val rawParams = mutableMapOf("time_range" to "30", "page" to currentPage.toString(), "limit" to limit.toString())
                val response = ApiClient.api.listSubUser(SignUtils.signParams(rawParams))

                if (response.code == 200) {
                    val resData = response.data as? SubUserListData
                    val list = resData?.list ?: emptyList()
                    totalUsers = resData?.total ?: 0

                    listData.addAll(list)
                    if (list.size < limit) hasMoreData = false else currentPage++
                } else {
                    Toast.makeText(context, response.msg ?: "获取下级失败", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) { e.printStackTrace() } finally { isLoading = false }
        }
    }

    LaunchedEffect(Unit) { loadData(isRefresh = true) }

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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.58f)
            .padding(horizontal = 16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(4.dp).height(16.dp).background(ButtonYellow, RoundedCornerShape(2.dp)))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "我的下级代理人数：$totalUsers 人", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextContentBlack)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            items(listData) { agent ->
                MemberItemCard(agent)
            }
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    if (isLoading && listData.isNotEmpty()) {
                        Text("加载中...", fontSize = 12.sp, color = TextGray)
                    } else if (isLoading && listData.isEmpty()) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = SelectedBlue, strokeWidth = 2.dp)
                    } else if (!hasMoreData && listData.isNotEmpty()) {
                        Text("--- 到底啦 ---", fontSize = 12.sp, color = TextGray)
                    } else if (!hasMoreData && listData.isEmpty()) {
                        Text("暂无下级代理", fontSize = 13.sp, color = TextGray, modifier = Modifier.padding(top = 40.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun MemberItemCard(agent: SubUserItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(0.5.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(text = "用户名：", fontSize = 12.sp, color = TextLabelGray)
                    Text(text = agent.username ?: "", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextContentBlack, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(text = agent.create_time ?: "", fontSize = 11.sp, color = TextGray)
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(text = "返佣总额", fontSize = 11.sp, color = TextLabelGray)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = agent.total_commission ?: "0.00", fontSize = 16.sp, color = ButtonYellow, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "返佣笔数", fontSize = 11.sp, color = TextLabelGray)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "${agent.total_order ?: 0}", fontSize = 16.sp, color = TextContentBlack, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==================================================================================
//  我的邀请码弹窗组件
// ==================================================================================
@Composable
fun InvitationCodeDialog(inviteCode: String, appUrl: String, onDismiss: () -> Unit) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text("我的邀请码", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextContentBlack, modifier = Modifier.align(Alignment.Center))
                Icon(imageVector = Icons.Default.Close, contentDescription = "关闭", tint = TextGray, modifier = Modifier.align(Alignment.CenterEnd).clickable { onDismiss() })
            }

            Spacer(modifier = Modifier.height(28.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = "推广 APP 链接", fontSize = 13.sp, color = TextLabelGray, modifier = Modifier.padding(bottom = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(ListBgColor).padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = appUrl, fontSize = 14.sp, color = TextContentBlack, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "复制", color = ButtonBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            clipboardManager.setText(AnnotatedString(appUrl))
                            Toast.makeText(context, "链接复制成功", Toast.LENGTH_SHORT).show()
                        }.padding(start = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = "专属邀请码", fontSize = 13.sp, color = TextLabelGray, modifier = Modifier.padding(bottom = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(ListBgColor).padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = inviteCode, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ButtonYellow, modifier = Modifier.weight(1f))
                    Text(
                        text = "复制", color = ButtonBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            clipboardManager.setText(AnnotatedString(inviteCode))
                            Toast.makeText(context, "邀请码复制成功", Toast.LENGTH_SHORT).show()
                        }.padding(start = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = ButtonBlue),
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("确定", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}