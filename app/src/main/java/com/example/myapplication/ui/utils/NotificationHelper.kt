package com.example.myapplication.utils

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.myapplication.MainActivity

object NotificationHelper {
    // 这个 ID 不能随便改，如果改了，之前在手机上创建的旧渠道就作废了
    private const val CHANNEL_ID = "new_order_channel_v2"

    // 创建通知渠道（Android 8.0 以上必须）
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "新订单强提醒"
            val descriptionText = "当有新订单时发出横幅及震动提醒"

            // 必须是 IMPORTANCE_HIGH 才能弹出横幅
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                // 【核心优化】：开启震动和闪光灯，强迫系统认为这是重要通知，增加弹出横幅的概率
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 250, 250)
            }
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    // 发送通知
    fun showNewOrderNotification(context: Context, orderNo: String) {
        // Android 13+ 权限检查
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        // 核心：点击通知时，唤醒 MainActivity，并塞入一个跳转指令
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            // 【核心修改】：精准跳转到你的底部导航订单页
            putExtra("navigate_to", "orders")
        }

        // 使用单号的 hashCode 作为 RequestCode，保证点击事件一一对应
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context,
            orderNo.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // 后续请替换成你 app 的 logo (R.mipmap.ic_launcher)
            .setContentTitle("收到新订单！")
            .setContentText("订单号: $orderNo，请及时处理")
            .setPriority(NotificationCompat.PRIORITY_HIGH) // 设置高优先级
            .setDefaults(Notification.DEFAULT_ALL) // 【核心优化】：使用系统默认的提示音和震动
            .setContentIntent(pendingIntent) // 绑定点击事件
            .setAutoCancel(true) // 点击后自动消失

        with(NotificationManagerCompat.from(context)) {
            notify(orderNo.hashCode(), builder.build())
        }
    }
}