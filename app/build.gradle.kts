import java.util.Properties

plugins {
    id("com.android.application")
}

val versionProps = Properties().apply {
    rootProject.file("version.properties").inputStream().use { load(it) }
}

fun prop(name: String) = versionProps.getProperty(name, "").trim()

android {
    namespace = "com.onestar.weaknet"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.onestar.weaknet"
        minSdk = 24
        targetSdk = 34
        versionCode = prop("VERSION_CODE").toInt()
        versionName = "${prop("VERSION_MAJOR")}.${prop("VERSION_MINOR")}.${prop("VERSION_PATCH")}${prop("VERSION_SUFFIX")}"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
    packaging {
        resources {
            excludes += listOf("/META-INF/**", "/kotlin/**", "/DebugProbesKt.bin", "/kotlin-tooling-metadata.json")
        }
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll("-Xno-param-assertions", "-Xno-call-assertions", "-Xno-receiver-assertions")
    }
}
