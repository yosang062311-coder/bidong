package com.example.myapplication.ui.receive

import android.app.Activity
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import coil.compose.rememberAsyncImagePainter
import com.example.myapplication.R
import com.example.myapplication.model.AccountItemData
import com.example.myapplication.model.ChannelInfoData
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.SignUtils
import com.example.myapplication.ui.IconFont
import com.example.myapplication.ui.navigation.LocalNavController
import com.example.myapplication.utils.AppStateManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import kotlin.math.roundToInt

// -----------------------------------------------------------
// 1. 页面专属配色
// -----------------------------------------------------------
private val RM_BgGray = Color(0xFFF4F6F9)
private val RM_TextPrimary = Color(0xFF1E293B)
private val RM_TextSecondary = Color(0xFF64748B)
private val RM_BrandBlue = Color(0xFF3B82F6)
private val RM_BrandYellow = Color(0xFFF59E0B)

private val RM_ColorAliPay = Color(0xFF00A3EE)
private val RM_ColorWeChat = Color(0xFF09B95E)
private val RM_ColorBank = Color(0xFFE53935)
private val RM_ColorUnion = Color(0xFFD32F2F)

private val RM_ColorGreenText = Color(0xFF10B981)
private val RM_ColorRedText = Color(0xFFEF4444)

private fun getRMChannelColor(channelId: Int?): Color {
    return when (channelId) {
        101 -> RM_ColorAliPay
        102 -> RM_ColorWeChat
        103 -> RM_ColorBank
        104 -> RM_ColorUnion
        else -> RM_TextSecondary
    }
}

// 获取渠道对应的图标资源 ID
private fun getRMChannelIcon(channelId: Int?): Int {
    return when (channelId) {
        101 -> R.drawable.zfb       // 支付宝
        102 -> R.drawable.wx        // 微信
        103 -> R.drawable.yinl      // 银行卡
        104 -> R.drawable.ysf    // 云闪付
        else -> R.drawable.yinl     // 默认兜底
    }
}

// -----------------------------------------------------------
// 2. 数据结构与工具
// -----------------------------------------------------------
object QrUtils {
    fun decode(context: Context, uri: Uri): String? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close() ?: return null
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            MultiFormatReader().decode(binaryBitmap).text
        } catch (e: Exception) { null }
    }
}

enum class PaymentMethod(val title: String, val color: Color, val hasUpload: Boolean, val typeName: String, val channelId: Int) {
    ALIPAY("添加 支付宝", RM_ColorAliPay, true, "支付宝", 101),
    WECHAT("添加 微信", RM_ColorWeChat, true, "微信", 102),
    BANK("添加 银行卡", RM_ColorBank, false, "银行", 103),
    UNIONPAY("添加 云闪付", RM_ColorUnion, false, "云闪付", 104)
}

data class CityNode(val value: Int, val text: String, val children: List<CityNode>? = null)
data class BankNode(val id: Int, val name: String)

// -----------------------------------------------------------
// 3. 主界面
// -----------------------------------------------------------
@Composable
fun ReceiveManagementScreen() {
    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val navController = LocalNavController.current

    SideEffect {
        var currentContext = context
        while (currentContext is android.content.ContextWrapper) {
            if (currentContext is Activity) break
            currentContext = currentContext.baseContext
        }
        val window = (currentContext as? Activity)?.window
        window?.let {
            it.statusBarColor = android.graphics.Color.WHITE
            WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = true
        }
    }

    val isAppReceivingOrders by AppStateManager.isReceivingOrders.collectAsState()

    var accountList by remember { mutableStateOf<List<AccountItemData>>(emptyList()) }
    var channelInfoList by remember { mutableStateOf<List<ChannelInfoData>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isTogglingStatus by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }

    var showSelectionDialog by remember { mutableStateOf(false) }
    var currentPaymentMethod by remember { mutableStateOf<PaymentMethod?>(null) }
    var showStateNoticeDialog by remember { mutableStateOf(false) }

    var showEditMaxOrderDialog by remember { mutableStateOf(false) }
    var editAccountNo by remember { mutableStateOf("") }
    var editMaxOrderInput by remember { mutableStateOf("") }
    var isSubmittingEdit by remember { mutableStateOf(false) }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var accountToDelete by remember { mutableStateOf<AccountItemData?>(null) }
    var isDeleting by remember { mutableStateOf(false) }

    LaunchedEffect(refreshKey) {
        coroutineScope.launch {
            try {
                isLoading = true
                val signedParams = SignUtils.signParams(mutableMapOf())
                val accResp = ApiClient.api.listAccount(signedParams)
                if (accResp.code == 200) accountList = accResp.data ?: emptyList()
                val infoResp = ApiClient.api.listChannelInfo(signedParams)
                if (infoResp.code == 200) channelInfoList = infoResp.data ?: emptyList()
            } catch (e: Exception) { e.printStackTrace() } finally { isLoading = false }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(RM_BgGray)) {
        Surface(color = Color.White, shadowElevation = 1.dp) {
            Box(modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = RM_TextPrimary,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp).size(28.dp).clickable { navController.popBackStack() }
                )
                Text("收款管理", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = RM_TextPrimary, modifier = Modifier.align(Alignment.Center))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        StatisticsSection(channelInfoList)

        Spacer(modifier = Modifier.height(16.dp))
        Box(modifier = Modifier.padding(horizontal = 16.dp)) { ModernAddButton(onClick = { showSelectionDialog = true }) }
        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading && accountList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = RM_BrandBlue, strokeWidth = 2.dp) }
        } else if (accountList.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text("暂无收款账号，请点击上方添加", color = RM_TextSecondary, fontSize = 14.sp) }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(accountList, key = { it.no ?: it.hashCode() }) { account ->
                    SwipeableAccountCard(
                        data = account,
                        onEditClick = { no, max -> editAccountNo = no; editMaxOrderInput = max.toString(); showEditMaxOrderDialog = true },
                        onDeleteClick = {
                            accountToDelete = account
                            showDeleteDialog = true
                        },
                        onToggleStatus = { no, currentStatus ->
                            if (currentStatus == -1 && !isAppReceivingOrders) {
                                showStateNoticeDialog = true
                                return@SwipeableAccountCard
                            }
                            if (isTogglingStatus) return@SwipeableAccountCard
                            isTogglingStatus = true
                            coroutineScope.launch {
                                try {
                                    val signedParams = SignUtils.signParams(mutableMapOf("no" to no))
                                    val response = if (currentStatus == -1) ApiClient.api.turnOnAccount(signedParams)
                                    else ApiClient.api.turnOffAccount(signedParams)
                                    if (response.code == 200) refreshKey++
                                    else Toast.makeText(context, response.msg?:"操作失败", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show()
                                } finally { isTogglingStatus = false }
                            }
                        }
                    )
                }
                item { Spacer(Modifier.height(30.dp)) }
            }
        }
    }

    if (showStateNoticeDialog) StateNoticeDialog(onDismiss = { showStateNoticeDialog = false }, onGoHome = { showStateNoticeDialog = false; navController.popBackStack() })

    if (showEditMaxOrderDialog) EditMaxOrderDialog(initialValue = editMaxOrderInput, isSubmitting = isSubmittingEdit, onDismiss = { showEditMaxOrderDialog = false }, onConfirm = { newValue ->
        coroutineScope.launch {
            try {
                isSubmittingEdit = true
                val params = mutableMapOf("no" to editAccountNo, "max_order_num" to newValue)
                val resp = ApiClient.api.changeAccount(SignUtils.signParams(params))
                if (resp.code == 200) { showEditMaxOrderDialog = false; refreshKey++ }
                else Toast.makeText(context, resp.msg?:"修改失败", Toast.LENGTH_SHORT).show()
            } finally { isSubmittingEdit = false }
        }
    })

    if (showDeleteDialog && accountToDelete != null) {
        DeleteConfirmDialog(
            isDeleting = isDeleting,
            onCancel = { if (!isDeleting) showDeleteDialog = false },
            onConfirm = {
                isDeleting = true
                coroutineScope.launch {
                    try {
                        val params = mutableMapOf("no" to (accountToDelete?.no ?: ""))
                        val response = ApiClient.api.removeAccount(SignUtils.signParams(params))
                        if (response.code == 200) {
                            Toast.makeText(context, "删除成功", Toast.LENGTH_SHORT).show()
                            showDeleteDialog = false
                            refreshKey++
                        } else Toast.makeText(context, response.msg ?: "删除失败", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) { Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show() }
                    finally { isDeleting = false }
                }
            }
        )
    }

    if (showSelectionDialog) PaymentSelectionDialog(onDismiss = { showSelectionDialog = false }, onConfirm = { showSelectionDialog = false; currentPaymentMethod = it })
    currentPaymentMethod?.let { method -> UniversalPaymentDialog(method = method, onDismiss = { currentPaymentMethod = null }, onSuccess = { currentPaymentMethod = null; refreshKey++ }) }
}

@Composable
fun StatisticsSection(channelInfoList: List<ChannelInfoData>) {
    Column {
        Text("今日收款概览", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = RM_TextPrimary, modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(8.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val list = if (channelInfoList.isEmpty()) listOf(
                ChannelInfoData(id=101, no="", name="支付宝", total_order=0, total_commission="0.00"),
                ChannelInfoData(id=102, no="", name="微信", total_order=0, total_commission="0.00")
            ) else channelInfoList

            items(list) { info ->
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.width(135.dp)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(6.dp).background(getRMChannelColor(info.id), CircleShape))
                            Spacer(Modifier.width(6.dp))
                            Text(info.name ?: "", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RM_TextPrimary, maxLines = 1)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("笔数: ${info.total_order ?: 0}", fontSize = 11.sp, color = RM_TextSecondary)
                        Text("收益: ${info.total_commission ?: "0.00"}", fontSize = 11.sp, color = RM_BrandYellow, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ModernAddButton(onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(12.dp), color = RM_BrandBlue.copy(0.05f), border = BorderStroke(1.dp, RM_BrandBlue.copy(0.2f)), modifier = Modifier.fillMaxWidth().height(48.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(Icons.Default.Add, null, tint = RM_BrandBlue, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text("新增收款方式", color = RM_BrandBlue, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SwipeableAccountCard(
    data: AccountItemData,
    onEditClick: (no: String, max: Int) -> Unit,
    onDeleteClick: () -> Unit,
    onToggleStatus: (no: String, currentStatus: Int) -> Unit
) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val maxSwipe = with(density) { 70.dp.toPx() }
    val animatedOffsetX by animateFloatAsState(targetValue = offsetX, label = "swipe")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(RM_ColorRedText)
            .clickable {
                if (offsetX < -10f) {
                    onDeleteClick()
                    offsetX = 0f
                }
            }
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Delete, contentDescription = "删除", tint = Color.White, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("删除", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(if (animatedOffsetX < -10f) 4.dp else 0.5.dp),
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = { offsetX = if (offsetX < -maxSwipe / 2) -maxSwipe else 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            offsetX = (offsetX + dragAmount).coerceIn(-maxSwipe, 0f)
                        }
                    )
                }
        ) {
            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {

                // =============== 1. 左侧图标 (全渠道统一使用真实图片，去除所有圆角/底纹) ===============
                Image(
                    painter = painterResource(id = getRMChannelIcon(data.channel_id)),
                    contentDescription = "渠道图标",
                    modifier = Modifier.size(46.dp), // 👈 完全去除了 clip(CircleShape)
                    contentScale = ContentScale.Fit
                )

                Spacer(Modifier.width(14.dp))

                // =============== 2. 中间信息区 ===============
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(data.name ?: "未设置姓名", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RM_TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 110.dp))
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.size(6.dp).background(if(data.status == 1) RM_ColorGreenText else RM_TextSecondary, CircleShape))
                        Spacer(Modifier.width(4.dp))
                        Text(if(data.status == 1) "接单中" else "已下架", fontSize = 12.sp, color = if(data.status == 1) RM_ColorGreenText else RM_TextSecondary)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val displayAccountStr = when (data.channel_id) {
                        102 -> "昵称: ${data.nickname ?: "未设置"}"
                        101 -> "账号: ${data.account2 ?: "未设置"}"
                        else -> "账号: ${data.account ?: "未设置"}"
                    }
                    Text(displayAccountStr, fontSize = 13.sp, color = RM_TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("上限: ${data.max_order_num}单", fontSize = 12.sp, color = RM_TextSecondary)
                        Text(" · 修改", fontSize = 12.sp, color = RM_BrandBlue, modifier = Modifier.clickable { onEditClick(data.no?:"", data.max_order_num?:0) }.padding(horizontal = 4.dp))
                    }
                }

                // =============== 3. 右侧开关按钮 ===============
                Button(
                    onClick = { onToggleStatus(data.no?:"", data.status?:-1) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if(data.status == 1) Color(0xFFFFF1F0) else RM_BrandBlue.copy(0.1f), contentColor = if(data.status == 1) RM_ColorRedText else RM_BrandBlue),
                    modifier = Modifier.height(38.dp).width(64.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(if (data.status == 1) "下架" else "开启", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun StateNoticeDialog(onDismiss: () -> Unit, onGoHome: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(50.dp).background(RM_BrandYellow.copy(0.1f), CircleShape), contentAlignment = Alignment.Center) { Text("!", fontSize = 24.sp, color = RM_BrandYellow, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(16.dp))
                Text("接单模式未开启", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = RM_TextPrimary)
                Text("检测到您未开启全局接单，请先返回首页开启开关，否则无法单独上架账户。", fontSize = 14.sp, color = RM_TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 12.dp))
                Button(onClick = onGoHome, modifier = Modifier.fillMaxWidth().height(46.dp), colors = ButtonDefaults.buttonColors(containerColor = RM_BrandBlue), shape = RoundedCornerShape(12.dp)) { Text("去首页开启", fontWeight = FontWeight.Bold) }
                TextButton(onClick = onDismiss) { Text("取消", color = RM_TextSecondary) }
            }
        }
    }
}

@Composable
fun DeleteConfirmDialog(isDeleting: Boolean, onConfirm: () -> Unit, onCancel: () -> Unit) {
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(dismissOnClickOutside = !isDeleting)) {
        Card(modifier = Modifier.fillMaxWidth(0.9f), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("确认删除账号？", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = RM_TextPrimary, modifier = Modifier.padding(top = 24.dp))
                Text("删除后不可找回，请确保该账号已无未完成交易。", fontSize = 14.sp, color = RM_TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp))
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Row(modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().clickable(enabled = !isDeleting) { onCancel() }, contentAlignment = Alignment.Center) { Text("取消", fontSize = 16.sp, color = if(isDeleting) Color.Gray else RM_TextPrimary) }
                    VerticalDivider(color = Color(0xFFE2E8F0))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().clickable(enabled = !isDeleting) { onConfirm() }, contentAlignment = Alignment.Center) {
                        if (isDeleting) CircularProgressIndicator(color = RM_ColorRedText, modifier = Modifier.size(24.dp), strokeWidth = 2.dp) else Text("确认删除", fontSize = 16.sp, color = RM_ColorRedText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun EditMaxOrderDialog(initialValue: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit, isSubmitting: Boolean) {
    var text by remember { mutableStateOf(initialValue) }
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("修改最大接单数", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = RM_TextPrimary)
                Spacer(Modifier.height(20.dp))
                CustomTextField(text, { text = it }, "请输入数字", RM_BrandBlue, isNumber = true)
                Spacer(Modifier.height(24.dp))
                Button(onClick = { onConfirm(text) }, enabled = !isSubmitting, modifier = Modifier.fillMaxWidth().height(46.dp), shape = RoundedCornerShape(12.dp)) {
                    if (isSubmitting) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp)) else Text("保存修改", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PaymentSelectionDialog(onDismiss: () -> Unit, onConfirm: (PaymentMethod) -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text("选择收款类型", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = RM_TextPrimary, modifier = Modifier.align(Alignment.Center))
                    Icon(Icons.Default.Close, null, tint = RM_TextSecondary, modifier = Modifier.align(Alignment.CenterEnd).clickable { onDismiss() })
                }
                Spacer(Modifier.height(20.dp))
                PaymentMethod.values().forEach { method ->
                    OutlinedButton(onClick = { onConfirm(method) }, border = BorderStroke(1.dp, Color(0xFFE2E8F0)), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(52.dp).padding(vertical = 4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            // 👈 弹窗里的图标也去除了圆圈和底纹，直接展示原始图片
                            Image(
                                painter = painterResource(id = getRMChannelIcon(method.channelId)),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                contentScale = ContentScale.Fit
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(method.title, color = RM_TextPrimary, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UniversalPaymentDialog(method: PaymentMethod, onDismiss: () -> Unit, onSuccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSubmitting by remember { mutableStateOf(false) }
    var accountNo by remember { mutableStateOf("") }
    var realName by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var maxOrders by remember { mutableStateOf("") }
    var branchName by remember { mutableStateOf("") }
    var cityText by remember { mutableStateOf("") }
    var provinceId by remember { mutableStateOf(0) }
    var cityId by remember { mutableStateOf(0) }
    var systemBankId by remember { mutableStateOf(0) }
    var selectedBankText by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var qrContent by remember { mutableStateOf<String?>(null) }
    var showQrPreview by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showBankPicker by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            imageUri = it
            scope.launch(Dispatchers.IO) {
                val result = QrUtils.decode(context, it)
                withContext(Dispatchers.Main) {
                    if (result != null) { qrContent = result; Toast.makeText(context, "解析成功", Toast.LENGTH_SHORT).show() }
                    else Toast.makeText(context, "无法识别二维码", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().background(method.color).padding(16.dp)) {
                        Text(method.title, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
                        Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.align(Alignment.CenterEnd).clickable { onDismiss() })
                    }
                    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                        if (method.hasUpload) {
                            Box(modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)).background(RM_BgGray).clickable { launcher.launch("image/*") }, contentAlignment = Alignment.Center) {
                                if (imageUri != null) {
                                    Image(rememberAsyncImagePainter(imageUri), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.4f)), contentAlignment = Alignment.Center) {
                                        Row {
                                            Text("点击预览解析", color = Color.White, fontSize = 14.sp, textDecoration = TextDecoration.Underline, modifier = Modifier.clickable { showQrPreview = true })
                                            Spacer(modifier = Modifier.width(30.dp))
                                            Text("重新上传", color = Color.White, fontSize = 14.sp, textDecoration = TextDecoration.Underline, modifier = Modifier.clickable { launcher.launch("image/*") })
                                        }
                                    }
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Add, null, tint = method.color); Text("点击上传二维码", color = method.color, fontSize = 12.sp) }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        if (method != PaymentMethod.WECHAT) CustomTextField(accountNo, { accountNo = it }, if(method == PaymentMethod.BANK) "请输入银行卡号" else "请输入账号", method.color)
                        Spacer(Modifier.height(10.dp))
                        CustomTextField(realName, { realName = it }, "真实姓名", method.color)
                        Spacer(Modifier.height(10.dp))
                        CustomTextField(nickname, { nickname = it }, "备注昵称", method.color)
                        Spacer(Modifier.height(10.dp))

                        if (method == PaymentMethod.BANK) {
                            ClickField(if(selectedBankText.isEmpty()) "选择银行" else selectedBankText) { showBankPicker = true }
                            Spacer(Modifier.height(10.dp))
                            CustomTextField(branchName, { branchName = it }, "开户支行", method.color)
                            Spacer(Modifier.height(10.dp))
                        }

                        CustomTextField(maxOrders, { maxOrders = it }, "接单笔数限制", method.color, isNumber = true)
                        Spacer(Modifier.height(10.dp))
                        ClickField(if(cityText.isEmpty()) "选择省份城市" else cityText) { showCityPicker = true }

                        Spacer(Modifier.height(24.dp))
                        Button(onClick = {
                            if (isSubmitting) return@Button
                            if (realName.isEmpty() || maxOrders.isEmpty() || cityId == 0) { Toast.makeText(context, "请填全信息", Toast.LENGTH_SHORT).show(); return@Button }
                            val params = mutableMapOf("channel_id" to method.channelId.toString(), "name" to realName, "nickname" to nickname, "max_order_num" to maxOrders, "province_id" to provinceId.toString(), "city_id" to cityId.toString())
                            when(method) {
                                PaymentMethod.ALIPAY -> { params["account2"] = accountNo; params["account"] = qrContent?:"" }
                                PaymentMethod.WECHAT -> { params["account"] = qrContent?:"" }
                                PaymentMethod.BANK -> { params["account"] = accountNo; params["system_bank_id"] = systemBankId.toString(); params["bank_branch"] = branchName }
                                PaymentMethod.UNIONPAY -> { params["account"] = accountNo }
                            }
                            isSubmitting = true
                            scope.launch {
                                try {
                                    val resp = ApiClient.api.addAccount(SignUtils.signParams(params))
                                    if(resp.code == 200) { Toast.makeText(context, "添加成功", Toast.LENGTH_SHORT).show(); onSuccess() }
                                    else Toast.makeText(context, resp.msg?:"失败", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) { e.printStackTrace() } finally { isSubmitting = false }
                            }
                        }, modifier = Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = method.color), shape = RoundedCornerShape(12.dp)) {
                            if(isSubmitting) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp)) else Text("确认添加", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showQrPreview && imageUri != null) {
        Dialog(onDismissRequest = { showQrPreview = false }) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Text("二维码预览", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
                        Icon(Icons.Default.Close, null, modifier = Modifier.align(Alignment.CenterEnd).clickable { showQrPreview = false })
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Image(rememberAsyncImagePainter(imageUri), null, contentScale = ContentScale.Fit, modifier = Modifier.size(250.dp))
                    if (qrContent != null) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("识别内容: $qrContent", fontSize = 12.sp, color = RM_TextSecondary, textAlign = TextAlign.Center)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { showQrPreview = false }, colors = ButtonDefaults.buttonColors(containerColor = RM_BrandBlue), shape = RoundedCornerShape(50)) {
                        Text("确定", color = Color.White)
                    }
                }
            }
        }
    }

    if (showCityPicker) CitySelectionDialog(jsonData = cityJsonData, onDismiss = { showCityPicker = false }) { pid, pname, cid, cname -> provinceId = pid; cityId = cid; cityText = "$pname $cname"; showCityPicker = false }
    if (showBankPicker) BankSelectionDialog(jsonData = bankJsonData, onDismiss = { showBankPicker = false }) { bid, bname -> systemBankId = bid; selectedBankText = bname; showBankPicker = false }
}

@Composable
fun ClickField(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(50.dp), border = BorderStroke(1.dp, Color(0xFFE2E8F0)), colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(text, color = if(text.contains("选择")) RM_TextSecondary else RM_TextPrimary, fontSize = 14.sp)
            Icon(Icons.Default.KeyboardArrowDown, null, tint = RM_TextSecondary)
        }
    }
}

@Composable
fun CustomTextField(value: String, onValueChange: (String) -> Unit, placeholder: String, activeColor: Color, isNumber: Boolean = false) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, placeholder = { Text(placeholder, color = RM_TextSecondary, fontSize = 14.sp) },
        modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(12.dp), singleLine = true,
        keyboardOptions = if (isNumber) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = activeColor, unfocusedBorderColor = Color(0xFFE2E8F0), focusedContainerColor = Color.White, unfocusedContainerColor = Color.White)
    )
}

@Composable
fun CitySelectionDialog(jsonData: String, onDismiss: () -> Unit, onCitySelected: (Int, String, Int, String) -> Unit) {
    val cityData = remember { Gson().fromJson<List<CityNode>>(jsonData, object : TypeToken<List<CityNode>>() {}.type) }
    var selectedProv by remember { mutableStateOf(cityData.first()) }
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().height(450.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Row(modifier = Modifier.fillMaxSize()) {
                LazyColumn(modifier = Modifier.weight(1f).fillMaxHeight().background(RM_BgGray)) {
                    items(cityData) { prov ->
                        val isS = prov == selectedProv
                        Box(modifier = Modifier.fillMaxWidth().height(50.dp).background(if(isS) Color.White else Color.Transparent).clickable { selectedProv = prov }, contentAlignment = Alignment.CenterStart) {
                            Text(prov.text, modifier = Modifier.padding(start = 12.dp), color = if(isS) RM_BrandBlue else RM_TextPrimary, fontWeight = if(isS) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
                LazyColumn(modifier = Modifier.weight(1.5f).fillMaxHeight().background(Color.White)) {
                    items(selectedProv.children ?: emptyList()) { city ->
                        Box(modifier = Modifier.fillMaxWidth().height(50.dp).clickable { onCitySelected(selectedProv.value, selectedProv.text, city.value, city.text) }, contentAlignment = Alignment.CenterStart) {
                            Text(city.text, modifier = Modifier.padding(start = 20.dp), color = RM_TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BankSelectionDialog(jsonData: String, onDismiss: () -> Unit, onBankSelected: (Int, String) -> Unit) {
    val banks = remember { Gson().fromJson<List<BankNode>>(jsonData, object : TypeToken<List<BankNode>>() {}.type) }
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().height(400.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                item { Text("选择对应银行", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp)) }
                items(banks) { bank ->
                    Box(modifier = Modifier.fillMaxWidth().height(48.dp).clickable { onBankSelected(bank.id, bank.name) }, contentAlignment = Alignment.CenterStart) { Text(bank.name, color = RM_TextPrimary) }
                    HorizontalDivider(color = RM_BgGray)
                }
            }
        }
    }
}

private val cityJsonData = """[{"value":110000,"text":"北京","children":[{"value":110100,"text":"北京市"}]},{"value":120000,"text":"天津","children":[{"value":120100,"text":"天津市"}]},{"value":130000,"text":"河北省","children":[{"value":130100,"text":"石家庄市"},{"value":130200,"text":"唐山市"}]},{"value":440000,"text":"广东省","children":[{"value":440100,"text":"广州市"},{"value":440300,"text":"深圳市"}]}]"""
private val bankJsonData = """[{"id":101,"name":"中国工商银行"},{"id":102,"name":"中国建设银行"},{"id":103,"name":"中国农业银行"},{"id":104,"name":"中国银行"},{"id":105,"name":"招商银行"}]"""