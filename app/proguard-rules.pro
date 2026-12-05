# ============================================================
# R8 / ProGuard 规则
# 现状：JSON 全部走 org.json 手动解析，无 Gson/Moshi/反射序列化；
# Activity/Service/Receiver 跳转均为编译期 ::class.java 引用，无类名反射。
# ============================================================

# ---- 应用四大组件（Manifest 注册；R8 通常自动保留，这里显式兜底类与成员） ----
-keepclasseswithmembers class com.mh.starrailcheckin.** extends android.app.Activity { *; }
-keepclasseswithmembers class com.mh.starrailcheckin.** extends android.content.BroadcastReceiver { *; }
-keepclasseswithmembers class com.mh.starrailcheckin.** extends android.app.Service { *; }
-keepclasseswithmembers class com.mh.starrailcheckin.** extends android.accessibilityservice.AccessibilityService { *; }

# ---- Room / WorkManager：Room 用 canonicalName 反射加载生成的 *_Impl 数据库实现类。
# 混淆后类名被改，Room.getGeneratedImplementation 直接抛
# "Failed to create an instance of class androidx.work.impl.WorkDatabase.canonicalName"
# （P0/P1 两版启动闪退的根因，2026-12-01 真机 dropbox 栈确认） ----
-keep class * extends androidx.room.RoomDatabase { *; }
-keepnames class * extends androidx.room.RoomDatabase
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>(...);
}

# ---- WorkManager Worker：框架按类名反射实例化，保留类与双参构造函数 ----
-keep class com.mh.starrailcheckin.util.*Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# ---- 第三方库可选缺失类告警抑制（库自带 consumer 规则，这里仅降噪） ----
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn com.yalantis.ucrop.**
-dontwarn com.google.zxing.**

# ---- SMTP 邮件推送（android-mail）：Provider / 会话类经反射加载，整体保留 ----
-keep class javax.mail.** { *; }
-keep class com.sun.mail.** { *; }
-dontwarn javax.mail.**
-dontwarn com.sun.mail.**

# ============================================================
# 稳定性兜底（2026-11-29，混淆包启动闪退排查）
# 1) 关掉 R8 优化：优化阶段的类合并/内联是 Compose + 玻璃着色器这类
#    "大量内联 + 静态初始化" 代码最容易出隐性崩溃的环节。
# 2) 保留注解与签名属性：Compose / Kotlin / 一些库靠注解与泛型签名工作。
# 3) 保住 miuix（玻璃/模糊/着色器）与 OAID 联盟 SDK 的实现类，
#    它们内部有按类名/字符串查类的逻辑，混淆后会炸在 Application 启动阶段。
# ============================================================
-dontoptimize
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,AnnotationDefault

# P1：从「整个 Miuix 全保」降级为「保名不保体」——R8 仍可裁剪未被引用的成员与类，
# 但保留类名/成员名，给内部按字符串查类的地方兜底。崩了再按崩溃栈逐个补 -keep。
-keepnames class top.yukonga.miuix.**
# 玻璃/模糊/着色器：RenderEffect + RuntimeShader 静态初始化，成员名与签名必须完整
-keepclassmembers class top.yukonga.miuix.kmp.glass.** { *; }
-keepclassmembers class top.yukonga.miuix.kmp.blur.** { *; }
-keepclassmembers class top.yukonga.miuix.kmp.material.** { *; }
-keepclassmembers class top.yukonga.miuix.kmp.squircle.** { *; }
-keep class com.bun.** { *; }
-keep class com.asus.msa.** { *; }
-keep class com.heytap.openid.** { *; }
-keep class com.huawei.hms.ads.identifier.** { *; }
-keep class com.samsung.android.deviceidservice.** { *; }
-keep class com.miui.deviceid.** { *; }
-keep class com.zui.opendeviceidlibrary.** { *; }

-keepclassmembers class * implements android.os.Parcelable { *; }

# 不再对整个 App 包保留类名/成员名：普通业务类、网络模型、工具类允许 R8 重命名。
# 必须保留的组件已在上方按 Activity / Receiver / Service / Worker / Room / Parcelable 窄规则兜底。
