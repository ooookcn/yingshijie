import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.hongguo.android"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = 26
        // 红果源码仍引用这些 BuildConfig 字段（升级入口已停用，仅保留常量避免编译错误）。
        buildConfigField("String", "UPDATE_REPOSITORY", "\"OOIUa/hongguo-android\"")
        buildConfigField("String", "UPDATE_MANIFEST_URL", "\"https://github.com/OOIUa/hongguo-android/releases/latest/download/update.json\"")
        buildConfigField("String", "VERSION_NAME", "\"0.9.4-beta.1\"")
        buildConfigField("int", "VERSION_CODE", "65")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    // 关键：Compose 依赖必须与主 app 使用完全相同的版本（version catalog）。
    // 若用无版本坐标，会由 BOM 解析出与运行时 material3 不一致的版本，
    // 导致 NoSuchMethodError（Slider 签名不匹配）在播放器设置面板崩溃。
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    // 红果使用 Coil 2（coil.compose），AVBox 主工程使用 Coil 3（coil3.compose），两者包名不同可共存。
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}
