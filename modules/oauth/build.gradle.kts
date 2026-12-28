dependencies {
    implementation(project(":modules:external:oauth:client"))

    implementation("org.slf4j:slf4j-api")
    implementation("org.springframework.boot:spring-boot-starter-aop")
    implementation("org.springframework.retry:spring-retry")
}
