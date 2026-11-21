plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.keepsake.core.processing"
    compileSdk = 37
    defaultConfig { minSdk = 29 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    api(project(":core:common"))
    api(project(":core:model"))
    api(project(":domain"))
    api(libs.pdfbox.android)
    api(libs.mlkit.text.recognition)
    api(libs.androidx.exifinterface)
    api(libs.work.runtime.ktx)
    implementation(libs.hilt.work)
    api(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.hilt.compiler.androidx)
    api(libs.coroutines.core)
    api(libs.coroutines.android)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.coroutines.test)
    testImplementation("androidx.test:core:1.6.1")
}
