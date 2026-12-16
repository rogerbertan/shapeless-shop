package dev.rogerbertan.shapeless_shop

import io.restassured.RestAssured
import io.restassured.common.config.NumberReturnType
import io.restassured.config.JsonConfig.jsonConfig
import io.restassured.config.RestAssuredConfig

val bigDecimalJson: RestAssuredConfig =
    RestAssured.config().jsonConfig(jsonConfig().numberReturnType(NumberReturnType.BIG_DECIMAL))
