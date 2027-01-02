import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.jetbrains.dokka.gradle.formats.DokkaFormatPlugin
import org.jetbrains.dokka.gradle.internal.InternalDokkaGradlePluginApi
import java.util.zip.ZipFile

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
    alias(libs.plugins.dependency.license.report)
}

licenseReport {
    generateCsvReport = false
    generateHtmlReport = false
    generateJsonReport = false
    generateJsonFullReport = true
    generateTextReport = false
    copyJsonFullReportToAssets = false
    showVersions = true
}

abstract class GenerateThirdPartyLicenseAsset : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val reportFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val overrideFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @Suppress("UNCHECKED_CAST")
    @TaskAction
    fun generate() {
        val source = reportFile.get().asFile
        val report = JsonSlurper().parse(source) as MutableMap<String, Any?>
        val licenseTexts =
            report["license_texts"] as? MutableMap<String, String>
                ?: error("$source has no bundled license texts")
        val dependencies =
            report["dependencies"] as? List<MutableMap<String, Any?>>
                ?: error("$source has no dependency list")
        val overrides =
            JsonSlurper().parse(overrideFile.get().asFile) as Map<String, Map<String, String>>
        val usedOverrides = mutableSetOf<String>()

        dependencies.forEach { dependency ->
            val licenses = dependency["licenses"] as? List<MutableMap<String, Any?>> ?: return@forEach
            licenses.forEach { license ->
                val licenseName = license["license"]?.toString().orEmpty()
                if (license["license_key"] == null) {
                    val override =
                        overrides[licenseName]
                            ?: error("No full license text override for '$licenseName' in ${dependency["dependency"]}")
                    val key = override["key"] ?: error("License override '$licenseName' has no key")
                    val text = override["text"] ?: error("License override '$licenseName' has no text")
                    licenseTexts[key] = text
                    license["license_key"] = key
                    override["url"]?.let { license["license_url"] = it }
                    usedOverrides += licenseName
                }
            }
        }
        check(usedOverrides == overrides.keys) {
            "Stale or unused third-party license overrides: ${(overrides.keys - usedOverrides).joinToString()}"
        }

        val outputFile = outputDirectory.file("open_source_licenses.full.json").get().asFile
        outputFile.parentFile.mkdirs()
        outputFile.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(report)) + "\n")
    }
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
        outputDirectory.set(layout.buildDirectory.dir("dokka-kdoc-raw"))
        // Keep only members declared by each type; inherited enum properties
        // otherwise collide in GFM and can link to an unrelated enum entry.
        suppressInheritedMembers.set(true)
    }
    dokkaSourceSets.configureEach {
        // The compact API reference is for the Android release publication; opt out of every other
        // variant so adding a source set cannot silently change the generated reference.
        suppress.set(name != "release")
        documentedVisibilities(
            org.jetbrains.dokka.gradle.engine.parameters.VisibilityModifier.Public,
            org.jetbrains.dokka.gradle.engine.parameters.VisibilityModifier.Internal,
        )
    }
}

val compactDokkaPublication by tasks.registering {
    dependsOn(tasks.named("dokkaGeneratePublicationMarkdown"))

    doLast {
        val referenceDirectory =
            rootProject.layout.projectDirectory
                .dir(".agents/skills/007droid-architecture/references/kdoc")
                .asFile
        val moduleDirectory =
            layout.buildDirectory
                .dir("dokka-kdoc-raw")
                .get()
                .asFile
                .resolve("007droid")
        val packageFiles =
            listOf(
                "dev.droid007" to "app.md",
                "dev.droid007.approval" to "approval.md",
                "dev.droid007.lab" to "lab.md",
            )
        val discoveredPackages =
            moduleDirectory
                .listFiles()
                .orEmpty()
                .filter { it.isDirectory }
                .map { it.name }
                .toSet()
        check(discoveredPackages == packageFiles.map { it.first }.toSet()) {
            "Update compact KDoc output mappings for packages: $discoveredPackages"
        }
        val kotlinLinks = Regex("""\[([^\]]+)]\(https?://kotlinlang\.org/[^)]*\)""")
        val localMarkdownLinks = Regex("""\[([^\]]+)]\((?!https?://)[^)]+\)""")
        val generatedMemberLink = Regex("""\]\([^)]+\.md(?:#[^)]+)?\)""")
        val compactSections =
            setOf(
                "constructors",
                "functions",
                "properties",
                "enum entries",
                "companion functions",
                "companion properties",
            )

        val packageDocuments =
            packageFiles.map { (packageName, outputName) ->
                val packageDirectory = moduleDirectory.resolve(packageName)
                check(packageDirectory.isDirectory) { "Missing Dokka package output: $packageDirectory" }

                val symbols =
                    packageDirectory
                        .walkTopDown()
                        .filter { it.isFile && it.extension == "md" }
                        .filterNot { it.parentFile == packageDirectory && it.name == "index.md" }
                        .sortedBy { it.relativeTo(packageDirectory).path.replace("/index.md", "/!index") }
                        .mapNotNull { page ->
                            val enumDirectory =
                                generateSequence(page.parentFile) { it.parentFile }
                                    .takeWhile { it != packageDirectory.parentFile }
                                    .firstOrNull {
                                        val index = it.resolve("index.md")
                                        index.isFile && "## Entries" in index.readText()
                                    }
                            if (
                                enumDirectory != null &&
                                page.parentFile == enumDirectory &&
                                page.name in setOf("entries.md", "value-of.md", "values.md")
                            ) {
                                return@mapNotNull null
                            }

                            val lines = page.readLines()
                            val titleIndex = lines.indexOfFirst { it.startsWith("# ") }
                            if (titleIndex < 0) return@mapNotNull null

                            var skipCompactSection = false
                            var sourceLineIndex = titleIndex
                            val symbolTitle =
                                if (page.name.startsWith("-") &&
                                    page.parentFile != packageDirectory &&
                                    page.parentFile.resolve("index.md").isFile
                                ) {
                                    "${lines[titleIndex].removePrefix("# ").trim()} constructor"
                                } else {
                                    lines[titleIndex].removePrefix("# ").trim()
                                }
                            val ownerDirectories =
                                generateSequence(
                                    if (page.name == "index.md") page.parentFile.parentFile else page.parentFile,
                                ) { it.parentFile }
                                    .takeWhile { it != packageDirectory }
                                    .filter { it.resolve("index.md").isFile }
                                    .toList()
                                    .asReversed()
                            val owners =
                                ownerDirectories.map { directory ->
                                    directory
                                        .resolve("index.md")
                                        .readLines()
                                        .first { it.startsWith("# ") }
                                        .removePrefix("# ")
                                        .trim()
                                }
                            val bodyHeadingLevel = (owners.size + 3).coerceAtMost(6)
                            val body =
                                lines.drop(titleIndex + 1).mapNotNull { line ->
                                    sourceLineIndex += 1
                                    if (line.startsWith("## ")) {
                                        val section = line.removePrefix("## ").trim().lowercase()
                                        val tableLines =
                                            lines
                                                .drop(sourceLineIndex + 1)
                                                .dropWhile { it.isBlank() }
                                                .takeWhile { it.isBlank() || it.trimStart().startsWith("|") }
                                        skipCompactSection =
                                            page.name == "index.md" &&
                                            section in compactSections &&
                                            tableLines.any { generatedMemberLink.containsMatchIn(it) }
                                        if (skipCompactSection) return@mapNotNull null
                                    } else if (skipCompactSection) {
                                        return@mapNotNull null
                                    }

                                    line
                                        .replace(kotlinLinks, "$1")
                                        .replace(localMarkdownLinks, "$1")
                                        .replace(Regex("""\[release](?:<br>)?"""), "")
                                        .replace("&lt;", "<")
                                        .replace("&gt;", ">")
                                        .replace("&quot;", "\"")
                                        .replace("&amp;", "&")
                                        .replace(
                                            "pendingKeyAction: () -> Unit? =",
                                            "pendingKeyAction: (() -> Unit)? =",
                                        ).replace(
                                            "onThemeModeChange: (AppThemeMode) -> Unit? =",
                                            "onThemeModeChange: ((AppThemeMode) -> Unit)? =",
                                        ).replace(Regex("""^(#{2,6})(\s+.+)$""")) { match ->
                                            "${"#".repeat(bodyHeadingLevel)}${match.groupValues[2]}"
                                        }.takeUnless { it.isBlank() || it.trim() == "\\" }
                                }
                            val compactBody =
                                body
                                    .joinToString("\n")
                                    .trim()
                                    .replace(Regex("""\n{3,}"""), "\n\n")
                            val isEnumEntryPage =
                                enumDirectory != null &&
                                    page.name == "index.md" &&
                                    page.parentFile.parentFile == enumDirectory &&
                                    compactBody == lines[titleIndex].removePrefix("# ").trim()
                            if (isEnumEntryPage) return@mapNotNull null

                            Triple(owners, symbolTitle, compactBody)
                        }.toList()

                check(symbols.isNotEmpty()) { "No Dokka symbols found for $packageName" }
                val contents =
                    buildString {
                        appendLine("# $packageName")
                        appendLine()
                        appendLine(
                            "Generated from release-source KDoc; Kotlin standard-library links and repeated member tables are omitted.",
                        )
                        symbols.forEach { (owners, title, body) ->
                            appendLine()
                            val headingLevel = (2 + owners.size).coerceAtMost(5)
                            val qualifiedTitle =
                                if (owners.size >= 4) {
                                    "${owners.joinToString(" › ")} › $title"
                                } else {
                                    title
                                }
                            appendLine("${"#".repeat(headingLevel)} $qualifiedTitle")
                            if (body.isNotEmpty()) {
                                appendLine()
                                appendLine(body)
                            }
                        }
                    }
                outputName to contents
            }

        check(packageDocuments.size == packageFiles.size)
        referenceDirectory.deleteRecursively()
        referenceDirectory.mkdirs()
        packageDocuments.forEach { (fileName, contents) ->
            referenceDirectory.resolve(fileName).writeText(contents)
        }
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

fun validateThirdPartyLicenseReport(
    contents: String,
    source: String,
) {
    val report =
        JsonSlurper().parseText(contents) as? Map<*, *>
            ?: error("$source is not a JSON object")
    val licenseTexts =
        report["license_texts"] as? Map<*, *>
            ?: error("$source has no bundled license texts")
    val dependencies =
        report["dependencies"] as? List<*>
            ?: error("$source has no dependency list")
    check(dependencies.isNotEmpty()) { "$source contains no dependencies" }

    val missing =
        dependencies.flatMap { rawDependency ->
            val dependency =
                rawDependency as? Map<*, *>
                    ?: error("$source contains an invalid dependency entry")
            val coordinate = dependency["dependency"]?.toString() ?: "<unknown dependency>"
            val licenses = dependency["licenses"] as? List<*>
            if (licenses.isNullOrEmpty()) {
                listOf("$coordinate (no license metadata)")
            } else {
                licenses.mapNotNull { rawLicense ->
                    val license =
                        rawLicense as? Map<*, *>
                            ?: error("$source contains an invalid license entry for $coordinate")
                    val name = license["license"]?.toString().orEmpty()
                    val key = license["license_key"]?.toString()
                    if (name.isBlank() || key == null || (licenseTexts[key] as? String).isNullOrBlank()) {
                        "$coordinate (${name.ifBlank { "unnamed license" }}; no bundled full text)"
                    } else {
                        null
                    }
                }
            }
        }
    check(missing.isEmpty()) {
        "$source has dependencies without license metadata or bundled license text:\n${missing.joinToString("\n")}"
    }
}

androidComponents.onVariants { variant ->
    val variantName = variant.name
    if (variantName == "debug" || variantName == "release") {
        val capitalizedVariant = variantName.replaceFirstChar(Char::uppercase)
        val reportAssetName = "open_source_licenses.full.json"
        val licenseReportFile = layout.buildDirectory.file("reports/licenses/license${capitalizedVariant}Report.full.json")
        val licenseOverrideFile = rootProject.layout.projectDirectory.file("config/third-party-license-overrides.json")
        val generateAsset =
            tasks.register<GenerateThirdPartyLicenseAsset>("generate${capitalizedVariant}ThirdPartyLicenseAsset") {
                group = "verification"
                description = "Adds reviewed, complete third-party license text to the $variantName asset report."
                dependsOn("license${capitalizedVariant}Report")
                reportFile.set(licenseReportFile)
                overrideFile.set(licenseOverrideFile)
                outputDirectory.set(layout.buildDirectory.dir("generated/third-party-licenses/$variantName/assets"))
            }
        variant.sources.assets?.addGeneratedSourceDirectory(generateAsset, GenerateThirdPartyLicenseAsset::outputDirectory)

        if (variantName == "release") {
            tasks.configureEach {
                if (name == "licenseReleaseReport") {
                    // The license plugin assigns both variant reports the same output directory.
                    // Finish the debug consumer before the release report writes there.
                    mustRunAfter("licenseDebugReport", "generateDebugThirdPartyLicenseAsset")
                }
            }
        }

        tasks.register("verify${capitalizedVariant}ThirdPartyLicenseNotices") {
            group = "verification"
            description = "Checks the $variantName APK contains complete third-party license notices for its runtime dependencies."
            dependsOn(generateAsset, "assemble$capitalizedVariant")

            doLast {
                val generatedAssetFile =
                    generateAsset
                        .get()
                        .outputDirectory
                        .file(reportAssetName)
                        .get()
                        .asFile
                check(generatedAssetFile.isFile) {
                    "The $variantName third-party license report was not generated at $generatedAssetFile"
                }
                validateThirdPartyLicenseReport(generatedAssetFile.readText(), generatedAssetFile.toString())

                val apkOutputDirectory =
                    layout.buildDirectory
                        .dir("outputs/apk/$variantName")
                        .get()
                        .asFile
                val apkFile =
                    listOf("app-$variantName.apk", "app-$variantName-unsigned.apk")
                        .map(apkOutputDirectory::resolve)
                        .firstOrNull { it.isFile }
                        ?: error("The $variantName APK was not built under $apkOutputDirectory")
                ZipFile(apkFile).use { apk ->
                    val entry =
                        apk.getEntry("assets/$reportAssetName")
                            ?: error("$apkFile does not contain assets/$reportAssetName")
                    val bundledReport = apk.getInputStream(entry).bufferedReader().use { it.readText() }
                    validateThirdPartyLicenseReport(bundledReport, "$apkFile:assets/$reportAssetName")
                }
            }
        }
    }
}
