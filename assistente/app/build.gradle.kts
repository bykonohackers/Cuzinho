plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.meu.assistente"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.meu.psycho"
        minSdk = 30
        ndk { abiFilters += listOf("arm64-v8a") }
        targetSdk = 35
        versionCode = 10 + (System.getenv("GITHUB_RUN_NUMBER")?.toInt() ?: 0)
        versionName = "6.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.00"))
    implementation("androidx.compose.material3:material3")
    implementation("dev.chrisbanes.haze:haze:1.6.10")
    implementation("androidx.activity:activity-compose:1.11.0")
    testImplementation("junit:junit:4.13.2")
    implementation("com.alphacephei:vosk-android:0.3.47@aar")
    implementation("net.java.dev.jna:jna:5.13.0@aar")
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.20.0")
}
