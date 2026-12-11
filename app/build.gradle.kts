plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.vekory.team"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.vekory.team"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"
        buildConfigField("String", "SIGNATURE_SHA256", "\"PUT_HASH\"")
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("com.google.ai.edge.litertlm:litertlm-android:latest.release")
    implementation("androidx.activity:activity-compose:1.9.3")
}
