package dev.rogerbertan.shapeless_shop.review.exception

class DuplicateReviewException(productId: String, author: String) :
    RuntimeException("product $productId already has a review by $author")
