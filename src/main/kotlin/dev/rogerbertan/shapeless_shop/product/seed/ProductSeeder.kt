package dev.rogerbertan.shapeless_shop.product.seed

import dev.rogerbertan.shapeless_shop.product.domain.Attr
import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.product.repository.ProductRepository
import dev.rogerbertan.shapeless_shop.product.service.ProductService
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component

@Component
@Profile("dev")
class ProductSeeder(
    private val service: ProductService,
    private val repository: ProductRepository,
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        if (repository.count() > 0) return
        examples.forEach(service::create)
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
                Attr(name = "tamanho", value = "M"),
                Attr(name = "cor", value = "azul"),
                Attr(name = "material", value = "algodão"),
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
}
