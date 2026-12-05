package com.mh.starrailcheckin.util

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.github.gzuliyujiang.oaid.DeviceID
import com.github.gzuliyujiang.oaid.DeviceIdentifier
import org.json.JSONObject

/**
 * 设备环境采集：供 getFp 签发指纹使用。
 *
 * 除 OAID 外均可由系统 Build 直接读取；OAID 在 Android 10+ 不对外开放，
 * 这里先尝试系统设置与厂商 ContentProvider，取不到时返回空串，
 * 由用户在诊断面板手动补一行（比安装第三方工具轻得多）。
 */
object DeviceEnvHelper {

    fun autoJson(context: Context): JSONObject = JSONObject().apply {
        put("deviceModel", Build.MODEL)
        put("androidVersion", Build.VERSION.RELEASE)
        put("deviceFingerprint", Build.FINGERPRINT)
        put("deviceName", Build.DEVICE)
        put("deviceBoard", Build.BOARD)
        put("deviceProduct", Build.PRODUCT)
        put("oaid", readOaid(context))
    }

    /** Android 版 org.json 会把 "/" 序列化成 "\/"，对外展示与落盘统一还原成 "/"。 */
    fun normalize(json: String): String = json.replace("\\/", "/")

    /** 采集结果的可读文本（已归一化转义），供诊断面板直接展示/保存。 */
    fun autoJsonText(context: Context): String = normalize(autoJson(context).toString())

    /** 依次尝试：厂商适配库（MSA 等） → 系统设置 oaid 字段 → 各厂商 ContentProvider。 */
    fun readOaid(context: Context): String {
        // 1) 开源 Android_CN_OAID：内置 MSA 与小米/华为/荣耀/OPPO/vivo/三星/魅族等通道
        runCatching {
            val app = context.applicationContext as? android.app.Application
            if (app != null) DeviceIdentifier.register(app)
            if (DeviceID.supportedOAID(context)) DeviceIdentifier.getOAID(context) else ""
        }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }

        val cr = context.contentResolver
        runCatching { Settings.Secure.getString(cr, "oaid") }
            .getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
        runCatching { Settings.Global.getString(cr, "oaid") }
            .getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }

        val providers = listOf(
            "content://com.miui.analytics/oaid",
            "content://com.huawei.hwid/oaid",
            "content://com.oplus.ocs/oaid",
            "content://com.vivo.vms/oaid",
            "content://com.samsung.android.deviceidservice/oaid"
        )
        for (uri in providers) {
            runCatching {
                cr.call(Uri.parse(uri), "get_oaid", null, null)?.getString("oaid")
            }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return ""
    }
}
