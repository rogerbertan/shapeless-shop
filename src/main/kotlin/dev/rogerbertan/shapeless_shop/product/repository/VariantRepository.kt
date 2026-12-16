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
import java.math.BigDecimal

@Repository
class VariantRepository(private val mongoTemplate: MongoTemplate) {

    fun pushIfSkuAbsent(productId: String, variant: Variant): Boolean {
        val query = Query(Criteria.where("_id").isEqualTo(productId).and("variants.sku").ne(variant.sku))
        val update = Update().push("variants", variant)
        return mongoTemplate.updateFirst(query, update, Product::class.java).matchedCount > 0
    }

    fun incrementStockIfEnough(productId: String, sku: String, quantity: Int): Product? {
        val hasSkuWithEnoughStock = Criteria.where("sku").isEqualTo(sku).and("stock").gte(-quantity)
        val query = Query(Criteria.where("_id").isEqualTo(productId).and("variants").elemMatch(hasSkuWithEnoughStock))
        return updateAndReturn(query, Update().inc("variants.$.stock", quantity))
    }

    fun setPrice(productId: String, sku: String, price: BigDecimal): Product? {
        val query = Query(Criteria.where("_id").isEqualTo(productId).and("variants.sku").isEqualTo(sku))
        return updateAndReturn(query, Update().set("variants.$.price", price))
    }

    private fun updateAndReturn(query: Query, update: Update): Product? =
        mongoTemplate.findAndModify(query, update, FindAndModifyOptions.options().returnNew(true), Product::class.java)
}
