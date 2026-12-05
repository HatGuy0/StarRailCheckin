package com.mh.starrailcheckin.util

import android.content.Context
import com.mh.starrailcheckin.network.MicaApi
import org.json.JSONArray
import org.json.JSONObject

/**
 * 开拓力卡片缓存读写：前台「我的」页与后台 [StaminaMonitor] 共用，避免两份序列化逻辑漂移。
 * 缓存按当前 UID 归属，UID 不一致视为失效。
 */
object StaminaCache {

    fun write(context: Context, uid: String, info: MicaApi.StaminaInfo) {
        if (uid.isBlank()) return
        val expArr = JSONArray()
        info.expeditions.forEach { e ->
            expArr.put(
                JSONObject()
                    .put("name", e.name)
                    .put("status", e.status)
                    .put("remainingTime", e.remainingTime)
            )
        }
        val json = runCatching {
            JSONObject()
                .put("uid", uid)
                .put("current", info.current)
                .put("max", info.max)
                .put("recover", info.recoverTimeSec)
                .put("expeditions", expArr)
                .put("reserve", info.reserve)
                .put("reserveMax", info.reserveMax)
                .put("train", info.trainScore)
                .put("trainMax", info.trainMax)
                .put("cocoon", info.cocoonCnt)
                .put("cocoonLimit", info.cocoonLimit)
                .put("rogue", info.rogueScore)
                .put("rogueMax", info.rogueMax)
                .toString()
        }.getOrNull() ?: return
        Prefs.setStaminaCache(context, json)
    }

    fun read(context: Context, uid: String): MicaApi.StaminaInfo? {
        if (uid.isBlank()) return null
        val raw = Prefs.staminaCache(context)
        if (raw.isBlank()) return null
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        if (o.optString("uid") != uid) return null
        val expArr = o.optJSONArray("expeditions")
        val expeditions = (0 until (expArr?.length() ?: 0)).mapNotNull { i ->
            val e = expArr?.optJSONObject(i) ?: return@mapNotNull null
            MicaApi.ExpeditionInfo(
                remainingTime = e.optLong("remainingTime", 0),
                status = e.optString("status", ""),
                name = e.optString("name", "")
            )
        }
        return MicaApi.StaminaInfo(
            current = o.optInt("current", 0),
            max = o.optInt("max", 240),
            recoverTimeSec = o.optLong("recover", 0),
            expeditions = expeditions,
            reserve = o.optInt("reserve", 0),
            reserveMax = o.optInt("reserveMax", 2400),
            trainScore = o.optInt("train", 0),
            trainMax = o.optInt("trainMax", 500),
            cocoonCnt = o.optInt("cocoon", 0),
            cocoonLimit = o.optInt("cocoonLimit", 3),
            rogueScore = o.optInt("rogue", 0),
            rogueMax = o.optInt("rogueMax", 18000)
        )
    }
}
