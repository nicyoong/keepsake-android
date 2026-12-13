plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.kotlin.spring) apply false
    alias(libs.plugins.kotlin.jpa) apply false
    jacoco
}

subprojects {
    plugins.withType<JavaPlugin> {
        pluginManager.apply("jacoco")
        extensions.configure<JacocoPluginExtension> {
            toolVersion = "0.8.11"
        }
        tasks.named<Test>("test").configure {
            jacoco {
                includes.addAll(listOf("com/keepsake/**"))
            }
        }
        tasks.named<JacocoReport>("jacocoTestReport").configure {
            reports {
                html.required = true
                xml.required = true
            }
        }
    }
}
