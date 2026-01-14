import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.compose)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.androidApplication)
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.0"
}

group = "ru.kalistratov.dev.mdwl"
version = "1.0.0"

kotlin {
    androidTarget()

    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(project(":shared"))
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.ui)
                implementation(compose.components.resources)
                implementation(compose.components.uiToolingPreview)
                implementation(libs.kotlinx.coroutinesCoreMultiplatform)
            }
        }

        val androidMain by getting {
            dependencies {
                implementation(project(":shared"))
                implementation(compose.preview)
                implementation("androidx.activity:activity-compose:1.9.3")
            }
        }

        val iosMain by creating {
            dependsOn(commonMain)
        }

        val iosX64Main by getting {
            dependsOn(iosMain)
        }

        val iosArm64Main by getting {
            dependsOn(iosMain)
        }

        val iosSimulatorArm64Main by getting {
            dependsOn(iosMain)
        }
    }
}

android {
    namespace = "ru.kalistratov.dev.mdwl"
    compileSdk = 34

    defaultConfig {
        minSdk = 24
        targetSdk = 34
        
        // Читаем API ключ из local.properties для разработки
        val localProperties = Properties()
        val localPropertiesFile = rootProject.file("local.properties")
        if (localPropertiesFile.exists()) {
            localPropertiesFile.inputStream().use { localProperties.load(it) }
        }
        
        buildConfigField(
            "String",
            "PERPLEXITY_API_KEY",
            "\"${localProperties.getProperty("perplexity.api.key", "")}\""
        )
        buildConfigField(
            "String",
            "PERPLEXITY_MODEL",
            "\"${localProperties.getProperty("perplexity.model", "sonar")}\""
        )
    }
    
    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_1_8)
    }
}


