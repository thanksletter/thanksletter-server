pluginManagement {
    plugins {
        id("org.jetbrains.kotlin.jvm") version extra["kotlinVersion"] as String
        id("org.jetbrains.kotlin.plugin.allopen") version extra["allopenVersion"] as String
        id("org.jetbrains.kotlin.plugin.noarg") version extra["allopenVersion"] as String
        id("org.jetbrains.kotlin.plugin.spring") version extra["kotlinVersion"] as String
        id("org.jetbrains.kotlin.plugin.jpa") version extra["kotlinVersion"] as String
        id("org.jetbrains.kotlin.kapt") version extra["kotlinVersion"] as String
    }

    repositories {
        gradlePluginPortal()
        mavenCentral()
    }

    resolutionStrategy {
        eachPlugin {
            when (requested.id.id) {
                "org.springframework.boot" -> useVersion(extra["springBootVersion"] as String)
                "io.spring.dependency-management" -> useVersion(extra["springDependencyManagementVersion"] as String)
                "org.jlleitschuh.gradle.ktlint" -> useVersion(extra["ktlintVersion"] as String)
                "com.epages.restdocs-api-spec" -> useVersion(extra["restdocsApiSpecVersion"] as String)
                "io.gitlab.arturbosch.detekt" -> useVersion(extra["detektVersion"] as String)
                "com.google.cloud.tools.jib" -> useVersion(extra["jibVersion"] as String)
                "org.jetbrains.kotlinx.kover" -> useVersion(extra["koverVersion"] as String)
            }
        }
    }
}

rootProject.name = "thanksletter"

include(
    "app:api:admin",
    "app:api:thanksletter",
    "domain",
    "modules:api",
    "modules:auth",
    "modules:external:oauth:google",
    "modules:external:oauth:kakao",
    "modules:external:storage:s3",
    "modules:lock",
    "modules:oauth",
    "modules:security",
    "storage:memory",
    "storage:rdb",
    "support"
)
