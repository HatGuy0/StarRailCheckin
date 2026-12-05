package com.mh.starrailcheckin.util

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 启动探针：进程最早期就把「走到哪一步」落到文件，用于定位「闪一下回桌面、无弹窗」这类
 * 抓不到 Java 异常的启动崩溃（原生崩溃会停在最后一个标记之后）。
 *
 * 落盘路径：`Android/data/<包名>/files/logs/boot.log`，每次进程启动追加一段并带序号。
 * 全程 runCatching，探针本身绝不抛异常。
 */
object BootTrace {

    private var seq = 0

    fun mark(context: Context?, step: String) {
        runCatching {
            val ctx = context ?: return
            val dir = File(ctx.getExternalFilesDir(null), "logs").apply { mkdirs() }
            val f = File(dir, "boot.log")
            val ts = SimpleDateFormat("HH:mm:ss.SSS", Locale.CHINA).format(Date())
            val n = seq++
            java.io.FileWriter(f, true).use {
                it.append("$ts #$n $step\n")
            }
        }
    }
}
