dependencies {
    api(project(":domain"))
    api(project(":storage:rdb"))
    api(project(":support"))

    api("org.springframework:spring-webmvc")
    api("org.slf4j:slf4j-api")

    compileOnly("jakarta.servlet:jakarta.servlet-api")

    runtimeOnly("com.fasterxml.jackson.module:jackson-module-kotlin")

    testImplementation("org.springframework.restdocs:spring-restdocs-mockmvc")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
}
