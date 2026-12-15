package dev.rogerbertan.shapeless_shop.review.controller

import dev.rogerbertan.shapeless_shop.review.domain.Review
import dev.rogerbertan.shapeless_shop.review.dto.CreateReviewRequest
import dev.rogerbertan.shapeless_shop.review.service.ReviewService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/products/{productId}/reviews")
class ReviewController(private val service: ReviewService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@PathVariable productId: String, @Valid @RequestBody request: CreateReviewRequest): Review =
        service.create(productId, request.author, request.rating, request.comment)

    @GetMapping
    fun list(@PathVariable productId: String): List<Review> = service.list(productId)
}
