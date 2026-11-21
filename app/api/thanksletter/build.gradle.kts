dependencies {
    implementation(project(":domain"))
    implementation(project(":support"))
    implementation(project(":modules:api"))
    implementation(project(":modules:auth"))
    implementation(project(":storage:rdb"))
    implementation(project(":storage:memory"))

    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("software.amazon.awssdk:s3:${property("awsSdkVersion")}")

    testImplementation("org.testcontainers:mysql")
    testImplementation("org.testcontainers:junit-jupiter")
    testImplementation("org.testcontainers:localstack")
    testImplementation("com.redis:testcontainers-redis:${property("testcontainersRedisVersion")}")
    testImplementation("com.ninja-squad:springmockk:4.0.2")
}

tasks.bootJar {
    enabled = true
}

tasks.jar {
    enabled = true
}
