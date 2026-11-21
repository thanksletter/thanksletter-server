dependencies {
    api(project(":domain"))

    api("org.springframework.boot:spring-boot-starter-data-redis")

    testImplementation("com.redis:testcontainers-redis:${property("testcontainersRedisVersion")}")
}
