package com.mh.starrailcheckin.push.channels

/** 多目标拆分：字段值按逗号分隔，去空白与空项。 */
internal object MultiTarget {
    fun split(value: String): List<String> =
        value.split(",").map { it.trim() }.filter { it.isNotBlank() }
}
