pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
        // OAID 库依赖的华为/荣耀广告标识 SDK
        maven("https://developer.huawei.com/repo")
        maven("https://developer.hihonor.com/repo")
    }
}
rootProject.name = "StarRailCheckin"
include(":app")
