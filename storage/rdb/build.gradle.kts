dependencies {
    api(project(":domain"))

    api("org.springframework.boot:spring-boot-starter-data-jpa")
    api("com.querydsl:querydsl-jpa:${property("querydslVersion")}:jakarta")

    kapt("com.querydsl:querydsl-apt:${property("querydslVersion")}:jakarta")
    kapt("jakarta.persistence:jakarta.persistence-api")
    kapt("jakarta.annotation:jakarta.annotation-api")

    runtimeOnly("com.mysql:mysql-connector-j")
    runtimeOnly("org.liquibase:liquibase-core")
}

tasks.processResources {
    from(rootProject.file("secret/server/db")) {
        into("db")
    }
}
