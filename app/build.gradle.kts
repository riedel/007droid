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
val enrollmentEnabled = providers.gradleProperty("enableEnrollment").orNull == "true"
require(listOf(hotSwanEnabled, sshLabEnabled, enrollmentEnabled).count { it } <= 1) {
    "Build HotSwan, enrollment/lab, and the normal app separately."
}
// The old SSH-lab switch remains as a compatibility alias. There is one live-capable debug APK.
val enrollmentBuildEnabled = sshLabEnabled || enrollmentEnabled
if (hotSwanEnabled) {
    layout.buildDirectory.set(layout.projectDirectory.dir("build-hotswan"))
    apply(plugin = "com.github.skydoves.compose.hotswan.compiler")
}
if (enrollmentBuildEnabled) {
    layout.buildDirectory.set(layout.projectDirectory.dir("build-enrollment"))
}

android {
    namespace = "dev.droid007"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "de.tillr.droid007"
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
    if (enrollmentBuildEnabled) {
        buildTypes.named("debug") { applicationIdSuffix = ".enrollment" }
        sourceSets.named("debug") {
            kotlin.directories += "src/lab/java"
            kotlin.directories += "src/enrollment/java"
            manifest.srcFile("src/enrollment/AndroidManifest.xml")
        }
        sourceSets.named("testDebug") {
            kotlin.directories += "src/labTest/java"
        }
        sourceSets.named("androidTest") {
            kotlin.directories.clear()
            kotlin.directories += "src/enrollmentAndroidTest/java"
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
    if (enrollmentBuildEnabled) {
        debugImplementation(libs.sshj)
        debugImplementation(libs.bcprov)
    }
}
