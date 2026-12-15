package dev.rogerbertan.shapeless_shop.product.repository

import dev.rogerbertan.shapeless_shop.product.domain.Product
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.aggregation.Aggregation
import org.springframework.data.mongodb.core.aggregation.AggregationExpression
import org.springframework.data.mongodb.core.aggregation.ArithmeticOperators
import org.springframework.data.mongodb.core.aggregation.ConditionalOperators
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.isEqualTo
import org.springframework.stereotype.Repository

@Repository
class ProductRatingRepository(private val mongoTemplate: MongoTemplate) {

    fun addRating(productId: String, rating: Int) {
        val query = Query(Criteria.where("_id").isEqualTo(productId))
        val average = ArithmeticOperators.valueOf(SUM).divideBy(COUNT)
        val update = Aggregation.newUpdate()
            .set(SUM).toValue(incremented(SUM, rating))
            .set(COUNT).toValue(incremented(COUNT, 1))
            .set(AVG).toValue(ArithmeticOperators.valueOf(average).round().place(1))
        mongoTemplate.updateFirst(query, update, Product::class.java)
    }

    private fun incremented(field: String, amount: Int): AggregationExpression =
        ArithmeticOperators.valueOf(ConditionalOperators.ifNull(field).then(0)).add(amount)

    companion object {
        private const val SUM = "rating.sum"
        private const val COUNT = "rating.count"
        private const val AVG = "rating.avg"
    }
}
