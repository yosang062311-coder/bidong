package com.example.myapplication.ui.profile

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController // 新增导入
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.SignUtils
import com.example.myapplication.ui.AppIcons
import com.example.myapplication.ui.IconFont
import com.example.myapplication.ui.navigation.LocalNavController
import com.example.myapplication.utils.AuthManager
import kotlinx.coroutines.launch

// ----------------------------------------------------------------
// 现代高级主题配色
// ----------------------------------------------------------------
val BgGray = Color(0xFFF4F6F9)
val HeaderGradientStart = Color(0xFF2C3E50)
val HeaderGradientEnd = Color(0xFF4CA1AF)
val TextPrimary = Color(0xFF1E293B)
val TextSecondary = Color(0xFF64748B)
val BrandBlue = Color(0xFF3B82F6)
val BrandYellow = Color(0xFFF59E0B)
val WarningRed = Color(0xFFEF4444)

@Composable
fun ProfileScreen() {
    val coroutineScope = rememberCoroutineScope()
    // 获取全局导航控制器
    val navController = LocalNavController.current

    var nickname by remember { mutableStateOf("加载中...") }

    // 获取用户信息
    LaunchedEffect(Unit) {
        try {
            val response = ApiClient.api.getUserInfo(SignUtils.signParams(mutableMapOf()))
            if (response.code == 200) {
                nickname = response.data?.nickname ?: "未知用户"
            }
        } catch (e: Exception) {
            e.printStackTrace()
            nickname = "获取失败"
        }
    }

    var showTransPassDialog by remember { mutableStateOf(false) }
    var showLoginPassDialog by remember { mutableStateOf(false) }
    var showPhoneDialog by remember { mutableStateOf(false) }

    if (showTransPassDialog) TransPasswordDialog { showTransPassDialog = false }
    if (showLoginPassDialog) LoginPasswordDialog { showLoginPassDialog = false }
    if (showPhoneDialog) PhoneDialog { showPhoneDialog = false }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgGray)
            .verticalScroll(rememberScrollState())
    ) {
        // 1. 沉浸式高级头部 + 悬浮看板 (将 navController 传进去)
        ProfileHeaderSection(nickname = nickname, navController = navController)

        // 2. 列表菜单区域
        Spacer(modifier = Modifier.height(16.dp))
        MenuSection(
            onTransPassClick = { showTransPassDialog = true },
            onLoginPassClick = { showLoginPassDialog = true },
            onPhoneClick = { showPhoneDialog = true }
        )

        Spacer(modifier = Modifier.height(40.dp))
    }
}

// ==================================================================================
//  沉浸式头部与悬浮看板
// ==================================================================================
@Composable
fun ProfileHeaderSection(nickname: String, navController: NavController) { // 接收 navController
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var showLogoutDialog by remember { mutableStateOf(false) }
    var isLogoutLoading by remember { mutableStateOf(false) }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { if (!isLogoutLoading) showLogoutDialog = false },
            title = { Text(text = "提示", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextPrimary) },
            text = { Text("确定要退出当前账号吗？", fontSize = 14.sp, color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (isLogoutLoading) return@TextButton
                        isLogoutLoading = true
                        coroutineScope.launch {
                            try {
                                val response = ApiClient.api.logout(SignUtils.signParams(mutableMapOf()))
                                if (response.code == 200) {
                                    Toast.makeText(context, "已退出登录", Toast.LENGTH_SHORT).show()
                                    AuthManager.logout()
                                    navController.navigate("login") { popUpTo(navController.graph.id) { inclusive = true } }
                                } else Toast.makeText(context, response.msg ?: "退出失败", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) { Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show() }
                            finally { isLogoutLoading = false; showLogoutDialog = false }
                        }
                    },
                    enabled = !isLogoutLoading
                ) { Text(if (isLogoutLoading) "处理中..." else "退出登录", color = WarningRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }, enabled = !isLogoutLoading) { Text("取消", color = TextSecondary) }
            },
            containerColor = Color.White
        )
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // 沉浸式背景底图
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(brush = Brush.verticalGradient(colors = listOf(HeaderGradientStart, HeaderGradientEnd)))
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding() // 👈 【核心修复】：加上这句话，避开状态栏文字
                .padding(top = 16.dp)
        ) {
            // 顶部信息：头像、昵称、退出按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 默认头像占位
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "${AppIcons.Profile}", fontFamily = IconFont, fontSize = 28.sp, color = Color.White)
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = nickname, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "欢迎回来", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                }

                // 胶囊退出按钮
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                        .clickable { showLogoutDialog = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "退出", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 悬浮白色数据看板
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .offset(y = 20.dp), // 往下偏移产生悬浮感
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // 订单管理：跳转到订单 tab (或者独立页面，看你的设计)
                    QuickActionItem(
                        text = "订单管理",
                        icon = "${AppIcons.Orders}",
                        color = BrandBlue,
                        onClick = {
                            navController.navigate("orders") {
                                popUpTo("home")
                                launchSingleTop = true
                            }
                        }
                    )

                    // 【核心修改】：点击资金明细，跳转到交易记录页面
                    QuickActionItem(
                        text = "资金明细",
                        icon = "${AppIcons.Home}",
                        color = BrandYellow,
                        onClick = { navController.navigate("transaction_record") }
                    )

                    // 返佣中心：
                    QuickActionItem(
                        text = "返佣中心",
                        icon = "${AppIcons.Distribute}",
                        color = Color(0xFF10B981),
                        onClick = { navController.navigate("commission_record") }
                    )
                }
            }
        }
    }
}

// 接收 onClick 事件
@Composable
fun QuickActionItem(text: String, icon: String, color: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onClick() }
    ) {
        Box(
            modifier = Modifier.size(44.dp).background(color.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, fontFamily = IconFont, fontSize = 22.sp, color = color)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = text, fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
    }
}

// ==================================================================================
//  列表菜单区
// ==================================================================================
@Composable
fun MenuSection(onTransPassClick: () -> Unit, onLoginPassClick: () -> Unit, onPhoneClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp), // 弥补上面的 offset
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            MenuItem(text = "修改交易密码", icon = "${AppIcons.Home}", iconColor = BrandYellow, onClick = onTransPassClick)
            HorizontalDivider(color = BgGray, modifier = Modifier.padding(horizontal = 48.dp))

            MenuItem(text = "修改登陆密码", icon = "${AppIcons.Home}", iconColor = BrandBlue, onClick = onLoginPassClick)
            HorizontalDivider(color = BgGray, modifier = Modifier.padding(horizontal = 48.dp))

            MenuItem(text = "绑定联系号码", icon = "${AppIcons.Profile}", iconColor = Color(0xFF10B981), onClick = onPhoneClick)
            HorizontalDivider(color = BgGray, modifier = Modifier.padding(horizontal = 48.dp))

            MenuItem(text = "官方联系群组", icon = "${AppIcons.Home}", iconColor = Color(0xFF8B5CF6), onClick = { /* TODO */ })
        }
    }
}

@Composable
fun MenuItem(text: String, icon: String, iconColor: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(32.dp).background(iconColor.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, fontFamily = IconFont, fontSize = 16.sp, color = iconColor)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = text, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = TextPrimary, modifier = Modifier.weight(1f))
        Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Go", tint = Color(0xFFCBD5E1), modifier = Modifier.size(20.dp))
    }
}

// ==================================================================================
//  高级版弹窗组件 1：修改交易密码
// ==================================================================================
@Composable
fun TransPasswordDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp), color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 20.dp, start = 20.dp, end = 20.dp)) {
                    Text("修改交易密码", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.align(Alignment.Center))
                    Icon(imageVector = Icons.Default.Close, contentDescription = "关闭", tint = TextSecondary, modifier = Modifier.align(Alignment.CenterEnd).clickable { onDismiss() })
                }
                Spacer(modifier = Modifier.height(16.dp))

                Box(modifier = Modifier.fillMaxWidth().background(WarningRed.copy(alpha = 0.1f)).padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text("注意：24小时内错误3次将冻结账号", fontSize = 12.sp, color = WarningRed)
                }

                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    PasswordInputField(value = oldPass, onValueChange = { oldPass = it }, placeholder = "输入旧的交易密码", isNumber = true)
                    Spacer(modifier = Modifier.height(12.dp))
                    PasswordInputField(value = newPass, onValueChange = { newPass = it }, placeholder = "设置新的交易密码 (4位数字)", isNumber = true)
                    Spacer(modifier = Modifier.height(12.dp))
                    PasswordInputField(value = confirmPass, onValueChange = { confirmPass = it }, placeholder = "确认新的交易密码", isNumber = true)

                    Spacer(modifier = Modifier.height(28.dp))
                    Button(
                        onClick = {
                            if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) { Toast.makeText(context, "请填写完整", Toast.LENGTH_SHORT).show(); return@Button }
                            if (newPass != confirmPass) { Toast.makeText(context, "两次新密码不一致", Toast.LENGTH_SHORT).show(); return@Button }
                            isLoading = true
                            coroutineScope.launch {
                                try {
                                    val response = ApiClient.api.changeTransPassword(SignUtils.signParams(mutableMapOf("old_pass" to oldPass, "new_pass" to newPass, "confirm_pass" to confirmPass)))
                                    if (response.code == 200) { Toast.makeText(context, "修改成功", Toast.LENGTH_SHORT).show(); onDismiss() } else Toast.makeText(context, response.msg ?: "修改失败", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) { Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show() } finally { isLoading = false }
                            }
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        if (isLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text("确认修改", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==================================================================================
//  高级版弹窗组件 2：修改登录密码
// ==================================================================================
@Composable
fun LoginPasswordDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp), color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 20.dp, start = 20.dp, end = 20.dp)) {
                    Text("修改登陆密码", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.align(Alignment.Center))
                    Icon(imageVector = Icons.Default.Close, contentDescription = "关闭", tint = TextSecondary, modifier = Modifier.align(Alignment.CenterEnd).clickable { onDismiss() })
                }

                Spacer(modifier = Modifier.height(24.dp))
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 0.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    PasswordInputField(value = oldPass, onValueChange = { oldPass = it }, placeholder = "输入旧的登陆密码", isNumber = false)
                    Spacer(modifier = Modifier.height(12.dp))
                    PasswordInputField(value = newPass, onValueChange = { newPass = it }, placeholder = "设置新密码 (6-12位)", isNumber = false)
                    Spacer(modifier = Modifier.height(12.dp))
                    PasswordInputField(value = confirmPass, onValueChange = { confirmPass = it }, placeholder = "确认新密码", isNumber = false)

                    Spacer(modifier = Modifier.height(28.dp))
                    Button(
                        onClick = {
                            if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) { Toast.makeText(context, "请填写完整", Toast.LENGTH_SHORT).show(); return@Button }
                            if (newPass != confirmPass) { Toast.makeText(context, "两次新密码不一致", Toast.LENGTH_SHORT).show(); return@Button }
                            isLoading = true
                            coroutineScope.launch {
                                try {
                                    val response = ApiClient.api.changeLoginPassword(SignUtils.signParams(mutableMapOf("old_pass" to oldPass, "new_pass" to newPass, "confirm_pass" to confirmPass)))
                                    if (response.code == 200) { Toast.makeText(context, "修改成功，请重新登录", Toast.LENGTH_SHORT).show(); onDismiss() } else Toast.makeText(context, response.msg ?: "修改失败", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) { Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show() } finally { isLoading = false }
                            }
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        if (isLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text("确认修改", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

// ==================================================================================
//  高级版弹窗组件 3：修改联系电话
// ==================================================================================
@Composable
fun PhoneDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp), color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 20.dp, start = 20.dp, end = 20.dp)) {
                    Text("绑定联系号码", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.align(Alignment.Center))
                    Icon(imageVector = Icons.Default.Close, contentDescription = "关闭", tint = TextSecondary, modifier = Modifier.align(Alignment.CenterEnd).clickable { onDismiss() })
                }
                Spacer(modifier = Modifier.height(16.dp))

                Box(modifier = Modifier.fillMaxWidth().background(BrandYellow.copy(alpha = 0.1f)).padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text("用于紧急业务联络，避免资产损失", fontSize = 12.sp, color = BrandYellow)
                }

                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        placeholder = { Text("请输入真实的手机号码", color = Color.Gray.copy(0.6f), fontSize = 14.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlue, unfocusedBorderColor = Color(0xFFE2E8F0),
                            focusedContainerColor = Color.White, unfocusedContainerColor = BgGray.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    )

                    Spacer(modifier = Modifier.height(28.dp))
                    Button(
                        onClick = {
                            if (phone.isEmpty()) { Toast.makeText(context, "请输入手机号", Toast.LENGTH_SHORT).show(); return@Button }
                            isLoading = true
                            coroutineScope.launch {
                                try {
                                    val response = ApiClient.api.changePhone(SignUtils.signParams(mutableMapOf("phone" to phone)))
                                    if (response.code == 200) { Toast.makeText(context, "绑定成功", Toast.LENGTH_SHORT).show(); onDismiss() } else Toast.makeText(context, response.msg ?: "绑定失败", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) { Toast.makeText(context, "网络错误", Toast.LENGTH_SHORT).show() } finally { isLoading = false }
                            }
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        if (isLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text("立即绑定", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==========================================
// 高级版辅助组件：密码输入框
// ==========================================
@Composable
fun PasswordInputField(value: String, onValueChange: (String) -> Unit, placeholder: String, isNumber: Boolean) {
    var passwordVisible by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = Color.Gray.copy(0.6f), fontSize = 14.sp) },
        singleLine = true,
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = if (isNumber) KeyboardType.NumberPassword else KeyboardType.Password),
        trailingIcon = {
            Text(
                text = if (passwordVisible) "隐藏" else "显示",
                color = BrandBlue,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { passwordVisible = !passwordVisible }
                    .padding(8.dp)
            )
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BrandBlue,
            unfocusedBorderColor = Color(0xFFE2E8F0),
            focusedContainerColor = Color.White,
            unfocusedContainerColor = BgGray.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp)
    )
}