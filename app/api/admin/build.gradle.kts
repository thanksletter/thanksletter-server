dependencies {
    implementation(project(":modules:api"))
    implementation(project(":modules:auth"))
    implementation(project(":modules:external:oauth:client"))
    implementation(project(":modules:lock"))
    implementation(project(":modules:oauth"))
    implementation(project(":modules:security"))
    implementation(project(":storage:memory"))
    implementation(project(":storage:rdb"))
    implementation(project(":support"))

    kover(project(":modules:api"))
    kover(project(":modules:auth"))
    kover(project(":modules:external:oauth:client"))
    kover(project(":modules:lock"))
    kover(project(":modules:oauth"))
    kover(project(":modules:security"))
    kover(project(":storage:memory"))
    kover(project(":storage:rdb"))
    kover(project(":support"))

    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")

    testImplementation("org.testcontainers:mysql")
    testImplementation("org.testcontainers:junit-jupiter")
    testImplementation("com.redis:testcontainers-redis:${property("testcontainersRedisVersion")}")
    testImplementation("com.ninja-squad:springmockk:4.0.2")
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
    from(rootProject.file("secret/server/admin")) {
        include("application-*.yml")
        exclude("application-test.yml")
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.processTestResources {
    from(rootProject.file("secret/server/admin")) {
        include("application-test.yml")
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}
