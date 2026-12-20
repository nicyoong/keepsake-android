plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.kotlin.serialization)
}

val keepsakeVersionCode = providers.gradleProperty("KEEPSAKE_VERSION_CODE").orElse("1").get().toInt()
val keepsakeVersionName = providers.gradleProperty("KEEPSAKE_VERSION_NAME").orElse("0.1.0").get()
val releaseStoreFile = providers.environmentVariable("KEEPSAKE_RELEASE_STORE_FILE")
val releaseStorePassword = providers.environmentVariable("KEEPSAKE_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = providers.environmentVariable("KEEPSAKE_RELEASE_KEY_ALIAS")
val releaseKeyPassword = providers.environmentVariable("KEEPSAKE_RELEASE_KEY_PASSWORD")

android {
    namespace = "com.keepsake.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.keepsake.app"
        minSdk = 29
        targetSdk = 37
        versionCode = keepsakeVersionCode
        versionName = keepsakeVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        val storePath = releaseStoreFile.orNull
        if (!storePath.isNullOrBlank()) {
            create("release") {
                storeFile = file(storePath)
                storePassword = releaseStorePassword.orNull.orEmpty()
                keyAlias = releaseKeyAlias.orNull.orEmpty()
                keyPassword = releaseKeyPassword.orNull.orEmpty()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("release")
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
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.navigation)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.hilt.work)
    ksp(libs.hilt.compiler.androidx)
    implementation(libs.serialization.json)
    implementation(libs.coroutines.core)
    implementation(libs.coroutines.android)

    implementation(project(":core:ui"))
    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))
    implementation(project(":core:processing"))
    implementation(project(":domain"))
    implementation(project(":features:ingest"))
    implementation(project(":core:reminders"))
    implementation(project(":features:search"))
    implementation(project(":features:timeline"))
    implementation(project(":features:answer"))
    implementation(project(":features:graph"))
    implementation(project(":features:library"))
    implementation(project(":features:sync"))

    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.coroutines.test)
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("com.google.dagger:hilt-android-testing:2.53.1")
    kspTest("com.google.dagger:hilt-android-compiler:2.53.1")
    testImplementation(libs.compose.ui.test)
    testImplementation(libs.compose.ui.test.manifest)
    testImplementation(libs.robolectric)
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation(libs.junit)
}
