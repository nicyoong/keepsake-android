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

            // Android registers variant test tasks during afterEvaluate.
            // Robolectric defines application classes in its own sandbox
            // classloader, so the on-the-fly agent never sees them. Offline
            // instrumentation puts the probe counters in the class files and
            // the instrumented directory goes first on the test classpath.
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
                              public static void main(String[] args) throws Exception {
                                Instrumenter inst = new Instrumenter(new OfflineInstrumentationAccessGenerator());
                                byte[] in = readAll(new File(args[0]));
                                try (FileOutputStream out = new FileOutputStream(new File(args[1]))) {
                                  out.write(inst.instrument(in, args[0]));
                                }
                              }
                              private static byte[] readAll(File f) throws IOException {
                                try (FileInputStream is = new FileInputStream(f)) {
                                  ByteArrayOutputStream bos = new ByteArrayOutputStream();
                                  byte[] buf = new byte[8192]; int n;
                                  while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
                                  return bos.toByteArray();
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

                tasks.register("jacocoTestReport", JacocoReport::class) {
                    dependsOn("testDebugUnitTest", offlineInstrument)
                    executionData.from(
                        fileTree(layout.buildDirectory.dir("jacoco")) { include("*.exec") },
                    )
                    classDirectories.setFrom(prodClasses)
                    reports {
                        html.required = true
                        xml.required = true
                    }
                }
            }
        }
    }
}
