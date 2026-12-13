plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}

subprojects {
    listOf("com.android.application", "com.android.library").forEach { pluginId ->
        plugins.withId(pluginId) {
            pluginManager.apply("jacoco")

            extensions.configure<JacocoPluginExtension> {
                toolVersion = "0.8.11"
            }

            // Instrument unit-test tasks so a .exec file is produced.
            tasks.withType<Test>().configureEach {
                extensions.configure<JacocoTaskExtension> {
                    includes = listOf("com/keepsake/**")
                }
            }

            // Android registers variant test tasks during afterEvaluate,
            // so we wire up the report task at that point as well.
            afterEvaluate {
                tasks.register("jacocoTestReport", JacocoReport::class) {
                    dependsOn("testDebugUnitTest")

                    executionData.from(
                        fileTree(layout.buildDirectory.dir("jacoco")) {
                            include("*.exec")
                        }
                    )

                    reports {
                        html.required = true
                        xml.required = true
                    }

                    // Skip if no coverage data was collected (e.g. no tests ran).
                    onlyIf {
                        val execFiles = fileTree(layout.buildDirectory.dir("jacoco")) { include("*.exec") }.files
                        execFiles.isNotEmpty()
                    }
                }
            }
        }
    }
}
