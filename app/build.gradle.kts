plugins {
    alias(libs.plugins.android.application)
}

fun signingProp(name: String): String? =
    providers.gradleProperty(name)
        .orElse(providers.environmentVariable(name))
        .orNull
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

val releaseStoreFilePath = signingProp("RELEASE_STORE_FILE")
val releaseStorePassword = signingProp("RELEASE_STORE_PASSWORD")
val releaseKeyAlias = signingProp("RELEASE_KEY_ALIAS")
val releaseKeyPassword = signingProp("RELEASE_KEY_PASSWORD")

val hasAnyReleaseSigningProp = listOf(
    releaseStoreFilePath,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
).any { it != null }

val hasValidReleaseSigning = if (hasAnyReleaseSigningProp) {
    val missing = buildList {
        if (releaseStoreFilePath == null) add("RELEASE_STORE_FILE")
        if (releaseStorePassword == null) add("RELEASE_STORE_PASSWORD")
        if (releaseKeyAlias == null) add("RELEASE_KEY_ALIAS")
        if (releaseKeyPassword == null) add("RELEASE_KEY_PASSWORD")
    }
    if (missing.isNotEmpty()) {
        error("检测到不完整的正式签名配置，缺少: ${missing.joinToString(", ")}。请检查 ~/.gradle/gradle.properties。")
    }
    val keystoreFile = file(releaseStoreFilePath!!)
    if (!keystoreFile.isFile) {
        error("RELEASE_STORE_FILE 指向的密钥文件不存在: ${keystoreFile.absolutePath}")
    }
    true
} else {
    false
}

android {
    namespace = "io.github.yilink1.xiaolianplus"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "io.github.yilink1.xiaolianplus"
        minSdk = 24
        targetSdk = 37
        versionCode = 5
        versionName = "1.3.1"
    }

    signingConfigs {
        if (hasValidReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFilePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            if (hasValidReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
                logger.lifecycle("[XiaoLianPlus] 已启用正式签名配置 (alias={})", releaseKeyAlias)
            } else {
                signingConfig = signingConfigs.getByName("debug")
                logger.warn("[XiaoLianPlus] 未检测到 RELEASE_* 正式签名配置，release 将回退至 debug 签名")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    compileOnly(libs.libxposed.api)
    implementation(libs.androidx.appcompat)
}
