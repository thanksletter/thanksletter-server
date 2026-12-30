plugins {
    id("com.epages.restdocs-api-spec")
    id("com.google.cloud.tools.jib")
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":support"))
    implementation(project(":modules:api"))
    implementation(project(":modules:auth"))
    implementation(project(":modules:external:oauth:client"))
    implementation(project(":modules:external:storage:s3"))
    implementation(project(":modules:lock"))
    implementation(project(":modules:log"))
    implementation(project(":modules:oauth"))
    implementation(project(":modules:security"))
    implementation(project(":storage:rdb"))
    implementation(project(":storage:memory"))

    kover(project(":domain"))
    kover(project(":support"))
    kover(project(":modules:api"))
    kover(project(":modules:auth"))
    kover(project(":modules:external:oauth:client"))
    kover(project(":modules:external:storage:s3"))
    kover(project(":modules:lock"))
    kover(project(":modules:log"))
    kover(project(":modules:oauth"))
    kover(project(":modules:security"))
    kover(project(":storage:rdb"))
    kover(project(":storage:memory"))

    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-websocket")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.apache.commons:commons-lang3")
    implementation("net.logstash.logback:logstash-logback-encoder:${property("logstashLogbackEncoderVersion")}")

    runtimeOnly("io.micrometer:micrometer-registry-prometheus")

    testImplementation("org.testcontainers:mysql")
    testImplementation("org.testcontainers:junit-jupiter")
    testImplementation("org.testcontainers:localstack")
    testImplementation("com.redis:testcontainers-redis:${property("testcontainersRedisVersion")}")
    testImplementation("com.epages:restdocs-api-spec-mockmvc:${property("restdocsApiSpecVersion")}")
    testImplementation("com.ninja-squad:springmockk:4.0.2")
    testImplementation("org.springframework.restdocs:spring-restdocs-mockmvc")
}

tasks.bootJar {
    enabled = true
    exclude("**/application-local.yml")
}

tasks.jar {
    enabled = true
    exclude("**/application-local.yml")
}

// 배포 빌드는 -PdeployProfile=dev 처럼 환경을 지정해, 그 환경의 설정만 이미지에 넣는다.
// 지정하지 않으면 로컬 개발용 설정만 복사한다.
val deployProfile = findProperty("deployProfile")?.toString()
require(deployProfile == null || deployProfile in setOf("dev", "prod")) {
    "deployProfile 은 dev 또는 prod 만 사용할 수 있습니다: $deployProfile"
}
val secretConfigDir = rootProject.file("secret/server/thanksletter")
val serverConfigName = "application-${deployProfile ?: "local"}.yml"
val deployConfigFile = deployProfile?.let { secretConfigDir.resolve(serverConfigName) }

tasks.processResources {
    inputs.property("deployProfile", deployProfile ?: "local")
    from(secretConfigDir) {
        include(serverConfigName)
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    doFirst {
        if (deployConfigFile != null) {
            check(deployConfigFile.isFile) { "배포 설정 파일이 없습니다: $deployConfigFile" }
        }
    }
}

tasks.processTestResources {
    from(rootProject.file("secret/server/thanksletter")) {
        include("application-test.yml")
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

openapi3 {
    title = "Thanksletter API"
    version = project.version.toString()
    format = "json"
    outputDirectory = "${layout.buildDirectory.get()}/api-spec"
}

jib {
    from {
        image = "eclipse-temurin:${property("javaVersion")}-jre"
    }
    to {
        // 로컬 빌드용 기본 이름. CI에서는 -Djib.to.image 로 ECR 주소와 태그를 넘긴다.
        image = "thanksletter-api"
    }
    container {
        // bootJar/jar 에서 application-local.yml 을 제외한 설정을 그대로 따르도록 jar 기준으로 이미지를 만든다.
        containerizingMode = "packaged"
        // 이미지에 넣은 설정 파일과 같은 프로필로 실행되도록 기본 프로필을 지정한다.
        if (deployProfile != null) {
            environment = mapOf(
                "SPRING_PROFILES_ACTIVE" to deployProfile,
                "SPRING_MAIN_BANNER_MODE" to "off",
                "DEPLOY_VERSION" to providers.environmentVariable("GITHUB_SHA").getOrElse(project.version.toString()).take(7)
            )
        }
    }
}
