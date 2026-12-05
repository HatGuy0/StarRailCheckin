package com.mh.starrailcheckin.ui.gacha

import com.mh.starrailcheckin.ui.components.snack
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import com.mh.starrailcheckin.ui.components.NavEventOwnerHost
import com.mh.starrailcheckin.ui.profile.EnkaNameMap
import com.mh.starrailcheckin.ui.theme.StarRailCheckinTheme
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import top.yukonga.miuix.kmp.basic.Scaffold
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.graphics.Color

/**
 * 跃迁抽卡统计页（D-3 Compose 化）。
 * 业务口径与旧 View 版一致：卡池分类 / 保底水位 / 歪率 / 指标 / 明细 / 保底详情 / 累计统计 / 长图分享。
 * 统计计算下沉到 [GachaStats]，列表项在 [GachaRows]，规划弹窗在 [GachaPlanDialog]，本类只做宿主与分享。
 * 配色走主题色板，跟随系统深浅。
 */
class GachaShowcaseActivity : AppCompatActivity() {

    private var headerUid = ""
    private var headerRegion = ""
    private var recordsJson = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val raw = intent.getStringExtra("records_json").orEmpty()
        recordsJson = raw
        if (raw.isBlank()) {
            finish()
            return
        }
        val arr = try {
            JSONArray(raw)
        } catch (e: Exception) {
            snack(this, "抽卡记录数据已损坏，无法查看")
            finish()
            return
        }
        val rawObjects = mutableListOf<JSONObject>()
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { rawObjects.add(it) }
        headerUid = intent.getStringExtra("uid").orEmpty()
        headerRegion = intent.getStringExtra("region").orEmpty()

        EnkaNameMap.load(applicationContext)
        // 卡池表三层结构：内置基线先可用，云端覆盖后台刷新
        GachaBannerRepo.init(applicationContext)
        val stats = GachaStats(GachaRecordParser.parseAll(rawObjects))

        setContent {
            NavEventOwnerHost {
                StarRailCheckinTheme() {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        GachaShowcaseScreen(
                            stats = stats,
                            headerUid = headerUid,
                            headerRegion = headerRegion,
                            onBack = { finish() },
                            onShare = { shareLongImage() }
                        )
                    }
                }
            }
        }
    }

    /** 生成 1080 宽统计长图并调起系统分享；逻辑委托 [GachaShareHelper]，与栈内展示页共用同一实现。 */
    private fun shareLongImage() {
        GachaShareHelper.share(
            context = this,
            scope = CoroutineScope(Dispatchers.Main.immediate),
            recordsJson = recordsJson,
            uid = headerUid,
            region = headerRegion
        )
    }
}
