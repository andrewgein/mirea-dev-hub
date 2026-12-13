package ru.mirea.dev.hub

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class ImplementationApplication

fun main(args: Array<String>) {
    runApplication<ImplementationApplication>(*args)
}
