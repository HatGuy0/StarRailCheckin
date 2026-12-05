import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

// 签名凭证从 local.properties 读取（该文件已被忽略，不入库）
val keystoreProps = Properties().apply {
    val local = rootProject.file("local.properties")
    if (local.exists()) local.inputStream().use { load(it) }
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.mh.starrailcheckin"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.mh.starrailcheckin"
        minSdk = 33
        targetSdk = 36
        versionCode = 95
        versionName = "2.31"
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("release.jks")
            storePassword = keystoreProps.getProperty("STORE_PASSWORD", "")
            keyAlias = keystoreProps.getProperty("KEY_ALIAS", "")
            keyPassword = keystoreProps.getProperty("KEY_PASSWORD", "")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        viewBinding = true
    }

    packaging {
        resources {
            excludes += listOf(
                "META-INF/NOTICE.md",
                "META-INF/NOTICE",
                "META-INF/LICENSE.md",
                "META-INF/LICENSE"
            )
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // Compose
    implementation("androidx.compose.ui:ui:1.13.0")
    implementation("androidx.compose.foundation:foundation:1.13.0")
    // 已全站改用 Miuix 组件与图标：不再依赖 material3 / material-icons-core
    implementation("androidx.activity:activity-compose:1.12.4")

    // Kyant0 backdrop 液态玻璃库（android 分支 1.0.6 配套 shapes 1.2.0）
    implementation("io.github.kyant0:backdrop:2.0.1")
    implementation("io.github.kyant0:shapes:1.2.1")

    // Miuix 组件库（偏好条目 / 弹窗等）
    implementation("top.yukonga.miuix.kmp:miuix-ui-android:0.9.5-rc02")
    // Miuix 偏好条目组件（ArrowPreference / OverlaySpinnerPreference / RadioButtonPreference 等）
    implementation("top.yukonga.miuix.kmp:miuix-preference-android:0.9.5-rc02")
    // 玻璃材质 / 模糊 / 材质定义（0.9.5 起提供，顶栏虚化与圆钮描边用）
    implementation("top.yukonga.miuix.kmp:miuix-glass-android:0.9.5-rc02")
    implementation("top.yukonga.miuix.kmp:miuix-blur-android:0.9.5-rc02")
    implementation("top.yukonga.miuix.kmp:miuix-material-android:0.9.5-rc02")
    // 官方变体图标符号库：替换自建 vector 图标
    implementation("top.yukonga.miuix.kmp:miuix-icons-android:0.9.5-rc02")

    // 预测式返回手势依赖：navigation3 1.2.1 对齐 NavigationEvent 1.1.1（Miuix 0.9.0 兼容）
    implementation("androidx.navigationevent:navigationevent-android:1.2.0")
    implementation("androidx.navigationevent:navigationevent-compose-android:1.2.0")

    // Navigation3 Compose 导航重栈（D4）：1.2.1 稳定版，依赖 Compose 1.10 / compileSdk 36
    implementation("androidx.navigation3:navigation3-runtime:1.2.2")
    implementation("androidx.navigation3:navigation3-ui:1.2.2")

    // 基础
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")

    // OkHttp
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // OAID 读取（开源 Android_CN_OAID，Apache-2.0）：内置 MSA 与各厂商通道适配，
    // 仅用于 getFp 设备环境，不涉及账号数据
    implementation("com.github.gzu-liyujiang:Android_CN_OAID:4.2.7")

    // SMTP 邮件推送（android-mail 1.6.x，javax.mail 包名）
    implementation("com.sun.mail:android-mail:1.6.8")
    implementation("com.sun.mail:android-activation:1.6.8")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // WorkManager 后台周期任务（打卡校验 / 自动签到 / Cookie 检查 / 体力监控）
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // 二维码生成（扫码登录）
    implementation("com.google.zxing:core:3.5.3")

    // 图片裁剪（头像 / 卡片背景）
    implementation("com.github.yalantis:ucrop:2.2.9")

    // 单元测试（JVM local unit test）
    testImplementation("junit:junit:4.13.2")
}
