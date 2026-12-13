plugins {
    kotlin("jvm") version "1.9.25"
    kotlin("plugin.spring") version "1.9.25"

    id("org.springframework.boot") version "3.5.16"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "ru.mirea.dev.hub"
version = "0.0.1-SNAPSHOT"

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

dependencyManagement {
    imports {
        mavenBom(
            "org.springframework.cloud:spring-cloud-dependencies:2025.0.3"
        )
    }
}

dependencies {
    implementation(
        "org.springframework.cloud:spring-cloud-starter-gateway-server-webflux"
    )

    implementation(
        "org.springframework.boot:spring-boot-starter-oauth2-client"
    )

    implementation(
        "org.springframework.boot:spring-boot-starter-data-redis-reactive"
    )

    implementation(
        "org.springframework.session:spring-session-data-redis"
    )

    implementation(
        "org.springframework.boot:spring-boot-starter-actuator"
    )

    implementation(
        "com.fasterxml.jackson.module:jackson-module-kotlin"
    )

    implementation("org.jetbrains.kotlin:kotlin-reflect")

    testImplementation(
        "org.springframework.boot:spring-boot-starter-test"
    )

    testImplementation(
        "org.springframework.security:spring-security-test"
    )

    testImplementation("io.projectreactor:reactor-test")
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xjsr305=strict")
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
}
