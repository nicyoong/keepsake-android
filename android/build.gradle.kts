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

            // Robolectric classes need offline JaCoCo probes.
            afterEvaluate {
                val androidExt = extensions.findByType(com.android.build.gradle.BaseExtension::class.java)
                if (androidExt == null) return@afterEvaluate

                val toolVersion = extensions.getByType(JacocoPluginExtension::class.java).toolVersion

                val classRoots = listOf(
                    layout.buildDirectory.dir("tmp/kotlin-classes/debug"),
                    layout.buildDirectory.dir("intermediates/javac/debug/classes"),
                )
                val prodClasses = files(
                    classRoots.map { root ->
                        fileTree(root) {
                            include("**/*.class")
                            exclude("**/*Test.class")
                        }
                    },
                )
                val instrumentedDir = layout.buildDirectory.dir("jacoco-instrumented")
                val helperDir = layout.buildDirectory.dir("jacoco-helper")
                val offlineInstrument = tasks.register("jacocoOfflineInstrument") {
                    dependsOn("compileDebugKotlin", "compileDebugJavaWithJavac")
                    inputs.files(prodClasses)
                    outputs.dir(instrumentedDir)
                    val jacocoAnt = configurations.detachedConfiguration(
                        dependencies.create("org.jacoco:org.jacoco.ant:${toolVersion}"),
                    )
                    doLast {
                        val outDir = instrumentedDir.get().asFile
                        outDir.deleteRecursively()
                        outDir.mkdirs()
                        val cp = jacocoAnt.files.joinToString(File.pathSeparator)
                        val javaHome = org.gradle.internal.jvm.Jvm.current().getJavaHome()
                        val javaBin = File(javaHome, "bin/java.exe").absolutePath
                        val helper = helperDir.get().asFile
                        helper.mkdirs()
                        val helperSrc = File(helper, "JacocoOffline.java")
                        helperSrc.writeText(
                            """
                            import org.jacoco.core.instr.Instrumenter;
                            import org.jacoco.core.runtime.OfflineInstrumentationAccessGenerator;
                            import java.io.*;
                            public class JacocoOffline {
                              public static void main(String[] a) throws Exception {
                                Instrumenter i = new Instrumenter(new OfflineInstrumentationAccessGenerator());
                                try (FileInputStream in = new FileInputStream(a[0]);
                                     FileOutputStream out = new FileOutputStream(a[1])) {
                                  out.write(i.instrument(in.readAllBytes(), a[0]));
                                }
                              }
                            }
                            """.trimIndent(),
                        )
                        exec {
                            commandLine(
                                File(javaHome, "bin/javac.exe").absolutePath,
                                "-cp", cp, helperSrc.absolutePath, "-d", helper.absolutePath,
                            )
                        }
                        prodClasses.files.forEach { classFile ->
                            val root = classRoots.map { it.get().asFile }.first { classFile.startsWith(it) }
                            val outFile = File(outDir, classFile.relativeTo(root).path)
                            outFile.parentFile.mkdirs()
                            exec {
                                commandLine(
                                    javaBin, "-cp", "$cp;${helper.absolutePath}",
                                    "JacocoOffline", classFile.absolutePath, outFile.absolutePath,
                                )
                            }
                        }
                    }
                }

                // The runtime so the offline-instrumented probe counters resolve.
                dependencies.add("testDebugImplementation", "org.jacoco:org.jacoco.agent:${toolVersion}:runtime")

                tasks.withType<Test>().matching { it.name == "testDebugUnitTest" }.configureEach {
                    dependsOn(offlineInstrument)
                    classpath = files(instrumentedDir.get().asFile) + classpath
                    doFirst {
                        fileTree(layout.buildDirectory.dir("jacoco")) { include("*.exec") }
                            .files
                            .forEach { it.delete() }
                    }
                }

                tasks.matching { it.name == "testDebugUnitTest" }.configureEach {
                    extensions.configure<JacocoTaskExtension> {
                        isEnabled = true
                    }
                }

                tasks.register("jacocoTestReport", JacocoReport::class) {
                    dependsOn("testDebugUnitTest")
                    executionData.from(
                        fileTree(layout.buildDirectory.dir("jacoco")) {
                            include("*.exec")
                        }
                    )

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
