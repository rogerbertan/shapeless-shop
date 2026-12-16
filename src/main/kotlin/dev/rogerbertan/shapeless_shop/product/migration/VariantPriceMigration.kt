package dev.rogerbertan.shapeless_shop.product.migration

import org.bson.Document
import org.bson.types.Decimal128
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.Update
import org.springframework.data.mongodb.core.query.isEqualTo
import org.springframework.stereotype.Component
import java.math.BigDecimal
import kotlin.random.Random

@Component
class VariantPriceMigration(private val mongoTemplate: MongoTemplate) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        mongoTemplate.find(Query(Criteria.where("variants").elemMatch(withoutPrice())), Document::class.java, COLLECTION)
            .forEach(::fillMissingPrices)
    }

    private fun fillMissingPrices(product: Document) {
        product.getList("variants", Document::class.java)
            .filter { !it.containsKey("price") }
            .forEach { variant ->
                val sku = variant.getString("sku")
                val query = Query(
                    Criteria.where("_id").isEqualTo(product["_id"])
                        .and("variants").elemMatch(withoutPrice().and("sku").isEqualTo(sku)),
                )
                val update = Update().set("variants.$.price", randomPrice())
                mongoTemplate.updateFirst(query, update, COLLECTION)
            }
    }

    private fun withoutPrice() = Criteria.where("price").exists(false)

    private fun randomPrice() = Decimal128(BigDecimal.valueOf(Random.nextLong(MIN_CENTS, MAX_CENTS + 1), 2))

    companion object {
        private const val COLLECTION = "products"
        private const val MIN_CENTS = 990L
        private const val MAX_CENTS = 99_990L
    }
}
