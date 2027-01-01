plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "ru.nyxsed.orders"
    compileSdk = 37

    defaultConfig {
        applicationId = "ru.nyxsed.orders"
        minSdk = 28
        targetSdk = 37
        versionCode = 11
        versionName = "1.3.2"
    }

    buildTypes {
        release {
            // R8: вырезает неиспользуемый код Compose/Material3 и сжимает классы.
            isMinifyEnabled = true
            // Удаляет ресурсы, на которые никто не ссылается.
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    packaging {
        resources {
            // Отладочные метаданные корутин и Kotlin, в рантайме не нужны.
            excludes += listOf("DebugProbesKt.bin", "kotlin/**", "META-INF/*.version")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

// Имя APK: orders-<версия>-<тип сборки>.apk, например orders-1.0.1-release.apk.
base {
    archivesName = "orders-${android.defaultConfig.versionName}"
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation("androidx.datastore:datastore-preferences:1.3.0")
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
}
