buildscript {
    if (providers.gradleProperty("enableHotSwan").orNull == "true") {
        val catalog = project.extensions.getByType<VersionCatalogsExtension>().named("libs")
        val version = catalog.findVersion("hotswan").get().requiredVersion
        repositories { mavenCentral() }
        dependencies {
            classpath("com.github.skydoves.compose.hotswan:interpreter-compiler-gradle:$version")
        }
    }
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val hotSwanEnabled = providers.gradleProperty("enableHotSwan").orNull == "true"
val sshLabEnabled = providers.gradleProperty("enableSshLab").orNull == "true"
require(!hotSwanEnabled || !sshLabEnabled) { "Build HotSwan and the SSH lab separately." }
if (hotSwanEnabled) {
    layout.buildDirectory.set(layout.projectDirectory.dir("build-hotswan"))
    apply(plugin = "com.github.skydoves.compose.hotswan.compiler")
}
if (sshLabEnabled) {
    layout.buildDirectory.set(layout.projectDirectory.dir("build-ssh-lab"))
}

android {
    namespace = "dev.droid007"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "dev.droid007"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    if (hotSwanEnabled) {
        buildTypes.named("debug") {
            applicationIdSuffix = ".hotswan"
        }
    }
    if (sshLabEnabled) {
        buildTypes.named("debug") { applicationIdSuffix = ".lab" }
        sourceSets.named("debug") {
            kotlin.directories += "src/lab/java"
            manifest.srcFile("src/lab/AndroidManifest.xml")
        }
        sourceSets.named("testDebug") {
            kotlin.directories += "src/labTest/java"
        }
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.compose.material3)
    implementation(libs.lifecycle.viewmodel)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.test.ext.junit)
    if (sshLabEnabled) {
        debugImplementation(libs.sshj)
        debugImplementation(libs.bcprov)
    }
}
