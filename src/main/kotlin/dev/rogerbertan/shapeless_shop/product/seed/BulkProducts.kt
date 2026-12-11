package dev.rogerbertan.shapeless_shop.product.seed

import dev.rogerbertan.shapeless_shop.product.domain.Attr
import dev.rogerbertan.shapeless_shop.product.domain.Product
import kotlin.random.Random

object BulkProducts {

    private val colors = listOf("preto", "branco", "azul", "prata", "verde")
    private val sizes = listOf("P", "M", "G", "GG")
    private val languages = listOf("português", "inglês", "espanhol")
    private val storages = listOf(64, 128, 256, 512, 1024)

    fun generate(count: Int): List<Product> {
        val random = Random(SEED)
        return (1..count).map { n ->
            when (n % 5) {
                0, 1 -> device("celular", "Celular", n, random)
                2 -> device("notebook", "Notebook", n, random)
                3 -> Product(
                    type = "livro",
                    name = "Livro $n",
                    attrs = listOf(
                        Attr(name = "páginas", value = random.nextInt(50, 1001)),
                        Attr(name = "idioma", value = languages.random(random)),
                    ),
                )
                else -> Product(
                    type = "camiseta",
                    name = "Camiseta $n",
                    attrs = listOf(
                        Attr(name = "tamanho", value = sizes.random(random)),
                        Attr(name = "cor", value = colors.random(random)),
                    ),
                )
            }
        }
    }

    private fun device(type: String, label: String, n: Int, random: Random) = Product(
        type = type,
        name = "$label $n",
        attrs = listOf(
            Attr(name = "ram", value = random.nextInt(1, 65), unit = "GB"),
            Attr(name = "armazenamento", value = storages.random(random), unit = "GB"),
            Attr(name = "cor", value = colors.random(random)),
        ),
    )

    private const val SEED = 42
}
