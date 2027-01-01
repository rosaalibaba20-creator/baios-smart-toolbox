import org.gradle.api.GradleException
import org.gradle.api.plugins.BasePluginExtension

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val baiosKeystorePath = System.getenv("BAIOS_KEYSTORE_PATH")
val baiosStorePassword = System.getenv("BAIOS_KEYSTORE_PASSWORD")
val baiosKeyAlias = System.getenv("BAIOS_KEY_ALIAS")
val baiosKeyPassword = System.getenv("BAIOS_KEY_PASSWORD")
val isCiBuild = System.getenv("CI") == "true"
val baiosRunNumber = System.getenv("BAIOS_VERSION_CODE")?.toIntOrNull() ?: 10

// Never silently fall back to a fresh debug key in CI: that changes the
// signature, Android then refuses to update over the installed app and the
// user is forced to uninstall. A missing fixed key must fail the build.
if (isCiBuild && baiosKeystorePath.isNullOrBlank()) {
    throw GradleException(
        "BAIOS fixed signing key is missing in CI (BAIOS_KEYSTORE_PATH is empty). " +
            "Check the BAIOS_KEYSTORE_BASE64 repository secret; refusing to build " +
            "with a temporary debug key."
    )
}
if (!baiosKeystorePath.isNullOrBlank() &&
    (baiosStorePassword.isNullOrBlank() || baiosKeyPassword.isNullOrBlank())
) {
    throw GradleException(
        "BAIOS fixed signing key is present but its password secret is empty. " +
            "Check BAIOS_KEYSTORE_PASSWORD and BAIOS_KEY_PASSWORD."
    )
}

// versionCode always jumps far above every earlier build (which used the raw
// run number or the fallback 10), and versionName + APK file name carry the
// run number so a fresh download can never be confused with an old file.
val baiosVersionCode = 100_000 + baiosRunNumber
val baiosVersionName = "0.10.$baiosRunNumber"
extensions.configure<BasePluginExtension> {
    archivesName.set("baios-smart-toolbox-$baiosVersionName")
}

android {
    signingConfigs {
        if (!baiosKeystorePath.isNullOrBlank()) {
            create("baios") {
                storeFile = file(baiosKeystorePath)
                storePassword = baiosStorePassword
                keyAlias = baiosKeyAlias?.takeIf { it.isNotBlank() } ?: "baios-toolbox"
                keyPassword = baiosKeyPassword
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
        versionCode = baiosVersionCode
        versionName = baiosVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true; buildConfig = true }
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
    // QR generation and camera scan for the BAIOS club product; local only.
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    testImplementation("junit:junit:4.13.2")
    // Unit tests exercise org.json encode/decode; the android.jar stub throws.
    testImplementation("org.json:json:20240303")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.05.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
