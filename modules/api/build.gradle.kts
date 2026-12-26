dependencies {
    api(project(":domain"))
    api(project(":storage:rdb"))
    api(project(":support"))

    api("org.springframework:spring-webmvc")
    api("org.springframework.retry:spring-retry")
    api("org.slf4j:slf4j-api")

    implementation("org.springframework.boot:spring-boot-starter-aop")

    compileOnly("com.fasterxml.jackson.core:jackson-databind")
    compileOnly("jakarta.servlet:jakarta.servlet-api")
    compileOnly("org.springframework.boot:spring-boot-autoconfigure")

    runtimeOnly("com.fasterxml.jackson.module:jackson-module-kotlin")

    testImplementation("org.springframework.restdocs:spring-restdocs-mockmvc")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
}
