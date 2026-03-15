package com.example.myapplication.network

import com.example.myapplication.utils.AuthManager // 【新增】导入你的管家
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {
    // 换成了你刚才日志里跑通的真实地址
    private const val BASE_URL = "https://memberapi.hkingpay.top/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // 【核心新增】创建一个拦截器，专门负责给所有请求戴上“帽子”（请求头）
    private val headerInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()

        // 1. 从你的本地硬盘里把登录时存入的 token 拿出来
        val token = AuthManager.getToken()

        // 2. 开始改造原有的请求
        val requestBuilder = originalRequest.newBuilder()

        // 3. 只要 token 不为空（说明已经登录了），就把它塞进头部
        if (token.isNotEmpty()) {
            requestBuilder.addHeader("x-csrf-token", token)
        }

        // 4. 把改造好的请求发出去
        val newRequest = requestBuilder.build()
        chain.proceed(newRequest)
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(headerInterceptor)  // 【必须加在这里】先把 Token 塞进去
        .addInterceptor(loggingInterceptor) // 然后再让日志拦截器打印出来，这样你就能在日志里看到它了
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val api: ApiService = retrofit.create(ApiService::class.java)
}