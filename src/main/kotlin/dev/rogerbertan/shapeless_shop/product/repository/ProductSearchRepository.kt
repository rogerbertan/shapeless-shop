package dev.rogerbertan.shapeless_shop.product.repository

import dev.rogerbertan.shapeless_shop.product.domain.AttrFilter
import dev.rogerbertan.shapeless_shop.product.domain.Comparison
import dev.rogerbertan.shapeless_shop.product.domain.Product
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.isEqualTo
import org.springframework.stereotype.Repository

@Repository
class ProductSearchRepository(private val mongoTemplate: MongoTemplate) {

    fun findByAttr(filter: AttrFilter): List<Product> {
        val matchingAttr = Criteria.where("name").isEqualTo(filter.attr).and("value").compare(filter.op, filter.value)
        val query = Query(Criteria.where("attrs").elemMatch(matchingAttr)).collation(ProductIndexes.ATTRS_COLLATION)
        return mongoTemplate.find(query, Product::class.java)
    }

    private fun Criteria.compare(op: Comparison, value: Int): Criteria = when (op) {
        Comparison.EQ -> isEqualTo(value)
        Comparison.GT -> gt(value)
        Comparison.GTE -> gte(value)
        Comparison.LT -> lt(value)
        Comparison.LTE -> lte(value)
    }
}
