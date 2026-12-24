plugins {
    alias(libs.plugins.pvot.android.application)
    alias(libs.plugins.pvot.android.compose)
    alias(libs.plugins.pvot.hilt)
    alias(libs.plugins.dependency.guard)
}

dependencyGuard { configuration("releaseRuntimeClasspath") { tree = true } }

android {
    namespace = "org.prauga.equalizer"

    defaultConfig {
        applicationId = "org.prauga.equalizer"
        versionCode = rootProject.extra["versionCode"] as Int
        versionName = rootProject.extra["versionName"] as String
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    buildFeatures { buildConfig = true }
}

dependencies {
    implementation(libs.pvot.cloud.sdk.agent)
    implementation(project(":core:model"))
    implementation(project(":core:dsp"))
    implementation(libs.pvot.design.system)
    implementation(libs.pvot.core.ui)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.timber)
    testImplementation(libs.org.json)
    androidTestImplementation(libs.androidx.junit)
}
