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
                val androidExt = extensions.findByType(com.android.build.gradle.BaseExtension::class.java)

                tasks.register("jacocoTestReport", JacocoReport::class) {
                    dependsOn("testDebugUnitTest")

                    executionData.from(
                        fileTree(layout.buildDirectory.dir("jacoco")) {
                            include("*.exec")
                        }
                    )

                    // Android puts its compiled classes under intermediates,
                    // not under a standard build/classes directory.
                    // Only point at the production (debug) classes, excluding
                    // the compiled unit-test classes which live in a separate
                    // intermediates folder and would otherwise inflate the
                    // coverage denominator.
                    classDirectories.setFrom(
                        fileTree(layout.buildDirectory.dir("intermediates/classes")) {
                            include("debug/**/*.class")
                            exclude("debugUnitTest/**")
                        }
                    )

                    reports {
                        html.required = true
                        xml.required = true
                    }

                    onlyIf {
                        val execFiles = fileTree(layout.buildDirectory.dir("jacoco")) { include("*.exec") }.files
                        execFiles.isNotEmpty()
                    }
                }
            }
        }
    }
}
