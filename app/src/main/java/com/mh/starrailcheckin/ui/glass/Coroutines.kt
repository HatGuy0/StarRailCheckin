package com.mh.starrailcheckin.ui.glass

internal suspend fun awaitFrame() {
    kotlinx.coroutines.android.awaitFrame()
}
