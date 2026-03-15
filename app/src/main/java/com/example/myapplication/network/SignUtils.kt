package com.example.myapplication.network

import java.security.MessageDigest
import java.util.TreeMap

object SignUtils {
    // 你的全局密钥
    private const val SECRET_KEY = "CeNty2QvPnzJrdHj5ijmw8JFvV34YjiQW6qYGhK3tbwCm72feJcrxvVjBhHY3XcP"
    // 你的平台
    private const val PLATFORM = "android"
    // 【新增】全局默认的 rid，以后修改直接改这里即可
    private const val DEFAULT_RID = "60601"

    /**
     * MD5 加密扩展函数
     */
    private fun String.md5(): String {
        val bytes = MessageDigest.getInstance("MD5").digest(this.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * 生成签名并返回最终的参数 Map
     * 【修改】参数 rid 默认赋值为 DEFAULT_RID。如果外面传了别的值，就用外面的；没传就用默认的。
     */
    fun signParams(params: MutableMap<String, String>, rid: String = DEFAULT_RID): Map<String, String> {
        // 1. 补充公共参数
        params["platform"] = PLATFORM
        val timestamp = System.currentTimeMillis().toString()
        params["timestamp"] = timestamp

        // 只要 rid 不为空，就塞进请求参数里
        if (rid.isNotEmpty()) {
            params["rid"] = rid
        }

        // 确保移除可能存在的旧 sign
        params.remove("sign")

        // 2. 生成动态的 secret_key
        val dynamicKey = (timestamp + SECRET_KEY).md5().lowercase() + SECRET_KEY

        // 3. 按 Key 字母顺序排序
        val sortedParams = TreeMap(params)

        // 4. 拼接字符串
        val sb = StringBuilder()
        for ((key, value) in sortedParams) {
            sb.append("${key.lowercase()}=$value&")
        }

        // 5. 拼接动态 key
        sb.append("key=$dynamicKey")

        // 6. 生成最终签名，转为大写
        val finalSign = sb.toString().md5().uppercase()

        // 7. 将签名放回参数里
        params["sign"] = finalSign

        return params
    }
}