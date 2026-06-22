plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.devtools.ksp)
}

android {
    namespace = "com.example.ALin"

    // 适配 Android 15 设备
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.ALin"

        // 兼容 Android 8.0 及以上
        minSdk = 26
        targetSdk = 35

        versionCode = 5
        versionName = "4.6"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
        compose = true
    }

    // 避免 sherpa-onnx 与 onnxruntime-android 的 native 库冲突
    packaging {
        jniLibs {
            pickFirsts += listOf("**/libonnxruntime.so", "**/libsherpa-onnx.so")
        }
    }

    // 解决依赖冲突的强制对齐配置
    configurations.all {
        resolutionStrategy {
            force("androidx.core:core-ktx:1.15.0")
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// sherpa-onnx AAR: 自动从 GitHub Releases 下载（静态链接 ONNX Runtime，避免与 onnxruntime-android 冲突）
val sherpaOnnxAarFile = file("$projectDir/libs/sherpa-onnx.aar")
// 确保 libs 目录存在，避免 Gradle 配置阶段 files() 找不到文件
sherpaOnnxAarFile.parentFile.mkdirs()
tasks.register("downloadSherpaOnnxAar") {
    description = "Download sherpa-onnx AAR from GitHub Releases"
    onlyIf { !sherpaOnnxAarFile.exists() || sherpaOnnxAarFile.length() == 0L }
    doLast {
        ant.withGroovyBuilder {
            "get"("src" to "https://github.com/k2-fsa/sherpa-onnx/releases/download/v1.13.2/sherpa-onnx-static-link-onnxruntime-1.13.2.aar",
                  "dest" to sherpaOnnxAarFile)
        }
    }
}
tasks.named("preBuild") {
    dependsOn("downloadSherpaOnnxAar")
}

dependencies {
    // 基础库与架构组件
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    // Compose 相关
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    // 数据库 Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // 图片加载
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)

    // 网络请求
    implementation(libs.retrofit)
    implementation(libs.converter.moshi)
    implementation(libs.moshi.kotlin)
    ksp(libs.moshi.kotlin.codegen)
    implementation(libs.logging.interceptor)
    implementation(libs.okhttp)

    // 协程
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)

    // 权限、相机与位置
    implementation(libs.accompanist.permissions)
    implementation(libs.play.services.location)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.camera.core)

    // 其他工具
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.material)
    implementation(libs.litertlm)

    // 本地 TTS 推理引擎（Sprint 1.D 引入）
    implementation(libs.onnxruntime)
    implementation(files(sherpaOnnxAarFile))

    // tar.bz2 解压（sherpa-onnx 模型包）
    implementation(libs.commons.compress)

    // 测试
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.core)
    testImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.runner)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}