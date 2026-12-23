package com.overwrit

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class OverwritApplication

fun main(args: Array<String>) {
    runApplication<OverwritApplication>(*args)
}
