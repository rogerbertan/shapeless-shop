package dev.rogerbertan.shapeless_shop.product.controller

import dev.rogerbertan.shapeless_shop.product.exception.InvalidProductException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ProductExceptionHandler {

    @ExceptionHandler(InvalidProductException::class)
    fun handleInvalidProduct(e: InvalidProductException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.message)
}
