import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import io.gitlab.arturbosch.detekt.getSupportedKotlinVersion
import io.spring.gradle.dependencymanagement.dsl.DependencyManagementExtension
import org.jetbrains.kotlin.allopen.gradle.AllOpenExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.plugin.KaptExtension
import org.jetbrains.kotlin.noarg.gradle.NoArgExtension
import org.jlleitschuh.gradle.ktlint.KtlintExtension
import org.springframework.boot.gradle.tasks.bundling.BootJar

plugins {
    kotlin("jvm") apply false
    kotlin("kapt") apply false
    kotlin("plugin.spring") apply false
    kotlin("plugin.jpa") apply false
    kotlin("plugin.allopen") apply false
    kotlin("plugin.noarg") apply false
    id("io.spring.dependency-management") apply false
    id("org.springframework.boot") apply false
    id("org.jlleitschuh.gradle.ktlint") apply false
    id("com.google.cloud.tools.jib") apply false
    id("io.gitlab.arturbosch.detekt") apply false
    id("org.jetbrains.kotlinx.kover") apply false
}

allprojects {
    group = property("group").toString()
    version = property("version").toString()

    repositories {
        mavenCentral()
    }
}

configure(subprojects.filter { it.childProjects.isEmpty() }) {
    apply(plugin = "java")
    apply(plugin = "java-library")
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "org.springframework.boot")
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.jetbrains.kotlin.kapt")
    apply(plugin = "org.jetbrains.kotlin.plugin.spring")
    apply(plugin = "org.jetbrains.kotlin.plugin.jpa")
    apply(plugin = "org.jetbrains.kotlin.plugin.allopen")
    apply(plugin = "org.jetbrains.kotlin.plugin.noarg")
    apply(plugin = "io.spring.dependency-management")
    apply(plugin = "org.jetbrains.kotlinx.kover")
    apply(plugin = "io.gitlab.arturbosch.detekt")

    configure<JavaPluginExtension> {
        toolchain {
            languageVersion = JavaLanguageVersion.of(property("javaVersion").toString().toInt())
        }
    }

    configure<DependencyManagementExtension> {
        imports {
            mavenBom("org.springframework.boot:spring-boot-dependencies:${property("springBootVersion")}") {
                bomProperty("kafka.version", property("kafkaVersion").toString())
                bomProperty("micrometer.version", property("micrometerVersion").toString())
                bomProperty("testcontainers.version", property("testcontainersVersion").toString())
            }
        }
    }

    dependencies {
        "implementation"("org.jetbrains.kotlin:kotlin-stdlib")
        "implementation"("org.jetbrains.kotlin:kotlin-reflect")
        "implementation"("com.fasterxml.jackson.core:jackson-databind")

        "testImplementation"("org.springframework.boot:spring-boot-starter-test")
        "testImplementation"("org.jetbrains.kotlin:kotlin-test-junit5")
        "testImplementation"("io.mockk:mockk:1.13.13")
        "testImplementation"("io.kotest:kotest-runner-junit5:${property("kotestVersion")}")
        "testImplementation"("io.kotest:kotest-assertions-core:${property("kotestVersion")}")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    configure<KotlinJvmProjectExtension> {
        compilerOptions {
            freeCompilerArgs.addAll("-Xjsr305=strict")
        }
    }

    configure<AllOpenExtension> {
        annotation("org.springframework.stereotype.Service")
        annotation("org.springframework.stereotype.Component")
        annotation("org.springframework.stereotype.Repository")
        annotation("org.springframework.boot.test.context.SpringBootTest")
        annotation("org.springframework.context.annotation.Configuration")
        annotation("org.springframework.web.bind.annotation.RestController")
        annotation("org.springframework.web.bind.annotation.RestControllerAdvice")
        annotation("org.springframework.transaction.annotation.Transactional")
        annotation("jakarta.persistence.Entity")
        annotation("jakarta.persistence.MappedSuperclass")
        annotation("jakarta.persistence.Embeddable")
    }

    configure<NoArgExtension> {
        annotation("jakarta.persistence.Entity")
        annotation("jakarta.persistence.MappedSuperclass")
        annotation("jakarta.persistence.Embeddable")
    }

    configure<KtlintExtension> {
        filter {
            exclude { it.file.path.contains("/build/") }
        }
    }

    configure<KaptExtension> {
        correctErrorTypes = true
    }

    configure<DetektExtension> {
        buildUponDefaultConfig = true
        config.setFrom(rootProject.file("config/detekt.yml"))
    }

    configurations.matching { it.name == "detekt" }.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.jetbrains.kotlin") {
                useVersion(getSupportedKotlinVersion())
            }
        }
    }

    tasks.withType<Detekt> {
        exclude { it.file.path.contains("/build/") }
    }

    tasks.withType<Test> {
        useJUnitPlatform()
    }

    tasks.withType<Jar> {
        enabled = true
    }

    tasks.withType<BootJar> {
        enabled = false
    }
}
