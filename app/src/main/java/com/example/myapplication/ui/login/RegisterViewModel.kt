package com.example.myapplication.ui.login

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.SignUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class RegisterViewModel : ViewModel() {
    var captchaBitmap = mutableStateOf<Bitmap?>(null)
        private set

    var captchaMessage = mutableStateOf("加载中...")
        private set

    var registerMessage = mutableStateOf("")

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

    fun doRegister(
        nickname: String,
        account: String,
        pass: String,
        inviteCode: String,
        inputCaptcha: String,
        onSuccess: () -> Unit
    ) {
        if (nickname.isEmpty() || account.isEmpty() || pass.isEmpty() || inviteCode.isEmpty() || inputCaptcha.isEmpty()) {
            return
        }
        if (currentUuid.isEmpty()) {
            registerMessage.value = "请先获取验证码"
            return
        }

        // 让按钮开始转圈
        isLoading.value = true

        viewModelScope.launch {
            try {
                // 强制等待 1.5 秒
                delay(1500)

                val rawParams = mutableMapOf(
                    "nickname" to nickname,
                    "username" to account,
                    "password" to pass,
                    "invite_code" to inviteCode,
                    "code" to inputCaptcha,
                    "uuid" to currentUuid
                )

                val signedParams = SignUtils.signParams(rawParams, "60601")
                val response = ApiClient.api.register(signedParams)

                if (response.code == 200) {
                    registerMessage.value = "注册成功！"
                    onSuccess()
                } else {
                    registerMessage.value = response.msg ?: "注册失败"
                    fetchCaptcha()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                registerMessage.value = "请求报错: ${e.message}"
            } finally {
                // 无论成功失败，关闭转圈
                isLoading.value = false
            }
        }
    }

    private fun convertBase64ToBitmap(base64Str: String): Bitmap? {
        return try {
            val cleanBase64 = if (base64Str.contains(",")) {
                base64Str.split(",")[1]
            } else {
                base64Str
            }
            val decodedBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}