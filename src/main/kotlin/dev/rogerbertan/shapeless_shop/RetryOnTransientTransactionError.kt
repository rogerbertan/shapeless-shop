package dev.rogerbertan.shapeless_shop

import com.mongodb.MongoException
import org.springframework.resilience.retry.MethodRetryPredicate
import java.lang.reflect.Method

class RetryOnTransientTransactionError : MethodRetryPredicate {

    override fun shouldRetry(method: Method, throwable: Throwable): Boolean =
        generateSequence(throwable) { it.cause }
            .filterIsInstance<MongoException>()
            .any { it.hasErrorLabel(MongoException.TRANSIENT_TRANSACTION_ERROR_LABEL) }
}
