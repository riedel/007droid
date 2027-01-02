import org.jetbrains.dokka.gradle.formats.DokkaFormatPlugin
import org.jetbrains.dokka.gradle.internal.InternalDokkaGradlePluginApi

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
    alias(libs.plugins.dokka)
}

// Dokka's optional GitHub-Flavored Markdown renderer is experimental; pin it
// to the same version as the Gradle plugin and keep it build-only.
@OptIn(InternalDokkaGradlePluginApi::class)
abstract class DokkaMarkdownPlugin : DokkaFormatPlugin(formatName = "markdown") {
    override fun DokkaFormatPlugin.DokkaFormatPluginContext.configure() {
        project.dependencies {
            dokkaPlugin(dokka("gfm-plugin"))
            formatDependencies.dokkaPublicationPluginClasspathApiOnly.dependencies.addLater(
                dokka("gfm-template-processing-plugin"),
            )
        }
    }
}

apply<DokkaMarkdownPlugin>()

dokka {
    moduleName.set("007droid")
    dokkaPublications.named("markdown") {
        outputDirectory.set(rootProject.layout.projectDirectory.dir(".agents/skills/007droid-architecture/references/kdoc"))
        // Keep only members declared by each type; inherited enum properties
        // otherwise collide in GFM and can link to an unrelated enum entry.
        suppressInheritedMembers.set(true)
    }
    dokkaSourceSets.configureEach {
        documentedVisibilities(
            org.jetbrains.dokka.gradle.engine.parameters.VisibilityModifier.Public,
            org.jetbrains.dokka.gradle.engine.parameters.VisibilityModifier.Internal,
        )
    }
}

val hotSwanEnabled = providers.gradleProperty("enableHotSwan").orNull == "true"
val stableLocalDebugKeystore = file("${System.getProperty("user.home")}/.android/007droid-debug.keystore")
if (hotSwanEnabled) {
    layout.buildDirectory.set(layout.projectDirectory.dir("build-hotswan"))
    apply(plugin = "com.github.skydoves.compose.hotswan.compiler")
}
android {
    namespace = "dev.droid007"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    signingConfigs.getByName("debug") {
        if (stableLocalDebugKeystore.isFile) {
            storeFile = stableLocalDebugKeystore
        }
    }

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
        buildConfig = true
    }

    if (hotSwanEnabled) {
        buildTypes.named("debug") {
            applicationIdSuffix = ".hotswan"
        }
    }
    sourceSets.named("main") {
        kotlin.directories += "src/enrollment/java"
        kotlin.directories += "src/lab/java"
        manifest.srcFile("src/enrollment/AndroidManifest.xml")
    }
    sourceSets.named("debug") {
        kotlin.directories += "src/debug/java"
        kotlin.directories += "src/labDebug/java"
        manifest.srcFile("src/labDebug/AndroidManifest.xml")
    }
    sourceSets.named("testDebug") {
        kotlin.directories += "src/labTest/java"
    }
    sourceSets.named("androidTest") {
        kotlin.directories += "src/enrollmentAndroidTest/java"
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
    implementation(libs.sshj)
    implementation(libs.bcprov)
}
