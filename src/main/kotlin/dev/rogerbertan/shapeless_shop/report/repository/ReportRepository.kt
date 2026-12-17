package dev.rogerbertan.shapeless_shop.report.repository

import dev.rogerbertan.shapeless_shop.order.domain.Order
import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.report.domain.ProductSales
import dev.rogerbertan.shapeless_shop.report.domain.TypeAveragePrice
import org.springframework.data.domain.Sort
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.aggregation.AccumulatorOperators
import org.springframework.data.mongodb.core.aggregation.Aggregation
import org.springframework.data.mongodb.core.aggregation.AggregationOptions
import org.springframework.data.mongodb.core.aggregation.ArithmeticOperators
import org.springframework.data.mongodb.core.aggregation.ArrayOperators
import org.springframework.data.mongodb.core.query.Collation
import org.springframework.data.mongodb.core.query.Collation.ComparisonLevel
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.stereotype.Repository

@Repository
class ReportRepository(private val mongoTemplate: MongoTemplate) {

    fun averagePriceByType(): List<TypeAveragePrice> {
        val aggregation = Aggregation.newAggregation(
            Aggregation.match(Criteria.where("variants.0").exists(true)),
            Aggregation.project("type").and(AccumulatorOperators.Avg.avgOf("variants.price")).`as`("price"),
            Aggregation.group("type").avg("price").`as`("averagePrice").count().`as`("productCount"),
            Aggregation.project("productCount")
                .and("type").previousOperation()
                .and(ArithmeticOperators.valueOf("averagePrice").round().place(2)).`as`("averagePrice"),
            Aggregation.sort(Sort.Direction.ASC, "type"),
        ).withOptions(AggregationOptions.builder().collation(TYPE_COLLATION).build())
        return mongoTemplate.aggregate(aggregation, Product::class.java, TypeAveragePrice::class.java).mappedResults
    }

    fun salesByProduct(): List<ProductSales> {
        val aggregation = Aggregation.newAggregation(
            Aggregation.sort(Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("_id"))),
            Aggregation.unwind("items"),
            Aggregation.group("items.productId")
                .first("items.productName").`as`("productName")
                .sum("items.quantity").`as`("unitsSold")
                .sum("items.subtotal").`as`("revenue")
                .addToSet("_id").`as`("orderIds"),
            Aggregation.project("productName", "unitsSold", "revenue")
                .and("productId").previousOperation()
                .and(ArrayOperators.Size.lengthOfArray("orderIds")).`as`("orderCount"),
            Aggregation.sort(Sort.by(Sort.Order.desc("unitsSold"), Sort.Order.asc("productId"))),
        )
        return mongoTemplate.aggregate(aggregation, Order::class.java, ProductSales::class.java).mappedResults
    }

    companion object {
        private val TYPE_COLLATION: Collation = Collation.of("pt").strength(ComparisonLevel.secondary())
    }
}
