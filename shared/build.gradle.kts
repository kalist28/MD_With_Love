import com.android.build.api.dsl.androidLibrary

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinx.serialization)
    id("com.android.kotlin.multiplatform.library")
}

group = "ru.kalistratov.dev.mdwl"
version = "1.0.0"

kotlin {
    jvm()
    androidLibrary {
        namespace = "ru.kalistratov.dev.mdwl"
        compileSdk = 34
    }


    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(libs.ktor.clientCoreMultiplatform)
                implementation(libs.ktor.clientContentNegotiationMultiplatform)
                implementation(libs.ktor.serializationKotlinxJsonMultiplatform)
                implementation(libs.kotlinx.coroutinesCoreMultiplatform)
                implementation(libs.kotlinx.serializationJson)
            }
        }

        val androidMain by getting {
            dependencies {
                implementation(libs.ktor.clientAndroid)
            }
        }

        val jvmMain by getting {
            dependencies {
                implementation(libs.ktor.clientCio)
            }
        }

        val iosMain by creating {
            dependsOn(commonMain)
            dependencies {
                implementation(libs.ktor.clientDarwin)
            }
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