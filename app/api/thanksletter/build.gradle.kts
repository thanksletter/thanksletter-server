plugins {
    id("com.epages.restdocs-api-spec")
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":support"))
    implementation(project(":modules:api"))
    implementation(project(":modules:auth"))
    implementation(project(":modules:external:oauth:kakao"))
    implementation(project(":modules:lock"))
    implementation(project(":modules:security"))
    implementation(project(":storage:rdb"))
    implementation(project(":storage:memory"))

    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.apache.commons:commons-lang3")
    implementation("software.amazon.awssdk:s3:${property("awsSdkVersion")}")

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

tasks.processResources {
    from(rootProject.file("secret/server/thanksletter")) {
        include("application-*.yml")
        exclude("application-test.yml")
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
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
