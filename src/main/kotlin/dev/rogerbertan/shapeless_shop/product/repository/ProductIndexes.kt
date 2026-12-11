package dev.rogerbertan.shapeless_shop.product.repository

import dev.rogerbertan.shapeless_shop.product.domain.Product
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.data.domain.Sort
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.index.Index
import org.springframework.data.mongodb.core.query.Collation
import org.springframework.data.mongodb.core.query.Collation.ComparisonLevel
import org.springframework.stereotype.Component

@Component
class ProductIndexes(private val mongoTemplate: MongoTemplate) : ApplicationRunner {

    override fun run(args: ApplicationArguments) = ensure()

    fun ensure() {
        val index = Index()
            .on("attrs.name", Sort.Direction.ASC)
            .on("attrs.value", Sort.Direction.ASC)
            .named(ATTRS_INDEX)
            .collation(ATTRS_COLLATION)
        mongoTemplate.indexOps(Product::class.java).createIndex(index)
    }

    companion object {
        const val ATTRS_INDEX = "attrs_name_value"
        val ATTRS_COLLATION: Collation = Collation.of("pt").strength(ComparisonLevel.secondary())
    }
}
