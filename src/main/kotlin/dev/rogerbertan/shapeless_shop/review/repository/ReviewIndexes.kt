package dev.rogerbertan.shapeless_shop.review.repository

import dev.rogerbertan.shapeless_shop.review.domain.Review
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.data.domain.Sort
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.index.Index
import org.springframework.data.mongodb.core.query.Collation
import org.springframework.data.mongodb.core.query.Collation.ComparisonLevel
import org.springframework.stereotype.Component

@Component
class ReviewIndexes(private val mongoTemplate: MongoTemplate) : ApplicationRunner {

    override fun run(args: ApplicationArguments) = ensure()

    fun ensure() {
        val index = Index()
            .on("productId", Sort.Direction.ASC)
            .on("author", Sort.Direction.ASC)
            .named(PRODUCT_AUTHOR_INDEX)
            .unique()
            .collation(AUTHOR_COLLATION)
        mongoTemplate.indexOps(Review::class.java).createIndex(index)
    }

    companion object {
        const val PRODUCT_AUTHOR_INDEX = "product_id_author"
        val AUTHOR_COLLATION: Collation = Collation.of("pt").strength(ComparisonLevel.primary())
    }
}
