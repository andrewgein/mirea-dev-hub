package ru.mirea.dev.hub

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
class RepositoryApplication

fun main(args: Array<String>) {
    runApplication<RepositoryApplication>(*args)
}
