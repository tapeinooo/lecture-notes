plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// GitHub Actions の実行番号を版の番号にする（Releases のタグ v1.0.<番号> と同じ）
val buildNumber = (project.findProperty("buildNumber") as String?)?.toIntOrNull() ?: 1

android {
    namespace = "app.lecturenotes"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.lecturenotes"
        minSdk = 26
        targetSdk = 35
        versionCode = buildNumber
        versionName = "1.0.$buildNumber"
    }

    // 更新でインストールし直すには毎回同じ鍵で署名する必要がある。
    // 自分専用のアプリなので鍵はリポジトリに置いている（README 参照）。
    signingConfigs {
        create("release") {
            storeFile = file("release.keystore")
            storePassword = "lecturenotes"
            keyAlias = "lecturenotes"
            keyPassword = "lecturenotes"
        }
    }

    buildTypes {
        release {
            // 使っていない部品・画像などを削って小さくする
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    lint {
        // 自分用のアプリなので、警告でビルドを止めない
        checkReleaseBuilds = false
        abortOnError = false
    }
    // 文字を扱う部分（聖句・話し手・段落・あやしい所）の自動テスト。Android の機能は使わない
    testOptions {
        unitTests.isReturnDefaultValues = true
        // 画面を組み立てるテスト（Robolectric）が、アプリの部品と辞書を読めるように
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "2g"
            it.testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    // 話し手の写真（カメラの映像から撮る）
    val camerax = "1.4.1"
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")

    testImplementation("junit:junit:4.13.2")
    // 画面のテスト（スマホなしで画面を組み立てて動かす）
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("org.robolectric:robolectric:4.14.1")
    // Android の org.json は単体テストでは中身がないので、本物を入れる
    testImplementation("org.json:json:20240303")
}
