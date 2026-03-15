package com.example.myapplication.ui.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.myapplication.utils.AuthManager
import com.google.accompanist.systemuicontroller.rememberSystemUiController

// ----------------------------------------------------------------
// 极简亮色配色
// ----------------------------------------------------------------
object LoginColors {
    val Background = Color.White
    val TextPrimary = Color(0xFF1E293B) // 深灰，比纯黑更有质感
    val TextSecondary = Color(0xFF94A3B8) // 浅灰注释
    val BrandColor = Color(0xFF3B82F6) // 品牌活力蓝

    val InputBackground = Color(0xFFF1F5F9) // 极浅的灰色输入框底色
    val ErrorRed = Color(0xFFEF4444)
}

@Composable
fun LoginScreen(navController: NavController, viewModel: LoginViewModel = viewModel()) {
    var account by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var captcha by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var accountError by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf("") }
    var captchaError by remember { mutableStateOf("") }
    var generalError by remember { mutableStateOf("") }

    val systemUiController = rememberSystemUiController()
    SideEffect {
        // 配合纯白背景，状态栏文字颜色设为深色 (darkIcons = true)
        systemUiController.setSystemBarsColor(
            color = Color.Transparent,
            darkIcons = true
        )
    }

    LaunchedEffect(viewModel.loginMessage.value) {
        val msg = viewModel.loginMessage.value
        if (msg.isNotEmpty()) {
            when {
                msg.contains("成功") -> { /* 成功时无需显示红字 */ }
                msg.contains("验证码") -> captchaError = msg
                msg.contains("密码") -> passwordError = msg
                msg.contains("账号") || msg.contains("用户") -> accountError = msg
                else -> generalError = msg
            }
            viewModel.loginMessage.value = ""
        }
    }

    LaunchedEffect(Unit) {
        viewModel.fetchCaptcha()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LoginColors.Background) // 纯净白底
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 32.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {

            Spacer(modifier = Modifier.height(100.dp))

            // 极简标题区域
            Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "欢迎登录",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoginColors.TextPrimary,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "登录以继续使用币动",
                    fontSize = 14.sp,
                    color = LoginColors.TextSecondary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(50.dp))

            // 表单区域
            CleanTextField(
                value = account,
                onValueChange = { account = it; accountError = "" },
                placeholder = "账号",
                errorMessage = accountError
            )

            Spacer(modifier = Modifier.height(20.dp))

            CleanTextField(
                value = password,
                onValueChange = { password = it; passwordError = "" },
                placeholder = "密码",
                isPassword = true,
                passwordVisible = passwordVisible,
                onPasswordToggle = { passwordVisible = !passwordVisible },
                errorMessage = passwordError
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 验证码行
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    CleanTextField(
                        value = captcha,
                        onValueChange = { captcha = it; captchaError = "" },
                        placeholder = "验证码",
                        errorMessage = captchaError
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                // 验证码图片框
                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LoginColors.InputBackground)
                        .clickable { viewModel.fetchCaptcha() },
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = viewModel.captchaBitmap.value
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "验证码",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Text("点击刷新", color = LoginColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }

            // 注册跳转
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier.clickable { navController.navigate("register") },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "没有账号？", color = LoginColors.TextSecondary, fontSize = 13.sp)
                    Text(text = "去注册", color = LoginColors.BrandColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // 全局错误提示
            AnimatedVisibility(
                visible = generalError.isNotEmpty(),
                enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                exit = fadeOut(tween(200)) + shrinkVertically(tween(200))
            ) {
                Text(
                    text = generalError,
                    color = if (generalError.contains("成功")) Color(0xFF10B981) else LoginColors.ErrorRed,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }

            // 极简饱满按钮
            Button(
                onClick = {
                    accountError = ""
                    passwordError = ""
                    captchaError = ""
                    generalError = ""

                    var isValid = true
                    if (account.isEmpty()) { accountError = "请输入账号"; isValid = false }
                    if (password.isEmpty()) { passwordError = "请输入密码"; isValid = false }
                    if (captcha.isEmpty()) { captchaError = "请输入验证码"; isValid = false }

                    if (isValid) {
                        viewModel.doLogin(account, password, captcha) { token ->
                            AuthManager.login(token)
                            navController.navigate("home") {
                                popUpTo("login") { inclusive = true }
                            }
                        }
                    }
                },
                enabled = !viewModel.isLoading.value,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LoginColors.BrandColor,
                    contentColor = Color.White,
                    disabledContainerColor = LoginColors.BrandColor.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(12.dp), // 微小圆角，更显精致
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                if (viewModel.isLoading.value) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Text("登录", fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }

            Spacer(modifier = Modifier.height(50.dp))
        }
    }
}

// ----------------------------------------------------------------
// 极简输入框组件 (去图标，柔和底色)
// ----------------------------------------------------------------
@Composable
fun CleanTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onPasswordToggle: (() -> Unit)? = null,
    errorMessage: String = ""
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(text = placeholder, color = LoginColors.TextSecondary, fontSize = 15.sp) },
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(color = LoginColors.TextPrimary, fontSize = 16.sp),
            visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = if (isPassword) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,

            // 右侧密码眼睛文字版
            trailingIcon = if (isPassword) {
                {
                    Text(
                        text = if (passwordVisible) "隐藏" else "显示",
                        color = LoginColors.BrandColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {
                                onPasswordToggle?.invoke()
                            }
                            .padding(8.dp)
                    )
                }
            } else null,

            colors = TextFieldDefaults.colors(
                focusedContainerColor = LoginColors.InputBackground,
                unfocusedContainerColor = LoginColors.InputBackground,
                disabledContainerColor = LoginColors.InputBackground,
                cursorColor = LoginColors.BrandColor,
                // 去掉所有的底部线条
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        )

        // 错误提示动画
        AnimatedVisibility(
            visible = errorMessage.isNotEmpty(),
            enter = fadeIn(tween(200)) + expandVertically(tween(200)),
            exit = fadeOut(tween(200)) + shrinkVertically(tween(200))
        ) {
            Text(
                text = errorMessage,
                color = LoginColors.ErrorRed,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 12.dp, top = 6.dp)
            )
        }
    }
}