plugins {
    `java-library`
    kotlin("jvm") version "1.9.25"
    kotlin("plugin.spring") version "1.9.25"
}

group = "ru.mirea.dev.hub"
version = "0.0.1-SNAPSHOT"

repositories { mavenCentral() }

kotlin { jvmToolchain(17) }

dependencies {
    api(project(":outbox"))
    implementation(project(":kafka-contracts"))
    api("com.fasterxml.jackson.core:jackson-databind")
    testImplementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> { useJUnitPlatform() }
