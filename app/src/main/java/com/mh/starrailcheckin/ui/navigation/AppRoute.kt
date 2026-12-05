package com.mh.starrailcheckin.ui.navigation

/**
 * D4 导航重栈的类型化目的地（Navigation3 路由 key）。
 *
 * 约定：
 * - 路由 key 只承载可序列化的轻量参数（id / 索引 / 短字符串）；
 * - 大 JSON（`raw_json` / `records_json`）与解析后的模型实例（如 `EnkaEnvelope`）
 *   **不进路由 key**，由栈宿主持有共享，目的地按引用 / 会话标识访问，避免序列化与重复解析；
 * - 所有 key 均为 `data object` / `data class`，自动具备 equals / hashCode，满足 Navigation3
 *   对 Scene 可唯一标识的要求。
 *
 * 分批：Root 根目的地先行；P1 迁无参 / 轻参二级页与抽卡、公告；P2 迁角色 / Enka 链路。
 * 引导流保留独立启动壳，不进本栈。
 */
sealed interface AppRoute {

    /** 主栈根目的地：4 tab 宿主；底栏 / Rail / 抽屉导航均在根目的地内，现有布局不动。 */
    data object Root : AppRoute

    // ---- P1：无参 / 轻参二级页 ----

    data object About : AppRoute
    data object OpenSource : AppRoute
    data class Policy(val type: String) : AppRoute
    data object More : AppRoute
    data object AccountManager : AppRoute
    data object ChallengeRecords : AppRoute
    data object Ledger : AppRoute

    // ---- 设置页分组二级子页（一级仅留入口，条目收纳到各子页） ----

    data object SettingsAccount : AppRoute
    data object SettingsHealth : AppRoute
    data object SettingsRemind : AppRoute
    data object SettingsStamina : AppRoute
    data object SettingsDisplay : AppRoute
    data object SettingsBackground : AppRoute
    data object SettingsPush : AppRoute

    // ---- P1：抽卡链路 ----

    data object GachaInput : AppRoute

    /**
     * 抽卡统计展示。`records_json` 为大字符串，宿主持有并按 [sessionId] 映射；
     * 路由 key 不携带原始 JSON。
     */
    data class GachaShowcase(val sessionId: String) : AppRoute

    // ---- P1：公告详情 ----

    data class AnnounceDetail(val postId: String, val title: String, val cover: String) : AppRoute

    // ---- P2：角色链路 ----

    data object AllCharacters : AppRoute
    data class AvatarDetail(val avatarId: Int) : AppRoute

    // ---- P2：Enka 链路（envelope 由栈宿主持有共享，路由不持 raw_json） ----

    data object EnkaInput : AppRoute
    data class EnkaShowcase(val sessionId: String) : AppRoute

    // 引导流（Welcome / Guide / Agreement / SetupDone）保留独立启动 Activity，
    // 不并入 Compose 主栈，故不在此定义对应路由。
}
