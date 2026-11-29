dependencies {
    api(project(":storage:memory"))
    implementation(project(":support"))

    api("org.redisson:redisson:${property("redissonVersion")}")
    implementation("org.springframework.boot:spring-boot-starter-aop")

    testImplementation("com.redis:testcontainers-redis:${property("testcontainersRedisVersion")}")
}
