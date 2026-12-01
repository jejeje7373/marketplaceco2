plugins {
    java
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

group = "cl.costostock"
version = "1.0.0"

repositories { mavenCentral() }

tasks.withType<JavaCompile> {
    options.release.set(17)
    options.encoding = "UTF-8"
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")        // API REST
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")   // persistencia con JPA/Hibernate
    implementation("org.springframework.boot:spring-boot-starter-validation") // @Valid en los request
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server") // Spring Security + JWT
    runtimeOnly("com.h2database:h2")          // base de datos por defecto (archivo local)
    runtimeOnly("com.mysql:mysql-connector-j") // opcional: perfil "mysql"

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> { useJUnitPlatform() }
