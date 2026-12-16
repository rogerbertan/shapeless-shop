package dev.rogerbertan.shapeless_shop

import com.mongodb.MongoException
import org.junit.jupiter.api.Test
import org.springframework.dao.DataIntegrityViolationException
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RetryOnTransientTransactionErrorTest {

    private val predicate = RetryOnTransientTransactionError()
    private val method = Any::class.java.getMethod("toString")

    @Test
    fun `should retry when a cause carries the transient transaction error label`() {
        // Arrange
        val mongo = MongoException(112, "write conflict").apply { addLabel(MongoException.TRANSIENT_TRANSACTION_ERROR_LABEL) }
        val translated = DataIntegrityViolationException("write conflict", mongo)

        // Act
        val result = predicate.shouldRetry(method, translated)

        // Assert
        assertTrue(result)
    }

    @Test
    fun `should not retry a mongo error without the label`() {
        // Arrange
        val translated = DataIntegrityViolationException("duplicate key", MongoException(11000, "duplicate key"))

        // Act
        val result = predicate.shouldRetry(method, translated)

        // Assert
        assertFalse(result)
    }
}
