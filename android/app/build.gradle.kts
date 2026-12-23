import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.chaquo.python")
}

// single source of truth for the version: ../VERSION ("2.3" -> 2030, "2.3.1" -> 2031, "2.10" -> 2100)
val appVersion = rootProject.file("../VERSION").readText().trim()
val appVersionCode = appVersion.split(".").map { it.filter(Char::isDigit).ifEmpty { "0" }.toInt() }
    .let { p -> p.getOrElse(0) { 0 } * 1000 + p.getOrElse(1) { 0 } * 10 + p.getOrElse(2) { 0 } }

val keyProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.songfinder.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.songfinder.app"
        minSdk = 24
        targetSdk = 34
        versionCode = appVersionCode
        versionName = appVersion
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
    }
    signingConfigs {
        create("release") {
            storeFile = rootProject.file(keyProps.getProperty("storeFile", "songfinder.jks"))
            storePassword = keyProps.getProperty("storePassword")
            keyAlias = keyProps.getProperty("keyAlias")
            keyPassword = keyProps.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

chaquopy {
    defaultConfig {
        version = "3.13"
        buildPython("python3.13")
        pip {
            install("yt-dlp")
        }
        pyc { src = true; pip = true }
    }
}

// Shared files (UI + media helpers) live in the repository root.
tasks.named("preBuild") {
    doFirst {
        copy { from(rootProject.file("../web")); into(file("src/main/assets/web")) }
        copy { from(rootProject.file("../media.py")); into(file("src/main/python")) }
    }
}

dependencies {
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("androidx.core:core-ktx:1.13.1")
    testImplementation("junit:junit:4.13.2")
}
