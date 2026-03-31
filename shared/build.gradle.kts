plugins {
    kotlin("multiplatform")
    id("com.android.library")
    id("org.jetbrains.compose")
    kotlin("plugin.serialization")
    id("app.cash.sqldelight")
}

kotlin {
    androidTarget {
        compilations.all {
            kotlinOptions {
                jvmTarget = "17"
            }
        }
    }

    listOf(
         iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach {
        it.binaries.framework {
            baseName = "shared"
            isStatic = true
        }
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                // Compose Multiplatform
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
                implementation(compose.ui)
                implementation(compose.animation)
                @OptIn(org.jetbrains.compose.ExperimentalComposeLibrary::class)
                implementation(compose.components.resources)

                // Ktor (networking)
                implementation("io.ktor:ktor-client-core:2.3.7")
                implementation("io.ktor:ktor-client-content-negotiation:2.3.7")
                implementation("io.ktor:ktor-serialization-kotlinx-json:2.3.7")
                implementation("io.ktor:ktor-client-logging:2.3.7")

                // Kotlinx
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.2")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")
                implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.5.0")

                // SQLDelight (database)
                implementation("app.cash.sqldelight:coroutines-extensions:2.0.1")

                // Koin (DI)
                implementation("io.insert-koin:koin-core:3.5.3")
                implementation("io.insert-koin:koin-compose:1.1.2")

                // Image loading
                implementation("media.kamel:kamel-image:0.9.1")

                // Navigation
                implementation("cafe.adriel.voyager:voyager-navigator:1.0.0")
                implementation("cafe.adriel.voyager:voyager-tab-navigator:1.0.0")
                implementation("cafe.adriel.voyager:voyager-transitions:1.0.0")
                implementation("cafe.adriel.voyager:voyager-koin:1.0.0")

                // ViewModel-like
                implementation("cafe.adriel.voyager:voyager-screenmodel:1.0.0")

                implementation("io.ktor:ktor-client-core:2.3.7")
            }
        }

        val androidMain by getting {
            dependencies {
                // Ktor Android engine
                implementation("io.ktor:ktor-client-okhttp:2.3.7")

                // SQLDelight Android driver
                implementation("app.cash.sqldelight:android-driver:2.0.1")

                // Media3 ExoPlayer
                implementation("androidx.media3:media3-exoplayer:1.2.1")
                implementation("androidx.media3:media3-session:1.2.1")
                implementation("androidx.media3:media3-datasource-okhttp:1.2.1")
                implementation("androidx.media3:media3-common:1.2.1")

                // Android specifics
                implementation("androidx.activity:activity-compose:1.8.2")
                implementation("androidx.core:core-ktx:1.12.0")
                implementation("io.insert-koin:koin-android:3.5.3")

                // Compose preview
                implementation(compose.preview)

                // OkHttp for data source
                implementation("com.squareup.okhttp3:okhttp:4.12.0")

                // Guava for ListenableFuture (MediaController)
                implementation("com.google.guava:guava:32.1.3-android")
            }
        }

        val iosX64Main by getting
        val iosArm64Main by getting
        val iosSimulatorArm64Main by getting
        val iosMain by creating {
            dependsOn(commonMain)
            iosX64Main.dependsOn(this)
            iosArm64Main.dependsOn(this)
            iosSimulatorArm64Main.dependsOn(this)
            dependencies {
                // Ktor iOS engine
                implementation("io.ktor:ktor-client-darwin:2.3.7")

                // SQLDelight iOS driver
                implementation("app.cash.sqldelight:native-driver:2.0.1")
            }
        }
    }
}

android {
    namespace = "com.musicflow.shared"
    compileSdk = 34
    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

sqldelight {
    databases {
        create("MusicFlowDatabase") {
            packageName.set("com.musicflow.data.local")
        }
    }
}
