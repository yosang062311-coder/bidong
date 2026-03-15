package com.example.myapplication.utils

import android.content.Context
import android.content.SharedPreferences

object AuthManager {
    private const val PREF_NAME = "app_prefs"
    private const val KEY_TOKEN = "token"

    private var prefs: SharedPreferences? = null

    // 1. 初始化（让管家拿到手机硬盘的读写权限）
    fun init(context: Context) {
        // 使用 applicationContext 防止内存泄漏
        prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    // 2. 存入真实的 Token
    fun login(token: String) {
        prefs?.edit()?.putString(KEY_TOKEN, token)?.apply()
    }

    // 3. 拿出 Token（以后请求其他需要登录的接口时，直接调这个方法拿）
    fun getToken(): String {
        return prefs?.getString(KEY_TOKEN, "") ?: ""
    }

    // 4. 判断是否处于登录状态
    fun isLoggedIn(): Boolean {
        return getToken().isNotEmpty()
    }

    // 5. 退出登录（清空硬盘里的 Token）
    fun logout() {
        prefs?.edit()?.remove(KEY_TOKEN)?.apply()
    }
}