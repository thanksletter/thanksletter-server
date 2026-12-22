dependencies {
    implementation(project(":support"))

    api("org.redisson:redisson:${property("redissonVersion")}")
    implementation("org.springframework.boot:spring-boot-starter-aop")

    testImplementation("com.redis:testcontainers-redis:${property("testcontainersRedisVersion")}")
    testImplementation("org.springframework:spring-tx")
}
