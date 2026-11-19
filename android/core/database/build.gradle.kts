plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    id("com.google.dagger.hilt.android")
    alias(libs.plugins.kotlin.kapt)
}

android {
    namespace = "com.keepsake.core.database"
    compileSdk = 37

    defaultConfig {
        minSdk = 29
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    api(libs.room.runtime)
    api(libs.room.ktx)
    api(libs.room.fts)
    kapt(libs.room.compiler)
    api(libs.hilt.android)
    kapt(libs.hilt.compiler)
    api(libs.serialization.json)
    api(project(":core:common"))
    api(project(":core:model"))
    testImplementation(libs.junit.jupiter.api)
    testImplementation(libs.junit.jupiter.engine)
    testImplementation(libs.robolectric)
}
