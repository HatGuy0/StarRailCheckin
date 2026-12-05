package com.mh.starrailcheckin.ui.gacha

import com.mh.starrailcheckin.ui.components.snack
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.core.content.FileProvider
import com.mh.starrailcheckin.util.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * 抽卡统计长图分享：IO 线程生成 1080 宽长图并落盘，主线程经 FileProvider 调起系统分享。
 * 与旧 GachaShowcaseActivity.shareLongImage 口径一致；不持有 Activity 实例，栈内 Composable 与壳均可调用。
 */
internal object GachaShareHelper {

    fun share(
        context: Context,
        scope: CoroutineScope,
        recordsJson: String,
        uid: String,
        region: String
    ) {
        snack(context, "正在生成长图…")
        scope.launch(Dispatchers.IO) {
            try {
                val jade = Prefs.gachaJade(context)
                val pass = Prefs.gachaPass(context)
                val std = Prefs.gachaStd(context)
                val bmp = GachaShareImage.create(recordsJson, uid, region, jade, pass, std)
                val dir = File(context.getExternalFilesDir("exports"), "gacha").apply { mkdirs() }
                val file = File(dir, "gacha_share_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bmp.recycle()
                withContext(Dispatchers.Main) {
                    val uri = FileProvider.getUriForFile(
                        context, "${context.packageName}.fileprovider", file
                    )
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "分享抽卡统计长图"))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    snack(context, "生成长图失败：${e.message}")
                }
            }
        }
    }
}
