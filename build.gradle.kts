plugins {
    alias(libs.plugins.spotless)
}

spotless {
    kotlin {
        target("app/src/**/*.kt")
        ktlint(libs.versions.ktlint.get())
        // Compose UI functions conventionally use PascalCase, unlike ordinary Kotlin functions.
        suppressLintsFor {
            step = "ktlint"
            shortCode = "standard:function-naming"
        }
    }
    kotlinGradle {
        target("*.gradle.kts", "app/*.gradle.kts")
        ktlint(libs.versions.ktlint.get())
    }
}
