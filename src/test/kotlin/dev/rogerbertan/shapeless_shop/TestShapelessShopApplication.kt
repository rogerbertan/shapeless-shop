package dev.rogerbertan.shapeless_shop

import org.springframework.boot.fromApplication
import org.springframework.boot.with


fun main(args: Array<String>) {
	fromApplication<ShapelessShopApplication>().with(TestcontainersConfiguration::class).run(*args)
}
