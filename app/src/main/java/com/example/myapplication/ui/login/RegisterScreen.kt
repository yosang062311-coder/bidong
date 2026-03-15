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
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import com.google.accompanist.systemuicontroller.rememberSystemUiController

// ----------------------------------------------------------------
// 极简亮色配色 (与 LoginScreen 保持绝对统一)
// ----------------------------------------------------------------
object RegisterColors {
    val Background = Color.White
    val TextPrimary = Color(0xFF1E293B)
    val TextSecondary = Color(0xFF94A3B8)
    val BrandColor = Color(0xFF3B82F6) // 品牌活力蓝

    val InputBackground = Color(0xFFF1F5F9)
    val ErrorRed = Color(0xFFEF4444)
}

@Composable
fun RegisterScreen(navController: NavController, viewModel: RegisterViewModel = viewModel()) {
    var nickname by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }
    var captcha by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // 每个输入框的错误状态
    var nicknameError by remember { mutableStateOf("") }
    var accountError by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf("") }
    var inviteCodeError by remember { mutableStateOf("") }
    var captchaError by remember { mutableStateOf("") }
    var generalError by remember { mutableStateOf("") }

    val systemUiController = rememberSystemUiController()
    SideEffect {
        // 配合纯白背景，状态栏文字颜色设为深色
        systemUiController.setSystemBarsColor(
            color = Color.Transparent,
            darkIcons = true
        )
    }

    // 监听 ViewModel 返回的错误信息进行分发
    LaunchedEffect(viewModel.registerMessage.value) {
        val msg = viewModel.registerMessage.value
        if (msg.isNotEmpty()) {
            when {
                msg.contains("成功") -> { /* 成功时无需红字 */ }
                msg.contains("验证码") -> captchaError = msg
                msg.contains("密码") -> passwordError = msg
                msg.contains("账号") || msg.contains("用户") -> accountError = msg
                msg.contains("昵称") -> nicknameError = msg
                msg.contains("邀请码") -> inviteCodeError = msg
                else -> generalError = msg
            }
            viewModel.registerMessage.value = ""
        }
    }

    LaunchedEffect(Unit) {
        viewModel.fetchCaptcha()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RegisterColors.Background)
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

            Spacer(modifier = Modifier.height(60.dp))

            // 极简标题区域
            Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "注册账号",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = RegisterColors.TextPrimary,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "加入币动，开启您的专属管理",
                    fontSize = 14.sp,
                    color = RegisterColors.TextSecondary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            RegisterCleanTextField(
                value = nickname,
                onValueChange = { nickname = it; nicknameError = "" },
                placeholder = "请输入昵称",
                errorMessage = nicknameError
            )

            Spacer(modifier = Modifier.height(16.dp))

            RegisterCleanTextField(
                value = account,
                onValueChange = { account = it; accountError = "" },
                placeholder = "请输入账号",
                errorMessage = accountError
            )

            Spacer(modifier = Modifier.height(16.dp))

            RegisterCleanTextField(
                value = password,
                onValueChange = { password = it; passwordError = "" },
                placeholder = "请输入密码",
                isPassword = true,
                passwordVisible = passwordVisible,
                onPasswordToggle = { passwordVisible = !passwordVisible },
                errorMessage = passwordError
            )

            Spacer(modifier = Modifier.height(16.dp))

            RegisterCleanTextField(
                value = inviteCode,
                onValueChange = { inviteCode = it; inviteCodeError = "" },
                placeholder = "请输入邀请码",
                errorMessage = inviteCodeError
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    RegisterCleanTextField(
                        value = captcha,
                        onValueChange = { captcha = it; captchaError = "" },
                        placeholder = "验证码",
                        errorMessage = captchaError
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RegisterColors.InputBackground)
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
                        Text("点击刷新", color = RegisterColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }

            // 登录跳转
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier.clickable {
                        navController.navigate("login") { popUpTo("login") { inclusive = true } }
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "已有账号？", color = RegisterColors.TextSecondary, fontSize = 13.sp)
                    Text(text = "去登录", color = RegisterColors.BrandColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // 全局错误提示
            AnimatedVisibility(
                visible = generalError.isNotEmpty(),
                enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                exit = fadeOut(tween(200)) + shrinkVertically(tween(200))
            ) {
                Text(
                    text = generalError,
                    color = if (generalError.contains("成功")) Color(0xFF10B981) else RegisterColors.ErrorRed,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }

            Button(
                onClick = {
                    nicknameError = ""
                    accountError = ""
                    passwordError = ""
                    inviteCodeError = ""
                    captchaError = ""
                    generalError = ""

                    var isValid = true
                    if (nickname.isEmpty()) { nicknameError = "请输入昵称"; isValid = false }
                    if (account.isEmpty()) { accountError = "请输入账号"; isValid = false }
                    if (password.isEmpty()) { passwordError = "请输入密码"; isValid = false }
                    if (inviteCode.isEmpty()) { inviteCodeError = "请输入邀请码"; isValid = false }
                    if (captcha.isEmpty()) { captchaError = "请输入验证码"; isValid = false }

                    if (isValid) {
                        viewModel.doRegister(nickname, account, password, inviteCode, captcha) {
                            navController.navigate("login") {
                                popUpTo("login") { inclusive = true }
                            }
                        }
                    }
                },
                enabled = !viewModel.isLoading.value,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RegisterColors.BrandColor,
                    contentColor = Color.White,
                    disabledContainerColor = RegisterColors.BrandColor.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                if (viewModel.isLoading.value) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Text("立 即 注 册", fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }

            Spacer(modifier = Modifier.height(50.dp))
        }
    }
}

// ----------------------------------------------------------------
// 极简输入框组件 (去图标，柔和底色，与 LoginScreen 保持一致)
// ----------------------------------------------------------------
@Composable
fun RegisterCleanTextField(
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
            placeholder = { Text(text = placeholder, color = RegisterColors.TextSecondary, fontSize = 15.sp) },
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(color = RegisterColors.TextPrimary, fontSize = 16.sp),
            visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = if (isPassword) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,

            // 右侧密码眼睛文字版
            trailingIcon = if (isPassword) {
                {
                    Text(
                        text = if (passwordVisible) "隐藏" else "显示",
                        color = RegisterColors.BrandColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                                onPasswordToggle?.invoke()
                            }
                            .padding(8.dp)
                    )
                }
            } else null,

            colors = TextFieldDefaults.colors(
                focusedContainerColor = RegisterColors.InputBackground,
                unfocusedContainerColor = RegisterColors.InputBackground,
                disabledContainerColor = RegisterColors.InputBackground,
                cursorColor = RegisterColors.BrandColor,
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
                color = RegisterColors.ErrorRed,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 12.dp, top = 6.dp)
            )
        }
    }
}