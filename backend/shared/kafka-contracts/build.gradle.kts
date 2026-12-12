plugins {
    kotlin("jvm") version "1.9.25"
}

group = "ru.mirea.dev.hub"
version = "0.0.1-SNAPSHOT"

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(17)
}
