plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val baiosKeystorePath = System.getenv("BAIOS_KEYSTORE_PATH")
android {
    signingConfigs {
        if (!baiosKeystorePath.isNullOrBlank()) {
            create("baios") {
                storeFile = file(baiosKeystorePath)
                storePassword = System.getenv("BAIOS_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("BAIOS_KEY_ALIAS") ?: "baios-toolbox"
                keyPassword = System.getenv("BAIOS_KEY_PASSWORD") ?: System.getenv("BAIOS_KEYSTORE_PASSWORD")
                storeType = "PKCS12"
            }
        }
    }
    buildTypes {
        debug {
            if (!baiosKeystorePath.isNullOrBlank()) signingConfig = signingConfigs.getByName("baios")
        }
        release {
            if (!baiosKeystorePath.isNullOrBlank()) signingConfig = signingConfigs.getByName("baios")
        }
    }
    namespace = "ir.baios.toolbox"
    compileSdk = 36
    defaultConfig {
        applicationId = "ir.baios.toolbox"
        minSdk = 26
        targetSdk = 36
        versionCode = System.getenv("BAIOS_VERSION_CODE")?.toIntOrNull() ?: 10
        versionName = "0.10.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint { abortOnError = true }
}
kotlin { jvmToolchain(17) }
dependencies {
    implementation(project(":modules:toolbox-ui"))
    // Direct dependencies are only for smoke and functional instrumentation.
    androidTestImplementation(project(":modules:tool-api"))
    androidTestImplementation(project(":tools:example-converter"))
    androidTestImplementation(project(":tools:everyday-suite"))
    androidTestImplementation(project(":tools:media-suite"))
    androidTestImplementation(project(":tools:productivity-suite"))
    implementation(platform("androidx.compose:compose-bom:2025.05.01"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.16.0")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.05.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
