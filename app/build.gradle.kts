plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.copper1249.cakoche"
    compileSdk = 34

    defaultConfig {
        applicationId = "app.copper1249.carremote"
        minSdk = 24
        targetSdk = 34
        versionCode = 106
        versionName = "1.14.6"
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            isShrinkResources = false
            // 不指定 signingConfig → 产出 app-release-unsigned.apk
            // （与 iOS 未签名 IPA 一致，供签名工具二次签名；如需直装请用 debug 版）
        }
        getByName("debug") {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.2")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.webkit:webkit:1.9.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // 桌面小组件
    implementation("androidx.glance:glance:1.1.0")
    implementation("androidx.glance:glance-appwidget:1.1.0")
    implementation("androidx.glance:glance-material3:1.1.0")

    // 凭据加密：改用自建 Android Keystore（SecureBox），
    // 不再依赖 androidx.security:security-crypto —— 它在部分 ROM 上初始化即抛
    // KeyStoreException，导致 Application.onCreate 崩溃（现象：装完打不开）。

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}

// 启动冒烟测试（JVM 上模拟 Android 运行时，验证初始化链路不崩）
dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.12.2")
    testImplementation("androidx.test:core:1.5.0")
}
