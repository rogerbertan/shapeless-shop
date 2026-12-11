package dev.rogerbertan.shapeless_shop.product.seed

import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.product.repository.ProductRepository
import dev.rogerbertan.shapeless_shop.product.service.ProductService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.boot.DefaultApplicationArguments
import kotlin.test.assertEquals

class ProductSeederTest {

    private lateinit var repository: ProductRepository
    private lateinit var service: ProductService
    private lateinit var seeder: ProductSeeder
    private val created = mutableListOf<Product>()

    @BeforeEach
    fun setUp() {
        repository = mockk()
        service = mockk()
        every { service.create(capture(created)) } answers { firstArg() }
        every { repository.insert(any<List<Product>>()) } answers { firstArg() }
        seeder = ProductSeeder(service, repository)
    }

    @Test
    fun `should create the three examples when the collection is empty`() {
        // Arrange
        every { repository.count() } returns 0

        // Act
        seeder.run(DefaultApplicationArguments())

        // Assert
        assertEquals(listOf("celular", "camiseta", "livro"), created.map { it.type })
        verify(exactly = 3) { service.create(any()) }
    }

    @Test
    fun `should insert the bulk load through the repository when the collection is empty`() {
        // Arrange
        every { repository.count() } returns 0

        // Act
        seeder.run(DefaultApplicationArguments())

        // Assert
        verify(exactly = 1) { repository.insert(match<List<Product>> { it.size == ProductSeeder.BULK_SIZE }) }
    }

    @Test
    fun `should not create anything when the collection already has documents`() {
        // Arrange
        every { repository.count() } returns 1

        // Act
        seeder.run(DefaultApplicationArguments())

        // Assert
        verify(exactly = 0) { service.create(any()) }
        verify(exactly = 0) { repository.insert(any<List<Product>>()) }
    }
}
