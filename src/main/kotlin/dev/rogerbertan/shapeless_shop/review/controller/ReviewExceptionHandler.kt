package dev.rogerbertan.shapeless_shop.review.controller

import dev.rogerbertan.shapeless_shop.review.exception.DuplicateReviewException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ReviewExceptionHandler {

    @ExceptionHandler(DuplicateReviewException::class)
    fun handleConflict(e: DuplicateReviewException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.message)
}
