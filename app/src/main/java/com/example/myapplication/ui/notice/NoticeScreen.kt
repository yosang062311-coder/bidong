package com.example.myapplication.ui.notice

import android.text.TextUtils
import android.widget.TextView
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat
import androidx.navigation.NavController
import com.example.myapplication.model.NoticeItem
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.SignUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// 页面专属配色
private val BgGray = Color(0xFFF4F6F9)
private val TextPrimary = Color(0xFF1E293B)
private val TextSecondary = Color(0xFF64748B)
private val AccentRed = Color(0xFFEF4444)

@Composable
fun NoticeScreen(navController: NavController) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // 列表数据与分页状态
    val listData = remember { mutableStateListOf<NoticeItem>() }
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
                } else {
                    delay(500) // 触底加载增加微小延迟，体验更好
                }

                if (!hasMoreData) {
                    isLoading = false
                    return@launch
                }

                val rawParams = mutableMapOf(
                    "page" to currentPage.toString(),
                    "limit" to limit.toString()
                )
                val response = ApiClient.api.getNoticeList(SignUtils.signParams(rawParams))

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

    // 初始加载
    LaunchedEffect(Unit) {
        loadData(isRefresh = true)
    }

    // 滚动状态监听 (触底加载更多)
    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItemsNumber = layoutInfo.totalItemsCount
            val lastVisibleItemIndex = (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1
            totalItemsNumber > 0 && lastVisibleItemIndex >= (totalItemsNumber - 2) && !isLoading && hasMoreData
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) loadData(isRefresh = false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgGray)
    ) {
        // ==========================================
        // 1. 自定义顶部导航栏 (白底，防状态栏遮挡)
        // ==========================================
        Surface(
            color = Color.White,
            shadowElevation = 0.5.dp, // 极浅的阴影分割线
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding() // ✨ 沉浸式防遮挡核心
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 返回按钮
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "返回",
                    tint = TextPrimary,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable { navController.popBackStack() }
                )

                // 标题
                Text(
                    text = "官方消息",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                // 右侧操作
                Text(
                    text = "在线客服",
                    fontSize = 14.sp,
                    color = TextPrimary,
                    modifier = Modifier.clickable {
                        Toast.makeText(context, "跳转客服...", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        // ==========================================
        // 2. 消息列表区
        // ==========================================
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp), // 列表边缘留白
            verticalArrangement = Arrangement.spacedBy(12.dp) // 卡片间距
        ) {
            items(listData, key = { it.no ?: it.hashCode() }) { item ->
                NoticeItemCard(item)
            }

            // 底部加载状态指示器
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading && listData.isNotEmpty()) {
                        Text("加载中...", fontSize = 12.sp, color = TextSecondary)
                    } else if (isLoading && listData.isEmpty()) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color(0xFF3B82F6), strokeWidth = 2.dp)
                    } else if (!hasMoreData && listData.isNotEmpty()) {
                        Text("— 没有更多消息了 —", fontSize = 12.sp, color = TextSecondary)
                    } else if (!hasMoreData && listData.isEmpty()) {
                        Text("暂无消息记录", fontSize = 14.sp, color = TextSecondary, modifier = Modifier.padding(top = 100.dp))
                    }
                }
            }
        }
    }
}

// ==========================================
// 消息卡片组件 (支持 HTML 解析)
// ==========================================
@Composable
fun NoticeItemCard(item: NoticeItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp) // 极浅的阴影提升质感
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // 第一行：时间与状态
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.create_time ?: "",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "状态：", fontSize = 12.sp, color = TextSecondary)
                    Text(
                        text = "新消息",
                        fontSize = 12.sp,
                        color = AccentRed, // UI 图中的红色提示字
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 第二行：标题
            Text(
                text = item.title ?: "系统通知",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 第三行：内容 (使用 AndroidView 完美解析 HTML)
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { ctx ->
                    TextView(ctx).apply {
                        // 样式与原版 TextSecondary 保持一致
                        setTextColor(android.graphics.Color.parseColor("#64748B"))
                        textSize = 14f // 对应 14.sp
                        setLineSpacing(0f, 1.4f) // 对应行高，让阅读更舒适
                        maxLines = 5 // 最多显示5行
                        ellipsize = TextUtils.TruncateAt.END // 超出显示省略号
                    }
                },
                update = { textView ->
                    // 使用 HtmlCompat 渲染后端返回的带标签的数据
                    textView.text = HtmlCompat.fromHtml(
                        item.content ?: "",
                        HtmlCompat.FROM_HTML_MODE_COMPACT
                    )
                }
            )
        }
    }
}