dependencies {
    api(project(":modules:api"))
    api(project(":storage:memory"))

    api("org.redisson:redisson:${property("redissonVersion")}")
    implementation("org.springframework.boot:spring-boot-starter-aop")

    testImplementation("com.redis:testcontainers-redis:${property("testcontainersRedisVersion")}")
}
