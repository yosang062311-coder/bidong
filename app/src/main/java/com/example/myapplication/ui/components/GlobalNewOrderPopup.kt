package com.example.myapplication.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.SignUtils
import com.example.myapplication.ui.orders.OrderColors
import com.example.myapplication.ui.orders.OrderItemCard
import com.example.myapplication.ui.orders.OrderUiState
import com.example.myapplication.utils.AppStateManager
import com.example.myapplication.utils.AudioManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun GlobalNewOrderPopup() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showDialog by remember { mutableStateOf(false) }
    val newOrderList = remember { mutableStateListOf<OrderUiState>() }
    val processedOrderNos = remember { mutableSetOf<String>() }

    var isActionLoading by remember { mutableStateOf(false) }
    var isAppInBackground by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) isAppInBackground = true
            else if (event == Lifecycle.Event.ON_START) isAppInBackground = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val configuration = LocalConfiguration.current
    val dialogWidth = configuration.screenWidthDp.dp * 0.9f
    val dialogHeight = configuration.screenHeightDp.dp * 0.9f

    // 叉掉弹窗：立刻停止音频，清空数据，让订单列表页无缝接管！
    fun closePopupAndClear() {
        showDialog = false
        AudioManager.stopAll()

        coroutineScope.launch {
            delay(300)
            newOrderList.clear()
            com.example.myapplication.utils.OrderEventBus.triggerRefresh()
        }
    }

    // ===========================================================
    // 引擎 1：纯粹的接口轮询（去除了所有胡乱 stopAll 的逻辑）
    // ===========================================================
    LaunchedEffect(Unit) {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("GMT+08:00")
        }

        while (true) {
            val isReceiving = AppStateManager.isReceivingOrders.value
            val now = System.currentTimeMillis()

            if (isReceiving) {
                try {
                    val signedParams = SignUtils.signParams(mutableMapOf())
                    val response = ApiClient.api.checkNewOrder(signedParams)

                    if (response.code == 200 && response.data?.new_order == 1) {
                        val incomingOrders = response.data.list_order ?: emptyList()
                        val trulyNewOrders = incomingOrders.filter { it.order_no !in processedOrderNos }

                        if (trulyNewOrders.isNotEmpty()) {
                            val mappedList = trulyNewOrders.map { order ->
                                var initialRemaining = 0L
                                if (order.status == -1 && !order.allow_time.isNullOrEmpty()) {
                                    val allowTimeMs = dateFormat.parse(order.allow_time)?.time ?: 0L
                                    initialRemaining = (allowTimeMs - now) / 1000
                                }
                                OrderUiState(order, initialRemaining, order.status ?: 0, "待确认", 120L)
                            }

                            trulyNewOrders.forEach { processedOrderNos.add(it.order_no ?: "") }

                            if (isAppInBackground) {
                                trulyNewOrders.forEach { com.example.myapplication.utils.NotificationHelper.showNewOrderNotification(context, it.order_no ?: "") }
                            } else {
                                if (!showDialog) showDialog = true
                                mappedList.reversed().forEach {
                                    newOrderList.add(0, it)
                                    delay(250)
                                }
                            }
                        }
                    }
                    // ⚠️ 【重中之重】：这里不再调用 AudioManager.stopAll()！
                    // 把音频的生杀大权完全交给具体的 UI 倒计时
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            delay(3000)
        }
    }

    // ===========================================================
    // 引擎 2：弹窗专属的倒计时和发声引擎 (只在弹窗显示时运行)
    // ===========================================================
    LaunchedEffect(showDialog) {
        if (showDialog) {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).apply {
                timeZone = TimeZone.getTimeZone("GMT+08:00")
            }
            while (true) {
                delay(1000)
                val snapshot = newOrderList.toList()
                for (uiState in snapshot) {
                    if (uiState.currentStatus == -1 && !uiState.order.allow_time.isNullOrEmpty()) {
                        val allowTimeMs = dateFormat.parse(uiState.order.allow_time)?.time ?: 0L
                        val diffSeconds = (allowTimeMs - System.currentTimeMillis()) / 1000

                        if (diffSeconds > 0) {
                            uiState.remainingTime = diffSeconds
                            if (diffSeconds < 120) {
                                // 就算每秒发一次请求，新版 AudioManager 也会完美拦截，保证音频完整循环！
                                AudioManager.requestAudioPlayback(context, uiState.order.order_no ?: "")
                            }
                        } else {
                            uiState.remainingTime = 0
                            uiState.currentStatus = -3
                            uiState.currentStatusStr = "已取消"
                            AudioManager.stopAudio(uiState.order.order_no ?: "")
                        }
                    }
                }
            }
        }
    }

    // 弹窗内的操作逻辑
    fun performAction(uiState: OrderUiState, isConfirm: Boolean) {
        if (isActionLoading) return
        isActionLoading = true
        coroutineScope.launch {
            try {
                val params = SignUtils.signParams(mutableMapOf("no" to (uiState.order.no ?: "")))
                val response = if (isConfirm) ApiClient.api.comfirmOrder(params) else ApiClient.api.pauseOrder(params)

                if (response.code == 200) {
                    AudioManager.stopAudio(uiState.order.order_no ?: "")
                    if (isConfirm) { uiState.currentStatus = 1; uiState.currentStatusStr = "已确认" }
                    else { uiState.currentStatus = -2; uiState.currentStatusStr = "暂停中" }
                    Toast.makeText(context, "操作成功!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, response.msg ?: "操作失败", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show()
            } finally { isActionLoading = false }
        }
    }

    // ===========================================================
    // UI 渲染
    // ===========================================================
    if (showDialog) {
        Dialog(
            onDismissRequest = { closePopupAndClear() },
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
        ) {
            Surface(
                modifier = Modifier.size(width = dialogWidth, height = dialogHeight),
                shape = RoundedCornerShape(16.dp),
                color = OrderColors.BgGray
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("新订单通知", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = OrderColors.TextPrimary)
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "关闭",
                            modifier = Modifier.size(24.dp).clickable { closePopupAndClear() }
                        )
                    }
                    HorizontalDivider(color = Color(0xFFE2E8F0))
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(newOrderList, key = { it.order.no ?: it.hashCode() }) { uiState ->
                            var isItemAnimated by rememberSaveable { mutableStateOf(false) }
                            LaunchedEffect(Unit) { isItemAnimated = true }
                            AnimatedVisibility(
                                visible = isItemAnimated,
                                enter = slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(500, easing = FastOutSlowInEasing)) + expandVertically(animationSpec = tween(500)) + fadeIn(animationSpec = tween(500)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OrderItemCard(
                                    uiState = uiState,
                                    onPauseClick = { performAction(uiState, false) },
                                    onConfirmClick = { performAction(uiState, true) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}