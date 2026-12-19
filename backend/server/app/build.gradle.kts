plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.spring.boot)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        freeCompilerArgs.add("-Xjsr305=strict")
    }
}

dependencies {
    implementation(project(":server:api"))
    implementation(project(":server:domain"))
    implementation(project(":server:ingest"))
    implementation(project(":server:sync"))
    implementation(project(":server:persistence"))
    implementation(project(":server:security"))
    implementation(project(":server:common"))

    implementation(libs.kotlin.reflect)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.spring.boot.starter.web)
    implementation(libs.spring.boot.starter.security)
    implementation(libs.spring.boot.starter.jdbc)
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.springdoc)

    runtimeOnly(libs.postgres.driver)
    runtimeOnly(libs.pgvector)

    implementation(libs.flyway.core)
    implementation(libs.flyway.database.postgresql)

    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.mockk)
    testImplementation(libs.testcontainers.junit)
    testImplementation(libs.testcontainers.postgres.module)
    testImplementation(libs.zonky.embedded.postgres)
    testImplementation(libs.postgres.driver)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}

tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
    archiveFileName = "keepsake-server.jar"
}

tasks.named<org.springframework.boot.gradle.tasks.run.BootRun>("bootRun") {
    jvmArgs = listOf("-Xmx512m")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    System.getProperty("keepsake.pgBin")?.let { systemProperty("keepsake.pgBin", it) }
}
