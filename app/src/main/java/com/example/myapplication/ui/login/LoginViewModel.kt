package com.example.myapplication.ui.login

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.SignUtils
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {
    var captchaBitmap = mutableStateOf<Bitmap?>(null)
        private set

    var captchaMessage = mutableStateOf("加载中...")
        private set

    var loginMessage = mutableStateOf("")

    // 【新增】用来控制转圈动画的状态
    var isLoading = mutableStateOf(false)
        private set

    var currentUuid = ""
        private set

    fun fetchCaptcha() {
        captchaBitmap.value = null
        captchaMessage.value = "加载中..."

        viewModelScope.launch {
            try {
                val rawParams = mutableMapOf<String, String>()
                val signedParams = SignUtils.signParams(rawParams, "60601")
                val response = ApiClient.api.getCaptcha(signedParams)

                if (response.code == 200 && response.data != null) {
                    currentUuid = response.data.key ?: ""
                    val base64String = response.data.img ?: ""
                    captchaBitmap.value = convertBase64ToBitmap(base64String)
                } else {
                    captchaMessage.value = "点击重试"
                }
            } catch (e: Exception) {
                e.printStackTrace()
                captchaMessage.value = "网络错误"
            }
        }
    }

    fun doLogin(account: String, pass: String, inputCaptcha: String, onSuccess: (String) -> Unit) {
        if (account.isEmpty() || pass.isEmpty() || inputCaptcha.isEmpty()) {
            return
        }
        if (currentUuid.isEmpty()) {
            loginMessage.value = "请先获取验证码"
            return
        }

        // 【修改】去掉原来那句红字提示，改成让转圈动画开始
        isLoading.value = true

        viewModelScope.launch {
            try {
                val rawParams = mutableMapOf(
                    "username" to account,
                    "password" to pass,
                    "code" to inputCaptcha,
                    "uuid" to currentUuid
                )

                val signedParams = SignUtils.signParams(rawParams, "60601")
                val response = ApiClient.api.login(signedParams)

                if (response.code == 200) {
                    loginMessage.value = "登录成功！"
                    val token = response.data?.token ?: ""
                    onSuccess(token)
                } else {
                    loginMessage.value = response.msg ?: "登录失败"
                    fetchCaptcha()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                loginMessage.value = "请求报错: ${e.message}"
            } finally {
                // 【新增】无论成功还是失败，最后都把转圈动画关掉
                isLoading.value = false
            }
        }
    }

    private fun convertBase64ToBitmap(base64Str: String): Bitmap? {
        return try {
            val cleanBase64 = if (base64Str.contains(",")) base64Str.split(",")[1] else base64Str
            val decodedBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}