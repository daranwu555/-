plugins {
    id("com.android.library") version "8.5.2"
    id("org.jetbrains.kotlin.android") version "1.9.24"
    id("app.cash.paparazzi") version "1.3.4"
}
val app = rootDir.resolve("..")
android {
    namespace = "com.soxl.calc"
    compileSdk = 34
    defaultConfig { minSdk = 24 }
    sourceSets["main"].java.srcDirs(app.resolve("src"))
    sourceSets["main"].res.srcDirs(app.resolve("res"))
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
android.kotlinOptions { jvmTarget = "17" }
dependencies { testImplementation("junit:junit:4.13.2") }
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach { kotlinOptions.jvmTarget = "17" }
