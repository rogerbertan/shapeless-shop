package dev.rogerbertan.shapeless_shop.product.seed

import dev.rogerbertan.shapeless_shop.product.domain.Attr
import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.product.domain.Variant
import dev.rogerbertan.shapeless_shop.product.repository.ProductRepository
import dev.rogerbertan.shapeless_shop.product.service.ProductService
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.stereotype.Component

@Component
@Profile("dev")
class ProductSeeder(
    private val service: ProductService,
    private val repository: ProductRepository,
    private val mongoTemplate: MongoTemplate,
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        if (repository.count() > 0) return
        examples.forEach(service::create)
        mongoTemplate.insert(BulkProducts.generate(BULK_SIZE), Product::class.java)
    }

    private val examples = listOf(
        Product(
            type = "celular",
            name = "Celular X",
            attrs = listOf(
                Attr(name = "memória", value = 128, unit = "GB"),
                Attr(name = "bateria", value = 4000, unit = "mAh"),
                Attr(name = "cor", value = "preto"),
            ),
        ),
        Product(
            type = "camiseta",
            name = "Camiseta Básica",
            attrs = listOf(
                Attr(name = "material", value = "algodão"),
            ),
            variants = listOf(
                Variant(
                    sku = "CAM-AZ-M",
                    attrs = listOf(Attr(name = "cor", value = "azul"), Attr(name = "tamanho", value = "M")),
                    stock = 10,
                ),
                Variant(
                    sku = "CAM-PT-G",
                    attrs = listOf(Attr(name = "cor", value = "preto"), Attr(name = "tamanho", value = "G")),
                    stock = 5,
                ),
            ),
        ),
        Product(
            type = "livro",
            name = "Dom Casmurro",
            attrs = listOf(
                Attr(name = "autor", value = "Machado de Assis"),
                Attr(name = "páginas", value = 320),
                Attr(name = "idioma", value = "português"),
            ),
        ),
    )

    companion object {
        const val BULK_SIZE = 50_000
    }
}
