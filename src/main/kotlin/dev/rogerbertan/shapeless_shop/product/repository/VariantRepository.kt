package dev.rogerbertan.shapeless_shop.product.repository

import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.product.domain.Variant
import org.springframework.data.mongodb.core.FindAndModifyOptions
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.Update
import org.springframework.data.mongodb.core.query.isEqualTo
import org.springframework.stereotype.Repository

@Repository
class VariantRepository(private val mongoTemplate: MongoTemplate) {

    fun pushIfSkuAbsent(productId: String, variant: Variant): Boolean {
        val query = Query(Criteria.where("_id").isEqualTo(productId).and("variants.sku").ne(variant.sku))
        val update = Update().push("variants", variant)
        return mongoTemplate.updateFirst(query, update, Product::class.java).matchedCount > 0
    }

    fun incrementStockIfEnough(productId: String, sku: String, quantity: Int): Variant? {
        val hasSkuWithEnoughStock = Criteria.where("sku").isEqualTo(sku).and("stock").gte(-quantity)
        val query = Query(Criteria.where("_id").isEqualTo(productId).and("variants").elemMatch(hasSkuWithEnoughStock))
        val update = Update().inc("variants.$.stock", quantity)
        val options = FindAndModifyOptions.options().returnNew(true)
        return mongoTemplate.findAndModify(query, update, options, Product::class.java)
            ?.variants
            ?.first { it.sku == sku }
    }
}
