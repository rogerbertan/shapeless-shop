package dev.rogerbertan.shapeless_shop.product.controller

import dev.rogerbertan.shapeless_shop.product.exception.DuplicateSkuException
import dev.rogerbertan.shapeless_shop.product.exception.InsufficientStockException
import dev.rogerbertan.shapeless_shop.product.exception.InvalidProductException
import dev.rogerbertan.shapeless_shop.product.exception.InvalidSearchException
import dev.rogerbertan.shapeless_shop.product.exception.ProductNotFoundException
import dev.rogerbertan.shapeless_shop.product.exception.VariantNotFoundException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ProductExceptionHandler {

    @ExceptionHandler(InvalidProductException::class, InvalidSearchException::class)
    fun handleBadRequest(e: RuntimeException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.message)

    @ExceptionHandler(ProductNotFoundException::class, VariantNotFoundException::class)
    fun handleNotFound(e: RuntimeException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.message)

    @ExceptionHandler(DuplicateSkuException::class, InsufficientStockException::class)
    fun handleConflict(e: RuntimeException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.message)
}
