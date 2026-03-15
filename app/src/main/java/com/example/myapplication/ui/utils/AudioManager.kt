package com.example.myapplication.utils

import android.content.Context
import android.media.MediaPlayer
import com.example.myapplication.R

object AudioManager {
    private var mediaPlayer: MediaPlayer? = null
    private var currentPlayingOrderNo: String? = null

    // 严谨的状态检查
    private val isCurrentlyPlaying: Boolean
        get() = try {
            mediaPlayer?.isPlaying == true
        } catch (e: Exception) {
            false
        }

    @Synchronized
    fun requestAudioPlayback(context: Context, orderNo: String) {
        // 【核心防御】：只要这首音频已经在播，并且单号没变，直接 return 无视请求！
        // 这样外部不管每秒发多少次请求，都不会打断正在播放的音频，让它完整循环。
        if (isCurrentlyPlaying && currentPlayingOrderNo == orderNo) {
            return
        }

        // 换了新订单或者之前没在播，先清理旧资源
        stopAllInternal()

        try {
            currentPlayingOrderNo = orderNo
            mediaPlayer = MediaPlayer.create(context, R.raw.order_warning)

            // 【系统级循环】：把循环播放的控制权交给 Android 底层
            // 它会自动根据音频的真实长度（7秒或120秒）播放完后再无缝重头播！
            mediaPlayer?.isLooping = true

            mediaPlayer?.start()
        } catch (e: Exception) {
            e.printStackTrace()
            resetState()
        }
    }

    @Synchronized
    fun stopAudio(orderNo: String) {
        // 只有当请求停止的单号，正是正在响的单号时，才执行停止
        if (currentPlayingOrderNo == orderNo) {
            stopAllInternal()
        }
    }

    @Synchronized
    fun stopAll() {
        stopAllInternal()
    }

    private fun stopAllInternal() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            resetState()
        }
    }

    private fun resetState() {
        mediaPlayer = null
        currentPlayingOrderNo = null
    }
}